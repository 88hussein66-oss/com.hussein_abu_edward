package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.local.DocumentEntity
import com.example.data.template.IraqiExamTerm
import com.example.data.template.IraqiSchoolStage
import com.example.data.template.IraqiSubject
import com.example.ui.components.HiddenSocialLinksRow
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.viewmodel.DocumentViewModel
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: DocumentViewModel,
    availableUpdateBanner: UpdateCheckResult.UpdateAvailable? = null,
    onOpenUpdateDialog: () -> Unit = {},
    onSecretDeveloperTrigger: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val developerState by viewModel.developerState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var documentToDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    // Direct Stage / Grade Auto-Fill State
    val levelGroups = remember { listOf("الابتدائية", "المتوسطة", "الإعدادية") }
    var selectedLevelGroup by remember { mutableStateOf("الابتدائية") }
    var selectedStage by remember { mutableStateOf(IraqiSchoolStage.PRIMARY_5) }
    var selectedSubject by remember { mutableStateOf(IraqiSubject.MATHEMATICS) }
    var customSubjectInput by remember { mutableStateOf(IraqiSubject.MATHEMATICS.displayNameAr) }
    var selectedTerm by remember { mutableStateOf(IraqiExamTerm.FINAL_ROUND_1) }
    var schoolNameInput by remember { mutableStateOf(IraqiSchoolStage.PRIMARY_5.defaultSchoolSuffix) }
    var examTimeInput by remember { mutableStateOf(IraqiSchoolStage.PRIMARY_5.defaultExamTime) }
    var examYearInput by remember { mutableStateOf("٢٠٢٥ / ٢٠٢٦") }
    var teacherNameInput by remember { mutableStateOf("معلم / مدرس المادة") }

    val stagesForGroup = remember(selectedLevelGroup) {
        IraqiSchoolStage.values().filter { it.levelGroup == selectedLevelGroup }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    availableUpdate?.let { update ->
        InAppUpdateDialog(
            update = update,
            onDismiss = { availableUpdate = null }
        )
    }

    if (documentToDelete != null) {
        AlertDialog(
            onDismissRequest = { documentToDelete = null },
            title = { Text("تأكيد حذف المستند") },
            text = { Text("هل أنت متأكد من رغبتك في حذف مستند \"${documentToDelete?.title}\"؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        documentToDelete?.let { viewModel.deleteDocument(it.id) }
                        documentToDelete = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { documentToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            // Subtle School Emblem Background Watermark
            Image(
                painter = painterResource(id = R.drawable.school_emblem),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(340.dp)
                    .alpha(0.06f),
                contentScale = ContentScale.Fit
            )

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
                // 1. Clean Hero Header (No Search Bar)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF172554),
                                        MaterialTheme.colorScheme.primary
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.school_emblem),
                                    contentDescription = "شعار مدرسة الهاشمية الابتدائية",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "طباعة الأسئلة الامتحانية",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "اختر المرحلة والصف ليتم تعبئة النموذج الرسمي تلقائياً مع إمكانية التعديل والكتابة الصوتية",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Persistent Auto-Update Alert Banner whenever installed app is older than GitHub latest release
                if (availableUpdateBanner != null) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenUpdateDialog() },
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, Color(0xFFD97706)),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "تحديث متاح",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "شعار تحديث: يتوفر إصدار جديد (v${availableUpdateBanner.latestVersion})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                    Text(
                                        text = "نسختك الحالية (v${BuildConfig.VERSION_NAME}) قديمة • اضغط للتنزيل والتثبيت الداخلي",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF78350F)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Single Official Exam Template Auto-Fill Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "إعداد النموذج الرسمي (تعبئة تلقائية)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "اختر المرحلة والصف وسيتم تعبئة الترويسة والأسئلة تلقائياً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Step 1: School Stage Group
                            Text(
                                text = "١. المرحلة الدراسية:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                levelGroups.forEach { group ->
                                    val isSelected = selectedLevelGroup == group
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedLevelGroup = group
                                                val firstStage = IraqiSchoolStage.values().first { it.levelGroup == group }
                                                selectedStage = firstStage
                                                schoolNameInput = firstStage.defaultSchoolSuffix
                                                examTimeInput = firstStage.defaultExamTime
                                            },
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = group,
                                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // Step 2: Grade inside Stage
                            Text(
                                text = "٢. الصف الدراسي:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                stagesForGroup.forEach { stage ->
                                    val isSelected = selectedStage == stage
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedStage = stage
                                            schoolNameInput = stage.defaultSchoolSuffix
                                            examTimeInput = stage.defaultExamTime
                                        },
                                        label = {
                                            Text(
                                                text = stage.displayNameAr,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Step 3: Subject (Auto-fill chips + Editable field)
                            Text(
                                text = "٣. المادة الدراسية (قابلة للتعديل):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IraqiSubject.values().forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubject == subj && customSubjectInput == subj.displayNameAr,
                                        onClick = {
                                            selectedSubject = subj
                                            customSubjectInput = subj.displayNameAr
                                        },
                                        label = { Text(subj.displayNameAr, fontSize = 12.sp) }
                                    )
                                }
                            }

                            // Step 4: Exam Term
                            Text(
                                text = "٤. نوع الامتحان:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IraqiExamTerm.values().forEach { term ->
                                    FilterChip(
                                        selected = selectedTerm == term,
                                        onClick = { selectedTerm = term },
                                        label = { Text(term.displayNameAr, fontSize = 12.sp) }
                                    )
                                }
                            }

                            // Auto-filled & Editable Header Fields
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customSubjectInput,
                                    onValueChange = { customSubjectInput = it },
                                    label = { Text("المادة", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = examTimeInput,
                                    onValueChange = { examTimeInput = it },
                                    label = { Text("الوقت", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }

                            OutlinedTextField(
                                value = schoolNameInput,
                                onValueChange = { schoolNameInput = it },
                                label = { Text("اسم المدرسة (يتعبأ تلقائياً حسب المرحلة)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = teacherNameInput,
                                    onValueChange = { teacherNameInput = it },
                                    label = { Text("اسم المعلم / المدرس", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f)
                                )
                                OutlinedTextField(
                                    value = examYearInput,
                                    onValueChange = { examYearInput = it },
                                    label = { Text("العام الدراسي", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }

                            // Miniature Live Preview of the Official Sheet Header
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.White,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, Color(0xFF0F172A))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("إدارة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text(
                                            text = schoolNameInput.ifBlank { selectedStage.defaultSchoolSuffix },
                                            fontSize = 10.sp,
                                            color = Color(0xFF334155),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1.2f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("بسم الله الرحمن الرحيم", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text(
                                            text = selectedTerm.displayNameAr,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            textAlign = TextAlign.Center
                                        )
                                        Text("للعام الدراسي ($examYearInput)", fontSize = 9.sp, color = Color(0xFF475569))
                                    }
                                    Column(
                                        modifier = Modifier.weight(0.95f),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text("الصف: ${selectedStage.shortGradeNameAr}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text("المادة: ${customSubjectInput.ifBlank { selectedSubject.displayNameAr }}", fontSize = 10.sp, color = Color(0xFF334155))
                                        Text("الوقت: $examTimeInput", fontSize = 10.sp, color = Color(0xFF334155))
                                    }
                                }
                            }

                            // Primary Open CTA
                            Button(
                                onClick = {
                                    viewModel.createIraqiExamCustom(
                                        stage = selectedStage,
                                        subject = selectedSubject,
                                        term = selectedTerm,
                                        schoolName = schoolNameInput,
                                        teacherName = teacherNameInput,
                                        subjectCustomName = customSubjectInput,
                                        examYear = examYearInput,
                                        examTime = examTimeInput
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("open_official_exam_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "فتح النموذج وتعبئته الآن",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // 3. Saved Exams List
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "الأسئلة المحفوظة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "يمكنك فتح أي ورقة لتعديلها أو طباعتها أو مشاركتها أو حذفها",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (documents.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${documents.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (documents.isEmpty()) {
                    item {
                        EmptyDocumentsPlaceholder()
                    }
                } else {
                    items(documents, key = { it.id }) { doc ->
                        SavedDocumentCard(
                            doc = doc,
                            onOpen = { viewModel.openDocument(doc) },
                            onPrint = {
                                viewModel.openDocument(doc)
                                viewModel.printCurrentDocument(context)
                            },
                            onShare = {
                                viewModel.openDocument(doc)
                                viewModel.shareCurrentDocumentPdf(context)
                            },
                            onDelete = { documentToDelete = doc }
                        )
                    }
                }

                // 4. Hidden Developer Social Links (completely invisible unless developer enables them)
                item {
                    HiddenSocialLinksRow(socialLinks = developerState.socialLinks)
                }

                // 5. Direct In-App Update Check & Designer Credit Footer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (developerState.githubRepo.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    isCheckingUpdate = true
                                    scope.launch {
                                        val res = GitHubUpdateChecker.checkForUpdate(developerState.githubRepo)
                                        isCheckingUpdate = false
                                        when (res) {
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                availableUpdate = res
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                snackbarHostState.showSnackbar("التطبيق محدث على آخر إصدار (${res.currentVersion})")
                                            }
                                            is UpdateCheckResult.Error -> {
                                                snackbarHostState.showSnackbar(res.message)
                                            }
                                        }
                                    }
                                },
                                enabled = !isCheckingUpdate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("check_updates_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جاري التحقق من وجود تحديث...")
                                } else {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("تحديث التطبيق داخلياً (v${BuildConfig.VERSION_NAME})")
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        secretTapCount++
                                        if (secretTapCount >= 5) {
                                            secretTapCount = 0
                                            onSecretDeveloperTrigger()
                                        }
                                    },
                                    onLongClick = {
                                        secretTapCount = 0
                                        onSecretDeveloperTrigger()
                                    }
                                ),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "تصميم حسين أبو إدوارد — معلم مدرسة الهاشمية",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "الإصدار ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedDocumentCard(
    doc: DocumentEntity,
    onOpen: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale.getDefault()) }
    val dateString = remember(doc.updatedAt) { dateFormat.format(Date(doc.updatedAt)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpen() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = doc.previewSnippet.ifBlank { "ورقة أسئلة محفوظة..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = doc.category,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آخر تعديل: $dateString",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline
                )

                Row {
                    IconButton(onClick = onOpen) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onPrint) {
                        Icon(Icons.Default.Print, contentDescription = "طباعة", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة PDF", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف المستند", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDocumentsPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "لا توجد أسئلة محفوظة بعد",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "اختر المرحلة والصف من الأعلى واضغط «فتح النموذج وتعبئته الآن» للبدء",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
