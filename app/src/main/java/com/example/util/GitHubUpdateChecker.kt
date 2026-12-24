package com.example.util

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val latestVersion: String,
        val currentVersion: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val hasDirectApkAsset: Boolean = false
    ) : UpdateCheckResult()

    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object GitHubUpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(githubRepo: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = githubRepo.trim()
        if (repo.isBlank() || !repo.contains("/")) {
            return@withContext UpdateCheckResult.Error("يرجى إدخال اسم مستودع GitHub بصيغة: username/repo")
        }

        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "ExamPrinterApp/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateCheckResult.Error("لم يتم العثور على إصدارات منشورة (Releases) في هذا المستودع بعد.")
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("تعذر الاتصال بـ GitHub (رمز الاستجابة: ${response.code})")
                }

                val bodyStr = response.body?.string() ?: ""
                val json = JSONObject(bodyStr)
                val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V")
                val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")
                val releaseNotes = json.optString("body", "").ifBlank { "إصدار جديد متاح للتثبيت المباشر من داخل التطبيق." }

                // Prefer direct .apk asset URL if uploaded to GitHub Release
                var apkUrl = htmlUrl
                var hasApkAsset = false
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", htmlUrl)
                            hasApkAsset = apkUrl.endsWith(".apk", ignoreCase = true)
                            break
                        }
                    }
                }

                val currentVer = BuildConfig.VERSION_NAME
                if (tagName.isNotBlank() && isNewerVersion(tagName, currentVer)) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = tagName,
                        currentVersion = currentVer,
                        releaseNotes = releaseNotes,
                        downloadUrl = apkUrl,
                        hasDirectApkAsset = hasApkAsset
                    )
                } else {
                    UpdateCheckResult.UpToDate(currentVersion = currentVer)
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("خطأ في الاتصال بالإنترنت أو GitHub: ${e.localizedMessage ?: "غير معروف"}")
        }
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = latest.split(".").mapNotNull { it.filter { ch -> ch.isDigit() }.toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.filter { ch -> ch.isDigit() }.toIntOrNull() }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
