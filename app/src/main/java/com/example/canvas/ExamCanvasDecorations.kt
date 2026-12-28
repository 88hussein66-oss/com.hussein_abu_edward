package com.example.canvas

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import java.io.File

/**
 * Shared Compose drawing helper for all 7 A4 page border styles (used both on
 * the real A4 sheet and inside the border-picker preview tiles).
 */
fun DrawScope.drawPageBorderCompose(
    style: PageBorderStyle,
    inset: Float,
    pxPerPt: Float,
    color: Color = Color.Black
) {
    if (style == PageBorderStyle.NONE) return
    val w = (size.width - inset * 2f).coerceAtLeast(1f)
    val h = (size.height - inset * 2f).coerceAtLeast(1f)
    val topLeft = Offset(inset, inset)
    val rectSize = Size(w, h)

    when (style) {
        PageBorderStyle.NONE -> Unit

        PageBorderStyle.DASH_DOT -> {
            val dash = 14f * pxPerPt
            val gap = 6f * pxPerPt
            val dot = 3f * pxPerPt
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(
                    width = (3.4f * pxPerPt).coerceAtLeast(1f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap, dot, gap), 0f)
                )
            )
        }

        PageBorderStyle.SOLID -> {
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = (1.8f * pxPerPt).coerceAtLeast(0.8f))
            )
        }

        PageBorderStyle.DOUBLE_LINE -> {
            val gap = (4.0f * pxPerPt).coerceAtLeast(2f)
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = (1.4f * pxPerPt).coerceAtLeast(0.8f))
            )
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke(width = (1.4f * pxPerPt).coerceAtLeast(0.8f))
            )
        }

        PageBorderStyle.THICK_INNER_THIN -> {
            val gap = (4.8f * pxPerPt).coerceAtLeast(2.4f)
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = (3.6f * pxPerPt).coerceAtLeast(1.6f))
            )
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke(width = (1.0f * pxPerPt).coerceAtLeast(0.6f))
            )
        }

        PageBorderStyle.ORNATE_CORNERS -> {
            val gap = (4.0f * pxPerPt).coerceAtLeast(2f)
            val cornerSize = (18f * pxPerPt).coerceAtLeast(6f).coerceAtMost(minOf(w, h) * 0.25f)
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = (2.0f * pxPerPt).coerceAtLeast(1f))
            )
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke(width = (0.9f * pxPerPt).coerceAtLeast(0.6f))
            )
            val sqStroke = Stroke(width = (1.3f * pxPerPt).coerceAtLeast(0.7f))
            val corners = listOf(
                Offset(inset, inset),
                Offset(inset + w - cornerSize, inset),
                Offset(inset, inset + h - cornerSize),
                Offset(inset + w - cornerSize, inset + h - cornerSize)
            )
            for (c in corners) {
                drawRect(color = Color.White, topLeft = c, size = Size(cornerSize, cornerSize))
                drawRect(color = color, topLeft = c, size = Size(cornerSize, cornerSize), style = sqStroke)
                val inner = cornerSize * 0.34f
                drawRect(
                    color = color,
                    topLeft = Offset(c.x + (cornerSize - inner) / 2f, c.y + (cornerSize - inner) / 2f),
                    size = Size(inner, inner)
                )
            }
        }

        PageBorderStyle.ROUNDED_FRAME -> {
            val rad = (14f * pxPerPt).coerceAtLeast(4f)
            drawRoundRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = CornerRadius(rad, rad),
                style = Stroke(width = (2.2f * pxPerPt).coerceAtLeast(1f))
            )
            val gap = (4.0f * pxPerPt).coerceAtLeast(2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius((rad - gap * 0.5f).coerceAtLeast(2f), (rad - gap * 0.5f).coerceAtLeast(2f)),
                style = Stroke(width = (0.9f * pxPerPt).coerceAtLeast(0.5f))
            )
        }

        PageBorderStyle.DOUBLE_ORNATE_DIAMOND -> {
            val gap = (4.2f * pxPerPt).coerceAtLeast(2f)
            drawRect(color = color, topLeft = topLeft, size = rectSize, style = Stroke((2.0f * pxPerPt).coerceAtLeast(1f)))
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke((1.0f * pxPerPt).coerceAtLeast(0.6f))
            )
            val dR = (8.5f * pxPerPt).coerceAtLeast(3.5f).coerceAtMost(minOf(w, h) * 0.16f)
            val corners = listOf(
                Offset(inset + gap * 0.5f, inset + gap * 0.5f),
                Offset(inset + w - gap * 0.5f, inset + gap * 0.5f),
                Offset(inset + gap * 0.5f, inset + h - gap * 0.5f),
                Offset(inset + w - gap * 0.5f, inset + h - gap * 0.5f)
            )
            for (c in corners) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - dR)
                    lineTo(c.x + dR, c.y)
                    lineTo(c.x, c.y + dR)
                    lineTo(c.x - dR, c.y)
                    close()
                }
                drawPath(p, color = Color.White)
                drawPath(p, color = color, style = Stroke((1.3f * pxPerPt).coerceAtLeast(0.7f)))
                drawCircle(color = color, radius = (dR * 0.28f).coerceAtLeast(1.2f), center = c)
            }
        }

        PageBorderStyle.TRIPLE_CLASSIC -> {
            val g1 = (3.4f * pxPerPt).coerceAtLeast(1.8f)
            val g2 = (6.8f * pxPerPt).coerceAtLeast(3.4f)
            drawRect(color = color, topLeft = topLeft, size = rectSize, style = Stroke((2.2f * pxPerPt).coerceAtLeast(1f)))
            drawRect(
                color = color,
                topLeft = Offset(inset + g1, inset + g1),
                size = Size((w - g1 * 2f).coerceAtLeast(1f), (h - g1 * 2f).coerceAtLeast(1f)),
                style = Stroke((0.9f * pxPerPt).coerceAtLeast(0.5f))
            )
            drawRect(
                color = color,
                topLeft = Offset(inset + g2, inset + g2),
                size = Size((w - g2 * 2f).coerceAtLeast(1f), (h - g2 * 2f).coerceAtLeast(1f)),
                style = Stroke((1.5f * pxPerPt).coerceAtLeast(0.7f))
            )
        }

        PageBorderStyle.SCALLOPED_CORNERS -> {
            val gap = (4.0f * pxPerPt).coerceAtLeast(2f)
            val r = (14f * pxPerPt).coerceAtLeast(5f).coerceAtMost(minOf(w, h) * 0.22f)
            drawRect(color = color, topLeft = topLeft, size = rectSize, style = Stroke((2.0f * pxPerPt).coerceAtLeast(1f)))
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke((0.9f * pxPerPt).coerceAtLeast(0.5f))
            )
            val corners = listOf(
                Offset(inset, inset),
                Offset(inset + w, inset),
                Offset(inset, inset + h),
                Offset(inset + w, inset + h)
            )
            val sw = (1.6f * pxPerPt).coerceAtLeast(0.8f)
            for ((idx, c) in corners.withIndex()) {
                val startAngle = when (idx) {
                    0 -> 0f
                    1 -> 90f
                    2 -> 270f
                    else -> 180f
                }
                drawArc(
                    color = Color.White,
                    startAngle = startAngle,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f)
                )
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(sw)
                )
                val innerR = r * 0.58f
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke((0.9f * pxPerPt).coerceAtLeast(0.5f))
                )
            }
        }

        PageBorderStyle.BRAIDED_DASH -> {
            val gap = (4.2f * pxPerPt).coerceAtLeast(2f)
            val dash = (10f * pxPerPt).coerceAtLeast(4f)
            val space = (5f * pxPerPt).coerceAtLeast(2f)
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(
                    width = (2.4f * pxPerPt).coerceAtLeast(1f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, space), 0f)
                )
            )
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke(
                    width = (1.6f * pxPerPt).coerceAtLeast(0.8f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, space), (dash + space) * 0.5f)
                )
            )
        }

        PageBorderStyle.INNER_DOTS -> {
            val gap = (5.0f * pxPerPt).coerceAtLeast(2.4f)
            drawRect(color = color, topLeft = topLeft, size = rectSize, style = Stroke((2.2f * pxPerPt).coerceAtLeast(1f)))
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke(
                    width = (1.8f * pxPerPt).coerceAtLeast(0.9f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * pxPerPt, 4.5f * pxPerPt), 0f)
                )
            )
        }

        PageBorderStyle.BOOK_FRAME -> {
            val gap = (5.5f * pxPerPt).coerceAtLeast(2.5f)
            val bar = (14f * pxPerPt).coerceAtLeast(5f).coerceAtMost(minOf(w, h) * 0.14f)
            drawRect(color = color, topLeft = topLeft, size = rectSize, style = Stroke((1.4f * pxPerPt).coerceAtLeast(0.7f)))
            drawRect(
                color = color,
                topLeft = Offset(inset + gap, inset + gap),
                size = Size((w - gap * 2f).coerceAtLeast(1f), (h - gap * 2f).coerceAtLeast(1f)),
                style = Stroke((2.4f * pxPerPt).coerceAtLeast(1.1f))
            )
            // Ornamental corner L-brackets
            val sw = (2.6f * pxPerPt).coerceAtLeast(1.2f)
            val x1 = inset - 1.5f * pxPerPt
            val y1 = inset - 1.5f * pxPerPt
            val x2 = inset + w + 1.5f * pxPerPt
            val y2 = inset + h + 1.5f * pxPerPt
            drawLine(color, Offset(x1, y1), Offset(x1 + bar, y1), sw)
            drawLine(color, Offset(x1, y1), Offset(x1, y1 + bar), sw)
            drawLine(color, Offset(x2, y1), Offset(x2 - bar, y1), sw)
            drawLine(color, Offset(x2, y1), Offset(x2, y1 + bar), sw)
            drawLine(color, Offset(x1, y2), Offset(x1 + bar, y2), sw)
            drawLine(color, Offset(x1, y2), Offset(x1, y2 - bar), sw)
            drawLine(color, Offset(x2, y2), Offset(x2 - bar, y2), sw)
            drawLine(color, Offset(x2, y2), Offset(x2, y2 - bar), sw)
        }
    }
}

