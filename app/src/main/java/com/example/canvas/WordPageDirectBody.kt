package com.example.canvas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.WordRichTextEditor
import com.example.ui.theme.CairoFontFamily
import com.example.util.MathExpressionEngine

/**
 * Direct Word-like editable paper body inside an A4 sheet.
 * Works cleanly inside a vertically stacked multi-page Word-style document scroll
 * without conflicting nested scroll containers.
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
    focusRequestToken: Int,
    pendingMathFocusOffset: Int?,
    onClearPendingMathFocus: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onBodyTextChange: (newText: String, newSelection: TextRange) -> Unit
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val density = LocalDensity.current
    val paperWidthDp = with(density) { paperWidthPx.toDp() }
    val scale = (paperWidthDp.value / OfficialHeaderMetrics.A4_W).coerceIn(0.35f, 3.0f)

    val topPt = if (isFirstPage && headerFooter.showHeader) {
        OfficialHeaderMetrics.HEADER_DIVIDER_Y + 10f
    } else {
        OfficialHeaderMetrics.BORDER_INSET + 18f
    }
    val bottomPt = if (isLastPage && headerFooter.showFooter) {
        OfficialHeaderMetrics.FOOTER_DIVIDER_Y - 8f
    } else {
        OfficialHeaderMetrics.A4_H - OfficialHeaderMetrics.BORDER_INSET - 18f
    }
    val sidePt = OfficialHeaderMetrics.BORDER_INSET + 18f

    val topDp = (topPt * scale).dp
    val bottomPadDp = ((OfficialHeaderMetrics.A4_H - bottomPt) * scale).coerceAtLeast(8f).dp
    val sideDp = (sidePt * scale).dp

    val scaledFontSp = (page.wordFontSizeSp.coerceIn(1f, 72f) * scale).coerceAtLeast(1f)
    val scaledLineHeightSp = (scaledFontSp * page.wordLineSpacing.coerceIn(0.85f, 3.0f))
        .coerceAtLeast(scaledFontSp + 1f)
    val scaledLetterSpacing = (page.wordLetterSpacingSp * scale).sp

    val hasArabic = page.wordBody.isBlank() || ExamCanvasDefaults.hasArabic(page.wordBody)
    val textDir = if (hasArabic) TextDirection.Rtl else TextDirection.Ltr
    val layoutDir = if (hasArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val baseTextStyle = TextStyle(
        fontFamily = CairoFontFamily,
        fontSize = scaledFontSp.sp,
        lineHeight = scaledLineHeightSp.sp,
        letterSpacing = scaledLetterSpacing,
        fontWeight = if (page.wordBold) FontWeight.Bold else FontWeight.Normal,
        textDecoration = if (page.wordUnderline) TextDecoration.Underline else TextDecoration.None,
        color = Color(0xFF0F172A),
        textDirection = textDir
    )

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequestToken) {
        if (focusRequestToken > 0 && isFocused) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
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
            Column(modifier = Modifier.fillMaxSize()) {
                if (MathExpressionEngine.containsMathMarkup(page.wordBody)) {
                    WordRichTextEditor(
                        text = page.wordBody,
                        isActive = isFocused,
                        textStyle = baseTextStyle,
                        placeholder = "اكتب الأسئلة مباشرة هنا كما في Word — أو أدرج كسراً أو جذراً في السطر",
                        pendingFocusOffset = pendingMathFocusOffset,
                        onClearPendingFocus = onClearPendingMathFocus,
                        onActivate = { onFocusChange(true) },
                        onCursorChange = { cursor ->
                            onSelectionChange(TextRange(cursor.coerceIn(0, page.wordBody.length)))
                        },
                        onTextChange = { updated ->
                            onBodyTextChange(updated, TextRange(updated.length))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("word_direct_body_math")
                    )
                } else {
                    var tfv by remember(page.id) {
                        mutableStateOf(
                            TextFieldValue(
                                text = page.wordBody,
                                selection = TextRange(page.wordBody.length)
                            )
                        )
                    }
                    if (tfv.text != page.wordBody) {
                        val clamped = tfv.selection.start.coerceIn(0, page.wordBody.length)
                        val clampedEnd = tfv.selection.end.coerceIn(0, page.wordBody.length)
                        tfv = TextFieldValue(
                            text = page.wordBody,
                            selection = TextRange(clamped, clampedEnd)
                        )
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
                                baseColor = Color(0xFF0F172A)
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
                                onBodyTextChange(next.text, next.selection)
                            }
                        },
                        textStyle = baseTextStyle,
                        visualTransformation = richTransformation,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .focusRequester(focusRequester)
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
                                        "اكتب مباشرة هنا كما في Word — واضغط على الأدوات لإدراج كسر، جذر، جدول، علامة مائية، إطار، أو شكل هندسي..."
                                    } else {
                                        "تكملة الصفحة ${if (isLastPage) "الأخيرة" else ""} — اكتب مباشرة هنا..."
                                    },
                                    fontFamily = CairoFontFamily,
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
