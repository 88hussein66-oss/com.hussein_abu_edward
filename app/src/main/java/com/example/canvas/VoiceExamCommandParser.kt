package com.example.canvas

import com.example.util.ArabicAndMathSymbols
import kotlin.math.roundToInt

/**
 * Structured exam canvas actions parsed from Arabic/English voice input.
 */
sealed class VoiceCanvasCommand {
    data class InsertFraction(
        val numerator: String,
        val denominator: String
    ) : VoiceCanvasCommand() {
        override fun summaryAr(): String = "إدراج كسر: $numerator / $denominator"
    }

    data class InsertAngle(
        val degrees: Float,
        val label: String,
        val showLabel: Boolean
    ) : VoiceCanvasCommand() {
        override fun summaryAr(): String = if (showLabel && label.isNotBlank()) {
            "إدراج زاوية ${degrees.roundToInt()}° ($label)"
        } else {
            "إدراج زاوية ${degrees.roundToInt()}° (بدون رقم)"
        }
    }

    data class InsertShape(
        val kind: ExamShapeKind,
        val label: String,
        val showLabel: Boolean = label.isNotBlank()
    ) : VoiceCanvasCommand() {
        override fun summaryAr(): String = if (showLabel && label.isNotBlank()) {
            "إدراج ${kind.labelAr}: $label"
        } else {
            "إدراج ${kind.labelAr} (بدون رقم)"
        }
    }

    data class InsertRoot(
        val radicand: String,
        val index: String,
        val isArabicRtl: Boolean
    ) : VoiceCanvasCommand() {
        override fun summaryAr(): String = if (index.isNotBlank()) {
            "إدراج جذر دليله $index للعدد $radicand"
        } else {
            "إدراج جذر $radicand"
        }
    }

    data object InsertDivider : VoiceCanvasCommand() {
        override fun summaryAr(): String = "إدراج خط فاصل"
    }

    data class InsertText(
        val text: String
    ) : VoiceCanvasCommand() {
        override fun summaryAr(): String = "إدراج نص"
    }

    abstract fun summaryAr(): String
}

object VoiceExamCommandParser {

    private val leadingCommandWords = listOf(
        "أدرج", "ادرج", "إدراج", "ادراج",
        "أضف", "اضف", "إضافة", "اضافة",
        "ارسم", "أرسم", "رسم", "حط", "اكتب", "سوي", "اعمل"
    )

    private val unitWords = mapOf(
        "صفر" to 0,
        "واحد" to 1, "واحدة" to 1, "احد" to 1, "أحد" to 1,
        "اثنان" to 2, "اثنين" to 2, "اثنتان" to 2, "اثنتين" to 2, "تنين" to 2,
        "ثلاثة" to 3, "ثلاثه" to 3, "ثلاث" to 3, "تلاتة" to 3,
        "أربعة" to 4, "اربعة" to 4, "أربعه" to 4, "اربعه" to 4, "أربع" to 4, "اربع" to 4,
        "خمسة" to 5, "خمسه" to 5, "خمس" to 5,
        "ستة" to 6, "سته" to 6, "ست" to 6,
        "سبعة" to 7, "سبعه" to 7, "سبع" to 7,
        "ثمانية" to 8, "ثمانيه" to 8, "ثمان" to 8, "تمانية" to 8,
        "تسعة" to 9, "تسعه" to 9, "تسع" to 9,
        "عشرة" to 10, "عشره" to 10, "عشر" to 10,
        "أحد عشر" to 11, "احد عشر" to 11, "حدعش" to 11,
        "اثنا عشر" to 12, "اثني عشر" to 12, "اطنعش" to 12,
        "ثلاثة عشر" to 13, "ثلاثه عشر" to 13,
        "أربعة عشر" to 14, "اربعة عشر" to 14,
        "خمسة عشر" to 15, "خمسه عشر" to 15,
        "ستة عشر" to 16, "سته عشر" to 16,
        "سبعة عشر" to 17, "سبعه عشر" to 17,
        "ثمانية عشر" to 18, "ثمانيه عشر" to 18,
        "تسعة عشر" to 19, "تسعه عشر" to 19
    )

