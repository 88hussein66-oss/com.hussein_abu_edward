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

private val voiceCommandExamples = listOf(
    "كسر ثلاثة على خمسة",
    "زاوية ٦٠",
    "زاوية قائمة بدون رقم",
    "زاوية س",
    "مثلث أ ب ج",
    "دائرة",
    "مستقيمان متوازيان",
    "جذر ١٤٤",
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

    fun appendRecognized(text: String) {
        val clean = text.trim()
        if (clean.isNotEmpty()) {
            recognizedAccumulator = if (recognizedAccumulator.isBlank()) clean else "$recognizedAccumulator $clean"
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
        onDispose { voiceManager.stopListening() }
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

    val displayText = when {
        voiceState.partialText.isNotBlank() && recognizedAccumulator.isNotBlank() ->
            "$recognizedAccumulator ${voiceState.partialText}"
        voiceState.partialText.isNotBlank() -> voiceState.partialText
        recognizedAccumulator.isNotBlank() -> recognizedAccumulator
        else -> ""
    }.trim()

    val parsedCommand = remember(displayText, englishDigits, textOnlyMode) {
        if (textOnlyMode || displayText.isBlank()) null
        else VoiceExamCommandParser.parse(displayText, englishDigits)
    }

    Dialog(onDismissRequest = {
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
                        text = if (textOnlyMode) "إملاء صوتي للنص" else "الإدخال الصوتي الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = {
                        voiceManager.stopListening()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                // Online / Offline / Auto mode chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VoiceRecognitionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = voiceState.mode == mode,
                            onClick = {
                                voiceManager.setMode(mode)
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
                        displayText.isNotBlank() -> "تم التقاط الصوت — يمكنك المتابعة أو التنفيذ"
                        else -> "اضغط الميكروفون وتحدّث بالعربية"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (voiceState.isListening) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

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

                // Live Recognized Text Preview
                if (displayText.isNotBlank()) {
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
                                text = displayText,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Live Smart Command Detection Badge
                if (parsedCommand != null && parsedCommand !is VoiceCanvasCommand.InsertText) {
                    Spacer(modifier = Modifier.height(8.dp))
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
                                text = "أمر مكتشف: ${parsedCommand.summaryAr()}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Quick tappable command examples (great for discovery & testing)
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
                                        recognizedAccumulator = example
                                        voiceManager.stopListening()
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
                if (displayText.isNotBlank() && parsedCommand != null && parsedCommand !is VoiceCanvasCommand.InsertText) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onInsertRawText(displayText)
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إدراج كنص", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onExecuteCommand(parsedCommand)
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
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                if (displayText.isNotBlank()) {
                                    if (textOnlyMode) {
                                        onInsertRawText(displayText)
                                    } else {
                                        onExecuteCommand(VoiceExamCommandParser.parse(displayText, englishDigits))
                                    }
                                }
                                voiceManager.stopListening()
                                onDismiss()
                            },
                            enabled = displayText.isNotBlank(),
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
