package com.example.canvas

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ExamItemType {
    TEXT,
    FRACTION,
    ROOT,
    ANGLE,
    IMAGE
}

data class ExamItem(
    val id: String = UUID.randomUUID().toString(),
    val type: ExamItemType = ExamItemType.TEXT,
    val text: String = "",
    val numerator: String = "",
    val denominator: String = "",
    val rootIndex: String = "",
    val rootArabicRtl: Boolean = true,
    val x: Float = 0.08f, // Normalized 0..1 relative to A4 width
    val y: Float = 0.08f, // Normalized 0..1 relative to A4 height
    val sizeSp: Float = 18f, // Base size on a 595pt A4 reference page
    val bold: Boolean = false,
    val colorHex: String = "#000000",
    val imagePath: String? = null,
    val imageWidthFraction: Float = 0.28f, // Relative to A4 width (0.08..0.95)
    val imageAspectRatio: Float = 1.16f, // width / height
    val imageAlpha: Float = 1.0f,
    val zIndex: Int = 0
)

data class ExamPage(
    val id: String = UUID.randomUUID().toString(),
    val items: List<ExamItem> = emptyList()
)

data class ExamDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "أسئلة امتحان نصف السنة",
    val pages: List<ExamPage> = defaultStarterPages(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

object ExamCanvasDefaults {
    private val arabicRegex = Regex("[\\u0600-\\u06FF]")

    fun hasArabic(text: String): Boolean = arabicRegex.containsMatchIn(text)

    fun defaultStarterItems(): List<ExamItem> = listOf(
        ExamItem(
            id = "starter_1",
            type = ExamItemType.TEXT,
            text = "بسم الله الرحمن الرحيم",
            x = 0.30f,
            y = 0.04f,
            sizeSp = 19f,
            bold = true,
            zIndex = 1
        ),
        ExamItem(
            id = "starter_2",
            type = ExamItemType.TEXT,
            text = "أسئلة امتحان نصف السنة",
            x = 0.25f,
            y = 0.11f,
            sizeSp = 22f,
            bold = true,
            zIndex = 2
        ),
        ExamItem(
            id = "starter_3",
            type = ExamItemType.TEXT,
            text = "المادة: __________    الصف: __________",
            x = 0.10f,
            y = 0.20f,
            sizeSp = 16f,
            bold = false,
            zIndex = 3
        ),
        ExamItem(
            id = "starter_4",
            type = ExamItemType.TEXT,
            text = "س1/ أجب عن الأسئلة الآتية:",
            x = 0.08f,
            y = 0.30f,
            sizeSp = 18f,
            bold = true,
            zIndex = 4
        )
    )
}

fun defaultStarterPages(): List<ExamPage> = listOf(
    ExamPage(items = ExamCanvasDefaults.defaultStarterItems())
)

object ExamCanvasJson {

    fun encodeDocument(doc: ExamDocument): String {
        val root = JSONObject()
        root.put("id", doc.id)
        root.put("title", doc.title)
        root.put("updatedAtMs", doc.updatedAtMs)
        val pagesArr = JSONArray()
        for (page in doc.pages) {
            val pObj = JSONObject()
            pObj.put("id", page.id)
            val itemsArr = JSONArray()
            for (item in page.items) {
                itemsArr.put(encodeItem(item))
            }
            pObj.put("items", itemsArr)
            pagesArr.put(pObj)
        }
        root.put("pages", pagesArr)
        return root.toString()
    }

    fun decodeDocument(raw: String): ExamDocument? {
        if (raw.isBlank()) return null
        return try {
            val root = JSONObject(raw)
            val pagesArr = root.optJSONArray("pages") ?: JSONArray()
            val pages = mutableListOf<ExamPage>()
            for (i in 0 until pagesArr.length()) {
                val pObj = pagesArr.optJSONObject(i) ?: continue
                val itemsArr = pObj.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<ExamItem>()
                for (j in 0 until itemsArr.length()) {
                    val iObj = itemsArr.optJSONObject(j) ?: continue
                    items.add(decodeItem(iObj))
                }
                pages.add(
                    ExamPage(
                        id = pObj.optString("id", UUID.randomUUID().toString()),
                        items = items
                    )
                )
            }
            if (pages.isEmpty()) {
                pages.add(ExamPage(items = ExamCanvasDefaults.defaultStarterItems()))
            }
            ExamDocument(
                id = root.optString("id", UUID.randomUUID().toString()),
                title = root.optString("title", "أسئلة امتحان نصف السنة"),
                pages = pages,
                updatedAtMs = root.optLong("updatedAtMs", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeDocumentsList(docs: List<ExamDocument>): String {
        val arr = JSONArray()
        for (doc in docs) {
            arr.put(JSONObject(encodeDocument(doc)))
        }
        return arr.toString()
    }

    fun decodeDocumentsList(raw: String): List<ExamDocument> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<ExamDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                decodeDocument(obj.toString())?.let { result.add(it) }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeItem(item: ExamItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("type", item.type.name)
        put("text", item.text)
        put("numerator", item.numerator)
        put("denominator", item.denominator)
        put("rootIndex", item.rootIndex)
        put("rootArabicRtl", item.rootArabicRtl)
        put("x", item.x.toDouble())
        put("y", item.y.toDouble())
        put("sizeSp", item.sizeSp.toDouble())
        put("bold", item.bold)
        put("colorHex", item.colorHex)
        put("imagePath", item.imagePath ?: "")
        put("imageWidthFraction", item.imageWidthFraction.toDouble())
        put("imageAspectRatio", item.imageAspectRatio.toDouble())
        put("imageAlpha", item.imageAlpha.toDouble())
        put("zIndex", item.zIndex)
    }

    private fun decodeItem(obj: JSONObject): ExamItem {
        val typeName = obj.optString("type", ExamItemType.TEXT.name)
        val type = try {
            ExamItemType.valueOf(typeName)
        } catch (_: Exception) {
            ExamItemType.TEXT
        }
        return ExamItem(
            id = obj.optString("id", UUID.randomUUID().toString()),
            type = type,
            text = obj.optString("text", ""),
            numerator = obj.optString("numerator", ""),
            denominator = obj.optString("denominator", ""),
            rootIndex = obj.optString("rootIndex", ""),
            rootArabicRtl = obj.optBoolean("rootArabicRtl", true),
            x = obj.optDouble("x", 0.08).toFloat().coerceIn(0f, 0.96f),
            y = obj.optDouble("y", 0.08).toFloat().coerceIn(0f, 0.96f),
            sizeSp = obj.optDouble("sizeSp", 18.0).toFloat().coerceIn(8f, 64f),
            bold = obj.optBoolean("bold", false),
            colorHex = obj.optString("colorHex", "#000000"),
            imagePath = obj.optString("imagePath").takeIf { it.isNotBlank() },
            imageWidthFraction = obj.optDouble("imageWidthFraction", 0.28).toFloat().coerceIn(0.08f, 0.98f),
            imageAspectRatio = obj.optDouble("imageAspectRatio", 1.16).toFloat().coerceIn(0.2f, 5.0f),
            imageAlpha = obj.optDouble("imageAlpha", 1.0).toFloat().coerceIn(0.15f, 1.0f),
            zIndex = obj.optInt("zIndex", 0)
        )
    }
}
