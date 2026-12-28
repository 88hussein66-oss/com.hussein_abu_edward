package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.canvas.ExamCanvasRepository
import com.example.canvas.ExamDocument
import com.example.canvas.ExamItem
import com.example.canvas.ExamItemType
import com.example.canvas.ExamPage
import com.example.canvas.ExamRichTextFormat
import com.example.canvas.WordSpanStyle
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

data class DocxImportResult(
    val document: ExamDocument?,
    val imageCount: Int = 0,
    val errorMessage: String? = null
)

data class ParsedDocxPage(
    val body: String,
    val spans: List<WordSpanStyle>,
    val mediaRelIds: List<String>
)

object DocxImporter {

    private const val MAX_LINES_PER_PAGE = 42
    private const val MAX_CHARS_PER_PAGE = 2600

    fun importFromUri(
        context: Context,
        uri: Uri,
        repository: ExamCanvasRepository
    ): DocxImportResult {
        val displayName = resolveDisplayName(context, uri)
        val rawBytes = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        } ?: return DocxImportResult(null, errorMessage = "تعذّر قراءة الملف المحدد من الجهاز")

        val title = displayName
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "مستند وورد مستورد" }

        // Check ZIP magic ("PK") for .docx
        val isZip = rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        if (isZip) {
            return importDocxZipBytes(rawBytes, title, repository)
        }

        // Check OLE2 Compound Binary magic (legacy .doc)
        val isLegacyDoc = rawBytes.size >= 4 &&
            rawBytes[0] == 0xD0.toByte() &&
            rawBytes[1] == 0xCF.toByte() &&
            rawBytes[2] == 0x11.toByte() &&
            rawBytes[3] == 0xE0.toByte()
        if (isLegacyDoc) {
            return DocxImportResult(
                document = null,
                errorMessage = "صيغة .doc القديمة غير مدعومة مباشرة؛ يرجى حفظ الملف بصيغة .docx ثم استيراده."
            )
        }

        // Plain text fallback (.txt)
        val plainText = rawBytes.toString(Charsets.UTF_8).replace("\r\n", "\n")
        if (plainText.isBlank()) {
            return DocxImportResult(null, errorMessage = "الملف فارغ ولا يحتوي على نص قابل للاستيراد")
        }
        val pages = paginatePlainParagraphs(plainText.split("\n").map { it to emptyList<WordSpanStyle>() }, emptyList())
        val examPages = pages.map { p -> ExamPage(wordBody = p.body, wordSpans = p.spans) }
        return DocxImportResult(
            document = ExamDocument(
                id = UUID.randomUUID().toString(),
                title = title,
                pages = examPages.ifEmpty { listOf(ExamPage(wordBody = plainText)) }
            )
        )
    }

    private fun importDocxZipBytes(
        zipBytes: ByteArray,
        title: String,
        repository: ExamCanvasRepository
    ): DocxImportResult {
        var documentXml: ByteArray? = null
        var relsXml: ByteArray? = null
        val mediaFiles = mutableMapOf<String, ByteArray>()

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name.equals("word/document.xml", ignoreCase = true) -> {
                                documentXml = zis.readBytes()
                            }
                            entry.name.equals("word/_rels/document.xml.rels", ignoreCase = true) -> {
                                relsXml = zis.readBytes()
                            }
                            entry.name.startsWith("word/media/", ignoreCase = true) -> {
                                mediaFiles[entry.name.removePrefix("word/")] = zis.readBytes()
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
            return DocxImportResult(null, errorMessage = "تعذّر فك حزمة ملف Word (.docx)")
        }

        val docXmlBytes = documentXml
            ?: return DocxImportResult(null, errorMessage = "الملف لا يحتوي على word/document.xml صالح")

        val relMap = relsXml?.let { parseRelationshipsXml(ByteArrayInputStream(it)) } ?: emptyMap()
        val savedImagesByRelId = mutableMapOf<String, Pair<String, Float>>()
        for ((relId, target) in relMap) {
            val normalizedTarget = target
                .replace('\\', '/')
                .removePrefix("../")
                .trimStart('/')
                .removePrefix("word/")
            val matchedBytes = mediaFiles[normalizedTarget]
                ?: mediaFiles[target.trimStart('/')]
                ?: mediaFiles.entries.firstOrNull { it.key.equals(normalizedTarget, ignoreCase = true) }?.value
            if (matchedBytes != null) {
                val ext = normalizedTarget.substringAfterLast('.', "png")
                repository.saveImageBytes(matchedBytes, ext)?.let { saved ->
                    savedImagesByRelId[relId] = saved
                }
            }
        }

        val parsedPages = parseDocumentXml(ByteArrayInputStream(docXmlBytes))
        if (parsedPages.isEmpty() && savedImagesByRelId.isEmpty()) {
            return DocxImportResult(null, errorMessage = "لم يتم العثور على نصوص أو صور داخل ملف Word")
        }

        var totalImagesPlaced = 0
        val examPages = parsedPages.ifEmpty {
            listOf(ParsedDocxPage(body = "", spans = emptyList(), mediaRelIds = emptyList()))
        }.map { parsed ->
            val items = mutableListOf<ExamItem>()
            var imgY = 0.24f
            parsed.mediaRelIds.forEachIndexed { idx, relId ->
                val saved = savedImagesByRelId[relId] ?: return@forEachIndexed
                totalImagesPlaced++
                items.add(
                    ExamItem(
                        type = ExamItemType.IMAGE,
                        imagePath = saved.first,
                        imageAspectRatio = saved.second,
                        imageWidthFraction = 0.34f,
                        x = (0.08f + (idx % 2) * 0.44f).coerceAtMost(0.58f),
                        y = imgY.coerceAtMost(0.72f),
                        zIndex = idx + 1
                    )
                )
                if (idx % 2 == 1) imgY += 0.24f
            }
            ExamPage(
                wordBody = parsed.body,
                wordSpans = parsed.spans,
                wordFontSizeSp = 15f,
                items = items
            )
        }

        return DocxImportResult(
            document = ExamDocument(
                id = UUID.randomUUID().toString(),
                title = title,
                pages = examPages
            ),
            imageCount = totalImagesPlaced
        )
    }

    /**
     * Pure XML parser exposed internal for JVM / Robolectric unit tests.
     */
    internal fun parseRelationshipsXml(stream: InputStream): Map<String, String> {
        val map = mutableMapOf<String, String>()
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(stream, "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.localXmlName() == "Relationship") {
                    val id = parser.attrAny("Id").orEmpty()
                    val target = parser.attrAny("Target").orEmpty()
                    if (id.isNotBlank() && target.isNotBlank()) {
                        map[id] = target
                    }
                }
                event = parser.next()
            }
            map
        } catch (_: Exception) {
            map
        }
    }

    /**
     * Parses OpenXML word/document.xml into paginated Word bodies + rich spans + embedded media relIds.
     */
    fun parseDocumentXml(stream: InputStream): List<ParsedDocxPage> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        val pagesOut = mutableListOf<ParsedDocxPage>()
        val pageParagraphs = mutableListOf<Pair<String, List<WordSpanStyle>>>()
        val pageMediaIds = mutableListOf<String>()

        fun flushExplicitPage() {
            if (pageParagraphs.isEmpty() && pageMediaIds.isEmpty()) return
            pagesOut.addAll(paginatePlainParagraphs(pageParagraphs.toList(), pageMediaIds.toList()))
            pageParagraphs.clear()
            pageMediaIds.clear()
        }

        var inParagraph = false
        var inTableCell = false
        var inRun = false
        var inRunProps = false

        val paraBuilder = StringBuilder()
        val paraSpans = mutableListOf<WordSpanStyle>()

        var runBold = false
        var runUnderline = false
        var runSuper = false
        var runSub = false
        var runFontSizeSp: Float? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.localXmlName()
                    when (tag) {
                        "p" -> {
                            inParagraph = true
                            paraBuilder.clear()
                            paraSpans.clear()
                        }
                        "tc" -> {
                            inTableCell = true
                        }
                        "r" -> {
                            inRun = true
                            runBold = false
                            runUnderline = false
                            runSuper = false
                            runSub = false
                            runFontSizeSp = null
                        }
                        "rPr" -> {
                            if (inRun) inRunProps = true
                        }
                        "b" -> {
                            if (inRunProps) {
                                val v = parser.attrAny("val")
                                runBold = v == null || (v != "0" && v != "false")
                            }
                        }
                        "u" -> {
                            if (inRunProps) {
                                val v = parser.attrAny("val")
                                runUnderline = v == null || v != "none"
                            }
                        }
                        "vertAlign" -> {
                            if (inRunProps) {
                                when (parser.attrAny("val")) {
                                    "superscript" -> {
                                        runSuper = true
                                        runSub = false
                                    }
                                    "subscript" -> {
                                        runSub = true
                                        runSuper = false
                                    }
                                }
                            }
                        }
                        "sz" -> {
                            if (inRunProps) {
                                val halfPts = parser.attrAny("val")?.toFloatOrNull()
                                if (halfPts != null && halfPts > 0f) {
                                    runFontSizeSp = (halfPts / 2f).coerceIn(1f, 72f)
                                }
                            }
                        }
                        "t" -> {
                            if (inParagraph) {
                                val chunk = readTextElement(parser)
                                if (chunk.isNotEmpty()) {
                                    val s = paraBuilder.length
                                    paraBuilder.append(chunk)
                                    val e = paraBuilder.length
                                    val span = WordSpanStyle(
                                        start = s,
                                        end = e,
                                        fontSizeSp = runFontSizeSp,
                                        bold = runBold,
                                        underline = runUnderline,
                                        superscript = runSuper,
                                        subscript = runSub
                                    )
                                    if (!span.isEmptyEffect()) {
                                        paraSpans.add(span)
                                    }
                                }
                            }
                        }
                        "tab" -> {
                            if (inParagraph) paraBuilder.append("    ")
                        }
                        "br" -> {
                            val brType = parser.attrAny("type")
                            if (brType == "page") {
                                if (paraBuilder.isNotEmpty()) {
                                    pageParagraphs.add(paraBuilder.toString() to ExamRichTextFormat.normalizeSpans(paraSpans))
                                    paraBuilder.clear()
                                    paraSpans.clear()
                                }
                                flushExplicitPage()
                            } else if (inParagraph) {
                                paraBuilder.append("\n")
                            }
                        }
                        "blip" -> {
                            val relId = parser.attrAny("embed") ?: parser.attrAny("link")
                            if (!relId.isNullOrBlank()) {
                                pageMediaIds.add(relId)
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    when (parser.name.localXmlName()) {
                        "rPr" -> inRunProps = false
                        "r" -> {
                            inRun = false
                            inRunProps = false
                        }
                        "p" -> {
                            if (inParagraph) {
                                val line = paraBuilder.toString()
                                val spans = ExamRichTextFormat.normalizeSpans(paraSpans)
                                if (inTableCell && pageParagraphs.isNotEmpty() && line.isNotBlank()) {
                                    // Keep short table cells readable together when inside a row
                                    pageParagraphs.add(line to spans)
                                } else {
                                    pageParagraphs.add(line to spans)
                                }
                            }
                            inParagraph = false
                        }
                        "tc" -> inTableCell = false
                    }
                }
            }
            event = parser.next()
        }

        flushExplicitPage()
        return pagesOut
    }

    private fun paginatePlainParagraphs(
        paragraphs: List<Pair<String, List<WordSpanStyle>>>,
        mediaRelIds: List<String>
    ): List<ParsedDocxPage> {
        if (paragraphs.isEmpty()) {
            return if (mediaRelIds.isEmpty()) emptyList()
            else listOf(ParsedDocxPage(body = "", spans = emptyList(), mediaRelIds = mediaRelIds))
        }

        val result = mutableListOf<ParsedDocxPage>()
        val bodyBuilder = StringBuilder()
        val spansBuilder = mutableListOf<WordSpanStyle>()
        var lineCount = 0

        fun emitPage(attachedMedia: List<String>) {
            val text = bodyBuilder.toString().trimEnd('\n')
            result.add(
                ParsedDocxPage(
                    body = text,
                    spans = ExamRichTextFormat.normalizeSpans(
                        spansBuilder.mapNotNull {
                            val s = it.start.coerceIn(0, text.length)
                            val e = it.end.coerceIn(0, text.length)
                            if (e > s) it.copy(start = s, end = e) else null
                        }
                    ),
                    mediaRelIds = attachedMedia
                )
            )
            bodyBuilder.clear()
            spansBuilder.clear()
            lineCount = 0
        }

        paragraphs.forEachIndexed { idx, (paraText, paraSpans) ->
            val estimatedWrappedLines = (paraText.length / 64).coerceAtLeast(1) + paraText.count { it == '\n' }
            if (bodyBuilder.isNotEmpty() &&
                (lineCount + estimatedWrappedLines > MAX_LINES_PER_PAGE ||
                    bodyBuilder.length + paraText.length > MAX_CHARS_PER_PAGE)
            ) {
                emitPage(if (result.isEmpty()) mediaRelIds else emptyList())
            }
            if (bodyBuilder.isNotEmpty()) {
                bodyBuilder.append('\n')
            }
            val offset = bodyBuilder.length
            bodyBuilder.append(paraText)
            for (s in paraSpans) {
                spansBuilder.add(s.copy(start = offset + s.start, end = offset + s.end))
            }
            lineCount += estimatedWrappedLines
            if (idx == paragraphs.lastIndex) {
                emitPage(if (result.isEmpty()) mediaRelIds else emptyList())
            }
        }
        return result
    }

    private fun readTextElement(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var event = parser.next()
        while (event != XmlPullParser.END_TAG && event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.TEXT) {
                sb.append(parser.text.orEmpty())
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun String.localXmlName(): String = substringAfter(':')

    private fun XmlPullParser.attrAny(localName: String): String? {
        for (i in 0 until attributeCount) {
            if (getAttributeName(i).localXmlName() == localName) {
                return getAttributeValue(i)
            }
        }
        return null
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx).orEmpty()
                }
            }
            uri.lastPathSegment.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
