package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamFontOption
import kotlin.math.roundToInt

/**
 * Shared A4 layout coordinates in PDF points (595 x 842) so Compose screen
 * and exported PDF stay pixel-aligned.
 */
object OfficialHeaderMetrics {
    const val A4_W = 595f
    const val A4_H = 842f
    const val BORDER_INSET = 18f
    const val HEADER_TOP = 38f
    const val HEADER_HEIGHT = 82f
    const val HEADER_DIVIDER_Y = 128f
    const val FOOTER_DIVIDER_Y = 766f
    const val FOOTER_TOP = 770f
    const val FOOTER_HEIGHT = 50f

    fun footerHeight(hf: ExamHeaderFooter): Float {
        val extra = ((hf.footerFontSizeSp.coerceIn(7f, 20f) - 11f).coerceAtLeast(0f)) * 3.8f
        return FOOTER_HEIGHT + extra
    }

    fun footerTop(hf: ExamHeaderFooter): Float =
        (FOOTER_TOP + FOOTER_HEIGHT) - footerHeight(hf)

    fun footerDividerY(hf: ExamHeaderFooter): Float =
        (footerTop(hf) - 4f + hf.footerDividerOffsetYPt).coerceIn(180f, A4_H - 18f)
}

@Composable
fun ExamCanvasOfficialFrameOverlay(
    headerFooter: ExamHeaderFooter,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    watermark: WatermarkConfig = WatermarkConfig(),
    marginDragMode: Boolean = false,
    onEditHeaderFooter: () -> Unit,
    onRibbonTransformChange: ((widthScale: Float, heightScale: Float, offsetXPt: Float, offsetYPt: Float) -> Unit)? = null,
    onHeaderFooterChange: ((ExamHeaderFooter) -> Unit)? = null
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val density = LocalDensity.current
    val paperWidthDp = with(density) { paperWidthPx.toDp() }
    val scale = (paperWidthDp.value / OfficialHeaderMetrics.A4_W).coerceIn(0.35f, 3.0f)
    val pxPerPt = scale * density.density

    val latestHf by rememberUpdatedState(headerFooter)
    val accentColor = HeaderAccentPalette.parseComposeColor(headerFooter.headerAccentColorHex)
    val hfFontFamily = remember(headerFooter.fontFamilyName) {
        ExamFontOption.fromKey(headerFooter.fontFamilyName).composeFamily
    }
    val shouldShowHeader = headerFooter.showHeader && (isFirstPage || headerFooter.repeatHeaderOnAllPages)
    val shouldShowFooter = headerFooter.showFooter && (isLastPage || headerFooter.repeatFooterOnAllPages)

    var selectedBlock by remember { mutableStateOf<String?>(null) }
    val dragBlue = Color(0xFF0284C7)

    Box(modifier = Modifier.fillMaxSize()) {
        // 0. Optional Watermark behind frame content & body text on every page
        ExamCanvasWatermarkOverlay(
            watermark = watermark,
            scale = scale
        )

        // 1. Outer decorative frame (13 print-ready official exam styles)
        if (headerFooter.borderStyle != PageBorderStyle.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPageBorderCompose(
                    style = headerFooter.borderStyle,
                    inset = OfficialHeaderMetrics.BORDER_INSET * pxPerPt,
                    pxPerPt = pxPerPt
                )
            }
        }

        // 2. Draggable Top center Basmalah sitting across the top border line
        if (shouldShowHeader && headerFooter.basmalah.isNotBlank()) {
            var basX by remember(headerFooter.basmalahOffsetXPt) {
                mutableFloatStateOf(headerFooter.basmalahOffsetXPt)
            }
            var basY by remember(headerFooter.basmalahOffsetYPt) {
                mutableFloatStateOf(headerFooter.basmalahOffsetYPt)
            }
            val basTopPx = ((OfficialHeaderMetrics.BORDER_INSET - 11f + basY) * pxPerPt).roundToInt()
            val basShiftXPx = (basX * pxPerPt).roundToInt()
            val isSel = marginDragMode || selectedBlock == "basmalah"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(basShiftXPx, basTopPx.coerceAtLeast(0)) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .background(Color.White)
                        .then(
                            if (isSel) {
                                Modifier.border(1.dp, dragBlue, RoundedCornerShape(4.dp))
                            } else Modifier
                        )
                        .pointerInput(onHeaderFooterChange) {
                            detectTapGestures(
                                onTap = {
                                    if (onHeaderFooterChange != null) {
                                        selectedBlock = if (selectedBlock == "basmalah") null else "basmalah"
                                    } else {
                                        onEditHeaderFooter()
                                    }
                                },
                                onDoubleTap = {
                                    selectedBlock = null
                                    onEditHeaderFooter()
                                }
                            )
                        }
                        .pointerInput(onHeaderFooterChange, pxPerPt) {
                            if (onHeaderFooterChange == null) return@pointerInput
                            detectDragGestures(
                                onDragStart = { selectedBlock = "basmalah" },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    basX = (basX + dragAmount.x / pxPerPt).coerceIn(-220f, 220f)
                                    basY = (basY + dragAmount.y / pxPerPt).coerceIn(-18f, 80f)
                                },
                                onDragEnd = {
                                    onHeaderFooterChange(
                                        latestHf.copy(
                                            basmalahOffsetXPt = basX,
                                            basmalahOffsetYPt = basY
                                        )
                                    )
                                }
                            )
                        }
                        .padding(horizontal = (10f * scale).dp)
                        .testTag("header_basmalah_block")
                ) {
                    Text(
                        text = headerFooter.basmalah,
                        fontFamily = hfFontFamily,
                        fontSize = (headerFooter.basmalahFontSizeSp.coerceIn(10f, 28f) * scale).coerceAtLeast(7f).sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        // 3. Official 3-Column Header — every column AND center ribbon is directly draggable!
        if (shouldShowHeader) {
            if (headerFooter.headerOrnament != HeaderOrnament.NONE) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawHeaderOrnamentCompose(
                        ornament = headerFooter.headerOrnament,
                        insetPx = OfficialHeaderMetrics.BORDER_INSET * pxPerPt,
                        headerTopPx = OfficialHeaderMetrics.HEADER_TOP * pxPerPt,
                        headerHeightPx = OfficialHeaderMetrics.HEADER_HEIGHT * pxPerPt,
                        pxPerPt = pxPerPt,
                        accent = accentColor
                    )
                }
            }

            val topPx = (OfficialHeaderMetrics.HEADER_TOP * pxPerPt).roundToInt()
            val sideInsetPt = OfficialHeaderMetrics.BORDER_INSET + 12f
            val headerHeightPt = OfficialHeaderMetrics.HEADER_HEIGHT
            val totalWpt = OfficialHeaderMetrics.A4_W - sideInsetPt * 2f

            val isEnglish = headerFooter.isEnglishTemplate
            val headerSideFontSp = headerFooter.headerFontSizeSp.coerceIn(7f, 20f)
            val startWeight = if (isEnglish) 0.68f else 0.95f
            val centerWeight = if (isEnglish) 2.20f else 1.45f
            val endWeight = if (isEnglish) 0.84f else 1.05f
            val totalWeight = startWeight + centerWeight + endWeight
            val startColWpt = totalWpt * (startWeight / totalWeight)
            val leftColWpt = totalWpt * (endWeight / totalWeight)
            val centerColWpt = totalWpt * (centerWeight / totalWeight)
            val rightColWpt = totalWpt * (startWeight / totalWeight)

            // Right block (Arabic: school/admin on RIGHT; English: class on LEFT)
            val rightBaseXpt = if (isEnglish) sideInsetPt else sideInsetPt + leftColWpt + centerColWpt
            val rightColW = if (isEnglish) startColWpt else rightColWpt
            var rightOffX by remember(headerFooter.headerRightOffsetXPt) {
                mutableFloatStateOf(headerFooter.headerRightOffsetXPt)
            }
            var rightOffY by remember(headerFooter.headerRightOffsetYPt) {
                mutableFloatStateOf(headerFooter.headerRightOffsetYPt)
            }
            val rightLines = listOf(headerFooter.rightLine1, headerFooter.rightLine2, headerFooter.rightLine3)
            if (rightLines.any { it.isNotBlank() }) {
                val isSel = marginDragMode || selectedBlock == "header_right"
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                ((rightBaseXpt + rightOffX) * pxPerPt).roundToInt(),
                                (topPx + rightOffY * pxPerPt).roundToInt()
                            )
                        }
                        .size(width = (rightColW * scale).dp, height = (headerHeightPt * scale).dp)
                        .then(
                            if (isSel) Modifier.border(1.dp, dragBlue, RoundedCornerShape(4.dp))
                            else Modifier
                        )
                        .pointerInput(onHeaderFooterChange) {
                            detectTapGestures(
                                onTap = {
                                    if (onHeaderFooterChange != null) {
                                        selectedBlock = if (selectedBlock == "header_right") null else "header_right"
                                    } else onEditHeaderFooter()
                                },
                                onDoubleTap = {
                                    selectedBlock = null
                                    onEditHeaderFooter()
                                }
                            )
                        }
                        .pointerInput(onHeaderFooterChange, pxPerPt) {
                            if (onHeaderFooterChange == null) return@pointerInput
                            detectDragGestures(
                                onDragStart = { selectedBlock = "header_right" },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rightOffX = (rightOffX + dragAmount.x / pxPerPt).coerceIn(-200f, 200f)
                                    rightOffY = (rightOffY + dragAmount.y / pxPerPt).coerceIn(-30f, 90f)
                                },
                                onDragEnd = {
                                    onHeaderFooterChange(
                                        latestHf.copy(
                                            headerRightOffsetXPt = rightOffX,
                                            headerRightOffsetYPt = rightOffY
                                        )
                                    )
                                }
                            )
                        }
                        .padding(horizontal = (2f * scale).dp)
                        .testTag("header_right_block"),
                    contentAlignment = if (isEnglish) Alignment.TopStart else Alignment.Center
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
                    ) {
                        Column(
                            modifier = Modifier.then(if (isEnglish) Modifier.padding(top = (8f * scale).dp) else Modifier),
                            horizontalAlignment = if (isEnglish) Alignment.Start else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            val align = if (isEnglish) TextAlign.Start else TextAlign.Center
                            rightLines.forEach {
                                HeaderLineText(it, scale, bold = true, align = align, color = accentColor, baseFontSp = headerSideFontSp, fontFamily = hfFontFamily)
                            }
                        }
                    }
                }
            }

            // Left block (Arabic: grade/subject/time on LEFT; English: Time/Date on RIGHT)
            val leftBaseXpt = if (isEnglish) sideInsetPt + startColWpt + centerColWpt else sideInsetPt
            val leftBlockW = if (isEnglish) endColW(totalWpt, endWeight, totalWeight) else leftColWpt
            var leftOffX by remember(headerFooter.headerLeftOffsetXPt) {
                mutableFloatStateOf(headerFooter.headerLeftOffsetXPt)
            }
            var leftOffY by remember(headerFooter.headerLeftOffsetYPt) {
                mutableFloatStateOf(headerFooter.headerLeftOffsetYPt)
            }
            val leftLines = listOf(headerFooter.leftLine1, headerFooter.leftLine2, headerFooter.leftLine3)
            if (leftLines.any { it.isNotBlank() }) {
                val isSel = marginDragMode || selectedBlock == "header_left"
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                ((leftBaseXpt + leftOffX) * pxPerPt).roundToInt(),
                                (topPx + leftOffY * pxPerPt).roundToInt()
                            )
                        }
                        .size(width = (leftBlockW * scale).dp, height = (headerHeightPt * scale).dp)
                        .then(
                            if (isSel) Modifier.border(1.dp, dragBlue, RoundedCornerShape(4.dp))
                            else Modifier
                        )
                        .pointerInput(onHeaderFooterChange) {
                            detectTapGestures(
                                onTap = {
                                    if (onHeaderFooterChange != null) {
                                        selectedBlock = if (selectedBlock == "header_left") null else "header_left"
                                    } else onEditHeaderFooter()
                                },
                                onDoubleTap = {
                                    selectedBlock = null
                                    onEditHeaderFooter()
                                }
                            )
                        }
                        .pointerInput(onHeaderFooterChange, pxPerPt) {
                            if (onHeaderFooterChange == null) return@pointerInput
                            detectDragGestures(
                                onDragStart = { selectedBlock = "header_left" },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    leftOffX = (leftOffX + dragAmount.x / pxPerPt).coerceIn(-200f, 200f)
                                    leftOffY = (leftOffY + dragAmount.y / pxPerPt).coerceIn(-30f, 90f)
                                },
                                onDragEnd = {
                                    onHeaderFooterChange(
                                        latestHf.copy(
                                            headerLeftOffsetXPt = leftOffX,
                                            headerLeftOffsetYPt = leftOffY
                                        )
                                    )
                                }
                            )
                        }
                        .padding(horizontal = (2f * scale).dp)
                        .testTag("header_left_block"),
                    contentAlignment = if (isEnglish) Alignment.TopEnd else Alignment.CenterEnd
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
                    ) {
                        Column(
                            modifier = Modifier.then(if (isEnglish) Modifier.padding(top = (8f * scale).dp) else Modifier),
                            horizontalAlignment = if (isEnglish) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            val align = if (isEnglish) TextAlign.End else TextAlign.Start
                            leftLines.forEach {
                                HeaderLineText(it, scale, bold = true, align = align, color = accentColor, baseFontSp = headerSideFontSp, fontFamily = hfFontFamily)
                            }
                        }
                    }
                }
            }

            // Draggable & resizable center header banner frame (1:1 synced with PDF coordinates)
            val baseCenterXpt = if (isEnglish) {
                sideInsetPt + startColWpt + centerColWpt / 2f
            } else {
                sideInsetPt + leftColWpt + centerColWpt / 2f
            }
            val baseCenterYpt = OfficialHeaderMetrics.HEADER_TOP + OfficialHeaderMetrics.HEADER_HEIGHT / 2f

            val ribbonSelected = marginDragMode || selectedBlock == "ribbon"
            var liveWScale by remember(headerFooter.headerRibbonWidthScale) {
                mutableFloatStateOf(headerFooter.headerRibbonWidthScale.coerceIn(0.55f, 1.85f))
            }
            var liveHScale by remember(headerFooter.headerRibbonHeightScale) {
                mutableFloatStateOf(headerFooter.headerRibbonHeightScale.coerceIn(0.60f, 1.75f))
            }
            var liveOffX by remember(headerFooter.headerRibbonOffsetXPt) {
                mutableFloatStateOf(headerFooter.headerRibbonOffsetXPt.coerceIn(-160f, 160f))
            }
            var liveOffY by remember(headerFooter.headerRibbonOffsetYPt) {
                mutableFloatStateOf(headerFooter.headerRibbonOffsetYPt.coerceIn(-28f, 48f))
            }

            val ribbonWpt = centerColWpt * liveWScale
            val ribbonHpt = 68f * liveHScale
            val ribbonLeftPx = ((baseCenterXpt + liveOffX - ribbonWpt / 2f) * pxPerPt).roundToInt()
            val ribbonTopPx = ((baseCenterYpt + liveOffY - ribbonHpt / 2f) * pxPerPt).roundToInt()
            val textScaleFactor = liveHScale.coerceIn(0.75f, 1.45f)

            Box(
                modifier = Modifier
                    .offset { IntOffset(ribbonLeftPx, ribbonTopPx) }
                    .size(width = (ribbonWpt * scale).dp, height = (ribbonHpt * scale).dp)
                    .then(
                        if (ribbonSelected) {
                            Modifier.border(
                                width = 1.4.dp,
                                color = dragBlue,
                                shape = RoundedCornerShape(4.dp)
                            )
                        } else Modifier
                    )
                    .pointerInput(onRibbonTransformChange) {
                        detectTapGestures(
                            onTap = {
                                if (onRibbonTransformChange != null) {
                                    selectedBlock = if (selectedBlock == "ribbon") null else "ribbon"
                                } else {
                                    onEditHeaderFooter()
                                }
                            },
                            onDoubleTap = {
                                selectedBlock = null
                                onEditHeaderFooter()
                            }
                        )
                    }
                    .pointerInput(onRibbonTransformChange, pxPerPt) {
                        if (onRibbonTransformChange == null) return@pointerInput
                        detectDragGestures(
                            onDragStart = { selectedBlock = "ribbon" },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                liveOffX = (liveOffX + dragAmount.x / pxPerPt).coerceIn(-160f, 160f)
                                liveOffY = (liveOffY + dragAmount.y / pxPerPt).coerceIn(-28f, 48f)
                            },
                            onDragEnd = {
                                onRibbonTransformChange(liveWScale, liveHScale, liveOffX, liveOffY)
                            }
                        )
                    }
                    .testTag("header_center_ribbon"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawHeaderRibbonCompose(
                        style = headerFooter.headerRibbonStyle,
                        w = size.width,
                        h = size.height,
                        pxPerPt = pxPerPt,
                        accent = accentColor
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = (16f * scale).dp, vertical = (4f * scale).dp)
                ) {
                    val titleBase = headerFooter.headerTitleFontSizeSp.coerceIn(8f, 22f)
                    val yearBase = (titleBase * 0.92f).coerceAtLeast(7f)
                    Text(
                        text = headerFooter.centerTitle,
                        style = TextStyle(
                            fontFamily = hfFontFamily,
                            fontSize = (titleBase * textScaleFactor * scale).coerceAtLeast(6f).sp,
                            lineHeight = (titleBase * 1.22f * textScaleFactor * scale).coerceAtLeast(7f).sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerFooter.centerYear,
                        style = TextStyle(
                            fontFamily = hfFontFamily,
                            fontSize = (yearBase * textScaleFactor * scale).coerceAtLeast(5.5f).sp,
                            lineHeight = (yearBase * 1.22f * textScaleFactor * scale).coerceAtLeast(6.5f).sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (ribbonSelected && onRibbonTransformChange != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 16.dp, y = 16.dp)
                            .size(48.dp)
                            .pointerInput(pxPerPt, centerColWpt) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val dxPt = dragAmount.x / pxPerPt
                                        val dyPt = dragAmount.y / pxPerPt
                                        liveWScale = (liveWScale + (dxPt * 2f) / centerColWpt).coerceIn(0.55f, 1.85f)
                                        liveHScale = (liveHScale + (dyPt * 2f) / 68f).coerceIn(0.60f, 1.75f)
                                    },
                                    onDragEnd = {
                                        onRibbonTransformChange(liveWScale, liveHScale, liveOffX, liveOffY)
                                    }
                                )
                            }
                            .testTag("header_ribbon_resize_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(dragBlue)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }

            // Customizable divider beneath header (can be deleted by choosing NONE)
            if (headerFooter.headerDividerStyle != HeaderDividerStyle.NONE) {
                val divY = OfficialHeaderMetrics.HEADER_DIVIDER_Y * pxPerPt
                val insetPx = (OfficialHeaderMetrics.BORDER_INSET + 8f) * pxPerPt
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawHeaderDividerCompose(
                        style = headerFooter.headerDividerStyle,
                        startX = insetPx,
                        endX = size.width - insetPx,
                        y = divY,
                        pxPerPt = pxPerPt,
                        accent = accentColor
                    )
                }
            }
        }

        // 4. Bottom signature footer — divider line & both teacher text blocks are directly draggable!
        if (shouldShowFooter) {
            val footerTopYpt = OfficialHeaderMetrics.footerTop(headerFooter)
            val footerHPt = OfficialHeaderMetrics.footerHeight(headerFooter)
            val footerFontSp = headerFooter.footerFontSizeSp.coerceIn(7f, 20f)
            val isEnglish = headerFooter.isEnglishTemplate
            val sideInsetPt = OfficialHeaderMetrics.BORDER_INSET + 18f
            val innerWpt = OfficialHeaderMetrics.A4_W - sideInsetPt * 2f
            val halfWpt = innerWpt / 2f

            // Draggable & deletable bottom footer divider line
            var divOffY by remember(headerFooter.footerDividerOffsetYPt) {
                mutableFloatStateOf(headerFooter.footerDividerOffsetYPt)
            }
            val footerDivYpt = (footerTopYpt - 4f + divOffY).coerceIn(180f, OfficialHeaderMetrics.A4_H - 18f)
            if (headerFooter.showFooterDivider) {
                val footerDivYPx = footerDivYpt * pxPerPt
                val insetPx = (OfficialHeaderMetrics.BORDER_INSET + 8f) * pxPerPt
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = (1.2f * pxPerPt).coerceAtLeast(0.8f)
                    drawLine(accentColor, Offset(insetPx, footerDivYPx), Offset(size.width - insetPx, footerDivYPx), sw)
                }

                // Interactive handle on the footer line when in drag mode or tapped
                if (marginDragMode && onHeaderFooterChange != null) {
                    val lineHitHalf = with(density) { 18.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(insetPx.roundToInt(), footerDivYPx.roundToInt() - lineHitHalf) }
                            .size(
                                width = ((OfficialHeaderMetrics.A4_W - (OfficialHeaderMetrics.BORDER_INSET + 8f) * 2f) * scale).dp,
                                height = 36.dp
                            )
                            .pointerInput(onHeaderFooterChange, pxPerPt) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        divOffY = (divOffY + dragAmount.y / pxPerPt).coerceIn(-120f, 36f)
                                    },
                                    onDragEnd = {
                                        onHeaderFooterChange(latestHf.copy(footerDividerOffsetYPt = divOffY))
                                    }
                                )
                            }
                            .testTag("footer_divider_drag_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(dragBlue)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "اسحب خط الهامش السفلي",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text("خط السفلي", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                                    .clickable {
                                        onHeaderFooterChange(latestHf.copy(showFooterDivider = false))
                                    }
                                    .padding(2.dp)
                                    .testTag("footer_divider_quick_delete")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "حذف خط الهامش السفلي",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            val engSingleRow = isEnglish &&
                headerFooter.memberTeacherName.isBlank() &&
                headerFooter.subjectTeacherName.isBlank()

            // Member teacher block (Arabic: RIGHT half; English: LEFT half)
            val memberBaseXpt = if (isEnglish) sideInsetPt else sideInsetPt + halfWpt
            var memOffX by remember(headerFooter.footerMemberOffsetXPt) {
                mutableFloatStateOf(headerFooter.footerMemberOffsetXPt)
            }
            var memOffY by remember(headerFooter.footerMemberOffsetYPt) {
                mutableFloatStateOf(headerFooter.footerMemberOffsetYPt)
            }
            val memberSel = marginDragMode || selectedBlock == "footer_member"
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((memberBaseXpt + memOffX) * pxPerPt).roundToInt(),
                            ((footerTopYpt + memOffY) * pxPerPt).roundToInt()
                        )
                    }
                    .size(width = (halfWpt * scale).dp, height = (footerHPt * scale).dp)
                    .then(
                        if (memberSel) Modifier.border(1.dp, dragBlue, RoundedCornerShape(4.dp))
                        else Modifier
                    )
                    .pointerInput(onHeaderFooterChange, headerFooter.allowWriteInFooterMargin) {
                        detectTapGestures(
                            onTap = {
                                if (onHeaderFooterChange != null) {
                                    selectedBlock = if (selectedBlock == "footer_member") null else "footer_member"
                                } else if (!headerFooter.allowWriteInFooterMargin) {
                                    onEditHeaderFooter()
                                }
                            },
                            onDoubleTap = {
                                selectedBlock = null
                                onEditHeaderFooter()
                            }
                        )
                    }
                    .pointerInput(onHeaderFooterChange, pxPerPt) {
                        if (onHeaderFooterChange == null) return@pointerInput
                        detectDragGestures(
                            onDragStart = { selectedBlock = "footer_member" },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                memOffX = (memOffX + dragAmount.x / pxPerPt).coerceIn(-200f, 200f)
                                memOffY = (memOffY + dragAmount.y / pxPerPt).coerceIn(-120f, 36f)
                            },
                            onDragEnd = {
                                onHeaderFooterChange(
                                    latestHf.copy(
                                        footerMemberOffsetXPt = memOffX,
                                        footerMemberOffsetYPt = memOffY
                                    )
                                )
                            }
                        )
                    }
                    .testTag("footer_member_block"),
                contentAlignment = if (engSingleRow) Alignment.CenterStart else Alignment.Center
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
                ) {
                    Column(
                        horizontalAlignment = if (engSingleRow) Alignment.Start else Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                    ) {
                        HeaderLineText(
                            headerFooter.memberTeacherTitle,
                            scale,
                            bold = true,
                            align = if (engSingleRow) TextAlign.Start else TextAlign.Center,
                            color = accentColor,
                            baseFontSp = footerFontSp,
                            fontFamily = hfFontFamily
                        )
                        HeaderLineText(
                            headerFooter.memberTeacherName,
                            scale,
                            bold = false,
                            color = accentColor,
                            baseFontSp = footerFontSp,
                            fontFamily = hfFontFamily
                        )
                    }
                }
            }

            // Subject teacher block (Arabic: LEFT half; English: RIGHT half)
            val subjectBaseXpt = if (isEnglish) sideInsetPt + halfWpt else sideInsetPt
            var subOffX by remember(headerFooter.footerSubjectOffsetXPt) {
                mutableFloatStateOf(headerFooter.footerSubjectOffsetXPt)
            }
            var subOffY by remember(headerFooter.footerSubjectOffsetYPt) {
                mutableFloatStateOf(headerFooter.footerSubjectOffsetYPt)
            }
            val subjectSel = marginDragMode || selectedBlock == "footer_subject"
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((subjectBaseXpt + subOffX) * pxPerPt).roundToInt(),
                            ((footerTopYpt + subOffY) * pxPerPt).roundToInt()
                        )
                    }
                    .size(width = (halfWpt * scale).dp, height = (footerHPt * scale).dp)
                    .then(
                        if (subjectSel) Modifier.border(1.dp, dragBlue, RoundedCornerShape(4.dp))
                        else Modifier
                    )
                    .pointerInput(onHeaderFooterChange, headerFooter.allowWriteInFooterMargin) {
                        detectTapGestures(
                            onTap = {
                                if (onHeaderFooterChange != null) {
                                    selectedBlock = if (selectedBlock == "footer_subject") null else "footer_subject"
                                } else if (!headerFooter.allowWriteInFooterMargin) {
                                    onEditHeaderFooter()
                                }
                            },
                            onDoubleTap = {
                                selectedBlock = null
                                onEditHeaderFooter()
                            }
                        )
                    }
                    .pointerInput(onHeaderFooterChange, pxPerPt) {
                        if (onHeaderFooterChange == null) return@pointerInput
                        detectDragGestures(
                            onDragStart = { selectedBlock = "footer_subject" },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                subOffX = (subOffX + dragAmount.x / pxPerPt).coerceIn(-200f, 200f)
                                subOffY = (subOffY + dragAmount.y / pxPerPt).coerceIn(-120f, 36f)
                            },
                            onDragEnd = {
                                onHeaderFooterChange(
                                    latestHf.copy(
                                        footerSubjectOffsetXPt = subOffX,
                                        footerSubjectOffsetYPt = subOffY
                                    )
                                )
                            }
                        )
                    }
                    .testTag("footer_subject_block"),
                contentAlignment = if (engSingleRow) Alignment.CenterEnd else Alignment.Center
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
                ) {
                    Column(
                        horizontalAlignment = if (engSingleRow) Alignment.End else Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                    ) {
                        HeaderLineText(
                            headerFooter.subjectTeacherTitle,
                            scale,
                            bold = true,
                            align = if (engSingleRow) TextAlign.End else TextAlign.Center,
                            color = accentColor,
                            baseFontSp = footerFontSp,
                            fontFamily = hfFontFamily
                        )
                        HeaderLineText(
                            headerFooter.subjectTeacherName,
                            scale,
                            bold = false,
                            color = accentColor,
                            baseFontSp = footerFontSp,
                            fontFamily = hfFontFamily
                        )
                    }
                }
            }
        }
    }
}

private fun endColW(totalWpt: Float, endWeight: Float, totalWeight: Float): Float =
    totalWpt * (endWeight / totalWeight)

@Composable
private fun HeaderLineText(
    text: String,
    scale: Float,
    bold: Boolean,
    align: TextAlign = TextAlign.Center,
    color: Color = Color.Black,
    baseFontSp: Float = 11f,
    fontFamily: FontFamily = ExamFontOption.CAIRO.composeFamily
) {
    if (text.isBlank()) return
    val scaledSize = (baseFontSp * scale).coerceAtLeast(5.5f)
    Text(
        text = text,
        style = TextStyle(
            fontFamily = fontFamily,
            fontSize = scaledSize.sp,
            lineHeight = (scaledSize * 1.25f).sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            textAlign = align,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None
            )
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
