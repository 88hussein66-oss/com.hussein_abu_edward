package com.example.canvas

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamFontOption
import org.json.JSONArray
import org.json.JSONObject

/**
 * Character-range rich formatting span for Word-like direct typing on A4 pages.
 * Ranges are half-open [start, end) into ExamPage.wordBody.
 */
data class WordSpanStyle(
    val start: Int,
    val end: Int,
    val fontSizeSp: Float? = null,
    val fontFamilyName: String? = null,
    val bold: Boolean = false,
    val underline: Boolean = false,
    val superscript: Boolean = false,
    val subscript: Boolean = false
) {
    fun isEmptyEffect(): Boolean =
        fontSizeSp == null && fontFamilyName == null && !bold && !underline && !superscript && !subscript

    fun hasSameStyleAs(other: WordSpanStyle): Boolean =
        fontSizeSp == other.fontSizeSp &&
            fontFamilyName == other.fontFamilyName &&
            bold == other.bold &&
            underline == other.underline &&
            superscript == other.superscript &&
            subscript == other.subscript
}

object ExamRichTextFormat {

    fun encodeSpans(spans: List<WordSpanStyle>): JSONArray {
        val arr = JSONArray()
        for (s in spans) {
            if (s.end <= s.start || s.isEmptyEffect()) continue
            val obj = JSONObject()
            obj.put("start", s.start)
            obj.put("end", s.end)
            if (s.fontSizeSp != null) obj.put("fontSizeSp", s.fontSizeSp.toDouble())
            if (s.fontFamilyName != null) obj.put("fontFamilyName", s.fontFamilyName)
            if (s.bold) obj.put("bold", true)
            if (s.underline) obj.put("underline", true)
            if (s.superscript) obj.put("superscript", true)
            if (s.subscript) obj.put("subscript", true)
            arr.put(obj)
        }
        return arr
    }

