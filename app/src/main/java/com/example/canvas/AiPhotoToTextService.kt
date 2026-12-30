package com.example.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import com.example.util.AppCheckDiagnostics
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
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
    FULL_SCHOOL_AUTO(
        title = "ترتيب مدرسي كامل",
        instruction = "رتّب الورقة كاختبار مدرسي رسمي وضع كل معلومة في مكانها الصحيح: الإدارة والمدرسة في اليمين، عنوان الامتحان والعام الدراسي في الوسط، الصف والمادة والوقت والتاريخ في اليسار، المعلم العضو ومعلم المادة في الهامش السفلي، والأسئلة مرقمة ومنظمة في جسم الورقة."
    ),
    WITH_GRADES(
        title = "مع الدرجات والفروع",
        instruction = "رتّب جميع الأسئلة والفروع (أ/ب/ج أو A/B/C) بشكل واضح مع إظهار الدرجات والملاحظات لكل سؤال، وضع بيانات الهوامش العليا والسفلى في أماكنها المحددة بدقة."
    ),
    EXACT_COPY(
        title = "نسخ مطابق للصورة",
        instruction = "استخرج كل كلمة ورقم كما في الصورة دون حذف، مع توزيع الترويسة والتذييل في أماكنهما الصحيحة وتصحيح أخطاء التصوير الإملائية البسيطة فقط."
    ),
    BLANKS_AND_TABLE(
        title = "فراغات وجدول منظم",
        instruction = "حافظ على الفراغات كـ (........) ورتّب أي جدول بشكل صفوف واضحة مفصولة بعلامة |، مع وضع بيانات الصف والوقت والمادة وأسماء المعلمين في الهوامش تلقائياً."
    ),
    MATH_CLEAN(
        title = "معادلات ورياضيات",
        instruction = "استخرج المسائل والمعادلات الرياضية بدقة مع الحفاظ على الكسور والأرقام مرتبة وواضحة للطباعة المدرسية، وضع بيانات المدرسة والصف والوقت والمعلمين في الهوامش تلقائياً."
    )
}

/**
 * Structured representation of an entire Iraqi/Arabic or English school exam paper.
 * Maps directly onto ExamHeaderFooter + page wordBody without leaving the app.
 */
data class StructuredExamPaper(
    val isEnglish: Boolean = false,
    val basmalah: String = "",
    val rightLine1: String = "",
    val rightLine2: String = "",
    val rightLine3: String = "",
    val centerTitle: String = "",
    val centerYear: String = "",
    val leftLine1: String = "",
    val leftLine2: String = "",
    val leftLine3: String = "",
    val memberTeacherTitle: String = "",
    val memberTeacherName: String = "",
    val subjectTeacherTitle: String = "",
    val subjectTeacherName: String = "",
    val bodyText: String = ""
) {
    fun hasAnyHeaderInfo(): Boolean = listOf(
        basmalah, rightLine1, rightLine2, rightLine3,
        centerTitle, centerYear, leftLine1, leftLine2, leftLine3
    ).any { it.isNotBlank() }

    fun hasAnyFooterInfo(): Boolean =
        memberTeacherName.isNotBlank() || subjectTeacherName.isNotBlank()

    /**
     * Merges detected header/footer fields onto the current sheet styling while preserving
     * chosen borders, frames, ribbons, and font sizes.
     */
    fun applyToHeaderFooter(current: ExamHeaderFooter): ExamHeaderFooter {
        val useEnglish = isEnglish
        val defaultMemberTitle = if (useEnglish) "Member of Teacher" else "المعلم العضو"
        val defaultSubjectTitle = if (useEnglish) "Teacher of English" else "معلم المادة"

        val base = if (useEnglish && !current.isEnglishTemplate) {
            current.copy(
                isEnglishTemplate = true,
                basmalah = "",
                showHeader = true,
                showFooter = true
            )
        } else if (!useEnglish && current.isEnglishTemplate) {
            current.copy(
                isEnglishTemplate = false,
                basmalah = basmalah.ifBlank { "بسم الله الرحمن الرحيم" },
                showHeader = true,
                showFooter = true
            )
        } else {
            current.copy(showHeader = true, showFooter = true)
        }

        return base.copy(
            basmalah = when {
                useEnglish -> basmalah.trim()
                basmalah.isNotBlank() -> basmalah.trim()
                else -> base.basmalah.ifBlank { "بسم الله الرحمن الرحيم" }
            },
            rightLine1 = rightLine1.trim().ifBlank { if (hasAnyHeaderInfo()) "" else base.rightLine1 },
            rightLine2 = rightLine2.trim().ifBlank { if (hasAnyHeaderInfo()) "" else base.rightLine2 },
            rightLine3 = rightLine3.trim().ifBlank { if (hasAnyHeaderInfo()) "" else base.rightLine3 },
            centerTitle = centerTitle.trim().ifBlank { base.centerTitle },
            centerYear = centerYear.trim().ifBlank { base.centerYear },
            leftLine1 = leftLine1.trim().ifBlank { base.leftLine1 },
            leftLine2 = leftLine2.trim().ifBlank { base.leftLine2 },
            leftLine3 = leftLine3.trim().ifBlank { base.leftLine3 },
            memberTeacherTitle = memberTeacherTitle.trim().ifBlank {
                if (memberTeacherName.isNotBlank()) defaultMemberTitle else base.memberTeacherTitle
            },
            memberTeacherName = memberTeacherName.trim().ifBlank { base.memberTeacherName },
            subjectTeacherTitle = subjectTeacherTitle.trim().ifBlank {
                if (subjectTeacherName.isNotBlank()) defaultSubjectTitle else base.subjectTeacherTitle
            },
            subjectTeacherName = subjectTeacherName.trim().ifBlank { base.subjectTeacherName }
        )
    }
}

