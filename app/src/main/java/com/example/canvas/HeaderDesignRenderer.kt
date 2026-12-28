package com.example.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object HeaderAccentPalette {
    val options: List<Pair<String, String>> = listOf(
        "#000000" to "أسود رسمي",
        "#0F294A" to "كحلي ملكي",
        "#0F5132" to "أخضر داكن",
        "#6B1D2A" to "عنابي",
        "#0369A1" to "أزرق سماوي",
        "#8A6518" to "ذهبي داكن"
    )

    fun parseComposeColor(hex: String): Color = try {
        Color(android.graphics.Color.parseColor(hex.ifBlank { "#000000" }))
    } catch (_: Exception) {
        Color.Black
    }

    fun parseAndroidColor(hex: String): Int = try {
        android.graphics.Color.parseColor(hex.ifBlank { "#000000" })
    } catch (_: Exception) {
        android.graphics.Color.BLACK
    }
}

fun DrawScope.drawHeaderRibbonCompose(
    style: HeaderRibbonStyle,
    w: Float,
    h: Float,
    pxPerPt: Float,
    accent: Color
) {
    val strokeW = (1.15f * pxPerPt).coerceAtLeast(0.8f)
    when (style) {
        HeaderRibbonStyle.NONE -> Unit

        HeaderRibbonStyle.SWALLOW_TAIL -> {
            val mainLeft = w * 0.16f
            val mainRight = w * 0.84f
            val mainTop = h * 0.06f
            val mainBot = h * 0.78f
            val tailTop = h * 0.22f
            val tailBot = h * 0.90f
            val tailNotch = w * 0.075f
            val foldDrop = h * 0.12f

            val leftTail = Path().apply {
                moveTo(mainLeft + w * 0.05f, tailTop)
                lineTo(0f, tailTop)
                lineTo(tailNotch, (tailTop + tailBot) / 2f)
                lineTo(0f, tailBot)
                lineTo(mainLeft + w * 0.05f, tailBot)
                close()
            }
            drawPath(leftTail, color = Color.White)
            drawPath(leftTail, color = accent, style = Stroke(strokeW))

            val rightTail = Path().apply {
                moveTo(mainRight - w * 0.05f, tailTop)
                lineTo(w, tailTop)
                lineTo(w - tailNotch, (tailTop + tailBot) / 2f)
                lineTo(w, tailBot)
                lineTo(mainRight - w * 0.05f, tailBot)
                close()
            }
            drawPath(rightTail, color = Color.White)
            drawPath(rightTail, color = accent, style = Stroke(strokeW))

            val foldColor = accent.copy(alpha = 0.22f)
            val leftFold = Path().apply {
                moveTo(mainLeft, mainBot)
                lineTo(mainLeft + w * 0.05f, mainBot)
                lineTo(mainLeft + w * 0.05f, tailBot)
                close()
            }
            drawPath(leftFold, color = foldColor)
            drawPath(leftFold, color = accent, style = Stroke(strokeW))

            val rightFold = Path().apply {
                moveTo(mainRight, mainBot)
                lineTo(mainRight - w * 0.05f, mainBot)
                lineTo(mainRight - w * 0.05f, tailBot)
                close()
            }
            drawPath(rightFold, color = foldColor)
            drawPath(rightFold, color = accent, style = Stroke(strokeW))

            val mainRect = Path().apply {
                moveTo(mainLeft, mainTop)
                lineTo(mainRight, mainTop)
                lineTo(mainRight, mainBot)
                lineTo(mainLeft, mainBot)
                close()
            }
            drawPath(mainRect, color = Color.White)
            drawPath(mainRect, color = accent, style = Stroke(strokeW))

            drawLine(
                color = accent.copy(alpha = 0.25f),
                start = Offset(mainLeft + 2f, mainTop + foldDrop * 0.1f),
                end = Offset(mainRight - 2f, mainTop + foldDrop * 0.1f),
                strokeWidth = strokeW * 0.5f
            )
        }

        HeaderRibbonStyle.DOUBLE_FRAME -> {
            val padX = w * 0.04f
            val padY = h * 0.06f
            val outer = Rect(padX, padY, w - padX, h - padY)
            drawRect(color = accent.copy(alpha = 0.05f), topLeft = outer.topLeft, size = outer.size)
            drawRect(color = accent, topLeft = outer.topLeft, size = outer.size, style = Stroke(strokeW * 1.3f))
            val gap = (3.2f * pxPerPt).coerceAtLeast(2f)
            drawRect(
                color = accent,
                topLeft = Offset(outer.left + gap, outer.top + gap),
                size = Size((outer.width - gap * 2f).coerceAtLeast(2f), (outer.height - gap * 2f).coerceAtLeast(2f)),
                style = Stroke(strokeW * 0.7f)
            )
            // Small corner dots
            val dotR = (1.6f * pxPerPt).coerceAtLeast(1f)
            listOf(
                Offset(outer.left, outer.top),
                Offset(outer.right, outer.top),
                Offset(outer.left, outer.bottom),
                Offset(outer.right, outer.bottom)
            ).forEach { drawCircle(color = accent, radius = dotR, center = it) }
        }

        HeaderRibbonStyle.ARCH_CREST -> {
            val padX = w * 0.05f
            val bodyTop = h * 0.20f
            val bodyBot = h * 0.84f
            val archDip = h * 0.16f
            val path = Path().apply {
                moveTo(padX, bodyTop)
                quadraticTo(w / 2f, bodyTop - archDip * 1.25f, w - padX, bodyTop)
                lineTo(w - padX, bodyBot)
                quadraticTo(w / 2f, bodyBot + archDip * 0.95f, padX, bodyBot)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.06f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.2f))

            val innerPad = (3.2f * pxPerPt).coerceAtLeast(2f)
            val innerPath = Path().apply {
                moveTo(padX + innerPad, bodyTop + innerPad * 0.8f)
                quadraticTo(w / 2f, bodyTop - archDip * 1.05f + innerPad, w - padX - innerPad, bodyTop + innerPad * 0.8f)
                lineTo(w - padX - innerPad, bodyBot - innerPad * 0.8f)
                quadraticTo(w / 2f, bodyBot + archDip * 0.75f - innerPad, padX + innerPad, bodyBot - innerPad * 0.8f)
                close()
            }
            drawPath(innerPath, color = accent.copy(alpha = 0.65f), style = Stroke(strokeW * 0.65f))
        }

        HeaderRibbonStyle.ROUNDED_PILL -> {
            val padX = w * 0.04f
            val padY = h * 0.10f
            val r = (h - padY * 2f) / 2f
            drawRoundRect(
                color = accent.copy(alpha = 0.06f),
                topLeft = Offset(padX, padY),
                size = Size(w - padX * 2f, h - padY * 2f),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(padX, padY),
                size = Size(w - padX * 2f, h - padY * 2f),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(strokeW * 1.25f)
            )
            val gap = (3.0f * pxPerPt).coerceAtLeast(2f)
            val rIn = (r - gap).coerceAtLeast(2f)
            drawRoundRect(
                color = accent.copy(alpha = 0.55f),
                topLeft = Offset(padX + gap, padY + gap),
                size = Size((w - (padX + gap) * 2f).coerceAtLeast(4f), (h - (padY + gap) * 2f).coerceAtLeast(4f)),
                cornerRadius = CornerRadius(rIn, rIn),
                style = Stroke(strokeW * 0.65f)
            )
        }

        HeaderRibbonStyle.DIAMOND_TAG -> {
            val tip = w * 0.09f
            val top = h * 0.08f
            val bot = h * 0.88f
            val midY = (top + bot) / 2f
            val path = Path().apply {
                moveTo(tip, top)
                lineTo(w - tip, top)
                lineTo(w - 2f, midY)
                lineTo(w - tip, bot)
                lineTo(tip, bot)
                lineTo(2f, midY)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.06f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.25f))
            val gap = (3.0f * pxPerPt).coerceAtLeast(2f)
            val inner = Path().apply {
                moveTo(tip + gap, top + gap)
                lineTo(w - tip - gap, top + gap)
                lineTo(w - gap * 1.6f, midY)
                lineTo(w - tip - gap, bot - gap)
                lineTo(tip + gap, bot - gap)
                lineTo(gap * 1.6f, midY)
                close()
            }
            drawPath(inner, color = accent.copy(alpha = 0.55f), style = Stroke(strokeW * 0.6f))
        }

        HeaderRibbonStyle.OCTAGON_PLAQUE -> {
            val cut = minOf(w * 0.08f, h * 0.24f)
            val padX = w * 0.03f
            val padY = h * 0.08f
            val l = padX; val r = w - padX; val t = padY; val b = h - padY
            val path = Path().apply {
                moveTo(l + cut, t); lineTo(r - cut, t)
                lineTo(r, t + cut); lineTo(r, b - cut)
                lineTo(r - cut, b); lineTo(l + cut, b)
                lineTo(l, b - cut); lineTo(l, t + cut)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.06f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.3f))
            val g = (3.2f * pxPerPt).coerceAtLeast(2f)
            val gc = (cut * 0.72f).coerceAtLeast(2f)
            val inner = Path().apply {
                moveTo(l + g + gc, t + g); lineTo(r - g - gc, t + g)
                lineTo(r - g, t + g + gc); lineTo(r - g, b - g - gc)
                lineTo(r - g - gc, b - g); lineTo(l + g + gc, b - g)
                lineTo(l + g, b - g - gc); lineTo(l + g, t + g + gc)
                close()
            }
            drawPath(inner, color = accent.copy(alpha = 0.6f), style = Stroke(strokeW * 0.65f))
        }

        HeaderRibbonStyle.HEXAGON_BADGE -> {
            val tip = w * 0.085f
            val t = h * 0.09f; val b = h * 0.89f; val mid = (t + b) / 2f
            val path = Path().apply {
                moveTo(tip, t); lineTo(w - tip, t)
                lineTo(w - 2f, mid); lineTo(w - tip, b)
                lineTo(tip, b); lineTo(2f, mid)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.08f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.4f))
            val dotR = (2.0f * pxPerPt).coerceAtLeast(1.2f)
            drawCircle(accent, dotR, Offset(tip * 0.52f, mid))
            drawCircle(accent, dotR, Offset(w - tip * 0.52f, mid))
        }

        HeaderRibbonStyle.CLOUD_BANNER -> {
            val l = w * 0.04f; val r = w - w * 0.04f
            val t = h * 0.14f; val b = h * 0.86f
            val rad = (h * 0.16f).coerceAtLeast(4f)
            val path = Path().apply {
                moveTo(l + rad, t)
                quadraticTo(w * 0.28f, t - rad * 0.85f, w * 0.5f, t - rad * 0.35f)
                quadraticTo(w * 0.72f, t - rad * 0.85f, r - rad, t)
                quadraticTo(r + rad * 0.35f, (t + b) / 2f, r - rad, b)
                quadraticTo(w * 0.72f, b + rad * 0.75f, w * 0.5f, b + rad * 0.25f)
                quadraticTo(w * 0.28f, b + rad * 0.75f, l + rad, b)
                quadraticTo(l - rad * 0.35f, (t + b) / 2f, l + rad, t)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.06f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.25f))
        }

        HeaderRibbonStyle.BRACKET_FRAME -> {
            val l = w * 0.03f; val r = w - w * 0.03f
            val t = h * 0.09f; val b = h * 0.91f
            val arm = minOf(w * 0.10f, h * 0.36f)
            val thick = strokeW * 2.0f
            // Left bracket
            drawLine(accent, Offset(l, t), Offset(l, b), strokeWidth = thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(l, t), Offset(l + arm, t), strokeWidth = thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(l, b), Offset(l + arm, b), strokeWidth = thick, cap = StrokeCap.Round)
            // Right bracket
            drawLine(accent, Offset(r, t), Offset(r, b), strokeWidth = thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(r, t), Offset(r - arm, t), strokeWidth = thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(r, b), Offset(r - arm, b), strokeWidth = thick, cap = StrokeCap.Round)
            // Subtle inner horizontal rules
            drawLine(accent.copy(alpha = 0.35f), Offset(l + arm * 0.7f, t + 3f * pxPerPt), Offset(r - arm * 0.7f, t + 3f * pxPerPt), strokeW * 0.6f)
            drawLine(accent.copy(alpha = 0.35f), Offset(l + arm * 0.7f, b - 3f * pxPerPt), Offset(r - arm * 0.7f, b - 3f * pxPerPt), strokeW * 0.6f)
        }

        HeaderRibbonStyle.SHIELD_CREST -> {
            val l = w * 0.05f; val r = w - w * 0.05f
            val t = h * 0.08f; val shoulder = h * 0.64f; val tipY = h * 0.94f
            val path = Path().apply {
                moveTo(l, t); lineTo(r, t); lineTo(r, shoulder)
                quadraticTo(w * 0.78f, tipY - h * 0.06f, w / 2f, tipY)
                quadraticTo(w * 0.22f, tipY - h * 0.06f, l, shoulder)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.06f))
            drawPath(path, color = accent, style = Stroke(strokeW * 1.35f))
            val g = (3.2f * pxPerPt).coerceAtLeast(2f)
            val inner = Path().apply {
                moveTo(l + g, t + g); lineTo(r - g, t + g); lineTo(r - g, shoulder - g * 0.4f)
                quadraticTo(w * 0.76f, tipY - h * 0.09f - g, w / 2f, tipY - g * 1.4f)
                quadraticTo(w * 0.24f, tipY - h * 0.09f - g, l + g, shoulder - g * 0.4f)
                close()
            }
            drawPath(inner, color = accent.copy(alpha = 0.55f), style = Stroke(strokeW * 0.65f))
        }
    }
}

