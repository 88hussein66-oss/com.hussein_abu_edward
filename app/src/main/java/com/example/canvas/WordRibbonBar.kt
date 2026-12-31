package com.example.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subscript
import androidx.compose.material.icons.filled.Superscript
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ExamFontOption
import kotlin.math.roundToInt

/**
 * Microsoft Word-style grouped Ribbon bar with zero hidden horizontal scrolling:
 * - Row 1: الرئيسية • إدراج • تخطيط • ملف
 * - Row 2: Font family • Bold • Underline • Size (- / N / +) • More (x², x₂, spacing)
 * - Row 3: Zoom (- / % / +) • Digits toggle (١٢٣ / 123) • AI (صورة←نص) • Pages selector
 */
@Composable
fun WordRibbonBar(
    state: ExamCanvasUiState,
    onOpenFontPicker: () -> Unit,
    onOpenFontSizePicker: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleUnderline: () -> Unit,
    onAdjustSize: (Float) -> Unit,
    onToggleSuperscript: () -> Unit,
    onToggleSubscript: () -> Unit,
    onOpenSpacing: () -> Unit,
    // Zoom & Pages actions grouped together right next to digits/AI
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onSelectPage: (Int) -> Unit,
    // Insert actions
    onOpenAiPhotoToText: () -> Unit,
    onPickImage: () -> Unit,
    onOpenWebMedia: () -> Unit,
    onPickCropQuestion: () -> Unit,
    onOpenTable: () -> Unit,
    onToggleDrawTable: () -> Unit,
    onAddDivider: () -> Unit,
    onAddText: () -> Unit,
    onOpenFraction: () -> Unit,
    onOpenRoot: () -> Unit,
    onOpenAngle: () -> Unit,
    onOpenShape: () -> Unit,
    // Layout actions
    onToggleMarginDragMode: () -> Unit,
    onOpenMarginsDialog: () -> Unit,
    onOpenHeaderFooter: () -> Unit,
    onToggleFooterDivider: () -> Unit,
    onResetMarginPositions: () -> Unit,
    onOpenBorders: () -> Unit,
    onOpenWatermark: () -> Unit,
    // File actions
    onImportWord: () -> Unit,
    onAddPage: () -> Unit,
    onOpenSavedExams: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onTogglePdfBorder: () -> Unit,
    onToggleEnglishDigits: () -> Unit,
    onConvertPageDigitsToArabic: () -> Unit = {},
    onConvertPageDigitsToEnglish: () -> Unit = {}
) {
    var showHomeRow by remember { mutableStateOf(true) }
    var insertExpanded by remember { mutableStateOf(false) }
    var layoutExpanded by remember { mutableStateOf(false) }
    var fileExpanded by remember { mutableStateOf(false) }
    var moreFormatExpanded by remember { mutableStateOf(false) }
    var pagesMenuExpanded by remember { mutableStateOf(false) }

    val activeFont = remember(state.activeFontFamilyNameDisplay) {
        ExamFontOption.fromKey(state.activeFontFamilyNameDisplay)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Fixed Word-style Ribbon tabs (zero hidden scrolling!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RibbonTabButton(
                    label = "الرئيسية",
                    active = showHomeRow,
                    hasDropdown = false,
                    testTag = "ribbon_tab_home",
                    onClick = { showHomeRow = !showHomeRow },
                    modifier = Modifier.weight(1f)
                )

                Box(modifier = Modifier.weight(1f)) {
                    RibbonTabButton(
                        label = "إدراج",
                        active = insertExpanded || state.tableDrawMode,
                        hasDropdown = true,
                        testTag = "ribbon_tab_insert",
                        onClick = { insertExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = insertExpanded,
                        onDismissRequest = { insertExpanded = false }
                    ) {
                        RibbonMenuHeader("الذكاء الاصطناعي والصور")
                        RibbonMenuItem("ترتيب ذكي من صورة أو نص", Icons.Default.AutoAwesome) {
                            insertExpanded = false; onOpenAiPhotoToText()
                        }
                        RibbonMenuItem("صورة من الجهاز", Icons.Default.Image) {
                            insertExpanded = false; onPickImage()
                        }
                        RibbonMenuItem("صور وأشكال من النت", Icons.Default.TravelExplore) {
                            insertExpanded = false; onOpenWebMedia()
                        }
                        RibbonMenuItem("قص سؤال من صورة", Icons.Default.Crop) {
                            insertExpanded = false; onPickCropQuestion()
                        }
                        HorizontalDivider()
                        RibbonMenuHeader("الجداول والعناصر")
                        RibbonMenuItem("إدراج جدول", Icons.Default.TableChart) {
                            insertExpanded = false; onOpenTable()
                        }
                        RibbonMenuItem(
                            if (state.tableDrawMode) "إنهاء رسم الجدول" else "رسم جدول بالسحب",
                            Icons.Default.Draw
                        ) {
                            insertExpanded = false; onToggleDrawTable()
                        }
                        RibbonMenuItem("خط فاصل", Icons.Default.HorizontalRule) {
                            insertExpanded = false; onAddDivider()
                        }
                        RibbonMenuItem("مربع نص حر", Icons.Default.TextFields) {
                            insertExpanded = false; onAddText()
                        }
                        HorizontalDivider()
                        RibbonMenuHeader("الرياضيات والهندسة")
                        RibbonMenuItem("كسر رياضي", Icons.Default.Functions) {
                            insertExpanded = false; onOpenFraction()
                        }
                        RibbonMenuItem("جذر تربيعي / تكعيبي", Icons.Default.Functions) {
                            insertExpanded = false; onOpenRoot()
                        }
                        RibbonMenuItem("زاوية هندسية", Icons.Default.ChangeHistory) {
                            insertExpanded = false; onOpenAngle()
                        }
                        RibbonMenuItem("رسم هندسي (مثلث، مربع...)", Icons.Outlined.Hexagon) {
                            insertExpanded = false; onOpenShape()
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    RibbonTabButton(
                        label = "تخطيط",
                        active = layoutExpanded || state.marginDragMode,
                        hasDropdown = true,
                        testTag = "ribbon_tab_layout",
                        onClick = { layoutExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = layoutExpanded,
                        onDismissRequest = { layoutExpanded = false }
                    ) {
                        RibbonMenuHeader("الهوامش والترويسة والتذييل")
                        RibbonMenuItem(
                            if (state.marginDragMode) "إنهاء سحب الهوامش" else "تحريك الهوامش ونصوصها بالسحب",
                            Icons.Default.OpenWith
                        ) {
                            layoutExpanded = false; onToggleMarginDragMode()
                        }
                        RibbonMenuItem("ضبط الهوامش بدقة (أرقام)", Icons.Default.Tune) {
                            layoutExpanded = false; onOpenMarginsDialog()
                        }
                        RibbonMenuItem("تعديل نصوص الترويسة والتذييل", Icons.Default.Title) {
                            layoutExpanded = false; onOpenHeaderFooter()
                        }
                        RibbonMenuItem(
                            if (state.document.headerFooter.showFooterDivider) {
                                "حذف الخط في الهامش السفلي"
                            } else {
                                "إظهار الخط في الهامش السفلي"
                            },
                            if (state.document.headerFooter.showFooterDivider) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            }
                        ) {
                            layoutExpanded = false; onToggleFooterDivider()
                        }
                        RibbonMenuItem("إعادة ضبط مواقع نصوص الهوامش", Icons.Default.RestartAlt) {
                            layoutExpanded = false; onResetMarginPositions()
                        }
                        HorizontalDivider()
                        RibbonMenuHeader("تصميم الورقة")
                        RibbonMenuItem("إطارات الصفحة", Icons.Default.BorderOuter) {
                            layoutExpanded = false; onOpenBorders()
                        }
                        RibbonMenuItem("علامة مائية", Icons.Default.BrandingWatermark) {
                            layoutExpanded = false; onOpenWatermark()
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    RibbonTabButton(
                        label = "ملف",
                        active = fileExpanded,
                        hasDropdown = true,
                        testTag = "ribbon_tab_file",
                        onClick = { fileExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = fileExpanded,
                        onDismissRequest = { fileExpanded = false }
                    ) {
                        RibbonMenuItem("استيراد ملف Word (.docx)", Icons.Default.Description) {
                            fileExpanded = false; onImportWord()
                        }
                        RibbonMenuItem("صفحة جديدة", Icons.Default.NoteAdd) {
                            fileExpanded = false; onAddPage()
                        }
                        RibbonMenuItem("المستندات المحفوظة", Icons.Default.FolderOpen) {
                            fileExpanded = false; onOpenSavedExams()
                        }
                        HorizontalDivider()
                        RibbonMenuItem("طباعة PDF", Icons.Default.Print) {
                            fileExpanded = false; onPrintPdf()
                        }
                        RibbonMenuItem("مشاركة PDF", Icons.Default.Share) {
                            fileExpanded = false; onSharePdf()
                        }
                        RibbonMenuItem(
                            if (state.showBorderOnPdf) "إخفاء إطار الورقة في PDF" else "إظهار إطار الورقة في PDF",
                            if (state.showBorderOnPdf) Icons.Default.VisibilityOff else Icons.Default.Visibility
                        ) {
                            fileExpanded = false; onTogglePdfBorder()
                        }
                        HorizontalDivider()
                        RibbonMenuHeader("تحويل الأرقام في الصفحة")
                        RibbonMenuItem("تحويل كل أرقام الصفحة للعربية (٠-٩)", Icons.Default.Functions) {
                            fileExpanded = false; onConvertPageDigitsToArabic()
                        }
                        RibbonMenuItem("تحويل كل أرقام الصفحة للإنكليزية (0-9)", Icons.Default.Functions) {
                            fileExpanded = false; onConvertPageDigitsToEnglish()
                        }
                    }
                }
            }

            // Row 2: Fixed Home formatting bar (NO horizontal scroll!)
            if (showHomeRow) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Font Family Selector Chip (shows selected text / typing cursor font!)
                    OutlinedButton(
                        onClick = onOpenFontPicker,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("tool_font_family")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FontDownload,
                            contentDescription = "نوع الخط",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = activeFont.labelAr,
                            fontFamily = activeFont.composeFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(3.dp))

                    // Bold toggle
                    CompactFormatButton(
                        icon = Icons.Default.FormatBold,
                        contentDescription = "غامق",
                        active = state.isCurrentBoldActive,
                        testTag = "tool_bold",
                        onClick = onToggleBold
                    )

                    Spacer(modifier = Modifier.width(2.dp))

                    // Underline toggle
                    CompactFormatButton(
                        icon = Icons.Default.FormatUnderlined,
                        contentDescription = "تسطير",
                        active = state.isCurrentUnderlineActive,
                        testTag = "tool_underline",
                        onClick = onToggleUnderline
                    )

                    Spacer(modifier = Modifier.width(3.dp))

                    // Font size stepper: - [14] +
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        color = Color.Transparent
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustSize(-1f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_size_down")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "تصغير الخط", modifier = Modifier.size(16.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenFontSizePicker() }
                                    .padding(horizontal = 4.dp)
                                    .testTag("tool_font_size_picker")
                            ) {
                                Text(
                                    text = "${state.activeFontSizeDisplaySp.roundToInt()}",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onAdjustSize(1f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_size_up")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "تكبير الخط", modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Overflow formatting menu: x², x₂, spacing, font size picker
                    Box {
                        CompactFormatButton(
                            icon = Icons.Default.MoreHoriz,
                            contentDescription = "تنسيقات إضافية",
                            active = moreFormatExpanded || state.wordTypingSuperscript || state.wordTypingSubscript,
                            testTag = "tool_more_format",
                            onClick = { moreFormatExpanded = true }
                        )
                        DropdownMenu(
                            expanded = moreFormatExpanded,
                            onDismissRequest = { moreFormatExpanded = false }
                        ) {
                            RibbonMenuItem("اختيار حجم الخط بدقة", Icons.Default.Tune) {
                                moreFormatExpanded = false; onOpenFontSizePicker()
                            }
                            RibbonMenuItem(
                                if (state.wordTypingSuperscript) "إلغاء الأس x²" else "أس علوي x²",
                                Icons.Default.Superscript
                            ) {
                                moreFormatExpanded = false; onToggleSuperscript()
                            }
                            RibbonMenuItem(
                                if (state.wordTypingSubscript) "إلغاء الدليل x₂" else "دليل سفلي x₂",
                                Icons.Default.Subscript
                            ) {
                                moreFormatExpanded = false; onToggleSubscript()
                            }
                            RibbonMenuItem("تباعد الأسطر والنصوص", Icons.Default.FormatLineSpacing) {
                                moreFormatExpanded = false; onOpenSpacing()
                            }
                        }
                    }
                }
            }

            // Row 3: Grouped Zoom + Digits Toggle (١٢٣ / 123) + AI + Pages (NO scattered horizontal scrolling!)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Zoom Controls
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onZoomOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("paper_zoom_out")
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "تصغير الورقة", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${(state.paperZoom * 100).roundToInt()}%",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = onZoomIn,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("paper_zoom_in")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "تكبير الورقة", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Visible one-tap Arabic / English digits toggle (١٢٣ / 123)
                    OutlinedButton(
                        onClick = onToggleEnglishDigits,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (state.englishDigits) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                Color.Transparent
                            }
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_toggle_digits")
                    ) {
                        Text(
                            text = if (state.englishDigits) "123" else "١٢٣",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Quick AI photo->text shortcut right next to Zoom & Digits
                    OutlinedButton(
                        onClick = onOpenAiPhotoToText,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_ai_photo_ocr")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "صورة←نص",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Compact Pages Switcher Dropdown (no horizontal scroll!)
                    Box {
                        TextButton(
                            onClick = { pagesMenuExpanded = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pages_dropdown_button")
                        ) {
                            Text(
                                text = "ص ${state.currentPageIndex + 1}/${state.document.pages.size}",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        DropdownMenu(
                            expanded = pagesMenuExpanded,
                            onDismissRequest = { pagesMenuExpanded = false }
                        ) {
                            state.document.pages.forEachIndexed { idx, _ ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "صفحة ${idx + 1}",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = if (idx == state.currentPageIndex) FontWeight.Bold else FontWeight.Normal,
                                            color = if (idx == state.currentPageIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        pagesMenuExpanded = false
                                        onSelectPage(idx)
                                    }
                                )
                            }
                            HorizontalDivider()
                            RibbonMenuItem("إضافة صفحة جديدة", Icons.Default.NoteAdd) {
                                pagesMenuExpanded = false
                                onAddPage()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RibbonTabButton(
    label: String,
    active: Boolean,
    hasDropdown: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 12.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasDropdown) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactFormatButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun RibbonMenuHeader(title: String) {
    Text(
        text = title,
        fontFamily = CairoFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
private fun RibbonMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                fontFamily = CairoFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        },
        onClick = onClick
    )
}
