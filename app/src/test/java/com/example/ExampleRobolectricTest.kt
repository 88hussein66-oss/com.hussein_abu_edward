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
    fun `test DeveloperSettingsManager hidden social links default and developer edits`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DeveloperSettingsManager(context)

        // Initially all social links must be hidden
        assertTrue(manager.state.value.socialLinks.none { it.isVisible })

        // Verify default developer PIN
        assertTrue(manager.verifyPin("2026"))
        assertFalse(manager.verifyPin("0000"))

        // Developer adds and enables Telegram and custom website
        manager.updateSocialLink("tg", "تيليجرام", "https://t.me/hussein_exams", true)
        manager.addCustomLink(SocialPlatform.WEBSITE, "مدونة المدرسة", "https://alhashimiya.edu.iq", true)

        val visibleLinks = manager.state.value.socialLinks.filter { it.isVisible }
        assertEquals(2, visibleLinks.size)
        assertEquals("https://t.me/hussein_exams", visibleLinks[0].url)
        assertEquals("https://alhashimiya.edu.iq", visibleLinks[1].url)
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
}