fun DrawScope.drawHeaderDividerCompose(
    style: HeaderDividerStyle,
    startX: Float,
    endX: Float,
    y: Float,
    pxPerPt: Float,
    accent: Color
) {
    if (style == HeaderDividerStyle.NONE) return
    val sw = (1.15f * pxPerPt).coerceAtLeast(0.8f)
    when (style) {
        HeaderDividerStyle.NONE -> Unit
        HeaderDividerStyle.SINGLE_LINE -> {
            drawLine(accent, Offset(startX, y), Offset(endX, y), strokeWidth = sw * 1.15f)
        }
        HeaderDividerStyle.DOUBLE_LINE -> {
            val gap = 2.6f * pxPerPt
            drawLine(accent, Offset(startX, y), Offset(endX, y), strokeWidth = sw)
            drawLine(accent, Offset(startX, y + gap), Offset(endX, y + gap), strokeWidth = sw)
        }
        HeaderDividerStyle.DASHED -> {
            drawLine(
                color = accent,
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = sw * 1.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * pxPerPt, 4f * pxPerPt), 0f)
            )
        }
        HeaderDividerStyle.ORNATE_DIAMOND -> {
            val cx = (startX + endX) / 2f
            val r = (5.0f * pxPerPt).coerceAtLeast(3f)
            val gap = r * 2.2f
            drawLine(accent, Offset(startX, y), Offset(cx - gap, y), strokeWidth = sw * 1.1f)
            drawLine(accent, Offset(cx + gap, y), Offset(endX, y), strokeWidth = sw * 1.1f)
            drawLine(accent.copy(alpha = 0.55f), Offset(startX + 12f * pxPerPt, y + 2.4f * pxPerPt), Offset(cx - gap, y + 2.4f * pxPerPt), strokeWidth = sw * 0.6f)
            drawLine(accent.copy(alpha = 0.55f), Offset(cx + gap, y + 2.4f * pxPerPt), Offset(endX - 12f * pxPerPt, y + 2.4f * pxPerPt), strokeWidth = sw * 0.6f)
            drawDiamondCompose(cx, y, r, accent, filled = true)
            drawDiamondCompose(cx - r * 2.0f, y, r * 0.5f, accent, filled = false, strokeW = sw * 0.9f)
            drawDiamondCompose(cx + r * 2.0f, y, r * 0.5f, accent, filled = false, strokeW = sw * 0.9f)
        }
        HeaderDividerStyle.WAVE -> {
            val path = Path()
            val amp = (2.1f * pxPerPt).coerceAtLeast(1.2f)
            val waveLen = (18f * pxPerPt).coerceAtLeast(8f)
            val total = (endX - startX).coerceAtLeast(1f)
            val steps = (total / (waveLen / 4f)).toInt().coerceAtLeast(8)
            path.moveTo(startX, y)
            for (i in 1..steps) {
                val x = startX + total * (i.toFloat() / steps)
                val py = y + sin(i * (PI / 2.0)).toFloat() * amp
                path.lineTo(x, py)
            }
            drawPath(path, color = accent, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        HeaderDividerStyle.DOUBLE_DOTS -> {
            val gap = 3.0f * pxPerPt
            drawLine(accent, Offset(startX, y), Offset(endX, y), strokeWidth = sw)
            drawLine(
                color = accent,
                start = Offset(startX, y + gap),
                end = Offset(endX, y + gap),
                strokeWidth = sw * 1.1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * pxPerPt, 4.2f * pxPerPt), 0f)
            )
        }
        HeaderDividerStyle.TRIPLE_LINE -> {
            val g = 2.4f * pxPerPt
            drawLine(accent, Offset(startX, y - g * 0.5f), Offset(endX, y - g * 0.5f), strokeWidth = sw * 0.65f)
            drawLine(accent, Offset(startX, y + g * 0.5f), Offset(endX, y + g * 0.5f), strokeWidth = sw * 1.35f)
            drawLine(accent, Offset(startX, y + g * 1.5f), Offset(endX, y + g * 1.5f), strokeWidth = sw * 0.65f)
        }
        HeaderDividerStyle.STAR_CENTER -> {
            val cx = (startX + endX) / 2f
            val r = (5.2f * pxPerPt).coerceAtLeast(3f)
            val gap = r * 2.1f
            drawLine(accent, Offset(startX, y), Offset(cx - gap, y), strokeWidth = sw * 1.1f)
            drawLine(accent, Offset(cx + gap, y), Offset(endX, y), strokeWidth = sw * 1.1f)
            drawStarCompose(cx, y, r, accent, filled = true)
            drawCircle(accent, radius = r * 0.25f, center = Offset(cx - gap * 0.68f, y))
            drawCircle(accent, radius = r * 0.25f, center = Offset(cx + gap * 0.68f, y))
        }
    }
}

