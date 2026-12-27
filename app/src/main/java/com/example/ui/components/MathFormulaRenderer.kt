package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.util.MathExpressionEngine
import com.example.util.MathToken

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrintedMathPreview(
    expressionText: String,
    textColor: Color = Color(0xFF0F172A),
    fontSizeSp: Int = 16,
    showBackgroundBox: Boolean = true,
    fractionGapPt: Float = -1.5f,
    lineGapDp: Float = 6f,
    modifier: Modifier = Modifier
) {
    val lines = expressionText.split("\n")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showBackgroundBox) {
                    Modifier
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                        .border(0.8.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                } else {
                    Modifier.padding(vertical = 2.dp)
                }
            ),
        verticalArrangement = Arrangement.spacedBy(lineGapDp.coerceAtLeast(0f).dp)
    ) {
        lines.forEach { line ->
            if (line.isBlank()) return@forEach
            val tokens = MathExpressionEngine.parseLine(line)
            val isArabicLine = line.any { it in '\u0600'..'\u06FF' }
            val layoutDir = if (isArabicLine) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    tokens.forEach { token ->
                        when (token) {
                            is MathToken.PlainText -> {
                                if (token.text.isNotEmpty()) {
                                    Text(
                                        text = token.text,
                                        fontFamily = CairoFontFamily,
                                        fontSize = fontSizeSp.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                            is MathToken.Fraction -> {
                                PrintedFractionView(
                                    numerator = token.numerator,
                                    denominator = token.denominator,
                                    color = textColor,
                                    fontSizeSp = fontSizeSp,
                                    gapPt = fractionGapPt,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                            is MathToken.Root -> {
                                PrintedRootView(
                                    index = token.index,
                                    radicand = token.radicand,
                                    isArabicRtl = token.isArabicRtl,
                                    color = textColor,
                                    fontSizeSp = fontSizeSp,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                            is MathToken.LongDivision -> {
                                PrintedLongDivisionView(
                                    divisor = token.divisor,
                                    dividend = token.dividend,
                                    color = textColor,
                                    fontSizeSp = fontSizeSp,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                            is MathToken.BoxToken -> {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .widthIn(min = 24.dp)
                                        .height(24.dp)
                                        .border(1.2.dp, textColor, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = token.content,
                                        fontSize = (fontSizeSp - 2).coerceAtLeast(11).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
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

@Composable
private fun PrintedFractionView(
    numerator: String,
    denominator: String,
    color: Color,
    fontSizeSp: Int,
    gapPt: Float = -1.5f,
    modifier: Modifier = Modifier
) {
    val numSize = (fontSizeSp - 2).coerceAtLeast(11).sp
    val barWidth = ((maxOf(numerator.length, denominator.length).coerceAtLeast(1)) * 11 + 10).dp
    val compactStyle = LocalTextStyle.current.copy(
        fontFamily = CairoFontFamily,
        fontSize = numSize,
        lineHeight = ((fontSizeSp - 2).coerceAtLeast(11) * 0.90f).sp,
        fontWeight = FontWeight.Bold,
        color = color,
        textAlign = TextAlign.Center,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gapPt.coerceIn(-6f, 14f).dp)
    ) {
        Text(
            text = numerator.ifBlank { " " },
            style = compactStyle
        )
        HorizontalDivider(
            modifier = Modifier.width(barWidth),
            thickness = 1.4.dp,
            color = color
        )
        Text(
            text = denominator.ifBlank { " " },
            style = compactStyle
        )
    }
}

@Composable
private fun PrintedRootView(
    index: String,
    radicand: String,
    isArabicRtl: Boolean,
    color: Color,
    fontSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val bodySize = (fontSizeSp - 1).coerceAtLeast(12).sp
    val radicalDirection = if (isArabicRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides radicalDirection) {
        Row(
            modifier = modifier.padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (index.isNotBlank()) {
                Text(
                    text = index,
                    fontFamily = CairoFontFamily,
                    fontSize = (fontSizeSp - 5).coerceAtLeast(9).sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(bottom = 12.dp, end = 1.dp)
                )
            }
            // Radical hook + horizontal top bar drawn cleanly over the radicand
            Box(modifier = Modifier.padding(top = 4.dp)) {
                val hookWidth = 14.dp
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val stroke = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val hw = hookWidth.toPx()
                    val path = Path()
                    if (isArabicRtl) {
                        // Radical hook on the right, bar extends left to x=0
                        val rx = size.width - hw
                        path.moveTo(size.width - 1f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.58f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.32f, size.height * 0.90f)
                        path.lineTo(rx, 2f)
                        path.lineTo(2f, 2f)
                    } else {
                        // Standard radical hook on the left, bar extends right to size.width
                        path.moveTo(1f, size.height * 0.56f)
                        path.lineTo(hw * 0.42f, size.height * 0.56f)
                        path.lineTo(hw * 0.68f, size.height * 0.90f)
                        path.lineTo(hw, 2f)
                        path.lineTo(size.width - 2f, 2f)
                    }
                    drawPath(path = path, color = color, style = stroke)
                }
                Text(
                    text = radicand.ifBlank { " " },
                    fontFamily = CairoFontFamily,
                    fontSize = bodySize,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = 6.dp,
                        top = 4.dp,
                        bottom = 2.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun PrintedLongDivisionView(
    divisor: String,
    dividend: String,
    color: Color,
    fontSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val bodySize = (fontSizeSp - 1).coerceAtLeast(12).sp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = divisor,
                fontFamily = CairoFontFamily,
                fontSize = bodySize,
                fontWeight = FontWeight.Bold,
                color = color,
                modifier = Modifier.padding(end = 4.dp, top = 4.dp)
            )
            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeW = 1.8.dp.toPx()
                    // Vertical bar on left + horizontal top bar extending right over dividend
                    drawLine(
                        color = color,
                        start = Offset(0f, 1f),
                        end = Offset(0f, size.height),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = color,
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = strokeW
                    )
                }
                Text(
                    text = dividend,
                    fontFamily = CairoFontFamily,
                    fontSize = bodySize,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
