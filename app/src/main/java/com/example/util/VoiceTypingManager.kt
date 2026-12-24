package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceLanguage(val code: String, val labelAr: String, val labelEn: String) {
    ARABIC("ar", "العربية", "Arabic"),
    ARABIC_IQ("ar-IQ", "العربية (العراق)", "Arabic (Iraq)"),
    ARABIC_SA("ar-SA", "العربية (السعودية)", "Arabic (Saudi)"),
    ENGLISH("en-US", "English", "English (US)")
}

data class VoiceState(
    val isListening: Boolean = false,
    val text: String = "",
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val selectedLanguage: VoiceLanguage = VoiceLanguage.ARABIC
)

class VoiceTypingManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context) ||
            findPreferredRecognitionComponent() != null ||
            hasRecognizeSpeechActivity()
    }

    fun hasRecognizeSpeechActivity(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return resolveActivities(intent).isNotEmpty()
    }

    fun setLanguage(language: VoiceLanguage) {
        _state.value = _state.value.copy(selectedLanguage = language)
    }

    fun buildRecognizeActivityIntent(): Intent {
        val langCode = _state.value.selectedLanguage.code
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (langCode.startsWith("ar")) "تكلّم الآن بالعربية..." else "Speak now..."
            )
        }
    }

    private fun buildRecognizerIntent(): Intent {
        val langCode = _state.value.selectedLanguage.code
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            // Note: EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE takes a Boolean (passing a String breaks some recognizers)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 5000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveActivities(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }

    @Suppress("DEPRECATION")
    private fun findPreferredRecognitionComponent(): ComponentName? {
        return try {
            val serviceIntent = Intent(RecognitionService.SERVICE_INTERFACE)
            val services = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentServices(
                    serviceIntent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                context.packageManager.queryIntentServices(serviceIntent, 0)
            }
            if (services.isEmpty()) return null

            // Prefer Google Speech Services (com.google.android.tts / googlequicksearchbox / google.android.as)
            val preferred = services.firstOrNull {
                val pkg = it.serviceInfo.packageName.lowercase()
                pkg.contains("google.android.tts") || pkg.contains("googlequicksearchbox")
            } ?: services.firstOrNull {
                it.serviceInfo.packageName.lowercase().contains("google")
            } ?: services.firstOrNull()

            preferred?.let {
                ComponentName(it.serviceInfo.packageName, it.serviceInfo.name)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun startListening(onTextRecognized: (String) -> Unit) {
        val runOnMain = Runnable {
            startListeningOnMain(onTextRecognized)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    private fun startListeningOnMain(onTextRecognized: (String) -> Unit) {
        val component = findPreferredRecognitionComponent()
        if (!SpeechRecognizer.isRecognitionAvailable(context) && component == null) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "خدمة التعرف على الصوت غير مفعّلة في الجهاز. جرّب زر المسجل الصوتي لـ Google أدناه."
            )
            return
        }

        destroyRecognizerOnMain()

        try {
            speechRecognizer = if (component != null) {
                SpeechRecognizer.createSpeechRecognizer(context, component)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }

            val intent = buildRecognizerIntent()

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        errorMessage = null,
                        partialText = ""
                    )
                }

                override fun onBeginningOfSpeech() {
                    _state.value = _state.value.copy(isListening = true, errorMessage = null)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    _state.value = _state.value.copy(rmsDb = rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    val rescuedPartial = _state.value.partialText.trim()
                    if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                        rescuedPartial.isNotEmpty()
                    ) {
                        _state.value = _state.value.copy(
                            isListening = false,
                            text = rescuedPartial,
                            partialText = "",
                            errorMessage = null
                        )
                        onTextRecognized(rescuedPartial)
                        return
                    }

                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون، تأكد من عدم استخدامه في تطبيق آخر."
                        SpeechRecognizer.ERROR_CLIENT -> "حدث انقطاع في خدمة الصوت، جرّب زر Google الصوتي أدناه."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى منح إذن استخدام الميكروفون."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تعذر الاتصال بخدمة التعرف الصوتي عبر الإنترنت."
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم سماع كلام واضح. تحدّث بصوت أوضح أو جرّب زر Google الصوتي أدناه."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "خدمة الصوت مشغولة حالياً، أعد المحاولة بعد لحظة."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم يتم اكتشاف صوت، اضغط على الميكروفون وتحدّث مباشرة."
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "حزمة اللغة المختارة غير متوفرة، جرّب اختيار (العربية) أو زر Google الصوتي."
                        else -> "تعذر التعرف على الصوت ($error)، يمكنك استخدام زر Google الصوتي أدناه."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = message
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val resultText = matches?.firstOrNull { !it.isNullOrBlank() }?.trim()
                        ?: _state.value.partialText.trim()
                    _state.value = _state.value.copy(
                        isListening = false,
                        text = resultText,
                        partialText = "",
                        errorMessage = null
                    )
                    if (resultText.isNotBlank()) {
                        onTextRecognized(resultText)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull { !it.isNullOrBlank() } ?: return
                    _state.value = _state.value.copy(partialText = partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            _state.value = _state.value.copy(
                isListening = true,
                errorMessage = null,
                partialText = ""
            )
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "تعذر بدء التسجيل المباشر (${e.localizedMessage ?: "خطأ غير متوقع"})، جرّب زر Google الصوتي أدناه."
            )
        }
    }

    private fun destroyRecognizerOnMain() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        val runOnMain = Runnable {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            destroyRecognizerOnMain()
            _state.value = _state.value.copy(isListening = false)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}
