package com.example.canvas

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropDragTarget {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

@Composable
fun ImageCropDialog(
    sourcePath: String,
    title: String = "حدد الجزء المطلوب من الصورة كسؤال",
    onConfirmCrop: (cropRect: NormalizedCropRect, insertWidthFraction: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember(sourcePath) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(sourcePath) { mutableStateOf(true) }
    var cropRect by remember(sourcePath) {
        mutableStateOf(NormalizedCropRect(left = 0.06f, top = 0.14f, right = 0.94f, bottom = 0.62f))
    }
    var insertWidthFrac by remember { mutableFloatStateOf(0.82f) }

    LaunchedEffect(sourcePath) {
        isLoading = true
        val bmp = withContext(Dispatchers.IO) {
            ExamCanvasRepository(context).decodeOrientedBitmap(File(sourcePath), maxDimensionPx = 1400)
        }
        previewBitmap = bmp
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Crop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "اسحب الزوايا الأربع لتحديد السؤال أو الرسم، أو اسحب وسط المربع لتحريكه.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Interactive crop canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(color = Color.White)
                        }
                        previewBitmap == null -> {
                            Text("تعذّر تحميل الصورة للقص", color = Color.White, fontSize = 13.sp)
                        }
                        else -> {
                            val bmp = previewBitmap!!
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            var dragTarget by remember { mutableStateOf(CropDragTarget.NONE) }
                            var latestRect by remember { mutableStateOf(cropRect) }
                            latestRect = cropRect

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(bmp) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val fit = computeFitRect(size.width.toFloat(), size.height.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                                                val r = latestRect
                                                val lx = fit.left + r.left * fit.width
                                                val ty = fit.top + r.top * fit.height
                                                val rx = fit.left + r.right * fit.width
                                                val by = fit.top + r.bottom * fit.height
                                                val hit = 44.dp.toPx()

                                                dragTarget = when {
                                                    near(start, Offset(lx, ty), hit) -> CropDragTarget.TOP_LEFT
                                                    near(start, Offset(rx, ty), hit) -> CropDragTarget.TOP_RIGHT
                                                    near(start, Offset(lx, by), hit) -> CropDragTarget.BOTTOM_LEFT
                                                    near(start, Offset(rx, by), hit) -> CropDragTarget.BOTTOM_RIGHT
                                                    start.x in lx..rx && start.y in ty..by -> CropDragTarget.MOVE
                                                    else -> CropDragTarget.NONE
                                                }
                                            },
                                            onDragEnd = { dragTarget = CropDragTarget.NONE },
                                            onDragCancel = { dragTarget = CropDragTarget.NONE },
                                            onDrag = { change, dragAmount ->
                                                if (dragTarget == CropDragTarget.NONE) return@detectDragGestures
                                                change.consume()
                                                val fit = computeFitRect(size.width.toFloat(), size.height.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                                                if (fit.width <= 1f || fit.height <= 1f) return@detectDragGestures
                                                val dx = dragAmount.x / fit.width
                                                val dy = dragAmount.y / fit.height
                                                val r = latestRect
                                                cropRect = when (dragTarget) {
                                                    CropDragTarget.MOVE -> {
                                                        val w = r.width
                                                        val h = r.height
                                                        val nl = (r.left + dx).coerceIn(0f, 1f - w)
                                                        val nt = (r.top + dy).coerceIn(0f, 1f - h)
                                                        NormalizedCropRect(nl, nt, nl + w, nt + h)
                                                    }
                                                    CropDragTarget.TOP_LEFT -> NormalizedCropRect(
                                                        left = (r.left + dx).coerceIn(0f, r.right - 0.08f),
                                                        top = (r.top + dy).coerceIn(0f, r.bottom - 0.08f),
                                                        right = r.right,
                                                        bottom = r.bottom
                                                    )
                                                    CropDragTarget.TOP_RIGHT -> NormalizedCropRect(
                                                        left = r.left,
                                                        top = (r.top + dy).coerceIn(0f, r.bottom - 0.08f),
                                                        right = (r.right + dx).coerceIn(r.left + 0.08f, 1f),
                                                        bottom = r.bottom
                                                    )
                                                    CropDragTarget.BOTTOM_LEFT -> NormalizedCropRect(
                                                        left = (r.left + dx).coerceIn(0f, r.right - 0.08f),
                                                        top = r.top,
                                                        right = r.right,
                                                        bottom = (r.bottom + dy).coerceIn(r.top + 0.08f, 1f)
                                                    )
                                                    CropDragTarget.BOTTOM_RIGHT -> NormalizedCropRect(
                                                        left = r.left,
                                                        top = r.top,
                                                        right = (r.right + dx).coerceIn(r.left + 0.08f, 1f),
                                                        bottom = (r.bottom + dy).coerceIn(r.top + 0.08f, 1f)
                                                    )
                                                    CropDragTarget.NONE -> r
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val fit = computeFitRect(size.width, size.height, bmp.width.toFloat(), bmp.height.toFloat())
                                drawImage(
                                    image = imageBitmap,
                                    dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()),
                                    dstSize = IntSize(fit.width.roundToInt(), fit.height.roundToInt())
                                )

                                val lx = fit.left + cropRect.left * fit.width
                                val ty = fit.top + cropRect.top * fit.height
                                val rx = fit.left + cropRect.right * fit.width
                                val by = fit.top + cropRect.bottom * fit.height
                                val cw = (rx - lx).coerceAtLeast(1f)
                                val ch = (by - ty).coerceAtLeast(1f)

                                // Dark scrim outside the selection
                                val scrim = Color.Black.copy(alpha = 0.56f)
                                drawRect(scrim, Offset(fit.left, fit.top), Size(fit.width, (ty - fit.top).coerceAtLeast(0f)))
                                drawRect(scrim, Offset(fit.left, by), Size(fit.width, (fit.bottom - by).coerceAtLeast(0f)))
                                drawRect(scrim, Offset(fit.left, ty), Size((lx - fit.left).coerceAtLeast(0f), ch))
                                drawRect(scrim, Offset(rx, ty), Size((fit.right - rx).coerceAtLeast(0f), ch))

                                // Rule-of-thirds subtle grid
                                val gridColor = Color.White.copy(alpha = 0.40f)
                                drawLine(gridColor, Offset(lx + cw / 3f, ty), Offset(lx + cw / 3f, by), 1f)
                                drawLine(gridColor, Offset(lx + cw * 2f / 3f, ty), Offset(lx + cw * 2f / 3f, by), 1f)
                                drawLine(gridColor, Offset(lx, ty + ch / 3f), Offset(rx, ty + ch / 3f), 1f)
                                drawLine(gridColor, Offset(lx, ty + ch * 2f / 3f), Offset(rx, ty + ch * 2f / 3f), 1f)

                                // Selection frame border
                                drawRect(
                                    color = Color(0xFF60A5FA),
                                    topLeft = Offset(lx, ty),
                                    size = Size(cw, ch),
                                    style = Stroke(width = 2.6.dp.toPx())
                                )

                                // Bright corner handles
                                val handleR = 10.dp.toPx()
                                listOf(
                                    Offset(lx, ty),
                                    Offset(rx, ty),
                                    Offset(lx, by),
                                    Offset(rx, by)
                                ).forEach { corner ->
                                    drawCircle(Color(0xFF1D4ED8), handleR, corner)
                                    drawCircle(Color.White, handleR, corner, style = Stroke(width = 2.dp.toPx()))
                                }
                            }
                        }
                    }
                }

                // Quick selection presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = { cropRect = NormalizedCropRect(0f, 0f, 1f, 1f) }) {
                        Text("تحديد الكل", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { cropRect = NormalizedCropRect(0.03f, 0.03f, 0.97f, 0.50f) }) {
                        Text("النصف العلوي", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { cropRect = NormalizedCropRect(0.03f, 0.50f, 0.97f, 0.97f) }) {
                        Text("النصف السفلي", fontSize = 12.sp)
                    }
                }

                Column {
                    Text(
                        text = "عرض السؤال داخل الورقة: ${(insertWidthFrac * 100).roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = insertWidthFrac,
                        onValueChange = { insertWidthFrac = it },
                        valueRange = 0.20f..0.92f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onConfirmCrop(cropRect.clamped(), insertWidthFrac) },
                        enabled = previewBitmap != null && !isLoading,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_crop_question_button")
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إدراج الجزء المحدد", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class FitBox(val left: Float, val top: Float, val width: Float, val height: Float) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

private fun computeFitRect(containerW: Float, containerH: Float, imgW: Float, imgH: Float): FitBox {
    if (containerW <= 0f || containerH <= 0f || imgW <= 0f || imgH <= 0f) {
        return FitBox(0f, 0f, 1f, 1f)
    }
    val scale = min(containerW / imgW, containerH / imgH)
    val w = imgW * scale
    val h = imgH * scale
    return FitBox(
        left = (containerW - w) / 2f,
        top = (containerH - h) / 2f,
        width = w,
        height = h
    )
}

private fun near(a: Offset, b: Offset, thresholdPx: Float): Boolean {
    return abs(a.x - b.x) <= thresholdPx && abs(a.y - b.y) <= thresholdPx
}
