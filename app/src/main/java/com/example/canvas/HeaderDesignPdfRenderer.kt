package com.example.canvas

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object HeaderDesignPdfRenderer {

    fun drawRibbon(canvas: Canvas, style: HeaderRibbonStyle, w: Float, h: Float, accent: Int) {
        if (style == HeaderRibbonStyle.NONE) return
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            this.style = Paint.Style.STROKE
            strokeWidth = 1.15f
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(15, Color.red(accent), Color.green(accent), Color.blue(accent))
            this.style = Paint.Style.FILL
        }
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.style = Paint.Style.FILL
        }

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
                canvas.drawPath(leftTail, whiteFill)
                canvas.drawPath(leftTail, stroke)

                val rightTail = Path().apply {
                    moveTo(mainRight - w * 0.05f, tailTop)
                    lineTo(w, tailTop)
                    lineTo(w - tailNotch, (tailTop + tailBot) / 2f)
                    lineTo(w, tailBot)
                    lineTo(mainRight - w * 0.05f, tailBot)
                    close()
                }
                canvas.drawPath(rightTail, whiteFill)
                canvas.drawPath(rightTail, stroke)

                val foldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(56, Color.red(accent), Color.green(accent), Color.blue(accent))
                    this.style = Paint.Style.FILL
                }
                val leftFold = Path().apply {
                    moveTo(mainLeft, mainBot)
                    lineTo(mainLeft + w * 0.05f, mainBot)
                    lineTo(mainLeft + w * 0.05f, tailBot)
                    close()
                }
                canvas.drawPath(leftFold, foldFill)
                canvas.drawPath(leftFold, stroke)

                val rightFold = Path().apply {
                    moveTo(mainRight, mainBot)
                    lineTo(mainRight - w * 0.05f, mainBot)
                    lineTo(mainRight - w * 0.05f, tailBot)
                    close()
                }
                canvas.drawPath(rightFold, foldFill)
                canvas.drawPath(rightFold, stroke)

                val mainRect = Path().apply {
                    moveTo(mainLeft, mainTop)
                    lineTo(mainRight, mainTop)
                    lineTo(mainRight, mainBot)
                    lineTo(mainLeft, mainBot)
                    close()
                }
                canvas.drawPath(mainRect, whiteFill)
                canvas.drawPath(mainRect, stroke)

                val faintLine = Paint(stroke).apply {
                    alpha = 64
                    strokeWidth = 0.6f
                }
                canvas.drawLine(mainLeft + 2f, mainTop + foldDrop * 0.1f, mainRight - 2f, mainTop + foldDrop * 0.1f, faintLine)
            }

            HeaderRibbonStyle.DOUBLE_FRAME -> {
                val padX = w * 0.04f
                val padY = h * 0.06f
                val outer = RectF(padX, padY, w - padX, h - padY)
                canvas.drawRect(outer, fill)
                canvas.drawRect(outer, Paint(stroke).apply { strokeWidth = 1.45f })
                val gap = 3.2f
                canvas.drawRect(
                    RectF(outer.left + gap, outer.top + gap, outer.right - gap, outer.bottom - gap),
                    Paint(stroke).apply { strokeWidth = 0.8f }
                )
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                val r = 1.6f
                canvas.drawCircle(outer.left, outer.top, r, dotPaint)
                canvas.drawCircle(outer.right, outer.top, r, dotPaint)
                canvas.drawCircle(outer.left, outer.bottom, r, dotPaint)
                canvas.drawCircle(outer.right, outer.bottom, r, dotPaint)
            }

            HeaderRibbonStyle.ARCH_CREST -> {
                val padX = w * 0.05f
                val bodyTop = h * 0.20f
                val bodyBot = h * 0.84f
                val archDip = h * 0.16f
                val path = Path().apply {
                    moveTo(padX, bodyTop)
                    quadTo(w / 2f, bodyTop - archDip * 1.25f, w - padX, bodyTop)
                    lineTo(w - padX, bodyBot)
                    quadTo(w / 2f, bodyBot + archDip * 0.95f, padX, bodyBot)
                    close()
                }
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.3f })

                val ip = 3.2f
                val inner = Path().apply {
                    moveTo(padX + ip, bodyTop + ip * 0.8f)
                    quadTo(w / 2f, bodyTop - archDip * 1.05f + ip, w - padX - ip, bodyTop + ip * 0.8f)
                    lineTo(w - padX - ip, bodyBot - ip * 0.8f)
                    quadTo(w / 2f, bodyBot + archDip * 0.75f - ip, padX + ip, bodyBot - ip * 0.8f)
                    close()
                }
                canvas.drawPath(inner, Paint(stroke).apply { strokeWidth = 0.7f; alpha = 170 })
            }

            HeaderRibbonStyle.ROUNDED_PILL -> {
                val padX = w * 0.04f
                val padY = h * 0.10f
                val r = (h - padY * 2f) / 2f
                val rect = RectF(padX, padY, w - padX, h - padY)
                canvas.drawRoundRect(rect, r, r, fill)
                canvas.drawRoundRect(rect, r, r, Paint(stroke).apply { strokeWidth = 1.4f })
                val gap = 3.0f
                val inRect = RectF(rect.left + gap, rect.top + gap, rect.right - gap, rect.bottom - gap)
                canvas.drawRoundRect(inRect, (r - gap).coerceAtLeast(2f), (r - gap).coerceAtLeast(2f), Paint(stroke).apply {
                    strokeWidth = 0.7f
                    alpha = 145
                })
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
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.4f })
                val g = 3.0f
                val inner = Path().apply {
                    moveTo(tip + g, top + g)
                    lineTo(w - tip - g, top + g)
                    lineTo(w - g * 1.6f, midY)
                    lineTo(w - tip - g, bot - g)
                    lineTo(tip + g, bot - g)
                    lineTo(g * 1.6f, midY)
                    close()
                }
                canvas.drawPath(inner, Paint(stroke).apply { strokeWidth = 0.65f; alpha = 145 })
            }

            HeaderRibbonStyle.OCTAGON_PLAQUE -> {
                val cut = minOf(w * 0.08f, h * 0.24f)
                val padX = w * 0.03f; val padY = h * 0.08f
                val l = padX; val r = w - padX; val t = padY; val b = h - padY
                val path = Path().apply {
                    moveTo(l + cut, t); lineTo(r - cut, t)
                    lineTo(r, t + cut); lineTo(r, b - cut)
                    lineTo(r - cut, b); lineTo(l + cut, b)
                    lineTo(l, b - cut); lineTo(l, t + cut)
                    close()
                }
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.45f })
                val g = 3.2f
                val gc = (cut * 0.72f).coerceAtLeast(2f)
                val inner = Path().apply {
                    moveTo(l + g + gc, t + g); lineTo(r - g - gc, t + g)
                    lineTo(r - g, t + g + gc); lineTo(r - g, b - g - gc)
                    lineTo(r - g - gc, b - g); lineTo(l + g + gc, b - g)
                    lineTo(l + g, b - g - gc); lineTo(l + g, t + g + gc)
                    close()
                }
                canvas.drawPath(inner, Paint(stroke).apply { strokeWidth = 0.7f; alpha = 155 })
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
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.5f })
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawCircle(tip * 0.52f, mid, 2.0f, dotP)
                canvas.drawCircle(w - tip * 0.52f, mid, 2.0f, dotP)
            }

            HeaderRibbonStyle.CLOUD_BANNER -> {
                val l = w * 0.04f; val r = w - w * 0.04f
                val t = h * 0.14f; val b = h * 0.86f
                val rad = (h * 0.16f).coerceAtLeast(4f)
                val path = Path().apply {
                    moveTo(l + rad, t)
                    quadTo(w * 0.28f, t - rad * 0.85f, w * 0.5f, t - rad * 0.35f)
                    quadTo(w * 0.72f, t - rad * 0.85f, r - rad, t)
                    quadTo(r + rad * 0.35f, (t + b) / 2f, r - rad, b)
                    quadTo(w * 0.72f, b + rad * 0.75f, w * 0.5f, b + rad * 0.25f)
                    quadTo(w * 0.28f, b + rad * 0.75f, l + rad, b)
                    quadTo(l - rad * 0.35f, (t + b) / 2f, l + rad, t)
                    close()
                }
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.35f })
            }

            HeaderRibbonStyle.BRACKET_FRAME -> {
                val l = w * 0.03f; val r = w - w * 0.03f
                val t = h * 0.09f; val b = h * 0.91f
                val arm = minOf(w * 0.10f, h * 0.36f)
                val bp = Paint(stroke).apply { strokeWidth = 2.2f; strokeCap = Paint.Cap.ROUND }
                canvas.drawLine(l, t, l, b, bp)
                canvas.drawLine(l, t, l + arm, t, bp)
                canvas.drawLine(l, b, l + arm, b, bp)
                canvas.drawLine(r, t, r, b, bp)
                canvas.drawLine(r, t, r - arm, t, bp)
                canvas.drawLine(r, b, r - arm, b, bp)
                val sub = Paint(stroke).apply { strokeWidth = 0.65f; alpha = 90 }
                canvas.drawLine(l + arm * 0.7f, t + 3f, r - arm * 0.7f, t + 3f, sub)
                canvas.drawLine(l + arm * 0.7f, b - 3f, r - arm * 0.7f, b - 3f, sub)
            }

            HeaderRibbonStyle.SHIELD_CREST -> {
                val l = w * 0.05f; val r = w - w * 0.05f
                val t = h * 0.08f; val shoulder = h * 0.64f; val tipY = h * 0.94f
                val path = Path().apply {
                    moveTo(l, t); lineTo(r, t); lineTo(r, shoulder)
                    quadTo(w * 0.78f, tipY - h * 0.06f, w / 2f, tipY)
                    quadTo(w * 0.22f, tipY - h * 0.06f, l, shoulder)
                    close()
                }
                canvas.drawPath(path, fill)
                canvas.drawPath(path, Paint(stroke).apply { strokeWidth = 1.45f })
                val g = 3.2f
                val inner = Path().apply {
                    moveTo(l + g, t + g); lineTo(r - g, t + g); lineTo(r - g, shoulder - g * 0.4f)
                    quadTo(w * 0.76f, tipY - h * 0.09f - g, w / 2f, tipY - g * 1.4f)
                    quadTo(w * 0.24f, tipY - h * 0.09f - g, l + g, shoulder - g * 0.4f)
                    close()
                }
                canvas.drawPath(inner, Paint(stroke).apply { strokeWidth = 0.7f; alpha = 145 })
            }
        }
    }

    fun drawDivider(canvas: Canvas, style: HeaderDividerStyle, startX: Float, endX: Float, y: Float, accent: Int) {
        if (style == HeaderDividerStyle.NONE) return
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            this.style = Paint.Style.STROKE
            strokeWidth = 1.15f
        }
        when (style) {
            HeaderDividerStyle.NONE -> Unit
            HeaderDividerStyle.SINGLE_LINE -> {
                canvas.drawLine(startX, y, endX, y, Paint(stroke).apply { strokeWidth = 1.3f })
            }
            HeaderDividerStyle.DOUBLE_LINE -> {
                canvas.drawLine(startX, y, endX, y, stroke)
                canvas.drawLine(startX, y + 2.6f, endX, y + 2.6f, stroke)
            }
            HeaderDividerStyle.DASHED -> {
                canvas.drawLine(
                    startX, y, endX, y,
                    Paint(stroke).apply {
                        strokeWidth = 1.35f
                        pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                    }
                )
            }
            HeaderDividerStyle.ORNATE_DIAMOND -> {
                val cx = (startX + endX) / 2f
                val r = 5.0f
                val gap = r * 2.2f
                canvas.drawLine(startX, y, cx - gap, y, stroke)
                canvas.drawLine(cx + gap, y, endX, y, stroke)
                val sub = Paint(stroke).apply { strokeWidth = 0.65f; alpha = 145 }
                canvas.drawLine(startX + 12f, y + 2.4f, cx - gap, y + 2.4f, sub)
                canvas.drawLine(cx + gap, y + 2.4f, endX - 12f, y + 2.4f, sub)
                drawDiamond(canvas, cx, y, r, accent, filled = true)
                drawDiamond(canvas, cx - r * 2.0f, y, r * 0.5f, accent, filled = false)
                drawDiamond(canvas, cx + r * 2.0f, y, r * 0.5f, accent, filled = false)
            }
            HeaderDividerStyle.WAVE -> {
                val path = Path()
                val amp = 2.1f
                val waveLen = 18f
                val total = (endX - startX).coerceAtLeast(1f)
                val steps = (total / (waveLen / 4f)).toInt().coerceAtLeast(8)
                path.moveTo(startX, y)
                for (i in 1..steps) {
                    val x = startX + total * (i.toFloat() / steps)
                    val py = y + sin(i * (PI / 2.0)).toFloat() * amp
                    path.lineTo(x, py)
                }
                canvas.drawPath(path, Paint(stroke).apply { strokeCap = Paint.Cap.ROUND })
            }
            HeaderDividerStyle.DOUBLE_DOTS -> {
                val gap = 3.0f
                canvas.drawLine(startX, y, endX, y, stroke)
                canvas.drawLine(
                    startX, y + gap, endX, y + gap,
                    Paint(stroke).apply {
                        strokeWidth = 1.25f
                        pathEffect = DashPathEffect(floatArrayOf(2f, 4.2f), 0f)
                    }
                )
            }
            HeaderDividerStyle.TRIPLE_LINE -> {
                val g = 2.4f
                canvas.drawLine(startX, y - g * 0.5f, endX, y - g * 0.5f, Paint(stroke).apply { strokeWidth = 0.75f })
                canvas.drawLine(startX, y + g * 0.5f, endX, y + g * 0.5f, Paint(stroke).apply { strokeWidth = 1.5f })
                canvas.drawLine(startX, y + g * 1.5f, endX, y + g * 1.5f, Paint(stroke).apply { strokeWidth = 0.75f })
            }
            HeaderDividerStyle.STAR_CENTER -> {
                val cx = (startX + endX) / 2f
                val r = 5.2f
                val gap = r * 2.1f
                canvas.drawLine(startX, y, cx - gap, y, Paint(stroke).apply { strokeWidth = 1.2f })
                canvas.drawLine(cx + gap, y, endX, y, Paint(stroke).apply { strokeWidth = 1.2f })
                drawStar(canvas, cx, y, r, accent)
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawCircle(cx - gap * 0.68f, y, r * 0.25f, dotP)
                canvas.drawCircle(cx + gap * 0.68f, y, r * 0.25f, dotP)
            }
        }
    }

    fun drawOrnament(
        canvas: Canvas,
        ornament: HeaderOrnament,
        pageWidth: Float,
        inset: Float,
        headerTop: Float,
        headerHeight: Float,
        accent: Int
    ) {
        if (ornament == HeaderOrnament.NONE) return
        val leftX = inset + 14f
        val rightX = pageWidth - inset - 14f
        val topY = headerTop + 4f
        val botY = headerTop + headerHeight - 4f
        val midY = headerTop + headerHeight * 0.48f
        val r = 6.2f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
            strokeCap = Paint.Cap.ROUND
        }

        when (ornament) {
            HeaderOrnament.NONE -> Unit

            HeaderOrnament.STARS -> {
                drawStar(canvas, leftX + r, topY + r * 0.5f, r, accent)
                drawStar(canvas, rightX - r, topY + r * 0.5f, r, accent)
                val soft = Color.argb(180, Color.red(accent), Color.green(accent), Color.blue(accent))
                drawStar(canvas, pageWidth * 0.30f, topY + r * 0.25f, r * 0.65f, soft)
                drawStar(canvas, pageWidth * 0.70f, topY + r * 0.25f, r * 0.65f, soft)
            }

            HeaderOrnament.CRESCENT_STAR -> {
                drawCrescentStar(canvas, leftX + r * 1.1f, topY + r * 1.1f, r * 1.15f, accent, flip = false)
                drawCrescentStar(canvas, rightX - r * 1.1f, topY + r * 1.1f, r * 1.15f, accent, flip = true)
            }

            HeaderOrnament.ROSETTE -> {
                drawRosette(canvas, leftX + r, topY + r * 0.7f, r * 1.1f, accent)
                drawRosette(canvas, rightX - r, topY + r * 0.7f, r * 1.1f, accent)
                val soft = Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent))
                drawRosette(canvas, leftX + r, botY - r * 0.4f, r * 0.85f, soft)
                drawRosette(canvas, rightX - r, botY - r * 0.4f, r * 0.85f, soft)
            }

            HeaderOrnament.DIAMONDS -> {
                val soft = Color.argb(165, Color.red(accent), Color.green(accent), Color.blue(accent))
                listOf(leftX + r, rightX - r).forEach { cx ->
                    drawDiamond(canvas, cx, midY - r * 1.5f, r * 0.55f, soft, filled = false)
                    drawDiamond(canvas, cx, midY, r * 0.9f, accent, filled = true)
                    drawDiamond(canvas, cx, midY + r * 1.5f, r * 0.55f, soft, filled = false)
                }
            }

            HeaderOrnament.LAUREL_CREST -> {
                drawLaurelBranch(canvas, leftX + r * 0.3f, midY, r * 2.8f, isLeft = true, accent = accent)
                drawLaurelBranch(canvas, rightX - r * 0.3f, midY, r * 2.8f, isLeft = false, accent = accent)
            }

            HeaderOrnament.CROWN -> {
                val cx = pageWidth / 2f
                val crownY = headerTop + 1.5f
                val cw = 26f
                val ch = 10f
                val p = Path().apply {
                    moveTo(cx - cw / 2f, crownY + ch)
                    lineTo(cx - cw * 0.42f, crownY + ch * 0.25f)
                    lineTo(cx - cw * 0.18f, crownY + ch * 0.62f)
                    lineTo(cx, crownY)
                    lineTo(cx + cw * 0.18f, crownY + ch * 0.62f)
                    lineTo(cx + cw * 0.42f, crownY + ch * 0.25f)
                    lineTo(cx + cw / 2f, crownY + ch)
                    close()
                }
                val crownFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))
                }
                canvas.drawPath(p, crownFill)
                canvas.drawPath(p, stroke)
                canvas.drawCircle(cx, crownY - 1.2f, 1.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                val soft = Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent))
                drawStar(canvas, leftX + r, topY + r * 0.6f, r * 0.72f, soft)
                drawStar(canvas, rightX - r, topY + r * 0.6f, r * 0.72f, soft)
            }

            HeaderOrnament.CORNER_FLOURISH -> {
                val arm = 16f
                val cornerPaint = Paint(stroke).apply { strokeWidth = 1.25f }
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawLine(leftX, topY, leftX + arm, topY, cornerPaint)
                canvas.drawLine(leftX, topY, leftX, topY + arm * 0.8f, cornerPaint)
                canvas.drawCircle(leftX + 3.5f, topY + 3.5f, 2f, dot)

                canvas.drawLine(rightX, topY, rightX - arm, topY, cornerPaint)
                canvas.drawLine(rightX, topY, rightX, topY + arm * 0.8f, cornerPaint)
                canvas.drawCircle(rightX - 3.5f, topY + 3.5f, 2f, dot)

                canvas.drawLine(leftX, botY, leftX + arm, botY, cornerPaint)
                canvas.drawLine(leftX, botY, leftX, botY - arm * 0.8f, cornerPaint)
                canvas.drawLine(rightX, botY, rightX - arm, botY, cornerPaint)
                canvas.drawLine(rightX, botY, rightX, botY - arm * 0.8f, cornerPaint)
            }

            HeaderOrnament.FEATHER_QUILL -> {
                val qh = 18f
                val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(56, Color.red(accent), Color.green(accent), Color.blue(accent))
                }
                listOf(leftX + r * 0.6f to 1f, rightX - r * 0.6f to -1f).forEach { (ax, dir) ->
                    val quill = Path().apply {
                        moveTo(ax, midY + qh * 0.6f)
                        quadTo(ax + dir * 10f, midY, ax + dir * 2f, midY - qh * 0.7f)
                        quadTo(ax - dir * 5f, midY - qh * 0.1f, ax, midY + qh * 0.6f)
                        close()
                    }
                    canvas.drawPath(quill, fillP)
                    canvas.drawPath(quill, stroke)
                    canvas.drawLine(ax, midY + qh * 0.7f, ax + dir * 2f, midY - qh * 0.65f, Paint(stroke).apply { strokeWidth = 0.85f })
                }
            }

            HeaderOrnament.BOOK_ICON -> {
                val bw = 14f; val bh = 9f
                val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))
                }
                val sP = Paint(stroke).apply { strokeWidth = 0.9f }
                listOf(leftX + bw * 0.5f, rightX - bw * 0.5f).forEach { cx ->
                    val cy = topY + bh * 0.75f
                    val lp = Path().apply {
                        moveTo(cx, cy + bh * 0.35f)
                        quadTo(cx - bw * 0.3f, cy + bh * 0.15f, cx - bw * 0.55f, cy + bh * 0.32f)
                        lineTo(cx - bw * 0.55f, cy - bh * 0.45f)
                        quadTo(cx - bw * 0.3f, cy - bh * 0.60f, cx, cy - bh * 0.35f)
                        close()
                    }
                    val rp = Path().apply {
                        moveTo(cx, cy + bh * 0.35f)
                        quadTo(cx + bw * 0.3f, cy + bh * 0.15f, cx + bw * 0.55f, cy + bh * 0.32f)
                        lineTo(cx + bw * 0.55f, cy - bh * 0.45f)
                        quadTo(cx + bw * 0.3f, cy - bh * 0.60f, cx, cy - bh * 0.35f)
                        close()
                    }
                    canvas.drawPath(lp, fillP)
                    canvas.drawPath(rp, fillP)
                    canvas.drawPath(lp, sP)
                    canvas.drawPath(rp, sP)
                }
            }

            HeaderOrnament.FLORAL_ARCH -> {
                val cx = pageWidth / 2f
                val arcW = pageWidth * 0.34f
                val archTop = headerTop + 1.5f
                val arch = Path().apply {
                    moveTo(cx - arcW / 2f, archTop + 7f)
                    quadTo(cx, archTop - 4f, cx + arcW / 2f, archTop + 7f)
                }
                canvas.drawPath(arch, Paint(stroke).apply { alpha = 190 })
                drawRosette(canvas, cx, archTop + 2f, r * 0.65f, accent)
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawCircle(cx - arcW / 2f, archTop + 7f, 2f, dotP)
                canvas.drawCircle(cx + arcW / 2f, archTop + 7f, 2f, dotP)
            }

            HeaderOrnament.TRIPLE_DOTS -> {
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                listOf(leftX + r, rightX - r).forEach { cx ->
                    drawDiamond(canvas, cx, topY + r * 0.6f, r * 0.55f, accent, filled = true)
                    canvas.drawCircle(cx, midY, 2.1f, dotP)
                    drawDiamond(canvas, cx, botY - r * 0.6f, r * 0.55f, accent, filled = true)
                }
            }

            HeaderOrnament.SPARKLES -> {
                val spP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                fun drawSparkle(sx: Float, sy: Float, sr: Float) {
                    val p = Path().apply {
                        moveTo(sx, sy - sr)
                        quadTo(sx, sy, sx + sr, sy)
                        quadTo(sx, sy, sx, sy + sr)
                        quadTo(sx, sy, sx - sr, sy)
                        quadTo(sx, sy, sx, sy - sr)
                        close()
                    }
                    canvas.drawPath(p, spP)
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

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, filled: Boolean) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        canvas.drawPath(p, paint)
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val pts = 8
        val inner = r * 0.44f
        val p = Path()
        for (i in 0 until pts * 2) {
            val angle = -PI / 2.0 + i * (PI / pts)
            val rad = if (i % 2 == 0) r else inner
            val x = cx + cos(angle).toFloat() * rad
            val y = cy + sin(angle).toFloat() * rad
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawCrescentStar(canvas: Canvas, cx: Float, cy: Float, r: Float, accent: Int, flip: Boolean) {
        val dir = if (flip) -1f else 1f
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        canvas.drawCircle(cx + dir * r * 0.34f, cy - r * 0.08f, r * 0.80f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        drawStar(canvas, cx + dir * r * 0.56f, cy - r * 0.08f, r * 0.38f, accent)
    }

    private fun drawRosette(canvas: Canvas, cx: Float, cy: Float, r: Float, accent: Int) {
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        for (i in 0 until 6) {
            val a = i * (2.0 * PI / 6)
            val px = cx + cos(a).toFloat() * r * 0.48f
            val py = cy + sin(a).toFloat() * r * 0.48f
            canvas.drawCircle(px, py, r * 0.36f, fillP)
            canvas.drawCircle(px, py, r * 0.36f, strokeP)
        }
        canvas.drawCircle(cx, cy, r * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
    }

    private fun drawLaurelBranch(canvas: Canvas, anchorX: Float, midY: Float, halfH: Float, isLeft: Boolean, accent: Int) {
        val dir = if (isLeft) 1f else -1f
        val stemP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
            strokeCap = Paint.Cap.ROUND
        }
        val stem = Path().apply {
            moveTo(anchorX + dir * halfH * 0.28f, midY + halfH)
            quadTo(anchorX - dir * halfH * 0.25f, midY, anchorX + dir * halfH * 0.22f, midY - halfH)
        }
        canvas.drawPath(stem, stemP)
        val leafP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        for (i in 0..4) {
            val t = i / 4f
            val ly = (midY + halfH * 0.78f) - t * halfH * 1.56f
            val lx = anchorX + dir * (0.04f - 0.14f * sin(t * PI).toFloat()) * halfH
            canvas.drawOval(RectF(lx - halfH * 0.12f, ly - halfH * 0.08f, lx + halfH * 0.12f, ly + halfH * 0.06f), leafP)
        }
    }
}
