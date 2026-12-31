package com.example.canvas

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Subscript
import androidx.compose.material.icons.filled.Superscript
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ExamFontOption
import com.example.util.UpdateCheckResult
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed class ActiveCanvasDialog {
    data class EditText(val item: ExamItem, val isNew: Boolean) : ActiveCanvasDialog()
    data class EditFraction(
        val itemId: String?,
        val num: String,
        val den: String,
        val gapPt: Float = -1.5f
    ) : ActiveCanvasDialog()
    data class EditAngle(val item: ExamItem?) : ActiveCanvasDialog()
    data class EditShape(val item: ExamItem?) : ActiveCanvasDialog()
    data class EditTable(val item: ExamItem?) : ActiveCanvasDialog()
    data class EditRoot(val itemId: String?, val radicand: String, val index: String, val arabicRtl: Boolean) : ActiveCanvasDialog()
    data class ImageOptions(val itemId: String) : ActiveCanvasDialog()
    data class CropImage(val sourcePath: String, val replaceItemId: String?) : ActiveCanvasDialog()
    data object FontSizePicker : ActiveCanvasDialog()
    data object FontPicker : ActiveCanvasDialog()
    data object TextSpacing : ActiveCanvasDialog()
    data object PageBorders : ActiveCanvasDialog()
    data class PageMargins(val pageIndex: Int) : ActiveCanvasDialog()
    data object Watermark : ActiveCanvasDialog()
    data object EditHeaderFooter : ActiveCanvasDialog()
    data object SavedExams : ActiveCanvasDialog()
    data object About : ActiveCanvasDialog()
    data object AiPhotoToText : ActiveCanvasDialog()
    data object WebMediaPicker : ActiveCanvasDialog()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamCanvasScreen(
    viewModel: ExamCanvasViewModel,
    availableUpdate: UpdateCheckResult.UpdateAvailable? = null,
    onOpenUpdateDialog: () -> Unit = {},
    onOpenWelcomeCover: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeDialog by remember { mutableStateOf<ActiveCanvasDialog?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var replaceImageTargetId by remember { mutableStateOf<String?>(null) }
    val pagesListState = rememberLazyListState()

    LaunchedEffect(state.scrollToPageToken) {
        if (state.scrollToPageToken > 0) {
            withFrameNanos { }
            val target = state.scrollToPageTarget.coerceIn(0, (state.document.pages.size - 1).coerceAtLeast(0))
            pagesListState.animateScrollToItem(target)
        }
    }

    val wordPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importWordUri(uri)
        }
    }

    val addImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addImageFromUri(uri)
        }
    }

    val addCropQuestionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.stageImageForCrop(uri) { stagedPath ->
                activeDialog = ActiveCanvasDialog.CropImage(sourcePath = stagedPath, replaceItemId = null)
            }
        }
    }

    val replaceImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val targetId = replaceImageTargetId
        replaceImageTargetId = null
        if (uri != null && targetId != null) {
            viewModel.replaceImageFromUri(targetId, uri)
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Active Modal Dialogs
    when (val dialog = activeDialog) {
        is ActiveCanvasDialog.EditText -> {
            val item = dialog.item
            TextEditorDialog(
                initialText = item.text,
                isNew = dialog.isNew,
                englishDigits = state.englishDigits,
                initialSizeSp = item.sizeSp,
                initialBold = item.bold,
                initialUnderlined = item.isUnderlined,
                initialLineSpacing = item.lineSpacingMultiplier,
                initialLetterSpacing = item.letterSpacingSp,
                initialRotationDeg = item.shapeRotationDeg,
                onSave = { updated ->
                    viewModel.updateTextItem(item.id, updated)
                    activeDialog = null
                },
                onSaveStyled = { updated, sz, bold, underlined, lineSp, letterSp, rot ->
                    viewModel.updateStyledTextItem(item.id, updated, sz, bold, underlined, lineSp, letterSp, rot)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.EditFraction -> {
            FractionEditorDialog(
                initialNumerator = dialog.num,
                initialDenominator = dialog.den,
                initialGapPt = dialog.gapPt,
                isEditingExisting = dialog.itemId != null,
                onInsert = { n, d, gapPt, asFloating ->
                    if (dialog.itemId == null && !asFloating) {
                        viewModel.insertMathTokenIntoWordBody("\\frac{$n}{$d}")
                    } else {
                        viewModel.addOrUpdateFraction(dialog.itemId, n, d, gapPt)
                    }
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.EditAngle -> {
            AngleEditorDialog(
                initialItem = dialog.item,
                englishDigits = state.englishDigits,
                onSave = { deg, label, lenFrac, rotDeg, strokePt, showArc, showLabel ->
                    viewModel.addOrUpdateAngle(
                        existingId = dialog.item?.id,
                        degrees = deg,
                        label = label,
                        lengthFraction = lenFrac,
                        rotationDeg = rotDeg,
                        strokePt = strokePt,
                        showArc = showArc,
                        showLabel = showLabel
                    )
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.EditShape -> {
            ShapeEditorDialog(
                initialItem = dialog.item,
                englishDigits = state.englishDigits,
                onSave = { kind, label, labelTop, labelBottom, labelRight, labelLeft, showLabel, sizeSp, bold, lenFrac, rotDeg, strokePt ->
                    viewModel.addOrUpdateShape(
                        existingId = dialog.item?.id,
                        kind = kind,
                        label = label,
                        labelTop = labelTop,
                        labelBottom = labelBottom,
                        labelRight = labelRight,
                        labelLeft = labelLeft,
                        sizeSp = sizeSp,
                        bold = bold,
                        lengthFraction = lenFrac,
                        rotationDeg = rotDeg,
                        strokePt = strokePt,
                        showLabel = showLabel
                    )
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.EditTable -> {
            TableEditorDialog(
                initialItem = dialog.item,
                onStartDrawTable = { rows, cols ->
                    activeDialog = null
                    viewModel.setTableDrawMode(enabled = true, rows = rows, cols = cols)
                },
                onSave = { rows, cols, cells, headerRow, widthFrac, fontSizeSp, borderPt, colWeights, rowHeightsPt ->
                    viewModel.addOrUpdateTable(
                        existingId = dialog.item?.id,
                        rows = rows,
                        cols = cols,
                        cells = cells,
                        headerRow = headerRow,
                        widthFraction = widthFrac,
                        fontSizeSp = fontSizeSp,
                        borderPt = borderPt,
                        colWeights = colWeights,
                        rowHeightsPt = rowHeightsPt
                    )
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.PageBorders -> {
            PageBorderPickerDialog(
                currentStyle = state.document.headerFooter.borderStyle,
                onSelectStyle = { style -> viewModel.setPageBorderStyle(style) },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.PageMargins -> {
            val targetIdx = dialog.pageIndex.coerceIn(0, state.document.pages.lastIndex.coerceAtLeast(0))
            val targetPage = state.document.pages.getOrElse(targetIdx) { state.currentPage }
            PageMarginsDialog(
                pageIndex = targetIdx,
                totalPages = state.document.pages.size,
                page = targetPage,
                headerFooter = state.document.headerFooter,
                onApply = { topPt, bottomPt, sidePt, applyAll, showHeader, showFooter, showFooterDivider ->
                    viewModel.updatePageMargins(
                        pageIndex = targetIdx,
                        topMarginPt = topPt,
                        bottomMarginPt = bottomPt,
                        sideMarginPt = sidePt,
                        applyToAllPages = applyAll,
                        showHeader = showHeader,
                        showFooter = showFooter,
                        showFooterDivider = showFooterDivider
                    )
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.Watermark -> {
            WatermarkDialog(
                initial = state.document.watermark,
                onStageImage = { uri, onReady -> viewModel.stageWatermarkImage(uri, onReady) },
                onApply = { wm ->
                    viewModel.updateWatermark(wm)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.FontSizePicker -> {
            FontSizePickerDialog(
                initialSizeSp = state.activeFontSizeDisplaySp,
                onSelectSize = { sz -> viewModel.setWordFontSize(sz) },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.FontPicker -> {
            FontPickerDialog(
                currentFontKey = state.currentPage.fontFamilyName,
                totalPages = state.document.pages.size,
                onSelectFont = { font, applyAll, applyHf ->
                    viewModel.setFontFamily(
                        fontOption = font,
                        applyToAllPages = applyAll,
                        applyToHeaderFooter = applyHf
                    )
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.TextSpacing -> {
            val selText = state.selectedItem?.takeIf { it.type == ExamItemType.TEXT }
            TextSpacingDialog(
                initialLineSpacing = selText?.lineSpacingMultiplier ?: state.currentPage.wordLineSpacing,
                initialLetterSpacing = selText?.letterSpacingSp ?: state.currentPage.wordLetterSpacingSp,
                onApply = { lSp, cSp -> viewModel.updateSpacing(lSp, cSp) },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.CropImage -> {
            ImageCropDialog(
                sourcePath = dialog.sourcePath,
                onConfirmCrop = { rect, widthFrac ->
                    viewModel.commitCroppedQuestion(
                        sourcePath = dialog.sourcePath,
                        cropRect = rect,
                        insertWidthFraction = widthFrac,
                        replaceItemId = dialog.replaceItemId
                    )
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.AiPhotoToText -> {
            AiPhotoToTextDialog(
                onStagePickedUri = { uri, onReady -> viewModel.stageImageForCrop(uri, onReady) },
                onApplyStructuredExam = { paper, replaceBody ->
                    viewModel.applyStructuredExamPaper(paper, replaceBody)
                },
                onInsertBodyOnly = { text, replaceExisting ->
                    viewModel.insertFormattedTextIntoWordBody(text, replaceExisting)
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.WebMediaPicker -> {
            WebMediaPickerDialog(
                onInsertDownloadedImage = { bytes, ext, title ->
                    viewModel.addImageFromBytes(bytes, ext, title)
                },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.EditHeaderFooter -> {
            HeaderFooterEditorDialog(
                initial = state.document.headerFooter,
                onSave = { updated ->
                    viewModel.updateHeaderFooter(updated)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.EditRoot -> {
            RootEditorDialog(
                initialRadicand = dialog.radicand,
                initialIndex = dialog.index,
                initialArabicRtl = dialog.arabicRtl,
                onInsert = { rad, idx, rtl ->
                    viewModel.addOrUpdateRoot(dialog.itemId, rad, idx, rtl)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        is ActiveCanvasDialog.ImageOptions -> {
            val imgItem = state.currentPage.items.firstOrNull { it.id == dialog.itemId }
            if (imgItem != null) {
                ImageOptionsDialog(
                    item = imgItem,
                    onReplaceImage = {
                        replaceImageTargetId = imgItem.id
                        replaceImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCropImage = {
                        val path = imgItem.imagePath
                        if (!path.isNullOrBlank()) {
                            activeDialog = ActiveCanvasDialog.CropImage(
                                sourcePath = path,
                                replaceItemId = imgItem.id
                            )
                        }
                    },
                    onApplyStyle = { w, a -> viewModel.updateImageStyle(imgItem.id, w, a) },
                    onSendBehind = { viewModel.sendSelectedToBack() },
                    onBringToFront = { viewModel.bringSelectedToFront() },
                    onDismiss = { activeDialog = null }
                )
            } else {
                activeDialog = null
            }
        }

        ActiveCanvasDialog.SavedExams -> {
            SavedExamsDialog(
                activeDocId = state.document.id,
                activeTitle = state.document.title,
                savedDocs = state.savedDocuments,
                onRenameCurrent = { viewModel.renameCurrentDocument(it) },
                onCreateNew = { viewModel.createNewDocument(it) },
                onOpen = { viewModel.openDocument(it) },
                onDelete = { viewModel.deleteSavedDocument(it) },
                onDismiss = { activeDialog = null }
            )
        }

        ActiveCanvasDialog.About -> {
            AboutExamAppDialog(
                versionName = BuildConfig.VERSION_NAME,
                onDismiss = { activeDialog = null }
            )
        }

        null -> Unit
    }

    val openEditorForItem: (ExamItem) -> Unit = { item ->
        activeDialog = when (item.type) {
            ExamItemType.TEXT -> ActiveCanvasDialog.EditText(item, isNew = false)
            ExamItemType.FRACTION -> ActiveCanvasDialog.EditFraction(item.id, item.numerator, item.denominator, item.fractionGapPt)
            ExamItemType.ANGLE -> ActiveCanvasDialog.EditAngle(item)
            ExamItemType.SHAPE -> ActiveCanvasDialog.EditShape(item)
            ExamItemType.DIVIDER -> null
            ExamItemType.ROOT -> ActiveCanvasDialog.EditRoot(item.id, item.text, item.rootIndex, item.rootArabicRtl)
            ExamItemType.IMAGE -> ActiveCanvasDialog.ImageOptions(item.id)
            ExamItemType.TABLE -> ActiveCanvasDialog.EditTable(item)
        }
    }

    val openAddText: () -> Unit = {
        val created = viewModel.addTextItem("اكتب السؤال هنا...")
        activeDialog = ActiveCanvasDialog.EditText(created, isNew = true)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    if (availableUpdate != null) {
                        IconButton(
                            onClick = onOpenUpdateDialog,
                            modifier = Modifier.testTag("update_available_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "يتوفر تحديث جديد",
                                tint = Color(0xFFFDE68A)
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.addPage() },
                        modifier = Modifier.testTag("add_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NoteAdd,
                            contentDescription = "صفحة جديدة",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            try {
                                ExamCanvasPdfExporter.printDocument(
                                    context = context,
                                    documentModel = state.document,
                                    drawBorder = state.showBorderOnPdf
                                )
                            } catch (_: Exception) {
                                viewModel.showMessage("تعذّر فتح الطباعة")
                            }
                        },
                        modifier = Modifier.testTag("print_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "طباعة المستند PDF",
                            tint = Color.White
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "خيارات إضافية",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("الواجهة الرئيسية والتواصل") },
                                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenWelcomeCover()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("استيراد ملف Word (.docx)") },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    wordPickerLauncher.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            "application/msword",
                                            "text/plain"
                                        )
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("مشاركة PDF") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    try {
                                        ExamCanvasPdfExporter.sharePdf(
                                            context = context,
                                            documentModel = state.document,
                                            drawBorder = state.showBorderOnPdf
                                        )
                                    } catch (_: Exception) {
                                        viewModel.showMessage("تعذّرت مشاركة ملف PDF")
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تعديل الهامشة والتوقيع") },
                                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    activeDialog = ActiveCanvasDialog.EditHeaderFooter
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("المستندات المحفوظة") },
                                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    activeDialog = ActiveCanvasDialog.SavedExams
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (state.showBorderOnPdf) "إخفاء إطار الورقة في PDF"
                                        else "إظهار إطار الورقة في PDF"
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.togglePdfBorder()
                                }
                            )
                            if (state.document.pages.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("حذف الصفحة الحالية") },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.deleteCurrentPage()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("إعادة تعيين الصفحة") },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.resetCurrentPage()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حول التطبيق") },
                                onClick = {
                                    menuExpanded = false
                                    activeDialog = ActiveCanvasDialog.About
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.selectedItem == null) {
                            "اختر عنصراً لتحريكه، واضغط مرتين على النص لتعديله."
                        } else {
                            "العنصر محدد: اسحبه لتغيير مكانه أو اضغط مرتين لتعديل النص."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.document.pages.size > 1) {
                            "A4 • ${state.currentPageIndex + 1}/${state.document.pages.size}"
                        } else {
                            "A4"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = openAddText,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_item_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة عنصر", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Minimal update logo banner when a newer release is available
            if (availableUpdate != null) {
                Surface(
                    color = Color(0xFF0284C7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenUpdateDialog() }
                        .testTag("editor_update_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "تحديث",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "تحديث • الحالي ${availableUpdate.currentVersion} ← الجديد ${availableUpdate.latestVersion}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            // Microsoft Word-style grouped Ribbon bar (الرئيسية • إدراج • تخطيط • ملف)
            WordRibbonBar(
                state = state,
                onOpenFontPicker = { activeDialog = ActiveCanvasDialog.FontPicker },
                onOpenFontSizePicker = { activeDialog = ActiveCanvasDialog.FontSizePicker },
                onToggleBold = { viewModel.toggleSelectedBold() },
                onToggleUnderline = { viewModel.toggleUnderline() },
                onAdjustSize = { delta -> viewModel.adjustSelectedSize(delta) },
                onToggleSuperscript = { viewModel.toggleWordSuperscript() },
                onToggleSubscript = { viewModel.toggleWordSubscript() },
                onOpenSpacing = { activeDialog = ActiveCanvasDialog.TextSpacing },
                onOpenAiPhotoToText = { activeDialog = ActiveCanvasDialog.AiPhotoToText },
                onPickImage = {
                    addImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenWebMedia = { activeDialog = ActiveCanvasDialog.WebMediaPicker },
                onPickCropQuestion = {
                    addCropQuestionLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenTable = { activeDialog = ActiveCanvasDialog.EditTable(item = null) },
                onToggleDrawTable = { viewModel.setTableDrawMode(!state.tableDrawMode) },
                onAddDivider = { viewModel.addDivider() },
                onAddText = openAddText,
                onOpenFraction = {
                    activeDialog = ActiveCanvasDialog.EditFraction(
                        itemId = null,
                        num = if (state.englishDigits) "3" else "٣",
                        den = if (state.englishDigits) "4" else "٤"
                    )
                },
                onOpenRoot = {
                    if (state.wordPageFocused) {
                        val sample = if (state.englishDigits) "144" else "١٤٤"
                        viewModel.insertMathTokenIntoWordBody("\\arsqrt{$sample}")
                    } else {
                        activeDialog = ActiveCanvasDialog.EditRoot(
                            itemId = null,
                            radicand = if (state.englishDigits) "144" else "١٤٤",
                            index = "",
                            arabicRtl = !state.englishDigits
                        )
                    }
                },
                onOpenAngle = { activeDialog = ActiveCanvasDialog.EditAngle(item = null) },
                onOpenShape = { activeDialog = ActiveCanvasDialog.EditShape(item = null) },
                onToggleMarginDragMode = { viewModel.toggleMarginDragMode() },
                onOpenMarginsDialog = { activeDialog = ActiveCanvasDialog.PageMargins(state.currentPageIndex) },
                onOpenHeaderFooter = { activeDialog = ActiveCanvasDialog.EditHeaderFooter },
                onToggleFooterDivider = { viewModel.toggleFooterDivider() },
                onResetMarginPositions = { viewModel.resetAllHeaderFooterPositions() },
                onOpenBorders = { activeDialog = ActiveCanvasDialog.PageBorders },
                onOpenWatermark = { activeDialog = ActiveCanvasDialog.Watermark },
                onImportWord = {
                    wordPickerLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/msword",
                            "text/plain"
                        )
                    )
                },
                onAddPage = { viewModel.addPage() },
                onOpenSavedExams = { activeDialog = ActiveCanvasDialog.SavedExams },
                onPrintPdf = {
                    try {
                        ExamCanvasPdfExporter.printDocument(
                            context = context,
                            documentModel = state.document,
                            drawBorder = state.showBorderOnPdf
                        )
                    } catch (_: Exception) {
                        viewModel.showMessage("تعذّر فتح الطباعة")
                    }
                },
                onSharePdf = {
                    try {
                        ExamCanvasPdfExporter.sharePdf(
                            context = context,
                            documentModel = state.document,
                            drawBorder = state.showBorderOnPdf
                        )
                    } catch (_: Exception) {
                        viewModel.showMessage("تعذّرت مشاركة ملف PDF")
                    }
                },
                onTogglePdfBorder = { viewModel.togglePdfBorder() },
                onToggleEnglishDigits = { viewModel.toggleEnglishDigits() }
            )

            // Margin & Header/Footer Drag Mode Banner
            if (state.marginDragMode) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("margin_drag_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "اسحب الهوامش والنصوص:",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(
                            onClick = { viewModel.toggleFooterDivider() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("toggle_footer_divider_banner")
                        ) {
                            Icon(
                                imageVector = if (state.document.headerFooter.showFooterDivider) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (state.document.headerFooter.showFooterDivider) {
                                    "حذف خط السفلي"
                                } else {
                                    "إظهار خط السفلي"
                                },
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { viewModel.resetAllHeaderFooterPositions() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_margin_positions_banner")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "إعادة ضبط",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { viewModel.setMarginDragMode(false) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("finish_margin_drag_button")
                        ) {
                            Text(
                                text = "إنهاء",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Contextual Move + Rotate + Options bar when a floating item is selected
            if (state.selectedItem != null) {
                val selItem = state.selectedItem!!
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val editLabel = when (selItem.type) {
                            ExamItemType.IMAGE -> "تنسيق الصورة"
                            ExamItemType.ANGLE -> "تنسيق الزاوية"
                            ExamItemType.SHAPE -> "تنسيق الرسم"
                            ExamItemType.TEXT -> "تعديل النص"
                            ExamItemType.TABLE -> "تعديل الجدول"
                            ExamItemType.FRACTION -> "تعديل الكسر"
                            ExamItemType.ROOT -> "تعديل الجذر"
                            ExamItemType.DIVIDER -> null
                        }
                        if (editLabel != null) {
                            OutlinedButton(
                                onClick = { openEditorForItem(selItem) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("tool_edit_selected")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(editLabel, fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.nudgeSelectedItem(0f, -0.018f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nudge_up")
                        ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "تحريك للأعلى") }
                        IconButton(
                            onClick = { viewModel.nudgeSelectedItem(0f, 0.018f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nudge_down")
                        ) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "تحريك للأسفل") }
                        IconButton(
                            onClick = { viewModel.nudgeSelectedItem(0.02f, 0f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nudge_right")
                        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "تحريك لليمين") }
                        IconButton(
                            onClick = { viewModel.nudgeSelectedItem(-0.02f, 0f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nudge_left")
                        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "تحريك لليسار") }
                        IconButton(
                            onClick = { viewModel.rotateSelectedItem(-15f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("rotate_ccw")
                        ) { Icon(Icons.Default.RotateLeft, contentDescription = "تدوير عكس العقارب") }
                        IconButton(
                            onClick = { viewModel.rotateSelectedItem(15f) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("rotate_cw")
                        ) { Icon(Icons.Default.RotateRight, contentDescription = "تدوير مع العقارب") }
                        IconButton(
                            onClick = { viewModel.sendSelectedToBack() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("tool_send_back")
                        ) { Icon(Icons.Default.FlipToBack, contentDescription = "خلف النص") }
                        IconButton(
                            onClick = { viewModel.bringSelectedToFront() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("tool_bring_front")
                        ) { Icon(Icons.Default.FlipToFront, contentDescription = "أمام النص") }
                        IconButton(
                            onClick = { viewModel.deleteSelectedItem() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("tool_delete")
                        ) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف") }
                    }
                }
            }

            // Continuous Word-like Page Strip + Zoom Controls
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.adjustPaperZoom(-0.12f) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("paper_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "تصغير الورقة", modifier = Modifier.size(19.dp))
                    }
                    Text(
                        text = "${(state.paperZoom * 100).roundToInt()}%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { viewModel.adjustPaperZoom(0.12f) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("paper_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "تكبير الورقة", modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "الصفحات (${state.document.pages.size}):",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.document.pages.forEachIndexed { idx, _ ->
                        FilterChip(
                            selected = idx == state.currentPageIndex,
                            onClick = { viewModel.selectPage(idx, requestScroll = true) },
                            label = { Text("${idx + 1}", fontSize = 11.5.sp) }
                        )
                    }
                }
            }

            if (state.tableDrawMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("table_draw_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Draw,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "اسحب على الورقة لرسم الجدول:",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(
                            onClick = { viewModel.setTableDrawDimensions(state.tableDrawRows - 1, state.tableDrawCols) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.Default.Remove, contentDescription = "إنقاص صف") }
                        Text(
                            text = "${state.tableDrawRows} صف",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { viewModel.setTableDrawDimensions(state.tableDrawRows + 1, state.tableDrawCols) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.Default.Add, contentDescription = "زيادة صف") }
                        IconButton(
                            onClick = { viewModel.setTableDrawDimensions(state.tableDrawRows, state.tableDrawCols - 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.Default.Remove, contentDescription = "إنقاص عمود") }
                        Text(
                            text = "${state.tableDrawCols} عمود",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { viewModel.setTableDrawDimensions(state.tableDrawRows, state.tableDrawCols + 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.Default.Add, contentDescription = "زيادة عمود") }
                        TextButton(
                            onClick = { viewModel.setTableDrawMode(false) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cancel_draw_table_button")
                        ) {
                            Text("إنهاء", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Vertically stacked A4 Word-style pages (Page 2 sits right below Page 1!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { viewModel.selectItem(null) })
                    }
            ) {
                val baseSheetWidthDp = (maxWidth - 20.dp).coerceIn(220.dp, 680.dp)
                val zoomedSheetWidthDp = (baseSheetWidthDp * state.paperZoom).coerceAtLeast(180.dp)
                val allowHScroll = zoomedSheetWidthDp > maxWidth - 8.dp
                val hScrollState = rememberScrollState()
                val containerWidthDp = if (allowHScroll) zoomedSheetWidthDp + 24.dp else maxWidth

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (allowHScroll) Modifier.horizontalScroll(hScrollState) else Modifier)
                ) {
                    LazyColumn(
                        state = pagesListState,
                        modifier = Modifier
                            .width(containerWidthDp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                    itemsIndexed(
                        items = state.document.pages,
                        key = { _, p -> p.id }
                    ) { pageIndex, page ->
                        val isFirstPage = pageIndex == 0
                        val isLastPage = pageIndex == state.document.pages.lastIndex
                        val isActivePage = pageIndex == state.currentPageIndex
                        var localPaperSize by remember(page.id) { mutableStateOf(IntSize.Zero) }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(zoomedSheetWidthDp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append("صفحة ${pageIndex + 1} من ${state.document.pages.size}")
                                        val hf = state.document.headerFooter
                                        val hasH = hf.showHeader && (isFirstPage || hf.repeatHeaderOnAllPages)
                                        val hasF = hf.showFooter && (isLastPage || hf.repeatFooterOnAllPages)
                                        when {
                                            hasH && hasF -> append(" • الترويسة والتذييل")
                                            hasH -> append(" • الترويسة")
                                            hasF -> append(" • التذييل")
                                        }
                                        if (page.topMarginPt != null || page.bottomMarginPt != null || page.sideMarginPt != null) {
                                            append(" • هوامش مخصصة")
                                        }
                                    },
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (isActivePage) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActivePage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { activeDialog = ActiveCanvasDialog.PageMargins(pageIndex) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("page_margins_chip_$pageIndex")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "هوامش الصفحة ${pageIndex + 1}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "الهوامش",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // LTR coordinate space + fontScale locked to 1f so (x, y) and line heights match A4 PDF 1:1
                            val rawPaperDensity = LocalDensity.current
                            val fixedPaperDensity = remember(rawPaperDensity.density) {
                                Density(density = rawPaperDensity.density, fontScale = 1f)
                            }
                            CompositionLocalProvider(
                                LocalLayoutDirection provides LayoutDirection.Ltr,
                                LocalDensity provides fixedPaperDensity
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(210f / 297f)
                                        .shadow(if (isActivePage) 8.dp else 4.dp, RoundedCornerShape(1.dp))
                                        .background(Color.White)
                                        .border(
                                            BorderStroke(
                                                if (isActivePage) 1.8.dp else 1.dp,
                                                if (isActivePage) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                            )
                                        )
                                        .clipToBounds()
                                        .onSizeChanged { localPaperSize = it }
                                        .pointerInput(page.id, pageIndex) {
                                            detectTapGestures(onTap = { viewModel.focusWordPageInput(pageIndex) })
                                        }
                                        .testTag("a4_page_$pageIndex")
                                ) {
                                    val pageFontFamily = remember(page.fontFamilyName) {
                                        ExamFontOption.fromKey(page.fontFamilyName).composeFamily
                                    }

                                    // Watermark + Official border + first-page header + last-page footer
                                    ExamCanvasOfficialFrameOverlay(
                                        headerFooter = state.document.headerFooter,
                                        paperWidthPx = localPaperSize.width,
                                        paperHeightPx = localPaperSize.height,
                                        isFirstPage = isFirstPage,
                                        isLastPage = isLastPage,
                                        watermark = state.document.watermark,
                                        marginDragMode = state.marginDragMode,
                                        onEditHeaderFooter = {
                                            activeDialog = ActiveCanvasDialog.EditHeaderFooter
                                        },
                                        onRibbonTransformChange = { wScale, hScale, offX, offY ->
                                            viewModel.updateHeaderRibbonTransform(wScale, hScale, offX, offY)
                                        },
                                        onHeaderFooterChange = { updatedHf ->
                                            viewModel.updateHeaderFooter(updatedHf)
                                        }
                                    )

                                    val orderedItems = remember(page.items) {
                                        page.items.sortedBy { it.zIndex }
                                    }

                                    // Background floating items layered behind text (zIndex < 0)
                                    orderedItems.filter { it.zIndex < 0 }.forEach { item ->
                                        ExamCanvasItemView(
                                            item = item,
                                            paperWidthPx = localPaperSize.width,
                                            paperHeightPx = localPaperSize.height,
                                            isSelected = isActivePage && item.id == state.selectedItemId,
                                            pageFontFamily = pageFontFamily,
                                            onSelect = { viewModel.selectItemOnPage(pageIndex, item.id) },
                                            onDoubleTap = {
                                                viewModel.selectItemOnPage(pageIndex, item.id)
                                                openEditorForItem(item)
                                            },
                                            onMove = { newX, newY -> viewModel.moveItemOnPage(pageIndex, item.id, newX, newY) },
                                            onResizeImageDelta = { delta -> viewModel.resizeSelectedImage(delta) },
                                            onResizeShapeDelta = { delta -> viewModel.resizeSelectedShapeDelta(delta) },
                                            onResizeTableCol = { colIdx, delta -> viewModel.resizeTableColumnDivider(pageIndex, item.id, colIdx, delta) },
                                            onResizeTableRow = { rowIdx, deltaPt -> viewModel.resizeTableRowHeight(pageIndex, item.id, rowIdx, deltaPt) }
                                        )
                                    }

                                    // Direct Microsoft Word-like editable body on THIS page
                                    WordPageDirectBody(
                                        page = page,
                                        headerFooter = state.document.headerFooter,
                                        paperWidthPx = localPaperSize.width,
                                        paperHeightPx = localPaperSize.height,
                                        isFirstPage = isFirstPage,
                                        isLastPage = isLastPage,
                                        isFocused = isActivePage && state.wordPageFocused,
                                        activeSelection = if (isActivePage) state.wordSelection else null,
                                        focusRequestToken = if (isActivePage) state.wordFocusRequestToken else 0,
                                        pendingMathFocusOffset = if (isActivePage) state.pendingWordMathFocusOffset else null,
                                        onClearPendingMathFocus = { viewModel.clearPendingWordMathFocus() },
                                        onFocusChange = { focused ->
                                            if (focused) {
                                                viewModel.setWordPageFocusedOnPage(pageIndex, true)
                                            } else if (isActivePage) {
                                                viewModel.setWordPageFocusedOnPage(pageIndex, false)
                                            }
                                        },
                                        onSelectionChange = { sel -> viewModel.updateWordSelectionOnPage(pageIndex, sel) },
                                        onBodyTextChange = { text, sel -> viewModel.onWordBodyEditedOnPage(pageIndex, text, sel) },
                                        onBodyTextChangeWithLang = { text, sel, kbIsEn ->
                                            viewModel.onWordBodyEditedOnPage(pageIndex, text, sel, kbIsEn)
                                        },
                                        onAdjustFractionGap = { delta -> viewModel.adjustWordFractionGap(delta) },
                                        onConvertFractionToFloating = { updatedBody, num, den ->
                                            viewModel.convertInlineFractionToFloating(updatedBody, num, den)
                                        },
                                        onPageOverflow = { keepText, overflowText, cursorInOverflow ->
                                            viewModel.handlePageWordOverflow(pageIndex, keepText, overflowText, cursorInOverflow)
                                        },
                                        onDeleteEmptyPageAndFocusPrev = {
                                            viewModel.removeEmptySecondaryPageAndFocusPrev(pageIndex)
                                        },
                                        nextPageText = state.document.pages.getOrNull(pageIndex + 1)?.wordBody.orEmpty(),
                                        nextPageHasItems = state.document.pages.getOrNull(pageIndex + 1)?.items?.isNotEmpty() == true,
                                        onPullFromNextPage = { pulledLen, newCurr, remNext ->
                                            viewModel.handlePullFromNextPage(pageIndex, pulledLen, newCurr, remNext)
                                        },
                                        onMergeWithPrevPageAtStart = {
                                            viewModel.mergePageWithPrevAtStart(pageIndex)
                                        }
                                    )

                                    // Foreground floating items on top of Word body (zIndex >= 0)
                                    orderedItems.filter { it.zIndex >= 0 }.forEach { item ->
                                        ExamCanvasItemView(
                                            item = item,
                                            paperWidthPx = localPaperSize.width,
                                            paperHeightPx = localPaperSize.height,
                                            isSelected = isActivePage && item.id == state.selectedItemId,
                                            pageFontFamily = pageFontFamily,
                                            onSelect = { viewModel.selectItemOnPage(pageIndex, item.id) },
                                            onDoubleTap = {
                                                viewModel.selectItemOnPage(pageIndex, item.id)
                                                openEditorForItem(item)
                                            },
                                            onMove = { newX, newY -> viewModel.moveItemOnPage(pageIndex, item.id, newX, newY) },
                                            onResizeImageDelta = { delta -> viewModel.resizeSelectedImage(delta) },
                                            onResizeShapeDelta = { delta -> viewModel.resizeSelectedShapeDelta(delta) },
                                            onResizeTableCol = { colIdx, delta -> viewModel.resizeTableColumnDivider(pageIndex, item.id, colIdx, delta) },
                                            onResizeTableRow = { rowIdx, deltaPt -> viewModel.resizeTableRowHeight(pageIndex, item.id, rowIdx, deltaPt) }
                                        )
                                    }

                                    // Draggable top/bottom/side page margin guide lines when marginDragMode is active
                                    if (state.marginDragMode && localPaperSize.width > 0 && localPaperSize.height > 0) {
                                        DraggablePageMarginsOverlay(
                                            pageIndex = pageIndex,
                                            page = page,
                                            headerFooter = state.document.headerFooter,
                                            paperWidthPx = localPaperSize.width,
                                            paperHeightPx = localPaperSize.height,
                                            isFirstPage = isFirstPage,
                                            isLastPage = isLastPage,
                                            onMarginsChanged = { topPt, bottomPt, sidePt ->
                                                viewModel.updatePageMargins(
                                                    pageIndex = pageIndex,
                                                    topMarginPt = topPt,
                                                    bottomMarginPt = bottomPt,
                                                    sideMarginPt = sidePt,
                                                    applyToAllPages = false,
                                                    showHeader = state.document.headerFooter.showHeader,
                                                    showFooter = state.document.headerFooter.showFooter,
                                                    showFooterDivider = state.document.headerFooter.showFooterDivider
                                                )
                                            }
                                        )
                                    }

                                    // Interactive drag-to-draw table overlay on top of the page
                                    if (state.tableDrawMode && localPaperSize.width > 0 && localPaperSize.height > 0) {
                                        var drawStart by remember(page.id) { mutableStateOf<Offset?>(null) }
                                        var drawEnd by remember(page.id) { mutableStateOf<Offset?>(null) }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0x141D4ED8))
                                                .pointerInput(page.id, pageIndex, localPaperSize, state.tableDrawRows, state.tableDrawCols) {
                                                    detectDragGestures(
                                                        onDragStart = { offset ->
                                                            drawStart = offset
                                                            drawEnd = offset
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            drawEnd = Offset(
                                                                change.position.x.coerceIn(0f, localPaperSize.width.toFloat()),
                                                                change.position.y.coerceIn(0f, localPaperSize.height.toFloat())
                                                            )
                                                        },
                                                        onDragCancel = {
                                                            drawStart = null
                                                            drawEnd = null
                                                        },
                                                        onDragEnd = {
                                                            val s = drawStart
                                                            val e = drawEnd
                                                            drawStart = null
                                                            drawEnd = null
                                                            if (s != null && e != null) {
                                                                val left = minOf(s.x, e.x)
                                                                val top = minOf(s.y, e.y)
                                                                val w = abs(e.x - s.x)
                                                                val h = abs(e.y - s.y)
                                                                if (w >= 48f && h >= 28f) {
                                                                    viewModel.commitDrawnTable(
                                                                        pageIndex = pageIndex,
                                                                        leftFrac = left / localPaperSize.width.toFloat(),
                                                                        topFrac = top / localPaperSize.height.toFloat(),
                                                                        widthFrac = w / localPaperSize.width.toFloat(),
                                                                        heightFrac = h / localPaperSize.height.toFloat()
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                                .testTag("table_draw_overlay_$pageIndex")
                                        ) {
                                            val s = drawStart
                                            val e = drawEnd
                                            if (s != null && e != null) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val left = minOf(s.x, e.x)
                                                    val top = minOf(s.y, e.y)
                                                    val w = abs(e.x - s.x)
                                                    val h = abs(e.y - s.y)
                                                    if (w > 4f && h > 4f) {
                                                        val accent = Color(0xFF1D4ED8)
                                                        drawRect(
                                                            color = Color(0x221D4ED8),
                                                            topLeft = Offset(left, top),
                                                            size = Size(w, h)
                                                        )
                                                        drawRect(
                                                            color = accent,
                                                            topLeft = Offset(left, top),
                                                            size = Size(w, h),
                                                            style = Stroke(
                                                                width = 2.dp.toPx(),
                                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                                                            )
                                                        )
                                                        val rCount = state.tableDrawRows.coerceIn(1, 12)
                                                        val cCount = state.tableDrawCols.coerceIn(1, 8)
                                                        for (r in 1 until rCount) {
                                                            val y = top + (h * r / rCount)
                                                            drawLine(
                                                                color = accent.copy(alpha = 0.75f),
                                                                start = Offset(left, y),
                                                                end = Offset(left + w, y),
                                                                strokeWidth = 1.2.dp.toPx()
                                                            )
                                                        }
                                                        for (c in 1 until cCount) {
                                                            val x = left + (w * c / cCount)
                                                            drawLine(
                                                                color = accent.copy(alpha = 0.75f),
                                                                start = Offset(x, top),
                                                                end = Offset(x, top + h),
                                                                strokeWidth = 1.2.dp.toPx()
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Convenient Word-style button right beneath the last page to append another sheet
                    item(key = "append_page_footer_button") {
                        OutlinedButton(
                            onClick = { viewModel.addPage() },
                            modifier = Modifier
                                .padding(top = 4.dp, bottom = 72.dp)
                                .testTag("append_page_below_button")
                        ) {
                            Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة صفحة جديدة أسفل هذه الصفحة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun CanvasToolButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        colors = if (active) {
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            ButtonDefaults.outlinedButtonColors()
        },
        border = if (active) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        },
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
