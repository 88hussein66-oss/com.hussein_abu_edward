package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.SocialLinkItem
import com.example.data.repository.SocialPlatform

/**
 * Displays the official visible contact/social links centered cleanly for mobile screens.
 */
@Composable
fun HiddenSocialLinksRow(
    socialLinks: List<SocialLinkItem>,
    modifier: Modifier = Modifier
) {
    val activeLinks = socialLinks.filter { it.isVisible && it.url.isNotBlank() }
    if (activeLinks.isEmpty()) return

    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "روابط التواصل",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0C4A6E),
            fontSize = 12.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            activeLinks.forEach { link ->
                val bgColor = try {
                    Color(android.graphics.Color.parseColor(link.platform.colorHex))
                } catch (_: Exception) {
                    MaterialTheme.colorScheme.primary
                }
                val fgColor = if (link.platform == SocialPlatform.SNAPCHAT) Color.Black else Color.White

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val normalizedUrl = if (link.url.startsWith("http://") || link.url.startsWith("https://")) {
                                link.url
                            } else {
                                "https://${link.url}"
                            }
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)))
                            } catch (_: Exception) {}
                        }
                        .testTag("social_link_${link.id}"),
                    color = bgColor,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = getSocialIcon(link.platform),
                            contentDescription = link.title,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = link.title,
                            color = fgColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun getSocialIcon(platform: SocialPlatform): ImageVector {
    return when (platform) {
        SocialPlatform.FACEBOOK -> Icons.Default.ThumbUp
        SocialPlatform.TELEGRAM -> Icons.Default.Send
        SocialPlatform.WHATSAPP -> Icons.Default.Chat
        SocialPlatform.SNAPCHAT -> Icons.Default.CameraAlt
        SocialPlatform.YOUTUBE -> Icons.Default.PlayArrow
        SocialPlatform.INSTAGRAM -> Icons.Default.Share
        SocialPlatform.WEBSITE -> Icons.Default.Language
        SocialPlatform.OTHER -> Icons.Default.Link
    }
}
