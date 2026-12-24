package com.example.util

sealed class MathToken {
    data class PlainText(val text: String) : MathToken()
    data class Fraction(val numerator: String, val denominator: String) : MathToken()
    data class Root(val index: String, val radicand: String, val isArabicRtl: Boolean) : MathToken()
    data class LongDivision(val divisor: String, val dividend: String) : MathToken()
    data class BoxToken(val content: String) : MathToken()
}

data class MathTokenSpan(
    val token: MathToken,
    val start: Int,
    val end: Int
)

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
        return parseLineWithSpans(line).map { it.token }
    }

    fun parseLineWithSpans(line: String): List<MathTokenSpan> {
        if (line.isEmpty()) return emptyList()
        val spans = mutableListOf<MathTokenSpan>()
        var lastIndex = 0
        for (match in tokenPattern.findAll(line)) {
            if (match.range.first > lastIndex) {
                spans.add(
                    MathTokenSpan(
                        token = MathToken.PlainText(line.substring(lastIndex, match.range.first)),
                        start = lastIndex,
                        end = match.range.first
                    )
                )
            }
            val groups = match.groupValues
            val mathToken: MathToken? = when {
                match.value.startsWith("\\frac") -> {
                    MathToken.Fraction(numerator = groups[1].trim(), denominator = groups[2].trim())
                }
                match.value.startsWith("\\arsqrt") -> {
                    MathToken.Root(index = groups[3].trim(), radicand = groups[4].trim(), isArabicRtl = true)
                }
                match.value.startsWith("\\sqrt") -> {
                    val body = groups[6].trim()
                    val hasArabicDigitsOrLetters = body.any { it in '\u0600'..'\u06FF' }
                    MathToken.Root(index = groups[5].trim(), radicand = body, isArabicRtl = hasArabicDigitsOrLetters)
                }
                match.value.startsWith("\\longdiv") -> {
                    MathToken.LongDivision(divisor = groups[7].trim(), dividend = groups[8].trim())
                }
                match.value.startsWith("\\box") -> {
                    MathToken.BoxToken(content = groups[9].trim())
                }
                else -> null
            }
            if (mathToken != null) {
                spans.add(
                    MathTokenSpan(
                        token = mathToken,
                        start = match.range.first,
                        end = match.range.last + 1
                    )
                )
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < line.length) {
            spans.add(
                MathTokenSpan(
                    token = MathToken.PlainText(line.substring(lastIndex)),
                    start = lastIndex,
                    end = line.length
                )
            )
        }
        return spans
    }

    fun formatToken(token: MathToken): String {
        return when (token) {
            is MathToken.PlainText -> token.text
            is MathToken.Fraction -> "\\frac{${token.numerator}}{${token.denominator}}"
            is MathToken.Root -> {
                val cmd = if (token.isArabicRtl) "\\arsqrt" else "\\sqrt"
                if (token.index.isNotBlank()) "$cmd[${token.index}]{${token.radicand}}" else "$cmd{${token.radicand}}"
            }
            is MathToken.LongDivision -> "\\longdiv{${token.divisor}}{${token.dividend}}"
            is MathToken.BoxToken -> "\\box{${token.content}}"
        }
    }
}

