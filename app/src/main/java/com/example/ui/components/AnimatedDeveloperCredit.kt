package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun AnimatedDeveloperCreditBadge(
    text: String = "تصميم وتطوير أستاذ حسين أبو إدوارد",
    onBurstClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "developer_credit_anim")

    // Smooth color sweep across the connected Arabic text & pill border
    val colorOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "credit_color_offset"
    )

    // Gentle buoyant float (bobbing vertically like resting on a breeze)
    val floatY by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "credit_float_y"
    )

    // Soft breathing scale pulse
    val breatheScale by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "credit_scale"
    )

    // Slight rocking tilt for lively visual motion
    val tiltDeg by transition.animateFloat(
        initialValue = -1.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "credit_tilt"
    )

    // Compute rotated palette so both text & border flow seamlessly through all colors
    val shiftedColors = remember(colorOffset) {
        val count = CreditPalette.size - 1
        val shift = (colorOffset * count).toInt() % count
        List(count + 1) { idx ->
            val a = CreditPalette[(shift + idx) % count]
            val b = CreditPalette[(shift + idx + 1) % count]
            val frac = (colorOffset * count) - (colorOffset * count).toInt()
            lerpColor(a, b, frac)
        }
    }

    val textBrush = Brush.linearGradient(
        colors = shiftedColors,
        start = Offset(0f, 0f),
        end = Offset(720f, 120f)
    )
    val borderBrush = Brush.horizontalGradient(
        colors = shiftedColors.map { it.copy(alpha = 0.85f) }
    )
    val bgTint = shiftedColors.first().copy(alpha = 0.11f)
    val secondaryBgTint = shiftedColors[2].copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = floatY.dp.toPx()
                scaleX = breatheScale
                scaleY = breatheScale
                rotationZ = tiltDeg
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.White.copy(alpha = 0.90f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.8.dp, borderBrush),
            shadowElevation = 5.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onBurstClick)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(bgTint, Color.White.copy(alpha = 0.55f), secondaryBgTint)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        brush = textBrush,
                        fontFamily = CairoFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(
                            color = shiftedColors[1].copy(alpha = 0.22f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    modifier = Modifier.testTag("welcome_developer_name")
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

/**
 * Draws a continuous stream of translucent iridescent bubbles rising upward from the credit badge,
 * plus any interactive burst bubbles created when the user taps the badge.
 */
fun DrawScope.drawDeveloperCreditBubbles(
    originLeft: Float,
    originRight: Float,
    originY: Float,
    bubbleLoopProgress: Float,
    burstBubbles: List<FloatingBubbleBurst>,
    frameNowMs: Long
) {
    val span = (originRight - originLeft).coerceAtLeast(120f)
    val maxRise = (originY * 0.68f).coerceIn(180.dp.toPx(), 480.dp.toPx())

    // 1. Continuous ambient bubbles emerging along the full width of the credit phrase
    val ambientCount = 14
    for (i in 0 until ambientCount) {
        val stagger = i.toFloat() / ambientCount.toFloat()
        val life = (bubbleLoopProgress + stagger) % 1f
        val xNorm = ((i * 37 + 13) % 100) / 100f
        val startX = originLeft + span * xNorm
        val swayAmp = (10f + (i % 4) * 5f).dp.toPx()
        val swayFreq = 2f + (i % 3) * 0.8f
        val x = startX + sin((life * swayFreq * 2f * PI + i).toDouble()).toFloat() * swayAmp
        val y = originY - life * maxRise * (0.65f + (i % 3) * 0.18f)

        val baseRad = (5.5f + (i % 5) * 2.8f).dp.toPx()
        val radius = baseRad * (0.55f + life * 0.65f)
        val alpha = when {
            life < 0.12f -> (life / 0.12f) * 0.85f
            life > 0.82f -> ((1f - life) / 0.18f) * 0.85f
            else -> 0.85f
        }.coerceIn(0f, 1f)

        val rimColor = BubbleRimPalette[i % BubbleRimPalette.size]
        drawGlossyBubble(center = Offset(x, y), radius = radius, rimColor = rimColor, alpha = alpha)
    }

    // 2. Interactive burst bubbles triggered when tapping the developer credit badge
    burstBubbles.forEach { bubble ->
        val ageMs = (frameNowMs - bubble.startMs).coerceAtLeast(0L)
        val life = (ageMs.toFloat() / bubble.durationMs.toFloat()).coerceIn(0f, 1f)
        if (life >= 1f) return@forEach

        val easedRise = 1f - (1f - life) * (1f - life)
        val sway = sin((life * 3.5f * PI + bubble.wobblePhase).toDouble()).toFloat() * 14.dp.toPx()
        val x = bubble.origin.x + bubble.driftX * easedRise + sway
        val y = bubble.origin.y - bubble.riseHeight * easedRise
        val radius = bubble.baseRadiusPx * (0.65f + life * 0.7f)
        val alpha = when {
            life < 0.1f -> life / 0.1f
            life > 0.75f -> (1f - life) / 0.25f
            else -> 1f
        }.coerceIn(0f, 1f)

        drawGlossyBubble(center = Offset(x, y), radius = radius, rimColor = bubble.color, alpha = alpha * 0.92f)
    }
}

private fun DrawScope.drawGlossyBubble(
    center: Offset,
    radius: Float,
    rimColor: Color,
    alpha: Float
) {
    if (radius <= 1f || alpha <= 0.02f) return

    // Soft iridescent interior fill
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f * alpha),
                rimColor.copy(alpha = 0.18f * alpha),
                rimColor.copy(alpha = 0.05f * alpha)
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )

    // Crisp colored outer rim
    drawCircle(
        color = rimColor.copy(alpha = 0.72f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 1.4.dp.toPx())
    )

    // Glossy white specular highlight dot (gives realistic soap bubble shine)
    drawCircle(
        color = Color.White.copy(alpha = 0.88f * alpha),
        radius = (radius * 0.22f).coerceAtLeast(1.5f),
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
    )
    if (radius > 9.dp.toPx()) {
        drawCircle(
            color = Color.White.copy(alpha = 0.55f * alpha),
            radius = radius * 0.10f,
            center = Offset(center.x + radius * 0.32f, center.y + radius * 0.30f)
        )
    }
}
