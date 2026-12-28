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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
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
        footerTop(hf) - 4f
}

@Composable
fun ExamCanvasOfficialFrameOverlay(
    headerFooter: ExamHeaderFooter,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    watermark: WatermarkConfig = WatermarkConfig(),
    onEditHeaderFooter: () -> Unit,
    onRibbonTransformChange: ((widthScale: Float, heightScale: Float, offsetXPt: Float, offsetYPt: Float) -> Unit)? = null
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val density = LocalDensity.current
    val paperWidthDp = with(density) { paperWidthPx.toDp() }
    val scale = (paperWidthDp.value / OfficialHeaderMetrics.A4_W).coerceIn(0.35f, 3.0f)

    val accentColor = HeaderAccentPalette.parseComposeColor(headerFooter.headerAccentColorHex)
    val shouldShowHeader = headerFooter.showHeader && (isFirstPage || headerFooter.repeatHeaderOnAllPages)
    val shouldShowFooter = headerFooter.showFooter && (isLastPage || headerFooter.repeatFooterOnAllPages)

    Box(modifier = Modifier.fillMaxSize()) {
        // 0. Optional Watermark behind frame content & body text on every page
        ExamCanvasWatermarkOverlay(
            watermark = watermark,
            scale = scale
        )

        // 1. Outer decorative frame (7 print-ready official exam styles)
        if (headerFooter.borderStyle != PageBorderStyle.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPageBorderCompose(
                    style = headerFooter.borderStyle,
                    inset = OfficialHeaderMetrics.BORDER_INSET * scale * density.density,
                    pxPerPt = scale * density.density
                )
            }
        }

        // 2. Top center Basmalah sitting cleanly across the top border line
        if (shouldShowHeader && headerFooter.basmalah.isNotBlank()) {
            val basmalahY = ((OfficialHeaderMetrics.BORDER_INSET - 11f) * scale * density.density).roundToInt()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, basmalahY.coerceAtLeast(0)) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .background(Color.White)
                        .clickable { onEditHeaderFooter() }
                        .padding(horizontal = (10f * scale).dp)
                ) {
                    Text(
                        text = headerFooter.basmalah,
                        fontFamily = CairoFontFamily,
                        fontSize = (headerFooter.basmalahFontSizeSp.coerceIn(10f, 28f) * scale).coerceAtLeast(7f).sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        // 3. Official 3-Column Header with selectable shape, ornament, color, and divider (clickable to edit)
        if (shouldShowHeader) {
            val pxPerPt = scale * density.density
            // Decorative shapes / ornaments flanking the header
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
            val sideInsetDp = (sideInsetPt * scale).dp
            val headerHeightDp = (OfficialHeaderMetrics.HEADER_HEIGHT * scale).dp

            val isEnglish = headerFooter.isEnglishTemplate
            val headerSideFontSp = headerFooter.headerFontSizeSp.coerceIn(7f, 20f)
            val startWeight = if (isEnglish) 0.68f else 0.95f
            val centerWeight = if (isEnglish) 2.20f else 1.45f
            val endWeight = if (isEnglish) 0.84f else 1.05f
            val totalWeight = startWeight + centerWeight + endWeight
            // Side columns (RTL: right=School, left=Grade; LTR English: left=6th class, right=Time/Date)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, topPx) }
                    .padding(horizontal = sideInsetDp)
                    .height(headerHeightDp)
                    .clickable { onEditHeaderFooter() }
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = if (isEnglish) Alignment.Top else Alignment.CenterVertically
                    ) {
                        // Start column (Right in RTL, Left in LTR English)
                        Column(
                            modifier = Modifier
                                .weight(startWeight)
                                .then(if (isEnglish) Modifier.padding(top = (8f * scale).dp) else Modifier),
                            horizontalAlignment = if (isEnglish) Alignment.Start else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            val startAlign = if (isEnglish) TextAlign.Start else TextAlign.Center
                            HeaderLineText(headerFooter.rightLine1, scale, bold = true, align = startAlign, color = accentColor, baseFontSp = headerSideFontSp)
                            HeaderLineText(headerFooter.rightLine2, scale, bold = true, align = startAlign, color = accentColor, baseFontSp = headerSideFontSp)
                            HeaderLineText(headerFooter.rightLine3, scale, bold = true, align = startAlign, color = accentColor, baseFontSp = headerSideFontSp)
                        }

                        // Spacer matching center column width so draggable ribbon renders in exact LTR coords above
                        Spacer(modifier = Modifier.weight(centerWeight))

                        // End column (Left in RTL, Right in LTR English)
                        Column(
                            modifier = Modifier
                                .weight(endWeight)
                                .then(if (isEnglish) Modifier.padding(top = (8f * scale).dp) else Modifier),
                            horizontalAlignment = if (isEnglish) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            val endAlign = if (isEnglish) TextAlign.End else TextAlign.Start
                            HeaderLineText(headerFooter.leftLine1, scale, bold = true, align = endAlign, color = accentColor, baseFontSp = headerSideFontSp)
                            HeaderLineText(headerFooter.leftLine2, scale, bold = true, align = endAlign, color = accentColor, baseFontSp = headerSideFontSp)
                            HeaderLineText(headerFooter.leftLine3, scale, bold = true, align = endAlign, color = accentColor, baseFontSp = headerSideFontSp)
                        }
                    }
                }
            }

            // Draggable & resizable center header banner frame (1:1 synced with PDF coordinates)
            val totalWpt = OfficialHeaderMetrics.A4_W - sideInsetPt * 2f
            val startColWpt = totalWpt * (startWeight / totalWeight)
            val leftColWpt = totalWpt * (endWeight / totalWeight)
            val centerColWpt = totalWpt * (centerWeight / totalWeight)
            val baseCenterXpt = if (isEnglish) {
                sideInsetPt + startColWpt + centerColWpt / 2f
            } else {
                sideInsetPt + leftColWpt + centerColWpt / 2f
            }
            val baseCenterYpt = OfficialHeaderMetrics.HEADER_TOP + OfficialHeaderMetrics.HEADER_HEIGHT / 2f

            var ribbonSelected by remember { mutableStateOf(false) }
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
                                color = Color(0xFF0284C7),
                                shape = RoundedCornerShape(4.dp)
                            )
                        } else Modifier
                    )
                    .pointerInput(onRibbonTransformChange) {
                        detectTapGestures(
                            onTap = {
                                if (onRibbonTransformChange != null) {
                                    ribbonSelected = !ribbonSelected
                                } else {
                                    onEditHeaderFooter()
                                }
                            },
                            onDoubleTap = {
                                ribbonSelected = false
                                onEditHeaderFooter()
                            }
                        )
                    }
                    .pointerInput(onRibbonTransformChange, pxPerPt) {
                        if (onRibbonTransformChange == null) return@pointerInput
                        detectDragGestures(
                            onDragStart = { ribbonSelected = true },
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
                            fontFamily = CairoFontFamily,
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
                            fontFamily = CairoFontFamily,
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

                // Interactive bottom-right corner resize handle when selected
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
                                .background(Color(0xFF0284C7))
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

        // 4. Bottom editable signature footer — shown on last page, or on all pages when repeated
        if (shouldShowFooter) {
            val pxPerPt = scale * density.density
            val footerDivYpt = OfficialHeaderMetrics.footerDividerY(headerFooter)
            val footerTopYpt = OfficialHeaderMetrics.footerTop(headerFooter)
            val footerHPt = OfficialHeaderMetrics.footerHeight(headerFooter)
            val footerFontSp = headerFooter.footerFontSizeSp.coerceIn(7f, 20f)
            if (headerFooter.showFooterDivider) {
                val footerDivY = footerDivYpt * pxPerPt
                val insetPx = (OfficialHeaderMetrics.BORDER_INSET + 8f) * pxPerPt
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = (1.2f * pxPerPt).coerceAtLeast(0.8f)
                    drawLine(accentColor, Offset(insetPx, footerDivY), Offset(size.width - insetPx, footerDivY), sw)
                }
            }

            val footerTopPx = (footerTopYpt * pxPerPt).roundToInt()
            val sideInsetDp = (OfficialHeaderMetrics.BORDER_INSET + 18f).times(scale).dp
            val footerClickMod = if (!headerFooter.allowWriteInFooterMargin) {
                Modifier.clickable { onEditHeaderFooter() }
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, footerTopPx) }
                    .padding(horizontal = sideInsetDp)
                    .height((footerHPt * scale).dp)
                    .then(footerClickMod)
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (headerFooter.isEnglishTemplate) LayoutDirection.Ltr else LayoutDirection.Rtl
                ) {
                    val engSingleRow = headerFooter.isEnglishTemplate &&
                        headerFooter.memberTeacherName.isBlank() &&
                        headerFooter.subjectTeacherName.isBlank()
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = if (engSingleRow) Alignment.Start else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                        ) {
                            HeaderLineText(
                                headerFooter.memberTeacherTitle,
                                scale,
                                bold = true,
                                align = if (engSingleRow) TextAlign.Start else TextAlign.Center,
                                color = accentColor,
                                baseFontSp = footerFontSp
                            )
                            HeaderLineText(headerFooter.memberTeacherName, scale, bold = false, color = accentColor, baseFontSp = footerFontSp)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = if (engSingleRow) Alignment.End else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                        ) {
                            HeaderLineText(
                                headerFooter.subjectTeacherTitle,
                                scale,
                                bold = true,
                                align = if (engSingleRow) TextAlign.End else TextAlign.Center,
                                color = accentColor,
                                baseFontSp = footerFontSp
                            )
                            HeaderLineText(headerFooter.subjectTeacherName, scale, bold = false, color = accentColor, baseFontSp = footerFontSp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderLineText(
    text: String,
    scale: Float,
    bold: Boolean,
    align: TextAlign = TextAlign.Center,
    color: Color = Color.Black,
    baseFontSp: Float = 11f
) {
    if (text.isBlank()) return
    val scaledSize = (baseFontSp * scale).coerceAtLeast(5.5f)
    Text(
        text = text,
        style = TextStyle(
            fontFamily = CairoFontFamily,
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSwallowTailRibbon(
    w: Float,
    h: Float,
    pxPerPt: Float
) {
    val strokeW = (1.1f * pxPerPt).coerceAtLeast(0.8f)
    val mainLeft = w * 0.16f
    val mainRight = w * 0.84f
    val mainTop = h * 0.06f
    val mainBot = h * 0.78f
    val tailTop = h * 0.22f
    val tailBot = h * 0.90f
    val tailNotch = w * 0.075f
    val foldDrop = h * 0.12f

    // Left tail behind main body
    val leftTail = Path().apply {
        moveTo(mainLeft + w * 0.05f, tailTop)
        lineTo(0f, tailTop)
        lineTo(tailNotch, (tailTop + tailBot) / 2f)
        lineTo(0f, tailBot)
        lineTo(mainLeft + w * 0.05f, tailBot)
        close()
    }
    drawPath(leftTail, color = Color.White)
    drawPath(leftTail, color = Color.Black, style = Stroke(strokeW))

    // Right tail behind main body
    val rightTail = Path().apply {
        moveTo(mainRight - w * 0.05f, tailTop)
        lineTo(w, tailTop)
        lineTo(w - tailNotch, (tailTop + tailBot) / 2f)
        lineTo(w, tailBot)
        lineTo(mainRight - w * 0.05f, tailBot)
        close()
    }
    drawPath(rightTail, color = Color.White)
    drawPath(rightTail, color = Color.Black, style = Stroke(strokeW))

    // Folded corner triangles
    val leftFold = Path().apply {
        moveTo(mainLeft, mainBot)
        lineTo(mainLeft + w * 0.05f, mainBot)
        lineTo(mainLeft + w * 0.05f, tailBot)
        close()
    }
    drawPath(leftFold, color = Color(0xFFD1D5DB))
    drawPath(leftFold, color = Color.Black, style = Stroke(strokeW))

    val rightFold = Path().apply {
        moveTo(mainRight, mainBot)
        lineTo(mainRight - w * 0.05f, mainBot)
        lineTo(mainRight - w * 0.05f, tailBot)
        close()
    }
    drawPath(rightFold, color = Color(0xFFD1D5DB))
    drawPath(rightFold, color = Color.Black, style = Stroke(strokeW))

    // Main central panel
    val mainRect = Path().apply {
        moveTo(mainLeft, mainTop)
        lineTo(mainRight, mainTop)
        lineTo(mainRight, mainBot)
        lineTo(mainLeft, mainBot)
        close()
    }
    drawPath(mainRect, color = Color.White)
    drawPath(mainRect, color = Color.Black, style = Stroke(strokeW))

    // Subtle fold line
    drawLine(
        color = Color.Black.copy(alpha = 0.25f),
        start = Offset(mainLeft + 2f, mainTop + foldDrop * 0.1f),
        end = Offset(mainRight - 2f, mainTop + foldDrop * 0.1f),
        strokeWidth = strokeW * 0.5f
    )
}
