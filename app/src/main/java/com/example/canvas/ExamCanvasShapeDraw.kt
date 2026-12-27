package com.example.canvas

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun degToRad(deg: Float): Double = deg * PI / 180.0

/**
 * Shared bounding box dimensions (in A4 points) for vector angles and shapes
 * so Compose layout and PDF export match identically.
 */
object VectorGeometryMetrics {
    fun angleBoxSizePt(item: ExamItem): Pair<Float, Float> {
        val rayPt = (item.shapeLengthFraction.coerceIn(0.06f, 0.70f) * OfficialHeaderMetrics.A4_W)
        val side = (rayPt * 2.15f).coerceIn(58f, 440f)
        return side to side
    }

    data class ShapeDirectionalPadding(
        val leftPt: Float,
        val topPt: Float,
        val rightPt: Float,
        val bottomPt: Float
    )

    fun shapePaddingPt(item: ExamItem): ShapeDirectionalPadding {
        if (!item.showAngleLabel) return ShapeDirectionalPadding(0f, 0f, 0f, 0f)
        val topTxt = item.labelTop.trim()
        val botTxt = item.labelBottom.trim()
        val leftTxt = item.labelLeft.trim()
        val rightTxt = item.labelRight.trim()
        val centerTxt = item.text.trim()

        val labelPt = item.sizeSp.coerceIn(8f, 34f) * 0.78f
        val lineH = (labelPt * 1.45f).coerceAtLeast(18f)

        val topPt = if (topTxt.isNotEmpty()) lineH else 0f
        val bottomPt = if (botTxt.isNotEmpty() || (centerTxt.isNotEmpty() && isOpenShape(item.shapeKind))) {
            lineH
        } else 0f
        val leftPt = if (leftTxt.isNotEmpty()) (leftTxt.length * labelPt * 0.56f + 12f).coerceIn(24f, 96f) else 0f
        val rightPt = if (rightTxt.isNotEmpty()) (rightTxt.length * labelPt * 0.56f + 12f).coerceIn(24f, 96f) else 0f
        return ShapeDirectionalPadding(leftPt, topPt, rightPt, bottomPt)
    }

    fun shapeBoxSizePt(item: ExamItem): Pair<Float, Float> {
        val w = (item.shapeLengthFraction.coerceIn(0.06f, 0.90f) * OfficialHeaderMetrics.A4_W)
        val h = when (item.shapeKind) {
            ExamShapeKind.LINE, ExamShapeKind.RAY -> (w * 0.42f).coerceAtLeast(36f)
            ExamShapeKind.PARALLEL_LINES -> (w * 0.56f).coerceAtLeast(48f)
            ExamShapeKind.PERPENDICULAR_LINES, ExamShapeKind.INTERSECTING_LINES -> (w * 0.76f).coerceAtLeast(56f)
            ExamShapeKind.TRIANGLE -> (w * 0.86f).coerceAtLeast(56f)
            ExamShapeKind.SQUARE -> w.coerceAtLeast(48f)
            ExamShapeKind.RECTANGLE -> (w * 0.64f).coerceAtLeast(46f)
            ExamShapeKind.CIRCLE -> w.coerceAtLeast(48f)
        }
        val pad = shapePaddingPt(item)
        val bound = maxOf(w, h) * 1.12f
        val (baseW, baseH) = when (item.shapeKind) {
            ExamShapeKind.CIRCLE,
            ExamShapeKind.SQUARE,
            ExamShapeKind.TRIANGLE,
            ExamShapeKind.PERPENDICULAR_LINES,
            ExamShapeKind.INTERSECTING_LINES -> bound to bound
            else -> if (abs(item.shapeRotationDeg % 180f) < 8f || abs((item.shapeRotationDeg % 180f) - 180f) < 8f) {
                (w * 1.1f) to (h * 1.15f)
            } else {
                bound to bound
            }
        }
        return (baseW + pad.leftPt + pad.rightPt) to (baseH + pad.topPt + pad.bottomPt)
    }

