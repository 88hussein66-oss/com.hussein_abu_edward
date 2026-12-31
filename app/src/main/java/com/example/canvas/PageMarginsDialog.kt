package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import kotlin.math.roundToInt

/**
 * Interactive top / bottom / side margin editor supporting per-page customization
 * (e.g. different margins on Page 1 vs Page 2) or applying to all pages at once.
 */
@Composable
fun PageMarginsDialog(
    pageIndex: Int,
    totalPages: Int,
    page: ExamPage,
    headerFooter: ExamHeaderFooter,
    onApply: (
        topMarginPt: Float?,
        bottomMarginPt: Float?,
        sideMarginPt: Float?,
        applyToAllPages: Boolean,
        showHeader: Boolean,
        showFooter: Boolean,
        showFooterDivider: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val isFirstPage = pageIndex == 0
    val isLastPage = pageIndex == (totalPages - 1).coerceAtLeast(0)
    val initialResolved = remember(page.id, headerFooter.showHeader, headerFooter.showFooter) {
        ExamPageMargins.resolve(page, headerFooter, isFirstPage, isLastPage)
    }

    var applyToAll by remember { mutableStateOf(false) }
    var useAutoDefaults by remember {
        mutableStateOf(page.topMarginPt == null && page.bottomMarginPt == null && page.sideMarginPt == null)
    }
    var topPt by remember { mutableFloatStateOf(initialResolved.topPt) }
    var bottomPt by remember { mutableFloatStateOf(initialResolved.bottomMarginFromEdgePt) }
    var sidePt by remember { mutableFloatStateOf(initialResolved.sidePt) }
    var showHeader by remember { mutableStateOf(headerFooter.showHeader) }
    var showFooter by remember { mutableStateOf(headerFooter.showFooter) }
    var showFooterDivider by remember { mutableStateOf(headerFooter.showFooterDivider) }

    val previewPrimary = MaterialTheme.colorScheme.primary
    val previewZoneBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "التحكم بالهوامش (صفحة ${pageIndex + 1})",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live mini A4 preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .aspectRatio(210f / 297f)
                            .background(Color.White, RoundedCornerShape(3.dp))
                            .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(3.dp))
                            .padding(2.dp)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val sx = size.width / OfficialHeaderMetrics.A4_W
                            val sy = size.height / OfficialHeaderMetrics.A4_H
                            val activeTop = if (useAutoDefaults) {
                                ExamPageMargins.defaultTopPt(
                                    headerFooter.copy(showHeader = showHeader, showFooter = showFooter),
                                    isFirstPage
                                )
                            } else topPt
                            val activeBottom = if (useAutoDefaults) {
                                ExamPageMargins.defaultBottomMarginPt(
                                    headerFooter.copy(showHeader = showHeader, showFooter = showFooter),
                                    isLastPage
                                )
                            } else bottomPt
                            val activeSide = if (useAutoDefaults) {
                                ExamPageMargins.defaultSidePt()
                            } else sidePt

                            // Faint header band guide on first page
                            if (isFirstPage && showHeader) {
                                drawRect(
                                    color = Color(0xFFCBD5E1).copy(alpha = 0.45f),
                                    topLeft = Offset(12f * sx, 22f * sy),
                                    size = Size(size.width - 24f * sx, (OfficialHeaderMetrics.HEADER_DIVIDER_Y - 22f) * sy)
                                )
                            }
                            // Faint footer band guide on last page
                            if (isLastPage && showFooter) {
                                drawRect(
                                    color = Color(0xFFCBD5E1).copy(alpha = 0.45f),
                                    topLeft = Offset(12f * sx, OfficialHeaderMetrics.FOOTER_DIVIDER_Y * sy),
                                    size = Size(
                                        size.width - 24f * sx,
                                        (OfficialHeaderMetrics.A4_H - OfficialHeaderMetrics.FOOTER_DIVIDER_Y - 10f) * sy
                                    )
                                )
                            }
                            // Active writable text box
                            val rectLeft = activeSide * sx
                            val rectTop = activeTop * sy
                            val rectW = (size.width - activeSide * 2f * sx).coerceAtLeast(4f)
                            val rectH = ((OfficialHeaderMetrics.A4_H - activeBottom) * sy - rectTop).coerceAtLeast(6f)
                            drawRect(
                                color = previewZoneBg,
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(rectW, rectH)
                            )
                            drawRect(
                                color = previewPrimary,
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(rectW, rectH),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "منطقة الكتابة النشطة",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "يمكنك تقليل الهامش السفلي أو العلوي للكتابة داخل المساحة الفارغة مباشرة.",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Scope selector: This page only vs All pages
                if (totalPages > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !applyToAll,
                            onClick = { applyToAll = false },
                            label = { Text("الصفحة ${pageIndex + 1} فقط", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f).testTag("margins_scope_current")
                        )
                        FilterChip(
                            selected = applyToAll,
                            onClick = { applyToAll = true },
                            label = { Text("جميع الصفحات", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f).testTag("margins_scope_all")
                        )
                    }
                }

                // Quick presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = useAutoDefaults,
                        onClick = {
                            useAutoDefaults = true
                            val defHf = headerFooter.copy(showHeader = showHeader, showFooter = showFooter)
                            topPt = ExamPageMargins.defaultTopPt(defHf, isFirstPage)
                            bottomPt = ExamPageMargins.defaultBottomMarginPt(defHf, isLastPage)
                            sidePt = ExamPageMargins.defaultSidePt()
                        },
                        label = { Text("تلقائي", fontSize = 11.5.sp) }
                    )
                    FilterChip(
                        selected = !useAutoDefaults && bottomPt <= 16f && topPt <= 30f,
                        onClick = {
                            useAutoDefaults = false
                            topPt = if (isFirstPage && showHeader) OfficialHeaderMetrics.HEADER_DIVIDER_Y + 4f else 18f
                            bottomPt = 10f
                            sidePt = 20f
                        },
                        label = { Text("كتابة للأسفل", fontSize = 11.5.sp) }
                    )
                    FilterChip(
                        selected = !useAutoDefaults && kotlin.math.abs(bottomPt - 22f) < 4f && kotlin.math.abs(sidePt - 22f) < 4f,
                        onClick = {
                            useAutoDefaults = false
                            topPt = if (isFirstPage && showHeader) OfficialHeaderMetrics.HEADER_DIVIDER_Y + 6f else 24f
                            bottomPt = 22f
                            sidePt = 22f
                        },
                        label = { Text("ضيق", fontSize = 11.5.sp) }
                    )
                    FilterChip(
                        selected = !useAutoDefaults && kotlin.math.abs(bottomPt - 46f) < 4f,
                        onClick = {
                            useAutoDefaults = false
                            topPt = if (isFirstPage && showHeader) OfficialHeaderMetrics.HEADER_DIVIDER_Y + 12f else 42f
                            bottomPt = 46f
                            sidePt = 36f
                        },
                        label = { Text("واسع", fontSize = 11.5.sp) }
                    )
                }

                HorizontalDivider()

                MarginSliderRow(
                    label = "الهامش العلوي",
                    valuePt = topPt,
                    range = ExamPageMargins.MIN_TOP_PT..ExamPageMargins.MAX_TOP_PT,
                    testTagPrefix = "margin_top",
                    onChange = {
                        useAutoDefaults = false
                        topPt = it
                    }
                )

                MarginSliderRow(
                    label = "الهامش السفلي",
                    valuePt = bottomPt,
                    range = ExamPageMargins.MIN_BOTTOM_PT..ExamPageMargins.MAX_BOTTOM_PT,
                    testTagPrefix = "margin_bottom",
                    onChange = {
                        useAutoDefaults = false
                        bottomPt = it
                    }
                )

                MarginSliderRow(
                    label = "الهامش الجانبي",
                    valuePt = sidePt,
                    range = ExamPageMargins.MIN_SIDE_PT..ExamPageMargins.MAX_SIDE_PT,
                    testTagPrefix = "margin_side",
                    onChange = {
                        useAutoDefaults = false
                        sidePt = it
                    }
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { showHeader = !showHeader }
                    ) {
                        Checkbox(checked = showHeader, onCheckedChange = { showHeader = it })
                        Text("الترويسة", fontFamily = CairoFontFamily, fontSize = 12.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { showFooter = !showFooter }
                    ) {
                        Checkbox(checked = showFooter, onCheckedChange = { showFooter = it })
                        Text("التذييل والتوقيع", fontFamily = CairoFontFamily, fontSize = 12.sp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showFooterDivider = !showFooterDivider }
                        .testTag("margins_toggle_footer_divider")
                ) {
                    Checkbox(checked = showFooterDivider, onCheckedChange = { showFooterDivider = it })
                    Text("إظهار الخط في الهامش السفلي (أعلى التوقيع)", fontFamily = CairoFontFamily, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (useAutoDefaults) {
                        onApply(null, null, null, applyToAll, showHeader, showFooter, showFooterDivider)
                    } else {
                        onApply(topPt, bottomPt, sidePt, applyToAll, showHeader, showFooter, showFooterDivider)
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("margins_apply_button")
            ) {
                Text("حفظ الهوامش", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun MarginSliderRow(
    label: String,
    valuePt: Float,
    range: ClosedFloatingPointRange<Float>,
    testTagPrefix: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            )
            Text(
                text = "${valuePt.roundToInt()} pt (${ExamPageMargins.ptToCmLabel(valuePt)})",
                fontFamily = CairoFontFamily,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onChange((valuePt - 4f).coerceIn(range)) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_minus")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "تقليل $label", modifier = Modifier.size(18.dp))
            }
            Slider(
                value = valuePt.coerceIn(range),
                onValueChange = { onChange(it) },
                valueRange = range,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_slider")
            )
            IconButton(
                onClick = { onChange((valuePt + 4f).coerceIn(range)) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_plus")
            ) {
                Icon(Icons.Default.Add, contentDescription = "زيادة $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
