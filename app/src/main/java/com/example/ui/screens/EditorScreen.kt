package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BlockType
import com.example.ui.components.AddBlockBottomSheet
import com.example.ui.components.BlockItemView
import com.example.ui.components.DiacriticsAndSymbolsPanel
import com.example.ui.components.FloatingPaperImageItem
import com.example.ui.components.OfficeImageControlsPanel
import com.example.ui.components.StyleSettingsBottomSheet
import com.example.ui.components.VoiceTypingDialog
import com.example.ui.theme.CairoFontFamily
import com.example.ui.viewmodel.ActiveBottomSheet
import com.example.ui.viewmodel.DocumentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: DocumentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentDoc by viewModel.currentDoc.collectAsStateWithLifecycle()
    val activeBlockIndex by viewModel.activeBlockIndex.collectAsStateWithLifecycle()
    val pendingFocusOffset by viewModel.pendingFocusOffset.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var isEditingTitle by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var paperSize by remember { mutableStateOf(IntSize.Zero) }

    val floatingPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val activeBlock = currentDoc.blocks.getOrNull(activeBlockIndex)
            if (activeBlock != null && activeBlock.type == BlockType.IMAGE) {
                viewModel.setBlockImage(activeBlockIndex, uri.toString())
            }
        }
    }

    BackHandler {
        viewModel.navigateToHome()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف المستند") },
            text = { Text("هل تريد حذف هذا المستند نهائياً؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteCurrentDocument()
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (isEditingTitle) {
                        OutlinedTextField(
                            value = currentDoc.title,
                            onValueChange = { viewModel.updateDocumentTitle(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                            )
                        )
                    } else {
                        Column(
                            modifier = Modifier.clickable { isEditingTitle = true }
                        ) {
                            Text(
                                text = currentDoc.title.ifBlank { "مستند بدون عنوان" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = if (currentDoc.isIraqiExam) "أسئلة امتحانية للمدارس العراقية • ${currentDoc.examGrade}" else "اضغط لتعديل العنوان • ${currentDoc.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateToHome() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع للرئيسية",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isEditingTitle) {
                        IconButton(onClick = { isEditingTitle = false }) {
                            Icon(Icons.Default.Check, contentDescription = "تأكيد العنوان", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { viewModel.saveDocument() }) {
                        Icon(Icons.Default.Save, contentDescription = "حفظ المستند", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.printCurrentDocument(context) }) {
                        Icon(Icons.Default.Print, contentDescription = "طباعة المستند", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.shareCurrentDocumentPdf(context) }) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة على مواقع التواصل كـ PDF", tint = Color.White)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف المستند", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            // Word-like bottom editing toolbar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Secondary action drawers if active
                when (activeSheet) {
                    ActiveBottomSheet.DIACRITICS,
                    ActiveBottomSheet.PUNCTUATION,
                    ActiveBottomSheet.MATH_SYMBOLS,
                    ActiveBottomSheet.NUMERALS -> {
                        val initialCatId = when (activeSheet) {
                            ActiveBottomSheet.MATH_SYMBOLS -> "math_basic"
                            ActiveBottomSheet.NUMERALS -> "ar_digits"
                            ActiveBottomSheet.PUNCTUATION -> "punctuation"
                            else -> "diacritics"
                        }
                        DiacriticsAndSymbolsPanel(
                            initialCategoryId = initialCatId,
                            onSymbolClick = { symbol ->
                                viewModel.insertTextIntoActiveBlock(symbol)
                            },
                            onClose = { viewModel.setActiveSheet(ActiveBottomSheet.NONE) }
                        )
                    }
                    ActiveBottomSheet.STYLE_SETTINGS -> {
                        val activeBlock = currentDoc.blocks.getOrNull(activeBlockIndex)
                        if (activeBlock != null) {
                            StyleSettingsBottomSheet(
                                block = activeBlock,
                                onUpdateStyle = { fSize, bold, italic, underline, align, colorHex, lineSpacing, topSpacing, bottomSpacing ->
                                    viewModel.updateActiveBlockStyle(
                                        fontSizeSp = fSize,
                                        isBold = bold,
                                        isItalic = italic,
                                        isUnderline = underline,
                                        alignment = align,
                                        textColorHex = colorHex,
                                        lineSpacingExtraSp = lineSpacing,
                                        topSpacingDp = topSpacing,
                                        bottomSpacingDp = bottomSpacing
                                    )
                                },
                                onConvertNumerals = { toArabic, entireDoc ->
                                    viewModel.convertNumerals(toArabic, entireDoc)
                                },
                                onClose = { viewModel.setActiveSheet(ActiveBottomSheet.NONE) }
                            )
                        }
                    }
                    ActiveBottomSheet.ADD_BLOCK -> {
                        AddBlockBottomSheet(
                            onSelectBlockType = { type ->
                                viewModel.addBlock(type, activeBlockIndex)
                            },
                            onClose = { viewModel.setActiveSheet(ActiveBottomSheet.NONE) }
                        )
                    }
                    else -> {}
                }

                // Main Word-like Quick Access Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Add Block (+)
                        WordToolbarItem(
                            icon = Icons.Default.Add,
                            label = "إضافة سؤال/كتلة",
                            isActive = activeSheet == ActiveBottomSheet.ADD_BLOCK,
                            onClick = {
                                viewModel.setActiveSheet(
                                    if (activeSheet == ActiveBottomSheet.ADD_BLOCK) ActiveBottomSheet.NONE else ActiveBottomSheet.ADD_BLOCK
                                )
                            }
                        )

                        // 2. Style & Typography Format
                        WordToolbarItem(
                            icon = Icons.Default.FormatPaint,
                            label = "تنسيق وحجم",
                            isActive = activeSheet == ActiveBottomSheet.STYLE_SETTINGS,
                            onClick = {
                                viewModel.setActiveSheet(
                                    if (activeSheet == ActiveBottomSheet.STYLE_SETTINGS) ActiveBottomSheet.NONE else ActiveBottomSheet.STYLE_SETTINGS
                                )
                            }
                        )

                        // 3. Diacritics & Arabic signs (الحركات والتشكيل)
                        WordToolbarItem(
                            icon = Icons.Default.Translate,
                            label = "الحركات والتشكيل",
                            isActive = activeSheet == ActiveBottomSheet.DIACRITICS,
                            onClick = {
                                viewModel.setActiveSheet(
                                    if (activeSheet == ActiveBottomSheet.DIACRITICS) ActiveBottomSheet.NONE else ActiveBottomSheet.DIACRITICS
                                )
                            }
                        )

                        // 3b. Punctuation & Commas (الفواصل والترقيم)
                        WordToolbarItem(
                            icon = Icons.Default.FormatQuote,
                            label = "الفواصل والترقيم",
                            isActive = activeSheet == ActiveBottomSheet.PUNCTUATION,
                            onClick = {
                                viewModel.setActiveSheet(
                                    if (activeSheet == ActiveBottomSheet.PUNCTUATION) ActiveBottomSheet.NONE else ActiveBottomSheet.PUNCTUATION
                                )
                            }
                        )

                        // 4. Math symbols (رموز الرياضيات و الكسور)
                        WordToolbarItem(
                            icon = Icons.Default.Calculate,
                            label = "الكسور والرياضيات",
                            isActive = activeSheet == ActiveBottomSheet.MATH_SYMBOLS,
                            onClick = {
                                viewModel.setActiveSheet(
                                    if (activeSheet == ActiveBottomSheet.MATH_SYMBOLS) ActiveBottomSheet.NONE else ActiveBottomSheet.MATH_SYMBOLS
                                )
                            }
                        )

                        // 5. Arabic/English Numerals (تبديل الأرقام)
                        WordToolbarItem(
                            icon = Icons.Default.Numbers,
                            label = "الأرقام (٠⇌0)",
                            isActive = false,
                            onClick = {
                                viewModel.convertNumerals(toArabic = true, entireDoc = false)
                            }
                        )

                        // 6. Voice Typing (إدخال صوتي)
                        WordToolbarItem(
                            icon = Icons.Default.Mic,
                            label = "إدخال صوتي",
                            isAccent = true,
                            isActive = activeSheet == ActiveBottomSheet.VOICE_INPUT,
                            onClick = {
                                viewModel.setActiveSheet(ActiveBottomSheet.VOICE_INPUT)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // Voice typing modal dialog
        if (activeSheet == ActiveBottomSheet.VOICE_INPUT) {
            VoiceTypingDialog(
                voiceManager = viewModel.voiceManager,
                voiceState = voiceState,
                onTextInserted = { text ->
                    viewModel.insertTextIntoActiveBlock(" $text ")
                },
                onDismiss = {
                    viewModel.setActiveSheet(ActiveBottomSheet.NONE)
                }
            )
        }

        // Word Document Canvas (Paper-like card)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFE2E8F0)) // Background paper desk
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Floating Images Selector Strip (so Behind-Text / Front-of-Text images are always 1 tap away)
                val floatingImageIndices = currentDoc.blocks.mapIndexedNotNull { idx, b ->
                    if (b.type == BlockType.IMAGE && (b.imageWrapMode == "BEHIND_TEXT" || b.imageWrapMode == "IN_FRONT_OF_TEXT")) idx else null
                }
                if (floatingImageIndices.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("صور الطبقة العائمة:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    floatingImageIndices.forEachIndexed { num, blockIdx ->
                                        val b = currentDoc.blocks[blockIdx]
                                        val label = if (b.imageWrapMode == "BEHIND_TEXT") "صورة ${num + 1} (خلف النص)" else "صورة ${num + 1} (أمام النص)"
                                        FilterChip(
                                            selected = activeBlockIndex == blockIdx,
                                            onClick = { viewModel.setActiveBlock(blockIdx) },
                                            leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(label, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                val activeFloating = currentDoc.blocks.getOrNull(activeBlockIndex)
                                if (activeFloating != null && activeFloating.type == BlockType.IMAGE && activeFloating.imageWrapMode != "INLINE") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OfficeImageControlsPanel(
                                        block = activeFloating,
                                        onPickImage = {
                                            floatingPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onUpdateBlock = { updated -> viewModel.updateBlock(activeBlockIndex, updated) },
                                        onDelete = { viewModel.removeBlock(activeBlockIndex) }
                                    )
                                }
                            }
                        }
                    }
                }

                // The Document Paper Sheet
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(4.dp, RoundedCornerShape(4.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(4.dp),
                        border = if (currentDoc.isIraqiExam) BorderStroke(1.dp, Color(0xFF0F172A)) else null
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { paperSize = it }
                        ) {
                            // LAYER 1: Floating Images BEHIND Text (Word "Behind Text" layer)
                            currentDoc.blocks.forEachIndexed { idx, block ->
                                if (block.type == BlockType.IMAGE && block.imageWrapMode == "BEHIND_TEXT") {
                                    FloatingPaperImageItem(
                                        block = block,
                                        paperWidthPx = paperSize.width,
                                        paperHeightPx = paperSize.height,
                                        showBitmapOnly = true,
                                        showHandlesOnly = false,
                                        isSelected = idx == activeBlockIndex,
                                        onSelect = { viewModel.setActiveBlock(idx) },
                                        onUpdateBlock = { updated -> viewModel.updateBlock(idx, updated) }
                                    )
                                }
                            }

                            // LAYER 2: Document Header, Text, Questions, Equations, Inline Images & Signatures
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                            // ==================== Iraqi Official Exam Header (Clean 3-Column Layout, No Icon / No Background) ====================
                            if (currentDoc.isIraqiExam) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    color = Color.White,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(0.8.dp, Color(0xFF0F172A))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        val isEnglishHeader = currentDoc.examTerm.contains("Examination", ignoreCase = true) ||
                                            currentDoc.examSubject.startsWith("Date", ignoreCase = true)

                                        // 3-Column Classic Exam Header (Right: School, Center: Basmalah/Title/Year, Left: Grade/Subject/Time)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            // Right Column (Start in RTL): إدارة / المدرسة
                                            Column(
                                                modifier = Modifier.weight(1.1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = currentDoc.examMinistry,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(ministry = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)),
                                                    label = { Text(if (isEnglishHeader) "School" else "الإدارة", fontSize = 9.sp) },
                                                    singleLine = true
                                                )
                                                OutlinedTextField(
                                                    value = currentDoc.examSchool,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(school = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, color = Color(0xFF0F172A)),
                                                    label = { Text(if (isEnglishHeader) "Level" else "المدرسة", fontSize = 9.sp) }
                                                )
                                            }

                                            // Center Column: البسملة + نوع الامتحان + العام الدراسي (بدون أي أيقونة)
                                            Column(
                                                modifier = Modifier.weight(1.25f),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (isEnglishHeader) "In the name of Allah" else "بسم الله الرحمن الرحيم",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F172A),
                                                    textAlign = TextAlign.Center
                                                )
                                                OutlinedTextField(
                                                    value = currentDoc.examTerm,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(term = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(
                                                        fontFamily = CairoFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F172A),
                                                        textAlign = TextAlign.Center
                                                    ),
                                                    label = { Text(if (isEnglishHeader) "Exam Title" else "الامتحان", fontSize = 9.sp) }
                                                )
                                                OutlinedTextField(
                                                    value = currentDoc.examYear,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(year = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(
                                                        fontFamily = CairoFontFamily,
                                                        fontSize = 11.sp,
                                                        textAlign = TextAlign.Center
                                                    ),
                                                    label = { Text("العام الدراسي", fontSize = 9.sp) },
                                                    singleLine = true
                                                )
                                            }

                                            // Left Column (End in RTL): الصف + المادة + الوقت
                                            Column(
                                                modifier = Modifier.weight(1.05f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = currentDoc.examGrade,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(grade = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                                    label = { Text("الصف", fontSize = 9.sp) },
                                                    singleLine = true
                                                )
                                                OutlinedTextField(
                                                    value = currentDoc.examSubject,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(subject = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                                    label = { Text("المادة", fontSize = 9.sp) },
                                                    singleLine = true
                                                )
                                                OutlinedTextField(
                                                    value = currentDoc.examTime,
                                                    onValueChange = { viewModel.updateIraqiExamDetails(time = it) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp),
                                                    label = { Text("الوقت", fontSize = 9.sp) },
                                                    singleLine = true
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Note Banner
                                        OutlinedTextField(
                                            value = currentDoc.examNote,
                                            onValueChange = { viewModel.updateIraqiExamDetails(note = it) },
                                            modifier = Modifier.fillMaxWidth(),
                                            textStyle = TextStyle(
                                                fontFamily = CairoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E3A8A),
                                                textAlign = TextAlign.Center
                                            ),
                                            label = { Text("ملاحظة الامتحان", fontSize = 9.sp) }
                                        )
                                    }
                                }
                            } else {
                                // General Document Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = currentDoc.institutionHeader,
                                        onValueChange = { viewModel.updateInstitutionHeader(it) },
                                        modifier = Modifier.weight(1.3f),
                                        placeholder = { Text("الجهة / ترويسة المؤسسة...", fontSize = 12.sp) },
                                        textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color(0xFF475569)),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        )
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    OutlinedTextField(
                                        value = currentDoc.documentDate,
                                        onValueChange = { viewModel.updateDocumentDate(it) },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("التاريخ / الرقم...", fontSize = 12.sp) },
                                        textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color(0xFF475569), textAlign = TextAlign.End),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        )
                                    )
                                }
                            }

                            Divider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                color = Color(0xFFCBD5E1),
                                thickness = 0.8.dp
                            )

                            // Document Blocks List (Inline flow blocks; floating Behind/Front images render in their Z-layers)
                            currentDoc.blocks.forEachIndexed { index, block ->
                                if (block.type == BlockType.IMAGE && (block.imageWrapMode == "BEHIND_TEXT" || block.imageWrapMode == "IN_FRONT_OF_TEXT")) {
                                    return@forEachIndexed
                                }
                                BlockItemView(
                                    block = block,
                                    index = index,
                                    isActive = index == activeBlockIndex,
                                    pendingFocusOffset = if (index == activeBlockIndex) pendingFocusOffset else null,
                                    onClearPendingFocus = { viewModel.clearPendingFocusOffset() },
                                    onActivate = { viewModel.setActiveBlock(index) },
                                    onCursorChange = { offset -> viewModel.setActiveCursorOffset(index, offset) },
                                    onUpdateText = { viewModel.updateBlockText(index, it) },
                                    onUpdateSecondaryText = { viewModel.updateBlockSecondaryText(index, it) },
                                    onUpdateBlock = { viewModel.updateBlock(index, it) },
                                    onMoveUp = { viewModel.moveBlock(index, true) },
                                    onMoveDown = { viewModel.moveBlock(index, false) },
                                    onDelete = { viewModel.removeBlock(index) },
                                    onOpenStyle = { viewModel.setActiveSheet(ActiveBottomSheet.STYLE_SETTINGS) }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Add Block Button at bottom of document
                            OutlinedButton(
                                onClick = { viewModel.setActiveSheet(ActiveBottomSheet.ADD_BLOCK) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (currentDoc.isIraqiExam) "إضافة سؤال أو فرع جديد (س/ أ، ب، ج)" else "إضافة كتلة جديدة (نص، صورة، معادلة، جدول)")
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Footer Notes field
                            Divider(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFFE2E8F0),
                                thickness = 0.8.dp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = currentDoc.footerNotes,
                                onValueChange = { viewModel.updateFooterNotes(it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("ملاحظات إضافية أسفل التواقيع (اختياري)...", fontSize = 11.sp) },
                                textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, color = Color(0xFF475569), textAlign = TextAlign.Center),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            )
                            } // End Column (Layer 2)

                            // LAYER 3: Floating Images IN FRONT OF Text + interactive handles for active Behind-Text image
                            currentDoc.blocks.forEachIndexed { idx, block ->
                                if (block.type == BlockType.IMAGE && block.imageWrapMode == "IN_FRONT_OF_TEXT") {
                                    FloatingPaperImageItem(
                                        block = block,
                                        paperWidthPx = paperSize.width,
                                        paperHeightPx = paperSize.height,
                                        showBitmapOnly = false,
                                        showHandlesOnly = false,
                                        isSelected = idx == activeBlockIndex,
                                        onSelect = { viewModel.setActiveBlock(idx) },
                                        onUpdateBlock = { updated -> viewModel.updateBlock(idx, updated) }
                                    )
                                } else if (block.type == BlockType.IMAGE && block.imageWrapMode == "BEHIND_TEXT" && idx == activeBlockIndex) {
                                    // Render transparent interactive drag/resize handles above text while bitmap remains behind text
                                    FloatingPaperImageItem(
                                        block = block,
                                        paperWidthPx = paperSize.width,
                                        paperHeightPx = paperSize.height,
                                        showBitmapOnly = false,
                                        showHandlesOnly = true,
                                        isSelected = true,
                                        onSelect = { viewModel.setActiveBlock(idx) },
                                        onUpdateBlock = { updated -> viewModel.updateBlock(idx, updated) }
                                    )
                                }
                            }
                        } // End Box
                    }
                }
            }
        }
    }
}

@Composable
fun WordToolbarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean = false,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = when {
        isActive -> MaterialTheme.colorScheme.primary
        isAccent -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        isActive -> Color.White
        isAccent -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}
