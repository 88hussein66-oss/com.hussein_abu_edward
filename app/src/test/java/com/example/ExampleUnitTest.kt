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
        assertEquals(9, com.example.canvas.ExamShapeKind.entries.size)
        assertTrue(com.example.canvas.ExamCanvasDefaults.hasArabic("س1/ أجب عن الأسئلة"))
        assertFalse(com.example.canvas.ExamCanvasDefaults.hasArabic("Q1/ Answer the following"))
    }

    @Test
    fun testVoiceCommandParserAndBlankAngles() {
        // Fractions (spoken words, digits, named)
        val frac1 = com.example.canvas.VoiceExamCommandParser.parse("أدرج كسر ثلاثة على خمسة", englishDigits = false)
        assertTrue(frac1 is com.example.canvas.VoiceCanvasCommand.InsertFraction)
        assertEquals("٣", (frac1 as com.example.canvas.VoiceCanvasCommand.InsertFraction).numerator)
        assertEquals("٥", frac1.denominator)

        val frac2 = com.example.canvas.VoiceExamCommandParser.parse("كسر 3/4", englishDigits = true)
        assertEquals("3", (frac2 as com.example.canvas.VoiceCanvasCommand.InsertFraction).numerator)
        assertEquals("4", frac2.denominator)

        val frac3 = com.example.canvas.VoiceExamCommandParser.parse("ثلاثة أرباع", englishDigits = false)
        assertEquals("٣", (frac3 as com.example.canvas.VoiceCanvasCommand.InsertFraction).numerator)
        assertEquals("٤", frac3.denominator)

        // Angles (numbered, blank without number, symbolic)
        val angle90Blank = com.example.canvas.VoiceExamCommandParser.parse("أدرج زاوية قائمة بدون رقم", englishDigits = false)
        assertTrue(angle90Blank is com.example.canvas.VoiceCanvasCommand.InsertAngle)
        angle90Blank as com.example.canvas.VoiceCanvasCommand.InsertAngle
        assertEquals(90f, angle90Blank.degrees, 0.01f)
        assertFalse(angle90Blank.showLabel)
        assertEquals("", angle90Blank.label)

        val angle60 = com.example.canvas.VoiceExamCommandParser.parse("زاوية ستين", englishDigits = false)
        angle60 as com.example.canvas.VoiceCanvasCommand.InsertAngle
        assertEquals(60f, angle60.degrees, 0.01f)
        assertEquals("٦٠°", angle60.label)
        assertTrue(angle60.showLabel)

        val angleSym = com.example.canvas.VoiceExamCommandParser.parse("زاوية س", englishDigits = false)
        angleSym as com.example.canvas.VoiceCanvasCommand.InsertAngle
        assertEquals("س°", angleSym.label)

        // Blank angle label must stay empty (never force fallback digits)
        val blankItem = com.example.canvas.ExamItem(
            type = com.example.canvas.ExamItemType.ANGLE,
            text = "",
            angleDegrees = 75f,
            showAngleLabel = true
        )
        assertEquals("", com.example.canvas.VectorGeometryMetrics.resolveAngleLabel(blankItem))

        // Shapes with optional labels
        val tri = com.example.canvas.VoiceExamCommandParser.parse("ارسم مثلث أ ب ج")
        assertTrue(tri is com.example.canvas.VoiceCanvasCommand.InsertShape)
        assertEquals(com.example.canvas.ExamShapeKind.TRIANGLE, (tri as com.example.canvas.VoiceCanvasCommand.InsertShape).kind)
        assertEquals("أ ب ج", tri.label)

        val parallel = com.example.canvas.VoiceExamCommandParser.parse("مستقيمان متوازيان")
        assertEquals(com.example.canvas.ExamShapeKind.PARALLEL_LINES, (parallel as com.example.canvas.VoiceCanvasCommand.InsertShape).kind)

        // Root & divider & plain text
        val root = com.example.canvas.VoiceExamCommandParser.parse("أدرج جذر تكعيبي 27", englishDigits = false)
        assertTrue(root is com.example.canvas.VoiceCanvasCommand.InsertRoot)
        assertEquals("٢٧", (root as com.example.canvas.VoiceCanvasCommand.InsertRoot).radicand)
        assertEquals("٣", root.index)

        val div = com.example.canvas.VoiceExamCommandParser.parse("أدرج خط فاصل")
        assertTrue(div is com.example.canvas.VoiceCanvasCommand.InsertDivider)

        val plain = com.example.canvas.VoiceExamCommandParser.parse("س1: أجب عن جميع الأسئلة الآتية")
        assertTrue(plain is com.example.canvas.VoiceCanvasCommand.InsertText)
    }

    @Test
    fun testSquareBlankOptionAndSpokenPunctuationDiacritics() {
        val squareWithNum = com.example.canvas.VoiceExamCommandParser.parse("مربع 5 سم", englishDigits = false)
        assertTrue(squareWithNum is com.example.canvas.VoiceCanvasCommand.InsertShape)
        squareWithNum as com.example.canvas.VoiceCanvasCommand.InsertShape
        assertEquals(com.example.canvas.ExamShapeKind.SQUARE, squareWithNum.kind)
        assertTrue(squareWithNum.showLabel)
        assertEquals("٥ سم", squareWithNum.label)

        val squareBlank = com.example.canvas.VoiceExamCommandParser.parse("ارسم مربع بدون رقم", englishDigits = false)
        assertTrue(squareBlank is com.example.canvas.VoiceCanvasCommand.InsertShape)
        squareBlank as com.example.canvas.VoiceCanvasCommand.InsertShape
        assertEquals(com.example.canvas.ExamShapeKind.SQUARE, squareBlank.kind)
        assertFalse(squareBlank.showLabel)
        assertEquals("", squareBlank.label)

        val marked = com.example.canvas.VoiceExamCommandParser.applySpokenPunctuationAndDiacritics(
            "العلم فتحة نور فاصلة والتعلم ضمة حياة فاصلة منقوطة فاجتهد سكون علامة استفهام"
        )
        assertEquals("العلم\u064E نور، والتعلم\u064F حياة؛ فاجتهد\u0652؟", marked)

        val shaddaFatha = com.example.canvas.VoiceExamCommandParser.applySpokenPunctuationAndDiacritics("إن شدة وفتحة العلم")
        assertEquals("إن\u0651\u064E العلم", shaddaFatha)

        val standaloneComma = com.example.canvas.VoiceExamCommandParser.applySpokenPunctuationAndDiacritics("فاصلة")
        assertEquals("،", standaloneComma)
    }

    @Test
    fun testWordRichTextSpansAndDirectionalShapeBox() {
        val text = "س1: احسب س2 + 5"
        var spans = com.example.canvas.ExamRichTextFormat.applyStyleToRange(
            spans = emptyList(),
            textLength = text.length,
            rangeStart = 0,
            rangeEnd = 3,
            setBold = true,
            setUnderline = true,
            setFontSizeSp = 72f
        )
        spans = com.example.canvas.ExamRichTextFormat.applyStyleToRange(
            spans = spans,
            textLength = text.length,
            rangeStart = 10,
            rangeEnd = 11,
            setSuperscript = true
        )
        assertEquals(2, spans.size)
        assertEquals(72f, spans[0].fontSizeSp ?: 0f, 0.01f)
        assertTrue(spans[0].bold)
        assertTrue(spans[0].underline)
        assertTrue(spans[1].superscript)
        assertFalse(spans[1].subscript)

        // Switching same superscript range to subscript clears superscript
        spans = com.example.canvas.ExamRichTextFormat.applyStyleToRange(
            spans = spans,
            textLength = text.length,
            rangeStart = 10,
            rangeEnd = 11,
            setSubscript = true
        )
        assertTrue(spans[1].subscript)
        assertFalse(spans[1].superscript)

        // Inserting prefix shifts span offsets accordingly
        val adjusted = com.example.canvas.ExamRichTextFormat.adjustSpansForTextEdit(
            spans = spans,
            oldText = text,
            newText = "فرع أ) $text"
        )
        assertEquals(7, adjusted[0].start)
        assertEquals(10, adjusted[0].end)
        assertEquals(17, adjusted[1].start)

        // Directional labels expand box size asymmetrically
        val plainShape = com.example.canvas.ExamItem(
            type = com.example.canvas.ExamItemType.SHAPE,
            shapeKind = com.example.canvas.ExamShapeKind.RECTANGLE,
            shapeLengthFraction = 0.25f
        )
        val labeledShape = plainShape.copy(
            labelTop = "١٠ سم",
            labelBottom = "القاعدة",
            labelRight = "٥ سم",
            labelLeft = "٥ سم"
        )
        val plainPad = com.example.canvas.VectorGeometryMetrics.shapePaddingPt(plainShape)
        val labeledPad = com.example.canvas.VectorGeometryMetrics.shapePaddingPt(labeledShape)
        assertTrue(labeledPad.topPt > plainPad.topPt)
        assertTrue(labeledPad.bottomPt > plainPad.bottomPt)
        assertTrue(labeledPad.rightPt > plainPad.rightPt)
        assertTrue(labeledPad.leftPt > plainPad.leftPt)
        val (wLabeled, hLabeled) = com.example.canvas.VectorGeometryMetrics.shapeBoxSizePt(labeledShape)
        val (wPlain, hPlain) = com.example.canvas.VectorGeometryMetrics.shapeBoxSizePt(plainShape)
        assertTrue(wLabeled > wPlain)
        assertTrue(hLabeled > hPlain)
    }

    @Test
    fun testGoogleKeyboardDirectDictationNumberAndMathConversion() {
        // Auto-language digits: Arabic writing yields Arabic-Indic digits, English yields Western digits
        val resAr = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "رقم واحد",
            newCursorPos = 8,
            englishDigits = false
        )
        assertEquals("رقم ١", resAr.text)
        assertEquals(5, resAr.cursorPos)

        val resEn = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "number one",
            newCursorPos = 10,
            englishDigits = false
        )
        assertEquals("number 1", resEn.text)
        assertEquals(8, resEn.cursorPos)

        val resEnCompound = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "question twenty five",
            newCursorPos = 20,
            englishDigits = false
        )
        assertEquals("question 25", resEnCompound.text)

        // Standalone dictation commits match the spoken word language automatically
        val standaloneAr = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "واحد",
            newCursorPos = 4,
            englishDigits = false
        )
        assertEquals("١", standaloneAr.text)

        val standaloneEn = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "five",
            newCursorPos = 4,
            englishDigits = false
        )
        assertEquals("5", standaloneEn.text)

        // Compound numbers + spoken punctuation + diacritics in one commit
        val compound = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "سؤال ثلاثة وعشرون فاصلة العلم ضمة نور علامة استفهام",
            newCursorPos = 51,
            englishDigits = false
        )
        assertEquals("سؤال ٢٣، العلم\u064F نور؟", compound.text)

        // Spoken fraction in Arabic voice commit
        val mathFrac = com.example.canvas.VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = "",
            newText = "احسب كسر ثلاثة على خمسة",
            newCursorPos = 23,
            englishDigits = false
        )
        assertEquals("احسب \\frac{٣}{٥}", mathFrac.text)
    }
}