    fun decodeSpans(arr: JSONArray?): List<WordSpanStyle> {
        if (arr == null) return emptyList()
        val list = mutableListOf<WordSpanStyle>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val start = obj.optInt("start", 0).coerceAtLeast(0)
            val end = obj.optInt("end", 0).coerceAtLeast(0)
            if (end <= start) continue
            val sz = if (obj.has("fontSizeSp")) {
                obj.optDouble("fontSizeSp", 16.0).toFloat().coerceIn(1f, 72f)
            } else {
                null
            }
            val ff = obj.optString("fontFamilyName", "").takeIf { it.isNotBlank() }
            val span = WordSpanStyle(
                start = start,
                end = end,
                fontSizeSp = sz,
                fontFamilyName = ff,
                bold = obj.optBoolean("bold", false),
                underline = obj.optBoolean("underline", false),
                superscript = obj.optBoolean("superscript", false),
                subscript = obj.optBoolean("subscript", false)
            )
            if (!span.isEmptyEffect()) {
                list.add(span)
            }
        }
        return normalizeSpans(list)
    }

    /**
     * Adjusts existing spans when text changes from [oldText] to [newText] using minimal
     * common-prefix / common-suffix diffing.
     */
    fun adjustSpansForTextEdit(
        spans: List<WordSpanStyle>,
        oldText: String,
        newText: String
    ): List<WordSpanStyle> {
        if (spans.isEmpty() || oldText == newText) return clampSpans(spans, newText.length)

        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }

        var oldSuffix = oldText.length
        var newSuffix = newText.length
        while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
            oldSuffix--
            newSuffix--
        }

        val delta = newText.length - oldText.length
        val out = mutableListOf<WordSpanStyle>()

        for (span in spans) {
            val s = span.start
            val e = span.end
            if (e <= s) continue

            val newS = when {
                s < prefix -> s
                s >= oldSuffix -> s + delta
                else -> prefix
            }
            val newE = when {
                e <= prefix -> e
                e >= oldSuffix -> e + delta
                else -> newSuffix.coerceAtLeast(newS)
            }

            val clampedS = newS.coerceIn(0, newText.length)
            val clampedE = newE.coerceIn(0, newText.length)
            if (clampedE > clampedS) {
                out.add(span.copy(start = clampedS, end = clampedE))
            }
        }
        return normalizeSpans(out)
    }

    fun applyStyleToRange(
        spans: List<WordSpanStyle>,
        textLength: Int,
        rangeStart: Int,
        rangeEnd: Int,
        setFontSizeSp: Float? = null,
        clearFontSize: Boolean = false,
        setFontFamilyName: String? = null,
        clearFontFamily: Boolean = false,
        setBold: Boolean? = null,
        setUnderline: Boolean? = null,
        setSuperscript: Boolean? = null,
        setSubscript: Boolean? = null
    ): List<WordSpanStyle> {
        val s = rangeStart.coerceIn(0, textLength)
        val e = rangeEnd.coerceIn(0, textLength)
        if (e <= s) return clampSpans(spans, textLength)

        val splitPoints = sortedSetOf(0, s, e, textLength)
        for (sp in spans) {
            val cs = sp.start.coerceIn(0, textLength)
            val ce = sp.end.coerceIn(0, textLength)
            if (ce > cs) {
                splitPoints.add(cs)
                splitPoints.add(ce)
            }
        }

        val pts = splitPoints.toList()
        val rebuilt = mutableListOf<WordSpanStyle>()
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            if (b <= a) continue
            val existing = spans.firstOrNull { it.start <= a && it.end >= b }
                ?: WordSpanStyle(start = a, end = b)

            val updated = if (a >= s && b <= e) {
                val sup = setSuperscript ?: existing.superscript
                val sub = if (sup && setSuperscript == true) false else (setSubscript ?: existing.subscript)
                val finalSup = if (sub && setSubscript == true) false else sup
                WordSpanStyle(
                    start = a,
                    end = b,
                    fontSizeSp = when {
                        clearFontSize -> null
                        setFontSizeSp != null -> setFontSizeSp.coerceIn(1f, 72f)
                        else -> existing.fontSizeSp
                    },
                    fontFamilyName = when {
                        clearFontFamily -> null
                        setFontFamilyName != null -> setFontFamilyName
                        else -> existing.fontFamilyName
                    },
                    bold = setBold ?: existing.bold,
                    underline = setUnderline ?: existing.underline,
                    superscript = finalSup,
                    subscript = sub
                )
            } else {
                existing.copy(start = a, end = b)
            }
            if (!updated.isEmptyEffect()) {
                rebuilt.add(updated)
            }
        }
        return normalizeSpans(rebuilt)
    }

    fun hasStyleInRange(
        spans: List<WordSpanStyle>,
        start: Int,
        end: Int,
        predicate: (WordSpanStyle) -> Boolean
    ): Boolean {
        if (end <= start) return false
        return spans.any { it.end > start && it.start < end && predicate(it) }
    }

    private fun clampSpans(spans: List<WordSpanStyle>, maxLen: Int): List<WordSpanStyle> =
        normalizeSpans(
            spans.mapNotNull {
                val s = it.start.coerceIn(0, maxLen)
                val e = it.end.coerceIn(0, maxLen)
                if (e > s && !it.isEmptyEffect()) it.copy(start = s, end = e) else null
            }
        )

    fun normalizeSpans(spans: List<WordSpanStyle>): List<WordSpanStyle> {
        if (spans.isEmpty()) return emptyList()
        val sorted = spans.filter { it.end > it.start && !it.isEmptyEffect() }.sortedBy { it.start }
        if (sorted.isEmpty()) return emptyList()
        val merged = mutableListOf<WordSpanStyle>()
        for (curr in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null && prev.end == curr.start && prev.hasSameStyleAs(curr)) {
                merged[merged.lastIndex] = prev.copy(end = curr.end)
            } else {
                merged.add(curr)
            }
        }
        return merged
    }

    fun buildStyledAnnotatedString(
        text: String,
        spans: List<WordSpanStyle>,
        baseFontSizeSp: Float,
        baseBold: Boolean,
        baseUnderline: Boolean,
        scale: Float,
        baseColor: Color,
        baseFontFamily: FontFamily? = null
    ): AnnotatedString {
        val builder = AnnotatedString.Builder(text)
        val clampedBase = baseFontSizeSp.coerceIn(1f, 72f)
        if (text.isNotEmpty()) {
            builder.addStyle(
                style = SpanStyle(
                    color = baseColor,
                    fontSize = (clampedBase * scale).coerceAtLeast(1f).sp,
                    fontFamily = baseFontFamily,
                    fontWeight = if (baseBold) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (baseUnderline) TextDecoration.Underline else TextDecoration.None
                ),
                start = 0,
                end = text.length
            )
        }
        for (span in spans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.end.coerceIn(0, text.length)
            if (e <= s) continue
            val rawSz = (span.fontSizeSp ?: clampedBase).coerceIn(1f, 72f)
            val scriptFactor = if (span.superscript || span.subscript) 0.66f else 1f
            val finalSp = (rawSz * scale * scriptFactor).coerceAtLeast(1f).sp
            val shift = when {
                span.superscript -> BaselineShift(0.38f)
                span.subscript -> BaselineShift(-0.26f)
                else -> BaselineShift.None
            }
            val spanFamily = span.fontFamilyName?.let { ExamFontOption.fromKey(it).composeFamily } ?: baseFontFamily
            builder.addStyle(
                style = SpanStyle(
                    color = baseColor,
                    fontSize = finalSp,
                    fontFamily = spanFamily,
                    fontWeight = if (span.bold || baseBold) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (span.underline || baseUnderline) TextDecoration.Underline else null,
                    baselineShift = shift
                ),
                start = s,
                end = e
            )
        }
        return builder.toAnnotatedString()
    }

    private class ExactTypefaceSpan(private val tf: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = tf
        }
        override fun updateMeasureState(tp: TextPaint) {
            tp.typeface = tf
        }
    }

    fun buildSpannableForPdf(
        text: String,
        spans: List<WordSpanStyle>,
        baseFontSizePt: Float,
        baseBold: Boolean,
        baseUnderline: Boolean,
        boldTypeface: Typeface? = null,
        resolveTypefacePair: ((String?) -> Pair<Typeface, Typeface>)? = null
    ): SpannableStringBuilder {
        val ssb = SpannableStringBuilder(text)
        if (text.isEmpty()) return ssb
        if (baseUnderline) {
            ssb.setSpan(UnderlineSpan(), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        for (span in spans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.end.coerceIn(0, text.length)
            if (e <= s) continue
            val isBold = span.bold || baseBold
            if (span.fontFamilyName != null && resolveTypefacePair != null) {
                val (regTf, bldTf) = resolveTypefacePair(span.fontFamilyName)
                ssb.setSpan(ExactTypefaceSpan(if (isBold) bldTf else regTf), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (span.bold && !baseBold) {
                if (boldTypeface != null) {
                    ssb.setSpan(ExactTypefaceSpan(boldTypeface), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                } else {
                    ssb.setSpan(StyleSpan(Typeface.BOLD), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            if (span.underline && !baseUnderline) {
                ssb.setSpan(UnderlineSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (span.fontSizeSp != null) {
                ssb.setSpan(
                    AbsoluteSizeSpan(span.fontSizeSp.coerceIn(1f, 72f).toInt(), false),
                    s,
                    e,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            if (span.superscript) {
                ssb.setSpan(SuperscriptSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(RelativeSizeSpan(0.66f), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (span.subscript) {
                ssb.setSpan(SubscriptSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(RelativeSizeSpan(0.66f), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        @Suppress("UNUSED_VARIABLE")
        val _unused = baseFontSizePt
        return ssb
    }
}
