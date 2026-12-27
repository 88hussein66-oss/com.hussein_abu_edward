package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.util.MathExpressionEngine
import com.example.util.MathToken
import com.example.util.MathTokenSpan

private sealed class WordLineSlot {
    data class TextSlot(
        val text: String,
        val lineRelStart: Int,
        val lineRelEnd: Int
    ) : WordLineSlot()

    data class MathSlot(
        val span: MathTokenSpan
    ) : WordLineSlot()
}

private data class SelectedMathTarget(
    val lineIndex: Int,
    val start: Int,
    val end: Int,
    val label: String,
    val fractionNumerator: String? = null,
    val fractionDenominator: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordRichTextEditor(
    text: String,
    isActive: Boolean,
    textStyle: TextStyle,
    placeholder: String,
    fractionGapPt: Float = -1.5f,
    pendingFocusOffset: Int? = null,
    onClearPendingFocus: () -> Unit = {},
    onActivate: () -> Unit,
    onCursorChange: (Int) -> Unit,
    onTextSelectionChange: ((TextRange) -> Unit)? = null,
    onTextChange: (String) -> Unit,
    onAdjustFractionGap: (Float) -> Unit = {},
    onConvertFractionToFloating: (updatedWordBody: String, numerator: String, denominator: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val textColor = if (textStyle.color != Color.Unspecified) textStyle.color else Color(0xFF0F172A)
    val fontSizeSp = if (textStyle.fontSize.value > 0f) textStyle.fontSize.value.toInt() else 16
    val dynamicLineGapDp = remember(textStyle.lineHeight, textStyle.fontSize) {
        val lh = if (textStyle.lineHeight.value > 0f) textStyle.lineHeight.value else (fontSizeSp * 1.35f)
        val diff = lh - fontSizeSp.toFloat()
        (diff * 0.72f).coerceIn(0f, 36f)
    }

    // Unfocused: pure Word printed paper (no raw code, no editing boxes)
    if (!isActive) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clickable { onActivate() }
                .padding(vertical = 2.dp)
        ) {
            if (text.isBlank()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (MathExpressionEngine.containsMathMarkup(text)) {
                PrintedMathPreview(
                    expressionText = text,
                    textColor = textColor,
                    fontSizeSp = fontSizeSp,
                    showBackgroundBox = false,
                    fractionGapPt = fractionGapPt,
                    lineGapDp = dynamicLineGapDp
                )
            } else {
                Text(
                    text = text,
                    style = textStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    // Active without math markup: single seamless borderless Word text field tracking exact cursor
    if (!MathExpressionEngine.containsMathMarkup(text)) {
        var tfv by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
        if (tfv.text != text) {
            val clampedCursor = tfv.selection.start.coerceIn(0, text.length)
            tfv = TextFieldValue(text = text, selection = TextRange(clampedCursor))
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        ) {
            BasicTextField(
                value = tfv,
                onValueChange = { next ->
                    val textChanged = next.text != tfv.text
                    tfv = next
                    onCursorChange(next.selection.start)
                    onTextSelectionChange?.invoke(next.selection)
                    if (textChanged) {
                        onTextChange(next.text)
                    }
                },
                textStyle = textStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            onActivate()
                            onCursorChange(tfv.selection.start)
                            onTextSelectionChange?.invoke(tfv.selection)
                        }
                    },
                decorationBox = { innerTextField ->
                    if (tfv.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    innerTextField()
                }
            )
        }
        return
    }

    // Active WITH math markup: inline Word-like visual editing (zero raw \frac code shown!)
    val lines = remember(text) { text.split("\n") }
    var selectedMathTarget by remember { mutableStateOf<SelectedMathTarget?>(null) }

    fun replaceLineRange(lineIndex: Int, start: Int, end: Int, replacement: String) {
        val mutableLines = lines.toMutableList()
        if (lineIndex !in mutableLines.indices) return
        val oldLine = mutableLines[lineIndex]
        val safeStart = start.coerceIn(0, oldLine.length)
        val safeEnd = end.coerceIn(safeStart, oldLine.length)
        val newLine = oldLine.substring(0, safeStart) + replacement + oldLine.substring(safeEnd)
        mutableLines[lineIndex] = newLine
        onTextChange(mutableLines.joinToString("\n"))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(dynamicLineGapDp.dp)
    ) {
        var runningOffset = 0
        lines.forEachIndexed { lineIdx, line ->
            val lineStartOffset = runningOffset
            runningOffset += line.length + 1 // +1 for '\n'

            if (!MathExpressionEngine.containsMathMarkup(line)) {
                var lineTfv by remember(lineIdx) {
                    mutableStateOf(TextFieldValue(line, TextRange(line.length)))
                }
                if (lineTfv.text != line) {
                    val clamped = lineTfv.selection.start.coerceIn(0, line.length)
                    lineTfv = TextFieldValue(line, TextRange(clamped))
                }
                BasicTextField(
                    value = lineTfv,
                    onValueChange = { next ->
                        val changed = next.text != lineTfv.text
                        lineTfv = next
                        onCursorChange(lineStartOffset + next.selection.start)
                        onTextSelectionChange?.invoke(
                            TextRange(
                                lineStartOffset + next.selection.start,
                                lineStartOffset + next.selection.end
                            )
                        )
                        if (changed) {
                            replaceLineRange(lineIdx, 0, line.length, next.text)
                        }
                    },
                    textStyle = textStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged {
                            if (it.isFocused) {
                                selectedMathTarget = null
                                onActivate()
                                onCursorChange(lineStartOffset + lineTfv.selection.start)
                            }
                        },
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            if (lineTfv.text.isEmpty()) {
                                Text(
                                    text = "اكتب سطراً جديداً...",
                                    style = textStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            inner()
                        }
                    }
                )
            } else {
                val spans = remember(line) { MathExpressionEngine.parseLineWithSpans(line) }
                val slots = remember(line, spans) { buildEditableSlots(line, spans) }
                val isArabicLine = line.any { it in '\u0600'..'\u06FF' } ||
                    spans.any { it.token is MathToken.Root && it.token.isArabicRtl }
                val lineDirection = if (isArabicLine) LayoutDirection.Rtl else LayoutDirection.Ltr

                val textFocusRequesters = remember(slots.size) {
                    List(slots.size) { FocusRequester() }
                }

                CompositionLocalProvider(LocalLayoutDirection provides lineDirection) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        slots.forEachIndexed { slotIdx, slot ->
                            when (slot) {
                                is WordLineSlot.TextSlot -> {
                                    var segTfv by remember(lineIdx, slotIdx) {
                                        mutableStateOf(TextFieldValue(slot.text, TextRange(slot.text.length)))
                                    }
                                    if (segTfv.text != slot.text) {
                                        val clamped = segTfv.selection.start.coerceIn(0, slot.text.length)
                                        segTfv = TextFieldValue(slot.text, TextRange(clamped))
                                    }
                                    val isEmptyTail = slot.text.isEmpty()
                                    BasicTextField(
                                        value = segTfv,
                                        onValueChange = { next ->
                                            val changed = next.text != segTfv.text
                                            segTfv = next
                                            onCursorChange(lineStartOffset + slot.lineRelStart + next.selection.start)
                                            onTextSelectionChange?.invoke(
                                                TextRange(
                                                    lineStartOffset + slot.lineRelStart + next.selection.start,
                                                    lineStartOffset + slot.lineRelStart + next.selection.end
                                                )
                                            )
                                            if (changed) {
                                                replaceLineRange(lineIdx, slot.lineRelStart, slot.lineRelEnd, next.text)
                                            }
                                        },
                                        textStyle = textStyle,
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .focusRequester(textFocusRequesters[slotIdx])
                                            .widthIn(min = if (isEmptyTail) 12.dp else 4.dp)
                                            .onFocusChanged {
                                                if (it.isFocused) {
                                                    selectedMathTarget = null
                                                    onActivate()
                                                    onCursorChange(lineStartOffset + slot.lineRelStart + segTfv.selection.start)
                                                }
                                            },
                                        decorationBox = { inner ->
                                            Box(
                                                modifier = Modifier.padding(
                                                    horizontal = if (isEmptyTail) 2.dp else 0.dp,
                                                    vertical = 2.dp
                                                )
                                            ) {
                                                inner()
                                            }
                                        }
                                    )
                                }

                                is WordLineSlot.MathSlot -> {
                                    val nextTextRequester = (slotIdx + 1 until slots.size)
                                        .firstOrNull { slots[it] is WordLineSlot.TextSlot }
                                        ?.let { textFocusRequesters[it] }
                                    val tokenGlobalStart = lineStartOffset + slot.span.start
                                    val tokenGlobalEnd = lineStartOffset + slot.span.end
                                    val shouldAutoFocus = pendingFocusOffset != null &&
                                        pendingFocusOffset in tokenGlobalStart..tokenGlobalEnd

                                    val isTokenSelected = selectedMathTarget?.let {
                                        it.lineIndex == lineIdx && it.start == slot.span.start && it.end == slot.span.end
                                    } == true

                                    when (val tok = slot.span.token) {
                                        is MathToken.Fraction -> {
                                            EditableFractionInline(
                                                numerator = tok.numerator,
                                                denominator = tok.denominator,
                                                color = textColor,
                                                fontSizeSp = fontSizeSp,
                                                gapPt = fractionGapPt,
                                                isSelected = isTokenSelected,
                                                autoFocusNumerator = shouldAutoFocus,
                                                onClearAutoFocus = onClearPendingFocus,
                                                nextFieldFocus = nextTextRequester,
                                                onFocused = {
                                                    onActivate()
                                                    selectedMathTarget = SelectedMathTarget(
                                                        lineIndex = lineIdx,
                                                        start = slot.span.start,
                                                        end = slot.span.end,
                                                        label = "الكسر المحدد",
                                                        fractionNumerator = tok.numerator,
                                                        fractionDenominator = tok.denominator
                                                    )
                                                },
                                                onUpdate = { newNum, newDen ->
                                                    val formatted = MathExpressionEngine.formatToken(
                                                        MathToken.Fraction(newNum, newDen)
                                                    )
                                                    selectedMathTarget = selectedMathTarget?.copy(
                                                        fractionNumerator = newNum,
                                                        fractionDenominator = newDen
                                                    )
                                                    replaceLineRange(lineIdx, slot.span.start, slot.span.end, formatted)
                                                },
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                        }

                                        is MathToken.Root -> {
                                            EditableRootInline(
                                                index = tok.index,
                                                radicand = tok.radicand,
                                                isArabicRtl = tok.isArabicRtl,
                                                color = textColor,
                                                fontSizeSp = fontSizeSp,
                                                isSelected = isTokenSelected,
                                                autoFocusBody = shouldAutoFocus,
                                                onClearAutoFocus = onClearPendingFocus,
                                                nextFieldFocus = nextTextRequester,
                                                onFocused = {
                                                    onActivate()
                                                    selectedMathTarget = SelectedMathTarget(
                                                        lineIdx,
                                                        slot.span.start,
                                                        slot.span.end,
                                                        "الجذر المحدد"
                                                    )
                                                },
                                                onUpdate = { newIdx, newBody ->
                                                    val formatted = MathExpressionEngine.formatToken(
                                                        MathToken.Root(newIdx, newBody, tok.isArabicRtl)
                                                    )
                                                    replaceLineRange(lineIdx, slot.span.start, slot.span.end, formatted)
                                                },
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                        }

                                        is MathToken.LongDivision -> {
                                            EditableLongDivisionInline(
                                                divisor = tok.divisor,
                                                dividend = tok.dividend,
                                                color = textColor,
                                                fontSizeSp = fontSizeSp,
                                                isSelected = isTokenSelected,
                                                autoFocusDivisor = shouldAutoFocus,
                                                onClearAutoFocus = onClearPendingFocus,
                                                nextFieldFocus = nextTextRequester,
                                                onFocused = {
                                                    onActivate()
                                                    selectedMathTarget = SelectedMathTarget(
                                                        lineIdx,
                                                        slot.span.start,
                                                        slot.span.end,
                                                        "القسمة الطويلة"
                                                    )
                                                },
                                                onUpdate = { newDivisor, newDividend ->
                                                    val formatted = MathExpressionEngine.formatToken(
                                                        MathToken.LongDivision(newDivisor, newDividend)
                                                    )
                                                    replaceLineRange(lineIdx, slot.span.start, slot.span.end, formatted)
                                                },
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                        }

                                        is MathToken.BoxToken -> {
                                            EditableBoxInline(
                                                content = tok.content,
                                                color = textColor,
                                                fontSizeSp = fontSizeSp,
                                                isSelected = isTokenSelected,
                                                autoFocus = shouldAutoFocus,
                                                onClearAutoFocus = onClearPendingFocus,
                                                nextFieldFocus = nextTextRequester,
                                                onFocused = {
                                                    onActivate()
                                                    selectedMathTarget = SelectedMathTarget(
                                                        lineIdx,
                                                        slot.span.start,
                                                        slot.span.end,
                                                        "المربع المحدد"
                                                    )
                                                },
                                                onUpdate = { newContent ->
                                                    val formatted = MathExpressionEngine.formatToken(
                                                        MathToken.BoxToken(newContent)
                                                    )
                                                    replaceLineRange(lineIdx, slot.span.start, slot.span.end, formatted)
                                                },
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                        }

                                        is MathToken.PlainText -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean action bar when a math formula (fraction/root/division) is selected or to add a new line cleanly
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            selectedMathTarget?.let { target ->
                if (target.fractionNumerator != null && target.fractionDenominator != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    ) {
                        TextButton(
                            onClick = {
                                val mutableLines = lines.toMutableList()
                                if (target.lineIndex in mutableLines.indices) {
                                    val oldLine = mutableLines[target.lineIndex]
                                    val safeStart = target.start.coerceIn(0, oldLine.length)
                                    val safeEnd = target.end.coerceIn(safeStart, oldLine.length)
                                    mutableLines[target.lineIndex] = oldLine.substring(0, safeStart) + oldLine.substring(safeEnd)
                                    val nextBody = mutableLines.joinToString("\n")
                                    onConvertFractionToFloating(
                                        nextBody,
                                        target.fractionNumerator,
                                        target.fractionDenominator
                                    )
                                    selectedMathTarget = null
                                }
                            }
                        ) {
                            Text(
                                text = "تحويل لنقل حر",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onAdjustFractionGap(-1f) }) {
                                Text("تقارب -", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onAdjustFractionGap(1f) }) {
                                Text("تباعد +", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                ) {
                    TextButton(
                        onClick = {
                            replaceLineRange(target.lineIndex, target.start, target.end, "")
                            selectedMathTarget = null
                        }
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "حذف ${target.label}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "حذف",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { onTextChange("$text\n") }
            ) {
                Text("↵ سطر جديد", fontSize = 11.sp)
            }
        }
    }
}

private fun buildEditableSlots(line: String, spans: List<MathTokenSpan>): List<WordLineSlot> {
    val result = mutableListOf<WordLineSlot>()
    var expectedOffset = 0
    for (span in spans) {
        if (span.token is MathToken.PlainText) {
            result.add(WordLineSlot.TextSlot(span.token.text, span.start, span.end))
            expectedOffset = span.end
        } else {
            // Ensure there is always a TextSlot before every MathSlot (if previous wasn't a TextSlot)
            if (result.lastOrNull() !is WordLineSlot.TextSlot) {
                result.add(WordLineSlot.TextSlot("", expectedOffset, expectedOffset))
            }
            result.add(WordLineSlot.MathSlot(span))
            expectedOffset = span.end
        }
    }
    if (result.lastOrNull() !is WordLineSlot.TextSlot) {
        result.add(WordLineSlot.TextSlot("", line.length, line.length))
    }
    return result
}

@Composable
private fun EditableFractionInline(
    numerator: String,
    denominator: String,
    color: Color,
    fontSizeSp: Int,
    gapPt: Float,
    isSelected: Boolean,
    autoFocusNumerator: Boolean,
    onClearAutoFocus: () -> Unit,
    nextFieldFocus: FocusRequester?,
    onFocused: () -> Unit,
    onUpdate: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val numRequester = remember { FocusRequester() }
    val denRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusNumerator) {
        if (autoFocusNumerator) {
            numRequester.requestFocus()
            onClearAutoFocus()
        }
    }

    val numSize = (fontSizeSp - 2).coerceAtLeast(11).sp
    val tightLineHeight = ((fontSizeSp - 2).coerceAtLeast(11) * 0.90f).sp
    val barWidth = ((maxOf(numerator.length, denominator.length).coerceAtLeast(1)) * 11 + 14).dp

    Column(
        modifier = modifier
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 3.dp, vertical = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gapPt.coerceIn(-6f, 14f).dp)
    ) {
        // Numerator
        BasicTextField(
            value = numerator,
            onValueChange = { onUpdate(it.replace("\n", ""), denominator) },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = CairoFontFamily,
                fontSize = numSize,
                lineHeight = tightLineHeight,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { denRequester.requestFocus() }),
            modifier = Modifier
                .widthIn(min = 24.dp, max = 140.dp)
                .focusRequester(numRequester)
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .then(
                            if (numerator.isEmpty() || isSelected) {
                                Modifier.border(
                                    0.7.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(4.dp)
                                )
                            } else Modifier
                        )
                        .padding(horizontal = 3.dp, vertical = 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (numerator.isEmpty()) {
                        Text("بسط", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    inner()
                }
            }
        )

        HorizontalDivider(
            modifier = Modifier
                .width(barWidth)
                .padding(vertical = 0.dp),
            thickness = 1.4.dp,
            color = color
        )

        // Denominator
        BasicTextField(
            value = denominator,
            onValueChange = { onUpdate(numerator, it.replace("\n", "")) },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = CairoFontFamily,
                fontSize = numSize,
                lineHeight = tightLineHeight,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { nextFieldFocus?.requestFocus() }),
            modifier = Modifier
                .widthIn(min = 24.dp, max = 140.dp)
                .focusRequester(denRequester)
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .then(
                            if (denominator.isEmpty() || isSelected) {
                                Modifier.border(
                                    0.7.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(4.dp)
                                )
                            } else Modifier
                        )
                        .padding(horizontal = 3.dp, vertical = 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (denominator.isEmpty()) {
                        Text("مقام", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun EditableRootInline(
    index: String,
    radicand: String,
    isArabicRtl: Boolean,
    color: Color,
    fontSizeSp: Int,
    isSelected: Boolean,
    autoFocusBody: Boolean,
    onClearAutoFocus: () -> Unit,
    nextFieldFocus: FocusRequester?,
    onFocused: () -> Unit,
    onUpdate: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bodyRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocusBody) {
        if (autoFocusBody) {
            bodyRequester.requestFocus()
            onClearAutoFocus()
        }
    }

    val bodySize = (fontSizeSp - 1).coerceAtLeast(12).sp
    val radicalDirection = if (isArabicRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides radicalDirection) {
        Row(
            modifier = modifier
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (index.isNotBlank() || isSelected) {
                BasicTextField(
                    value = index,
                    onValueChange = { onUpdate(it.replace("\n", ""), radicand) },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = (fontSizeSp - 5).coerceAtLeast(9).sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .widthIn(min = 14.dp, max = 36.dp)
                        .padding(bottom = 12.dp, end = 2.dp)
                        .onFocusChanged { if (it.isFocused) onFocused() }
                )
            }

            Box(modifier = Modifier.padding(top = 4.dp)) {
                val hookWidth = 14.dp
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val hw = hookWidth.toPx()
                    val path = Path()
                    if (isArabicRtl) {
                        val rx = size.width - hw
                        path.moveTo(size.width - 1f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.58f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.32f, size.height * 0.90f)
                        path.lineTo(rx, 2f)
                        path.lineTo(2f, 2f)
                    } else {
                        path.moveTo(1f, size.height * 0.56f)
                        path.lineTo(hw * 0.42f, size.height * 0.56f)
                        path.lineTo(hw * 0.68f, size.height * 0.90f)
                        path.lineTo(hw, 2f)
                        path.lineTo(size.width - 2f, 2f)
                    }
                    drawPath(path = path, color = color, style = stroke)
                }

                BasicTextField(
                    value = radicand,
                    onValueChange = { onUpdate(index, it.replace("\n", "")) },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = bodySize,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { nextFieldFocus?.requestFocus() }),
                    modifier = Modifier
                        .widthIn(min = 28.dp, max = 140.dp)
                        .focusRequester(bodyRequester)
                        .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 2.dp)
                        .onFocusChanged { if (it.isFocused) onFocused() },
                    decorationBox = { inner ->
                        if (radicand.isEmpty()) {
                            Text("عدد", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }
                        inner()
                    }
                )
            }
        }
    }
}

@Composable
private fun EditableLongDivisionInline(
    divisor: String,
    dividend: String,
    color: Color,
    fontSizeSp: Int,
    isSelected: Boolean,
    autoFocusDivisor: Boolean,
    onClearAutoFocus: () -> Unit,
    nextFieldFocus: FocusRequester?,
    onFocused: () -> Unit,
    onUpdate: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val divisorRequester = remember { FocusRequester() }
    val dividendRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusDivisor) {
        if (autoFocusDivisor) {
            divisorRequester.requestFocus()
            onClearAutoFocus()
        }
    }

    val bodySize = (fontSizeSp - 1).coerceAtLeast(12).sp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = divisor,
                onValueChange = { onUpdate(it.replace("\n", ""), dividend) },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = CairoFontFamily,
                    fontSize = bodySize,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { dividendRequester.requestFocus() }),
                modifier = Modifier
                    .widthIn(min = 24.dp, max = 90.dp)
                    .focusRequester(divisorRequester)
                    .padding(end = 4.dp, top = 4.dp)
                    .onFocusChanged { if (it.isFocused) onFocused() }
            )

            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeW = 1.8.dp.toPx()
                    drawLine(
                        color = color,
                        start = Offset(0f, 1f),
                        end = Offset(0f, size.height),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = color,
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = strokeW
                    )
                }
                BasicTextField(
                    value = dividend,
                    onValueChange = { onUpdate(divisor, it.replace("\n", "")) },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = bodySize,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { nextFieldFocus?.requestFocus() }),
                    modifier = Modifier
                        .widthIn(min = 34.dp, max = 140.dp)
                        .focusRequester(dividendRequester)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .onFocusChanged { if (it.isFocused) onFocused() }
                )
            }
        }
    }
}

@Composable
private fun EditableBoxInline(
    content: String,
    color: Color,
    fontSizeSp: Int,
    isSelected: Boolean,
    autoFocus: Boolean,
    onClearAutoFocus: () -> Unit,
    nextFieldFocus: FocusRequester?,
    onFocused: () -> Unit,
    onUpdate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val boxRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            boxRequester.requestFocus()
            onClearAutoFocus()
        }
    }

    Box(
        modifier = modifier
            .widthIn(min = 28.dp, max = 100.dp)
            .height(28.dp)
            .border(
                if (isSelected) 1.6.dp else 1.2.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else color,
                RoundedCornerShape(3.dp)
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = content,
            onValueChange = { onUpdate(it.replace("\n", "")) },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = CairoFontFamily,
                fontSize = (fontSizeSp - 2).coerceAtLeast(11).sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { nextFieldFocus?.requestFocus() }),
            modifier = Modifier
                .widthIn(min = 20.dp, max = 90.dp)
                .focusRequester(boxRequester)
                .onFocusChanged { if (it.isFocused) onFocused() }
        )
    }
}