object AiPhotoToTextService {

    private val examPaperSchema = Schema.obj(
        properties = mapOf(
            "isEnglish" to Schema.boolean(
                description = "True if the exam paper is predominantly English; false if Arabic."
            ),
            "basmalah" to Schema.string(
                description = "Basmalah line at very top if present (e.g. 'بسم الله الرحمن الرحيم'); empty string for English exams or if absent."
            ),
            "rightLine1" to Schema.string(
                description = "Arabic top-right header line 1 (e.g. 'إدارة' or directorate), or English top-left class label (e.g. '6th class')."
            ),
            "rightLine2" to Schema.string(
                description = "Arabic top-right header line 2 (school name, e.g. 'مدرسة اليربوع'), or empty string if absent."
            ),
            "rightLine3" to Schema.string(
                description = "Arabic top-right header line 3 (stage, e.g. 'الابتدائية' or 'المتوسطة'), or empty string if absent."
            ),
            "centerTitle" to Schema.string(
                description = "Main exam title centered in header (e.g. 'أسئلة امتحانات نصف السنة' or 'Mid-Year Examination in English for Al-Yaraa')."
            ),
            "centerYear" to Schema.string(
                description = "Academic year or school subtitle centered below title (e.g. 'للعام الدراسي 2025-2026' or 'Primary School 2025-2026')."
            ),
            "leftLine1" to Schema.string(
                description = "Top-left (Arabic) or top-right (English) metadata line 1: grade/class or time (e.g. 'الصف: الخامس الابتدائي' or 'Time: 1:30')."
            ),
            "leftLine2" to Schema.string(
                description = "Metadata line 2: subject or date (e.g. 'المادة: اللغة العربية' or 'Date: Jan/2026')."
            ),
            "leftLine3" to Schema.string(
                description = "Metadata line 3: time/duration or round (e.g. 'الوقت: ساعة ونصف'). Empty string if absent."
            ),
            "memberTeacherTitle" to Schema.string(
                description = "Footer member teacher label if present (e.g. 'المعلم العضو' or 'Member of Teacher'). Empty string if absent."
            ),
            "memberTeacherName" to Schema.string(
                description = "Footer member teacher name only (without title prefix) if present. Empty string if absent."
            ),
            "subjectTeacherTitle" to Schema.string(
                description = "Footer subject teacher label if present (e.g. 'معلم المادة' or 'Teacher of English'). Empty string if absent."
            ),
            "subjectTeacherName" to Schema.string(
                description = "Footer subject teacher name only (without title prefix) if present. Empty string if absent."
            ),
            "bodyText" to Schema.string(
                description = "All exam notes and questions formatted cleanly for A4 printing (numbered Q1/س1, sub-questions أ/ب/A/B, marks, blanks as ........, NO header/footer metadata duplicated here)."
            )
        ),
        optionalProperties = listOf(
            "basmalah",
            "rightLine1", "rightLine2", "rightLine3",
            "centerTitle", "centerYear",
            "leftLine1", "leftLine2", "leftLine3",
            "memberTeacherTitle", "memberTeacherName",
            "subjectTeacherTitle", "subjectTeacherName"
        )
    )

