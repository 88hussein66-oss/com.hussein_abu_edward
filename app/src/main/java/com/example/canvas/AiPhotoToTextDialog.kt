package com.example.canvas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.ui.theme.CairoFontFamily
import kotlinx.coroutines.launch
import java.io.File

private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
private const val CHATGPT_URL = "https://chatgpt.com/"
private const val GEMINI_PACKAGE = "com.google.android.apps.bard"
private const val GEMINI_URL = "https://gemini.google.com/"

@Composable
fun AiPhotoToTextDialog(
    onStagePickedUri: (uri: Uri, onReady: (String) -> Unit) -> Unit,
    onInsertFormattedText: (text: String, replaceExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imagePath by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var selectedPreset by remember { mutableStateOf(AiExamFormatPreset.EXAM_STRUCTURED) }
    var customCommand by remember { mutableStateOf(AiExamFormatPreset.EXAM_STRUCTURED.instruction) }
    var extractedText by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraFile
        pendingCameraFile = null
        if (success && captured != null && captured.exists() && captured.length() > 0L) {
            imagePath = captured.absolutePath
            errorMessage = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onStagePickedUri(uri) { stagedPath ->
                imagePath = stagedPath
                errorMessage = null
            }
        }
    }

    fun launchCamera() {
        try {
            val file = AiPhotoToTextService.createCameraTempFile(context)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            errorMessage = "تعذّر فتح الكاميرا: ${e.localizedMessage ?: "تحقّق من صلاحيات الكاميرا"}"
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun pasteFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (clip.isNotEmpty()) {
            extractedText = clip
            errorMessage = null
            Toast.makeText(context, "تم لصق النص المنسوخ — يمكنك مراجعته وإدراجه", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "الحافظة فارغة حالياً", Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalAi(siteName: String, targetPackage: String, fallbackUrl: String) {
        val prompt = customCommand.trim().ifEmpty { selectedPreset.instruction }
        copyToClipboard("AI Exam Prompt", prompt)

        val file = imagePath?.let { File(it) }?.takeIf { it.exists() }
        val packageInstalled = try {
            context.packageManager.getPackageInfo(targetPackage, PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Exception) {
            false
        }

        if (file != null && packageInstalled) {
            try {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_TEXT, prompt)
                    setPackage(targetPackage)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(shareIntent)
                Toast.makeText(
                    context,
                    "تمت مشاركة الصورة ونسخ الأمر إلى $siteName — انسخ النتيجة وعد للّصق هنا",
                    Toast.LENGTH_LONG
                ).show()
                return
            } catch (_: Exception) {
                // Fall back to opening the web URL below
            }
        }

        try {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
            context.startActivity(viewIntent)
            val msg = if (file != null) {
                "تم نسخ الأمر وفتح $siteName — أرفق الصورة والصق الأمر ثم انسخ النص المرتب"
            } else {
                "تم نسخ الأمر وفتح $siteName — الصق الأمر أو ارفع صورتك هناك"
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح المتصفح", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 760.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحويل الصورة إلى أسئلة منسقة",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "باستخدام Gemini المباشر أو موقعي ChatGPT و Gemini",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { if (!isProcessing) onDismiss() },
                            modifier = Modifier.testTag("ai_dialog_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Step 1: Capture / Pick photo
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { launchCamera() },
                                enabled = !isProcessing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_camera_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("التقاط صورة", fontFamily = CairoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_gallery_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("من المعرض", fontFamily = CairoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Image preview
                        val currentPath = imagePath
                        if (currentPath != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = File(currentPath),
                                    contentDescription = "الصورة المختارة لتحويلها إلى نص",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                )
                                IconButton(
                                    onClick = { imagePath = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = Color.White)
                                }
                            }
                        }

                        // Step 2: Command presets
                        Text(
                            text = "أمر التحويل والتنسيق:",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiExamFormatPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = {
                                        selectedPreset = preset
                                        customCommand = preset.instruction
                                    },
                                    label = {
                                        Text(
                                            text = preset.title,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customCommand,
                            onValueChange = { customCommand = it },
                            label = { Text("الأمر المرسل للذكاء الاصطناعي", fontFamily = CairoFontFamily) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        // Direct Gemini Extraction Button
                        Button(
                            onClick = {
                                val targetPath = imagePath
                                if (targetPath == null) {
                                    errorMessage = "التقط صورة أو اختر صورة من المعرض أولاً."
                                    return@Button
                                }
                                isProcessing = true
                                errorMessage = null
                                extractedText = ""
                                scope.launch {
                                    val result = AiPhotoToTextService.extractAndFormatFromImage(
                                        imagePath = targetPath,
                                        userCommand = customCommand,
                                        onPartialText = { partial -> extractedText = partial }
                                    )
                                    isProcessing = false
                                    result.onSuccess { final ->
                                        extractedText = final
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "تعذّر تحويل الصورة."
                                    }
                                }
                            },
                            enabled = !isProcessing && imagePath != null,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ai_gemini_extract_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري قراءة الصورة وتنسيقها...", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تحويل وترتيب مباشر بـ Gemini", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }

                        // External AI Sites Section: ChatGPT & Gemini
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "أو افتح مواقع الذكاء الاصطناعي (ينسخ الأمر ويشارك الصورة تلقائياً):",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { openExternalAi("ChatGPT", CHATGPT_PACKAGE, CHATGPT_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("ai_open_chatgpt_button")
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ChatGPT", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { openExternalAi("Gemini", GEMINI_PACKAGE, GEMINI_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("ai_open_gemini_button")
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Gemini", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Result Text Area + Paste from Clipboard
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "النص المنسّق الجاهز للإدراج:",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            TextButton(
                                onClick = { pasteFromClipboard() },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_paste_clipboard_button")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("لصق النتيجة", fontFamily = CairoFontFamily, fontSize = 12.sp)
                            }
                        }

                        OutlinedTextField(
                            value = extractedText,
                            onValueChange = { extractedText = it },
                            placeholder = {
                                Text(
                                    "سيظهر هنا النص المستخرج من Gemini، أو الصق هنا النتيجة التي نسختها من ChatGPT أو Gemini...",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp
                                )
                            },
                            minLines = 5,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_result_input")
                        )

                        // Insert / Replace / Copy Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onInsertFormattedText(extractedText.trim(), false)
                                    onDismiss()
                                },
                                enabled = extractedText.isNotBlank() && !isProcessing,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_insert_text_button")
                            ) {
                                Text("إدراج في الورقة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    onInsertFormattedText(extractedText.trim(), true)
                                    onDismiss()
                                },
                                enabled = extractedText.isNotBlank() && !isProcessing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_replace_text_button")
                            ) {
                                Text("استبدال", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard("Exam Text", extractedText)
                                    Toast.makeText(context, "تم نسخ النص", Toast.LENGTH_SHORT).show()
                                },
                                enabled = extractedText.isNotBlank()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ النص")
                            }
                        }
                    }
                }
            }
        }
    }
}
