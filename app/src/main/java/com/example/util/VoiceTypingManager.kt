package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
    ARABIC("ar-IQ", "العربية (العراق)", "Arabic (Iraq)"),
    ARABIC_GENERAL("ar", "العربية", "Arabic"),
    ARABIC_SA("ar-SA", "العربية (السعودية)", "Arabic (Saudi)"),
    ENGLISH("en-US", "English", "English (US)")
}

enum class VoiceRecognitionMode(val labelAr: String) {
    AUTO("تلقائي"),
    ONLINE("أونلاين"),
    OFFLINE("بدون نت")
}

data class VoiceState(
    val isListening: Boolean = false,
    val text: String = "",
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val statusHint: String? = null,
    val selectedLanguage: VoiceLanguage = VoiceLanguage.ARABIC,
    val mode: VoiceRecognitionMode = VoiceRecognitionMode.AUTO,
    val isUsingOffline: Boolean = false
)

class VoiceTypingManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    fun isNetworkConnected(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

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

    fun setMode(mode: VoiceRecognitionMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    private fun resolvePreferOffline(): Boolean {
        return when (_state.value.mode) {
            VoiceRecognitionMode.AUTO -> !isNetworkConnected()
            VoiceRecognitionMode.ONLINE -> false
            VoiceRecognitionMode.OFFLINE -> true
        }
    }

    fun buildRecognizeActivityIntent(): Intent {
        val langCode = _state.value.selectedLanguage.code
        val preferOffline = resolvePreferOffline()
        val googlePkg = findGoogleSpeechPackage()
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            if (!googlePkg.isNullOrBlank()) {
                setPackage(googlePkg)
            }
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (langCode.startsWith("ar")) {
                    if (preferOffline) "تكلّم الآن (وضع بدون إنترنت)..." else "تكلّم الآن بالعربية..."
                } else {
                    "Speak now..."
                }
            )
        }
    }

    private fun buildRecognizerIntent(langCode: String, preferOffline: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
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

    private fun findGoogleSpeechPackage(): String? {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        val activities = resolveActivities(intent)
        return activities.firstOrNull {
            val pkg = it.activityInfo.packageName.lowercase()
            pkg.contains("googlequicksearchbox") || pkg.contains("google.android.tts")
        }?.activityInfo?.packageName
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

            val preferred = services.firstOrNull {
                val pkg = it.serviceInfo.packageName.lowercase()
                pkg.contains("googlequicksearchbox") || pkg.contains("google.android.tts")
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

    private fun fallbackArabicLanguage(currentCode: String): String? {
        return when (currentCode) {
            "ar-IQ" -> "ar-SA"
            "ar-SA" -> "ar"
            else -> null
        }
    }

    fun startListening(onTextRecognized: (String) -> Unit) {
        val preferOffline = resolvePreferOffline()
        val langCode = _state.value.selectedLanguage.code
        val runOnMain = Runnable {
            startListeningOnMain(
                langCode = langCode,
                preferOffline = preferOffline,
                allowOfflineFallback = !preferOffline,
                allowLanguageFallback = true,
                useDefaultService = false,
                onTextRecognized = onTextRecognized
            )
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    private fun startListeningOnMain(
        langCode: String,
        preferOffline: Boolean,
        allowOfflineFallback: Boolean,
        allowLanguageFallback: Boolean,
        useDefaultService: Boolean,
        onTextRecognized: (String) -> Unit
    ) {
        val component = if (useDefaultService) null else findPreferredRecognitionComponent()
        if (!SpeechRecognizer.isRecognitionAvailable(context) && component == null) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "خدمة التعرف على الصوت غير مفعّلة في الجهاز. استخدم زر مسجل Google مباشرة أدناه."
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

            val intent = buildRecognizerIntent(langCode, preferOffline)

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        errorMessage = null,
                        partialText = "",
                        isUsingOffline = preferOffline,
                        statusHint = if (preferOffline) {
                            "وضع بدون إنترنت مفعّل ($langCode)"
                        } else {
                            "متصل بالإنترنت — دقة عالية ($langCode)"
                        }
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

                    // 1. If online failed due to network, automatically retry in offline mode
                    if (allowOfflineFallback &&
                        (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT)
                    ) {
                        _state.value = _state.value.copy(
                            statusHint = "تعذّر الاتصال — يتم التحويل للوضع بدون إنترنت..."
                        )
                        startListeningOnMain(
                            langCode = fallbackArabicLanguage(langCode) ?: langCode,
                            preferOffline = true,
                            allowOfflineFallback = false,
                            allowLanguageFallback = allowLanguageFallback,
                            useDefaultService = useDefaultService,
                            onTextRecognized = onTextRecognized
                        )
                        return
                    }

                    // 2. If regional Arabic locale isn't installed offline, fall back ar-IQ -> ar-SA -> ar
                    val nextLang = fallbackArabicLanguage(langCode)
                    if (allowLanguageFallback &&
                        nextLang != null &&
                        (error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                            error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
                    ) {
                        startListeningOnMain(
                            langCode = nextLang,
                            preferOffline = preferOffline,
                            allowOfflineFallback = allowOfflineFallback,
                            allowLanguageFallback = true,
                            useDefaultService = useDefaultService,
                            onTextRecognized = onTextRecognized
                        )
                        return
                    }

                    // 3. If explicit Google component failed to bind, retry once with default service
                    if (!useDefaultService &&
                        component != null &&
                        (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
                    ) {
                        startListeningOnMain(
                            langCode = langCode,
                            preferOffline = preferOffline,
                            allowOfflineFallback = allowOfflineFallback,
                            allowLanguageFallback = allowLanguageFallback,
                            useDefaultService = true,
                            onTextRecognized = onTextRecognized
                        )
                        return
                    }

                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون."
                        SpeechRecognizer.ERROR_CLIENT -> "تعذر ربط خدمة الصوت المباشر، اضغط «مسجل Google مباشرة» أدناه."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى منح إذن استخدام الميكروفون."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "لا يوجد اتصال بالإنترنت، حمّل حزمة العربية للوضع بدون نت من إعدادات Google أو أعد المحاولة."
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التقاط كلام واضح، تكلّم بوضوح قرب الميكروفون."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "خدمة الصوت مشغولة حالياً، أعد المحاولة بعد لحظة."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم يتم اكتشاف صوت، اضغط الميكروفون وتحدّث مباشرة."
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            if (preferOffline) {
                                "حزمة اللغة العربية غير منزّلة للعمل بدون نت. فعّل الإنترنت أو نزّلها من إعدادات الصوت في Google."
                            } else {
                                "استخدم زر «مسجل Google مباشرة» للتعرف الفوري على العربية."
                            }
                        else -> "تعذر التعرف على الصوت ($error)، جرّب زر مسجل Google مباشرة أدناه."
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
                partialText = "",
                isUsingOffline = preferOffline
            )
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "تعذر بدء التسجيل المباشر (${e.localizedMessage ?: "خطأ غير متوقع"})، استخدم زر مسجل Google أدناه."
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
