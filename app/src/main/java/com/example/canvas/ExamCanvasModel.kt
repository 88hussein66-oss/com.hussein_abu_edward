package com.example.canvas

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ExamItemType {
    TEXT,
    FRACTION,
    ROOT,
    ANGLE,
    SHAPE,
    DIVIDER,
    IMAGE,
    TABLE
}

enum class ExamShapeKind(val labelAr: String) {
    LINE("خط مستقيم"),
    RAY("شعاع"),
    PARALLEL_LINES("متوازيان"),
    PERPENDICULAR_LINES("متعامدان"),
    INTERSECTING_LINES("متقاطعان"),
    TRIANGLE("مثلث"),
    SQUARE("مربع"),
    RECTANGLE("مستطيل"),
    CIRCLE("دائرة")
}

enum class PageBorderStyle(val labelAr: String) {
    DASH_DOT("إطار منقط-شرطة (رسمي)"),
    SOLID("إطار مفرد متصل"),
    DOUBLE_LINE("إطار مزدوج رسمي"),
    THICK_INNER_THIN("عريض خارجي ورفيع داخلي"),
    ORNATE_CORNERS("إطار بزوايا مزخرفة"),
    ROUNDED_FRAME("إطار بزوايا دائرية"),
    DOUBLE_ORNATE_DIAMOND("إطار مزدوج معينات"),
    TRIPLE_CLASSIC("إطار ثلاثي كلاسيكي"),
    SCALLOPED_CORNERS("زوايا مقوّسة فاخرة"),
    BRAIDED_DASH("إطار متقطع مزدوج"),
    INNER_DOTS("إطار منقط داخلي"),
    BOOK_FRAME("إطار كتاب أكاديمي"),
    NONE("بدون إطار")
}

enum class WatermarkMode(val labelAr: String) {
    NONE("بدون علامة مائية"),
    TEXT("نص مائي"),
    IMAGE("صورة مائية")
}

data class WatermarkConfig(
    val mode: WatermarkMode = WatermarkMode.NONE,
    val text: String = "نسخة أصلية",
    val colorHex: String = "#1E3A8A",
    val fontSizeSp: Float = 44f,
    val alpha: Float = 0.14f,
    val rotationDeg: Float = -35f,
    val imagePath: String? = null,
    val imageWidthFraction: Float = 0.52f,
    val bold: Boolean = true
)

enum class HeaderRibbonStyle(val labelAr: String) {
    SWALLOW_TAIL("شريط مطوي"),
    DOUBLE_FRAME("إطار مزدوج"),
    ARCH_CREST("قوس ملكي"),
    ROUNDED_PILL("كبسولة أنيقة"),
    DIAMOND_TAG("وسام ماسي"),
    OCTAGON_PLAQUE("لوحة مثمنة"),
    HEXAGON_BADGE("شارة سداسية"),
    CLOUD_BANNER("سحابة مزخرفة"),
    BRACKET_FRAME("إطار أقواس"),
    SHIELD_CREST("درع رسمي"),
    NONE("بدون إطار")
}

enum class HeaderDividerStyle(val labelAr: String) {
    DOUBLE_LINE("خط مزدوج"),
    SINGLE_LINE("خط مفرد"),
    ORNATE_DIAMOND("معين زخرفي"),
    WAVE("متموج أنيق"),
    DASHED("متقطع"),
    DOUBLE_DOTS("مزدوج بنقاط"),
    TRIPLE_LINE("خط ثلاثي"),
    STAR_CENTER("نجمة وسطية"),
    NONE("بدون خط")
}

enum class HeaderOrnament(val labelAr: String) {
    NONE("بدون شكل"),
    STARS("نجوم"),
    CRESCENT_STAR("هلال ونجمة"),
    ROSETTE("وردة زخرفية"),
    DIAMONDS("معينات"),
    LAUREL_CREST("إكليل"),
    CROWN("تاج التفوق"),
    CORNER_FLOURISH("زوايا مزخرفة"),
    FEATHER_QUILL("ريشة قلم"),
    BOOK_ICON("كتاب مفتوح"),
    FLORAL_ARCH("قوس زهري"),
    TRIPLE_DOTS("نقاط ماسية"),
    SPARKLES("بريق ونجوم")
}

