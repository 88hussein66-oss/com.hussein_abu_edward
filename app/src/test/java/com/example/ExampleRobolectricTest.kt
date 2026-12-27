package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.DocumentJsonHelper
import com.example.data.repository.DeveloperSettingsManager
import com.example.data.repository.SocialPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("طباعة الاسئلة الامتحانية", appName)
    }

    @Test
    fun `test DeveloperSettingsManager hidden social links default no local pin and developer edits`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("hussein_abu_edward_dev_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("developer_pin", "legacy_local_value").apply()

        val manager = DeveloperSettingsManager(context, enableCloudSync = false)

        // Initially all social links must be hidden
        assertTrue(manager.state.value.socialLinks.none { it.isVisible })

        // Legacy local PIN cache must be erased on initialization (remote Firestore holds the secret only)
        assertFalse(prefs.contains("developer_pin"))

        // PIN normalization & SHA-256 hashing helpers work consistently
        val normalized = DeveloperSettingsManager.normalizePinInput(" pass١٩٨٦\u200F ")
        assertEquals("pass1986", normalized)
        assertEquals(64, com.example.util.sha256Hex(normalized).length)

        // Developer adds and enables Telegram and custom website
        manager.updateSocialLink("tg", "تيليجرام", "https://t.me/hussein_exams", true)
        manager.addCustomLink(SocialPlatform.WEBSITE, "مدونة المدرسة", "https://alhashimiya.edu.iq", true)

        val visibleLinks = manager.state.value.socialLinks.filter { it.isVisible }
        assertEquals(2, visibleLinks.size)
        assertEquals("https://t.me/hussein_exams", visibleLinks[0].url)
        assertEquals("https://alhashimiya.edu.iq", visibleLinks[1].url)
    }

    @Test
    fun `test ExamCanvasViewModel allows moving shapes and images all the way to all 4 margins`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.canvas.ExamCanvasViewModel(app)
        vm.addOrUpdateShape(
            existingId = null,
            kind = com.example.canvas.ExamShapeKind.SQUARE,
            label = "",
            sizeSp = 16f,
            bold = false,
            lengthFraction = 0.25f,
            rotationDeg = 0f,
            strokePt = 1.8f,
            showLabel = false
        )
        val itemId = vm.uiState.value.selectedItemId!!

        // Push to far top-left and far bottom-right margins
        vm.moveItem(itemId, -0.35f, -0.25f)
        var moved = vm.uiState.value.selectedItem!!
        assertEquals(-0.35f, moved.x, 0.001f)
        assertEquals(-0.25f, moved.y, 0.001f)

        vm.moveItem(itemId, 0.98f, 0.98f)
        moved = vm.uiState.value.selectedItem!!
        assertEquals(0.98f, moved.x, 0.001f)
        assertEquals(0.98f, moved.y, 0.001f)
    }

    @Test
    fun `test DocumentJsonHelper with Robolectric Android JSON`() {
        val content = DocumentContent(
            title = "نموذج اختبار رياضيات",
            category = "امتحانات",
            blocks = mutableListOf(
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "اختبار مادة الرياضيات",
                    fontSizeSp = 22,
                    isBold = true
                ),
                DocumentBlock(
                    type = BlockType.MATH_FORMULA,
                    text = "∫ x² dx = x³/3 + C"
                ),
                DocumentBlock(
                    type = BlockType.IMAGE,
                    imageUri = "content://media/external/images/1",
                    imageWidthPercent = 45,
                    imageWrapMode = "BEHIND_TEXT",
                    imageHeightDp = 180,
                    imageOffsetXPercent = 0.25f,
                    imageOffsetYDp = 120f,
                    imageAlpha = 0.4f
                )
            )
        )

        val json = DocumentJsonHelper.toJson(content)
        assertTrue(json.isNotBlank())

        val deserialized = DocumentJsonHelper.fromJson(json)
        assertEquals("نموذج اختبار رياضيات", deserialized.title)
        assertEquals(3, deserialized.blocks.size)
        assertEquals("اختبار مادة الرياضيات", deserialized.blocks[0].text)
        assertEquals(BlockType.MATH_FORMULA, deserialized.blocks[1].type)
        val img = deserialized.blocks[2]
        assertEquals(BlockType.IMAGE, img.type)
        assertEquals("BEHIND_TEXT", img.imageWrapMode)
        assertEquals(45, img.imageWidthPercent)
        assertEquals(180, img.imageHeightDp)
        assertEquals(0.25f, img.imageOffsetXPercent, 0.01f)
        assertEquals(120f, img.imageOffsetYDp, 0.01f)
        assertEquals(0.4f, img.imageAlpha, 0.01f)
    }

    @Test
    fun `test ExamCanvasJson multi-page round-trip`() {
        val doc = com.example.canvas.ExamDocument(
            title = "اختبار الرياضيات",
            headerFooter = com.example.canvas.ExamHeaderFooter(
                borderStyle = com.example.canvas.PageBorderStyle.DASH_DOT,
                rightLine2 = "مدرسة حيفا",
                leftLine1 = "الصف: الخامس الابتدائي",
                memberTeacherName = "الصفا ماجد",
                subjectTeacherName = "عيسى جاسم محمد"
            ),
            pages = listOf(
                com.example.canvas.ExamPage(
                    items = listOf(
                        com.example.canvas.ExamItem(type = com.example.canvas.ExamItemType.TEXT, text = "س1/ جد الناتج", x = 0.1f, y = 0.1f, sizeSp = 20f, bold = true, zIndex = 1),
                        com.example.canvas.ExamItem(type = com.example.canvas.ExamItemType.FRACTION, numerator = "٣", denominator = "٤", x = 0.4f, y = 0.5f, sizeSp = 22f, zIndex = 2),
                        com.example.canvas.ExamItem(type = com.example.canvas.ExamItemType.ROOT, text = "١٤٤", rootIndex = "", rootArabicRtl = true, x = 0.3f, y = 0.65f, zIndex = 3),
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.ANGLE,
                            text = "٩٠°",
                            angleDegrees = 90f,
                            shapeLengthFraction = 0.25f,
                            shapeRotationDeg = 15f,
                            shapeStrokePt = 2.2f,
                            showAngleArc = true,
                            showAngleLabel = true,
                            x = 0.2f,
                            y = 0.4f,
                            zIndex = 4
                        ),
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.SHAPE,
                            shapeKind = com.example.canvas.ExamShapeKind.PARALLEL_LINES,
                            shapeLengthFraction = 0.35f,
                            shapeRotationDeg = 30f,
                            shapeStrokePt = 1.8f,
                            x = 0.45f,
                            y = 0.35f,
                            zIndex = 5
                        ),
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.DIVIDER,
                            shapeLengthFraction = 0.85f,
                            shapeStrokePt = 1.5f,
                            x = 0.07f,
                            y = 0.55f,
                            zIndex = 6
                        )
                    )
                ),
                com.example.canvas.ExamPage(
                    items = listOf(
                        com.example.canvas.ExamItem(type = com.example.canvas.ExamItemType.IMAGE, imagePath = "/tmp/sample.jpg", imageWidthFraction = 0.45f, imageAlpha = 0.5f, zIndex = -1)
                    )
                )
            )
        )

        val raw = com.example.canvas.ExamCanvasJson.encodeDocument(doc)
        val decoded = com.example.canvas.ExamCanvasJson.decodeDocument(raw)
        assertEquals("اختبار الرياضيات", decoded?.title)
        assertEquals("مدرسة حيفا", decoded?.headerFooter?.rightLine2)
        assertEquals("الصفا ماجد", decoded?.headerFooter?.memberTeacherName)
        assertEquals("عيسى جاسم محمد", decoded?.headerFooter?.subjectTeacherName)
        assertEquals(com.example.canvas.PageBorderStyle.DASH_DOT, decoded?.headerFooter?.borderStyle)
        assertEquals(2, decoded?.pages?.size)
        assertEquals(6, decoded?.pages?.get(0)?.items?.size)
        assertEquals("٣", decoded?.pages?.get(0)?.items?.get(1)?.numerator)
        assertEquals("٤", decoded?.pages?.get(0)?.items?.get(1)?.denominator)
        assertEquals("١٤٤", decoded?.pages?.get(0)?.items?.get(2)?.text)
        val decodedAngle = decoded?.pages?.get(0)?.items?.get(3)
        assertEquals(90f, decodedAngle?.angleDegrees ?: 0f, 0.01f)
        assertEquals(0.25f, decodedAngle?.shapeLengthFraction ?: 0f, 0.01f)
        assertEquals(15f, decodedAngle?.shapeRotationDeg ?: 0f, 0.01f)
        val decodedShape = decoded?.pages?.get(0)?.items?.get(4)
        assertEquals(com.example.canvas.ExamShapeKind.PARALLEL_LINES, decodedShape?.shapeKind)
        assertEquals(30f, decodedShape?.shapeRotationDeg ?: 0f, 0.01f)
        val decodedDivider = decoded?.pages?.get(0)?.items?.get(5)
        assertEquals(com.example.canvas.ExamItemType.DIVIDER, decodedDivider?.type)
        assertEquals(0.85f, decodedDivider?.shapeLengthFraction ?: 0f, 0.01f)
        assertEquals(0.45f, decoded?.pages?.get(1)?.items?.get(0)?.imageWidthFraction ?: 0f, 0.01f)
        assertEquals(0.5f, decoded?.pages?.get(1)?.items?.get(0)?.imageAlpha ?: 0f, 0.01f)
    }

    @Test
    fun `test GeminiVoiceCommandService structured JSON parsing`() {
        val blankSquareJson = """{"action":"SHAPE","shapeKind":"SQUARE","label":"","showLabel":false,"formattedText":"مربع بدون رقم"}"""
        val blankSquareCmd = com.example.canvas.GeminiVoiceCommandService.parseStructuredJson(
            rawJson = blankSquareJson,
            fallbackRawTranscript = "مربع بدون رقم",
            englishDigits = false
        )
        assertTrue(blankSquareCmd is com.example.canvas.VoiceCanvasCommand.InsertShape)
        blankSquareCmd as com.example.canvas.VoiceCanvasCommand.InsertShape
        assertEquals(com.example.canvas.ExamShapeKind.SQUARE, blankSquareCmd.kind)
        assertFalse(blankSquareCmd.showLabel)
        assertEquals("", blankSquareCmd.label)

        val numberedSquareJson = """{"action":"SHAPE","shapeKind":"SQUARE","label":"5 سم","showLabel":true,"formattedText":"مربع ٥ سم"}"""
        val numberedSquareCmd = com.example.canvas.GeminiVoiceCommandService.parseStructuredJson(
            rawJson = numberedSquareJson,
            fallbackRawTranscript = "مربع ٥ سم",
            englishDigits = false
        )
        assertTrue(numberedSquareCmd is com.example.canvas.VoiceCanvasCommand.InsertShape)
        numberedSquareCmd as com.example.canvas.VoiceCanvasCommand.InsertShape
        assertEquals(com.example.canvas.ExamShapeKind.SQUARE, numberedSquareCmd.kind)
        assertTrue(numberedSquareCmd.showLabel)
        assertEquals("٥ سم", numberedSquareCmd.label)

        val angleJson = """{"action":"ANGLE","angleDegrees":45,"label":"45°","showLabel":true,"formattedText":"زاوية ٤٥"}"""
        val angleCmd = com.example.canvas.GeminiVoiceCommandService.parseStructuredJson(
            rawJson = angleJson,
            fallbackRawTranscript = "زاوية ٤٥",
            englishDigits = false
        )
        assertTrue(angleCmd is com.example.canvas.VoiceCanvasCommand.InsertAngle)
        angleCmd as com.example.canvas.VoiceCanvasCommand.InsertAngle
        assertEquals(45f, angleCmd.degrees, 0.01f)
        assertTrue(angleCmd.showLabel)
        assertEquals("٤٥°", angleCmd.label)

        val textJson = """{"action":"TEXT","formattedText":"العلم\u064F نورٌ، أليس كذلك؟"}"""
        val textCmd = com.example.canvas.GeminiVoiceCommandService.parseStructuredJson(
            rawJson = textJson,
            fallbackRawTranscript = "العلم ضمة نور فاصلة أليس كذلك علامة استفهام",
            englishDigits = false,
            forceTextOnly = true
        )
        assertTrue(textCmd is com.example.canvas.VoiceCanvasCommand.InsertText)
        assertEquals("العلم\u064F نورٌ، أليس كذلك؟", (textCmd as com.example.canvas.VoiceCanvasCommand.InsertText).text)
    }

    @Test
    fun `test DocxImporter OpenXML parsing bold underline superscript fontSize and page breaks`() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p>
                  <w:r>
                    <w:rPr><w:b/><w:u w:val="single"/><w:sz w:val="48"/></w:rPr>
                    <w:t>السؤال الأول</w:t>
                  </w:r>
                  <w:r>
                    <w:t xml:space="preserve"> احسب س</w:t>
                  </w:r>
                  <w:r>
                    <w:rPr><w:vertAlign w:val="superscript"/></w:rPr>
                    <w:t>2</w:t>
                  </w:r>
                </w:p>
                <w:p><w:r><w:br w:type="page"/></w:r></w:p>
                <w:p>
                  <w:r><w:t>تكملة الصفحة الثانية</w:t></w:r>
                </w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val pages = com.example.util.DocxImporter.parseDocumentXml(sampleXml.byteInputStream())
        assertEquals(2, pages.size)
        assertTrue(pages[0].body.contains("السؤال الأول احسب س2"))
        val headerSpan = pages[0].spans.firstOrNull { it.bold && it.underline }
        assertTrue(headerSpan != null)
        assertEquals(24f, headerSpan?.fontSizeSp ?: 0f, 0.01f)
        assertTrue(pages[0].spans.any { it.superscript })
        assertEquals("تكملة الصفحة الثانية", pages[1].body)
    }

    @Test
    fun `test Word body directional shape labels JSON round-trip and multi-page PDF export`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = com.example.canvas.ExamDocument(
            title = "اختبار متعدد الصفحات",
            headerFooter = com.example.canvas.ExamHeaderFooter(
                borderStyle = com.example.canvas.PageBorderStyle.ORNATE_CORNERS
            ),
            watermark = com.example.canvas.WatermarkConfig(
                mode = com.example.canvas.WatermarkMode.TEXT,
                text = "نموذج سري",
                alpha = 0.16f,
                rotationDeg = -32f,
                fontSizeSp = 46f,
                colorHex = "#334155"
            ),
            pages = listOf(
                com.example.canvas.ExamPage(
                    wordBody = "الصفحة الأولى: س١/ أجب عن الآتي\n\\frac{٣}{٥} + س2",
                    wordSpans = listOf(
                        com.example.canvas.WordSpanStyle(start = 0, end = 14, fontSizeSp = 18f, bold = true, underline = true)
                    ),
                    wordFontSizeSp = 16f,
                    wordLineSpacing = 1.6f,
                    wordLetterSpacingSp = 0.5f,
                    items = listOf(
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.SHAPE,
                            shapeKind = com.example.canvas.ExamShapeKind.RECTANGLE,
                            text = "المساحة",
                            labelTop = "١٠ سم",
                            labelBottom = "١٠ سم",
                            labelRight = "٤ سم",
                            labelLeft = "٤ سم",
                            x = 0.35f,
                            y = 0.45f
                        ),
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.TEXT,
                            text = "ملاحظة هامة",
                            sizeSp = 72f,
                            isUnderlined = true,
                            lineSpacingMultiplier = 1.8f,
                            letterSpacingSp = 1.0f,
                            shapeRotationDeg = 15f,
                            x = 0.2f,
                            y = 0.65f
                        ),
                        com.example.canvas.ExamItem(
                            type = com.example.canvas.ExamItemType.TABLE,
                            tableRows = 2,
                            tableCols = 3,
                            tableCells = listOf(
                                listOf("ت", "السؤال", "الدرجة"),
                                listOf("١", "عرّف الفاعل", "٥")
                            ),
                            tableHeaderRow = true,
                            tableWidthFraction = 0.80f,
                            tableBorderPt = 1.2f,
                            sizeSp = 13f,
                            x = 0.1f,
                            y = 0.75f
                        )
                    )
                ),
                com.example.canvas.ExamPage(
                    wordBody = "الصفحة الثانية: تكملة بدون هيدر ولا فوتر"
                ),
                com.example.canvas.ExamPage(
                    wordBody = "الصفحة الثالثة الأخيرة: هنا يظهر الفوتر فقط"
                )
            )
        )

        val encoded = com.example.canvas.ExamCanvasJson.encodeDocument(doc)
        val decoded = com.example.canvas.ExamCanvasJson.decodeDocument(encoded)
        assertEquals(3, decoded?.pages?.size)
        assertEquals(com.example.canvas.PageBorderStyle.ORNATE_CORNERS, decoded?.headerFooter?.borderStyle)
        assertEquals(com.example.canvas.WatermarkMode.TEXT, decoded?.watermark?.mode)
        assertEquals("نموذج سري", decoded?.watermark?.text)
        assertEquals(0.16f, decoded?.watermark?.alpha ?: 0f, 0.01f)
        val p0 = decoded?.pages?.get(0)!!
        assertEquals(1.6f, p0.wordLineSpacing, 0.01f)
        assertEquals(0.5f, p0.wordLetterSpacingSp, 0.01f)
        assertEquals(1, p0.wordSpans.size)
        assertTrue(p0.wordSpans[0].underline)
        assertEquals("١٠ سم", p0.items[0].labelTop)
        assertEquals("٤ سم", p0.items[0].labelLeft)
        assertEquals(72f, p0.items[1].sizeSp, 0.01f)
        assertTrue(p0.items[1].isUnderlined)
        assertEquals(15f, p0.items[1].shapeRotationDeg, 0.01f)
        val decodedTable = p0.items[2]
        assertEquals(com.example.canvas.ExamItemType.TABLE, decodedTable.type)
        assertEquals(2, decodedTable.tableRows)
        assertEquals(3, decodedTable.tableCols)
        assertTrue(decodedTable.tableHeaderRow)
        assertEquals("عرّف الفاعل", decodedTable.tableCells[1][1])

        val bitmap = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        doc.pages.forEachIndexed { idx, p ->
            com.example.canvas.ExamCanvasPdfExporter.renderPageForTest(
                canvas = canvas,
                page = p,
                headerFooter = doc.headerFooter,
                isFirstPage = idx == 0,
                isLastPage = idx == doc.pages.lastIndex,
                watermark = doc.watermark
            )
        }
        // Verify all 7 page border styles render cleanly
        assertEquals(7, com.example.canvas.PageBorderStyle.entries.size)
        com.example.canvas.PageBorderStyle.entries.forEach { border ->
            com.example.canvas.ExamCanvasPdfExporter.renderPageForTest(
                canvas = canvas,
                page = doc.pages[0],
                headerFooter = doc.headerFooter.copy(borderStyle = border),
                isFirstPage = true,
                isLastPage = true,
                watermark = doc.watermark
            )
        }
        assertFalse(bitmap.isRecycled)

        // Verify end-to-end .docx ZIP import including embedded image extraction
        val pngBytes = java.io.ByteArrayOutputStream().use { out ->
            val bi = java.awt.image.BufferedImage(24, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB)
            javax.imageio.ImageIO.write(bi, "png", out)
            out.toByteArray()
        }
        val docxFile = java.io.File(context.cacheDir, "sample_exam.docx")
        java.util.zip.ZipOutputStream(java.io.FileOutputStream(docxFile)).use { zos ->
            zos.putNextEntry(java.util.zip.ZipEntry("word/document.xml"))
            zos.write(
                """
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                  <w:body>
                    <w:p><w:r><w:t>اسئلة مستوردة من وورد</w:t></w:r><w:r><w:drawing><a:blip r:embed="rId1"/></w:drawing></w:r></w:p>
                  </w:body>
                </w:document>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()
            zos.putNextEntry(java.util.zip.ZipEntry("word/_rels/document.xml.rels"))
            zos.write(
                """
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Target="media/image1.png"/>
                </Relationships>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()
            zos.putNextEntry(java.util.zip.ZipEntry("word/media/image1.png"))
            zos.write(pngBytes)
            zos.closeEntry()
        }
        val repo = com.example.canvas.ExamCanvasRepository(context)
        val imported = com.example.util.DocxImporter.importFromUri(context, android.net.Uri.fromFile(docxFile), repo)
        assertEquals(null, imported.errorMessage)
        assertEquals(
            "Expected 1 embedded image; body=${imported.document?.pages?.firstOrNull()?.wordBody}, items=${imported.document?.pages?.firstOrNull()?.items}",
            1,
            imported.imageCount
        )
        assertTrue(imported.document?.pages?.firstOrNull()?.wordBody?.contains("اسئلة مستوردة من وورد") == true)
        assertEquals(1, imported.document?.pages?.firstOrNull()?.items?.size)
    }

    @Test
    fun `test automatic below-page overflow opens Page 2 below Page 1`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.canvas.ExamCanvasViewModel(app)
        vm.onWordBodyEditedOnPage(0, "السؤال الأول\nالسطر الثاني الزائد", androidx.compose.ui.text.TextRange(32))
        vm.handlePageWordOverflow(
            pageIndex = 0,
            keepText = "السؤال الأول",
            overflowText = "السطر الثاني الزائد",
            cursorInOverflow = 19
        )
        val st = vm.uiState.value
        assertEquals(2, st.document.pages.size)
        assertEquals(1, st.currentPageIndex)
        assertEquals(1, st.scrollToPageTarget)
        assertEquals("السؤال الأول", st.document.pages[0].wordBody)
        assertEquals("السطر الثاني الزائد", st.document.pages[1].wordBody)
    }
}
