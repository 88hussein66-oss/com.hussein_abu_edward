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
}

