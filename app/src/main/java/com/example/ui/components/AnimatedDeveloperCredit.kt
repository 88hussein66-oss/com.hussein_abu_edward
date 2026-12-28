package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import kotlin.math.PI
import kotlin.math.sin

data class FloatingBubbleBurst(
    val origin: Offset,
    val startMs: Long,
    val driftX: Float,
    val riseHeight: Float,
    val baseRadiusPx: Float,
    val wobblePhase: Float,
    val color: Color,
    val durationMs: Long = 2200L
)

private val CreditPalette = listOf(
    Color(0xFF0369A1), // Deep sky blue
    Color(0xFF0284C7), // Bright cerulean
    Color(0xFF7C3AED), // Royal violet
    Color(0xFFDB2777), // Vibrant rose
    Color(0xFFD97706), // Warm amber
    Color(0xFF059669), // Rich emerald
    Color(0xFF0891B2), // Vivid teal
    Color(0xFF0369A1)  // Seamless loop
)

val BubbleRimPalette = listOf(
    Color(0xFF38BDF8),
    Color(0xFFA855F7),
    Color(0xFFEC4899),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF0EA5E9),
    Color(0xFF6366F1)
)

/**
 * Broadcast TV-style seamless scrolling ticker banner for the developer credit phrase.
 * Text flows smoothly left-to-right (natural for Arabic RTL reading) across the ribbon
 * with shifting multi-color jewel gradients and glossy rising bubbles.
 */
@Composable
fun AnimatedDeveloperCreditBadge(
    text: String = "تصميم وتطوير أستاذ حسين أبو إدوارد",
    onBurstClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "developer_ticker_anim")

    // Continuous seamless marquee scroll fraction (0 -> 1 per segment width)
    val scrollFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ticker_scroll"
    )

    // Smooth color sweep flowing across the ticker text & ribbon border
    val colorOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ticker_color_offset"
    )

    val shiftedColors = remember(colorOffset) {
        val count = CreditPalette.size - 1
        val shift = (colorOffset * count).toInt() % count
        val frac = (colorOffset * count) - (colorOffset * count).toInt()
        List(count + 1) { idx ->
            val a = CreditPalette[(shift + idx) % count]
            val b = CreditPalette[(shift + idx + 1) % count]
            lerpColor(a, b, frac)
        }
    }

    val borderBrush = Brush.horizontalGradient(
        colors = shiftedColors.map { it.copy(alpha = 0.88f) }
    )
    val bgTintLeft = shiftedColors.first().copy(alpha = 0.12f)
    val bgTintRight = shiftedColors[2].copy(alpha = 0.10f)

    val textMeasurer = rememberTextMeasurer()
    val segmentText = remember(text) { "$text    ★    " }
    val baseMeasureStyle = remember {
        TextStyle(
            fontFamily = CairoFontFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textDirection = TextDirection.Rtl
        )
    }
    val measuredSegment = remember(segmentText, baseMeasureStyle) {
        textMeasurer.measure(
            text = segmentText,
            style = baseMeasureStyle,
            softWrap = false,
            maxLines = 1
        )
    }

    Surface(
        color = Color.White.copy(alpha = 0.92f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.8.dp, borderBrush),
        shadowElevation = 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onBurstClick)
            .semantics { contentDescription = text }
            .testTag("welcome_developer_name")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(bgTintLeft, Color.White.copy(alpha = 0.65f), bgTintRight)
                    )
                )
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                val segW = measuredSegment.size.width.toFloat().coerceAtLeast(1f)
                val topY = (size.height - measuredSegment.size.height) / 2f
                val shiftPx = scrollFraction * segW

                val textBrush = Brush.linearGradient(
                    colors = shiftedColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width.coerceAtLeast(320f), size.height)
                )
                val textShadow = Shadow(
                    color = shiftedColors[1].copy(alpha = 0.22f),
                    offset = Offset(0f, 2f),
                    blurRadius = 6f
                )

                // Tile seamless copies moving left-to-right like a TV news ticker
                var startX = -segW + shiftPx
                while (startX < size.width + segW) {
                    drawText(
                        textLayoutResult = measuredSegment,
                        brush = textBrush,
                        topLeft = Offset(startX, topY),
                        shadow = textShadow
                    )
                    startX += segW
                }

                // Soft broadcast-style edge fade masks on left and right edges
                val edgeFadeW = 26.dp.toPx().coerceAtMost(size.width * 0.14f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), Color.Transparent),
                        startX = 0f,
                        endX = edgeFadeW
                    ),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(edgeFadeW, size.height)
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.92f)),
                        startX = size.width - edgeFadeW,
                        endX = size.width
                    ),
                    topLeft = Offset(size.width - edgeFadeW, 0f),
                    size = androidx.compose.ui.geometry.Size(edgeFadeW, size.height)
                )
            }
        }
    }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t
    )
}

val DeveloperCreditBubbleWords = listOf(
    "تصميم",
    "وتطوير",
    "أستاذ",
    "حسين",
    "أبو",
    "إدوارد"
)

/**
 * Draws a continuous stream of translucent iridescent bubbles rising upward from the ticker banner,
 * each carrying one word from the developer credit phrase, plus interactive burst bubbles.
 */
