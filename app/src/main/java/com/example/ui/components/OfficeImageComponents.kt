package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DocumentBlock
import com.example.data.model.TextAlignment
import kotlin.math.roundToInt

@Composable
fun rememberDecodedBitmap(uriString: String?): Pair<ImageBitmap?, Float> {
    val context = LocalContext.current
    val bmp: Bitmap? = remember(uriString) {
        if (!uriString.isNullOrBlank()) {
            try {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }
    val aspectRatio = remember(bmp) {
        if (bmp != null && bmp.height > 0) {
            (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.25f, 4.0f)
        } else {
            1.4f
        }
    }
    val imageBitmap = remember(bmp) { bmp?.asImageBitmap() }
    return imageBitmap to aspectRatio
}

@Composable
fun FloatingPaperImageItem(
    block: DocumentBlock,
    paperWidthPx: Int,
    paperHeightPx: Int,
    showBitmapOnly: Boolean,
    showHandlesOnly: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdateBlock: (DocumentBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    val (imageBitmap, aspectRatio) = rememberDecodedBitmap(block.imageUri)
    if (imageBitmap == null || paperWidthPx <= 0) return

    val density = LocalDensity.current
    val latestBlock by rememberUpdatedState(block)

    val imgWidthPx = (paperWidthPx * (block.imageWidthPercent.coerceIn(15, 100) / 100f)).roundToInt().coerceAtLeast(48)
    val imgWidthDp = with(density) { imgWidthPx.toDp() }
    val computedHeightDp = if (block.imageHeightDp > 0) {
        block.imageHeightDp.dp
    } else {
        imgWidthDp / aspectRatio
    }

    val maxXPx = (paperWidthPx - imgWidthPx).coerceAtLeast(0)
    val xPx = (maxXPx * block.imageOffsetXPercent.coerceIn(0f, 1f)).roundToInt()
    val yPx = with(density) { block.imageOffsetYDp.dp.roundToPx() }
        .coerceIn(0, (paperHeightPx - 48).coerceAtLeast(0))

    Box(
        modifier = modifier
            .offset { IntOffset(xPx, yPx) }
            .width(imgWidthDp)
            .height(computedHeightDp)
    ) {
        if (!showHandlesOnly) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "صورة في المستند",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(computedHeightDp)
                    .alpha(block.imageAlpha.coerceIn(0.15f, 1f))
                    .then(
                        if (!showBitmapOnly) {
                            Modifier.clickable { onSelect() }
                        } else Modifier
                    ),
                contentScale = if (block.imageHeightDp > 0) ContentScale.FillBounds else ContentScale.Fit
            )
        }

        if (!showBitmapOnly && isSelected) {
            // MS Office interactive drag & resize frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(computedHeightDp)
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                    .pointerInput(block.id, paperWidthPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val curr = latestBlock
                            val wPx = (paperWidthPx * (curr.imageWidthPercent.coerceIn(15, 100) / 100f)).coerceAtLeast(48f)
                            val availX = (paperWidthPx - wPx).coerceAtLeast(1f)
                            val deltaXFrac = dragAmount.x / availX
                            val deltaYDp = with(density) { dragAmount.y.toDp().value }
                            onUpdateBlock(
                                curr.copy(
                                    imageOffsetXPercent = (curr.imageOffsetXPercent + deltaXFrac).coerceIn(0f, 1f),
                                    imageOffsetYDp = (curr.imageOffsetYDp + deltaYDp).coerceAtLeast(0f)
                                )
                            )
                        }
                    }
            ) {
                // Move badge top-start
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.OpenWith,
                            contentDescription = "اسحب لتحريك الصورة",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (block.imageWrapMode == "BEHIND_TEXT") "خلف النص" else "أمام النص",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Bottom-end flexible resize corner handle
                var dragWidthAcc by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .pointerInput(block.id, paperWidthPx) {
                            detectDragGestures(
                                onDragStart = { dragWidthAcc = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val curr = latestBlock
                                    val pctDelta = (dragAmount.x / paperWidthPx.coerceAtLeast(1)) * 100f
                                    val newWidthPct = (curr.imageWidthPercent + pctDelta).roundToInt().coerceIn(15, 100)
                                    val newHeightDp = if (curr.imageHeightDp > 0) {
                                        (curr.imageHeightDp + with(density) { dragAmount.y.toDp().value }.roundToInt()).coerceIn(36, 520)
                                    } else 0
                                    onUpdateBlock(
                                        curr.copy(
                                            imageWidthPercent = newWidthPct,
                                            imageHeightDp = newHeightDp
                                        )
                                    )
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.OpenWith,
                        contentDescription = "اسحب لتغيير حجم الصورة",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OfficeImageControlsPanel(
    block: DocumentBlock,
    onPickImage: () -> Unit,
    onUpdateBlock: (DocumentBlock) -> Unit,
    onDelete: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "تنسيق الصورة (وضع Office)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onPickImage) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (block.imageUri.isNullOrBlank()) "اختيار صورة" else "تغيير الصورة", fontSize = 11.sp)
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الصورة", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (onClose != null) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق التحكم")
                        }
                    }
                }
            }

            // Text Wrapping / Layer mode (MS Office style)
            Text("موقع الصورة بالنسبة للنص:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = block.imageWrapMode == "INLINE",
                    onClick = { onUpdateBlock(block.copy(imageWrapMode = "INLINE", imageAlpha = 1f)) },
                    leadingIcon = { Icon(Icons.Default.ViewStream, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("ضمن النص", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = block.imageWrapMode == "BEHIND_TEXT",
                    onClick = {
                        val nextAlpha = if (block.imageAlpha >= 0.99f) 0.45f else block.imageAlpha
                        onUpdateBlock(block.copy(imageWrapMode = "BEHIND_TEXT", imageAlpha = nextAlpha))
                    },
                    leadingIcon = { Icon(Icons.Default.FlipToBack, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("خلف النص", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = block.imageWrapMode == "IN_FRONT_OF_TEXT",
                    onClick = { onUpdateBlock(block.copy(imageWrapMode = "IN_FRONT_OF_TEXT", imageAlpha = 1f)) },
                    leadingIcon = { Icon(Icons.Default.FlipToFront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("أمام النص", fontSize = 11.sp) }
                )
            }

            // Flexible Size Slider + +/- steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الحجم (${block.imageWidthPercent}%):", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                IconButton(
                    onClick = {
                        onUpdateBlock(block.copy(imageWidthPercent = (block.imageWidthPercent - 5).coerceAtLeast(15)))
                    }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "تصغير الصورة")
                }
                Slider(
                    value = block.imageWidthPercent.toFloat(),
                    onValueChange = { onUpdateBlock(block.copy(imageWidthPercent = it.roundToInt().coerceIn(15, 100))) },
                    valueRange = 15f..100f,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onUpdateBlock(block.copy(imageWidthPercent = (block.imageWidthPercent + 5).coerceAtMost(100)))
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "تكبير الصورة")
                }
            }

            // Custom Height Toggle / Slider (Auto Aspect vs Stretch)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الارتفاع:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = block.imageHeightDp == 0,
                    onClick = { onUpdateBlock(block.copy(imageHeightDp = 0)) },
                    label = { Text("تلقائي (متناسب)", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = block.imageHeightDp > 0,
                    onClick = {
                        if (block.imageHeightDp == 0) {
                            onUpdateBlock(block.copy(imageHeightDp = 150))
                        }
                    },
                    label = { Text(if (block.imageHeightDp > 0) "حر (${block.imageHeightDp}dp)" else "ارتفاع حر", fontSize = 11.sp) }
                )
            }
            if (block.imageHeightDp > 0) {
                Slider(
                    value = block.imageHeightDp.toFloat(),
                    onValueChange = { onUpdateBlock(block.copy(imageHeightDp = it.roundToInt().coerceIn(40, 480))) },
                    valueRange = 40f..480f,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Position Controls
            if (block.imageWrapMode == "INLINE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الموضع:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = block.alignment == TextAlignment.START,
                        onClick = { onUpdateBlock(block.copy(alignment = TextAlignment.START)) },
                        label = { Text("يمين", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = block.alignment == TextAlignment.CENTER,
                        onClick = { onUpdateBlock(block.copy(alignment = TextAlignment.CENTER)) },
                        label = { Text("وسط", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = block.alignment == TextAlignment.END,
                        onClick = { onUpdateBlock(block.copy(alignment = TextAlignment.END)) },
                        label = { Text("يسار", fontSize = 11.sp) }
                    )
                }
            } else {
                // Floating layer position nudge & opacity controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تحريك المكان (أو اسحب الصورة):", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row {
                        IconButton(
                            onClick = {
                                onUpdateBlock(block.copy(imageOffsetXPercent = (block.imageOffsetXPercent + 0.08f).coerceIn(0f, 1f)))
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "تحريك لليمين")
                        }
                        IconButton(
                            onClick = {
                                onUpdateBlock(block.copy(imageOffsetXPercent = (block.imageOffsetXPercent - 0.08f).coerceIn(0f, 1f)))
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "تحريك لليسار")
                        }
                        IconButton(
                            onClick = {
                                onUpdateBlock(block.copy(imageOffsetYDp = (block.imageOffsetYDp - 16f).coerceAtLeast(0f)))
                            }
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "تحريك للأعلى")
                        }
                        IconButton(
                            onClick = {
                                onUpdateBlock(block.copy(imageOffsetYDp = (block.imageOffsetYDp + 16f).coerceAtMost(900f)))
                            }
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "تحريك للأسفل")
                        }
                    }
                }

                // Opacity slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الشفافية (${(block.imageAlpha * 100).roundToInt()}%):", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = block.imageAlpha,
                        onValueChange = { onUpdateBlock(block.copy(imageAlpha = it.coerceIn(0.15f, 1f))) },
                        valueRange = 0.15f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
