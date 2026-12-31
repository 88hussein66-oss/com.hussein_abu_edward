package com.example.canvas

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ExamFontOption
import java.io.File
import kotlin.math.roundToInt

private const val A4_PT_WIDTH = 595f
private val SelectionBlue = Color(0xFF1D4ED8)

@Composable
fun ExamCanvasItemView(
    item: ExamItem,
    paperWidthPx: Int,
    paperHeightPx: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDoubleTap: () -> Unit,
    onMove: (newX: Float, newY: Float) -> Unit,
    onResizeImageDelta: (deltaWidthFraction: Float) -> Unit,
    onResizeShapeDelta: (deltaWidthFraction: Float) -> Unit,
    onResizeTableCol: (colIndex: Int, deltaWeightFrac: Float) -> Unit = { _, _ -> },
    onResizeTableRow: (rowIndex: Int, deltaHeightPt: Float) -> Unit = { _, _ -> },
    pageFontFamily: FontFamily = CairoFontFamily
) {
    if (paperWidthPx <= 0 || paperHeightPx <= 0) return

    val density = LocalDensity.current
    val paperWidthDp = with(density) { paperWidthPx.toDp() }
    val scale = (paperWidthDp.value / A4_PT_WIDTH).coerceIn(0.35f, 3.0f)

    val latestItem by rememberUpdatedState(item)
    var dragX by remember(item.id) { mutableFloatStateOf(item.x) }
    var dragY by remember(item.id) { mutableFloatStateOf(item.y) }
    var isDragging by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.x, item.y) {
        if (!isDragging) {
            dragX = item.x
            dragY = item.y
        }
    }

    val xPx = (dragX * paperWidthPx).roundToInt()
    val yPx = (dragY * paperHeightPx).roundToInt()

    val itemColor = remember(item.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(item.colorHex))
        } catch (_: Exception) {
            Color.Black
        }
    }

    val supportsBoxRotation = item.type == ExamItemType.TEXT ||
        item.type == ExamItemType.FRACTION ||
        item.type == ExamItemType.ROOT ||
        item.type == ExamItemType.IMAGE ||
        item.type == ExamItemType.DIVIDER ||
        item.type == ExamItemType.TABLE

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .then(
                if (supportsBoxRotation && item.shapeRotationDeg != 0f) {
                    Modifier.graphicsLayer { rotationZ = item.shapeRotationDeg }
                } else Modifier
            )
            .testTag("canvas_item_${item.type.name.lowercase()}")
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onSelect() },
                    onDoubleTap = { onDoubleTap() }
                )
            }
            .pointerInput(item.id, paperWidthPx, paperHeightPx) {
                detectDragGestures(
                    onDragStart = {
                        onSelect()
                        isDragging = true
                        dragX = latestItem.x
                        dragY = latestItem.y
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragX = (dragX + dragAmount.x / paperWidthPx).coerceIn(-0.45f, 0.99f)
                        dragY = (dragY + dragAmount.y / paperHeightPx).coerceIn(-0.35f, 0.99f)
                        onMove(dragX, dragY)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false }
                )
            }
            .then(
                if (isSelected && item.type != ExamItemType.FRACTION) {
                    Modifier
                        .border(1.2.dp, SelectionBlue, RoundedCornerShape(3.dp))
                        .background(SelectionBlue.copy(alpha = 0.04f), RoundedCornerShape(3.dp))
                } else {
                    Modifier
                }
            )
    ) {
        when (item.type) {
            ExamItemType.IMAGE -> {
                CanvasImageContent(
                    item = item,
                    paperWidthDpValue = paperWidthDp.value,
                    isSelected = isSelected,
                    onResizeDelta = onResizeImageDelta
                )
            }

            ExamItemType.TEXT -> {
                val isArabic = ExamCanvasDefaults.hasArabic(item.text)
                val maxWidthDp = (paperWidthDp.value * 0.88f).dp
                val scaledSp = (item.sizeSp.coerceIn(1f, 72f) * scale).coerceAtLeast(1f)
                val lineHeightSp = (scaledSp * item.lineSpacingMultiplier.coerceIn(0.85f, 3.0f)).coerceAtLeast(scaledSp + 1f)
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    val textItemFont = item.fontFamilyName?.let { ExamFontOption.fromKey(it).composeFamily } ?: pageFontFamily
                    Text(
                        text = item.text,
                        fontFamily = textItemFont,
                        fontSize = scaledSp.sp,
                        lineHeight = lineHeightSp.sp,
                        letterSpacing = (item.letterSpacingSp * scale).sp,
                        fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                        textDecoration = if (item.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                        color = itemColor,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.widthIn(max = maxWidthDp)
                    )
                }
            }

            ExamItemType.ANGLE -> {
                Box {
                    VectorAngleContent(
                        item = item,
                        scale = scale,
                        color = itemColor
                    )
                    if (isSelected) {
                        ResizeCornerHandle(
                            itemId = item.id,
                            paperWidthDpValue = paperWidthDp.value,
                            contentDescription = "اسحب لتغيير طول الزاوية",
                            onResizeDelta = onResizeShapeDelta,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }

            ExamItemType.SHAPE -> {
                Box {
                    VectorShapeContent(
                        item = item,
                        scale = scale,
                        color = itemColor
                    )
                    if (isSelected) {
                        ResizeCornerHandle(
                            itemId = item.id,
                            paperWidthDpValue = paperWidthDp.value,
                            contentDescription = "اسحب لتغيير حجم الرسم",
                            onResizeDelta = onResizeShapeDelta,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }

            ExamItemType.DIVIDER -> {
                val widthDp = (paperWidthDp.value * item.shapeLengthFraction.coerceIn(0.10f, 0.92f)).dp
                Box(
                    modifier = Modifier
                        .width(widthDp)
                        .height((16f * scale).coerceAtLeast(12f).dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = (item.shapeStrokePt * scale).coerceAtLeast(1f).dp,
                        color = itemColor
                    )
                    if (isSelected) {
                        ResizeCornerHandle(
                            itemId = item.id,
                            paperWidthDpValue = paperWidthDp.value,
                            contentDescription = "اسحب لتغيير طول الخط",
                            onResizeDelta = onResizeShapeDelta,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }

            ExamItemType.FRACTION -> {
                CanvasFractionContent(
                    numerator = item.numerator,
                    denominator = item.denominator,
                    scaledSizeSp = (item.sizeSp * scale * 0.92f).coerceAtLeast(8f),
                    gapDp = (item.fractionGapPt * scale),
                    bold = item.bold,
                    color = itemColor,
                    scale = scale
                )
            }

            ExamItemType.ROOT -> {
                CanvasRootContent(
                    radicand = item.text,
                    index = item.rootIndex,
                    isArabicRtl = item.rootArabicRtl,
                    scaledSizeSp = (item.sizeSp * scale * 0.95f).coerceAtLeast(8f),
                    bold = item.bold,
                    color = itemColor,
                    scale = scale
                )
            }

            ExamItemType.TABLE -> {
                Box {
                    CanvasTableContent(
                        item = item,
                        paperWidthDpValue = paperWidthDp.value,
                        scale = scale,
                        borderColor = itemColor,
                        isSelected = isSelected,
                        onResizeTableCol = onResizeTableCol,
                        onResizeTableRow = onResizeTableRow,
                        fontFamily = item.fontFamilyName?.let { ExamFontOption.fromKey(it).composeFamily } ?: pageFontFamily
                    )
                    if (isSelected) {
                        ResizeCornerHandle(
                            itemId = item.id,
                            paperWidthDpValue = paperWidthDp.value,
                            contentDescription = "اسحب لتغيير عرض الجدول",
                            onResizeDelta = onResizeShapeDelta,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasTableContent(
    item: ExamItem,
    paperWidthDpValue: Float,
    scale: Float,
    borderColor: Color,
    isSelected: Boolean,
    onResizeTableCol: (colIndex: Int, deltaWeightFrac: Float) -> Unit,
    onResizeTableRow: (rowIndex: Int, deltaHeightPt: Float) -> Unit,
    fontFamily: FontFamily = CairoFontFamily
) {
    val density = LocalDensity.current
    val rows = item.tableRows.coerceIn(1, 12)
    val cols = item.tableCols.coerceIn(1, 8)
    val colWeights = remember(cols, item.tableColWeights) {
        ExamTableMetrics.normalizedColWeights(cols, item.tableColWeights)
    }
    val rowMinHeightsPt = remember(rows, item.tableRowHeightsPt) {
        ExamTableMetrics.resolvedRowMinHeightsPt(rows, item.tableRowHeightsPt)
    }
    val tableWidthDp = (paperWidthDpValue * item.tableWidthFraction.coerceIn(0.25f, 0.94f)).dp
    val tableWidthPx = with(density) { tableWidthDp.toPx().coerceAtLeast(24f) }
    val pxPerPt = with(density) { scale.dp.toPx().coerceAtLeast(0.25f) }
    val strokeDp = (item.tableBorderPt * scale).coerceAtLeast(0.6f).dp
    val fontSp = (item.sizeSp.coerceIn(6f, 36f) * scale).coerceAtLeast(5.5f).sp
    val lineHSp = (item.sizeSp.coerceIn(6f, 36f) * scale * 1.25f).coerceAtLeast(7f).sp

    val latestOnResizeCol by rememberUpdatedState(onResizeTableCol)
    val latestOnResizeRow by rememberUpdatedState(onResizeTableRow)
    var rowHeightsPx by remember(item.id, rows) { mutableStateOf(List(rows) { 0 }) }

    Box(modifier = Modifier.width(tableWidthDp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .width(tableWidthDp)
                    .border(strokeDp, borderColor)
            ) {
                for (r in 0 until rows) {
                    val isHeader = r == 0 && item.tableHeaderRow
                    val minRowDp = rowMinHeightsPt[r].takeIf { it > 0f }?.let { (it * scale).dp }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (minRowDp != null) Modifier.heightIn(min = minRowDp) else Modifier)
                            .onSizeChanged { sz ->
                                val curr = rowHeightsPx.getOrNull(r) ?: 0
                                if (sz.height > 0 && sz.height != curr) {
                                    rowHeightsPx = rowHeightsPx.toMutableList().also { list ->
                                        if (r < list.size) list[r] = sz.height
                                    }
                                }
                            }
                            .background(if (isHeader) Color(0xFFE2E8F0) else Color.White)
                    ) {
                        for (c in 0 until cols) {
                            val cellText = item.tableCells.getOrNull(r)?.getOrNull(c).orEmpty()
                            Box(
                                modifier = Modifier
                                    .weight(colWeights[c].coerceAtLeast(0.02f))
                                    .then(if (minRowDp != null) Modifier.heightIn(min = minRowDp) else Modifier)
                                    .border(strokeDp * 0.65f, borderColor)
                                    .padding(horizontal = (5f * scale).dp, vertical = (4f * scale).dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cellText.ifEmpty { " " },
                                    fontFamily = fontFamily,
                                    fontSize = fontSp,
                                    lineHeight = lineHSp,
                                    fontWeight = if (isHeader || item.bold) FontWeight.Bold else FontWeight.Normal,
                                    color = borderColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive LTR drag handles for resizing every column divider & every row height
        if (isSelected) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                // Column divider handles along top border (col 0 is rightmost in RTL)
                for (c in 0 until cols - 1) {
                    val leftSumWeight = colWeights.subList(c + 1, cols).sum()
                    val dividerXPx = (tableWidthPx * leftSumWeight).roundToInt()
                    val hitPx = with(density) { 28.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dividerXPx - hitPx / 2, -hitPx / 2) }
                            .size(28.dp)
                            .semantics {
                                contentDescription = "اسحب لتغيير عرض العمود ${c + 1}"
                            }
                            .pointerInput(item.id, c, tableWidthPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    // Moving RIGHT narrows RTL column c and widens column c+1
                                    val deltaFrac = -(dragAmount.x / tableWidthPx)
                                    latestOnResizeCol(c, deltaFrac)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(18.dp)
                                .background(SelectionBlue, RoundedCornerShape(4.dp))
                                .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                        )
                    }
                }

                // Row bottom-border drag handles along left edge
                var runningBottomPx = 0
                val hitPx = with(density) { 28.dp.roundToPx() }
                for (r in 0 until rows) {
                    val rh = rowHeightsPx.getOrNull(r) ?: 0
                    if (rh > 0) {
                        runningBottomPx += rh
                        val yHandlePx = runningBottomPx
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(-hitPx / 2, yHandlePx - hitPx / 2) }
                                .size(28.dp)
                                .semantics {
                                    contentDescription = "اسحب لتغيير ارتفاع الصف ${r + 1}"
                                }
                                .pointerInput(item.id, r, pxPerPt) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val deltaPt = dragAmount.y / pxPerPt
                                        latestOnResizeRow(r, deltaPt)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(8.dp)
                                    .background(SelectionBlue, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasImageContent(
    item: ExamItem,
    paperWidthDpValue: Float,
    isSelected: Boolean,
    onResizeDelta: (Float) -> Unit
) {
    val imageBitmap = remember(item.imagePath) {
        val path = item.imagePath ?: return@remember null
        val file = File(path)
        if (!file.exists()) return@remember null
        try {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    val widthDp = (paperWidthDpValue * item.imageWidthFraction.coerceIn(0.08f, 0.95f)).dp
    val ratio = item.imageAspectRatio.coerceIn(0.25f, 4.0f)

    Box(modifier = Modifier.width(widthDp)) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "صورة مضافة إلى الورقة",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .alpha(item.imageAlpha.coerceIn(0.15f, 1.0f)),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f)
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                Text("صورة", fontSize = 10.sp, color = Color.Gray)
            }
        }

        if (isSelected) {
            ResizeCornerHandle(
                itemId = item.id,
                paperWidthDpValue = paperWidthDpValue,
                contentDescription = "اسحب لتغيير حجم الصورة",
                onResizeDelta = onResizeDelta,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun ResizeCornerHandle(
    itemId: String,
    paperWidthDpValue: Float,
    contentDescription: String,
    onResizeDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(22.dp)
            .background(SelectionBlue, CircleShape)
            .border(1.5.dp, Color.White, CircleShape)
            .pointerInput(itemId, paperWidthDpValue) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val pxPerPaper = (paperWidthDpValue * density).coerceAtLeast(1f)
                    onResizeDelta(dragAmount.x / pxPerPaper)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.OpenWith,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun CanvasFractionContent(
    numerator: String,
    denominator: String,
    scaledSizeSp: Float,
    gapDp: Float,
    bold: Boolean,
    color: Color,
    scale: Float
) {
    val maxChars = maxOf(numerator.length, denominator.length, 1)
    val barWidthDp = ((maxChars * scaledSizeSp * 0.72f) + (10f * scale)).dp
    val compactStyle = TextStyle(
        fontFamily = CairoFontFamily,
        fontSize = scaledSizeSp.sp,
        lineHeight = (scaledSizeSp * 0.88f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        color = color,
        textAlign = TextAlign.Center,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gapDp.coerceIn(-8f * scale, 18f * scale).dp),
        modifier = Modifier.padding(horizontal = (2f * scale).dp)
    ) {
        Text(
            text = numerator.ifBlank { " " },
            style = compactStyle
        )
        HorizontalDivider(
            modifier = Modifier.width(barWidthDp),
            thickness = (1.4f * scale).coerceAtLeast(1f).dp,
            color = color
        )
        Text(
            text = denominator.ifBlank { " " },
            style = compactStyle
        )
    }
}

@Composable
private fun CanvasRootContent(
    radicand: String,
    index: String,
    isArabicRtl: Boolean,
    scaledSizeSp: Float,
    bold: Boolean,
    color: Color,
    scale: Float
) {
    val dir = if (isArabicRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (index.isNotBlank()) {
                Text(
                    text = index,
                    fontFamily = CairoFontFamily,
                    fontSize = (scaledSizeSp * 0.6f).coerceAtLeast(6f).sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(bottom = (8f * scale).dp, end = (1f * scale).dp)
                )
            }
            Box(modifier = Modifier.padding(top = (2f * scale).dp)) {
                val hookWidthDp = (14f * scale).coerceAtLeast(9f).dp
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeW = (1.7f * scale).coerceAtLeast(1.1f).dp.toPx()
                    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val hw = hookWidthDp.toPx()
                    val path = Path()
                    if (isArabicRtl) {
                        val rx = size.width - hw
                        path.moveTo(size.width - 1f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.58f, size.height * 0.56f)
                        path.lineTo(size.width - hw * 0.30f, size.height * 0.90f)
                        path.lineTo(rx, 1.5f)
                        path.lineTo(1.5f, 1.5f)
                    } else {
                        path.moveTo(1f, size.height * 0.56f)
                        path.lineTo(hw * 0.42f, size.height * 0.56f)
                        path.lineTo(hw * 0.68f, size.height * 0.90f)
                        path.lineTo(hw, 1.5f)
                        path.lineTo(size.width - 1.5f, 1.5f)
                    }
                    drawPath(path = path, color = color, style = stroke)
                }
                Text(
                    text = radicand.ifBlank { " " },
                    fontFamily = CairoFontFamily,
                    fontSize = scaledSizeSp.sp,
                    lineHeight = (scaledSizeSp * 1.15f).sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                    color = color,
                    modifier = Modifier.padding(
                        start = (17f * scale).coerceAtLeast(11f).dp,
                        end = (5f * scale).dp,
                        top = (3f * scale).dp,
                        bottom = (1f * scale).dp
                    )
                )
            }
        }
    }
}
