package com.example.util

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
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

    private const val DEFAULT_APK_ASSET_NAME = "ExamPrinter-hussein_abu1_edward.apk"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkForUpdate(githubRepo: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = githubRepo.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix("/")
            .removeSuffix(".git")
        if (repo.isBlank() || !repo.contains("/")) {
            return@withContext UpdateCheckResult.Error("يرجى إدخال اسم مستودع GitHub بصيغة: username/repo")
        }

        try {
            val latestResult = fetchReleaseJson("https://api.github.com/repos/$repo/releases/latest")
                ?: fetchFirstReleaseFromList("https://api.github.com/repos/$repo/releases?per_page=5")

            val currentVer = BuildConfig.VERSION_NAME
            if (latestResult != null) {
                val rawTag = latestResult.optString("tag_name", "")
                val tagName = rawTag.removePrefix("v").removePrefix("V")
                val htmlUrl = latestResult.optString("html_url", "https://github.com/$repo/releases")
                val releaseNotes = latestResult.optString("body", "")
                    .ifBlank { "إصدار جديد متاح للتنزيل والتثبيت المباشر من داخل التطبيق." }

                var apkUrl = htmlUrl
                var hasApkAsset = false
                val assets = latestResult.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val url = asset.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                            apkUrl = url
                            hasApkAsset = true
                            break
                        }
                    }
                }

                return@withContext if (tagName.isNotBlank() && isUpdateAvailable(tagName, currentVer, BuildConfig.VERSION_CODE)) {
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

            // Fallback without REST API rate limit via web redirect
            val webTag = fetchLatestTagFromWebRedirect(repo)
            if (webTag != null) {
                val cleanTag = webTag.removePrefix("v").removePrefix("V")
                return@withContext if (isUpdateAvailable(cleanTag, currentVer, BuildConfig.VERSION_CODE)) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = cleanTag,
                        currentVersion = currentVer,
                        releaseNotes = "تحديث جديد متاح للتنزيل والتثبيت المباشر من داخل التطبيق.",
                        downloadUrl = "https://github.com/$repo/releases/download/v$cleanTag/$DEFAULT_APK_ASSET_NAME",
                        hasDirectApkAsset = true
                    )
                } else {
                    UpdateCheckResult.UpToDate(currentVersion = currentVer)
                }
            }

            UpdateCheckResult.Error("لم يتم العثور على إصدارات منشورة بعد في هذا المستودع.")
        } catch (e: Exception) {
            UpdateCheckResult.Error("تعذر فحص التحديثات: ${e.localizedMessage ?: "خطأ في الشبكة"}")
        }
    }

    private fun fetchLatestTagFromWebRedirect(repo: String): String? {
        return try {
            val request = Request.Builder()
                .url("https://github.com/$repo/releases/latest")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("User-Agent", "ExamPrinterApp/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                val marker = "/releases/tag/"
                val idx = finalUrl.indexOf(marker)
                if (idx >= 0) {
                    finalUrl.substring(idx + marker.length).substringBefore("?").substringBefore("#").trim()
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchReleaseJson(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/vnd.github.v3+json")
            .header("User-Agent", "ExamPrinterApp/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return try {
                JSONObject(body)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun fetchFirstReleaseFromList(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/vnd.github.v3+json")
            .header("User-Agent", "ExamPrinterApp/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return try {
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (!obj.optBoolean("draft", false)) {
                        return obj
                    }
                }
                null
            } catch (_: Exception) {
                null
            }
        }
    }

    internal fun isUpdateAvailable(latest: String, current: String, currentVersionCode: Int): Boolean {
        if (isNewerVersion(latest, current)) return true
        val parts = latest.split(".").mapNotNull { it.filter { ch -> ch.isDigit() }.toIntOrNull() }
        if (parts.size >= 3 && parts[0] == 1 && parts[1] == 0) {
            val expectedCode = parts[2] + 1
            if (expectedCode > currentVersionCode) return true
        }
        return false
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