data class ExamHeaderFooter(
    val showHeader: Boolean = true,
    val showFooter: Boolean = true,
    val borderStyle: PageBorderStyle = PageBorderStyle.DASH_DOT,
    val headerRibbonStyle: HeaderRibbonStyle = HeaderRibbonStyle.SWALLOW_TAIL,
    val headerDividerStyle: HeaderDividerStyle = HeaderDividerStyle.DOUBLE_LINE,
    val headerOrnament: HeaderOrnament = HeaderOrnament.NONE,
    val headerAccentColorHex: String = "#000000",
    val showFooterDivider: Boolean = true,
    val repeatHeaderOnAllPages: Boolean = false,
    val repeatFooterOnAllPages: Boolean = false,
    val allowWriteInFooterMargin: Boolean = false,
    val isEnglishTemplate: Boolean = false,
    // Adjustable font sizes (pt/sp on 595pt A4 sheet) for top & bottom margins
    val basmalahFontSizeSp: Float = 15f,
    val headerFontSizeSp: Float = 11f,
    val headerTitleFontSizeSp: Float = 11.2f,
    val footerFontSizeSp: Float = 11f,
    // Selected Arabic/exam font family key (ExamFontOption.name)
    val fontFamilyName: String = "CAIRO",
    // Draggable / resizable top header center ribbon frame controls
    val headerRibbonWidthScale: Float = 1.0f,
    val headerRibbonHeightScale: Float = 1.0f,
    val headerRibbonOffsetXPt: Float = 0f,
    val headerRibbonOffsetYPt: Float = 0f,
    // Draggable offsets (PDF pt) for every header/footer text block & footer divider
    val basmalahOffsetXPt: Float = 0f,
    val basmalahOffsetYPt: Float = 0f,
    val headerRightOffsetXPt: Float = 0f,
    val headerRightOffsetYPt: Float = 0f,
    val headerLeftOffsetXPt: Float = 0f,
    val headerLeftOffsetYPt: Float = 0f,
    val footerMemberOffsetXPt: Float = 0f,
    val footerMemberOffsetYPt: Float = 0f,
    val footerSubjectOffsetXPt: Float = 0f,
    val footerSubjectOffsetYPt: Float = 0f,
    val footerDividerOffsetYPt: Float = 0f,
    val basmalah: String = "بسم الله الرحمن الرحيم",
    val rightLine1: String = "إدارة",
    val rightLine2: String = "مدرسة ............",
    val rightLine3: String = "الابتدائية",
    val centerTitle: String = "أسئلة امتحانات نصف السنة",
    val centerYear: String = "للعام الدراسي 2025-2026",
    val leftLine1: String = "الصف: الخامس الابتدائي",
    val leftLine2: String = "المادة: - اللغة العربية",
    val leftLine3: String = "الوقت: -",
    val memberTeacherTitle: String = "المعلم العضو",
    val memberTeacherName: String = "....................",
    val subjectTeacherTitle: String = "معلم المادة",
    val subjectTeacherName: String = "...................."
) {
    companion object {
        fun englishDefault(): ExamHeaderFooter = ExamHeaderFooter(
            showHeader = true,
            showFooter = true,
            borderStyle = PageBorderStyle.NONE,
            headerRibbonStyle = HeaderRibbonStyle.NONE,
            headerDividerStyle = HeaderDividerStyle.NONE,
            headerOrnament = HeaderOrnament.NONE,
            showFooterDivider = false,
            isEnglishTemplate = true,
            basmalah = "",
            headerFontSizeSp = 11.2f,
            headerTitleFontSizeSp = 12.2f,
            footerFontSizeSp = 11.2f,
            rightLine1 = "6th class",
            rightLine2 = "",
            rightLine3 = "",
            centerTitle = "Mid-Year Examination in English for ........",
            centerYear = "Primary School ........",
            leftLine1 = "Time: ........",
            leftLine2 = "Date: ........",
            leftLine3 = "",
            memberTeacherTitle = "Teacher of English: ........",
            memberTeacherName = "",
            subjectTeacherTitle = "Member of Teacher: ........",
            subjectTeacherName = ""
        )
    }
}

data class ExamItem(
    val id: String = UUID.randomUUID().toString(),
    val type: ExamItemType = ExamItemType.TEXT,
    val text: String = "",
    val numerator: String = "",
    val denominator: String = "",
    val rootIndex: String = "",
    val rootArabicRtl: Boolean = true,
    val fractionGapPt: Float = -1.5f, // Vertical gap between numerator/bar/denominator (-6..14)
    val x: Float = 0.08f, // Normalized 0..1 relative to A4 width
    val y: Float = 0.22f, // Normalized 0..1 relative to A4 height
    val sizeSp: Float = 16f, // Base size on a 595pt A4 reference page (1..72)
    val bold: Boolean = false,
    val isUnderlined: Boolean = false,
    val fontFamilyName: String? = null,
    val lineSpacingMultiplier: Float = 1.25f,
    val letterSpacingSp: Float = 0f,
    val colorHex: String = "#000000",
    // Image properties
    val imagePath: String? = null,
    val imageWidthFraction: Float = 0.28f, // Relative to A4 width (0.08..0.95)
    val imageAspectRatio: Float = 1.16f, // width / height
    val imageAlpha: Float = 1.0f,
    // Vector Angle / Shape / Divider properties & directional labels
    val shapeKind: ExamShapeKind = ExamShapeKind.LINE,
    val angleDegrees: Float = 45f, // 5..355 degrees
    val shapeLengthFraction: Float = 0.22f, // Ray/shape width fraction of A4 width (0.06..0.92)
    val shapeRotationDeg: Float = 0f, // 0..360 degrees
    val shapeStrokePt: Float = 1.8f, // Stroke width in pt (0.8..5.0)
    val showAngleArc: Boolean = true,
    val showAngleLabel: Boolean = true,
    val labelTop: String = "",
    val labelBottom: String = "",
    val labelRight: String = "",
    val labelLeft: String = "",
    // Table properties
    val tableRows: Int = 3,
    val tableCols: Int = 3,
    val tableCells: List<List<String>> = emptyList(),
    val tableColWeights: List<Float> = emptyList(),
    val tableRowHeightsPt: List<Float> = emptyList(),
    val tableHeaderRow: Boolean = true,
    val tableWidthFraction: Float = 0.86f,
    val tableBorderPt: Float = 1.0f,
    val zIndex: Int = 0
)

