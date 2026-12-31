package com.example.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
 * Microsoft Word-style grouped Ribbon bar replacing the flat scrolling toolbar.
 * Organizes all tools cleanly under visible dropdown menus: الرئيسية • إدراج • تخطيط • ملف
 * with a compact Home formatting strip for one-tap font, bold, underline, size, and spacing.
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
    onToggleEnglishDigits: () -> Unit
) {
    var showHomeRow by remember { mutableStateOf(true) }
    var insertExpanded by remember { mutableStateOf(false) }
    var layoutExpanded by remember { mutableStateOf(false) }
    var fileExpanded by remember { mutableStateOf(false) }

    val activeFont = remember(state.currentPage.fontFamilyName) {
        ExamFontOption.fromKey(state.currentPage.fontFamilyName)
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
                        RibbonMenuItem(
                            if (state.englishDigits) "الأرقام الافتراضية: إنكليزية (0-9)" else "الأرقام الافتراضية: عربية (٠-٩)",
                            Icons.Default.Functions
                        ) {
                            fileExpanded = false; onToggleEnglishDigits()
                        }
                    }
                }
            }

            // Row 2: Compact Home formatting bar (always visible by default like Microsoft Word!)
            if (showHomeRow) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Font Family Selector Chip
                    OutlinedButton(
                        onClick = onOpenFontPicker,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_font_family")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FontDownload,
                            contentDescription = "نوع الخط",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = activeFont.labelAr,
                            fontFamily = activeFont.composeFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Bold toggle
                    CompactFormatButton(
                        icon = Icons.Default.FormatBold,
                        contentDescription = "غامق",
                        active = state.isCurrentBoldActive,
                        testTag = "tool_bold",
                        onClick = onToggleBold
                    )

                    // Underline toggle
                    CompactFormatButton(
                        icon = Icons.Default.FormatUnderlined,
                        contentDescription = "تسطير",
                        active = state.isCurrentUnderlineActive,
                        testTag = "tool_underline",
                        onClick = onToggleUnderline
                    )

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
                                Icon(Icons.Default.Remove, contentDescription = "تصغير الخط", modifier = Modifier.size(18.dp))
                            }
                            TextButton(
                                onClick = onOpenFontSizePicker,
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tool_font_size_picker")
                            ) {
                                Text(
                                    text = "${state.activeFontSizeDisplaySp.roundToInt()}",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 13.sp,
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
                                Icon(Icons.Default.Add, contentDescription = "تكبير الخط", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Superscript x²
                    CompactFormatButton(
                        icon = Icons.Default.Superscript,
                        contentDescription = "أس x²",
                        active = state.selectedItem == null && state.wordTypingSuperscript,
                        testTag = "tool_superscript",
                        onClick = onToggleSuperscript
                    )

                    // Subscript x₂
                    CompactFormatButton(
                        icon = Icons.Default.Subscript,
                        contentDescription = "دليل x₂",
                        active = state.selectedItem == null && state.wordTypingSubscript,
                        testTag = "tool_subscript",
                        onClick = onToggleSubscript
                    )

                    // Line / Letter spacing
                    CompactFormatButton(
                        icon = Icons.Default.FormatLineSpacing,
                        contentDescription = "تباعد الأسطر",
                        active = false,
                        testTag = "tool_spacing",
                        onClick = onOpenSpacing
                    )

                    // Quick AI button right on Home bar for fast teacher access
                    OutlinedButton(
                        onClick = onOpenAiPhotoToText,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.tertiary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_ai_photo_ocr")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "صورة←نص",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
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
