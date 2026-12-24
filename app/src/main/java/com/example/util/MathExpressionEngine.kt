package com.example.util

sealed class MathToken {
    data class PlainText(val text: String) : MathToken()
    data class Fraction(val numerator: String, val denominator: String) : MathToken()
    data class Root(val index: String, val radicand: String, val isArabicRtl: Boolean) : MathToken()
    data class LongDivision(val divisor: String, val dividend: String) : MathToken()
    data class BoxToken(val content: String) : MathToken()
}

object MathExpressionEngine {

    private val tokenPattern = Regex(
        """\\frac\{([^{}]*)\}\{([^{}]*)\}|\\arsqrt(?:\[([^\[\]]*)\])?\{([^{}]*)\}|\\sqrt(?:\[([^\[\]]*)\])?\{([^{}]*)\}|\\longdiv\{([^{}]*)\}\{([^{}]*)\}|\\box\{([^{}]*)\}"""
    )

    fun containsMathMarkup(text: String): Boolean {
        return text.contains("\\frac{") ||
            text.contains("\\sqrt") ||
            text.contains("\\arsqrt") ||
            text.contains("\\longdiv{") ||
            text.contains("\\box{")
    }

    fun parseLine(line: String): List<MathToken> {
        if (line.isEmpty()) return emptyList()
        val tokens = mutableListOf<MathToken>()
        var lastIndex = 0
        for (match in tokenPattern.findAll(line)) {
            if (match.range.first > lastIndex) {
                tokens.add(MathToken.PlainText(line.substring(lastIndex, match.range.first)))
            }
            val groups = match.groupValues
            when {
                match.value.startsWith("\\frac") -> {
                    tokens.add(MathToken.Fraction(numerator = groups[1].trim(), denominator = groups[2].trim()))
                }
                match.value.startsWith("\\arsqrt") -> {
                    tokens.add(MathToken.Root(index = groups[3].trim(), radicand = groups[4].trim(), isArabicRtl = true))
                }
                match.value.startsWith("\\sqrt") -> {
                    val body = groups[6].trim()
                    val hasArabicDigitsOrLetters = body.any { it in '\u0600'..'\u06FF' }
                    tokens.add(MathToken.Root(index = groups[5].trim(), radicand = body, isArabicRtl = hasArabicDigitsOrLetters))
                }
                match.value.startsWith("\\longdiv") -> {
                    tokens.add(MathToken.LongDivision(divisor = groups[7].trim(), dividend = groups[8].trim()))
                }
                match.value.startsWith("\\box") -> {
                    tokens.add(MathToken.BoxToken(content = groups[9].trim()))
                }
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < line.length) {
            tokens.add(MathToken.PlainText(line.substring(lastIndex)))
        }
        return tokens
    }
}