fun DrawScope.drawHeaderOrnamentCompose(
    ornament: HeaderOrnament,
    insetPx: Float,
    headerTopPx: Float,
    headerHeightPx: Float,
    pxPerPt: Float,
    accent: Color
) {
    if (ornament == HeaderOrnament.NONE) return
    val w = size.width
    val sw = (1.0f * pxPerPt).coerceAtLeast(0.75f)
    val leftX = insetPx + 14f * pxPerPt
    val rightX = w - insetPx - 14f * pxPerPt
    val topY = headerTopPx + 4f * pxPerPt
    val botY = headerTopPx + headerHeightPx - 4f * pxPerPt
    val midY = headerTopPx + headerHeightPx * 0.48f
    val r = (6.2f * pxPerPt).coerceAtLeast(3.5f)

    when (ornament) {
        HeaderOrnament.NONE -> Unit

        HeaderOrnament.STARS -> {
            drawStarCompose(leftX + r, topY + r * 0.5f, r, accent, filled = true)
            drawStarCompose(rightX - r, topY + r * 0.5f, r, accent, filled = true)
            drawStarCompose(w * 0.30f, topY + r * 0.25f, r * 0.65f, accent.copy(alpha = 0.7f), filled = true)
            drawStarCompose(w * 0.70f, topY + r * 0.25f, r * 0.65f, accent.copy(alpha = 0.7f), filled = true)
        }

        HeaderOrnament.CRESCENT_STAR -> {
            drawCrescentStarCompose(leftX + r * 1.1f, topY + r * 1.1f, r * 1.15f, accent, flip = false)
            drawCrescentStarCompose(rightX - r * 1.1f, topY + r * 1.1f, r * 1.15f, accent, flip = true)
        }

        HeaderOrnament.ROSETTE -> {
            drawRosetteCompose(leftX + r, topY + r * 0.7f, r * 1.1f, accent, sw)
            drawRosetteCompose(rightX - r, topY + r * 0.7f, r * 1.1f, accent, sw)
            drawRosetteCompose(leftX + r, botY - r * 0.4f, r * 0.85f, accent.copy(alpha = 0.75f), sw)
            drawRosetteCompose(rightX - r, botY - r * 0.4f, r * 0.85f, accent.copy(alpha = 0.75f), sw)
        }

        HeaderOrnament.DIAMONDS -> {
            val centers = listOf(
                Offset(leftX + r, midY),
                Offset(rightX - r, midY)
            )
            centers.forEach { c ->
                drawDiamondCompose(c.x, c.y - r * 1.5f, r * 0.55f, accent.copy(alpha = 0.65f), filled = false, strokeW = sw)
                drawDiamondCompose(c.x, c.y, r * 0.9f, accent, filled = true)
                drawDiamondCompose(c.x, c.y + r * 1.5f, r * 0.55f, accent.copy(alpha = 0.65f), filled = false, strokeW = sw)
            }
        }

        HeaderOrnament.LAUREL_CREST -> {
            // Symmetric minimal laurel brackets hugging the left & right header edges
            drawLaurelBranchCompose(leftX + r * 0.3f, midY, r * 2.8f, isLeft = true, accent = accent, sw = sw)
            drawLaurelBranchCompose(rightX - r * 0.3f, midY, r * 2.8f, isLeft = false, accent = accent, sw = sw)
        }

        HeaderOrnament.CROWN -> {
            val cx = w / 2f
            val crownY = headerTopPx + 1.5f * pxPerPt
            val cw = 26f * pxPerPt
            val ch = 10f * pxPerPt
            val path = Path().apply {
                moveTo(cx - cw / 2f, crownY + ch)
                lineTo(cx - cw * 0.42f, crownY + ch * 0.25f)
                lineTo(cx - cw * 0.18f, crownY + ch * 0.62f)
                lineTo(cx, crownY)
                lineTo(cx + cw * 0.18f, crownY + ch * 0.62f)
                lineTo(cx + cw * 0.42f, crownY + ch * 0.25f)
                lineTo(cx + cw / 2f, crownY + ch)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.18f))
            drawPath(path, color = accent, style = Stroke(sw))
            drawCircle(accent, radius = (1.6f * pxPerPt).coerceAtLeast(1f), center = Offset(cx, crownY - 1.2f * pxPerPt))
            drawStarCompose(leftX + r, topY + r * 0.6f, r * 0.72f, accent.copy(alpha = 0.75f), filled = true)
            drawStarCompose(rightX - r, topY + r * 0.6f, r * 0.72f, accent.copy(alpha = 0.75f), filled = true)
        }

        HeaderOrnament.CORNER_FLOURISH -> {
            val arm = 16f * pxPerPt
            val stroke = Stroke(width = sw * 1.25f, cap = StrokeCap.Round)
            // Top-left L flourish
            drawLine(accent, Offset(leftX, topY), Offset(leftX + arm, topY), strokeWidth = sw * 1.25f)
            drawLine(accent, Offset(leftX, topY), Offset(leftX, topY + arm * 0.8f), strokeWidth = sw * 1.25f)
            drawCircle(accent, radius = 2.0f * pxPerPt, center = Offset(leftX + 3.5f * pxPerPt, topY + 3.5f * pxPerPt))
            // Top-right L flourish
            drawLine(accent, Offset(rightX, topY), Offset(rightX - arm, topY), strokeWidth = sw * 1.25f)
            drawLine(accent, Offset(rightX, topY), Offset(rightX, topY + arm * 0.8f), strokeWidth = sw * 1.25f)
            drawCircle(accent, radius = 2.0f * pxPerPt, center = Offset(rightX - 3.5f * pxPerPt, topY + 3.5f * pxPerPt))
            // Bottom-left L flourish
            drawLine(accent, Offset(leftX, botY), Offset(leftX + arm, botY), strokeWidth = sw * 1.25f)
            drawLine(accent, Offset(leftX, botY), Offset(leftX, botY - arm * 0.8f), strokeWidth = sw * 1.25f)
            // Bottom-right L flourish
            drawLine(accent, Offset(rightX, botY), Offset(rightX - arm, botY), strokeWidth = sw * 1.25f)
            drawLine(accent, Offset(rightX, botY), Offset(rightX, botY - arm * 0.8f), strokeWidth = sw * 1.25f)
            val arcPath = Path().apply {
                addOval(Rect(leftX - 1f, topY - 1f, leftX + 1f, topY + 1f))
            }
            drawPath(arcPath, color = accent, style = stroke)
        }

        HeaderOrnament.FEATHER_QUILL -> {
            val qh = 18f * pxPerPt
            listOf(leftX + r * 0.6f to 1f, rightX - r * 0.6f to -1f).forEach { (ax, dir) ->
                val quill = Path().apply {
                    moveTo(ax, midY + qh * 0.6f)
                    quadraticTo(ax + dir * 10f * pxPerPt, midY, ax + dir * 2f * pxPerPt, midY - qh * 0.7f)
                    quadraticTo(ax - dir * 5f * pxPerPt, midY - qh * 0.1f, ax, midY + qh * 0.6f)
                    close()
                }
                drawPath(quill, color = accent.copy(alpha = 0.22f))
                drawPath(quill, color = accent, style = Stroke(sw))
                drawLine(accent, Offset(ax, midY + qh * 0.7f), Offset(ax + dir * 2f * pxPerPt, midY - qh * 0.65f), sw * 0.85f)
            }
        }

        HeaderOrnament.BOOK_ICON -> {
            val bw = 14f * pxPerPt
            val bh = 9f * pxPerPt
            listOf(leftX + bw * 0.5f, rightX - bw * 0.5f).forEach { cx ->
                val cy = topY + bh * 0.75f
                val leftPage = Path().apply {
                    moveTo(cx, cy + bh * 0.35f)
                    quadraticTo(cx - bw * 0.3f, cy + bh * 0.15f, cx - bw * 0.55f, cy + bh * 0.32f)
                    lineTo(cx - bw * 0.55f, cy - bh * 0.45f)
                    quadraticTo(cx - bw * 0.3f, cy - bh * 0.60f, cx, cy - bh * 0.35f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(cx, cy + bh * 0.35f)
                    quadraticTo(cx + bw * 0.3f, cy + bh * 0.15f, cx + bw * 0.55f, cy + bh * 0.32f)
                    lineTo(cx + bw * 0.55f, cy - bh * 0.45f)
                    quadraticTo(cx + bw * 0.3f, cy - bh * 0.60f, cx, cy - bh * 0.35f)
                    close()
                }
                drawPath(leftPage, color = accent.copy(alpha = 0.15f))
                drawPath(rightPage, color = accent.copy(alpha = 0.15f))
                drawPath(leftPage, color = accent, style = Stroke(sw * 0.9f))
                drawPath(rightPage, color = accent, style = Stroke(sw * 0.9f))
            }
        }

        HeaderOrnament.FLORAL_ARCH -> {
            val cx = w / 2f
            val arcW = w * 0.34f
            val archTop = headerTopPx + 1.5f * pxPerPt
            val archPath = Path().apply {
                moveTo(cx - arcW / 2f, archTop + 7f * pxPerPt)
                quadraticTo(cx, archTop - 4f * pxPerPt, cx + arcW / 2f, archTop + 7f * pxPerPt)
            }
            drawPath(archPath, color = accent.copy(alpha = 0.75f), style = Stroke(sw))
            drawRosetteCompose(cx, archTop + 2f * pxPerPt, r * 0.65f, accent, sw * 0.85f)
            drawCircle(accent, radius = 2.0f * pxPerPt, center = Offset(cx - arcW / 2f, archTop + 7f * pxPerPt))
            drawCircle(accent, radius = 2.0f * pxPerPt, center = Offset(cx + arcW / 2f, archTop + 7f * pxPerPt))
        }

        HeaderOrnament.TRIPLE_DOTS -> {
            listOf(leftX + r, rightX - r).forEach { cx ->
                drawDiamondCompose(cx, topY + r * 0.6f, r * 0.55f, accent, filled = true)
                drawCircle(accent, radius = 2.1f * pxPerPt, center = Offset(cx, midY))
                drawDiamondCompose(cx, botY - r * 0.6f, r * 0.55f, accent, filled = true)
            }
        }

        HeaderOrnament.SPARKLES -> {
            val drawSparkle: (Float, Float, Float) -> Unit = { sx, sy, sr ->
                val p = Path().apply {
                    moveTo(sx, sy - sr)
                    quadraticTo(sx, sy, sx + sr, sy)
                    quadraticTo(sx, sy, sx, sy + sr)
                    quadraticTo(sx, sy, sx - sr, sy)
                    quadraticTo(sx, sy, sx, sy - sr)
                    close()
                }
                drawPath(p, color = accent)
            }
            drawSparkle(leftX + r * 0.8f, topY + r * 0.8f, r * 1.1f)
            drawSparkle(leftX + r * 2.1f, topY + r * 0.25f, r * 0.55f)
            drawSparkle(rightX - r * 0.8f, topY + r * 0.8f, r * 1.1f)
            drawSparkle(rightX - r * 2.1f, topY + r * 0.25f, r * 0.55f)
            drawSparkle(leftX + r * 0.8f, botY - r * 0.6f, r * 0.7f)
            drawSparkle(rightX - r * 0.8f, botY - r * 0.6f, r * 0.7f)
        }
    }
}

