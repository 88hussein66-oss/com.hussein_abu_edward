package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

/**
 * Minimalist update prompt showing the update logo, installed vs new version,
 * and a single download/update action — zero release notes or extra instructions.
 */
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
    var errorText by remember { mutableStateOf<String?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }
    var signatureConflict by remember { mutableStateOf(false) }

    suspend fun handleDownloadedApk(apkFile: File) {
        when (InAppUpdateDownloader.verifyCompatibility(context, apkFile)) {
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
                InAppUpdateDownloader.saveApkToDownloads(
                    context = context,
                    apkFile = apkFile,
                    fileName = "ExamPrinter-v${update.latestVersion}.apk"
                )
                signatureConflict = true
            }
            is ApkCompatibility.VersionDowngrade,
            is ApkCompatibility.PackageMismatch -> {
                errorText = "تعذر التحديث"
            }
        }
    }

    fun startDownload() {
        if (!update.hasDirectApkAsset) {
            errorText = "التحديث قيد التجهيز"
            return
        }
        errorText = null
        signatureConflict = false
        isDownloading = true
        downloadProgress = 0
        scope.launch {
            val result = InAppUpdateDownloader.downloadApk(
                context = context,
                downloadUrl = update.downloadUrl,
                onProgress = { _, _, prog ->
                    downloadProgress = prog
                }
            )
            isDownloading = false
            result.onSuccess { apkFile ->
                downloadedApk = apkFile
                handleDownloadedApk(apkFile)
            }.onFailure {
                errorText = "تعذر التنزيل"
            }
        }
    }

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
                        startDownload()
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
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0F2FE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "شعار التحديث",
                    tint = Color(0xFF0284C7),
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = "تحديث",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0C4A6E),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact installed -> new version comparison row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("update_installed_version"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "المثبت",
                                fontSize = 10.5.sp,
                                color = Color(0xFF475569),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "v${update.currentVersion}",
                                fontSize = 13.sp,
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(18.dp)
                    )

                    Surface(
                        color = Color(0xFFE0F2FE),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("update_latest_version"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "الجديد",
                                fontSize = 10.5.sp,
                                color = Color(0xFF0369A1),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "v${update.latestVersion}",
                                fontSize = 13.sp,
                                color = Color(0xFF0C4A6E),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "$downloadProgress%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0284C7)
                    )
                } else if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (!isDownloading) {
                if (signatureConflict) {
                    Button(
                        onClick = { InAppUpdateDownloader.openAppUninstallSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("uninstall_old_app_button")
                    ) {
                        Text("تحديث", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            val existingFile = downloadedApk
                            if (existingFile != null && existingFile.exists()) {
                                scope.launch { handleDownloadedApk(existingFile) }
                            } else {
                                startDownload()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("in_app_update_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "تنزيل التحديث",
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (downloadedApk != null) " تثبيت" else " تنزيل",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء")
                }
            }
        }
    )
}
