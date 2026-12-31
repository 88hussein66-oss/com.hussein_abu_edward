package com.example.canvas

import android.content.Context
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.WordRichTextEditor
import com.example.ui.theme.ExamFontOption
import com.example.util.MathExpressionEngine
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun detectActiveKeyboardIsEnglish(context: Context): Boolean? {
    return try {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return null
        val subtype = imm.currentInputMethodSubtype ?: return null
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            subtype.languageTag.orEmpty().lowercase()
        } else {
            ""
        }
        val legacyLocale = @Suppress("DEPRECATION") subtype.locale.orEmpty().lowercase()
        val lang = tag.ifBlank { legacyLocale }
        when {
            lang.startsWith("ar") -> false
            lang.startsWith("en") -> true
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Direct Word-like editable paper body inside an A4 sheet.
 * - Integrates seamlessly with Google Keyboard (Gboard) mic dictation + Gemini refinement.
 * - Detects when typed content reaches the bottom margin via authoritative TextMeasurer
 *   (plus BasicTextField onTextLayout fallback) and automatically overflows onto a new page
 *   created directly below the current sheet.
 */
@Composable
fun WordPageDirectBody(
    page: ExamPage,
    headerFooter: ExamHeaderFooter,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    isFocused: Boolean,
    activeSelection: TextRange?,
    focusRequestToken: Int,
    pendingMathFocusOffset: Int?,
    onClearPendingMathFocus: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onBodyTextChange: (newText: String, newSelection: TextRange) -> Unit,
    onBodyTextChangeWithLang: ((newText: String, newSelection: TextRange, keyboardIsEnglish: Boolean?) -> Unit)? = null,
    onAdjustFractionGap: (deltaPt: Float) -> Unit = {},
    onConvertFractionToFloating: (updatedWordBody: String, numerator: String, denominator: String) -> Unit = { _, _, _ -> },
    onPageOverflow: (keepText: String, overflowText: String, cursorInOverflow: Int) -> Unit,
    onDeleteEmptyPageAndFocusPrev: () -> Unit = {},
    nextPageText: String = "",
    nextPageHasItems: Boolean = false,
    onPullFromNextPage: (pulledRawLenFromNext: Int, newCurrentText: String, remainingNextText: String) -> Unit = { _, _, _ -> },
    onMergeWithPrevPageAtStart: () -> Unit = {}
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textMeasurer = rememberTextMeasurer()
    val paperWidthDp = with(density) { paperWidthPx.toDp() }
    val scale = (paperWidthDp.value / OfficialHeaderMetrics.A4_W).coerceIn(0.35f, 3.0f)
    val pageFontFamily = remember(page.fontFamilyName) {
        ExamFontOption.fromKey(page.fontFamilyName).composeFamily
    }

    val margins = ExamPageMargins.resolve(
        page = page,
        headerFooter = headerFooter,
        isFirstPage = isFirstPage,
        isLastPage = isLastPage
    )
    val topPt = margins.topPt
    val sidePt = margins.sidePt

    val topDp = (topPt * scale).dp
    val bottomPadDp = (margins.bottomMarginFromEdgePt * scale).coerceAtLeast(2f).dp
    val sideDp = (sidePt * scale).dp

    val fallbackBodyWidthPx = with(density) {
        (paperWidthPx - sideDp.toPx() * 2f).roundToInt().coerceAtLeast(48)
    }
    val fallbackBodyHeightPx = with(density) {
        (paperHeightPx - topDp.toPx() - bottomPadDp.toPx()).coerceAtLeast(36f)
    }
    var measuredBodyWidthPx by remember(page.id) { mutableStateOf(0) }
    var measuredBodyHeightPx by remember(page.id) { mutableFloatStateOf(0f) }
    val bodyWidthPx = if (measuredBodyWidthPx > 24) measuredBodyWidthPx else fallbackBodyWidthPx
    val availableBodyHeightPx = if (measuredBodyHeightPx > 36f) measuredBodyHeightPx else fallbackBodyHeightPx

    val scaledFontSp = (page.wordFontSizeSp.coerceIn(1f, 72f) * scale).coerceAtLeast(1f)
    val scaledLineHeightSp = (scaledFontSp * page.wordLineSpacing.coerceIn(0.85f, 3.0f))
        .coerceAtLeast(scaledFontSp * 0.85f)
    val scaledLetterSpacing = (page.wordLetterSpacingSp * scale).sp

    val hasArabic = if (page.wordBody.isBlank()) {
        !headerFooter.isEnglishTemplate
    } else {
        ExamCanvasDefaults.hasArabic(page.wordBody)
    }
    val textDir = if (hasArabic) TextDirection.Rtl else TextDirection.Ltr
    val layoutDir = if (hasArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val baseTextStyle = TextStyle(
        fontFamily = pageFontFamily,
        fontSize = scaledFontSp.sp,
        lineHeight = scaledLineHeightSp.sp,
        letterSpacing = scaledLetterSpacing,
        fontWeight = if (page.wordBold) FontWeight.Bold else FontWeight.Normal,
        textDecoration = if (page.wordUnderline) TextDecoration.Underline else TextDecoration.None,
        color = Color(0xFF0F172A),
        textDirection = textDir,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequestToken, isFocused) {
        if (focusRequestToken > 0 && isFocused) {
            repeat(5) { attempt ->
                try {
                    withFrameNanos { }
                    focusRequester.requestFocus()
                    keyboardController?.show()
                    return@LaunchedEffect
                } catch (_: Exception) {
                    if (attempt < 4) delay(60L)
                }
            }
        }
    }

    var lastOverflowDispatchedFor by remember(page.id) { mutableStateOf<String?>(null) }
    if (lastOverflowDispatchedFor != null && lastOverflowDispatchedFor != page.wordBody) {
        lastOverflowDispatchedFor = null
    }
    var lastPullDispatchedKey by remember(page.id) { mutableStateOf<String?>(null) }

    val thresholdPx = (availableBodyHeightPx + 1f).coerceAtLeast(18f)
    // Reserve footer space if pulling everything would remove the next page and move the footer back here
    val footerReservedBottomPt = ExamPageMargins.defaultBottomMarginPt(headerFooter, isLastPage = true)
    val footerThresholdPx = with(density) {
        (paperHeightPx - topDp.toPx() - (footerReservedBottomPt * scale).dp.toPx() + 1f)
            .coerceAtLeast(18f)
    }

    fun tryDispatchPlainOverflow(layout: TextLayoutResult, body: String, cursorPosInput: Int): Boolean {
        if (body.length < 2 || layout.lineCount <= 1) return false
        if (lastOverflowDispatchedFor == body) return false

        val lastLineBottom = layout.getLineBottom(layout.lineCount - 1)
        if (lastLineBottom <= thresholdPx) return false

        var lastFittingLine = 0
        for (line in 0 until layout.lineCount) {
            if (layout.getLineBottom(line) <= thresholdPx) {
                lastFittingLine = line
            } else {
                break
            }
        }
        // Always push at least the overflowing last line onto the next page
        if (lastFittingLine >= layout.lineCount - 1) {
            lastFittingLine = (layout.lineCount - 2).coerceAtLeast(0)
        }

        val lineEndVisible = layout.getLineEnd(lastFittingLine, visibleEnd = true)
        val lineEndFull = layout.getLineEnd(lastFittingLine, visibleEnd = false)
        val rawSplit = when {
            lineEndVisible in 1 until body.length -> lineEndVisible
            lineEndFull in 1 until body.length -> lineEndFull
            else -> (body.length - 1).coerceAtLeast(1)
        }
        val lineStart = layout.getLineStart(lastFittingLine)
        val cutsMidWord = rawSplit in 1 until body.length &&
            !body[rawSplit].isWhitespace() &&
            !body[rawSplit - 1].isWhitespace()
        val splitOffset = if (cutsMidWord) {
            val lastBreak = body.lastIndexOfAny(charArrayOf(' ', '\n'), startIndex = rawSplit - 1)
            if (lastBreak in (lineStart + 1) until rawSplit) lastBreak else rawSplit
        } else {
            rawSplit
        }

        val rawKeep = body.substring(0, splitOffset).trimEnd('\n', ' ')
        val keepText = if (rawKeep.isNotEmpty()) rawKeep else body.substring(0, rawSplit)
        if (keepText.isEmpty() || keepText.length >= body.length) return false

        val overflowRaw = body.substring(keepText.length)
        val leadingTrim = overflowRaw.indexOfFirst { it != '\n' && it != ' ' }
            .let { if (it < 0) overflowRaw.length else it }
        val overflowText = overflowRaw.substring(leadingTrim)
        val cursorPos = cursorPosInput.coerceIn(0, body.length)
        val cursorInOverflow = when {
            cursorPos >= keepText.length && overflowText.isEmpty() -> 0
            cursorPos >= keepText.length -> (cursorPos - keepText.length - leadingTrim).coerceIn(0, overflowText.length)
            else -> -1
        }
        lastOverflowDispatchedFor = body
        onPageOverflow(keepText, overflowText, cursorInOverflow)
        return true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = sideDp,
                end = sideDp,
                top = topDp,
                bottom = bottomPadDp
            )
            .clipToBounds()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { measured ->
                        if (measured.width > 0) {
                            measuredBodyWidthPx = measured.width
                        }
                        if (measured.height > 0) {
                            measuredBodyHeightPx = measured.height.toFloat()
                        }
                    }
            ) {
                if (MathExpressionEngine.containsMathMarkup(page.wordBody)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clipToBounds()
                    ) {
                        var mathMeasuredHeightPx by remember(page.id) { mutableFloatStateOf(0f) }
                        LaunchedEffect(mathMeasuredHeightPx, page.wordBody, thresholdPx) {
                            val body = page.wordBody
                            if (body.length >= 2 &&
                                mathMeasuredHeightPx > thresholdPx &&
                                lastOverflowDispatchedFor != body
                            ) {
                                val trailingNewlineSplit = if (body.endsWith('\n')) body.length - 1 else -1
                                val splitIdx = when {
                                    trailingNewlineSplit > 0 -> trailingNewlineSplit
                                    else -> body.lastIndexOf('\n').takeIf { it in 1 until body.length }
                                        ?: body.lastIndexOf(' ').takeIf { it in 1 until body.length }
                                        ?: (body.length - 1).coerceAtLeast(1)
                                }
                                if (splitIdx > 0 && splitIdx < body.length) {
                                    val keep = body.substring(0, splitIdx).trimEnd('\n', ' ')
                                        .ifEmpty { body.substring(0, splitIdx) }
                                    val overflowRaw = body.substring(keep.length)
                                    val leadingTrim = overflowRaw.indexOfFirst { it != '\n' && it != ' ' }
                                        .let { if (it < 0) overflowRaw.length else it }
                                    val overflow = overflowRaw.substring(leadingTrim)
                                    if (keep.isNotEmpty() && keep.length < body.length) {
                                        lastOverflowDispatchedFor = body
                                        onPageOverflow(keep, overflow, if (overflow.isEmpty()) 0 else overflow.length)
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(unbounded = true, align = Alignment.Top)
                                .onSizeChanged { measured ->
                                    mathMeasuredHeightPx = measured.height.toFloat()
                                }
                        ) {
                            WordRichTextEditor(
                                text = page.wordBody,
                                isActive = isFocused,
                                textStyle = baseTextStyle,
                                placeholder = "اكتب الأسئلة مباشرة هنا كما في Word — أو أدرج كسراً أو جذراً في السطر",
                                fractionGapPt = page.wordFractionGapPt,
                                pendingFocusOffset = pendingMathFocusOffset,
                                onClearPendingFocus = onClearPendingMathFocus,
                                onActivate = { onFocusChange(true) },
                                onCursorChange = { cursor ->
                                    onSelectionChange(TextRange(cursor.coerceIn(0, page.wordBody.length)))
                                },
                                onTextSelectionChange = { sel ->
                                    onSelectionChange(sel)
                                },
                                onTextChange = { updated ->
                                    val kbIsEn = detectActiveKeyboardIsEnglish(context)
                                    if (onBodyTextChangeWithLang != null) {
                                        onBodyTextChangeWithLang(updated, TextRange(updated.length), kbIsEn)
                                    } else {
                                        onBodyTextChange(updated, TextRange(updated.length))
                                    }
                                },
                                onAdjustFractionGap = onAdjustFractionGap,
                                onConvertFractionToFloating = onConvertFractionToFloating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("word_direct_body_math")
                            )
                        }
                    }
                } else {
                    var tfv by remember(page.id) {
                        val initSel = activeSelection?.let {
                            TextRange(
                                it.start.coerceIn(0, page.wordBody.length),
                                it.end.coerceIn(0, page.wordBody.length)
                            )
                        } ?: TextRange(page.wordBody.length)
                        mutableStateOf(TextFieldValue(text = page.wordBody, selection = initSel))
                    }
                    if (tfv.text != page.wordBody) {
                        val syncedSel = activeSelection?.let {
                            TextRange(
                                it.start.coerceIn(0, page.wordBody.length),
                                it.end.coerceIn(0, page.wordBody.length)
                            )
                        } ?: TextRange(
                            tfv.selection.start.coerceIn(0, page.wordBody.length),
                            tfv.selection.end.coerceIn(0, page.wordBody.length)
                        )
                        tfv = TextFieldValue(
                            text = page.wordBody,
                            selection = syncedSel
                        )
                    }

                    // Primary authoritative overflow detection: independent of BasicTextField internal scrolling!
                    LaunchedEffect(
                        page.wordBody,
                        page.wordSpans,
                        page.wordFontSizeSp,
                        page.wordBold,
                        page.wordUnderline,
                        page.wordLineSpacing,
                        page.wordLetterSpacingSp,
                        page.fontFamilyName,
                        bodyWidthPx,
                        thresholdPx,
                        scale
                    ) {
                        val body = page.wordBody
                        if (body.length < 2 || bodyWidthPx <= 24) return@LaunchedEffect
                        if (lastOverflowDispatchedFor == body) return@LaunchedEffect

                        val styled = ExamRichTextFormat.buildStyledAnnotatedString(
                            text = body,
                            spans = page.wordSpans,
                            baseFontSizeSp = page.wordFontSizeSp,
                            baseBold = page.wordBold,
                            baseUnderline = page.wordUnderline,
                            scale = scale,
                            baseColor = Color(0xFF0F172A),
                            baseFontFamily = pageFontFamily
                        )
                        val measured = textMeasurer.measure(
                            text = styled,
                            style = baseTextStyle,
                            softWrap = true,
                            constraints = Constraints(maxWidth = bodyWidthPx)
                        )
                        val cursorPos = activeSelection?.start ?: tfv.selection.start
                        tryDispatchPlainOverflow(measured, body, cursorPos)
                    }

                    // Linked bidirectional reflow: pull fitting lines UP from the next page whenever
                    // Page N has free space (after import, AI insert, font shrink, margin edit, or delete).
                    LaunchedEffect(
                        page.wordBody,
                        page.wordSpans,
                        nextPageText,
                        nextPageHasItems,
                        page.wordFontSizeSp,
                        page.wordBold,
                        page.wordUnderline,
                        page.wordLineSpacing,
                        page.wordLetterSpacingSp,
                        page.fontFamilyName,
                        bodyWidthPx,
                        thresholdPx,
                        footerThresholdPx,
                        scale,
                        isLastPage
                    ) {
                        if (isLastPage || nextPageText.isBlank()) return@LaunchedEffect
                        if (bodyWidthPx <= 24) return@LaunchedEffect
                        if (MathExpressionEngine.containsMathMarkup(page.wordBody) ||
                            MathExpressionEngine.containsMathMarkup(nextPageText)
                        ) return@LaunchedEffect

                        val currBody = page.wordBody
                        val pullKey = "${currBody.length}:${currBody.hashCode()}:${nextPageText.length}:${nextPageText.hashCode()}:${thresholdPx.roundToInt()}:${bodyWidthPx}"
                        if (lastPullDispatchedKey == pullKey) return@LaunchedEffect
                        if (lastOverflowDispatchedFor == currBody) return@LaunchedEffect

                        // Short settle delay so rapid typing/deleting stays silky smooth
                        delay(60L)

                        // Verify current page is NOT already overflowing
                        if (currBody.length >= 2) {
                            val currStyled = ExamRichTextFormat.buildStyledAnnotatedString(
                                text = currBody,
                                spans = page.wordSpans,
                                baseFontSizeSp = page.wordFontSizeSp,
                                baseBold = page.wordBold,
                                baseUnderline = page.wordUnderline,
                                scale = scale,
                                baseColor = Color(0xFF0F172A),
                                baseFontFamily = pageFontFamily
                            )
                            val currMeasured = textMeasurer.measure(
                                text = currStyled,
                                style = baseTextStyle,
                                softWrap = true,
                                constraints = Constraints(maxWidth = bodyWidthPx)
                            )
                            if (currMeasured.getLineBottom(currMeasured.lineCount - 1) > thresholdPx) {
                                return@LaunchedEffect
                            }
                        }

                        val sep = if (currBody.isBlank()) "" else "\n"
                        val currTrimmed = currBody.trimEnd('\n')
                        val combinedPrefixLen = currTrimmed.length + sep.length
                        val combined = if (currTrimmed.isEmpty()) nextPageText else "$currTrimmed$sep$nextPageText"

                        val combinedMeasured = textMeasurer.measure(
                            text = combined,
                            style = baseTextStyle,
                            softWrap = true,
                            constraints = Constraints(maxWidth = bodyWidthPx)
                        )

                        // Case 1: ALL of nextPageText might fit here — check footer-safe height if it removes the last page
                        val wouldRemoveNextPage = !nextPageHasItems
                        val allLinesBottom = combinedMeasured.getLineBottom(combinedMeasured.lineCount - 1)
                        val canPullAllWithFooterSafety = allLinesBottom <= if (wouldRemoveNextPage) footerThresholdPx else thresholdPx
                        if (canPullAllWithFooterSafety) {
                            lastPullDispatchedKey = pullKey
                            onPullFromNextPage(nextPageText.length, combined, "")
                            return@LaunchedEffect
                        }

                        // Case 2: Only part of nextPageText fits on this page
                        if (allLinesBottom <= thresholdPx) {
                            // Fits without footer, but NOT with footer — avoid ping-ponging if next page has no items
                            return@LaunchedEffect
                        }

                        var lastFitLine = -1
                        for (line in 0 until combinedMeasured.lineCount) {
                            if (combinedMeasured.getLineBottom(line) <= thresholdPx) {
                                lastFitLine = line
                            } else {
                                break
                            }
                        }
                        if (lastFitLine < 0) return@LaunchedEffect

                        val lineEndVis = combinedMeasured.getLineEnd(lastFitLine, visibleEnd = true)
                        val lineEndFull = combinedMeasured.getLineEnd(lastFitLine, visibleEnd = false)
                        val rawSplit = when {
                            lineEndVis in 1 until combined.length -> lineEndVis
                            lineEndFull in 1 until combined.length -> lineEndFull
                            else -> combined.length
                        }
                        if (rawSplit <= combinedPrefixLen) return@LaunchedEffect

                        val lineStart = combinedMeasured.getLineStart(lastFitLine)
                        val cutsMidWord = rawSplit in 1 until combined.length &&
                            !combined[rawSplit].isWhitespace() &&
                            !combined[rawSplit - 1].isWhitespace()
                        val splitOffset = if (cutsMidWord) {
                            val lastBreak = combined.lastIndexOfAny(charArrayOf(' ', '\n'), startIndex = rawSplit - 1)
                            if (lastBreak in (combinedPrefixLen + 1) until rawSplit) lastBreak else {
                                if (lastBreak in (lineStart + 1) until rawSplit) return@LaunchedEffect else rawSplit
                            }
                        } else {
                            rawSplit
                        }
                        if (splitOffset <= combinedPrefixLen) return@LaunchedEffect

                        val newCurrCandidate = combined.substring(0, splitOffset).trimEnd('\n', ' ')
                        val pulledRawEndInNext = (splitOffset - combinedPrefixLen).coerceIn(0, nextPageText.length)
                        val overflowRaw = combined.substring(splitOffset)
                        val leadTrim = overflowRaw.indexOfFirst { it != '\n' && it != ' ' }
                            .let { if (it < 0) overflowRaw.length else it }
                        val remainingNext = overflowRaw.substring(leadTrim)

                        if (newCurrCandidate.length <= currTrimmed.length || pulledRawEndInNext <= 0) return@LaunchedEffect
                        if (remainingNext == nextPageText) return@LaunchedEffect

                        // Final fit check to mathematically prevent overflow ping-pong back to Page 2
                        val verifyThreshold = if (remainingNext.isEmpty() && !nextPageHasItems) footerThresholdPx else thresholdPx
                        val verifyMeasured = textMeasurer.measure(
                            text = newCurrCandidate,
                            style = baseTextStyle,
                            softWrap = true,
                            constraints = Constraints(maxWidth = bodyWidthPx)
                        )
                        if (verifyMeasured.getLineBottom(verifyMeasured.lineCount - 1) > verifyThreshold) {
                            return@LaunchedEffect
                        }

                        lastPullDispatchedKey = pullKey
                        onPullFromNextPage(
                            (pulledRawEndInNext + leadTrim).coerceAtMost(nextPageText.length),
                            newCurrCandidate,
                            remainingNext
                        )
                    }

                    // Secondary safety net: live BasicTextField onTextLayout in case IME/shaping differs slightly
                    var lastTextLayout by remember(page.id) { mutableStateOf<TextLayoutResult?>(null) }
                    LaunchedEffect(lastTextLayout, page.wordBody, thresholdPx) {
                        val layout = lastTextLayout ?: return@LaunchedEffect
                        val body = page.wordBody
                        if (layout.layoutInput.text.text != body) return@LaunchedEffect
                        val cursorPos = activeSelection?.start ?: tfv.selection.start
                        tryDispatchPlainOverflow(layout, body, cursorPos)
                    }

                    val richTransformation = remember(
                        page.id,
                        page.wordBody,
                        page.wordSpans,
                        page.wordFontSizeSp,
                        page.wordBold,
                        page.wordUnderline,
                        page.wordLineSpacing,
                        page.wordLetterSpacingSp,
                        scale
                    ) {
                        VisualTransformation { annotated ->
                            val styled = ExamRichTextFormat.buildStyledAnnotatedString(
                                text = annotated.text,
                                spans = page.wordSpans,
                                baseFontSizeSp = page.wordFontSizeSp,
                                baseBold = page.wordBold,
                                baseUnderline = page.wordUnderline,
                                scale = scale,
                                baseColor = Color(0xFF0F172A),
                                baseFontFamily = pageFontFamily
                            )
                            TransformedText(styled, OffsetMapping.Identity)
                        }
                    }

                    BasicTextField(
                        value = tfv,
                        onValueChange = { next ->
                            val changed = next.text != tfv.text
                            tfv = next
                            onSelectionChange(next.selection)
                            if (changed) {
                                val kbIsEn = detectActiveKeyboardIsEnglish(context)
                                if (onBodyTextChangeWithLang != null) {
                                    onBodyTextChangeWithLang(next.text, next.selection, kbIsEn)
                                } else {
                                    onBodyTextChange(next.text, next.selection)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        textStyle = baseTextStyle,
                        visualTransformation = richTransformation,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        onTextLayout = { layout ->
                            lastTextLayout = layout
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { keyEvent ->
                                if (!isFirstPage &&
                                    keyEvent.type == KeyEventType.KeyDown &&
                                    keyEvent.key == Key.Backspace
                                ) {
                                    if (tfv.text.isEmpty()) {
                                        onDeleteEmptyPageAndFocusPrev()
                                        true
                                    } else if (tfv.selection.collapsed && tfv.selection.start == 0) {
                                        onMergeWithPrevPageAtStart()
                                        true
                                    } else {
                                        false
                                    }
                                } else {
                                    false
                                }
                            }
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    onFocusChange(true)
                                    onSelectionChange(tfv.selection)
                                } else {
                                    onFocusChange(false)
                                }
                            }
                            .testTag("word_direct_body_input"),
                        decorationBox = { inner ->
                            if (tfv.text.isEmpty()) {
                                Text(
                                    text = if (isFirstPage) {
                                        "اكتب أو استخدم الإملاء الصوتي مباشرة هنا — عند امتلاء الصفحة تُفتح التالية أسفلها تلقائياً"
                                    } else {
                                        "تكملة الصفحة ${if (isLastPage) "الأخيرة" else ""} — اكتب مباشرة هنا..."
                                    },
                                    fontFamily = pageFontFamily,
                                    fontSize = (12.5f * scale).coerceAtLeast(8f).sp,
                                    lineHeight = (18f * scale).coerceAtLeast(11f).sp,
                                    color = Color(0xFF94A3B8),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            inner()
                        }
                    )
                }
            }
        }
    }
}