    private val tensWords = mapOf(
        "عشرون" to 20, "عشرين" to 20,
        "ثلاثون" to 30, "ثلاثين" to 30,
        "أربعون" to 40, "أربعين" to 40, "اربعون" to 40, "اربعين" to 40,
        "خمسون" to 50, "خمسين" to 50,
        "ستون" to 60, "ستين" to 60,
        "سبعون" to 70, "سبعين" to 70,
        "ثمانون" to 80, "ثمانين" to 80,
        "تسعون" to 90, "تسعين" to 90
    )

    private val namedFractions = listOf(
        listOf("ثلاثة أرباع", "ثلاثة ارباع", "ثلاث ارباع", "تلات ارباع") to (3 to 4),
        listOf("ثلاثة أخماس", "ثلاثة اخماس", "ثلاث اخماس") to (3 to 5),
        listOf("أربعة أخماس", "اربعة اخماس", "اربع اخماس") to (4 to 5),
        listOf("خمسين", "خمسان") to (2 to 5),
        listOf("ثلثين", "ثلثان") to (2 to 3),
        listOf("نصف", "نص") to (1 to 2),
        listOf("ثلث") to (1 to 3),
        listOf("ربع") to (1 to 4),
        listOf("خمس") to (1 to 5),
        listOf("سدس") to (1 to 6),
        listOf("سبع") to (1 to 7),
        listOf("ثمن") to (1 to 8),
        listOf("تسع") to (1 to 9),
        listOf("عشر") to (1 to 10)
    )

    private val spokenMultiWordMarks = listOf(
        listOf("شدة مع فتحة", "شده مع فتحه", "شدة وفتحة", "شده وفتحه", "شدة و فتحة", "شده و فتحه") to "\u0651\u064E",
        listOf("شدة مع ضمة", "شده مع ضمه", "شدة وضمة", "شده وضمه", "شدة و ضمة", "شده و ضمه") to "\u0651\u064F",
        listOf("شدة مع كسرة", "شده مع كسره", "شدة وكسرة", "شده وكسره", "شدة و كسرة", "شده و كسره") to "\u0651\u0650",
        listOf("شدة مع تنوين فتح", "شده مع تنوين فتح", "شدة وتنوين فتح") to "\u0651\u064B",
        listOf("شدة مع تنوين ضم", "شده مع تنوين ضم", "شدة وتنوين ضم") to "\u0651\u064C",
        listOf("شدة مع تنوين كسر", "شده مع تنوين كسر", "شدة وتنوين كسر") to "\u0651\u064D",
        listOf("تنوين بالفتح", "تنوين الفتح", "تنوين فتح", "فتحتين", "فتحتان") to "\u064B",
        listOf("تنوين بالضم", "تنوين الضم", "تنوين ضم", "ضمتين", "ضمتان") to "\u064C",
        listOf("تنوين بالكسر", "تنوين الكسر", "تنوين كسر", "كسرتين", "كسرتان") to "\u064D",
        listOf("ألف خنجرية", "الف خنجرية", "الف خنجريه", "ألف صغيرة", "الف صغيره") to "\u0670",
        listOf("فاصلة منقوطة", "فاصله منقوطه", "فارزة منقوطة", "فارزه منقوطه", "الفاصلة المنقوطة", "الفارزة المنقوطة") to "؛",
        listOf("علامة استفهام", "علامه استفهام", "إشارة استفهام", "اشارة استفهام") to "؟",
        listOf("نقطتان رأسيتان", "نقطتين رأسيتين", "نقطتان راسيتان", "نقطتين فوق بعض") to ":",
        listOf("علامة تعجب", "علامه تعجب", "إشارة تعجب", "اشارة تعجب") to "!",
        listOf("قوس مفتوح", "افتح قوس", "إفتح قوس") to "(",
        listOf("قوس مغلق", "أغلق قوس", "اغلق قوس", "سكر قوس", "سد قوس") to ")"
    )

