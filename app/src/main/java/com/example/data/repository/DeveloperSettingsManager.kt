package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SocialPlatform(val defaultNameAr: String, val colorHex: String, val hintUrl: String) {
    FACEBOOK("فيس بوك", "#1877F2", "https://facebook.com/..."),
    TELEGRAM("تيليجرام", "#0088CC", "https://t.me/..."),
    WHATSAPP("واتساب", "#25D366", "https://wa.me/964..."),
    SNAPCHAT("سناب شات", "#FFFC00", "https://snapchat.com/add/..."),
    YOUTUBE("يوتيوب", "#FF0000", "https://youtube.com/@..."),
    INSTAGRAM("إنستغرام", "#E4405F", "https://instagram.com/..."),
    WEBSITE("موقع إلكتروني", "#1E3A8A", "https://example.com"),
    OTHER("رابط آخر", "#059669", "https://...")
}

data class SocialLinkItem(
    val id: String = UUID.randomUUID().toString(),
    val platform: SocialPlatform,
    val title: String,
    val url: String = "",
    val isVisible: Boolean = false
)

const val DEFAULT_GITHUB_REPO = "88hussein66-oss/com.hussein_abu_edward"

const val DEFAULT_DEVELOPER_PIN = "Abu_Edward1986"

data class DeveloperSettingsState(
    val socialLinks: List<SocialLinkItem> = emptyList(),
    val githubRepo: String = DEFAULT_GITHUB_REPO,
    val developerPin: String = DEFAULT_DEVELOPER_PIN
)

class DeveloperSettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("hussein_abu_edward_dev_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<DeveloperSettingsState> = _state.asStateFlow()

    private fun defaultPresetLinks(): List<SocialLinkItem> = listOf(
        SocialLinkItem(id = "fb", platform = SocialPlatform.FACEBOOK, title = "فيس بوك", url = "", isVisible = false),
        SocialLinkItem(id = "tg", platform = SocialPlatform.TELEGRAM, title = "تيليجرام", url = "", isVisible = false),
        SocialLinkItem(id = "wa", platform = SocialPlatform.WHATSAPP, title = "واتساب", url = "", isVisible = false),
        SocialLinkItem(id = "sc", platform = SocialPlatform.SNAPCHAT, title = "سناب شات", url = "", isVisible = false),
        SocialLinkItem(id = "yt", platform = SocialPlatform.YOUTUBE, title = "يوتيوب", url = "", isVisible = false),
        SocialLinkItem(id = "ig", platform = SocialPlatform.INSTAGRAM, title = "إنستغرام", url = "", isVisible = false),
        SocialLinkItem(id = "web", platform = SocialPlatform.WEBSITE, title = "الموقع الرسمي", url = "", isVisible = false)
    )

    private fun loadState(): DeveloperSettingsState {
        val rawJson = prefs.getString("social_links_json", null)
        val links = if (rawJson.isNullOrBlank()) {
            defaultPresetLinks()
        } else {
            parseLinks(rawJson)
        }
        val savedRepo = prefs.getString("github_repo", null)
        val githubRepo = if (savedRepo.isNullOrBlank()) DEFAULT_GITHUB_REPO else savedRepo
        val savedPin = prefs.getString("developer_pin", null)
        val pin = if (savedPin.isNullOrBlank() || savedPin == "2026") {
            prefs.edit().putString("developer_pin", DEFAULT_DEVELOPER_PIN).apply()
            DEFAULT_DEVELOPER_PIN
        } else {
            savedPin
        }
        return DeveloperSettingsState(
            socialLinks = links,
            githubRepo = githubRepo,
            developerPin = pin
        )
    }

    private fun parseLinks(rawJson: String): List<SocialLinkItem> {
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<SocialLinkItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val platformName = obj.optString("platform", SocialPlatform.OTHER.name)
                val platform = try {
                    SocialPlatform.valueOf(platformName)
                } catch (e: Exception) {
                    SocialPlatform.OTHER
                }
                result.add(
                    SocialLinkItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        platform = platform,
                        title = obj.optString("title", platform.defaultNameAr),
                        url = obj.optString("url", ""),
                        isVisible = obj.optBoolean("isVisible", false)
                    )
                )
            }
            if (result.isEmpty()) defaultPresetLinks() else result
        } catch (e: Exception) {
            defaultPresetLinks()
        }
    }

    private fun saveLinks(links: List<SocialLinkItem>) {
        val arr = JSONArray()
        for (item in links) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("platform", item.platform.name)
            obj.put("title", item.title)
            obj.put("url", item.url)
            obj.put("isVisible", item.isVisible)
            arr.put(obj)
        }
        prefs.edit().putString("social_links_json", arr.toString()).apply()
        _state.value = _state.value.copy(socialLinks = links)
    }

    fun updateSocialLink(id: String, title: String, url: String, isVisible: Boolean) {
        val updated = _state.value.socialLinks.map { item ->
            if (item.id == id) {
                item.copy(
                    title = title.trim().ifBlank { item.platform.defaultNameAr },
                    url = url.trim(),
                    isVisible = isVisible
                )
            } else {
                item
            }
        }
        saveLinks(updated)
    }

    fun addCustomLink(platform: SocialPlatform, title: String, url: String, isVisible: Boolean = true) {
        val newItem = SocialLinkItem(
            id = UUID.randomUUID().toString(),
            platform = platform,
            title = title.trim().ifBlank { platform.defaultNameAr },
            url = url.trim(),
            isVisible = isVisible
        )
        saveLinks(_state.value.socialLinks + newItem)
    }

    fun removeCustomLink(id: String) {
        val defaultIds = setOf("fb", "tg", "wa", "sc", "yt", "ig", "web")
        val updated = if (id in defaultIds) {
            _state.value.socialLinks.map {
                if (it.id == id) it.copy(url = "", isVisible = false) else it
            }
        } else {
            _state.value.socialLinks.filterNot { it.id == id }
        }
        saveLinks(updated)
    }

    fun updateGithubRepo(repo: String) {
        val cleaned = repo.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix("/")
            .removeSuffix(".git")
        prefs.edit().putString("github_repo", cleaned).apply()
        _state.value = _state.value.copy(githubRepo = cleaned)
    }

    private fun normalizePinInput(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\u200B', '\u200C', '\u200D', '\u200E', '\u200F', '\uFEFF',
                in '\u202A'..'\u202E', in '\u2066'..'\u2069' -> continue
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    fun updateDeveloperPin(newPin: String) {
        val cleaned = normalizePinInput(newPin)
        if (cleaned.length >= 4) {
            prefs.edit().putString("developer_pin", cleaned).apply()
            _state.value = _state.value.copy(developerPin = cleaned)
        }
    }

    fun verifyPin(input: String): Boolean {
        val cleaned = normalizePinInput(input)
        val current = _state.value.developerPin
        if (cleaned == current) return true
        // Allow case-insensitive match for the default admin passphrase (helps mobile auto-cap IMEs)
        if (current == DEFAULT_DEVELOPER_PIN && cleaned.equals(DEFAULT_DEVELOPER_PIN, ignoreCase = true)) {
            return true
        }
        return false
    }
}
