package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.data.repository.DeveloperSettingsState
import com.example.data.repository.SocialLinkItem
import com.example.data.repository.SocialPlatform
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.launch

@Composable
fun DeveloperPinDialog(
    onVerify: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val submitPin = {
        if (onVerify(pinInput)) {
            onUnlocked()
        } else {
            errorText = "الرمز السري غير صحيح"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "دخول مطور البرنامج",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "هذا القسم مخصص لمطور التطبيق (حسين أبو إدوارد) لإضافة روابط التواصل والمواقع المخفية وإدارة تحديثات GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            errorText = null
                        },
                        label = { Text("الرمز السري للمطور") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "إخفاء الرمز" else "إظهار الرمز"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitPin() }),
                        singleLine = true,
                        isError = errorText != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dev_pin_input")
                    )
                }
                errorText?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = submitPin,
                modifier = Modifier.testTag("dev_pin_confirm_button")
            ) {
                Text("دخول")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun DeveloperSettingsDialog(
    state: DeveloperSettingsState,
    onUpdateLink: (id: String, title: String, url: String, isVisible: Boolean) -> Unit,
    onAddCustomLink: (platform: SocialPlatform, title: String, url: String) -> Unit,
    onRemoveLink: (id: String) -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onChangePin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var githubRepoInput by remember(state.githubRepo) { mutableStateOf(state.githubRepo) }
    var updateStatus by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    var showAddCustomForm by remember { mutableStateOf(false) }
    var customPlatform by remember { mutableStateOf(SocialPlatform.OTHER) }
    var customTitle by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }

    var newPinInput by remember { mutableStateOf("") }
    var pinSavedMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "لوحة تحكم المطور",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Package & GitHub Updates
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إعدادات الحزمة والتحديث عبر GitHub",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Package ID: ${BuildConfig.APPLICATION_ID}\nالإصدار الحالي: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            OutlinedTextField(
                                value = githubRepoInput,
                                onValueChange = { githubRepoInput = it },
                                label = { Text("مستودع GitHub (مثال: username/repo)", fontSize = 12.sp) },
                                placeholder = { Text("hussein-abu-edward/exams-app") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSaveGithubRepo(githubRepoInput) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("حفظ المستودع", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        onSaveGithubRepo(githubRepoInput)
                                        isCheckingUpdate = true
                                        updateStatus = null
                                        scope.launch {
                                            updateStatus = GitHubUpdateChecker.checkForUpdate(githubRepoInput)
                                            isCheckingUpdate = false
                                        }
                                    },
                                    enabled = !isCheckingUpdate && githubRepoInput.isNotBlank(),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    if (isCheckingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("فحص التحديث", fontSize = 12.sp)
                                    }
                                }
                            }

                            updateStatus?.let { status ->
                                when (status) {
                                    is UpdateCheckResult.UpToDate -> {
                                        Text(
                                            text = "✅ التطبيق محدث لآخر إصدار (${status.currentVersion})",
                                            color = Color(0xFF059669),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.White, RoundedCornerShape(8.dp))
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "🎉 يتوفر إصدار جديد: ${status.latestVersion}",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = status.releaseNotes.take(160),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            var showInternalUpdater by remember { mutableStateOf(false) }
                                            if (showInternalUpdater) {
                                                InAppUpdateDialog(
                                                    update = status,
                                                    onDismiss = { showInternalUpdater = false }
                                                )
                                            }
                                            Button(
                                                onClick = { showInternalUpdater = true },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("تنزيل وتثبيت التحديث داخلياً", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    is UpdateCheckResult.Error -> {
                                        Text(
                                            text = status.message,
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 2: Hidden Social & Website Buttons
                    Text(
                        text = "أزرار التواصل والمواقع (مخفية عن المستخدمين حتى تقوم بتفعيلها):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    state.socialLinks.forEach { item ->
                        DeveloperSocialLinkEditorRow(
                            item = item,
                            onSave = { title, url, visible ->
                                onUpdateLink(item.id, title, url, visible)
                            },
                            onDelete = { onRemoveLink(item.id) }
                        )
                    }

                    // Add New Site / Link
                    if (showAddCustomForm) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("إضافة موقع أو منصة تواصل جديدة:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SocialPlatform.values().forEach { plt ->
                                        FilterChip(
                                            selected = customPlatform == plt,
                                            onClick = {
                                                customPlatform = plt
                                                if (customTitle.isBlank()) customTitle = plt.defaultNameAr
                                            },
                                            label = { Text(plt.defaultNameAr, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customTitle,
                                    onValueChange = { customTitle = it },
                                    label = { Text("اسم الزر / الموقع") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customUrl,
                                    onValueChange = { customUrl = it },
                                    label = { Text("الرابط (URL)") },
                                    placeholder = { Text(customPlatform.hintUrl) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showAddCustomForm = false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إلغاء")
                                    }
                                    Button(
                                        onClick = {
                                            if (customUrl.isNotBlank()) {
                                                onAddCustomLink(customPlatform, customTitle, customUrl)
                                                customTitle = ""
                                                customUrl = ""
                                                showAddCustomForm = false
                                            }
                                        },
                                        enabled = customUrl.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إضافة وتفعيل")
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showAddCustomForm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة موقع أو رابط تواصل آخر")
                        }
                    }

                    // Section 3: Developer PIN Change
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("تغيير الرمز السري للمطور", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPinInput,
                                    onValueChange = { newPinInput = it },
                                    label = { Text("رمز جديد (4 أحرف/أرقام+)", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newPinInput.trim().length >= 4) {
                                            onChangePin(newPinInput)
                                            newPinInput = ""
                                            pinSavedMessage = "تم تحديث الرمز السري بنجاح"
                                        }
                                    },
                                    enabled = newPinInput.trim().length >= 4
                                ) {
                                    Text("تغيير", fontSize = 12.sp)
                                }
                            }
                            pinSavedMessage?.let {
                                Text(it, fontSize = 11.sp, color = Color(0xFF059669))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperSocialLinkEditorRow(
    item: SocialLinkItem,
    onSave: (title: String, url: String, isVisible: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(item.id, item.title) { mutableStateOf(item.title) }
    var url by remember(item.id, item.url) { mutableStateOf(item.url) }
    var isVisible by remember(item.id, item.isVisible) { mutableStateOf(item.isVisible) }

    val platformColor = try {
        Color(android.graphics.Color.parseColor(item.platform.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(platformColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getSocialIcon(item.platform),
                            contentDescription = null,
                            tint = if (item.platform == SocialPlatform.SNAPCHAT) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(item.platform.defaultNameAr, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isVisible) "ظاهر" else "مخفي",
                        fontSize = 11.sp,
                        color = if (isVisible) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = isVisible,
                        onCheckedChange = { checked ->
                            isVisible = checked
                            onSave(title, url, checked)
                        }
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف أو تصفير",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان الزر", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("الرابط الكامل", fontSize = 11.sp) },
                    placeholder = { Text(item.platform.hintUrl, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val effectiveVisible = if (url.isNotBlank()) true else isVisible
                        isVisible = effectiveVisible
                        onSave(title, url, effectiveVisible)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("حفظ", fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Renders ONLY links that the developer has configured and enabled (isVisible && url.isNotBlank).
 * When none are enabled (default), this composable renders nothing at all so buttons stay hidden.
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
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = "روابط التواصل والمواقع الرسمية",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val normalizedUrl = if (link.url.startsWith("http://") || link.url.startsWith("https://")) {
                                link.url
                            } else {
                                "https://${link.url}"
                            }
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)))
                            } catch (_: Exception) {}
                        },
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                            fontSize = 13.sp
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