    private val spokenSingleWordMarks = listOf(
        listOf("الفاصلة", "الفارزة", "فاصلة", "فاصله", "فارزة", "فارزه") to "،",
        listOf("نقطتان", "نقطتين") to ":",
        listOf("نقطة", "نقطه") to ".",
        listOf("فتحة", "فتحه") to "\u064E",
        listOf("ضمة", "ضمه") to "\u064F",
        listOf("كسرة", "كسره") to "\u0650",
        listOf("سكون") to "\u0652",
        listOf("شدة", "شده") to "\u0651",
        listOf("مدة", "مده") to "\u0653"
    )

    private val noNumberAliases = listOf(
        "بدون رقم", "من غير رقم", "بلا رقم", "بدون قياس",
        "بدون كتابة", "بدون كتابه", "بدون نص",
        "فارغ", "فارغة", "فارغه", "فاضي", "فاضية", "فاضيه"
    )

    /**
     * Converts spoken Arabic punctuation and diacritics into real Unicode marks
     * attached directly to the preceding word/letter (no stray leading spaces).
     */
    fun applySpokenPunctuationAndDiacritics(rawInput: String): String {
        if (rawInput.isBlank()) return rawInput
        var result = rawInput.trim()

        // Strip leading command verb only when the entire utterance is a single spoken mark
        val singleCheck = stripLeadingCommandWord(normalizeArabic(result))
        val isStandaloneMark = spokenMultiWordMarks.any { (aliases, _) ->
            aliases.any { normalizeArabic(it) == singleCheck }
        } || spokenSingleWordMarks.any { (aliases, _) ->
            aliases.any { normalizeArabic(it) == singleCheck }
        }
        if (isStandaloneMark) {
            for (word in leadingCommandWords) {
                val pattern = Regex("""^${Regex.escape(word)}\s+""")
                if (pattern.containsMatchIn(result)) {
                    result = pattern.replaceFirst(result, "")
                    break
                }
            }
        }

        // 1. Replace multi-word phrases first so e.g. "فاصلة منقوطة" beats "فاصلة"
        for ((aliases, mark) in spokenMultiWordMarks) {
            for (alias in aliases) {
                val regex = Regex("""(?<!\S)${Regex.escape(alias)}(?!\S)""")
                result = regex.replace(result, mark)
            }
        }

        // 2. Replace standalone single-word marks
        for ((aliases, mark) in spokenSingleWordMarks) {
            for (alias in aliases) {
                val regex = Regex("""(?<!\S)${Regex.escape(alias)}(?!\S)""")
                result = regex.replace(result, mark)
            }
        }

        // 3. Remove spaces immediately before combining Arabic diacritics and punctuation
        result = result
            .replace(Regex("""\s+([\u064B-\u0653\u0670])"""), "$1")
            .replace(Regex("""\s+([،؛؟.:!)])"""), "$1")
            .replace(Regex("""\(\s+"""), "(")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .trim()

        return result
    }

    fun isCombiningDiacritic(ch: Char): Boolean {
        val code = ch.code
        return code in 0x064B..0x065F || code == 0x0670
    }

    fun isTrailingPunctuation(ch: Char): Boolean {
        return ch in listOf('،', '؛', '؟', '.', ':', '!', ')')
    }

    fun parse(rawInput: String, englishDigits: Boolean = false): VoiceCanvasCommand {
        val raw = rawInput.trim()
        if (raw.isEmpty()) return VoiceCanvasCommand.InsertText("")

        val normalized = normalizeArabic(raw)
        val stripped = stripLeadingCommandWord(normalized)

        // 1. Horizontal divider
        if (isDividerCommand(stripped, normalized)) {
            return VoiceCanvasCommand.InsertDivider
        }

        // 2. Fraction
        parseFraction(stripped, normalized, englishDigits)?.let { return it }

        // 3. Root
        parseRoot(stripped, normalized, englishDigits)?.let { return it }

        // 4. Angle (supports both numbered and blank "بدون رقم")
        parseAngle(stripped, normalized, englishDigits)?.let { return it }

        // 5. Geometric shape (supports optional spoken label AND explicit "بدون رقم")
        parseShape(stripped, raw, englishDigits)?.let { return it }

        // 6. Regular dictated question text (convert spoken punctuation & diacritics into real marks)
        return VoiceCanvasCommand.InsertText(applySpokenPunctuationAndDiacritics(raw))
    }

