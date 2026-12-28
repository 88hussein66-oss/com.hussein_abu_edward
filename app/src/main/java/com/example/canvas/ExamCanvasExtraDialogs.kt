package com.example.canvas

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import java.io.File
import kotlin.math.roundToInt

/**
 * Interactive dialog to insert or edit an exam table with custom rows/columns,
 * per-column width ratios, per-row heights, header row shading, editable cell texts,
 * width, font size, border weight, and a shortcut to draw the table directly by touch.
 */
@Composable
fun TableEditorDialog(
    initialItem: ExamItem?,
    onStartDrawTable: ((rows: Int, cols: Int) -> Unit)? = null,
    onSave: (
        rows: Int,
        cols: Int,
        cells: List<List<String>>,
        headerRow: Boolean,
        widthFraction: Float,
        fontSizeSp: Float,
        borderPt: Float,
        colWeights: List<Float>,
        rowHeightsPt: List<Float>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var rows by remember(initialItem?.id) { mutableIntStateOf((initialItem?.tableRows ?: 3).coerceIn(1, 12)) }
    var cols by remember(initialItem?.id) { mutableIntStateOf((initialItem?.tableCols ?: 3).coerceIn(1, 8)) }
    var headerRow by remember(initialItem?.id) { mutableStateOf(initialItem?.tableHeaderRow ?: true) }
    var widthFrac by remember(initialItem?.id) { mutableFloatStateOf((initialItem?.tableWidthFraction ?: 0.86f).coerceIn(0.25f, 0.94f)) }
    var fontSizeSp by remember(initialItem?.id) { mutableFloatStateOf((initialItem?.sizeSp ?: 12f).coerceIn(6f, 32f)) }
    var borderPt by remember(initialItem?.id) { mutableFloatStateOf((initialItem?.tableBorderPt ?: 1.0f).coerceIn(0.4f, 3.5f)) }
    var colWeights by remember(initialItem?.id) {
        mutableStateOf(
            ExamTableMetrics.normalizedColWeights(
                cols = initialItem?.tableCols ?: 3,
                rawWeights = initialItem?.tableColWeights ?: emptyList()
            )
        )
    }
    var rowHeightsPt by remember(initialItem?.id) {
        mutableStateOf(
            ExamTableMetrics.resolvedRowMinHeightsPt(
                rows = initialItem?.tableRows ?: 3,
                rawHeights = initialItem?.tableRowHeightsPt ?: emptyList()
            )
        )
    }

    fun resizeColWeights(newCols: Int) {
        val current = colWeights
        colWeights = List(newCols) { c ->
            current.getOrNull(c) ?: (1f / newCols)
        }
    }

    fun resizeRowHeights(newRows: Int) {
        val current = rowHeightsPt
        rowHeightsPt = List(newRows) { r ->
            current.getOrNull(r) ?: 0f
        }
    }

    var cellMap by remember(initialItem?.id) {
        val map = mutableMapOf<Pair<Int, Int>, String>()
        initialItem?.tableCells?.forEachIndexed { r, rowList ->
            rowList.forEachIndexed { c, value ->
                map[r to c] = value
            }
        }
        if (initialItem == null) {
            map[0 to 0] = "ت"
            map[0 to 1] = "السؤال / المفردة"
            map[0 to 2] = "الدرجة"
        }
        mutableStateOf(map)
    }

    val normalizedPreviewCols = ExamTableMetrics.normalizedColWeights(cols, colWeights)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "إدراج أو رسم جدول" else "تعديل الجدول",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialItem == null && onStartDrawTable != null) {
                    OutlinedButton(
                        onClick = { onStartDrawTable(rows, cols) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_draw_table_from_dialog")
                    ) {
                        Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("رسم الجدول باللمس على الورقة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الصفوف: $rows", fontFamily = CairoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            if (rows > 1) {
                                rows--
                                resizeRowHeights(rows)
                            }
                        }) {
                            Icon(Icons.Default.Remove, contentDescription = "إنقاص صف")
                        }
                        IconButton(onClick = {
                            if (rows < 12) {
                                rows++
                                resizeRowHeights(rows)
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "زيادة صف")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الأعمدة: $cols", fontFamily = CairoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            if (cols > 1) {
                                cols--
                                resizeColWeights(cols)
                            }
                        }) {
                            Icon(Icons.Default.Remove, contentDescription = "إنقاص عمود")
                        }
                        IconButton(onClick = {
                            if (cols < 8) {
                                cols++
                                resizeColWeights(cols)
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "زيادة عمود")
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { headerRow = !headerRow }
                ) {
                    Checkbox(checked = headerRow, onCheckedChange = { headerRow = it })
                    Text("تظليل الصف الأول كعنوان عريض", fontFamily = CairoFontFamily, fontSize = 12.sp)
                }

                // Live miniature column proportion preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                ) {
                    for (c in 0 until cols) {
                        val pct = (normalizedPreviewCols[c] * 100f).roundToInt()
                        Box(
                            modifier = Modifier
                                .weight(normalizedPreviewCols[c].coerceAtLeast(0.02f))
                                .background(
                                    if (c % 2 == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ع${c + 1}\n$pct%",
                                fontFamily = CairoFontFamily,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Text("عرض الجدول من الورقة: ${(widthFrac * 100).roundToInt()}%", fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Slider(value = widthFrac, onValueChange = { widthFrac = it }, valueRange = 0.25f..0.94f)

                Text("حجم خط الخلايا: ${fontSizeSp.roundToInt()}", fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 6f..30f)

                Text("سمك حدود الجدول: ${"%.1f".format(borderPt)} pt", fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Slider(value = borderPt, onValueChange = { borderPt = it }, valueRange = 0.5f..3.5f)

                HorizontalDivider()

                // Individual column width controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عرض كل عمود:",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = { colWeights = List(cols) { 1f / cols } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("توزيع متساوٍ", fontFamily = CairoFontFamily, fontSize = 11.sp)
                    }
                }
                for (c in 0 until cols) {
                    val rawW = (colWeights.getOrNull(c) ?: (1f / cols)).coerceIn(0.15f, 3.0f)
                    val pct = (normalizedPreviewCols[c] * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "عمود ${c + 1} ($pct%)",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.width(80.dp)
                        )
                        Slider(
                            value = rawW,
                            onValueChange = { next ->
                                colWeights = List(cols) { idx ->
                                    if (idx == c) next else (colWeights.getOrNull(idx) ?: (1f / cols))
                                }
                            },
                            valueRange = 0.15f..3.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                // Individual row height controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ارتفاع كل صف:",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = { rowHeightsPt = List(rows) { 0f } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("ارتفاع تلقائي", fontFamily = CairoFontFamily, fontSize = 11.sp)
                    }
                }
                for (r in 0 until rows) {
                    val hPt = (rowHeightsPt.getOrNull(r) ?: 0f).coerceIn(0f, 180f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (hPt < ExamTableMetrics.MIN_ROW_HEIGHT_PT) "صف ${r + 1} (تلقائي)" else "صف ${r + 1} (${hPt.roundToInt()}pt)",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.width(88.dp)
                        )
                        Slider(
                            value = hPt,
                            onValueChange = { next ->
                                val snapped = if (next < ExamTableMetrics.MIN_ROW_HEIGHT_PT) 0f else next
                                rowHeightsPt = List(rows) { idx ->
                                    if (idx == r) snapped else (rowHeightsPt.getOrNull(idx) ?: 0f)
                                }
                            },
                            valueRange = 0f..180f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "محتوى الخلايا:",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (r in 0 until rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until cols) {
                                OutlinedTextField(
                                    value = cellMap[r to c].orEmpty(),
                                    onValueChange = { updated ->
                                        cellMap = cellMap.toMutableMap().apply { put(r to c, updated) }
                                    },
                                    label = { Text(if (r == 0 && headerRow) "عنوان ${c + 1}" else "${r + 1},${c + 1}", fontSize = 10.sp) },
                                    singleLine = false,
                                    maxLines = 2,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = CairoFontFamily,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    modifier = Modifier.width(116.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val grid = List(rows) { r ->
                        List(cols) { c -> cellMap[r to c].orEmpty() }
                    }
                    onSave(
                        rows,
                        cols,
                        grid,
                        headerRow,
                        widthFrac,
                        fontSizeSp,
                        borderPt,
                        ExamTableMetrics.normalizedColWeights(cols, colWeights),
                        ExamTableMetrics.resolvedRowMinHeightsPt(rows, rowHeightsPt)
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("table_dialog_confirm")
            ) {
                Text(if (initialItem == null) "إدراج الجدول" else "حفظ التعديل", fontFamily = CairoFontFamily)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", fontFamily = CairoFontFamily)
            }
        }
    )
}

/**
 * Visual picker showing all 7 official exam page border/frame styles with live mini-previews.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageBorderPickerDialog(
    currentStyle: PageBorderStyle,
    onSelectStyle: (PageBorderStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("إطارات الصفحة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "اختر إطاراً يظهر على جميع صفحات الامتحان وفي ملف PDF:",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PageBorderStyle.entries.forEach { style ->
                        val selected = style == currentStyle
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White,
                            tonalElevation = if (selected) 3.dp else 1.dp,
                            modifier = Modifier
                                .width(126.dp)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectStyle(style) }
                                .padding(8.dp)
                                .testTag("border_option_${style.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .background(Color.White, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (style == PageBorderStyle.NONE) {
                                        Text("بدون", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                    } else {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawPageBorderCompose(
                                                style = style,
                                                inset = 7.dp.toPx(),
                                                pxPerPt = 0.85f
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "محدد",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = style.labelAr,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("تم", fontFamily = CairoFontFamily)
            }
        }
    )
}

/**
 * Dialog for configuring a text or image watermark behind all pages of the exam paper.
 */
@Composable
fun WatermarkDialog(
    initial: WatermarkConfig,
    onStageImage: (uri: android.net.Uri, onReady: (String) -> Unit) -> Unit,
    onApply: (WatermarkConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember(initial) { mutableStateOf(initial.mode) }
    var text by remember(initial) { mutableStateOf(initial.text.ifBlank { "نسخة أصلية" }) }
    var colorHex by remember(initial) { mutableStateOf(initial.colorHex) }
    var fontSizeSp by remember(initial) { mutableFloatStateOf(initial.fontSizeSp.coerceIn(14f, 72f)) }
    var alpha by remember(initial) { mutableFloatStateOf(initial.alpha.coerceIn(0.04f, 0.55f)) }
    var rotationDeg by remember(initial) { mutableFloatStateOf(initial.rotationDeg.coerceIn(-90f, 90f)) }
    var imagePath by remember(initial) { mutableStateOf(initial.imagePath) }
    var imageWidthFraction by remember(initial) { mutableFloatStateOf(initial.imageWidthFraction.coerceIn(0.15f, 0.90f)) }
    var bold by remember(initial) { mutableStateOf(initial.bold) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onStageImage(uri) { savedPath ->
                imagePath = savedPath
                mode = WatermarkMode.IMAGE
            }
        }
    }

    val colorChoices = listOf("#1E3A8A", "#0F172A", "#DC2626", "#059669", "#7C3AED", "#B45309")
    val quickPresets = listOf("نسخة أصلية", "نموذج امتحان", "سري للغاية", "إدارة المدرسة")

    val previewTint = remember(colorHex) {
        try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (_: Exception) {
            Color(0xFF1E3A8A)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("العلامة المائية", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WatermarkMode.entries.forEach { option ->
                        FilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = {
                                Text(
                                    text = when (option) {
                                        WatermarkMode.NONE -> "بدون"
                                        WatermarkMode.TEXT -> "كتابة"
                                        WatermarkMode.IMAGE -> "صورة"
                                    },
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                // Mini live preview box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when (mode) {
                        WatermarkMode.NONE -> Text("لا توجد علامة مائية", fontSize = 12.sp, color = Color(0xFF94A3B8))
                        WatermarkMode.TEXT -> Text(
                            text = text.ifBlank { "علامة مائية" },
                            fontFamily = CairoFontFamily,
                            fontSize = (fontSizeSp * 0.42f).coerceIn(10f, 30f).sp,
                            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = previewTint.copy(alpha = alpha.coerceIn(0.08f, 0.7f)),
                            modifier = Modifier.graphicsLayer { rotationZ = rotationDeg }
                        )
                        WatermarkMode.IMAGE -> {
                            val bmp = remember(imagePath) {
                                val p = imagePath ?: return@remember null
                                val f = File(p)
                                if (!f.exists()) null else try {
                                    BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
                                } catch (_: Exception) {
                                    null
                                }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "معاينة العلامة المائية",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth(imageWidthFraction.coerceIn(0.2f, 0.85f))
                                        .height(82.dp)
                                        .alpha(alpha.coerceIn(0.08f, 0.7f))
                                        .graphicsLayer { rotationZ = rotationDeg }
                                )
                            } else {
                                Text("اختر صورة أدناه", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            }
                        }
                    }
                }

                if (mode == WatermarkMode.TEXT) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص العلامة المائية") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watermark_text_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPresets.forEach { preset ->
                            FilterChip(
                                selected = text == preset,
                                onClick = { text = preset },
                                label = { Text(preset, fontSize = 11.sp, fontFamily = CairoFontFamily) }
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اللون:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        colorChoices.forEach { hex ->
                            val c = try {
                                Color(android.graphics.Color.parseColor(hex))
                            } catch (_: Exception) {
                                Color.Gray
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (colorHex == hex) 2.5.dp else 1.dp,
                                        color = if (colorHex == hex) Color.Black else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                    Text("حجم الخط: ${fontSizeSp.roundToInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 14f..72f)
                }

                if (mode == WatermarkMode.IMAGE) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("watermark_pick_image_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (imagePath == null) "اختيار صورة من الجهاز" else "تغيير صورة العلامة المائية")
                    }
                    Text("حجم الصورة: ${(imageWidthFraction * 100).roundToInt()}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Slider(value = imageWidthFraction, onValueChange = { imageWidthFraction = it }, valueRange = 0.15f..0.90f)
                }

                if (mode != WatermarkMode.NONE) {
                    Text("الشفافية (الوضوح): ${(alpha * 100).roundToInt()}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.04f..0.55f)
                    Text("زاوية الميل: ${rotationDeg.roundToInt()}°", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Slider(value = rotationDeg, onValueChange = { rotationDeg = it }, valueRange = -90f..90f)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        WatermarkConfig(
                            mode = mode,
                            text = text.trim().ifBlank { "نسخة أصلية" },
                            colorHex = colorHex,
                            fontSizeSp = fontSizeSp,
                            alpha = alpha,
                            rotationDeg = rotationDeg,
                            imagePath = imagePath,
                            imageWidthFraction = imageWidthFraction,
                            bold = bold
                        )
                    )
                },
                modifier = Modifier.testTag("watermark_confirm_button")
            ) {
                Text("تطبيق", fontFamily = CairoFontFamily)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", fontFamily = CairoFontFamily)
            }
        }
    )
}
