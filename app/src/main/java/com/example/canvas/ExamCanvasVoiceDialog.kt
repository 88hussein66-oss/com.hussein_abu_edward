package com.example.canvas

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.util.VoiceLanguage
import com.example.util.VoiceRecognitionMode
import com.example.util.VoiceTypingManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val voiceCommandExamples = listOf(
    "مربع بدون رقم",
    "مربع ٥ سم",
    "مثلث أ ب ج",
    "زاوية ٤٥",
    "زاوية قائمة بدون رقم",
    "كسر ثلاثة على خمسة",
    "جذر ١٤٤",
    "فاصلة",
    "فتحة",
    "مستقيمان متوازيان",
    "خط فاصل"
)

@Composable
fun SmartVoiceDialog(
    englishDigits: Boolean,
    textOnlyMode: Boolean = false,
    onExecuteCommand: (VoiceCanvasCommand) -> Unit,
    onInsertRawText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voiceManager = remember(context) { VoiceTypingManager(context.applicationContext) }
    val voiceState by voiceManager.state.collectAsState()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var recognizedAccumulator by remember { mutableStateOf("") }
    var useGeminiAi by remember { mutableStateOf(voiceManager.isNetworkConnected()) }
    var isAnalyzingWithAi by remember { mutableStateOf(false) }
    var aiErrorMessage by remember { mutableStateOf<String?>(null) }
    var aiResultCommand by remember { mutableStateOf<VoiceCanvasCommand?>(null) }
    var aiFormattedText by remember { mutableStateOf<String?>(null) }
    var aiJob by remember { mutableStateOf<Job?>(null) }

    fun cancelAiJob() {
        aiJob?.cancel()
        aiJob = null
        isAnalyzingWithAi = false
    }

    fun triggerGeminiAnalysis(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        if (!voiceManager.isNetworkConnected()) {
            aiErrorMessage = "لا يوجد اتصال بالإنترنت لتحليل Gemini — يعمل الوضع المحلي الآن."
            return
        }
        cancelAiJob()
        aiErrorMessage = null
        isAnalyzingWithAi = true
        aiJob = scope.launch {
            val result = if (textOnlyMode) {
                GeminiVoiceCommandService.polishArabicText(clean, englishDigits)
            } else {
                GeminiVoiceCommandService.analyzeSpeech(clean, englishDigits, textOnlyMode = false)
            }
            isAnalyzingWithAi = false
            when (result) {
                is GeminiVoiceResult.Success -> {
                    aiResultCommand = result.command
                    aiFormattedText = result.formattedText
                    aiErrorMessage = null
                }
                is GeminiVoiceResult.Error -> {
                    aiErrorMessage = result.message
                }
            }
        }
    }

    fun appendRecognized(text: String) {
        val clean = VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(text)
        if (clean.isNotEmpty()) {
            val first = clean.first()
            val attachDirectly = VoiceExamCommandParser.isCombiningDiacritic(first) ||
                VoiceExamCommandParser.isTrailingPunctuation(first)
            val updated = when {
                recognizedAccumulator.isBlank() -> clean
                attachDirectly -> "${recognizedAccumulator.trimEnd()}$clean"
                else -> "$recognizedAccumulator $clean"
            }
            recognizedAccumulator = updated
            aiResultCommand = null
            aiFormattedText = null
            if (useGeminiAi && voiceState.mode != VoiceRecognitionMode.OFFLINE && voiceManager.isNetworkConnected()) {
                triggerGeminiAnalysis(updated)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            voiceManager.startListening { appendRecognized(it) }
        }
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull { !it.isNullOrBlank() }
            if (!best.isNullOrBlank()) {
                voiceManager.clearError()
                appendRecognized(best)
            }
        }
    }

    LaunchedEffect(Unit) {
        voiceManager.clearError()
        if (hasPermission) {
            voiceManager.startListening { appendRecognized(it) }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cancelAiJob()
            voiceManager.stopListening()
        }
    }

    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(voiceState.isListening) {
        if (voiceState.isListening) {
            scaleAnim.animateTo(
                targetValue = 1.18f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            scaleAnim.snapTo(1f)
        }
    }

    val rawDisplayText = when {
        voiceState.partialText.isNotBlank() && recognizedAccumulator.isNotBlank() ->
            "$recognizedAccumulator ${voiceState.partialText}"
        voiceState.partialText.isNotBlank() -> voiceState.partialText
        recognizedAccumulator.isNotBlank() -> recognizedAccumulator
        else -> ""
    }.trim()

    val formattedDisplayText = remember(rawDisplayText, aiFormattedText) {
        val aiText = aiFormattedText
        if (!aiText.isNullOrBlank() && voiceState.partialText.isBlank()) {
            aiText
        } else {
            VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(rawDisplayText)
        }
    }

    val effectiveCommand = remember(formattedDisplayText, englishDigits, textOnlyMode, aiResultCommand, voiceState.partialText) {
        when {
            textOnlyMode || formattedDisplayText.isBlank() -> null
            aiResultCommand != null && voiceState.partialText.isBlank() -> aiResultCommand
            else -> VoiceExamCommandParser.parse(formattedDisplayText, englishDigits)
        }
    }

    Dialog(onDismissRequest = {
        cancelAiJob()
        voiceManager.stopListening()
        onDismiss()
    }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (textOnlyMode) "إملاء صوتي ذكي للنص" else "الإدخال الصوتي الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = {
                        cancelAiJob()
                        voiceManager.stopListening()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                // Online / Offline / Auto mode + Gemini AI toggle chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = useGeminiAi,
                        onClick = {
                            useGeminiAi = !useGeminiAi
                            aiErrorMessage = null
                            if (useGeminiAi && rawDisplayText.isNotBlank() && voiceState.mode != VoiceRecognitionMode.OFFLINE) {
                                triggerGeminiAnalysis(rawDisplayText)
                            } else if (!useGeminiAi) {
                                cancelAiJob()
                                aiResultCommand = null
                                aiFormattedText = null
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("ذكاء Gemini", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("voice_gemini_toggle_chip")
                    )
                    VoiceRecognitionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = voiceState.mode == mode,
                            onClick = {
                                voiceManager.setMode(mode)
                                if (mode == VoiceRecognitionMode.OFFLINE) {
                                    useGeminiAi = false
                                    cancelAiJob()
                                }
                                if (hasPermission) {
                                    voiceManager.startListening { appendRecognized(it) }
                                }
                            },
                            label = { Text(mode.labelAr, fontSize = 11.5.sp) }
                        )
                    }
                }

                // Language selection chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = voiceState.selectedLanguage == lang,
                            onClick = {
                                voiceManager.setLanguage(lang)
                                if (hasPermission) {
                                    voiceManager.startListening { appendRecognized(it) }
                                }
                            },
                            label = { Text(lang.labelAr, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Big Mic Button
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .scale(scaleAnim.value)
                        .clip(CircleShape)
                        .background(if (voiceState.isListening) Color(0xFFE11D48) else MaterialTheme.colorScheme.primary)
                        .testTag("voice_mic_button")
                        .clickable {
                            if (!hasPermission) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else if (voiceState.isListening) {
                                voiceManager.stopListening()
                            } else {
                                voiceManager.startListening { appendRecognized(it) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceState.isListening) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = "بدء أو إيقاف التسجيل الصوتي",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when {
                        !hasPermission -> "يرجى منح إذن الميكروفون للبدء"
                        voiceState.isListening -> "جارٍ الاستماع... تكلّم الآن"
                        isAnalyzingWithAi -> "جارٍ تحليل الأمر وتشكيل النص عبر Gemini..."
                        formattedDisplayText.isNotBlank() -> "تم التقاط الصوت — يمكنك المتابعة أو التنفيذ"
                        else -> "اضغط الميكروفون وتحدّث بالعربية"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (voiceState.isListening) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                if (isAnalyzingWithAi) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                }

                voiceState.statusHint?.let { hint ->
                    Text(
                        text = hint,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                voiceState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                aiErrorMessage?.let { aiErr ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = aiErr,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (voiceManager.hasRecognizeSpeechActivity()) {
                    TextButton(
                        onClick = {
                            voiceManager.stopListening()
                            try {
                                systemSpeechLauncher.launch(voiceManager.buildRecognizeActivityIntent())
                            } catch (_: Exception) {
                            }
                        }
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("التسجيل عبر مسجل Google مباشرة", fontSize = 12.sp)
                    }
                }

                // Live Recognized & Formatted Text Preview
                if (formattedDisplayText.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp, max = 115.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = formattedDisplayText,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!isAnalyzingWithAi && voiceManager.isNetworkConnected()) {
                        TextButton(
                            onClick = { triggerGeminiAnalysis(rawDisplayText) },
                            modifier = Modifier.testTag("voice_gemini_analyze_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("تحليل وتدقيق بـ Gemini", fontSize = 12.sp)
                        }
                    }
                }

                // Live Smart Command Detection Badge
                if (effectiveCommand != null && effectiveCommand !is VoiceCanvasCommand.InsertText) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (aiResultCommand != null) {
                                    "Gemini: ${effectiveCommand.summaryAr()}"
                                } else {
                                    "أمر مكتشف: ${effectiveCommand.summaryAr()}"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Quick tappable command examples
                if (!textOnlyMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "أمثلة أوامر صوتية (اضغط للتجربة السريعة):",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        voiceCommandExamples.forEach { example ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .clickable {
                                        voiceManager.stopListening()
                                        cancelAiJob()
                                        aiResultCommand = null
                                        aiFormattedText = null
                                        recognizedAccumulator = VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(example)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = example,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action buttons
                if (formattedDisplayText.isNotBlank() && effectiveCommand != null && effectiveCommand !is VoiceCanvasCommand.InsertText) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onInsertRawText(formattedDisplayText)
                                cancelAiJob()
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إدراج كنص", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onExecuteCommand(effectiveCommand)
                                cancelAiJob()
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("voice_execute_command_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("تنفيذ وإدراج", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                cancelAiJob()
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                if (formattedDisplayText.isNotBlank()) {
                                    if (textOnlyMode) {
                                        onInsertRawText(formattedDisplayText)
                                    } else {
                                        val cmd = aiResultCommand ?: VoiceExamCommandParser.parse(formattedDisplayText, englishDigits)
                                        onExecuteCommand(cmd)
                                    }
                                }
                                cancelAiJob()
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            enabled = formattedDisplayText.isNotBlank(),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("voice_insert_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إدراج")
                        }
                    }
                }
            }
        }
    }
}