    private fun isDividerCommand(stripped: String, normalized: String): Boolean {
        val candidates = listOf("خط فاصل", "فاصل", "سطر فاصل", "خط افقي", "خط عرضي")
        return candidates.any { stripped == it || normalized.contains(it) && normalized.split(" ").size <= 4 }
    }

    private fun parseFraction(
        stripped: String,
        normalized: String,
        englishDigits: Boolean
    ): VoiceCanvasCommand.InsertFraction? {
        val hasFractionKeyword = normalized.contains("كسر")
        val hasSlash = Regex("""[\d٠-٩]+\s*/\s*[\d٠-٩]+""").find(normalized)
        if (hasSlash != null && (hasFractionKeyword || normalized.split(" ").size <= 4)) {
            val parts = hasSlash.value.split("/").map { it.trim() }
            if (parts.size == 2) {
                return VoiceCanvasCommand.InsertFraction(
                    numerator = formatDigits(parts[0], englishDigits),
                    denominator = formatDigits(parts[1], englishDigits)
                )
            }
        }

        // Explicit: "كسر 3 على 5" / "كسر ثلاثة على خمسة" / "كسر بسط 2 مقام 7"
        val explicitRegex = Regex("""(?:كسر\s+)?(?:البسط\s+|بسط\s+)?(.+?)\s+(?:على|علي|تقسيم|المقام|مقام)\s+(.+)""")
        if (hasFractionKeyword) {
            val afterKeyword = stripped.replaceFirst(Regex("""^كسر\s*"""), "").trim()
            val match = explicitRegex.find(afterKeyword)
            if (match != null) {
                val n = extractNumberString(match.groupValues[1])
                val d = extractNumberString(match.groupValues[2])
                if (n != null && d != null) {
                    return VoiceCanvasCommand.InsertFraction(
                        numerator = formatDigits(n, englishDigits),
                        denominator = formatDigits(d, englishDigits)
                    )
                }
            }
            // Check named fraction after "كسر" e.g. "أدرج كسر ثلاثة أرباع"
            matchNamedFraction(afterKeyword)?.let { (n, d) ->
                return VoiceCanvasCommand.InsertFraction(
                    numerator = formatDigits(n.toString(), englishDigits),
                    denominator = formatDigits(d.toString(), englishDigits)
                )
            }
            // Default blank-ready sample if user just says "أدرج كسر"
            if (afterKeyword.isBlank()) {
                return VoiceCanvasCommand.InsertFraction(
                    numerator = formatDigits("3", englishDigits),
                    denominator = formatDigits("5", englishDigits)
                )
            }
        }

        // Short standalone named fraction like "ثلاثة أرباع" or "نصف"
        if (normalized.split(" ").size <= 3) {
            matchNamedFraction(stripped)?.let { (n, d) ->
                return VoiceCanvasCommand.InsertFraction(
                    numerator = formatDigits(n.toString(), englishDigits),
                    denominator = formatDigits(d.toString(), englishDigits)
                )
            }
        }

        return null
    }

    private fun matchNamedFraction(phrase: String): Pair<Int, Int>? {
        val clean = phrase.trim()
        for ((aliases, pair) in namedFractions) {
            if (aliases.any { clean == normalizeArabic(it) || clean.endsWith(" ${normalizeArabic(it)}") }) {
                return pair
            }
        }
        return null
    }

    private fun parseRoot(
        stripped: String,
        normalized: String,
        englishDigits: Boolean
    ): VoiceCanvasCommand.InsertRoot? {
        if (!normalized.contains("جذر")) return null
        val afterKeyword = stripped.replaceFirst(Regex("""^جذر\s*"""), "").trim()
        val isCubic = afterKeyword.contains("تكعيبي") || afterKeyword.contains("التكعيبي")
        val isEnglish = afterKeyword.contains("انجليزي") || afterKeyword.contains("انكليزي") || afterKeyword.contains("لاتيني")
        val cleaned = afterKeyword
            .replace(Regex("""(ال)?(تربيعي|تكعيبي|انجليزي|انكليزي|لاتيني|للعدد|من|قياس)"""), " ")
            .trim()
        val rad = extractNumberString(cleaned) ?: "144"
        val idx = if (isCubic) formatDigits("3", englishDigits) else ""
        return VoiceCanvasCommand.InsertRoot(
            radicand = formatDigits(rad, englishDigits),
            index = idx,
            isArabicRtl = !isEnglish && !englishDigits
        )
    }

