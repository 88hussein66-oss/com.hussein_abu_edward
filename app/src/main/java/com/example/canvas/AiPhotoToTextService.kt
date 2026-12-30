package com.example.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.math.max

private const val TAG = "AiPhotoToTextService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIM_PX = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiExamFormatPreset(
    val title: String,
    val instruction: String
) {
    EXAM_STRUCTURED(
        title = "ترتيب كأسئلة امتحانية",
        instruction = "حوّل النص الموجود في هذه الصورة إلى أسئلة امتحانية مرتبة ومنسقة بشكل واضح جداً للطباعة على ورق A4، مع ترقيم الأسئلة (س1، س2... أو Q1، Q2...) والفروع (أ، ب، ج...) والنقاط، وحافظ على اللغة الأصلية دون حذف أي كلمة أو رقم. أعد النص النهائي فقط بدون مقدمات أو تعليقات أو علامات Markdown."
    ),
    EXACT_COPY(
        title = "نسخ كما في الصورة",
        instruction = "استخرج جميع النصوص الموجودة في الصورة بدقة تامة وبنفس الترتيب والأسطر، مع تصحيح الأخطاء الإملائية البسيطة الناتجة عن التصوير فقط. أعد النص الصافي فقط دون أي شرح إضافي أو علامات Markdown."
    ),
    WITH_GRADES(
        title = "مع الدرجات والفروع",
        instruction = "حوّل الصورة إلى أسئلة امتحانية منظمة وجاهزة للطباعة مع إظهار الملاحظة والدرجات لكل سؤال أو فرع (مثل: (10 درجات) أو (5 Marks)) بتنسيق مرتب وواضح. أعد النص النهائي فقط دون مقدمات أو علامات Markdown."
    ),
    BLANKS_AND_TABLE(
        title = "فراغات وجدول منظم",
        instruction = "استخرج النص الموجود في الصورة ورتّبه في أسطر واضحة، وحافظ على الفراغات كـ (........) وعلى أي جدول بشكل صفوف مرتبة مفصولة بعلامة | حتى يسهل نقله وتنسيقه في ملف الأسئلة. أعد النتيجة النهائية فقط بدون مقدمات أو علامات Markdown."
    ),
    MATH_CLEAN(
        title = "معادلات ورياضيات",
        instruction = "استخرج الأسئلة والمعادلات الرياضية الموجودة في الصورة بدقة مع الحفاظ على الكسور والأرقام والعمليات الحسابية مرتبة وواضحة للطباعة المدرسية (مثلاً: 3/4 أو س + ص = 10). أعد النص المرتب فقط دون مقدمات أو علامات Markdown."
    )
}

object AiPhotoToTextService {

    private val systemInstruction = content {
        text(
            """
            You are an expert Arabic and English school exam OCR and formatting assistant.
            Extract ALL text from the attached exam photo accurately and format it cleanly so a teacher can paste it straight into an A4 exam paper.
            Rules:
            - Output ONLY the final formatted exam text (no preamble, no "Here is the text", no explanations, no ``` markdown fences, no **bold** stars).
            - Keep the original language (Arabic stays Arabic with Arabic punctuation ، ؛ ؟ :, English stays English).
            - Preserve all question numbers, sub-questions (أ/ب/ج or A/B/C), marks, fill-in-the-blank dots (........), and numerical values carefully.
            - Put each question and each numbered item on its own clean line so the layout is neat and print-ready.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    /**
     * Decodes a photo safely with EXIF rotation applied and downscaled so inline payload
     * remains crisp for OCR while staying well under Gemini's 20MB inline limit.
     */
    fun loadOptimizedBitmap(imagePath: String, maxDimensionPx: Int = MAX_IMAGE_DIM_PX): Bitmap? {
        val file = File(imagePath)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimensionPx * 2) {
                sample *= 2
            }
            val raw = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null

            val rotation = try {
                when (ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } catch (_: Exception) {
                0f
            }

            val maxSide = max(raw.width, raw.height).toFloat()
            val scaleFactor = if (maxSide > maxDimensionPx) maxDimensionPx / maxSide else 1f
            if (rotation == 0f && scaleFactor >= 0.99f) {
                return raw
            }

            val matrix = Matrix().apply {
                if (scaleFactor < 0.99f) postScale(scaleFactor, scaleFactor)
                if (rotation != 0f) postRotate(rotation)
            }
            val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (transformed !== raw) raw.recycle()
            transformed
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from $imagePath", e)
            null
        }
    }

    suspend fun extractAndFormatFromImage(
        imagePath: String,
        userCommand: String,
        onPartialText: (String) -> Unit
    ): Result<String> {
        val cleanPrompt = userCommand.trim().ifEmpty { AiExamFormatPreset.EXAM_STRUCTURED.instruction }
        val bitmap = withContext(Dispatchers.IO) {
            loadOptimizedBitmap(imagePath)
        } ?: return Result.failure(IllegalArgumentException("تعذّر قراءة الصورة المحددة. جرّب التقاطها أو اختيارها مجدداً."))

        val payload: Content = content {
            image(bitmap)
            text(cleanPrompt)
        }

        return try {
            val resultText = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    streamFromModel(primaryModel, payload, onPartialText)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; trying fallback", e)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamFromModel(fallbackModel, payload, onPartialText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw e
                Log.w(TAG, "Primary model hit transient error; trying fallback", e)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamFromModel(fallbackModel, payload, onPartialText)
                }
            }

            val trimmed = resultText.trim()
            if (trimmed.isEmpty()) {
                Result.failure(IllegalStateException("لم يرجع الذكاء الاصطناعي أي نص. تأكد من وضوح الصورة وحاول مرة أخرى."))
            } else {
                Result.success(trimmed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image OCR timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة الاتصال بالخادم. تحقّق من الإنترنت وأعد المحاولة."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image OCR failed", e)
            Result.failure(IllegalStateException(friendlyArabicError(e)))
        }
    }

    private suspend fun streamFromModel(
        model: GenerativeModel,
        payload: Content,
        onPartialText: (String) -> Unit
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(payload).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartialText(buffer.toString())
            }
        }
        return buffer.toString()
    }

    private fun friendlyArabicError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        return when {
            msg.contains("403") || msg.contains("App Check", ignoreCase = true) ->
                "تعذّر التحقق من صلاحية خدمة Gemini حالياً (403). يمكنك استخدام زر فتح موقع ChatGPT أو Gemini أدناه."
            msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true) ->
                "لا يوجد اتصال بالإنترنت. تحقّق من الشبكة وأعد المحاولة."
            msg.isNotBlank() ->
                "تعذّر استخراج النص: $msg"
            else ->
                "حدث خطأ أثناء تحليل الصورة. حاول مرة أخرى أو استخدم موقع ChatGPT أو Gemini."
        }
    }

    fun createCameraTempFile(context: Context): File {
        val dir = File(context.cacheDir, "ai_camera").apply { if (!exists()) mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }
}
