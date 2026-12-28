package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
}

@Composable
fun ExamCanvasOfficialFrameOverlay(
    headerFooter: ExamHeaderFooter,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    watermark: WatermarkConfig = WatermarkConfig(),
    onEditHeaderFooter: () -> Unit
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
                        fontSize = (15f * scale).coerceAtLeast(8f).sp,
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
            val sideInsetDp = (OfficialHeaderMetrics.BORDER_INSET + 12f).times(scale).dp
            val headerHeightDp = (OfficialHeaderMetrics.HEADER_HEIGHT * scale).dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, topPx) }
                    .padding(horizontal = sideInsetDp)
                    .height(headerHeightDp)
                    .clickable { onEditHeaderFooter() }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Right column (Start in RTL): إدارة / مدرسة / الابتدائية
                        Column(
                            modifier = Modifier.weight(0.95f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            HeaderLineText(headerFooter.rightLine1, scale, bold = true, color = accentColor)
                            HeaderLineText(headerFooter.rightLine2, scale, bold = true, color = accentColor)
                            HeaderLineText(headerFooter.rightLine3, scale, bold = true, color = accentColor)
                        }

                        // Center customizable banner shape
                        Box(
                            modifier = Modifier
                                .weight(1.45f)
                                .height((68f * scale).dp),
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
                                    .padding(horizontal = (24f * scale).dp, vertical = (6f * scale).dp)
                            ) {
                                Text(
                                    text = headerFooter.centerTitle,
                                    fontFamily = CairoFontFamily,
                                    fontSize = (11.5f * scale).coerceAtLeast(6f).sp,
                                    lineHeight = (14f * scale).coerceAtLeast(7f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = headerFooter.centerYear,
                                    fontFamily = CairoFontFamily,
                                    fontSize = (10.5f * scale).coerceAtLeast(5.5f).sp,
                                    lineHeight = (13f * scale).coerceAtLeast(6.5f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Left column (End in RTL): الصف / المادة / الوقت
                        Column(
                            modifier = Modifier.weight(1.05f),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy((1f * scale).dp)
                        ) {
                            HeaderLineText(headerFooter.leftLine1, scale, bold = true, align = TextAlign.Start, color = accentColor)
                            HeaderLineText(headerFooter.leftLine2, scale, bold = true, align = TextAlign.Start, color = accentColor)
                            HeaderLineText(headerFooter.leftLine3, scale, bold = true, align = TextAlign.Start, color = accentColor)
                        }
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
            if (headerFooter.showFooterDivider) {
                val footerDivY = OfficialHeaderMetrics.FOOTER_DIVIDER_Y * pxPerPt
                val insetPx = (OfficialHeaderMetrics.BORDER_INSET + 8f) * pxPerPt
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = (1.2f * pxPerPt).coerceAtLeast(0.8f)
                    drawLine(accentColor, Offset(insetPx, footerDivY), Offset(size.width - insetPx, footerDivY), sw)
                }
            }

            val footerTopPx = (OfficialHeaderMetrics.FOOTER_TOP * pxPerPt).roundToInt()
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
                    .height((OfficialHeaderMetrics.FOOTER_HEIGHT * scale).dp)
                    .then(footerClickMod)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                        ) {
                            HeaderLineText(headerFooter.memberTeacherTitle, scale, bold = true, color = accentColor)
                            HeaderLineText(headerFooter.memberTeacherName, scale, bold = false, color = accentColor)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((2f * scale).dp, Alignment.CenterVertically)
                        ) {
                            HeaderLineText(headerFooter.subjectTeacherTitle, scale, bold = true, color = accentColor)
                            HeaderLineText(headerFooter.subjectTeacherName, scale, bold = false, color = accentColor)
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
    color: Color = Color.Black
) {
    if (text.isBlank()) return
    val scaledSize = (11f * scale).coerceAtLeast(6f)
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