    private val structuredSystemInstruction = content {
        text(
            """
            You are an expert Iraqi/Arabic and English school exam parser and layout organizer.
            Given a photo of an exam paper and/or raw exam text, extract EVERY detail and place it into its exact JSON field so it populates a real school A4 exam template automatically:

            1. Header fields (DO NOT duplicate these inside bodyText):
               - Arabic exam:
                 * basmalah: e.g. "بسم الله الرحمن الرحيم"
                 * rightLine1: directorate/admin label (e.g. "إدارة" or "مديرية تربية ...")
                 * rightLine2: school name (e.g. "مدرسة ...")
                 * rightLine3: school stage (e.g. "الابتدائية")
                 * centerTitle: exam title (e.g. "أسئلة امتحانات نصف السنة")
                 * centerYear: academic year / round (e.g. "للعام الدراسي 2025-2026")
                 * leftLine1: class/grade (e.g. "الصف: الخامس الابتدائي")
                 * leftLine2: subject (e.g. "المادة: اللغة العربية")
                 * leftLine3: time/duration (e.g. "الوقت: ساعة ونصف")
               - English exam:
                 * isEnglish = true, basmalah = ""
                 * rightLine1: class label on left side (e.g. "6th class")
                 * centerTitle: main title (e.g. "Mid-Year Examination in English for ...")
                 * centerYear: school / year subtitle (e.g. "Primary School 2025-2026")
                 * leftLine1: "Time: ..."
                 * leftLine2: "Date: ..."
                 * leftLine3: optional extra info (empty string if none)
            2. Footer fields (DO NOT duplicate these inside bodyText):
               - memberTeacherTitle & memberTeacherName (e.g. title="المعلم العضو", name="..." — omit placeholder dots if blank)
               - subjectTeacherTitle & subjectTeacherName (e.g. title="معلم المادة", name="..." — omit placeholder dots if blank)
            3. bodyText:
               - Clean, print-ready formatted exam instructions (ملاحظة / Note) and all questions numbered clearly (س1: / Q1:) with sub-questions (أ، ب / A, B), items (1. 2. 3.), marks, blanks as (........), and tables rendered cleanly row-by-row separated by |.
               - Preserve original language and every word/number accurately.
               - Do NOT include markdown stars (**), code fences (```), or explanations.
            4. If a field is NOT present in the source image/text, return "" (empty string) for that field. Do not invent school or teacher names.
            """.trimIndent()
        )
    }