    fun isOpenShape(kind: ExamShapeKind): Boolean = when (kind) {
        ExamShapeKind.LINE,
        ExamShapeKind.RAY,
        ExamShapeKind.PARALLEL_LINES,
        ExamShapeKind.PERPENDICULAR_LINES,
        ExamShapeKind.INTERSECTING_LINES -> true
        ExamShapeKind.TRIANGLE,
        ExamShapeKind.SQUARE,
        ExamShapeKind.RECTANGLE,
        ExamShapeKind.CIRCLE -> false
    }

    /**
     * Returns the exact label to display on an angle.
     * Intentionally returns empty string when blank so teachers can create
     * angles without any number printed on them.
     */
    fun resolveAngleLabel(item: ExamItem): String = item.text.trim()
}

@Composable
fun VectorAngleContent(
    item: ExamItem,
    scale: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val (boxWpt, boxHpt) = remember(item.shapeLengthFraction) { VectorGeometryMetrics.angleBoxSizePt(item) }
    val typeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    Canvas(modifier = modifier.size((boxWpt * scale).dp, (boxHpt * scale).dp)) {
        val pxPerPt = (scale * density.density).coerceAtLeast(0.4f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rayLen = (item.shapeLengthFraction.coerceIn(0.06f, 0.70f) * OfficialHeaderMetrics.A4_W) * pxPerPt
        val maxRay = min(size.width, size.height) * 0.45f
        val rLen = rayLen.coerceAtMost(maxRay)
        val strokeW = (item.shapeStrokePt.coerceIn(0.8f, 5.0f) * pxPerPt).coerceAtLeast(1.1f)

        val baseAngleDeg = item.shapeRotationDeg
        val sweepDeg = item.angleDegrees.coerceIn(5f, 355f)
        val rad1 = degToRad(baseAngleDeg)
        val rad2 = degToRad(baseAngleDeg - sweepDeg)

        val p1 = Offset(cx + (cos(rad1) * rLen).toFloat(), cy + (sin(rad1) * rLen).toFloat())
        val p2 = Offset(cx + (cos(rad2) * rLen).toFloat(), cy + (sin(rad2) * rLen).toFloat())

        if (item.showAngleArc) {
            val arcRadius = (rLen * 0.30f).coerceIn(10f * pxPerPt, 44f * pxPerPt)
            if (sweepDeg in 88f..92f) {
                val u1 = Offset(cos(rad1).toFloat(), sin(rad1).toFloat())
                val u2 = Offset(cos(rad2).toFloat(), sin(rad2).toFloat())
                val sq = arcRadius * 0.68f
                val corner1 = Offset(cx + u1.x * sq, cy + u1.y * sq)
                val cornerMid = Offset(cx + (u1.x + u2.x) * sq, cy + (u1.y + u2.y) * sq)
                val corner2 = Offset(cx + u2.x * sq, cy + u2.y * sq)
                val sqPath = Path().apply {
                    moveTo(corner1.x, corner1.y)
                    lineTo(cornerMid.x, cornerMid.y)
                    lineTo(corner2.x, corner2.y)
                }
                drawPath(sqPath, color = color, style = Stroke(width = strokeW * 0.8f, cap = StrokeCap.Round))
            } else {
                val sectorPath = Path().apply {
                    moveTo(cx, cy)
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(
                            left = cx - arcRadius,
                            top = cy - arcRadius,
                            right = cx + arcRadius,
                            bottom = cy + arcRadius
                        ),
                        startAngleDegrees = baseAngleDeg,
                        sweepAngleDegrees = -sweepDeg,
                        forceMoveTo = false
                    )
                    close()
                }
                drawPath(sectorPath, color = color.copy(alpha = 0.08f))
                drawArc(
                    color = color,
                    startAngle = baseAngleDeg,
                    sweepAngle = -sweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - arcRadius, cy - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = strokeW * 0.8f, cap = StrokeCap.Round)
                )
            }
        }

        drawLine(color, Offset(cx, cy), p1, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy), p2, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawArrowHeadCompose(p1, baseAngleDeg, strokeW, color)
        drawArrowHeadCompose(p2, baseAngleDeg - sweepDeg, strokeW, color)
        drawCircle(color = color, radius = (strokeW * 1.45f).coerceAtLeast(2.2f), center = Offset(cx, cy))

        val label = VectorGeometryMetrics.resolveAngleLabel(item)
        if (item.showAngleLabel && label.isNotEmpty()) {
            val bisectorRad = degToRad(baseAngleDeg - sweepDeg / 2f)
            val labelDist = (rLen * 0.56f).coerceIn(22f * pxPerPt, maxRay * 0.78f)
            val lx = cx + (cos(bisectorRad) * labelDist).toFloat()
            val ly = cy + (sin(bisectorRad) * labelDist).toFloat()

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color.toArgb()
                textSize = (item.sizeSp.coerceIn(10f, 34f) * 0.78f * pxPerPt).coerceAtLeast(8f)
                textAlign = Paint.Align.CENTER
                this.typeface = Typeface.create(typeface, if (item.bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val fm = paint.fontMetrics
            val baseline = ly - (fm.ascent + fm.descent) / 2f
            drawContext.canvas.nativeCanvas.drawText(label, lx, baseline, paint)
        }
    }
}

@Composable
fun VectorShapeContent(
    item: ExamItem,
    scale: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val padPt = remember(
        item.shapeKind,
        item.text,
        item.labelTop,
        item.labelBottom,
        item.labelLeft,
        item.labelRight,
        item.showAngleLabel,
        item.sizeSp
    ) {
        VectorGeometryMetrics.shapePaddingPt(item)
    }
    val (boxWpt, boxHpt) = remember(
        item.shapeKind,
        item.shapeLengthFraction,
        item.shapeRotationDeg,
        item.text,
        item.labelTop,
        item.labelBottom,
        item.labelLeft,
        item.labelRight,
        item.showAngleLabel,
        item.sizeSp
    ) {
        VectorGeometryMetrics.shapeBoxSizePt(item)
    }
    val typeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    Canvas(modifier = modifier.size((boxWpt * scale).dp, (boxHpt * scale).dp)) {
        val pxPerPt = (scale * density.density).coerceAtLeast(0.4f)
        val strokeW = (item.shapeStrokePt.coerceIn(0.8f, 5.0f) * pxPerPt).coerceAtLeast(1.1f)
        val lenPx = (item.shapeLengthFraction.coerceIn(0.06f, 0.90f) * OfficialHeaderMetrics.A4_W) * pxPerPt

        val leftPx = padPt.leftPt * pxPerPt
        val topPx = padPt.topPt * pxPerPt
        val rightPx = padPt.rightPt * pxPerPt
        val bottomPx = padPt.bottomPt * pxPerPt
        val shapeAreaW = (size.width - leftPx - rightPx).coerceAtLeast(24f)
        val shapeAreaH = (size.height - topPx - bottomPx).coerceAtLeast(24f)

        val maxSpan = min(shapeAreaW, shapeAreaH) * 0.90f
        val drawSpan = lenPx.coerceAtMost(
            if (item.shapeKind == ExamShapeKind.LINE || item.shapeKind == ExamShapeKind.RAY) shapeAreaW * 0.90f else maxSpan
        )

        val centerX = leftPx + shapeAreaW / 2f
        val centerY = topPx + shapeAreaH / 2f
        drawContext.canvas.nativeCanvas.save()
        drawContext.canvas.nativeCanvas.translate(centerX, centerY)
        drawContext.canvas.nativeCanvas.rotate(item.shapeRotationDeg)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        drawShapeOnAndroidCanvas(drawContext.canvas.nativeCanvas, item.shapeKind, drawSpan, paint)
        drawContext.canvas.nativeCanvas.restore()

        if (item.showAngleLabel) {
            drawDirectionalShapeLabels(
                canvas = drawContext.canvas.nativeCanvas,
                item = item,
                leftPx = leftPx,
                topPx = topPx,
                shapeAreaW = shapeAreaW,
                shapeAreaH = shapeAreaH,
                drawSpan = drawSpan,
                totalW = size.width,
                totalH = size.height,
                pxPerPt = pxPerPt,
                colorArgb = color.toArgb(),
                typeface = Typeface.create(typeface, if (item.bold) Typeface.BOLD else Typeface.NORMAL)
            )
        }
    }
}

private fun DrawScope.drawArrowHeadCompose(tip: Offset, angleDeg: Float, strokeW: Float, color: Color) {
    val headLen = (strokeW * 4.4f).coerceIn(7f, 16f)
    val rad = degToRad(angleDeg)
    val wing1 = rad + PI * 0.82
    val wing2 = rad - PI * 0.82
    val p1 = Offset(tip.x + (cos(wing1) * headLen).toFloat(), tip.y + (sin(wing1) * headLen).toFloat())
    val p2 = Offset(tip.x + (cos(wing2) * headLen).toFloat(), tip.y + (sin(wing2) * headLen).toFloat())
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(tip.x, tip.y)
        lineTo(p2.x, p2.y)
    }
    drawPath(path, color = color, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun drawArrowHeadAndroid(canvas: android.graphics.Canvas, tipX: Float, tipY: Float, angleDeg: Float, strokeW: Float, paint: Paint) {
    val headLen = (strokeW * 4.4f).coerceIn(5.5f, 14f)
    val rad = degToRad(angleDeg)
    val w1 = rad + PI * 0.82
    val w2 = rad - PI * 0.82
    val p1x = tipX + (cos(w1) * headLen).toFloat()
    val p1y = tipY + (sin(w1) * headLen).toFloat()
    val p2x = tipX + (cos(w2) * headLen).toFloat()
    val p2y = tipY + (sin(w2) * headLen).toFloat()
    val path = android.graphics.Path().apply {
        moveTo(p1x, p1y)
        lineTo(tipX, tipY)
        lineTo(p2x, p2y)
    }
    canvas.drawPath(path, paint)
}

fun drawShapeOnAndroidCanvas(
    canvas: android.graphics.Canvas,
    kind: ExamShapeKind,
    span: Float,
    paint: Paint
) {
    val half = span / 2f
    val sw = paint.strokeWidth
    when (kind) {
        ExamShapeKind.LINE -> {
            canvas.drawLine(-half, 0f, half, 0f, paint)
            drawArrowHeadAndroid(canvas, -half, 0f, 180f, sw, paint)
            drawArrowHeadAndroid(canvas, half, 0f, 0f, sw, paint)
        }

        ExamShapeKind.RAY -> {
            val fillPaint = Paint(paint).apply { style = Paint.Style.FILL }
            canvas.drawCircle(-half, 0f, (sw * 1.6f).coerceAtLeast(2.2f), fillPaint)
            canvas.drawLine(-half, 0f, half, 0f, paint)
            drawArrowHeadAndroid(canvas, half, 0f, 0f, sw, paint)
        }

        ExamShapeKind.PARALLEL_LINES -> {
            val gap = (span * 0.22f).coerceIn(10f, 44f)
            canvas.drawLine(-half, -gap, half, -gap, paint)
            canvas.drawLine(-half, gap, half, gap, paint)
            drawArrowHeadAndroid(canvas, -half, -gap, 180f, sw, paint)
            drawArrowHeadAndroid(canvas, half, -gap, 0f, sw, paint)
            drawArrowHeadAndroid(canvas, -half, gap, 180f, sw, paint)
            drawArrowHeadAndroid(canvas, half, gap, 0f, sw, paint)
            drawArrowHeadAndroid(canvas, 3f, -gap, 0f, sw * 0.85f, paint)
            drawArrowHeadAndroid(canvas, 3f, gap, 0f, sw * 0.85f, paint)
        }

        ExamShapeKind.PERPENDICULAR_LINES -> {
            val arm = half * 0.90f
            canvas.drawLine(-arm, 0f, arm, 0f, paint)
            canvas.drawLine(0f, -arm, 0f, arm, paint)
            drawArrowHeadAndroid(canvas, -arm, 0f, 180f, sw, paint)
            drawArrowHeadAndroid(canvas, arm, 0f, 0f, sw, paint)
            drawArrowHeadAndroid(canvas, 0f, -arm, -90f, sw, paint)
            drawArrowHeadAndroid(canvas, 0f, arm, 90f, sw, paint)
            val sq = (arm * 0.22f).coerceIn(6f, 18f)
            val sqPath = android.graphics.Path().apply {
                moveTo(sq, 0f)
                lineTo(sq, -sq)
                lineTo(0f, -sq)
            }
            val sqPaint = Paint(paint).apply { strokeWidth = sw * 0.78f }
            canvas.drawPath(sqPath, sqPaint)
        }

        ExamShapeKind.INTERSECTING_LINES -> {
            val d = half * 0.82f
            canvas.drawLine(-d, -d * 0.72f, d, d * 0.72f, paint)
            canvas.drawLine(-d, d * 0.72f, d, -d * 0.72f, paint)
            drawArrowHeadAndroid(canvas, -d, -d * 0.72f, -144f, sw, paint)
            drawArrowHeadAndroid(canvas, d, d * 0.72f, 36f, sw, paint)
            drawArrowHeadAndroid(canvas, -d, d * 0.72f, 144f, sw, paint)
            drawArrowHeadAndroid(canvas, d, -d * 0.72f, -36f, sw, paint)
        }

        ExamShapeKind.TRIANGLE -> {
            val triH = span * 0.78f
            val path = android.graphics.Path().apply {
                moveTo(0f, -triH / 2f)
                lineTo(half * 0.90f, triH / 2f)
                lineTo(-half * 0.90f, triH / 2f)
                close()
            }
            canvas.drawPath(path, paint)
        }

        ExamShapeKind.SQUARE -> {
            val s = span * 0.78f
            canvas.drawRect(-s / 2f, -s / 2f, s / 2f, s / 2f, paint)
        }

        ExamShapeKind.RECTANGLE -> {
            val rh = span * 0.56f
            canvas.drawRect(-half * 0.92f, -rh / 2f, half * 0.92f, rh / 2f, paint)
        }

        ExamShapeKind.CIRCLE -> {
            val radius = half * 0.86f
            canvas.drawCircle(0f, 0f, radius, paint)
            val fillPaint = Paint(paint).apply { style = Paint.Style.FILL }
            canvas.drawCircle(0f, 0f, (sw * 1.15f).coerceAtLeast(1.8f), fillPaint)
        }
    }
}

fun drawPdfAngleItem(
    canvas: android.graphics.Canvas,
    item: ExamItem,
    x: Float,
    y: Float,
    color: Int,
    typeface: Typeface
) {
    val (boxW, boxH) = VectorGeometryMetrics.angleBoxSizePt(item)
    val cx = x + boxW / 2f
    val cy = y + boxH / 2f
    val rayLen = (item.shapeLengthFraction.coerceIn(0.06f, 0.70f) * OfficialHeaderMetrics.A4_W)
        .coerceAtMost(min(boxW, boxH) * 0.45f)
    val sw = item.shapeStrokePt.coerceIn(0.8f, 5.0f)

    val baseAngleDeg = item.shapeRotationDeg
    val sweepDeg = item.angleDegrees.coerceIn(5f, 355f)
    val rad1 = degToRad(baseAngleDeg)
    val rad2 = degToRad(baseAngleDeg - sweepDeg)

    val p1x = cx + (cos(rad1) * rayLen).toFloat()
    val p1y = cy + (sin(rad1) * rayLen).toFloat()
    val p2x = cx + (cos(rad2) * rayLen).toFloat()
    val p2y = cy + (sin(rad2) * rayLen).toFloat()

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = sw
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    if (item.showAngleArc) {
        val arcR = (rayLen * 0.30f).coerceIn(10f, 44f)
        if (sweepDeg in 88f..92f) {
            val u1x = cos(rad1).toFloat()
            val u1y = sin(rad1).toFloat()
            val u2x = cos(rad2).toFloat()
            val u2y = sin(rad2).toFloat()
            val sq = arcR * 0.68f
            val sqPath = android.graphics.Path().apply {
                moveTo(cx + u1x * sq, cy + u1y * sq)
                lineTo(cx + (u1x + u2x) * sq, cy + (u1y + u2y) * sq)
                lineTo(cx + u2x * sq, cy + u2y * sq)
            }
            val sqPaint = Paint(strokePaint).apply { strokeWidth = sw * 0.8f }
            canvas.drawPath(sqPath, sqPaint)
        } else {
            val rect = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                alpha = 22
                style = Paint.Style.FILL
            }
            canvas.drawArc(rect, baseAngleDeg, -sweepDeg, true, fillPaint)
            val arcPaint = Paint(strokePaint).apply { strokeWidth = sw * 0.8f }
            canvas.drawArc(rect, baseAngleDeg, -sweepDeg, false, arcPaint)
        }
    }

    canvas.drawLine(cx, cy, p1x, p1y, strokePaint)
    canvas.drawLine(cx, cy, p2x, p2y, strokePaint)
    drawArrowHeadAndroid(canvas, p1x, p1y, baseAngleDeg, sw, strokePaint)
    drawArrowHeadAndroid(canvas, p2x, p2y, baseAngleDeg - sweepDeg, sw, strokePaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, (sw * 1.45f).coerceAtLeast(2.2f), fillPaint)

    val label = VectorGeometryMetrics.resolveAngleLabel(item)
    if (item.showAngleLabel && label.isNotEmpty()) {
        val bisectorRad = degToRad(baseAngleDeg - sweepDeg / 2f)
        val labelDist = (rayLen * 0.56f).coerceIn(22f, (min(boxW, boxH) * 0.45f) * 0.78f)
        val lx = cx + (cos(bisectorRad) * labelDist).toFloat()
        val ly = cy + (sin(bisectorRad) * labelDist).toFloat()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = (item.sizeSp.coerceIn(10f, 34f) * 0.78f).coerceAtLeast(8f)
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(label, lx, ly - (fm.ascent + fm.descent) / 2f, textPaint)
    }
}

fun drawPdfShapeItem(
    canvas: android.graphics.Canvas,
    item: ExamItem,
    x: Float,
    y: Float,
    color: Int,
    typeface: Typeface = Typeface.DEFAULT
) {
    val padPt = VectorGeometryMetrics.shapePaddingPt(item)
    val (boxW, boxH) = VectorGeometryMetrics.shapeBoxSizePt(item)
    val lenPt = (item.shapeLengthFraction.coerceIn(0.06f, 0.90f) * OfficialHeaderMetrics.A4_W)

    val shapeAreaW = (boxW - padPt.leftPt - padPt.rightPt).coerceAtLeast(24f)
    val shapeAreaH = (boxH - padPt.topPt - padPt.bottomPt).coerceAtLeast(24f)
    val maxSpan = min(shapeAreaW, shapeAreaH) * 0.90f
    val drawSpan = lenPt.coerceAtMost(
        if (item.shapeKind == ExamShapeKind.LINE || item.shapeKind == ExamShapeKind.RAY) shapeAreaW * 0.90f else maxSpan
    )
    val centerX = x + padPt.leftPt + shapeAreaW / 2f
    val centerY = y + padPt.topPt + shapeAreaH / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = item.shapeStrokePt.coerceIn(0.8f, 5.0f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    canvas.save()
    canvas.translate(centerX, centerY)
    canvas.rotate(item.shapeRotationDeg)
    drawShapeOnAndroidCanvas(canvas, item.shapeKind, drawSpan, paint)
    canvas.restore()

    if (item.showAngleLabel) {
        canvas.save()
        canvas.translate(x, y)
        drawDirectionalShapeLabels(
            canvas = canvas,
            item = item,
            leftPx = padPt.leftPt,
            topPx = padPt.topPt,
            shapeAreaW = shapeAreaW,
            shapeAreaH = shapeAreaH,
            drawSpan = drawSpan,
            totalW = boxW,
            totalH = boxH,
            pxPerPt = 1f,
            colorArgb = color,
            typeface = typeface
        )
        canvas.restore()
    }
}

private fun drawDirectionalShapeLabels(
    canvas: android.graphics.Canvas,
    item: ExamItem,
    leftPx: Float,
    topPx: Float,
    shapeAreaW: Float,
    shapeAreaH: Float,
    drawSpan: Float,
    totalW: Float,
    totalH: Float,
    pxPerPt: Float,
    colorArgb: Int,
    typeface: Typeface
) {
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = colorArgb
        textSize = (item.sizeSp.coerceIn(8f, 34f) * 0.78f * pxPerPt).coerceAtLeast(6.5f)
        textAlign = Paint.Align.CENTER
        this.typeface = typeface
    }
    val fm = textPaint.fontMetrics
    val centerX = leftPx + shapeAreaW / 2f
    val centerY = topPx + shapeAreaH / 2f

    // Center (or open-shape bottom fallback)
    val centerLabel = item.text.trim()
    if (centerLabel.isNotEmpty()) {
        val ly = when (item.shapeKind) {
            ExamShapeKind.TRIANGLE -> centerY + drawSpan * 0.12f
            ExamShapeKind.SQUARE, ExamShapeKind.RECTANGLE, ExamShapeKind.CIRCLE -> centerY
            else -> totalH - ((totalH - topPx - shapeAreaH).coerceAtLeast(16f * pxPerPt)) * 0.50f
        }
        canvas.drawText(centerLabel, centerX, ly - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    // Top
    val topLabel = item.labelTop.trim()
    if (topLabel.isNotEmpty()) {
        val ty = (topPx * 0.52f).coerceAtLeast(textPaint.textSize * 0.9f)
        canvas.drawText(topLabel, centerX, ty - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    // Bottom (explicit bottom label — slightly lower if open-shape center already used bottom band)
    val botLabel = item.labelBottom.trim()
    if (botLabel.isNotEmpty()) {
        val botZoneH = (totalH - topPx - shapeAreaH).coerceAtLeast(16f * pxPerPt)
        val by = if (centerLabel.isNotEmpty() && VectorGeometryMetrics.isOpenShape(item.shapeKind)) {
            topPx + shapeAreaH * 0.18f
        } else {
            totalH - botZoneH * 0.45f
        }
        canvas.drawText(botLabel, centerX, by - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    // Left side
    val leftLabel = item.labelLeft.trim()
    if (leftLabel.isNotEmpty()) {
        val sidePaint = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }
        val lx = (leftPx - 4f * pxPerPt).coerceAtLeast(sidePaint.measureText(leftLabel) + 2f)
        canvas.drawText(leftLabel, lx, centerY - (fm.ascent + fm.descent) / 2f, sidePaint)
    }

    // Right side
    val rightLabel = item.labelRight.trim()
    if (rightLabel.isNotEmpty()) {
        val sidePaint = Paint(textPaint).apply { textAlign = Paint.Align.LEFT }
        val rx = (leftPx + shapeAreaW + 4f * pxPerPt).coerceAtMost(totalW - sidePaint.measureText(rightLabel) - 2f)
        canvas.drawText(rightLabel, rx, centerY - (fm.ascent + fm.descent) / 2f, sidePaint)
    }
}

fun drawPdfDividerItem(
    canvas: android.graphics.Canvas,
    item: ExamItem,
    x: Float,
    y: Float,
    color: Int
) {
    val width = (item.shapeLengthFraction.coerceIn(0.10f, 0.92f) * OfficialHeaderMetrics.A4_W)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = item.shapeStrokePt.coerceIn(0.8f, 5.0f)
        strokeCap = Paint.Cap.ROUND
    }
    val cy = y + 8f
    canvas.drawLine(x, cy, (x + width).coerceAtMost(OfficialHeaderMetrics.A4_W - 12f), cy, paint)
}