    private fun parseAngle(
        stripped: String,
        normalized: String,
        englishDigits: Boolean
    ): VoiceCanvasCommand.InsertAngle? {
        if (!normalized.contains("زاويه") && !normalized.contains("زاوية")) return null
        val noNumberRequested = listOf(
            "بدون رقم", "من غير رقم", "بلا رقم", "فارغه", "فارغة", "بدون كتابه", "بدون كتابة", "بدون قياس", "فاضيه", "فاضية"
        ).any { normalized.contains(normalizeArabic(it)) }

        var deg = when {
            normalized.contains("قايمه") || normalized.contains("قائمة") || normalized.contains("قائمه") -> 90f
            normalized.contains("مستقيمه") || normalized.contains("مستقيمة") -> 180f
            normalized.contains("حاده") || normalized.contains("حادة") -> 45f
            normalized.contains("منفرجه") || normalized.contains("منفرجة") -> 120f
            else -> null
        }

        // Extract explicit numeric degree if spoken
        val afterKeyword = stripped
            .replace(Regex("""^زاوي[ةه]\s*"""), "")
            .replace(Regex("""بدون\s+رقم|من\s+غير\s+رقم|بلا\s+رقم|بدون\s+كتاب[ةه]|بدون\s+قياس|فارغ[ةه]|فاضي[ةه]"""), " ")
            .replace(Regex("""درج[ةه]|قياسها|قياس|مقدارها|مقدار"""), " ")
            .trim()

        if (deg == null) {
            val numStr = extractNumberString(afterKeyword)
            deg = numStr?.toFloatOrNull()?.coerceIn(5f, 355f)
        }

        val resolvedDeg = deg ?: 45f

        // Check for symbolic label like "زاوية س" or "زاوية ص"
        val customSymbol = Regex("""^(س|ص|ع|أ|ا|ب|ج|د|ه|هـ|θ|x|y)$""").find(afterKeyword)?.value
        return when {
            noNumberRequested -> VoiceCanvasCommand.InsertAngle(
                degrees = resolvedDeg,
                label = "",
                showLabel = false
            )
            customSymbol != null -> VoiceCanvasCommand.InsertAngle(
                degrees = resolvedDeg,
                label = if (customSymbol.length == 1 && customSymbol in listOf("س", "ص", "ع")) "${customSymbol}°" else customSymbol,
                showLabel = true
            )
            else -> {
                val formatted = "${resolvedDeg.roundToInt()}°"
                VoiceCanvasCommand.InsertAngle(
                    degrees = resolvedDeg,
                    label = formatDigits(formatted, englishDigits),
                    showLabel = true
                )
            }
        }
    }

