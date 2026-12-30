package com.example.canvas

import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class WebMediaCategory(val label: String) {
    IMAGES("صور من الإنترنت"),
    SHAPES("أشكال ورسومات")
}

data class WebMediaResult(
    val id: String,
    val title: String,
    val thumbUrl: String,
    val downloadUrl: String,
    val width: Int,
    val height: Int
)

object WebMediaRepository {

    private const val MAX_DOWNLOAD_BYTES = 12 * 1024 * 1024 // 12 MB safety cap
    private const val USER_AGENT = "ExamPaperEditorAndroid/1.0 (Educational Exam Builder)"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    val imageQuickChips: List<Pair<String, String>> = listOf(
        "خريطة العراق" to "Iraq map",
        "حيوانات" to "animal illustration",
        "نباتات" to "plant anatomy diagram",
        "الفضاء" to "solar system planets",
        "جسم الإنسان" to "human body organ diagram",
        "مختبر علوم" to "chemistry laboratory glassware",
        "أدوات مدرسية" to "school books stationery",
        "ساعة" to "analog clock face"
    )

    val shapeQuickChips: List<Pair<String, String>> = listOf(
        "أشكال هندسية" to "geometric shapes svg diagram",
        "دائرة كهربائية" to "electric circuit symbol diagram",
        "مغناطيس" to "magnet diagram svg",
        "هيكل عظمي" to "human skeleton diagram svg",
        "مصباح" to "light bulb icon svg",
        "بوصلة" to "compass rose svg",
        "مثلثات وزوايا" to "triangle angle geometry svg",
        "أيقونات تعليمية" to "education icon svg"
    )

