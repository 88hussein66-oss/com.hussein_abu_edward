package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.util.AppIconManager
import com.example.util.AppIconPreset
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.example.util.sha256Hex
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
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
const val APPROVED_ADMIN_EMAIL = "88hussein66@gmail.com"

data class DeveloperSettingsState(
    val socialLinks: List<SocialLinkItem> = emptyList(),
    val githubRepo: String = DEFAULT_GITHUB_REPO,
    val appIconId: String = AppIconPreset.DEFAULT.id,
    val isCloudSynced: Boolean = false,
    val cloudStatusMessage: String? = null
)

class DeveloperSettingsManager(
    context: Context,
    enableCloudSync: Boolean = true
) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("hussein_abu_edward_dev_prefs", Context.MODE_PRIVATE)

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val firestore: FirebaseFirestore? = if (enableCloudSync) {
        try {
            FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<DeveloperSettingsState> = _state.asStateFlow()

    init {
        // Remove any legacy locally cached PIN so no credential ever resides on disk or in APK
        if (prefs.contains("developer_pin")) {
            prefs.edit().remove("developer_pin").apply()
        }
        if (enableCloudSync && firestore != null) {
            observeRemoteSocialSettings()
        }
    }

    fun defaultPresetLinks(): List<SocialLinkItem> = listOf(
        SocialLinkItem(id = "fb", platform = SocialPlatform.FACEBOOK, title = "فيس بوك", url = "", isVisible = false),
        SocialLinkItem(id = "tg", platform = SocialPlatform.TELEGRAM, title = "تيليجرام", url = "", isVisible = false),
        SocialLinkItem(id = "wa", platform = SocialPlatform.WHATSAPP, title = "واتساب", url = "", isVisible = false),
        SocialLinkItem(id = "sc", platform = SocialPlatform.SNAPCHAT, title = "سناب شات", url = "", isVisible = false),
        SocialLinkItem(id = "yt", platform = SocialPlatform.YOUTUBE, title = "يوتيوب", url = "", isVisible = false),
        SocialLinkItem(id = "ig", platform = SocialPlatform.INSTAGRAM, title = "إنستغرام", url = "", isVisible = false),
        SocialLinkItem(id = "web", platform = SocialPlatform.WEBSITE, title = "الموقع الرسمي", url = "", isVisible = false)
    )

    private fun loadInitialState(): DeveloperSettingsState {
        val rawJson = prefs.getString("social_links_json", null)
        val links = if (rawJson.isNullOrBlank()) {
            defaultPresetLinks()
        } else {
            parseLinks(rawJson)
        }
        val savedRepo = prefs.getString("github_repo", null)
        val githubRepo = if (savedRepo.isNullOrBlank()) DEFAULT_GITHUB_REPO else savedRepo
        val savedIconId = AppIconPreset.fromId(prefs.getString("app_icon_id", AppIconPreset.DEFAULT.id)).id
        return DeveloperSettingsState(
            socialLinks = links,
            githubRepo = githubRepo,
            appIconId = savedIconId,
            isCloudSynced = false
        )
    }

    private fun observeRemoteSocialSettings() {
        val db = firestore ?: return
        val path = "public_config/social_settings"
        repoScope.launch {
            db.document(path)
                .snapshots()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                .collect { snapshot ->
                    applyRemoteSocialSnapshot(snapshot)
                }
        }
    }

    private fun applyRemoteSocialSnapshot(snapshot: DocumentSnapshot) {
        if (!snapshot.exists()) return
        val remoteRepo = (snapshot.getString("githubRepo") ?: "").trim()
            .ifBlank { _state.value.githubRepo }
        val rawList = snapshot.get("socialLinks") as? List<*>
        val parsedRemote = rawList?.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val platformName = (map["platform"] as? String) ?: SocialPlatform.OTHER.name
            val platform = SocialPlatform.entries.firstOrNull { it.name == platformName } ?: SocialPlatform.OTHER
            val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val title = (map["title"] as? String)?.takeIf { it.isNotBlank() } ?: platform.defaultNameAr
            val url = (map["url"] as? String) ?: ""
            val isVisible = (map["isVisible"] as? Boolean) ?: false
            SocialLinkItem(
                id = id,
                platform = platform,
                title = title,
                url = url,
                isVisible = isVisible
            )
        }

        val finalLinks = parsedRemote ?: _state.value.socialLinks
        val remoteIconRaw = snapshot.getString("appIconId")
        val finalIconId = if (!remoteIconRaw.isNullOrBlank()) {
            AppIconPreset.fromId(remoteIconRaw).id
        } else {
            _state.value.appIconId
        }
        cacheLocalState(finalLinks, remoteRepo, finalIconId)
        AppIconManager.scheduleIconUpdate(appContext, finalIconId)
        _state.value = _state.value.copy(
            socialLinks = finalLinks,
            githubRepo = remoteRepo,
            appIconId = finalIconId,
            isCloudSynced = true
        )
    }

    private fun parseLinks(rawJson: String): List<SocialLinkItem> {
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<SocialLinkItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val platformName = obj.optString("platform", SocialPlatform.OTHER.name)
                val platform = SocialPlatform.entries.firstOrNull { it.name == platformName }
                    ?: SocialPlatform.OTHER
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
        } catch (_: Exception) {
            defaultPresetLinks()
        }
    }

    private fun cacheLocalState(
        links: List<SocialLinkItem>,
        githubRepo: String,
        appIconId: String = _state.value.appIconId
    ) {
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
        prefs.edit()
            .putString("social_links_json", arr.toString())
            .putString("github_repo", githubRepo)
            .putString("app_icon_id", AppIconPreset.fromId(appIconId).id)
            .apply()
    }

    private fun saveLinks(links: List<SocialLinkItem>) {
        cacheLocalState(links, _state.value.githubRepo, _state.value.appIconId)
        _state.value = _state.value.copy(socialLinks = links)
        syncSocialSettingsAsync()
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
            .take(200)
        cacheLocalState(_state.value.socialLinks, cleaned, _state.value.appIconId)
        _state.value = _state.value.copy(githubRepo = cleaned)
        syncSocialSettingsAsync()
    }

    suspend fun publishAppIconUpdate(iconId: String): Result<Unit> {
        val preset = AppIconPreset.fromId(iconId)
        cacheLocalState(_state.value.socialLinks, _state.value.githubRepo, preset.id)
        AppIconManager.scheduleIconUpdate(appContext, preset.id)
        _state.value = _state.value.copy(appIconId = preset.id)
        return publishSocialSettingsToCloud()
    }

    private fun syncSocialSettingsAsync() {
        if (firestore == null) return
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }
        if (uid.isNullOrBlank()) return
        repoScope.launch {
            publishSocialSettingsToCloud()
        }
    }

    suspend fun publishSocialSettingsToCloud(): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("قاعدة البيانات السحابية غير مهيأة"))
        val path = "public_config/social_settings"
        return try {
            val uid = Firebase.auth.currentUser?.uid
                ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google المعتمد أولاً")
            val linksPayload = _state.value.socialLinks.take(30).map { item ->
                mapOf(
                    "id" to item.id,
                    "platform" to item.platform.name,
                    "title" to item.title,
                    "url" to item.url,
                    "isVisible" to item.isVisible
                )
            }
            val payload = mapOf(
                "socialLinks" to linksPayload,
                "githubRepo" to _state.value.githubRepo.take(200),
                "appIconId" to AppIconPreset.fromId(_state.value.appIconId).id,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            _state.value = _state.value.copy(
                isCloudSynced = true,
                cloudStatusMessage = "تمت مزامنة الإعدادات والروابط سحابياً"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            _state.value = _state.value.copy(
                cloudStatusMessage = "تعذر الحفظ السحابي: ${e.localizedMessage ?: "خطأ غير معروف"}"
            )
            Result.failure(e)
        }
    }

    suspend fun isRemotePasswordConfigured(): Result<Boolean> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح"))
        val path = "public_config/admin_meta"
        return try {
            Firebase.auth.currentUser?.uid
                ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً")
            val doc = db.document(path).get().await()
            val configured = doc.exists() && (doc.getBoolean("hasPasswordConfigured") == true)
            Result.success(configured)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun verifyRemotePin(input: String): Result<Boolean> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح"))
        val cleaned = normalizePinInput(input)
        if (cleaned.length < 4) return Result.success(false)

        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً"))

        val email = Firebase.auth.currentUser?.email
        val path = "admin_sessions/$uid"
        return try {
            val attemptHash = sha256Hex(cleaned)
            val payload = mutableMapOf<String, Any>(
                "uid" to uid,
                "attemptSha256" to attemptHash,
                "verifiedAt" to FieldValue.serverTimestamp()
            )
            if (!email.isNullOrBlank()) {
                payload["email"] = email
            }
            db.document(path).set(payload).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                // Hash rejected or master secret not configured/authorized
                handleFirestoreError(e, OperationType.WRITE, path)
                Result.success(false)
            } else {
                handleFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun initializeRemotePin(newPin: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح"))
        val cleaned = normalizePinInput(newPin)
        if (cleaned.length < 4) {
            return Result.failure(IllegalArgumentException("يجب أن تكون كلمة السر 4 أحرف على الأقل"))
        }

        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً"))

        val uid = currentUser.uid
        val hash = sha256Hex(cleaned)
        val secretPath = "admin_secrets/master"
        val sessionPath = "admin_sessions/$uid"
        val metaPath = "public_config/admin_meta"

        return try {
            // 1. Write remote SHA-256 secret (only allowed once by bootstrapped owner)
            db.document(secretPath).set(
                mapOf(
                    "passcodeSha256" to hash,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Establish verified admin session
            val sessionPayload = mutableMapOf<String, Any>(
                "uid" to uid,
                "attemptSha256" to hash,
                "verifiedAt" to FieldValue.serverTimestamp()
            )
            val email = currentUser.email
            if (!email.isNullOrBlank()) {
                sessionPayload["email"] = email
            }
            db.document(sessionPath).set(sessionPayload).await()

            // 3. Mark admin_meta configured
            db.document(metaPath).set(
                mapOf(
                    "hasPasswordConfigured" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 4. Publish initial social settings doc if not yet published
            publishSocialSettingsToCloud()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, secretPath)
            Result.failure(e)
        }
    }

    suspend fun updateRemotePin(newPin: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح"))
        val cleaned = normalizePinInput(newPin)
        if (cleaned.length < 4) {
            return Result.failure(IllegalArgumentException("يجب أن تكون كلمة السر 4 أحرف على الأقل"))
        }

        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً"))

        val uid = currentUser.uid
        val newHash = sha256Hex(cleaned)
        val secretPath = "admin_secrets/master"
        val sessionPath = "admin_sessions/$uid"

        return try {
            // Set/rotate master hash (works whether first-time creation or rotation by authorized admin)
            db.document(secretPath).set(
                mapOf(
                    "passcodeSha256" to newHash,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Mark remote password configured
            db.document("public_config/admin_meta").set(
                mapOf(
                    "hasPasswordConfigured" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Rotate current session hash to match updated master hash
            val sessionPayload = mutableMapOf<String, Any>(
                "uid" to uid,
                "attemptSha256" to newHash,
                "verifiedAt" to FieldValue.serverTimestamp()
            )
            val email = currentUser.email
            if (!email.isNullOrBlank()) {
                sessionPayload["email"] = email
            }
            db.document(sessionPath).set(sessionPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, secretPath)
            Result.failure(e)
        }
    }

    fun clearCloudStatusMessage() {
        _state.value = _state.value.copy(cloudStatusMessage = null)
    }

    companion object {
        fun isApprovedAdminEmail(email: String?, isEmailVerified: Boolean): Boolean {
            return isEmailVerified &&
                email?.trim()?.equals(APPROVED_ADMIN_EMAIL, ignoreCase = true) == true
        }

        fun normalizePinInput(input: String): String {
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
    }
}
