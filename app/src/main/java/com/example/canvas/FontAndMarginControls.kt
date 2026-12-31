package com.example.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ExamFontOption
import kotlin.math.roundToInt

/**
 * Arabic font family picker displaying all 8 bundled static Regular + Bold fonts
 * with live Arabic normal and bold previews.
 */
@Composable
fun FontPickerDialog(
    currentFontKey: String,
    totalPages: Int,
    scopeHintLabel: String = "للكتابة الجديدة فقط (مثل Word)",
    onSelectFont: (font: ExamFontOption, applyAllPages: Boolean, applyHeaderFooter: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var applyAllPages by remember { mutableStateOf(false) }
    var applyHeaderFooter by remember { mutableStateOf(false) }
    val activeFont = remember(currentFontKey) { ExamFontOption.fromKey(currentFontKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FontDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "اختيار نوع الخط العربي",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (applyAllPages) {
                            "النطاق: تعميم على جميع الصفحات ($totalPages)"
                        } else {
                            "النطاق: $scopeHintLabel"
                        },
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { applyAllPages = !applyAllPages }
                        .heightIn(min = 48.dp)
                        .testTag("font_apply_all_pages"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = applyAllPages, onCheckedChange = { applyAllPages = it })
                    Text(
                        text = if (totalPages > 1) {
                            "تعميم الخط على جميع الصفحات ($totalPages)"
                        } else {
                            "تعميم الخط على كامل الصفحة"
                        },
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { applyHeaderFooter = !applyHeaderFooter }
                        .heightIn(min = 48.dp)
                        .testTag("font_apply_header_footer"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = applyHeaderFooter, onCheckedChange = { applyHeaderFooter = it })
                    Text(
                        text = "تطبيق الخط على الترويسة والتذييل أيضاً",
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                ExamFontOption.entries.forEach { option ->
                    val selected = option == activeFont
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectFont(option, applyAllPages, applyHeaderFooter)
                                onDismiss()
                            }
                            .testTag("font_option_${option.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.labelAr,
                                    fontFamily = option.composeFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "مُختار",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = option.descriptionAr,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "س١: بسم الله الرحمن الرحيم — ١٢٣٤٥",
                                fontFamily = option.composeFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                            Text(
                                text = "نموذج غامق: أجب عن الأسئلة الآتية",
                                fontFamily = option.composeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Interactive on-canvas margin guides rendered when marginDragMode == true.
 * Lets teachers drag the top, bottom, left, and right writing margins directly on the A4 sheet.
 */
@Composable
fun DraggablePageMarginsOverlay(
    pageIndex: Int,
    page: ExamPage,
    headerFooter: ExamHeaderFooter,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    onMarginsChanged: (topPt: Float, bottomPt: Float, sidePt: Float) -> Unit
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val density = LocalDensity.current
    val scale = with(density) { (paperWidthPx.toDp().value / OfficialHeaderMetrics.A4_W).coerceIn(0.35f, 3.0f) }
    val pxPerPt = (paperWidthPx.toFloat() / OfficialHeaderMetrics.A4_W).coerceAtLeast(0.1f)
    val pyPerPt = (paperHeightPx.toFloat() / OfficialHeaderMetrics.A4_H).coerceAtLeast(0.1f)

    val resolved = ExamPageMargins.resolve(
        page = page,
        headerFooter = headerFooter,
        isFirstPage = isFirstPage,
        isLastPage = isLastPage
    )

    var liveTopPt by remember(page.id, resolved.topPt) { mutableFloatStateOf(resolved.topPt) }
    var liveBottomPt by remember(page.id, resolved.bottomMarginFromEdgePt) { mutableFloatStateOf(resolved.bottomMarginFromEdgePt) }
    var liveSidePt by remember(page.id, resolved.sidePt) { mutableFloatStateOf(resolved.sidePt) }

    val guideColor = Color(0xFF2563EB)
    val topPx = (liveTopPt * pyPerPt).roundToInt().coerceIn(0, paperHeightPx)
    val bottomYPx = ((OfficialHeaderMetrics.A4_H - liveBottomPt) * pyPerPt).roundToInt().coerceIn(0, paperHeightPx)
    val leftPx = (liveSidePt * pxPerPt).roundToInt().coerceIn(0, paperWidthPx / 2)
    val rightXPx = ((OfficialHeaderMetrics.A4_W - liveSidePt) * pxPerPt).roundToInt().coerceIn(paperWidthPx / 2, paperWidthPx)

    val cmFromPt: (Float) -> String = { pt ->
        val cm = pt / 28.3465f
        String.format("%.1f سم", cm)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle shaded guide border showing active margin bounds
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { topPx.toDp() })
                .background(Color(0x0E2563EB))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, bottomYPx) }
                .height(with(density) { (paperHeightPx - bottomYPx).coerceAtLeast(0).toDp() })
                .background(Color(0x0E2563EB))
        )

        // TOP MARGIN DRAG LINE
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (topPx - with(density) { 18.dp.roundToPx() }).coerceAtLeast(0)) }
                .height(36.dp)
                .pointerInput(page.id, pageIndex, pyPerPt) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextTop = (liveTopPt + dragAmount.y / pyPerPt).coerceIn(
                                ExamPageMargins.MIN_TOP_PT,
                                ExamPageMargins.MAX_TOP_PT
                            )
                            liveTopPt = nextTop
                            onMarginsChanged(nextTop, liveBottomPt, liveSidePt)
                        }
                    )
                }
                .testTag("margin_drag_top_$pageIndex")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(guideColor)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = guideColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "سحب الهامش العلوي",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "أعلى ${cmFromPt(liveTopPt)}",
                        fontFamily = CairoFontFamily,
                        fontSize = (9.5f * scale.coerceIn(0.85f, 1.2f)).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // BOTTOM MARGIN DRAG LINE
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (bottomYPx - with(density) { 18.dp.roundToPx() }).coerceIn(0, paperHeightPx)) }
                .height(36.dp)
                .pointerInput(page.id, pageIndex, pyPerPt) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextBottom = (liveBottomPt - dragAmount.y / pyPerPt).coerceIn(
                                ExamPageMargins.MIN_BOTTOM_PT,
                                ExamPageMargins.MAX_BOTTOM_PT
                            )
                            liveBottomPt = nextBottom
                            onMarginsChanged(liveTopPt, nextBottom, liveSidePt)
                        }
                    )
                }
                .testTag("margin_drag_bottom_$pageIndex")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(guideColor)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = guideColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "سحب الهامش السفلي",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "أسفل ${cmFromPt(liveBottomPt)}",
                        fontFamily = CairoFontFamily,
                        fontSize = (9.5f * scale.coerceIn(0.85f, 1.2f)).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // LEFT MARGIN DRAG LINE
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset((leftPx - with(density) { 16.dp.roundToPx() }).coerceAtLeast(0), 0) }
                .width(32.dp)
                .pointerInput(page.id, pageIndex, pxPerPt) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextSide = (liveSidePt + dragAmount.x / pxPerPt).coerceIn(
                                ExamPageMargins.MIN_SIDE_PT,
                                ExamPageMargins.MAX_SIDE_PT
                            )
                            liveSidePt = nextSide
                            onMarginsChanged(liveTopPt, liveBottomPt, nextSide)
                        }
                    )
                }
                .testTag("margin_drag_left_$pageIndex")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(guideColor)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = guideColor
            ) {
                Text(
                    text = cmFromPt(liveSidePt),
                    fontFamily = CairoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                )
            }
        }

        // RIGHT MARGIN DRAG LINE
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset((rightXPx - with(density) { 16.dp.roundToPx() }).coerceIn(0, paperWidthPx), 0) }
                .width(32.dp)
                .pointerInput(page.id, pageIndex, pxPerPt) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextSide = (liveSidePt - dragAmount.x / pxPerPt).coerceIn(
                                ExamPageMargins.MIN_SIDE_PT,
                                ExamPageMargins.MAX_SIDE_PT
                            )
                            liveSidePt = nextSide
                            onMarginsChanged(liveTopPt, liveBottomPt, nextSide)
                        }
                    )
                }
                .testTag("margin_drag_right_$pageIndex")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(guideColor)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = guideColor
            ) {
                Text(
                    text = cmFromPt(liveSidePt),
                    fontFamily = CairoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                )
            }
        }
    }
}
