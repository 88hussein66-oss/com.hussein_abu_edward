package com.example.canvas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.util.AppCheckDiagnostics
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AiPhotoToTextDialog(
    onStagePickedUri: (uri: Uri, onReady: (String) -> Unit) -> Unit,
    onApplyStructuredExam: (paper: StructuredExamPaper, replaceBody: Boolean) -> Unit,
    onInsertBodyOnly: (text: String, replaceExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var inputTab by remember { mutableIntStateOf(0) } // 0 = Camera/Gallery photo, 1 = Raw text
    var imagePath by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var rawTextInput by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(AiExamFormatPreset.FULL_SCHOOL_AUTO) }
    var customCommand by remember { mutableStateOf(AiExamFormatPreset.FULL_SCHOOL_AUTO.instruction) }

    var isProcessing by remember { mutableStateOf(false) }
    var progressLabel by remember { mutableStateOf("جاري التحليل والترتيب...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var parsedPaper by remember { mutableStateOf<StructuredExamPaper?>(null) }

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
            errorMessage = "تعذّر فتح الكاميرا: ${e.localizedMessage ?: "تحقّق من الكاميرا"}"
        }
    }

    fun pasteRawText() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (clip.isNotEmpty()) {
            rawTextInput = clip
            errorMessage = null
        } else {
            Toast.makeText(context, "الحافظة فارغة حالياً", Toast.LENGTH_SHORT).show()
        }
    }

    fun runAutoArrange() {
        val path = if (inputTab == 0) imagePath else null
        val text = if (inputTab == 1) rawTextInput else ""
        if (path == null && text.isBlank()) {
            errorMessage = if (inputTab == 0) {
                "التقط صورة أو اخترها من المعرض أولاً."
            } else {
                "اكتب أو الصق نص الأسئلة أولاً."
            }
            return
        }

        isProcessing = true
        errorMessage = null
        progressLabel = "جاري قراءة البيانات وتوزيع الهوامش والأسئلة..."
        scope.launch {
            val res = AiPhotoToTextService.parseAndArrangeExam(
                imagePath = path,
                rawText = text,
                userCommand = customCommand,
                onStatusUpdate = { status -> progressLabel = status }
            )
            isProcessing = false
            res.onSuccess { paper ->
                parsedPaper = paper
            }.onFailure { err ->
                errorMessage = err.message ?: "تعذّر التحليل والترتيب."
            }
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
                    .fillMaxWidth(0.95f)
                    .heightIn(max = 780.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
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
                                text = "ترتيب الأسئلة والهوامش تلقائياً",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "تحليل وتوزيع الترويسة والأسئلة والتذييل داخل التطبيق",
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

                    // Input mode tabs (Photo vs Raw Text)
                    TabRow(selectedTabIndex = inputTab) {
                        Tab(
                            selected = inputTab == 0,
                            onClick = { if (!isProcessing) { inputTab = 0; errorMessage = null } },
                            text = { Text("من صورة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                            modifier = Modifier.testTag("ai_tab_photo")
                        )
                        Tab(
                            selected = inputTab == 1,
                            onClick = { if (!isProcessing) { inputTab = 1; errorMessage = null } },
                            text = { Text("من نص خام", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                            modifier = Modifier.testTag("ai_tab_text")
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (inputTab == 0) {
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

                            val currentPath = imagePath
                            if (currentPath != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    AsyncImage(
                                        model = File(currentPath),
                                        contentDescription = "صورة ورقة الأسئلة",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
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
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ألصق أو اكتب نص الأسئلة غير المرتب:",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                TextButton(
                                    onClick = { pasteRawText() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("لصق", fontFamily = CairoFontFamily, fontSize = 12.sp)
                                }
                            }
                            OutlinedTextField(
                                value = rawTextInput,
                                onValueChange = { rawTextInput = it },
                                placeholder = {
                                    Text(
                                        "مثال: مدرسة النور الابتدائية، الصف الخامس، المادة علوم، الوقت ساعة ونصف، المعلم العضو أحمد، معلم المادة علي، س1 ما هو...",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp
                                    )
                                },
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_raw_text_input")
                            )
                        }

                        // Preset instruction chips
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
                                        Text(preset.title, fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customCommand,
                            onValueChange = { customCommand = it },
                            label = { Text("تعليمات الترتيب (اختياري)", fontFamily = CairoFontFamily) },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            ),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        Button(
                            onClick = { runAutoArrange() },
                            enabled = !isProcessing && ((inputTab == 0 && imagePath != null) || (inputTab == 1 && rawTextInput.isNotBlank())),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("ai_auto_arrange_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(progressLabel, fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تحليل وترتيب الورقة المدرسية تلقائياً", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            val debugToken = remember(errorMessage) {
                                AppCheckDiagnostics.readStoredDebugSecret(context)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Error Details", errorMessage.orEmpty()))
                                                Toast.makeText(context, "تم نسخ تفاصيل الخطأ", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("نسخ التفاصيل", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                                        }
                                        if (!debugToken.isNullOrBlank()) {
                                            TextButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("AppCheck Debug Token", debugToken))
                                                    Toast.makeText(context, "تم نسخ رمز App Check", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("نسخ رمز الجهاز", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Editable Preview of Parsed Exam Paper
                        val currentPaper = parsedPaper
                        if (currentPaper != null) {
                            HorizontalDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF15803D),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "تم الترتيب التلقائي — راجع وعدّل أي حقل قبل التطبيق:",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF15803D)
                                )
                            }

                            // Header Preview Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (currentPaper.isEnglish) "الهامش العلوي (نموذج إنكليزي)" else "الهامش العلوي (المدرسة • العنوان • الصف • المادة • الوقت)",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = currentPaper.rightLine2,
                                            onValueChange = { parsedPaper = currentPaper.copy(rightLine2 = it) },
                                            label = { Text("المدرسة", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = currentPaper.centerTitle,
                                            onValueChange = { parsedPaper = currentPaper.copy(centerTitle = it) },
                                            label = { Text("عنوان الامتحان", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = currentPaper.centerYear,
                                            onValueChange = { parsedPaper = currentPaper.copy(centerYear = it) },
                                            label = { Text("العام الدراسي", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = currentPaper.leftLine1,
                                            onValueChange = { parsedPaper = currentPaper.copy(leftLine1 = it) },
                                            label = { Text(if (currentPaper.isEnglish) "الوقت / Time" else "الصف", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = currentPaper.leftLine2,
                                            onValueChange = { parsedPaper = currentPaper.copy(leftLine2 = it) },
                                            label = { Text(if (currentPaper.isEnglish) "التاريخ / Date" else "المادة", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = currentPaper.leftLine3,
                                            onValueChange = { parsedPaper = currentPaper.copy(leftLine3 = it) },
                                            label = { Text("الوقت", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Footer Preview Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "الهامش السفلي (المعلم العضو • معلم المادة)",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = currentPaper.memberTeacherName,
                                            onValueChange = { parsedPaper = currentPaper.copy(memberTeacherName = it) },
                                            label = { Text("المعلم العضو", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = currentPaper.subjectTeacherName,
                                            onValueChange = { parsedPaper = currentPaper.copy(subjectTeacherName = it) },
                                            label = { Text("معلم المادة", fontFamily = CairoFontFamily, fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Body Questions Preview
                            OutlinedTextField(
                                value = currentPaper.bodyText,
                                onValueChange = { parsedPaper = currentPaper.copy(bodyText = it) },
                                label = { Text("الأسئلة المرتّبة", fontFamily = CairoFontFamily) },
                                minLines = 5,
                                maxLines = 12,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_result_body_input")
                            )

                            // One-tap full apply / Body only / Copy
                            Button(
                                onClick = {
                                    onApplyStructuredExam(currentPaper, true)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("ai_apply_full_exam_button")
                            ) {
                                Text(
                                    "وضع الهوامش والأسئلة في الورقة بالكامل",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onInsertBodyOnly(currentPaper.bodyText, false)
                                        onDismiss()
                                    },
                                    enabled = currentPaper.bodyText.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_insert_body_only_button")
                                ) {
                                    Text("إضافة الأسئلة فقط", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Exam Text", currentPaper.bodyText))
                                        Toast.makeText(context, "تم نسخ الأسئلة", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = currentPaper.bodyText.isNotBlank()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الأسئلة")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