    /**
     * Searches Wikimedia Commons public API (no API key required).
     * Requests server-rendered PNG thumbnails via iiurlwidth so SVG shapes/diagrams
     * download as crisp raster PNGs ready for Compose preview and PDF export.
     */
    suspend fun search(
        query: String,
        category: WebMediaCategory
    ): Result<List<WebMediaResult>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("اكتب كلمة للبحث أولاً."))
        }

        val refinedQuery = when (category) {
            WebMediaCategory.SHAPES -> "$cleanQuery filetype:drawing|bitmap"
            WebMediaCategory.IMAGES -> cleanQuery
        }

        try {
            val encoded = URLEncoder.encode(refinedQuery, "UTF-8")
            val apiUrl = "https://commons.wikimedia.org/w/api.php" +
                "?action=query" +
                "&format=json" +
                "&generator=search" +
                "&gsrnamespace=6" +
                "&gsrlimit=24" +
                "&gsrsearch=$encoded" +
                "&prop=imageinfo" +
                "&iiprop=url|size|mime" +
                "&iiurlwidth=800"

            val request = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذّر الاتصال بمكتبة الصور (${response.code}).")
                    )
                }
                val bodyStr = response.body?.string().orEmpty()
                if (bodyStr.isBlank()) {
                    return@withContext Result.success(emptyList())
                }

                val root = JSONObject(bodyStr)
                val pagesObj = root.optJSONObject("query")?.optJSONObject("pages")
                    ?: return@withContext Result.success(emptyList())

                val items = mutableListOf<WebMediaResult>()
                val keys = pagesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val pageObj = pagesObj.optJSONObject(key) ?: continue
                    val rawTitle = pageObj.optString("title", "")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .trim()
                    val infoArr = pageObj.optJSONArray("imageinfo") ?: continue
                    val info = infoArr.optJSONObject(0) ?: continue
                    val mime = info.optString("mime", "").lowercase()
                    val supportedMime = mime in setOf(
                        "image/png",
                        "image/jpeg",
                        "image/jpg",
                        "image/webp",
                        "image/svg+xml"
                    )
                    if (!supportedMime) continue

                    val thumbUrl = info.optString("thumburl", "")
                    val origUrl = info.optString("url", "")
                    val downloadUrl = when {
                        mime == "image/svg+xml" && thumbUrl.startsWith("https://") -> thumbUrl
                        thumbUrl.startsWith("https://") -> thumbUrl
                        origUrl.startsWith("https://") -> origUrl
                        else -> ""
                    }
                    val previewUrl = if (thumbUrl.startsWith("https://")) thumbUrl else downloadUrl
                    if (downloadUrl.isBlank() || previewUrl.isBlank()) continue

                    val w = info.optInt("thumbwidth", info.optInt("width", 400)).coerceAtLeast(1)
                    val h = info.optInt("thumbheight", info.optInt("height", 400)).coerceAtLeast(1)

                    items.add(
                        WebMediaResult(
                            id = key,
                            title = rawTitle.ifBlank { "صورة تعليمية" },
                            thumbUrl = previewUrl,
                            downloadUrl = downloadUrl,
                            width = w,
                            height = h
                        )
                    )
                }
                Result.success(items)
            }
        } catch (e: Exception) {
            val message = when {
                e.localizedMessage?.contains("Unable to resolve host", ignoreCase = true) == true ->
                    "لا يوجد اتصال بالإنترنت. تحقّق من الشبكة وأعد المحاولة."
                else ->
                    "تعذّر البحث الآن: ${e.localizedMessage ?: "خطأ في الاتصال"}"
            }
            Result.failure(IllegalStateException(message))
        }
    }

    /**
     * Downloads an image from an HTTPS/HTTP URL, validates that it decodes as a real Bitmap,
     * and returns raw bytes + extension for saving via ExamCanvasRepository.saveImageBytes.
     */
    suspend fun downloadImageBytes(url: String): Result<Pair<ByteArray, String>> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val parsed = try {
            Uri.parse(cleanUrl)
        } catch (_: Exception) {
            null
        }
        val scheme = parsed?.scheme?.lowercase()
        if (parsed == null || (scheme != "https" && scheme != "http") || parsed.host.isNullOrBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل رابط صورة صحيحاً يبدأ بـ https://"))
        }

        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل تحميل الصورة (${response.code}). تأكد أن الرابط يعمل.")
                    )
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("svg")) {
                    return@withContext Result.failure(
                        IllegalStateException("رابط SVG مباشر غير مدعوم، اختر صورة PNG أو JPG أو استخدم البحث.")
                    )
                }
                if (contentType.isNotBlank() && !contentType.startsWith("image/") && !contentType.contains("octet-stream")) {
                    return@withContext Result.failure(
                        IllegalStateException("الرابط لا يشير إلى صورة صالحة.")
                    )
                }

                val declaredLength = response.body?.contentLength() ?: -1L
                if (declaredLength > MAX_DOWNLOAD_BYTES) {
                    return@withContext Result.failure(
                        IllegalStateException("حجم الصورة كبير جداً (أكثر من 12 ميغابايت).")
                    )
                }

                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("لم يتم استلام بيانات الصورة."))
                if (bytes.size > MAX_DOWNLOAD_BYTES) {
                    return@withContext Result.failure(
                        IllegalStateException("حجم الصورة كبير جداً (أكثر من 12 ميغابايت).")
                    )
                }

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذّر قراءة الصورة المحملة. جرّب صورة أو رابطاً آخر.")
                    )
                }

                val ext = when {
                    contentType.contains("png") || cleanUrl.lowercase().contains(".png") -> "png"
                    contentType.contains("webp") || cleanUrl.lowercase().contains(".webp") -> "webp"
                    else -> "jpg"
                }
                Result.success(bytes to ext)
            }
        } catch (e: Exception) {
            val msg = if (e.localizedMessage?.contains("Unable to resolve host", ignoreCase = true) == true) {
                "لا يوجد اتصال بالإنترنت."
            } else {
                "تعذّر تحميل الصورة: ${e.localizedMessage ?: "خطأ غير معروف"}"
            }
            Result.failure(IllegalStateException(msg))
        }
    }
}