private fun DrawScope.drawDiamondCompose(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    filled: Boolean,
    strokeW: Float = 1f
) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r, cy)
        close()
    }
    if (filled) drawPath(p, color = color)
    else drawPath(p, color = color, style = Stroke(strokeW))
}

private fun DrawScope.drawStarCompose(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    filled: Boolean
) {
    val pts = 8
    val inner = r * 0.44f
    val path = Path()
    for (i in 0 until pts * 2) {
        val angle = -PI / 2.0 + i * (PI / pts)
        val rad = if (i % 2 == 0) r else inner
        val x = cx + cos(angle).toFloat() * rad
        val y = cy + sin(angle).toFloat() * rad
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    if (filled) drawPath(path, color = color)
    else drawPath(path, color = color, style = Stroke(1f))
}

private fun DrawScope.drawCrescentStarCompose(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    flip: Boolean
) {
    val dir = if (flip) -1f else 1f
    val outer = Path().apply {
        addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    }
    drawPath(outer, color = accent)
    drawCircle(color = Color.White, radius = r * 0.80f, center = Offset(cx + dir * r * 0.34f, cy - r * 0.08f))
    drawStarCompose(cx + dir * r * 0.56f, cy - r * 0.08f, r * 0.38f, accent, filled = true)
}

private fun DrawScope.drawRosetteCompose(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    sw: Float
) {
    val petals = 6
    for (i in 0 until petals) {
        val a = i * (2.0 * PI / petals)
        val px = cx + cos(a).toFloat() * r * 0.48f
        val py = cy + sin(a).toFloat() * r * 0.48f
        drawCircle(color = accent.copy(alpha = 0.22f), radius = r * 0.36f, center = Offset(px, py))
        drawCircle(color = accent, radius = r * 0.36f, center = Offset(px, py), style = Stroke(sw * 0.65f))
    }
    drawCircle(color = accent, radius = r * 0.22f, center = Offset(cx, cy))
}

private fun DrawScope.drawLaurelBranchCompose(
    anchorX: Float,
    midY: Float,
    halfH: Float,
    isLeft: Boolean,
    accent: Color,
    sw: Float
) {
    val dir = if (isLeft) 1f else -1f
    val stem = Path().apply {
        moveTo(anchorX + dir * halfH * 0.28f, midY + halfH)
        quadraticTo(anchorX - dir * halfH * 0.25f, midY, anchorX + dir * halfH * 0.22f, midY - halfH)
    }
    drawPath(stem, color = accent, style = Stroke(sw, cap = StrokeCap.Round))
    for (i in 0..4) {
        val t = i / 4f
        val ly = (midY + halfH * 0.78f) - t * halfH * 1.56f
        val lx = anchorX + dir * (0.04f - 0.14f * sin(t * PI).toFloat()) * halfH
        drawOval(
            color = accent.copy(alpha = 0.85f),
            topLeft = Offset(lx - halfH * 0.12f, ly - halfH * 0.08f),
            size = Size(halfH * 0.24f, halfH * 0.14f)
        )
    }
}