    private fun parseShape(
        stripped: String,
        raw: String,
        englishDigits: Boolean
    ): VoiceCanvasCommand.InsertShape? {
        val entries = listOf(
            ExamShapeKind.PARALLEL_LINES to listOf("مستقيمين متوازيين", "مستقيمان متوازيان", "خطين متوازيين", "متوازيان", "متوازيين", "توازي"),
            ExamShapeKind.PERPENDICULAR_LINES to listOf("مستقيمين متعامدين", "مستقيمان متعامدان", "خطين متعامدين", "متعامدان", "متعامدين", "تعامد"),
            ExamShapeKind.INTERSECTING_LINES to listOf("مستقيمين متقاطعين", "مستقيمان متقاطعان", "خطين متقاطعين", "متقاطعان", "متقاطعين", "تقاطع"),
            ExamShapeKind.RAY to listOf("شعاع", "نصف مستقيم"),
            ExamShapeKind.LINE to listOf("خط مستقيم", "مستقيم", "قطعه مستقيمه", "قطعة مستقيمة"),
            ExamShapeKind.TRIANGLE to listOf("مثلث"),
            ExamShapeKind.SQUARE to listOf("مربع"),
            ExamShapeKind.RECTANGLE to listOf("مستطيل"),
            ExamShapeKind.CIRCLE to listOf("دايره", "دائرة", "دائره")
        )

        val normRaw = normalizeArabic(raw)
        val noNumberRequested = noNumberAliases.any { normRaw.contains(normalizeArabic(it)) }

        // Only treat as a shape command if it starts with a shape keyword (after stripping command verb)
        // or is very short, so long dictated sentences mentioning a triangle aren't swallowed!
        val wordCount = stripped.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        for ((kind, aliases) in entries) {
            for (alias in aliases) {
                val normAlias = normalizeArabic(alias)
                if (stripped == normAlias ||
                    (stripped.startsWith("$normAlias ") && wordCount <= 6)
                ) {
                    if (noNumberRequested) {
                        return VoiceCanvasCommand.InsertShape(
                            kind = kind,
                            label = "",
                            showLabel = false
                        )
                    }
                    val remainderRaw = raw.trim()
                        .replaceFirst(Regex("""^(${leadingCommandWords.joinToString("|")})\s+"""), "")
                        .replaceFirst(Regex("""^${Regex.escape(alias)}\s*""", RegexOption.IGNORE_CASE), "")
                        .replaceFirst(Regex("""^(باسم|مكتوب\s+عليه|اكتب\s+عليه|تسميه|تسمية|طوله|طول\s+ضلعه|قياسه|قياس)\s+"""), "")
                        .trim()
                    val formattedRemainder = if (remainderRaw.isNotEmpty()) {
                        formatDigits(applySpokenPunctuationAndDiacritics(remainderRaw), englishDigits)
                    } else {
                        ""
                    }
                    return VoiceCanvasCommand.InsertShape(
                        kind = kind,
                        label = formattedRemainder,
                        showLabel = formattedRemainder.isNotEmpty()
                    )
                }
            }
        }
        return null
    }

    internal fun extractNumberString(input: String): String? {
        val english = ArabicAndMathSymbols.toEnglishNumerals(input)
        val digitMatch = Regex("""\d+""").find(english)
        if (digitMatch != null) return digitMatch.value

        val clean = normalizeArabic(input)
            .replace("مايه", "مئة")
            .replace("مائة", "مئة")
            .replace("ميه", "مئة")
            .replace("ميتين", "مئتين")
            .trim()
        if (clean.isEmpty()) return null

        // Handle compound Arabic numbers like "خمسة وأربعون", "مائة وعشرون", "مئة وثمانون", "تسعون"
        var total = 0
        var matched = false
        val tokens = clean.split(Regex("\\s+")).map { it.removePrefix("و") }.filter { it.isNotBlank() }

        // Check two-word teen matches first
        for ((phrase, value) in unitWords) {
            if (phrase.contains(" ") && clean.contains(normalizeArabic(phrase))) {
                total += value
                matched = true
                break
            }
        }
        if (matched && tokens.size <= 2) return total.toString()

        for (tok in tokens) {
            when {
                tok == "مئه" || tok == "مئة" -> {
                    total += 100
                    matched = true
                }
                tok == "مئتين" || tok == "مئتان" -> {
                    total += 200
                    matched = true
                }
                tok == "ثلاثمئه" || tok == "ثلاثمئة" -> {
                    total += 300
                    matched = true
                }
                tensWords.containsKey(tok) -> {
                    total += tensWords[tok] ?: 0
                    matched = true
                }
                unitWords.containsKey(tok) -> {
                    total += unitWords[tok] ?: 0
                    matched = true
                }
            }
        }
        return if (matched) total.toString() else null
    }

    private fun stripLeadingCommandWord(text: String): String {
        var result = text.trim()
        for (word in leadingCommandWords) {
            val norm = normalizeArabic(word)
            if (result.startsWith("$norm ")) {
                result = result.removePrefix("$norm ").trim()
                break
            }
        }
        return result
    }

    private fun normalizeArabic(input: String): String {
        return input
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "") // strip diacritics for matching
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private fun formatDigits(text: String, englishDigits: Boolean): String {
        return if (englishDigits) {
            ArabicAndMathSymbols.toEnglishNumerals(text)
        } else {
            ArabicAndMathSymbols.toArabicNumerals(text)
        }
    }
}
