package com.example.canvas

import android.util.Log
import com.example.util.ArabicAndMathSymbols
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiVoiceService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

sealed interface GeminiVoiceResult {
    data class Success(
        val command: VoiceCanvasCommand,
        val formattedText: String,
        val usedModel: String
    ) : GeminiVoiceResult

    data class Error(val message: String) : GeminiVoiceResult
}

object GeminiVoiceCommandService {

    private val voiceCommandSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf("FRACTION", "ANGLE", "SHAPE", "ROOT", "DIVIDER", "TEXT"),
                description = "The canvas action requested by the teacher."
            ),
            "formattedText" to Schema.string(
                description = "Clean Arabic or English exam text with proper Arabic punctuation (، ؛ ؟ : . ! ( )) and spoken diacritics (َ ُ ِ ْ ّ ً ٌ ٍ ٰ ٓ) applied directly to preceding letters."
            ),
            "numerator" to Schema.string(description = "Fraction numerator when action is FRACTION"),
            "denominator" to Schema.string(description = "Fraction denominator when action is FRACTION"),
            "radicand" to Schema.string(description = "Value inside root when action is ROOT"),
            "rootIndex" to Schema.string(description = "Optional root index (e.g. 3 for cubic root) when action is ROOT"),
            "angleDegrees" to Schema.double(description = "Angle measurement in degrees (5..355) when action is ANGLE"),
            "shapeKind" to Schema.enumeration(
                values = listOf(
                    "LINE",
                    "RAY",
                    "PARALLEL_LINES",
                    "PERPENDICULAR_LINES",
                    "INTERSECTING_LINES",
                    "TRIANGLE",
                    "SQUARE",
                    "RECTANGLE",
                    "CIRCLE"
                ),
                description = "Geometric shape kind when action is SHAPE"
            ),
            "label" to Schema.string(
                description = "Optional label/measurement displayed on the angle or shape (empty string when blank/no number is requested)."
            ),
            "showLabel" to Schema.boolean(
                description = "False when user requests بدون رقم / بدون قياس / فارغ / بلا رقم / بدون كتابة; true otherwise."
            ),
            "isArabicRtl" to Schema.boolean(
                description = "True for Arabic RTL root notation, false for standard LTR."
            )
        ),
        optionalProperties = listOf(
            "numerator",
            "denominator",
            "radicand",
            "rootIndex",
            "angleDegrees",
            "shapeKind",
            "label",
            "showLabel",
            "isArabicRtl"
        )
    )

    private val systemInstructionContent = content {
        text(
            """
            You are an expert Iraqi/Arabic school exam assistant converting teacher speech transcripts into structured canvas actions.
            Return ONLY JSON matching the provided schema.

            Rules:
            1. Spoken Arabic punctuation words MUST become actual punctuation attached to the previous word with NO space before punctuation:
               - فاصلة / فاصله / فارزة / فارزه -> ،
               - فاصلة منقوطة / فارزة منقوطة -> ؛
               - علامة استفهام -> ؟
               - نقطتان / نقطتين / نقطتان رأسيتان -> :
               - نقطة / نقطه -> .
               - علامة تعجب -> !
               - قوس مفتوح / افتح قوس -> (
               - قوس مغلق / أغلق قوس / سكر قوس -> )
            2. Spoken Arabic diacritics (الحركات الإعرابية) MUST become combining Unicode marks attached directly to the preceding letter with NO space before them:
               - فتحة / فتحه -> \u064E
               - ضمة / ضمه -> \u064F
               - كسرة / كسره -> \u0650
               - سكون -> \u0652
               - شدة / شده -> \u0651
               - شدة وفتحة / شدة مع فتحة -> \u0651\u064E
               - شدة وضمة / شدة مع ضمة -> \u0651\u064F
               - شدة وكسرة / شدة مع كسرة -> \u0651\u0650
               - تنوين فتح -> \u064B
               - تنوين ضم -> \u064C
               - تنوين كسر -> \u064D
               - مدة -> \u0653
               - ألف خنجرية -> \u0670
            3. Actions:
               - FRACTION: e.g. "كسر ثلاثة على خمسة", "٣/٤", "ثلاثة أرباع", "نصف", "ربع". Fill numerator & denominator.
               - ANGLE: e.g. "زاوية ٤٥", "زاوية قائمة بدون رقم", "زاوية س", "زاوية منفرجة".
                 If user asks for no number/blank ("بدون رقم", "بدون قياس", "بلا رقم", "فارغة", "فاضية", "بدون كتابة"), set showLabel=false and label="".
                 Otherwise set showLabel=true and label to e.g. "٤٥°" or "س°".
               - SHAPE: Distinguish SQUARE ("مربع") from RECTANGLE ("مستطيل"). Also support TRIANGLE ("مثلث"), CIRCLE ("دائرة"), LINE ("خط مستقيم"), RAY ("شعاع"), PARALLEL_LINES ("متوازيان"), PERPENDICULAR_LINES ("متعامدان"), INTERSECTING_LINES ("متقاطعان").
                 If user asks for no number/blank ("بدون رقم", "بدون قياس", "فارغ", "بدون كتابة"), set showLabel=false and label="".
                 Otherwise put the spoken label/measurement in label (e.g. "أ ب ج", "٥ سم", "س") and showLabel=true (or if no label was spoken at all, set showLabel=false and label="").
               - ROOT: e.g. "جذر ١٤٤", "جذر تكعيبي ٢٧". Fill radicand, optional rootIndex, isArabicRtl.
               - DIVIDER: e.g. "خط فاصل", "سطر فاصل".
               - TEXT: For normal exam questions/sentences OR standalone spoken diacritics/punctuation. Put the clean corrected text in formattedText.
            4. Match digits automatically to the writing language: use Arabic-Indic digits (٠-٩) when writing in Arabic and Western English digits (0-9) when writing in English. Convert spoken number words (e.g. "رقم واحد" -> "رقم ١", "number one" -> "number 1") accurately.
            5. Keep Arabic wording natural and accurate for primary/secondary Iraqi exam papers; do not invent extra sentences.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = voiceCommandSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstructionContent
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstructionContent
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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

    private suspend fun runStreamingWithFallback(prompt: String): Pair<String, String> {
        try {
            val json = withTimeout(PRIMARY_TIMEOUT_MS) {
                streamJson(primaryModel, prompt)
            }
            return json to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) transient failure; falling back", e)
        }

        val fallbackJson = withTimeout(FALLBACK_TIMEOUT_MS) {
            streamJson(fallbackModel, prompt)
        }
        return fallbackJson to FALLBACK_MODEL
    }

    private suspend fun streamJson(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }

    suspend fun analyzeSpeech(
        rawTranscript: String,
        englishDigits: Boolean,
        textOnlyMode: Boolean = false
    ): GeminiVoiceResult {
        val cleanInput = rawTranscript.trim()
        if (cleanInput.isEmpty()) {
            return GeminiVoiceResult.Error("لا يوجد نص لتحليله.")
        }

        val effectiveEnglishDigits = VoiceExamCommandParser.isEnglishWritingContext(
            cleanInput,
            fallbackEnglish = englishDigits
        )
        val digitHint = if (effectiveEnglishDigits) "Western English digits (0-9)" else "Arabic-Indic digits (٠-٩)"
        val modeHint = if (textOnlyMode) {
            "MODE: TEXT_ONLY. Always return action=TEXT and format punctuation and diacritics accurately in formattedText."
        } else {
            "MODE: EXAM_COMMAND. Detect FRACTION, ANGLE, SHAPE, ROOT, DIVIDER, or TEXT."
        }
        val prompt = "$modeHint\nDigit style: $digitHint\nSpeech transcript:\n$cleanInput"

        return try {
            val (jsonString, usedModel) = runStreamingWithFallback(prompt)
            if (jsonString.isBlank()) {
                return GeminiVoiceResult.Error("لم يتم استلام استجابة، حاول مرة أخرى.")
            }
            val parsed = parseStructuredJson(
                rawJson = jsonString,
                fallbackRawTranscript = cleanInput,
                englishDigits = effectiveEnglishDigits,
                forceTextOnly = textOnlyMode
            )
            val displayFormatted = when (parsed) {
                is VoiceCanvasCommand.InsertText -> parsed.text
                else -> jsonStringOptString(jsonString, "formattedText")
                    .ifBlank { VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(cleanInput) }
            }
            GeminiVoiceResult.Success(
                command = parsed,
                formattedText = displayFormatted,
                usedModel = usedModel
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice analysis timed out", e)
            GeminiVoiceResult.Error("انتهت مهلة الاتصال. تحقّق من الإنترنت وأعد المحاولة.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice analysis failed", e)
            GeminiVoiceResult.Error(e.localizedMessage ?: "تعذّر تحليل الصوت.")
        }
    }

    suspend fun polishArabicText(
        rawTranscript: String,
        englishDigits: Boolean
    ): GeminiVoiceResult = analyzeSpeech(
        rawTranscript = rawTranscript,
        englishDigits = englishDigits,
        textOnlyMode = true
    )

    /**
     * Silent background assistant refining dictated phrases and matching digit script to writing language.
     * Safely returns null if offline or unchanged so it never blocks typing.
     */
    suspend fun polishKeyboardDictationChunk(
        phrase: String,
        englishDigits: Boolean
    ): String? {
        val clean = phrase.trim()
        if (clean.length < 4) return null
        val autoEnglish = VoiceExamCommandParser.isEnglishWritingContext(clean, fallbackEnglish = englishDigits)
        return when (val result = polishArabicText(clean, autoEnglish)) {
            is GeminiVoiceResult.Success -> {
                val polished = result.formattedText.trim()
                if (polished.isNotEmpty() && polished != clean) {
                    formatDigits(polished, autoEnglish)
                } else {
                    null
                }
            }
            is GeminiVoiceResult.Error -> null
        }
    }

    private fun jsonStringOptString(rawJson: String, key: String): String {
        return try {
            JSONObject(rawJson).optString(key, "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Pure JSON decoder (safe for direct JVM unit tests without Android framework dependencies).
     */
    internal fun parseStructuredJson(
        rawJson: String,
        fallbackRawTranscript: String,
        englishDigits: Boolean,
        forceTextOnly: Boolean = false
    ): VoiceCanvasCommand {
        val obj = JSONObject(rawJson)
        val rawFormatted = obj.optString("formattedText", "").trim()
        val formattedText = if (rawFormatted.isNotEmpty()) {
            VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(rawFormatted)
        } else {
            VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(fallbackRawTranscript)
        }

        if (forceTextOnly) {
            return VoiceCanvasCommand.InsertText(formattedText)
        }

        return when (obj.optString("action", "TEXT").uppercase()) {
            "FRACTION" -> {
                val n = obj.optString("numerator", "").trim()
                val d = obj.optString("denominator", "").trim()
                if (n.isNotEmpty() && d.isNotEmpty()) {
                    VoiceCanvasCommand.InsertFraction(
                        numerator = formatDigits(n, englishDigits),
                        denominator = formatDigits(d, englishDigits)
                    )
                } else {
                    VoiceExamCommandParser.parse(fallbackRawTranscript, englishDigits)
                }
            }

            "ANGLE" -> {
                val deg = obj.optDouble("angleDegrees", 45.0).toFloat().coerceIn(5f, 355f)
                val showLabel = if (obj.has("showLabel")) obj.optBoolean("showLabel", true) else true
                val rawLabel = obj.optString("label", "").trim()
                val finalLabel = if (!showLabel || rawLabel.isEmpty()) {
                    if (showLabel) formatDigits("${deg.toInt()}°", englishDigits) else ""
                } else {
                    formatDigits(rawLabel, englishDigits)
                }
                VoiceCanvasCommand.InsertAngle(
                    degrees = deg,
                    label = if (showLabel) finalLabel else "",
                    showLabel = showLabel && finalLabel.isNotEmpty()
                )
            }

            "SHAPE" -> {
                val kindName = obj.optString("shapeKind", ExamShapeKind.TRIANGLE.name)
                val kind = try {
                    ExamShapeKind.valueOf(kindName)
                } catch (_: Exception) {
                    ExamShapeKind.TRIANGLE
                }
                val rawLabel = obj.optString("label", "").trim()
                val hasShowLabel = obj.has("showLabel")
                val requestedShowLabel = if (hasShowLabel) obj.optBoolean("showLabel", rawLabel.isNotEmpty()) else rawLabel.isNotEmpty()
                val cleanLabel = if (requestedShowLabel && rawLabel.isNotEmpty()) {
                    formatDigits(VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(rawLabel), englishDigits)
                } else {
                    ""
                }
                VoiceCanvasCommand.InsertShape(
                    kind = kind,
                    label = cleanLabel,
                    showLabel = requestedShowLabel && cleanLabel.isNotEmpty()
                )
            }

            "ROOT" -> {
                val rad = obj.optString("radicand", "").trim()
                val idx = obj.optString("rootIndex", "").trim()
                val isRtl = if (obj.has("isArabicRtl")) obj.optBoolean("isArabicRtl", !englishDigits) else !englishDigits
                if (rad.isNotEmpty()) {
                    VoiceCanvasCommand.InsertRoot(
                        radicand = formatDigits(rad, englishDigits),
                        index = if (idx.isNotEmpty()) formatDigits(idx, englishDigits) else "",
                        isArabicRtl = isRtl
                    )
                } else {
                    VoiceExamCommandParser.parse(fallbackRawTranscript, englishDigits)
                }
            }

            "DIVIDER" -> VoiceCanvasCommand.InsertDivider

            else -> VoiceCanvasCommand.InsertText(formattedText)
        }
    }

    private fun formatDigits(text: String, englishDigits: Boolean): String {
        return if (englishDigits) {
            ArabicAndMathSymbols.toEnglishNumerals(text)
        } else {
            ArabicAndMathSymbols.toArabicNumerals(text)
        }
    }
}