    private fun buildStructuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = examPaperSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildStructuredConfig(ThinkingLevel.LOW),
            systemInstruction = structuredSystemInstruction
        )
    }

    private val fallbackStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildStructuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = structuredSystemInstruction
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

    /**
     * Parses a captured exam photo and/or raw pasted text into a complete StructuredExamPaper
     * with header, body questions, and footer teachers separated cleanly inside the app.
     */
    suspend fun parseAndArrangeExam(
        imagePath: String?,
        rawText: String,
        userCommand: String,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<StructuredExamPaper> {
        val cleanText = rawText.trim()
        val hasImage = !imagePath.isNullOrBlank()
        if (!hasImage && cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("التقط صورة أو اكتب/الصق نص الأسئلة أولاً."))
        }

        val bitmap = if (hasImage) {
            withContext(Dispatchers.IO) { loadOptimizedBitmap(imagePath!!) }
                ?: return Result.failure(IllegalArgumentException("تعذّر قراءة الصورة المحددة. جرّب التقاطها أو اختيارها مجدداً."))
        } else {
            null
        }

        val instruction = userCommand.trim().ifEmpty { AiExamFormatPreset.FULL_SCHOOL_AUTO.instruction }
        val payload: Content = content {
            if (bitmap != null) {
                image(bitmap)
            }
            if (cleanText.isNotEmpty()) {
                text("Raw exam text:\n$cleanText")
            }
            text("Teacher instructions:\n$instruction")
        }

        return try {
            onStatusUpdate("جاري قراءة البيانات وتوزيع الهوامش والأسئلة...")
            val rawJson = try {
                executeStructuredWithFallback(payload, onStatusUpdate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage.orEmpty()
                val isAppCheckError = msg.contains("403") || msg.contains("App Check", ignoreCase = true)
                if (!isAppCheckError) throw e

                // Retry once after forcing a fresh Firebase App Check token (fixes stale cached tokens).
                Log.w(TAG, "App Check error on first attempt; force-refreshing token and retrying", e)
                onStatusUpdate("جاري تحديث رمز التحقق وإعادة المحاولة...")
                val refreshErr = forceRefreshAppCheckToken()
                if (refreshErr != null) {
                    AppCheckDiagnostics.lastError = refreshErr
                }
                executeStructuredWithFallback(payload, onStatusUpdate)
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("لم يرجع الذكاء الاصطناعي بيانات. حاول مرة أخرى."))
            }

            val paper = parseStructuredExamJson(rawJson)
            if (paper.bodyText.isBlank() && !paper.hasAnyHeaderInfo() && !paper.hasAnyFooterInfo()) {
                Result.failure(IllegalStateException("تعذّر استخراج محتوى واضح. تأكد من وضوح الصورة أو النص."))
            } else {
                Result.success(paper)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Structured exam OCR timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة الاتصال. تحقّق من الإنترنت وأعد المحاولة."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured exam OCR failed", e)
            Result.failure(IllegalStateException(friendlyArabicError(e)))
        }
    }

    private suspend fun executeStructuredWithFallback(
        payload: Content,
        onStatusUpdate: (String) -> Unit
    ): String {
        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamJson(primaryStructuredModel, payload, onStatusUpdate)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary structured model timed out; falling back", e)
            onStatusUpdate("جاري المحاولة عبر النموذج الأسرع...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamJson(fallbackStructuredModel, payload, onStatusUpdate)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary structured model transient error; falling back", e)
            onStatusUpdate("جاري المحاولة عبر النموذج الأسرع...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamJson(fallbackStructuredModel, payload, onStatusUpdate)
            }
        }
    }

    private suspend fun forceRefreshAppCheckToken(): String? = suspendCoroutine { cont ->
        try {
            FirebaseAppCheck.getInstance()
                .getAppCheckToken(true)
                .addOnSuccessListener {
                    cont.resume(null)
                }
                .addOnFailureListener { err ->
                    cont.resume(err.localizedMessage ?: err.javaClass.simpleName)
                }
        } catch (e: Exception) {
            cont.resume(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    private suspend fun streamJson(
        model: GenerativeModel,
        payload: Content,
        onStatusUpdate: (String) -> Unit
    ): String {
        val buffer = StringBuilder()
        var announcedReceiving = false
        model.generateContentStream(payload).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                if (!announcedReceiving) {
                    announcedReceiving = true
                    onStatusUpdate("جاري ترتيب الترويسة والأسئلة والتذييل...")
                }
            }
        }
        return buffer.toString()
    }

    internal fun parseStructuredExamJson(rawJson: String): StructuredExamPaper {
        val obj = JSONObject(rawJson)
        return StructuredExamPaper(
            isEnglish = obj.optBoolean("isEnglish", false),
            basmalah = obj.optString("basmalah", "").trim(),
            rightLine1 = obj.optString("rightLine1", "").trim(),
            rightLine2 = obj.optString("rightLine2", "").trim(),
            rightLine3 = obj.optString("rightLine3", "").trim(),
            centerTitle = obj.optString("centerTitle", "").trim(),
            centerYear = obj.optString("centerYear", "").trim(),
            leftLine1 = obj.optString("leftLine1", "").trim(),
            leftLine2 = obj.optString("leftLine2", "").trim(),
            leftLine3 = obj.optString("leftLine3", "").trim(),
            memberTeacherTitle = obj.optString("memberTeacherTitle", "").trim(),
            memberTeacherName = obj.optString("memberTeacherName", "").trim(),
            subjectTeacherTitle = obj.optString("subjectTeacherTitle", "").trim(),
            subjectTeacherName = obj.optString("subjectTeacherName", "").trim(),
            bodyText = obj.optString("bodyText", "").trim()
        )
    }

    private fun friendlyArabicError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        return when {
            msg.contains("403") || msg.contains("App Check", ignoreCase = true) -> {
                val provider = AppCheckDiagnostics.activeProvider
                val tokenErr = AppCheckDiagnostics.lastError?.takeIf { it.isNotBlank() }
                buildString {
                    append("تعذّر التحقق من صلاحية Firebase App Check (403).")
                    append("\nالمزوّد: $provider")
                    if (tokenErr != null) append("\nسبب الرمز: ${tokenErr.take(140)}")
                    if (msg.isNotBlank()) append("\n${msg.trim().take(160)}")
                }
            }
            msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true) ->
                "لا يوجد اتصال بالإنترنت. تحقّق من الشبكة وأعد المحاولة."
            msg.isNotBlank() ->
                "تعذّر تحليل وترتيب الأسئلة: $msg"
            else ->
                "حدث خطأ أثناء التحليل. تأكد من وضوح الصورة أو النص وحاول مرة أخرى."
        }
    }

    fun createCameraTempFile(context: Context): File {
        val dir = File(context.cacheDir, "ai_camera").apply { if (!exists()) mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }
}