object ExamTableMetrics {
    const val MIN_COL_WEIGHT = 0.08f
    const val MIN_ROW_HEIGHT_PT = 16f
    const val MAX_ROW_HEIGHT_PT = 260f

    fun normalizedColWeights(cols: Int, rawWeights: List<Float>): List<Float> {
        val safeCols = cols.coerceIn(1, 8)
        val raw = List(safeCols) { c ->
            (rawWeights.getOrNull(c) ?: 1f).takeIf { it.isFinite() && it > 0.01f } ?: 1f
        }
        val sum = raw.sum().coerceAtLeast(0.01f)
        return raw.map { (it / sum).coerceAtLeast(0.02f) }.let { list ->
            val s = list.sum().coerceAtLeast(0.01f)
            list.map { it / s }
        }
    }

    fun normalizedColWeights(item: ExamItem): List<Float> =
        normalizedColWeights(item.tableCols, item.tableColWeights)

    /** Returns custom minimum row height in PDF points (0f = auto height) for each row. */
    fun resolvedRowMinHeightsPt(rows: Int, rawHeights: List<Float>): List<Float> {
        val safeRows = rows.coerceIn(1, 12)
        return List(safeRows) { r ->
            val v = rawHeights.getOrNull(r) ?: 0f
            if (v.isFinite() && v >= MIN_ROW_HEIGHT_PT) v.coerceAtMost(MAX_ROW_HEIGHT_PT) else 0f
        }
    }

    fun resolvedRowMinHeightsPt(item: ExamItem): List<Float> =
        resolvedRowMinHeightsPt(item.tableRows, item.tableRowHeightsPt)
}

data class ExamPage(
    val id: String = UUID.randomUUID().toString(),
    val items: List<ExamItem> = emptyList(),
    val wordBody: String = "",
    val wordSpans: List<WordSpanStyle> = emptyList(),
    val wordFontSizeSp: Float = 16f,
    val wordBold: Boolean = false,
    val wordUnderline: Boolean = false,
    val wordLineSpacing: Float = 1.35f,
    val wordLetterSpacingSp: Float = 0f,
    val wordFractionGapPt: Float = -1.5f,
    val fontFamilyName: String = "CAIRO",
    // Optional per-page margin overrides in PDF points (null = automatic based on header/footer)
    val topMarginPt: Float? = null,
    val bottomMarginPt: Float? = null,
    val sideMarginPt: Float? = null
)

data class ResolvedPageMargins(
    val topPt: Float,
    val bottomMarginFromEdgePt: Float,
    val sidePt: Float
) {
    val bottomYpt: Float get() = OfficialHeaderMetrics.A4_H - bottomMarginFromEdgePt
}

object ExamPageMargins {
    const val MIN_TOP_PT = 6f
    const val MAX_TOP_PT = 240f
    const val MIN_BOTTOM_PT = 6f
    const val MAX_BOTTOM_PT = 240f
    const val MIN_SIDE_PT = 6f
    const val MAX_SIDE_PT = 100f

    fun defaultTopPt(headerFooter: ExamHeaderFooter, isFirstPage: Boolean): Float =
        if ((isFirstPage || headerFooter.repeatHeaderOnAllPages) && headerFooter.showHeader) {
            OfficialHeaderMetrics.HEADER_DIVIDER_Y + 8f
        } else {
            OfficialHeaderMetrics.BORDER_INSET + 14f
        }

    fun defaultBottomMarginPt(headerFooter: ExamHeaderFooter, isLastPage: Boolean): Float =
        if (headerFooter.allowWriteInFooterMargin) {
            OfficialHeaderMetrics.BORDER_INSET + 6f
        } else if ((isLastPage || headerFooter.repeatFooterOnAllPages) && headerFooter.showFooter) {
            OfficialHeaderMetrics.A4_H - (OfficialHeaderMetrics.footerDividerY(headerFooter) - 4f)
        } else {
            OfficialHeaderMetrics.BORDER_INSET + 6f
        }

    fun defaultSidePt(): Float = OfficialHeaderMetrics.BORDER_INSET + 14f