/**
 * Renders the document's optional text or image watermark centered behind page contents.
 */
@Composable
fun ExamCanvasWatermarkOverlay(
    watermark: WatermarkConfig,
    scale: Float
) {
    if (watermark.mode == WatermarkMode.NONE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = watermark.rotationDeg },
        contentAlignment = Alignment.Center
    ) {
        when (watermark.mode) {
            WatermarkMode.NONE -> Unit

            WatermarkMode.TEXT -> {
                val txt = watermark.text.trim()
                if (txt.isEmpty()) return@Box
                val tint = remember(watermark.colorHex) {
                    try {
                        Color(android.graphics.Color.parseColor(watermark.colorHex))
                    } catch (_: Exception) {
                        Color(0xFF1E3A8A)
                    }
                }
                Text(
                    text = txt,
                    fontFamily = CairoFontFamily,
                    fontSize = (watermark.fontSizeSp.coerceIn(14f, 72f) * scale).coerceAtLeast(10f).sp,
                    fontWeight = if (watermark.bold) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = tint.copy(alpha = watermark.alpha.coerceIn(0.04f, 0.60f)),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            WatermarkMode.IMAGE -> {
                val path = watermark.imagePath ?: return@Box
                val bmp = remember(path) {
                    val f = File(path)
                    if (!f.exists()) null
                    else try {
                        BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                } ?: return@Box
                Image(
                    bitmap = bmp,
                    contentDescription = "علامة مائية صورية",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(watermark.imageWidthFraction.coerceIn(0.15f, 0.90f))
                        .alpha(watermark.alpha.coerceIn(0.04f, 0.60f))
                )
            }
        }
    }
}
