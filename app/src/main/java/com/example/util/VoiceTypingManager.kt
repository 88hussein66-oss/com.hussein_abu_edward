package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceLanguage(val code: String, val labelAr: String, val labelEn: String) {
    ARABIC("ar-SA", "العربية (السعودية/العامة)", "Arabic"),
    ARABIC_EG("ar-EG", "العربية (مصر)", "Arabic (Egypt)"),
    ENGLISH("en-US", "الإنجليزية (US)", "English (US)"),
    ENGLISH_UK("en-GB", "الإنجليزية (UK)", "English (UK)")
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
    private val _state = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun setLanguage(language: VoiceLanguage) {
        _state.value = _state.value.copy(selectedLanguage = language)
    }

    fun startListening(onTextRecognized: (String) -> Unit) {
        if (!isAvailable()) {
            _state.value = _state.value.copy(
                errorMessage = "خاصية التعرف على الصوت غير متوفرة في هذا الجهاز."
            )
            return
        }

        stopListening()

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, _state.value.selectedLanguage.code)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, _state.value.selectedLanguage.code)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, _state.value.selectedLanguage.code)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        errorMessage = null,
                        partialText = ""
                    )
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _state.value = _state.value.copy(rmsDb = rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "خطأ في تسجيل الصوت"
                        SpeechRecognizer.ERROR_CLIENT -> "خطأ في الاتصال بتطبيق الصوت"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى منح إذن استخدام الميكروفون"
                        SpeechRecognizer.ERROR_NETWORK -> "يرجى التحقق من الاتصال بالإنترنت"
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التعرف على الكلمات، يرجى المحاولة ثانية"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "خدمة الصوت مشغولة"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهت مهلة التحدث بدون صوت"
                        else -> "حدث خطأ أثناء التعرف على الصوت ($error)"
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = message
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val resultText = matches?.firstOrNull() ?: ""
                    _state.value = _state.value.copy(
                        isListening = false,
                        text = resultText,
                        partialText = ""
                    )
                    if (resultText.isNotBlank()) {
                        onTextRecognized(resultText)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull() ?: ""
                    _state.value = _state.value.copy(partialText = partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            speechRecognizer?.startListening(intent)
            _state.value = _state.value.copy(isListening = true, errorMessage = null)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "تعذر بدء التسجيل: ${e.localizedMessage}"
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (e: Exception) {
            // ignore
        }
        _state.value = _state.value.copy(isListening = false)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}
