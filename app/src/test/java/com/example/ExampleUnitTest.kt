package com.example

import com.example.util.ArabicAndMathSymbols
import com.example.util.GitHubUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testArabicNumeralConversion() {
        val english = "Math 2026: x = 15 + 7 = 22"
        val arabic = ArabicAndMathSymbols.toArabicNumerals(english)
        assertEquals("Math ٢٠٢٦: x = ١٥ + ٧ = ٢٢", arabic)

        val reverted = ArabicAndMathSymbols.toEnglishNumerals(arabic)
        assertEquals(english, reverted)
    }

    @Test
    fun testGitHubVersionComparison() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("0.9.5", "1.0.0"))
    }

    @Test
    fun testOnlySingleOfficialTemplateExists() {
        assertEquals(1, com.example.data.template.TemplateProvider.templates.size)
        assertEquals("official_iraqi_exam", com.example.data.template.TemplateProvider.templates.first().id)
        assertEquals("88hussein66-oss/com.hussein_abu_edward", com.example.data.repository.DEFAULT_GITHUB_REPO)
    }

    @Test
    fun testPrintedMathExpressionParsing() {
        val tokens = com.example.util.MathExpressionEngine.parseLine(
            """س١) \frac{٢}{٣} + \arsqrt{١٩٦} و \longdiv{٦٠}{١٥٠٠}"""
        )
        assertTrue(tokens.any { it is com.example.util.MathToken.Fraction && it.numerator == "٢" && it.denominator == "٣" })
        assertTrue(tokens.any { it is com.example.util.MathToken.Root && it.radicand == "١٩٦" && it.isArabicRtl })
        assertTrue(tokens.any { it is com.example.util.MathToken.LongDivision && it.divisor == "٦٠" && it.dividend == "١٥٠٠" })
    }

    @Test
    fun testOfficialExamTemplateIsBlankWithBottomSignatures() {
        val mathDoc = com.example.data.template.IraqiExamTemplates.generateIraqiExam(
            stage = com.example.data.template.IraqiSchoolStage.PRIMARY_5,
            subject = com.example.data.template.IraqiSubject.MATHEMATICS,
            teacherName = "حسين علي"
        )
        assertTrue(mathDoc.isIraqiExam)
        assertEquals("", mathDoc.footerNotes)
        assertEquals("", mathDoc.blocks.first().text)
        val sig = mathDoc.blocks.last()
        assertEquals(com.example.data.model.BlockType.SIGNATURE, sig.type)
        assertTrue(sig.signatureRole.contains("المعلم العضو"))
        assertTrue(sig.signatureName.contains("معلم المادة"))

        val engDoc = com.example.data.template.IraqiExamTemplates.generateIraqiExam(
            stage = com.example.data.template.IraqiSchoolStage.PRIMARY_5,
            subject = com.example.data.template.IraqiSubject.ENGLISH,
            teacherName = "Aqeel Jassim"
        )
        assertEquals("", engDoc.blocks.first().text)
        assertTrue(engDoc.blocks.last().signatureRole.contains("Member Teacher"))
        assertTrue(engDoc.blocks.last().signatureName.contains("Teacher of English"))
    }

    @Test
    fun testMathSpanRoundTripAndDiacriticsComplete() {
        val sample = """احسب \frac{٣}{٥} + \arsqrt[٣]{٢٧}"""
        val spans = com.example.util.MathExpressionEngine.parseLineWithSpans(sample)
        val reconstructed = spans.joinToString("") { com.example.util.MathExpressionEngine.formatToken(it.token) }
        assertEquals(sample, reconstructed)

        val emptyFractionSpans = com.example.util.MathExpressionEngine.parseLineWithSpans("""\frac{}{}""")
        assertEquals(1, emptyFractionSpans.size)
        assertTrue(emptyFractionSpans.first().token is com.example.util.MathToken.Fraction)

        val marks = com.example.util.ArabicAndMathSymbols.diacritics.map { it.labelAr }
        assertTrue(marks.any { it.contains("فتحة") })
        assertTrue(marks.any { it.contains("ضمة") })
        assertTrue(marks.any { it.contains("كسرة") })
        assertTrue(marks.any { it.contains("سكون") })
        assertTrue(marks.any { it.contains("شدة") })
        assertTrue(marks.any { it.contains("تنوين فتح") })
        assertTrue(marks.any { it.contains("تنوين ضم") })
        assertTrue(marks.any { it.contains("تنوين كسر") })
    }

    @Test
    fun testExamCanvasStarterAndDirection() {
        val starter = com.example.canvas.ExamCanvasDefaults.defaultStarterItems()
        assertTrue(starter.isEmpty())
        val hf = com.example.canvas.ExamHeaderFooter()
        assertTrue(hf.basmalah.contains("بسم الله"))
        assertTrue(hf.centerTitle.contains("نصف السنة"))
        assertTrue(hf.memberTeacherTitle.contains("المعلم العضو"))
        assertTrue(hf.subjectTeacherTitle.contains("معلم المادة"))
        assertEquals(com.example.canvas.PageBorderStyle.DASH_DOT, hf.borderStyle)
        assertEquals(8, com.example.canvas.ExamShapeKind.entries.size)
        assertTrue(com.example.canvas.ExamCanvasDefaults.hasArabic("س1/ أجب عن الأسئلة"))
        assertFalse(com.example.canvas.ExamCanvasDefaults.hasArabic("Q1/ Answer the following"))
    }
}
