package com.example.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.util.ArabicAndMathSymbols
import kotlin.math.roundToInt

@Composable
fun TextEditorDialog(
    initialText: String,
    isNew: Boolean,
    englishDigits: Boolean = false,
    initialSizeSp: Float = 16f,
    initialBold: Boolean = false,
    initialUnderlined: Boolean = false,
    initialLineSpacing: Float = 1.25f,
    initialLetterSpacing: Float = 0f,
    initialRotationDeg: Float = 0f,
    onSave: (String) -> Unit,
    onSaveStyled: ((text: String, sizeSp: Float, bold: Boolean, underlined: Boolean, lineSpacing: Float, letterSpacing: Float, rotationDeg: Float) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    var sizeSp by remember(initialSizeSp) { mutableFloatStateOf(initialSizeSp.coerceIn(1f, 72f)) }
    var bold by remember(initialBold) { mutableStateOf(initialBold) }
    var underlined by remember(initialUnderlined) { mutableStateOf(initialUnderlined) }
    var lineSpacing by remember(initialLineSpacing) { mutableFloatStateOf(initialLineSpacing.coerceIn(0.85f, 2.8f)) }
    var letterSpacing by remember(initialLetterSpacing) { mutableFloatStateOf(initialLetterSpacing.coerceIn(-1.5f, 6f)) }
    var rotationDeg by remember(initialRotationDeg) { mutableFloatStateOf(initialRotationDeg) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val symbolTabs = remember {
        listOf(
            "الحركات والتشكيل" to ArabicAndMathSymbols.diacritics,
            "الفواصل والترقيم" to ArabicAndMathSymbols.punctuation,
            "رموز الرياضيات" to (ArabicAndMathSymbols.mathBasic + ArabicAndMathSymbols.mathSetsAndGeometry)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isNew) "إضافة نص" else "تعديل النص", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { next ->
                        val norm = VoiceExamCommandParser.normalizeDirectKeyboardInput(
                            oldText = text,
                            newText = next,
                            newCursorPos = next.length,
                            englishDigits = englishDigits
                        )
                        text = norm.text
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_editor_input"),
                    minLines = 3,
                    maxLines = 7,
                    label = { Text("اكتب النص أو استخدم الإملاء الصوتي هنا") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = CairoFontFamily,
                        textDirection = if (ExamCanvasDefaults.hasArabic(text)) TextDirection.Rtl else TextDirection.Ltr
                    )
                )

                if (onSaveStyled != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = bold,
                            onClick = { bold = !bold },
                            label = { Text("غامق B", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = underlined,
                            onClick = { underlined = !underlined },
                            label = { Text("تسطير U", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                val nextIdx = (listOf(12f, 14f, 16f, 18f, 22f, 28f, 36f)
                                    .indexOfFirst { it > sizeSp }
                                    .takeIf { it >= 0 } ?: 0)
                                sizeSp = listOf(12f, 14f, 16f, 18f, 22f, 28f, 36f)[nextIdx]
                            },
                            label = { Text("الحجم: ${sizeSp.roundToInt()}", fontSize = 11.5.sp) }
                        )
                    }
                    Text("حجم الخط (1 إلى 72): ${sizeSp.roundToInt()}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Slider(value = sizeSp, onValueChange = { sizeSp = it }, valueRange = 1f..72f)
                    Text("تباعد الأسطر: ${"%.2f".format(lineSpacing)}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Slider(value = lineSpacing, onValueChange = { lineSpacing = it }, valueRange = 0.85f..2.6f)
                    Text("تقارب/تباعد الحروف: ${"%.1f".format(letterSpacing)}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Slider(value = letterSpacing, onValueChange = { letterSpacing = it }, valueRange = -1.5f..6.0f)
                    Text("تدوير النص: ${rotationDeg.roundToInt()}°", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Slider(value = rotationDeg, onValueChange = { rotationDeg = it }, valueRange = 0f..360f)
                }

                // Category tabs for full Arabic diacritics, punctuation, and math symbols
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    symbolTabs.forEachIndexed { index, (tabTitle, _) ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(tabTitle, fontSize = 11.5.sp, maxLines = 1) }
                        )
                    }
                }

                val currentItems = symbolTabs[selectedTab].second
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentItems.forEach { sym ->
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .widthIn(min = 52.dp)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { text += sym.char }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (sym.isDiacritic) "ب${sym.char}" else sym.char,
                                fontFamily = CairoFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = sym.labelAr.substringBefore(" ("),
                                fontFamily = CairoFontFamily,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onSaveStyled != null) {
                        onSaveStyled(text, sizeSp.roundToInt().toFloat().coerceIn(1f, 72f), bold, underlined, lineSpacing, letterSpacing, rotationDeg)
                    } else {
                        onSave(text)
                    }
                },
                modifier = Modifier.testTag("text_editor_save")
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun FractionEditorDialog(
    initialNumerator: String,
    initialDenominator: String,
    initialGapPt: Float = -1.5f,
    isEditingExisting: Boolean = false,
    onInsert: (numerator: String, denominator: String, gapPt: Float, asFloating: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var num by remember(initialNumerator) { mutableStateOf(initialNumerator) }
    var den by remember(initialDenominator) { mutableStateOf(initialDenominator) }
    var gapPt by remember(initialGapPt) { mutableFloatStateOf(initialGapPt.coerceIn(-6f, 14f)) }
    var asFloating by remember(isEditingExisting) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEditingExisting) "تعديل الكسر" else "إدراج كسر",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live visual fraction preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                        .border(0.8.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = 24.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    val barW = ((maxOf(num.length, den.length, 1)) * 14 + 16).dp
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gapPt.dp)
                    ) {
                        Text(num.ifBlank { " " }, style = previewStyle)
                        HorizontalDivider(modifier = Modifier.width(barW), thickness = 1.8.dp, color = Color(0xFF0F172A))
                        Text(den.ifBlank { " " }, style = previewStyle)
                    }
                }

                OutlinedTextField(
                    value = num,
                    onValueChange = { num = it },
                    label = { Text("البسط (الأعلى)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = den,
                    onValueChange = { den = it },
                    label = { Text("المقام (الأسفل)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "تقارب البسط والمقام: ${"%.1f".format(gapPt)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-4f to "ملتصق", -1.5f to "متقارب", 1.5f to "عادي", 5f to "واسع").forEach { (preset, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(gapPt - preset) < 0.8f,
                            onClick = { gapPt = preset },
                            label = { Text(label, fontSize = 11.5.sp) }
                        )
                    }
                }
                Slider(
                    value = gapPt,
                    onValueChange = { gapPt = it },
                    valueRange = -5f..12f
                )

                if (!isEditingExisting) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = asFloating,
                            onClick = { asFloating = true },
                            label = { Text("كسر حر (قابل للنقل والتعديل)", fontSize = 11.5.sp) }
                        )
                        FilterChip(
                            selected = !asFloating,
                            onClick = { asFloating = false },
                            label = { Text("داخل السطر", fontSize = 11.5.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(num, den, gapPt, asFloating) }) {
                Text(if (isEditingExisting) "حفظ" else "إدراج")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AngleEditorDialog(
    initialItem: ExamItem?,
    englishDigits: Boolean,
    onSave: (
        degrees: Float,
        label: String,
        lengthFraction: Float,
        rotationDeg: Float,
        strokePt: Float,
        showArc: Boolean,
        showLabel: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var degrees by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.angleDegrees ?: 45f) }
    var label by remember(initialItem?.id) {
        mutableStateOf(
            initialItem?.text ?: if (englishDigits) "45°" else "٤٥°"
        )
    }
    var lengthFrac by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeLengthFraction ?: 0.18f) }
    var rotationDeg by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeRotationDeg ?: 0f) }
    var strokePt by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeStrokePt ?: 1.8f) }
    var showArc by remember(initialItem?.id) { mutableStateOf(initialItem?.showAngleArc ?: true) }
    var showLabel by remember(initialItem?.id) { mutableStateOf(initialItem?.showAngleLabel ?: true) }

    val previewItem = remember(degrees, label, lengthFrac, rotationDeg, strokePt, showArc, showLabel) {
        ExamItem(
            type = ExamItemType.ANGLE,
            text = label,
            angleDegrees = degrees,
            shapeLengthFraction = lengthFrac.coerceAtMost(0.24f),
            shapeRotationDeg = rotationDeg,
            shapeStrokePt = strokePt,
            showAngleArc = showArc,
            showAngleLabel = showLabel,
            sizeSp = 18f
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رسم وتعديل زاوية هندسية", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live vector angle preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    VectorAngleContent(item = previewItem, scale = 0.55f, color = Color.Black)
                }

                // Quick degree presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30f, 45f, 60f, 90f, 120f, 180f).forEach { preset ->
                        FilterChip(
                            selected = degrees.roundToInt() == preset.roundToInt(),
                            onClick = {
                                degrees = preset
                                if (showLabel && (label.isBlank() || label.endsWith("°"))) {
                                    val formatted = "${preset.roundToInt()}°"
                                    label = if (englishDigits) formatted else ArabicAndMathSymbols.toArabicNumerals(formatted)
                                }
                            },
                            label = { Text("${preset.roundToInt()}°", fontSize = 12.sp) }
                        )
                    }
                }

                // Clear choice: مع رقم vs بدون رقم + quick symbols
                val currentDegreeLabel = if (englishDigits) {
                    "${degrees.roundToInt()}°"
                } else {
                    ArabicAndMathSymbols.toArabicNumerals("${degrees.roundToInt()}°")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showLabel,
                        onClick = {
                            showLabel = true
                            if (label.isBlank()) {
                                label = currentDegreeLabel
                            }
                        },
                        label = { Text("مع رقم", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("angle_with_number_chip")
                    )
                    FilterChip(
                        selected = !showLabel,
                        onClick = { showLabel = false },
                        label = { Text("بدون رقم", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("angle_without_number_chip")
                    )
                    listOf("س°", "ص°", "؟", currentDegreeLabel).forEach { quickLabel ->
                        FilterChip(
                            selected = showLabel && label == quickLabel,
                            onClick = {
                                showLabel = true
                                label = quickLabel
                            },
                            label = { Text(quickLabel, fontSize = 12.sp) }
                        )
                    }
                }

                Text("قياس الزاوية: ${degrees.roundToInt()}°", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = degrees,
                    onValueChange = {
                        degrees = it
                        // Only auto-update numeric degree labels; preserve blank or custom labels like "س°"
                        val isPureNumberLabel = Regex("^[\\d٠-٩]+°$").matches(label.trim())
                        if (isPureNumberLabel) {
                            val formatted = "${it.roundToInt()}°"
                            label = if (englishDigits) formatted else ArabicAndMathSymbols.toArabicNumerals(formatted)
                        }
                    },
                    valueRange = 5f..355f
                )

                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        showLabel = it.isNotBlank()
                    },
                    label = { Text("الكتابة داخل الزاوية (اختياري)") },
                    singleLine = true,
                    enabled = showLabel,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("طول ضلعي الزاوية: ${(lengthFrac * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = lengthFrac,
                    onValueChange = { lengthFrac = it },
                    valueRange = 0.08f..0.42f
                )

                Text("تدوير الزاوية: ${rotationDeg.roundToInt()}°", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = rotationDeg,
                    onValueChange = { rotationDeg = it },
                    valueRange = 0f..360f
                )

                Text("سُمك الخط: ${"%.1f".format(strokePt)}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = strokePt,
                    onValueChange = { strokePt = it },
                    valueRange = 0.8f..4.5f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showArc = !showArc }
                    ) {
                        Checkbox(checked = showArc, onCheckedChange = { showArc = it })
                        Text("إظهار القوس", fontSize = 12.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showLabel = !showLabel }
                    ) {
                        Checkbox(checked = showLabel, onCheckedChange = { showLabel = it })
                        Text("إظهار القياس", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(degrees, label, lengthFrac, rotationDeg, strokePt, showArc, showLabel) },
                modifier = Modifier.testTag("angle_editor_save")
            ) {
                Text(if (initialItem == null) "إدراج الزاوية" else "حفظ التعديل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun ShapeEditorDialog(
    initialItem: ExamItem?,
    englishDigits: Boolean = false,
    onSave: (
        kind: ExamShapeKind,
        label: String,
        labelTop: String,
        labelBottom: String,
        labelRight: String,
        labelLeft: String,
        showLabel: Boolean,
        sizeSp: Float,
        bold: Boolean,
        lengthFraction: Float,
        rotationDeg: Float,
        strokePt: Float
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember(initialItem?.id) { mutableStateOf(initialItem?.shapeKind ?: ExamShapeKind.TRIANGLE) }
    var labelCenter by remember(initialItem?.id) { mutableStateOf(initialItem?.text ?: "") }
    var labelTop by remember(initialItem?.id) { mutableStateOf(initialItem?.labelTop ?: "") }
    var labelBottom by remember(initialItem?.id) { mutableStateOf(initialItem?.labelBottom ?: "") }
    var labelRight by remember(initialItem?.id) { mutableStateOf(initialItem?.labelRight ?: "") }
    var labelLeft by remember(initialItem?.id) { mutableStateOf(initialItem?.labelLeft ?: "") }
    var showLabel by remember(initialItem?.id) {
        mutableStateOf(
            if (initialItem != null) {
                initialItem.showAngleLabel && (
                    initialItem.text.isNotBlank() ||
                        initialItem.labelTop.isNotBlank() ||
                        initialItem.labelBottom.isNotBlank() ||
                        initialItem.labelRight.isNotBlank() ||
                        initialItem.labelLeft.isNotBlank()
                    )
            } else false
        )
    }
    // Active direction slot for quick preset chips: 0=Top, 1=Bottom, 2=Right, 3=Left, 4=Center
    var activeDirSlot by remember { mutableIntStateOf(0) }
    var sizeSp by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.sizeSp ?: 16f) }
    var bold by remember(initialItem?.id) { mutableStateOf(initialItem?.bold ?: false) }
    var lengthFrac by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeLengthFraction ?: 0.24f) }
    var rotationDeg by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeRotationDeg ?: 0f) }
    var strokePt by remember(initialItem?.id) { mutableFloatStateOf(initialItem?.shapeStrokePt ?: 1.8f) }

    val quickLabels = remember(englishDigits) {
        val cm5 = if (englishDigits) "5 سم" else "٥ سم"
        val cm10 = if (englishDigits) "10 سم" else "١٠ سم"
        listOf(cm5, cm10, "س", "ص", "أ", "ب", "ج", "؟")
    }

    fun applyPresetToActiveSlot(preset: String) {
        showLabel = true
        when (activeDirSlot) {
            0 -> labelTop = preset
            1 -> labelBottom = preset
            2 -> labelRight = preset
            3 -> labelLeft = preset
            else -> labelCenter = preset
        }
    }

    val previewItem = remember(
        kind, labelCenter, labelTop, labelBottom, labelRight, labelLeft,
        showLabel, sizeSp, bold, lengthFrac, rotationDeg, strokePt
    ) {
        ExamItem(
            type = ExamItemType.SHAPE,
            text = labelCenter,
            labelTop = labelTop,
            labelBottom = labelBottom,
            labelRight = labelRight,
            labelLeft = labelLeft,
            sizeSp = sizeSp,
            bold = bold,
            shapeKind = kind,
            shapeLengthFraction = lengthFrac.coerceAtMost(0.26f),
            shapeRotationDeg = rotationDeg,
            shapeStrokePt = strokePt,
            showAngleLabel = showLabel
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رسم هندسي وقياسات بجميع الاتجاهات", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    VectorShapeContent(item = previewItem, scale = 0.50f, color = Color.Black)
                }

                Text("نوع الرسم:", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamShapeKind.entries.forEach { shape ->
                        FilterChip(
                            selected = kind == shape,
                            onClick = { kind = shape },
                            label = { Text(shape.labelAr, fontSize = 12.sp) }
                        )
                    }
                }

                Text("الكتابة والقياسات والرموز حول الشكل:", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !showLabel,
                        onClick = { showLabel = false },
                        label = { Text("بدون رقم", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("shape_without_number_chip")
                    )
                    FilterChip(
                        selected = showLabel,
                        onClick = {
                            showLabel = true
                            if (labelTop.isBlank() && labelBottom.isBlank() && labelLeft.isBlank() && labelRight.isBlank() && labelCenter.isBlank()) {
                                labelTop = quickLabels.first()
                            }
                        },
                        label = { Text("مع أرقام / قياسات", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("shape_with_number_chip")
                    )
                }

                if (showLabel) {
                    // Direction target selector for quick symbol/number chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("أعلى", "أسفل", "يمين", "يسار", "وسط").forEachIndexed { idx, dirName ->
                            FilterChip(
                                selected = activeDirSlot == idx,
                                onClick = { activeDirSlot = idx },
                                label = { Text(dirName, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickLabels.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { applyPresetToActiveSlot(preset) },
                                label = { Text(preset, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = labelTop,
                            onValueChange = { labelTop = it; showLabel = true },
                            label = { Text("أعلى", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("shape_label_top_input")
                        )
                        OutlinedTextField(
                            value = labelBottom,
                            onValueChange = { labelBottom = it; showLabel = true },
                            label = { Text("أسفل", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("shape_label_bottom_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = labelRight,
                            onValueChange = { labelRight = it; showLabel = true },
                            label = { Text("يمين", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("shape_label_right_input")
                        )
                        OutlinedTextField(
                            value = labelLeft,
                            onValueChange = { labelLeft = it; showLabel = true },
                            label = { Text("يسار", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("shape_label_left_input")
                        )
                    }

                    OutlinedTextField(
                        value = labelCenter,
                        onValueChange = { labelCenter = it; showLabel = true },
                        label = { Text("داخل / وسط الشكل (اختياري)", fontSize = 11.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حجم الأرقام: ${sizeSp.roundToInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Slider(
                                value = sizeSp,
                                onValueChange = { sizeSp = it },
                                valueRange = 8f..32f
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { bold = !bold }
                        ) {
                            Checkbox(checked = bold, onCheckedChange = { bold = it })
                            Text("غامق", fontSize = 12.sp)
                        }
                    }
                }

                Text("الطول / الحجم: ${(lengthFrac * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = lengthFrac,
                    onValueChange = { lengthFrac = it },
                    valueRange = 0.08f..0.75f
                )

                Text("التدوير: ${rotationDeg.roundToInt()}°", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = rotationDeg,
                    onValueChange = { rotationDeg = it },
                    valueRange = 0f..360f
                )

                Text("سُمك الخط: ${"%.1f".format(strokePt)}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Slider(
                    value = strokePt,
                    onValueChange = { strokePt = it },
                    valueRange = 0.8f..4.5f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        kind,
                        labelCenter,
                        labelTop,
                        labelBottom,
                        labelRight,
                        labelLeft,
                        showLabel,
                        sizeSp,
                        bold,
                        lengthFrac,
                        rotationDeg,
                        strokePt
                    )
                },
                modifier = Modifier.testTag("shape_editor_save")
            ) {
                Text(if (initialItem == null) "إدراج الرسم" else "حفظ التعديل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun HeaderFooterEditorDialog(
    initial: ExamHeaderFooter,
    onSave: (ExamHeaderFooter) -> Unit,
    onDismiss: () -> Unit
) {
    var hf by remember(initial) { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الهامشة والإطار والتوقيع", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("نمط إطار الورقة:", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PageBorderStyle.entries.forEach { style ->
                        FilterChip(
                            selected = hf.borderStyle == style,
                            onClick = { hf = hf.copy(borderStyle = style) },
                            label = { Text(style.labelAr, fontSize = 11.5.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { hf = hf.copy(showHeader = !hf.showHeader) }
                    ) {
                        Checkbox(checked = hf.showHeader, onCheckedChange = { hf = hf.copy(showHeader = it) })
                        Text("إظهار الهامشة", fontSize = 12.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { hf = hf.copy(showFooter = !hf.showFooter) }
                    ) {
                        Checkbox(checked = hf.showFooter, onCheckedChange = { hf = hf.copy(showFooter = it) })
                        Text("إظهار التوقيع", fontSize = 12.sp)
                    }
                }

                HorizontalDivider()
                HeaderDesignSection(
                    hf = hf,
                    onChange = { hf = it }
                )

                HorizontalDivider()
                OutlinedTextField(
                    value = hf.basmalah,
                    onValueChange = { hf = hf.copy(basmalah = it) },
                    label = { Text("البسملة أعلى الإطار") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("العمود الأيمن (الإدارة والمدرسة):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = hf.rightLine1,
                    onValueChange = { hf = hf.copy(rightLine1 = it) },
                    label = { Text("السطر الأول (إدارة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.rightLine2,
                    onValueChange = { hf = hf.copy(rightLine2 = it) },
                    label = { Text("السطر الثاني (اسم المدرسة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.rightLine3,
                    onValueChange = { hf = hf.copy(rightLine3 = it) },
                    label = { Text("السطر الثالث (الابتدائية / المتوسطة...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("الشريط الأوسط:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = hf.centerTitle,
                    onValueChange = { hf = hf.copy(centerTitle = it) },
                    label = { Text("عنوان الامتحان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.centerYear,
                    onValueChange = { hf = hf.copy(centerYear = it) },
                    label = { Text("العام الدراسي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("العمود الأيسر (الصف / المادة / الوقت):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = hf.leftLine1,
                    onValueChange = { hf = hf.copy(leftLine1 = it) },
                    label = { Text("الصف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.leftLine2,
                    onValueChange = { hf = hf.copy(leftLine2 = it) },
                    label = { Text("المادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.leftLine3,
                    onValueChange = { hf = hf.copy(leftLine3 = it) },
                    label = { Text("الوقت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("التوقيع أسفل الصفحة (يمين: المعلم العضو / يسار: معلم المادة):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = hf.memberTeacherTitle,
                    onValueChange = { hf = hf.copy(memberTeacherTitle = it) },
                    label = { Text("عنوان اليمين (المعلم العضو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.memberTeacherName,
                    onValueChange = { hf = hf.copy(memberTeacherName = it) },
                    label = { Text("اسم المعلم العضو") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.subjectTeacherTitle,
                    onValueChange = { hf = hf.copy(subjectTeacherTitle = it) },
                    label = { Text("عنوان اليسار (معلم المادة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hf.subjectTeacherName,
                    onValueChange = { hf = hf.copy(subjectTeacherName = it) },
                    label = { Text("اسم معلم المادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(hf) },
                modifier = Modifier.testTag("header_footer_save")
            ) { Text("حفظ الهامشة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun RootEditorDialog(
    initialRadicand: String,
    initialIndex: String,
    initialArabicRtl: Boolean,
    onInsert: (radicand: String, index: String, isArabicRtl: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var radicand by remember(initialRadicand) { mutableStateOf(initialRadicand) }
    var index by remember(initialIndex) { mutableStateOf(initialIndex) }
    var isArabicRtl by remember(initialArabicRtl) { mutableStateOf(initialArabicRtl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدراج جذر تربيعي", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = radicand,
                    onValueChange = { radicand = it },
                    label = { Text("العدد داخل الجذر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = index,
                    onValueChange = { index = it },
                    label = { Text("دليل الجذر (اختياري، مثل: ٣)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isArabicRtl,
                        onClick = { isArabicRtl = true },
                        label = { Text("جذر عربي") }
                    )
                    FilterChip(
                        selected = !isArabicRtl,
                        onClick = { isArabicRtl = false },
                        label = { Text("جذر قياسي") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(radicand, index, isArabicRtl) }) { Text("إدراج") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun ImageOptionsDialog(
    item: ExamItem,
    onReplaceImage: () -> Unit,
    onCropImage: () -> Unit,
    onApplyStyle: (widthFraction: Float, alpha: Float) -> Unit,
    onSendBehind: () -> Unit,
    onBringToFront: () -> Unit,
    onDismiss: () -> Unit
) {
    var widthFrac by remember(item.id) { mutableFloatStateOf(item.imageWidthFraction) }
    var alpha by remember(item.id) { mutableFloatStateOf(item.imageAlpha) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنسيق الصورة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onReplaceImage()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استبدال", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onCropImage()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قص جزء", fontSize = 12.sp)
                    }
                }

                Text("الحجم: ${(widthFrac * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = widthFrac,
                    onValueChange = {
                        widthFrac = it
                        onApplyStyle(widthFrac, alpha)
                    },
                    valueRange = 0.08f..0.95f
                )

                Text("الشفافية: ${(alpha * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = alpha,
                    onValueChange = {
                        alpha = it
                        onApplyStyle(widthFrac, alpha)
                    },
                    valueRange = 0.15f..1f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSendBehind,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FlipToBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("خلف النص", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onBringToFront,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FlipToFront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("أمام النص", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("تم") }
        }
    )
}

@Composable
fun SavedExamsDialog(
    activeDocId: String,
    activeTitle: String,
    savedDocs: List<ExamDocument>,
    onRenameCurrent: (String) -> Unit,
    onCreateNew: (String) -> Unit,
    onOpen: (ExamDocument) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var titleInput by remember(activeTitle) { mutableStateOf(activeTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("المستندات المحفوظة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("عنوان المستند الحالي") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onRenameCurrent(titleInput) }) {
                        Text("حفظ")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onCreateNew("ورقة أسئلة جديدة")
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إنشاء ورقة أسئلة جديدة")
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(savedDocs, key = { it.id }) { doc ->
                        val isCurrent = doc.id == activeDocId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpen(doc)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${doc.pages.size} صفحة",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(doc.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "حذف المستند",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun AboutExamAppDialog(
    versionName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("طباعة الاسئلة الامتحانية", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = "محرر حر لأوراق الأسئلة الامتحانية (عربي وإنجليزي) بحجم A4 مع هامشة رسمية قابلة للتعديل، توقيع المعلم العضو ومعلم المادة، السحب والتحريك، الكسور العمودية، الجذور، الزوايا والرسومات الهندسية القابلة لتغيير الطول والتدوير، الحركات العربية الكاملة، الصور المرنة، الطباعة المباشرة، وتصدير ملفات PDF.\n\nالإصدار: $versionName"
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("موافق") }
        }
    )
}

@Composable
fun FontSizePickerDialog(
    initialSizeSp: Float,
    onSelectSize: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val wordPresets = remember {
        listOf(1, 4, 6, 8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48, 72)
    }
    var sizeFloat by remember(initialSizeSp) { mutableFloatStateOf(initialSizeSp.coerceIn(1f, 72f)) }
    var customInput by remember(initialSizeSp) { mutableStateOf(initialSizeSp.roundToInt().coerceIn(1, 72).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختيار حجم الخط (1 إلى 72)", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(2)
                        customInput = digitsOnly
                        val parsed = digitsOnly.toIntOrNull()
                        if (parsed != null && parsed in 1..72) {
                            sizeFloat = parsed.toFloat()
                        }
                    },
                    label = { Text("رقم حجم الخط الدقيق (1 - 72)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("font_size_exact_input")
                )

                Text("الحجم المختار: ${sizeFloat.roundToInt().coerceIn(1, 72)} pt", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = sizeFloat,
                    onValueChange = {
                        sizeFloat = it
                        customInput = it.roundToInt().coerceIn(1, 72).toString()
                    },
                    valueRange = 1f..72f
                )

                Text("أحجام جاهزة (Word):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wordPresets.forEach { pt ->
                        FilterChip(
                            selected = sizeFloat.roundToInt() == pt,
                            onClick = {
                                sizeFloat = pt.toFloat()
                                customInput = pt.toString()
                            },
                            label = { Text("$pt", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = customInput.toIntOrNull()?.coerceIn(1, 72)?.toFloat()
                        ?: sizeFloat.roundToInt().coerceIn(1, 72).toFloat()
                    onSelectSize(chosen)
                    onDismiss()
                },
                modifier = Modifier.testTag("font_size_apply_button")
            ) {
                Text("تطبيق الحجم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun TextSpacingDialog(
    initialLineSpacing: Float,
    initialLetterSpacing: Float,
    onApply: (lineSpacing: Float, letterSpacing: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var lineSpacing by remember(initialLineSpacing) { mutableFloatStateOf(initialLineSpacing.coerceIn(0.85f, 3.0f)) }
    var letterSpacing by remember(initialLetterSpacing) { mutableFloatStateOf(initialLetterSpacing.coerceIn(-1.5f, 6.0f)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تباعد الأسطر وتقارب النصوص", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live 2-line preview so teacher sees line & letter spacing change immediately
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                        .border(0.8.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "السؤال الأول: أجب عن ما يأتي\nالسطر الثاني لمعاينة تباعد الأسطر",
                        style = TextStyle(
                            fontFamily = CairoFontFamily,
                            fontSize = 14.sp,
                            lineHeight = (14f * lineSpacing).coerceAtLeast(12f).sp,
                            letterSpacing = letterSpacing.sp,
                            color = Color(0xFF0F172A),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.None
                            )
                        )
                    )
                }

                Text("تباعد الأسطر: ${"%.2f".format(lineSpacing)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.85f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f).forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(lineSpacing - preset) < 0.05f,
                            onClick = { lineSpacing = preset },
                            label = { Text("$preset", fontSize = 12.sp) }
                        )
                    }
                }
                Slider(
                    value = lineSpacing,
                    onValueChange = { lineSpacing = it },
                    valueRange = 0.85f..3.0f
                )

                Text("تقارب / تباعد الحروف: ${"%.1f".format(letterSpacing)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-0.8f to "متقارب", 0f to "عادي", 1.0f to "متوسط", 2.5f to "متباعد").forEach { (valSp, name) ->
                        FilterChip(
                            selected = kotlin.math.abs(letterSpacing - valSp) < 0.15f,
                            onClick = { letterSpacing = valSp },
                            label = { Text(name, fontSize = 11.5.sp) }
                        )
                    }
                }
                Slider(
                    value = letterSpacing,
                    onValueChange = { letterSpacing = it },
                    valueRange = -1.5f..6.0f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(lineSpacing, letterSpacing)
                    onDismiss()
                },
                modifier = Modifier.testTag("spacing_apply_button")
            ) {
                Text("تطبيق")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
