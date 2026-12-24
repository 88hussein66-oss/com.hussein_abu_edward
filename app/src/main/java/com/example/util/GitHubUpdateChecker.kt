package com.example.util

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
            val releaseJson = when {
                latestResult != null -> latestResult
                else -> fetchFirstReleaseFromList("https://api.github.com/repos/$repo/releases?per_page=5")
            } ?: return@withContext UpdateCheckResult.Error("لم يتم العثور على إصدارات منشورة بعد في هذا المستودع.")

            val tagName = releaseJson.optString("tag_name", "").removePrefix("v").removePrefix("V")
            val htmlUrl = releaseJson.optString("html_url", "https://github.com/$repo/releases")
            val releaseNotes = releaseJson.optString("body", "")
                .ifBlank { "إصدار جديد متاح للتنزيل والتثبيت المباشر من داخل التطبيق." }

            var apkUrl = htmlUrl
            var hasApkAsset = false
            val assets = releaseJson.optJSONArray("assets")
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
        } catch (e: Exception) {
            UpdateCheckResult.Error("تعذر فحص التحديثات: ${e.localizedMessage ?: "خطأ في الشبكة"}")
        }
    }

    private fun fetchReleaseJson(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github.v3+json")
            .header("Cache-Control", "no-cache")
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
            .header("Accept", "application/vnd.github.v3+json")
            .header("Cache-Control", "no-cache")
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
