package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.ApkCompatibility
import com.example.util.InAppUpdateDownloader
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun InAppUpdateDialog(
    update: UpdateCheckResult.UpdateAvailable,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadMbText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }
    var signatureConflictFile by remember { mutableStateOf<String?>(null) }

    suspend fun handleDownloadedApk(apkFile: File) {
        when (val compat = InAppUpdateDownloader.verifyCompatibility(context, apkFile)) {
            is ApkCompatibility.Compatible -> {
                if (InAppUpdateDownloader.canInstallDirectly(context)) {
                    InAppUpdateDownloader.launchApkInstall(context, apkFile)
                    onDismiss()
                } else {
                    waitingForInstallPermission = true
                    InAppUpdateDownloader.requestInstallPermission(context)
                }
            }
            is ApkCompatibility.SignatureMismatch -> {
                val savedName = InAppUpdateDownloader.saveApkToDownloads(
                    context = context,
                    apkFile = apkFile,
                    fileName = "ExamPrinter-v${update.latestVersion}.apk"
                )
                signatureConflictFile = savedName ?: "ExamPrinter-v${update.latestVersion}.apk"
                errorText = "تعذر التحديث المباشر لأن النسخة المثبتة حالياً على هاتفك موقّعة بمفتاح قديم مختلف عن التحديث الجديد."
            }
            is ApkCompatibility.VersionDowngrade -> {
                errorText = "الإصدار الحالي على جهازك (${compat.currentCode}) أحدث أو مساوٍ لملف التحديث (${compat.newCode})."
            }
            is ApkCompatibility.PackageMismatch -> {
                errorText = "معرّف الحزمة في ملف التحديث (${compat.actual}) لا يطابق التطبيق الحالي."
            }
        }
    }

    fun startInternalDownloadAndInstall() {
        if (!update.hasDirectApkAsset) {
            errorText = "جاري تجهيز ملف الـ APK لهذا الإصدار على GitHub، يرجى المحاولة بعد دقيقة."
            return
        }
        errorText = null
        signatureConflictFile = null
        isDownloading = true
        downloadProgress = 0
        downloadMbText = ""
        scope.launch {
            val result = InAppUpdateDownloader.downloadApk(
                context = context,
                downloadUrl = update.downloadUrl,
                onProgress = { bytes, total, prog ->
                    downloadProgress = prog
                    val downloadedMb = String.format(Locale.US, "%.1f", bytes / (1024f * 1024f))
                    val totalMb = if (total > 0) String.format(Locale.US, "%.1f", total / (1024f * 1024f)) else "..."
                    downloadMbText = "$downloadedMb / $totalMb MB"
                }
            )
            isDownloading = false
            result.onSuccess { apkFile ->
                downloadedApk = apkFile
                handleDownloadedApk(apkFile)
            }.onFailure { err ->
                errorText = "تعذر تنزيل التحديث: ${err.localizedMessage ?: "خطأ في الشبكة"}"
            }
        }
    }

    // Resume installation automatically once user returns from enabling "Allow from this source"
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForInstallPermission) {
                if (InAppUpdateDownloader.canInstallDirectly(context)) {
                    waitingForInstallPermission = false
                    val readyFile = downloadedApk
                    if (readyFile != null && readyFile.exists()) {
                        InAppUpdateDownloader.launchApkInstall(context, readyFile)
                        onDismiss()
                    } else {
                        startInternalDownloadAndInstall()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp)
            )
        },
        title = {
            Text(
                text = "يتوفر تحديث جديد للتطبيق (v${update.latestVersion})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الإصدار الحالي: v${update.currentVersion}  ←  الجديد: v${update.latestVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = update.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "جاري التنزيل داخلياً (دون مغادرة التطبيق)...",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$downloadProgress%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = downloadMbText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else if (signatureConflictFile != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "تم حفظ التحديث الجديد في مجلد التنزيلات (Downloads) باسم:\n$signatureConflictFile\n\nيرجى حذف النسخة القديمة لمرة واحدة فقط ثم تثبيت الملف من التنزيلات، وبعدها ستعمل جميع التحديثات القادمة تلقائياً بدون حذف.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚡ تنزيل وتثبيت مباشر داخل التطبيق دون حذف النسخة السابقة، مع الحفاظ الكامل على جميع أسئلتك ومستنداتك المحفوظة.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (waitingForInstallPermission) {
                    Text(
                        text = "يرجى تفعيل إذن تثبيت التطبيقات من هذا المصدر للمتابعة التلقائية.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                errorText?.let { err ->
                    Text(
                        text = err,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            if (isDownloading) {
                Text(
                    text = "جاري التنزيل ($downloadProgress%)...",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else if (signatureConflictFile != null) {
                Button(
                    onClick = {
                        InAppUpdateDownloader.openAppUninstallSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("uninstall_old_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف النسخة القديمة")
                }
            } else {
                Button(
                    onClick = {
                        val existingFile = downloadedApk
                        if (existingFile != null && existingFile.exists()) {
                            scope.launch { handleDownloadedApk(existingFile) }
                        } else {
                            startInternalDownloadAndInstall()
                        }
                    },
                    modifier = Modifier.testTag("in_app_update_button")
                ) {
                    Icon(
                        imageVector = if (downloadedApk != null) Icons.Default.InstallMobile else Icons.Default.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (downloadedApk != null) "تثبيت التحديث الآن" else "تنزيل وتثبيت داخلياً")
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("لاحقاً")
                }
            }
        }
    )
}
