package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

private data class WelcomeSocialButtonSpec(
    val id: String,
    val platform: SocialPlatform,
    val labelAr: String,
    val icon: ImageVector,
    val accentColor: Color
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
        accentColor = Color(0xFF25D366)
    ),
    WelcomeSocialButtonSpec(
        id = "tg",
        platform = SocialPlatform.TELEGRAM,
        labelAr = "تيليجرام",
        icon = Icons.Default.Send,
        accentColor = Color(0xFF0088CC)
    ),
    WelcomeSocialButtonSpec(
        id = "ig",
        platform = SocialPlatform.INSTAGRAM,
        labelAr = "إنستغرام",
        icon = Icons.Default.CameraAlt,
        accentColor = Color(0xFFE4405F)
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
        painterResource(R.drawable.img_welcome_bg_1798361404648)
    } else {
        null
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
                snackbarHostState.showSnackbar("أضف رابط ${spec.labelAr} من لوحة تحكم المطور (أسفل الشاشة)")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Decorative splash background image
        AsyncImage(
            model = R.drawable.img_welcome_bg_1798361404648,
            contentDescription = "خلفية الواجهة الرئيسية",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric gradient scrim for guaranteed readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x88071326),
                            Color(0xAA0A192F),
                            Color(0xCC06202A)
                        )
                    )
                )
        )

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
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Developer settings shortcut + optional update badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenDeveloperPanel,
                        modifier = Modifier.testTag("welcome_dev_panel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "لوحة تحكم المطور",
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    if (availableUpdate != null) {
                        Surface(
                            color = Color(0xFFF59E0B),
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
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تحديث ${availableUpdate.latestVersion}",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                // Centerpiece: Academic Emblem, App Title, Designer Credit + Social Row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0x33F59E0B))
                            .border(2.dp, Color(0xFFFBBF24), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(46.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "طباعة الأسئلة الامتحانية",
                        fontFamily = CairoFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "محرر أوراق امتحانات رسمي بصيغة A4 • وورد • كسور وجذور • رسم هندسي • إدخال صوتي ذكي",
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFE2E8F0),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Highlighted Developer Credit Card + Social Media Icons below it
                    Surface(
                        color = Color(0x22FFFFFF),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, Color(0x66FBBF24)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "تصميم وتطوير",
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "أبو إدوارد",
                                fontFamily = CairoFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.testTag("welcome_developer_name")
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "تواصل معنا عبر:",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Requested 4 social platforms: Facebook, WhatsApp, Telegram, Instagram
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                welcomeSocialSpecs.forEach { spec ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = spec.accentColor,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { openSocialLink(spec) }
                                            .testTag("welcome_social_${spec.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = spec.icon,
                                                contentDescription = spec.labelAr,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = spec.labelAr,
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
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
                                Spacer(modifier = Modifier.height(10.dp))
                                HiddenSocialLinksRow(socialLinks = extraActive)
                            }
                        }
                    }
                }

                // Bottom Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onEnterEditor,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("welcome_enter_editor_button")
                    ) {
                        Text(
                            text = "فتح محرر الأسئلة والكتابة",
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

                    OutlinedButton(
                        onClick = onImportWordClick,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("welcome_import_word_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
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
            }
        }
    }
}