    fun resolve(
        page: ExamPage,
        headerFooter: ExamHeaderFooter,
        isFirstPage: Boolean,
        isLastPage: Boolean
    ): ResolvedPageMargins {
        val top = (page.topMarginPt ?: defaultTopPt(headerFooter, isFirstPage))
            .coerceIn(MIN_TOP_PT, MAX_TOP_PT)
        val rawBottom = (page.bottomMarginPt ?: defaultBottomMarginPt(headerFooter, isLastPage))
            .coerceIn(MIN_BOTTOM_PT, MAX_BOTTOM_PT)
        val footerShowingHere = headerFooter.showFooter && (isLastPage || headerFooter.repeatFooterOnAllPages)
        val minSafeFooterMargin = if (footerShowingHere && !headerFooter.allowWriteInFooterMargin) {
            OfficialHeaderMetrics.A4_H - (OfficialHeaderMetrics.footerDividerY(headerFooter) - 10f)
        } else {
            MIN_BOTTOM_PT
        }
        val bottom = rawBottom.coerceAtLeast(minSafeFooterMargin).coerceIn(MIN_BOTTOM_PT, MAX_BOTTOM_PT)
        val side = (page.sideMarginPt ?: defaultSidePt())
            .coerceIn(MIN_SIDE_PT, MAX_SIDE_PT)
        return ResolvedPageMargins(
            topPt = top,
            bottomMarginFromEdgePt = bottom,
            sidePt = side
        )
    }

    fun ptToCmLabel(pt: Float): String {
        val cm = pt / 28.3465f
        return "${"%.1f".format(cm)} سم"
    }
}

