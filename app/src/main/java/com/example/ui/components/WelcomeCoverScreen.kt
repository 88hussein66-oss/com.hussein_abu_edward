package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.repository.DeveloperSettingsState
import com.example.data.repository.SocialLinkItem
import com.example.data.repository.SocialPlatform
import com.example.ui.theme.CairoFontFamily
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WelcomeSocialButtonSpec(
    val id: String,
    val platform: SocialPlatform,
    val labelAr: String,
    val icon: ImageVector,
    val accentColor: Color
)

private data class SkyTouchRipple(
    val center: Offset,
    val startMs: Long,
    val maxRadiusPx: Float
)

private data class SkyAmbientOrb(
    val normX: Float,
    val normY: Float,
    val radiusDp: Float,
    val speedPhase: Float,
    val isTriangle: Boolean
)

private val welcomeSocialSpecs = listOf(
    WelcomeSocialButtonSpec(
        id = "fb",
        platform = SocialPlatform.FACEBOOK,
        labelAr = "فيسبوك",
        icon = Icons.Default.ThumbUp,
        accentColor = Color(0xFF1877F2)
    ),
    WelcomeSocialButtonSpec(
        id = "wa",
        platform = SocialPlatform.WHATSAPP,
        labelAr = "واتساب",
        icon = Icons.Default.Chat,
        accentColor = Color(0xFF16A34A)
    ),
    WelcomeSocialButtonSpec(
        id = "tg",
        platform = SocialPlatform.TELEGRAM,
        labelAr = "تيليجرام",
        icon = Icons.Default.Send,
        accentColor = Color(0xFF0284C7)
    ),
    WelcomeSocialButtonSpec(
        id = "ig",
        platform = SocialPlatform.INSTAGRAM,
        labelAr = "إنستغرام",
        icon = Icons.Default.CameraAlt,
        accentColor = Color(0xFFE11D48)
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeCoverScreen(
    devState: DeveloperSettingsState,
    availableUpdate: UpdateCheckResult.UpdateAvailable?,
    onOpenUpdateDialog: () -> Unit,
    onEnterEditor: () -> Unit,
    onImportWordClick: () -> Unit,
    onOpenDeveloperPanel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.sky_exam_bg_1798369275050)
    } else {
        null
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var touchTarget by remember { mutableStateOf<Offset?>(null) }
    val smoothTouchOffset by animateOffsetAsState(
        targetValue = touchTarget ?: Offset(canvasSize.width * 0.5f, canvasSize.height * 0.35f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "sky_touch_orb"
    )
    val ripples = remember { mutableStateListOf<SkyTouchRipple>() }
    var frameNowMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(ripples.size) {
        while (ripples.isNotEmpty()) {
            withFrameMillis { now ->
                frameNowMs = now
                ripples.removeAll { now - it.startMs > 950L }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sky_ambient")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sky_drift"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sky_pulse"
    )

    val ambientOrbs = remember {
        listOf(
            SkyAmbientOrb(0.14f, 0.16f, 32f, 0.2f, false),
            SkyAmbientOrb(0.84f, 0.21f, 24f, 1.4f, true),
            SkyAmbientOrb(0.22f, 0.48f, 18f, 2.5f, true),
            SkyAmbientOrb(0.88f, 0.55f, 28f, 3.6f, false),
            SkyAmbientOrb(0.12f, 0.76f, 22f, 4.7f, false),
            SkyAmbientOrb(0.76f, 0.80f, 30f, 5.4f, true)
        )
    }

    fun openSocialLink(spec: WelcomeSocialButtonSpec) {
        val matched: SocialLinkItem? = devState.socialLinks.firstOrNull {
            it.id == spec.id || it.platform == spec.platform
        }
        val rawUrl = matched?.url?.trim().orEmpty()
        if (rawUrl.isNotBlank()) {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("تعذّر فتح رابط ${spec.labelAr}")
                }
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("أضف رابط ${spec.labelAr} من لوحة تحكم المطور (أعلى الشاشة)")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var lastSpawnMs = 0L
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            touchTarget = change.position
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastSpawnMs > 95L) {
                                lastSpawnMs = now
                                ripples.add(
                                    SkyTouchRipple(
                                        center = change.position,
                                        startMs = now,
                                        maxRadiusPx = (size.width.coerceAtLeast(size.height) * 0.34f).coerceAtLeast(180f)
                                    )
                                )
                                if (ripples.size > 10) {
                                    ripples.removeAt(0)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        // Light sky-blue academic illustration artwork
        AsyncImage(
            model = R.drawable.sky_exam_bg_1798369275050,
            contentDescription = "خلفية سمائية فاتحة تفاعلية",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Airy light sky-blue luminous veil for balanced brightness & legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66F0F9FF),
                            Color(0x55E0F2FE),
                            Color(0x88BAE6FD)
                        )
                    )
                )
        )

        // Interactive sky-blue geometric particles, magnetic glow & touch wave ripples
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft glowing sky-blue halo following user touch/drag with gentle parallax
            val haloPos = if (touchTarget != null) smoothTouchOffset else Offset(w * 0.5f, h * 0.32f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x6638BDF8),
                        Color(0x287DD3FC),
                        Color.Transparent
                    ),
                    center = haloPos,
                    radius = w * 0.42f * pulseScale
                ),
                center = haloPos,
                radius = w * 0.42f * pulseScale
            )

            // Ambient floating academic shapes gently repelled/attracted by finger proximity
            ambientOrbs.forEach { orb ->
                val baseX = orb.normX * w + cos((driftPhase + orb.speedPhase).toDouble()).toFloat() * 18.dp.toPx()
                val baseY = orb.normY * h + sin((driftPhase * 1.2f + orb.speedPhase).toDouble()).toFloat() * 14.dp.toPx()
                val dx = (haloPos.x - baseX) * 0.08f
                val dy = (haloPos.y - baseY) * 0.08f
                val pos = Offset(baseX + dx, baseY + dy)
                val rad = orb.radiusDp.dp.toPx()

                if (orb.isTriangle) {
                    val deg = ((driftPhase + orb.speedPhase) * 180f / PI).toFloat()
                    rotate(degrees = deg, pivot = pos) {
                        val tri = Path().apply {
                            moveTo(pos.x, pos.y - rad)
                            lineTo(pos.x - rad * 0.866f, pos.y + rad * 0.5f)
                            lineTo(pos.x + rad * 0.866f, pos.y + rad * 0.5f)
                            close()
                        }
                        drawPath(tri, color = Color(0x4DFFFFFF))
                        drawPath(tri, color = Color(0x700284C7), style = Stroke(width = 1.6.dp.toPx()))
                    }
                } else {
                    drawCircle(color = Color(0x44FFFFFF), radius = rad, center = pos)
                    drawCircle(
                        color = Color(0x660EA5E9),
                        radius = rad,
                        center = pos,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // Touch-reactive expanding sky-blue wave ripples
            val now = if (frameNowMs > 0L) frameNowMs else android.os.SystemClock.uptimeMillis()
            ripples.forEach { ripple ->
                val progress = ((now - ripple.startMs).coerceAtLeast(0L) / 950f).coerceIn(0f, 1f)
                val radius = ripple.maxRadiusPx * progress
                val alpha = (1f - progress) * 0.62f
                drawCircle(
                    color = Color(0xFF0284C7).copy(alpha = alpha),
                    radius = radius,
                    center = ripple.center,
                    style = Stroke(width = (3.2f * (1f - progress) + 0.8f).dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.85f),
                    radius = radius * 0.64f,
                    center = ripple.center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Developer settings shortcut + optional update badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.72f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = onOpenDeveloperPanel,
                            modifier = Modifier.testTag("welcome_dev_panel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "لوحة تحكم المطور",
                                tint = Color(0xFF0369A1),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }

                    if (availableUpdate != null) {
                        Surface(
                            color = Color(0xFF0284C7),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onOpenUpdateDialog() }
                                .testTag("welcome_update_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "تحديث متاح",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تحديث ${availableUpdate.latestVersion}",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = Color.White.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFBAE6FD))
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0369A1),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Centerpiece: Academic Emblem, Title & Main Actions inside light sky-blue glass panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.White, Color(0xFFE0F2FE))
                                )
                            )
                            .border(2.2.dp, Color(0xFF0EA5E9), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(46.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "طباعة الأسئلة الامتحانية",
                        fontFamily = CairoFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0C4A6E),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "محرر أوراق امتحانات رسمي بصيغة A4 • وورد • جداول • علامة مائية • إطارات • كيبورد صوتي ذكي",
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0369A1),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    Button(
                        onClick = onEnterEditor,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0284C7),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("welcome_enter_editor_button")
                    ) {
                        Text(
                            text = "دخول محرر الأسئلة والكتابة",
                            fontFamily = CairoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onImportWordClick,
                        border = BorderStroke(1.5.dp, Color(0xFF0284C7)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.78f),
                            contentColor = Color(0xFF0C4A6E)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("welcome_import_word_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "استيراد ملف Word (.docx) وتعديله",
                            fontFamily = CairoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Bottom Section: Interactive Sky-Blue Frosted Card with Developer Credit & Social Links
                Surface(
                    color = Color.White.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.4.dp, Color(0xFF38BDF8)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = Color(0xFFE0F2FE),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF7DD3FC))
                        ) {
                            Text(
                                text = "تصميم وتطوير أستاذ حسين أبو إدوارد",
                                fontFamily = CairoFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0C4A6E),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("welcome_developer_name")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            welcomeSocialSpecs.forEach { spec ->
                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = spec.accentColor,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable { openSocialLink(spec) }
                                        .testTag("welcome_social_${spec.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = spec.labelAr,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = spec.labelAr,
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // Any extra custom developer links that were explicitly enabled
                        val extraActive = devState.socialLinks.filter { link ->
                            link.isVisible && link.url.isNotBlank() &&
                                link.id !in setOf("fb", "wa", "tg", "ig")
                        }
                        if (extraActive.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HiddenSocialLinksRow(socialLinks = extraActive)
                        }
                    }
                }
            }
        }
    }
}