fun DrawScope.drawDeveloperCreditBubbles(
    originLeft: Float,
    originRight: Float,
    originY: Float,
    bubbleLoopProgress: Float,
    burstBubbles: List<FloatingBubbleBurst>,
    frameNowMs: Long,
    wordLayouts: List<androidx.compose.ui.text.TextLayoutResult> = emptyList()
) {
    val span = (originRight - originLeft).coerceAtLeast(120f)
    val maxRise = (originY * 0.72f).coerceIn(220.dp.toPx(), 540.dp.toPx())

    // 1. Continuous ambient word-bearing bubbles emerging along the full width of the ticker banner
    val ambientCount = 12
    for (i in 0 until ambientCount) {
        val stagger = i.toFloat() / ambientCount.toFloat()
        val life = (bubbleLoopProgress + stagger) % 1f
        val xNorm = (0.08f + ((i * 29 + 11) % 85) / 100f).coerceIn(0.08f, 0.92f)
        val startX = originLeft + span * xNorm
        val swayAmp = (10f + (i % 4) * 5f).dp.toPx()
        val swayFreq = 1.6f + (i % 3) * 0.5f
        val x = startX + sin((life * swayFreq * 2f * PI + i).toDouble()).toFloat() * swayAmp
        val y = originY - life * maxRise * (0.72f + (i % 3) * 0.14f)

        val wordLayout = if (wordLayouts.isNotEmpty()) {
            wordLayouts[i % wordLayouts.size]
        } else null
        val minWordRad = wordLayout?.let {
            (maxOf(it.size.width, it.size.height) * 0.62f) + 6.dp.toPx()
        } ?: 20.dp.toPx()
        val baseRad = maxOf(minWordRad, (19f + (i % 4) * 2.6f).dp.toPx())
        val radius = baseRad * (0.78f + life * 0.28f)
        val alpha = when {
            life < 0.10f -> (life / 0.10f) * 0.94f
            life > 0.84f -> ((1f - life) / 0.16f) * 0.94f
            else -> 0.94f
        }.coerceIn(0f, 1f)

        val rimColor = BubbleRimPalette[i % BubbleRimPalette.size]
        drawGlossyBubble(
            center = Offset(x, y),
            radius = radius,
            rimColor = rimColor,
            alpha = alpha,
            wordLayout = wordLayout
        )
    }

    // 2. Interactive burst word-bearing bubbles triggered when tapping the ticker banner
    burstBubbles.forEachIndexed { idx, bubble ->
        val ageMs = (frameNowMs - bubble.startMs).coerceAtLeast(0L)
        val life = (ageMs.toFloat() / bubble.durationMs.toFloat()).coerceIn(0f, 1f)
        if (life >= 1f) return@forEachIndexed

        val easedRise = 1f - (1f - life) * (1f - life)
        val sway = sin((life * 3.0f * PI + bubble.wobblePhase).toDouble()).toFloat() * 14.dp.toPx()
        val x = bubble.origin.x + bubble.driftX * easedRise + sway
        val y = bubble.origin.y - bubble.riseHeight * easedRise

        val wordLayout = if (wordLayouts.isNotEmpty()) {
            wordLayouts[idx % wordLayouts.size]
        } else null
        val minWordRad = wordLayout?.let {
            (maxOf(it.size.width, it.size.height) * 0.64f) + 6.dp.toPx()
        } ?: 22.dp.toPx()
        val radius = maxOf(bubble.baseRadiusPx * (0.85f + life * 0.35f), minWordRad * (0.88f + life * 0.18f))
        val alpha = when {
            life < 0.10f -> life / 0.10f
            life > 0.78f -> (1f - life) / 0.22f
            else -> 1f
        }.coerceIn(0f, 1f)

        drawGlossyBubble(
            center = Offset(x, y),
            radius = radius,
            rimColor = bubble.color,
            alpha = alpha * 0.96f,
            wordLayout = wordLayout
        )
    }
}

private fun DrawScope.drawGlossyBubble(
    center: Offset,
    radius: Float,
    rimColor: Color,
    alpha: Float,
    wordLayout: androidx.compose.ui.text.TextLayoutResult? = null
) {
    if (radius <= 1f || alpha <= 0.02f) return

    // Soft iridescent interior fill (bright enough inside so Arabic words stay crisp)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f * alpha),
                Color.White.copy(alpha = 0.42f * alpha),
                rimColor.copy(alpha = 0.24f * alpha)
            ),
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.24f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )

    // Crisp colored outer rim
    drawCircle(
        color = rimColor.copy(alpha = 0.85f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Centered single Arabic word inside the bubble
    if (wordLayout != null) {
        val textTopLeft = Offset(
            x = center.x - wordLayout.size.width / 2f,
            y = center.y - wordLayout.size.height / 2f
        )
        drawText(
            textLayoutResult = wordLayout,
            color = rimColor.copy(alpha = alpha),
            topLeft = textTopLeft,
            shadow = Shadow(
                color = Color.White.copy(alpha = 0.95f * alpha),
                offset = Offset(0f, 0f),
                blurRadius = 3f
            )
        )
    }

    // Glossy white specular highlight dot (gives realistic soap bubble shine)
    drawCircle(
        color = Color.White.copy(alpha = 0.90f * alpha),
        radius = (radius * 0.16f).coerceAtLeast(2.0f),
        center = Offset(center.x - radius * 0.42f, center.y - radius * 0.42f)
    )
    if (radius > 14.dp.toPx()) {
        drawCircle(
            color = Color.White.copy(alpha = 0.58f * alpha),
            radius = radius * 0.08f,
            center = Offset(center.x + radius * 0.38f, center.y + radius * 0.38f)
        )
    }
}