data class ExamDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "أسئلة امتحانات نصف السنة",
    val headerFooter: ExamHeaderFooter = ExamHeaderFooter(),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val pages: List<ExamPage> = defaultStarterPages(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

object ExamCanvasDefaults {
    private val arabicRegex = Regex("[\\u0600-\\u06FF]")

    fun hasArabic(text: String): Boolean = arabicRegex.containsMatchIn(text)

    /**
     * Clean blank body ready for the teacher to type/draw/insert questions,
     * framed by the official editable header ribbon and bottom signatures.
     */
    fun defaultStarterItems(): List<ExamItem> = emptyList()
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
        root.put("headerFooter", encodeHeaderFooter(doc.headerFooter))
        root.put("watermark", encodeWatermark(doc.watermark))
        val pagesArr = JSONArray()
        for (page in doc.pages) {
            val pObj = JSONObject()
            pObj.put("id", page.id)
            pObj.put("wordBody", page.wordBody)
            pObj.put("wordSpans", ExamRichTextFormat.encodeSpans(page.wordSpans))
            pObj.put("wordFontSizeSp", page.wordFontSizeSp.toDouble())
            pObj.put("wordBold", page.wordBold)
            pObj.put("wordUnderline", page.wordUnderline)
            pObj.put("wordLineSpacing", page.wordLineSpacing.toDouble())
            pObj.put("wordLetterSpacingSp", page.wordLetterSpacingSp.toDouble())
            pObj.put("wordFractionGapPt", page.wordFractionGapPt.toDouble())
            pObj.put("fontFamilyName", page.fontFamilyName)
            page.topMarginPt?.let { pObj.put("topMarginPt", it.toDouble()) }
            page.bottomMarginPt?.let { pObj.put("bottomMarginPt", it.toDouble()) }
            page.sideMarginPt?.let { pObj.put("sideMarginPt", it.toDouble()) }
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
            val hfObj = root.optJSONObject("headerFooter")
            val headerFooter = if (hfObj != null) decodeHeaderFooter(hfObj) else ExamHeaderFooter()
            val wmObj = root.optJSONObject("watermark")
            val watermark = if (wmObj != null) decodeWatermark(wmObj) else WatermarkConfig()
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
                        items = items,
                        wordBody = pObj.optString("wordBody", ""),
                        wordSpans = ExamRichTextFormat.decodeSpans(pObj.optJSONArray("wordSpans")),
                        wordFontSizeSp = pObj.optDouble("wordFontSizeSp", 16.0).toFloat().coerceIn(1f, 72f),
                        wordBold = pObj.optBoolean("wordBold", false),
                        wordUnderline = pObj.optBoolean("wordUnderline", false),
                        wordLineSpacing = pObj.optDouble("wordLineSpacing", 1.35).toFloat().coerceIn(0.85f, 3.0f),
                        wordLetterSpacingSp = pObj.optDouble("wordLetterSpacingSp", 0.0).toFloat().coerceIn(-1.5f, 8.0f),
                        wordFractionGapPt = pObj.optDouble("wordFractionGapPt", -1.5).toFloat().coerceIn(-6f, 14f),
                        fontFamilyName = pObj.optString("fontFamilyName", "CAIRO").ifBlank { "CAIRO" },
                        topMarginPt = if (pObj.has("topMarginPt") && !pObj.isNull("topMarginPt")) {
                            pObj.optDouble("topMarginPt").toFloat().coerceIn(ExamPageMargins.MIN_TOP_PT, ExamPageMargins.MAX_TOP_PT)
                        } else null,
                        bottomMarginPt = if (pObj.has("bottomMarginPt") && !pObj.isNull("bottomMarginPt")) {
                            pObj.optDouble("bottomMarginPt").toFloat().coerceIn(ExamPageMargins.MIN_BOTTOM_PT, ExamPageMargins.MAX_BOTTOM_PT)
                        } else null,
                        sideMarginPt = if (pObj.has("sideMarginPt") && !pObj.isNull("sideMarginPt")) {
                            pObj.optDouble("sideMarginPt").toFloat().coerceIn(ExamPageMargins.MIN_SIDE_PT, ExamPageMargins.MAX_SIDE_PT)
                        } else null
                    )
                )
            }
            if (pages.isEmpty()) {
                pages.add(ExamPage(items = ExamCanvasDefaults.defaultStarterItems()))
            }
            ExamDocument(
                id = root.optString("id", UUID.randomUUID().toString()),
                title = root.optString("title", "أسئلة امتحانات نصف السنة"),
                headerFooter = headerFooter,
                watermark = watermark,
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

    private fun encodeHeaderFooter(hf: ExamHeaderFooter): JSONObject = JSONObject().apply {
        put("showHeader", hf.showHeader)
        put("showFooter", hf.showFooter)
        put("borderStyle", hf.borderStyle.name)
        put("headerRibbonStyle", hf.headerRibbonStyle.name)
        put("headerDividerStyle", hf.headerDividerStyle.name)
        put("headerOrnament", hf.headerOrnament.name)
        put("headerAccentColorHex", hf.headerAccentColorHex)
        put("showFooterDivider", hf.showFooterDivider)
        put("repeatHeaderOnAllPages", hf.repeatHeaderOnAllPages)
        put("repeatFooterOnAllPages", hf.repeatFooterOnAllPages)
        put("allowWriteInFooterMargin", hf.allowWriteInFooterMargin)
        put("isEnglishTemplate", hf.isEnglishTemplate)
        put("basmalahFontSizeSp", hf.basmalahFontSizeSp.toDouble())
        put("headerFontSizeSp", hf.headerFontSizeSp.toDouble())
        put("headerTitleFontSizeSp", hf.headerTitleFontSizeSp.toDouble())
        put("footerFontSizeSp", hf.footerFontSizeSp.toDouble())
        put("fontFamilyName", hf.fontFamilyName)
        put("headerRibbonWidthScale", hf.headerRibbonWidthScale.toDouble())
        put("headerRibbonHeightScale", hf.headerRibbonHeightScale.toDouble())
        put("headerRibbonOffsetXPt", hf.headerRibbonOffsetXPt.toDouble())
        put("headerRibbonOffsetYPt", hf.headerRibbonOffsetYPt.toDouble())
        put("basmalahOffsetXPt", hf.basmalahOffsetXPt.toDouble())
        put("basmalahOffsetYPt", hf.basmalahOffsetYPt.toDouble())
        put("headerRightOffsetXPt", hf.headerRightOffsetXPt.toDouble())
        put("headerRightOffsetYPt", hf.headerRightOffsetYPt.toDouble())
        put("headerLeftOffsetXPt", hf.headerLeftOffsetXPt.toDouble())
        put("headerLeftOffsetYPt", hf.headerLeftOffsetYPt.toDouble())
        put("footerMemberOffsetXPt", hf.footerMemberOffsetXPt.toDouble())
        put("footerMemberOffsetYPt", hf.footerMemberOffsetYPt.toDouble())
        put("footerSubjectOffsetXPt", hf.footerSubjectOffsetXPt.toDouble())
        put("footerSubjectOffsetYPt", hf.footerSubjectOffsetYPt.toDouble())
        put("footerDividerOffsetYPt", hf.footerDividerOffsetYPt.toDouble())
        put("basmalah", hf.basmalah)
        put("rightLine1", hf.rightLine1)
        put("rightLine2", hf.rightLine2)
        put("rightLine3", hf.rightLine3)
        put("centerTitle", hf.centerTitle)
        put("centerYear", hf.centerYear)
        put("leftLine1", hf.leftLine1)
        put("leftLine2", hf.leftLine2)
        put("leftLine3", hf.leftLine3)
        put("memberTeacherTitle", hf.memberTeacherTitle)
        put("memberTeacherName", hf.memberTeacherName)
        put("subjectTeacherTitle", hf.subjectTeacherTitle)
        put("subjectTeacherName", hf.subjectTeacherName)
    }

    private fun decodeHeaderFooter(obj: JSONObject): ExamHeaderFooter {
        val borderName = obj.optString("borderStyle", PageBorderStyle.DASH_DOT.name)
        val border = try {
            PageBorderStyle.valueOf(borderName)
        } catch (_: Exception) {
            PageBorderStyle.DASH_DOT
        }
        val ribbon = try {
            HeaderRibbonStyle.valueOf(obj.optString("headerRibbonStyle", HeaderRibbonStyle.SWALLOW_TAIL.name))
        } catch (_: Exception) {
            HeaderRibbonStyle.SWALLOW_TAIL
        }
        val divider = try {
            HeaderDividerStyle.valueOf(obj.optString("headerDividerStyle", HeaderDividerStyle.DOUBLE_LINE.name))
        } catch (_: Exception) {
            HeaderDividerStyle.DOUBLE_LINE
        }
        val ornament = try {
            HeaderOrnament.valueOf(obj.optString("headerOrnament", HeaderOrnament.NONE.name))
        } catch (_: Exception) {
            HeaderOrnament.NONE
        }
        return ExamHeaderFooter(
            showHeader = obj.optBoolean("showHeader", true),
            showFooter = obj.optBoolean("showFooter", true),
            borderStyle = border,
            headerRibbonStyle = ribbon,
            headerDividerStyle = divider,
            headerOrnament = ornament,
            headerAccentColorHex = obj.optString("headerAccentColorHex", "#000000").ifBlank { "#000000" },
            showFooterDivider = obj.optBoolean("showFooterDivider", true),
            repeatHeaderOnAllPages = obj.optBoolean("repeatHeaderOnAllPages", false),
            repeatFooterOnAllPages = obj.optBoolean("repeatFooterOnAllPages", false),
            allowWriteInFooterMargin = obj.optBoolean("allowWriteInFooterMargin", false),
            isEnglishTemplate = obj.optBoolean("isEnglishTemplate", false),
            basmalahFontSizeSp = obj.optDouble("basmalahFontSizeSp", 15.0).toFloat().coerceIn(10f, 28f),
            headerFontSizeSp = obj.optDouble("headerFontSizeSp", 11.0).toFloat().coerceIn(7f, 20f),
            headerTitleFontSizeSp = obj.optDouble("headerTitleFontSizeSp", 11.2).toFloat().coerceIn(8f, 22f),
            footerFontSizeSp = obj.optDouble("footerFontSizeSp", 11.0).toFloat().coerceIn(7f, 20f),
            fontFamilyName = obj.optString("fontFamilyName", "CAIRO").ifBlank { "CAIRO" },
            headerRibbonWidthScale = obj.optDouble("headerRibbonWidthScale", 1.0).toFloat().coerceIn(0.55f, 1.85f),
            headerRibbonHeightScale = obj.optDouble("headerRibbonHeightScale", 1.0).toFloat().coerceIn(0.60f, 1.75f),
            headerRibbonOffsetXPt = obj.optDouble("headerRibbonOffsetXPt", 0.0).toFloat().coerceIn(-160f, 160f),
            headerRibbonOffsetYPt = obj.optDouble("headerRibbonOffsetYPt", 0.0).toFloat().coerceIn(-28f, 48f),
            basmalahOffsetXPt = obj.optDouble("basmalahOffsetXPt", 0.0).toFloat().coerceIn(-220f, 220f),
            basmalahOffsetYPt = obj.optDouble("basmalahOffsetYPt", 0.0).toFloat().coerceIn(-18f, 80f),
            headerRightOffsetXPt = obj.optDouble("headerRightOffsetXPt", 0.0).toFloat().coerceIn(-200f, 200f),
            headerRightOffsetYPt = obj.optDouble("headerRightOffsetYPt", 0.0).toFloat().coerceIn(-30f, 90f),
            headerLeftOffsetXPt = obj.optDouble("headerLeftOffsetXPt", 0.0).toFloat().coerceIn(-200f, 200f),
            headerLeftOffsetYPt = obj.optDouble("headerLeftOffsetYPt", 0.0).toFloat().coerceIn(-30f, 90f),
            footerMemberOffsetXPt = obj.optDouble("footerMemberOffsetXPt", 0.0).toFloat().coerceIn(-200f, 200f),
            footerMemberOffsetYPt = obj.optDouble("footerMemberOffsetYPt", 0.0).toFloat().coerceIn(-120f, 36f),
            footerSubjectOffsetXPt = obj.optDouble("footerSubjectOffsetXPt", 0.0).toFloat().coerceIn(-200f, 200f),
            footerSubjectOffsetYPt = obj.optDouble("footerSubjectOffsetYPt", 0.0).toFloat().coerceIn(-120f, 36f),
            footerDividerOffsetYPt = obj.optDouble("footerDividerOffsetYPt", 0.0).toFloat().coerceIn(-120f, 36f),
            basmalah = obj.optString("basmalah", "بسم الله الرحمن الرحيم"),
            rightLine1 = obj.optString("rightLine1", "إدارة"),
            rightLine2 = obj.optString("rightLine2", "مدرسة ............"),
            rightLine3 = obj.optString("rightLine3", "الابتدائية"),
            centerTitle = obj.optString("centerTitle", "أسئلة امتحانات نصف السنة"),
            centerYear = obj.optString("centerYear", "للعام الدراسي 2025-2026"),
            leftLine1 = obj.optString("leftLine1", "الصف: الخامس الابتدائي"),
            leftLine2 = obj.optString("leftLine2", "المادة: - اللغة العربية"),
            leftLine3 = obj.optString("leftLine3", "الوقت: -"),
            memberTeacherTitle = obj.optString("memberTeacherTitle", "المعلم العضو"),
            memberTeacherName = obj.optString("memberTeacherName", "...................."),
            subjectTeacherTitle = obj.optString("subjectTeacherTitle", "معلم المادة"),
            subjectTeacherName = obj.optString("subjectTeacherName", "....................")
        )
    }

    private fun encodeWatermark(wm: WatermarkConfig): JSONObject = JSONObject().apply {
        put("mode", wm.mode.name)
        put("text", wm.text)
        put("colorHex", wm.colorHex)
        put("fontSizeSp", wm.fontSizeSp.toDouble())
        put("alpha", wm.alpha.toDouble())
        put("rotationDeg", wm.rotationDeg.toDouble())
        put("imagePath", wm.imagePath ?: "")
        put("imageWidthFraction", wm.imageWidthFraction.toDouble())
        put("bold", wm.bold)
    }

    private fun decodeWatermark(obj: JSONObject): WatermarkConfig {
        val mode = try {
            WatermarkMode.valueOf(obj.optString("mode", WatermarkMode.NONE.name))
        } catch (_: Exception) {
            WatermarkMode.NONE
        }
        return WatermarkConfig(
            mode = mode,
            text = obj.optString("text", "نسخة أصلية"),
            colorHex = obj.optString("colorHex", "#1E3A8A"),
            fontSizeSp = obj.optDouble("fontSizeSp", 44.0).toFloat().coerceIn(14f, 72f),
            alpha = obj.optDouble("alpha", 0.14).toFloat().coerceIn(0.04f, 0.60f),
            rotationDeg = obj.optDouble("rotationDeg", -35.0).toFloat().coerceIn(-90f, 90f),
            imagePath = obj.optString("imagePath").takeIf { it.isNotBlank() },
            imageWidthFraction = obj.optDouble("imageWidthFraction", 0.52).toFloat().coerceIn(0.15f, 0.90f),
            bold = obj.optBoolean("bold", true)
        )
    }

    private fun encodeItem(item: ExamItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("type", item.type.name)
        put("text", item.text)
        put("numerator", item.numerator)
        put("denominator", item.denominator)
        put("rootIndex", item.rootIndex)
        put("rootArabicRtl", item.rootArabicRtl)
        put("fractionGapPt", item.fractionGapPt.toDouble())
        put("x", item.x.toDouble())
        put("y", item.y.toDouble())
        put("sizeSp", item.sizeSp.toDouble())
        put("bold", item.bold)
        put("isUnderlined", item.isUnderlined)
        if (item.fontFamilyName != null) put("fontFamilyName", item.fontFamilyName)
        put("lineSpacingMultiplier", item.lineSpacingMultiplier.toDouble())
        put("letterSpacingSp", item.letterSpacingSp.toDouble())
        put("colorHex", item.colorHex)
        put("imagePath", item.imagePath ?: "")
        put("imageWidthFraction", item.imageWidthFraction.toDouble())
        put("imageAspectRatio", item.imageAspectRatio.toDouble())
        put("imageAlpha", item.imageAlpha.toDouble())
        put("shapeKind", item.shapeKind.name)
        put("angleDegrees", item.angleDegrees.toDouble())
        put("shapeLengthFraction", item.shapeLengthFraction.toDouble())
        put("shapeRotationDeg", item.shapeRotationDeg.toDouble())
        put("shapeStrokePt", item.shapeStrokePt.toDouble())
        put("showAngleArc", item.showAngleArc)
        put("showAngleLabel", item.showAngleLabel)
        put("labelTop", item.labelTop)
        put("labelBottom", item.labelBottom)
        put("labelRight", item.labelRight)
        put("labelLeft", item.labelLeft)
        put("tableRows", item.tableRows)
        put("tableCols", item.tableCols)
        val cellsArr = JSONArray()
        for (row in item.tableCells) {
            val rowArr = JSONArray()
            for (cell in row) rowArr.put(cell)
            cellsArr.put(rowArr)
        }
        put("tableCells", cellsArr)
        val colWeightsArr = JSONArray()
        for (w in item.tableColWeights) colWeightsArr.put(w.toDouble())
        put("tableColWeights", colWeightsArr)
        val rowHeightsArr = JSONArray()
        for (h in item.tableRowHeightsPt) rowHeightsArr.put(h.toDouble())
        put("tableRowHeightsPt", rowHeightsArr)
        put("tableHeaderRow", item.tableHeaderRow)
        put("tableWidthFraction", item.tableWidthFraction.toDouble())
        put("tableBorderPt", item.tableBorderPt.toDouble())
        put("zIndex", item.zIndex)
    }

    private fun decodeItem(obj: JSONObject): ExamItem {
        val typeName = obj.optString("type", ExamItemType.TEXT.name)
        val type = try {
            ExamItemType.valueOf(typeName)
        } catch (_: Exception) {
            ExamItemType.TEXT
        }
        val shapeName = obj.optString("shapeKind", ExamShapeKind.LINE.name)
        val shapeKind = try {
            ExamShapeKind.valueOf(shapeName)
        } catch (_: Exception) {
            ExamShapeKind.LINE
        }
        return ExamItem(
            id = obj.optString("id", UUID.randomUUID().toString()),
            type = type,
            text = obj.optString("text", ""),
            numerator = obj.optString("numerator", ""),
            denominator = obj.optString("denominator", ""),
            rootIndex = obj.optString("rootIndex", ""),
            rootArabicRtl = obj.optBoolean("rootArabicRtl", true),
            fractionGapPt = obj.optDouble("fractionGapPt", -1.5).toFloat().coerceIn(-6f, 14f),
            x = obj.optDouble("x", 0.08).toFloat().coerceIn(-0.04f, 0.96f),
            y = obj.optDouble("y", 0.22).toFloat().coerceIn(0f, 0.96f),
            sizeSp = obj.optDouble("sizeSp", 16.0).toFloat().coerceIn(1f, 72f),
            bold = obj.optBoolean("bold", false),
            isUnderlined = obj.optBoolean("isUnderlined", false),
            fontFamilyName = obj.optString("fontFamilyName", "").takeIf { it.isNotBlank() },
            lineSpacingMultiplier = obj.optDouble("lineSpacingMultiplier", 1.25).toFloat().coerceIn(0.85f, 3.0f),
            letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-1.5f, 8.0f),
            colorHex = obj.optString("colorHex", "#000000"),
            imagePath = obj.optString("imagePath").takeIf { it.isNotBlank() },
            imageWidthFraction = obj.optDouble("imageWidthFraction", 0.28).toFloat().coerceIn(0.08f, 0.98f),
            imageAspectRatio = obj.optDouble("imageAspectRatio", 1.16).toFloat().coerceIn(0.2f, 5.0f),
            imageAlpha = obj.optDouble("imageAlpha", 1.0).toFloat().coerceIn(0.15f, 1.0f),
            shapeKind = shapeKind,
            angleDegrees = obj.optDouble("angleDegrees", 45.0).toFloat().coerceIn(5f, 355f),
            shapeLengthFraction = obj.optDouble("shapeLengthFraction", 0.22).toFloat().coerceIn(0.06f, 0.94f),
            shapeRotationDeg = obj.optDouble("shapeRotationDeg", 0.0).toFloat() % 360f,
            shapeStrokePt = obj.optDouble("shapeStrokePt", 1.8).toFloat().coerceIn(0.8f, 5.0f),
            showAngleArc = obj.optBoolean("showAngleArc", true),
            showAngleLabel = obj.optBoolean("showAngleLabel", true),
            labelTop = obj.optString("labelTop", ""),
            labelBottom = obj.optString("labelBottom", ""),
            labelRight = obj.optString("labelRight", ""),
            labelLeft = obj.optString("labelLeft", ""),
            tableRows = obj.optInt("tableRows", 3).coerceIn(1, 12),
            tableCols = obj.optInt("tableCols", 3).coerceIn(1, 8),
            tableCells = decodeTableCells(obj.optJSONArray("tableCells")),
            tableColWeights = decodeFloatList(obj.optJSONArray("tableColWeights")),
            tableRowHeightsPt = decodeFloatList(obj.optJSONArray("tableRowHeightsPt")),
            tableHeaderRow = obj.optBoolean("tableHeaderRow", true),
            tableWidthFraction = obj.optDouble("tableWidthFraction", 0.86).toFloat().coerceIn(0.20f, 0.95f),
            tableBorderPt = obj.optDouble("tableBorderPt", 1.0).toFloat().coerceIn(0.4f, 4.0f),
            zIndex = obj.optInt("zIndex", 0)
        )
    }

    private fun decodeTableCells(arr: JSONArray?): List<List<String>> {
        if (arr == null) return emptyList()
        val rows = mutableListOf<List<String>>()
        for (i in 0 until arr.length()) {
            val rowArr = arr.optJSONArray(i) ?: continue
            val row = mutableListOf<String>()
            for (j in 0 until rowArr.length()) {
                row.add(rowArr.optString(j, ""))
            }
            rows.add(row)
        }
        return rows
    }

    private fun decodeFloatList(arr: JSONArray?): List<Float> {
        if (arr == null) return emptyList()
        val out = mutableListOf<Float>()
        for (i in 0 until arr.length()) {
            val v = arr.optDouble(i, Double.NaN)
            if (!v.isNaN() && v.isFinite()) out.add(v.toFloat())
        }
        return out
    }
}
