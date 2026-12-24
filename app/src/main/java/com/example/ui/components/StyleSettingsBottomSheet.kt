package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DocumentBlock
import com.example.data.model.TextAlignment

@Composable
fun StyleSettingsBottomSheet(
    block: DocumentBlock,
    onUpdateStyle: (
        fontSizeSp: Int?,
        isBold: Boolean?,
        isItalic: Boolean?,
        isUnderline: Boolean?,
        alignment: TextAlignment?,
        textColorHex: String?,
        lineSpacingExtraSp: Int?,
        topSpacingDp: Int?,
        bottomSpacingDp: Int?
    ) -> Unit,
    onConvertNumerals: (toArabic: Boolean, entireDoc: Boolean) -> Unit,
    onClose: () -> Unit
) {
    val colors = listOf(
        "#0F172A", // Dark Slate
        "#1E3A8A", // Royal Blue
        "#D97706", // Amber
        "#059669", // Emerald
        "#E11D48", // Rose Red
        "#7C3AED", // Violet
        "#475569", // Medium Slate
        "#0891B2"  // Cyan
    )

    val fontSizes = listOf(12, 14, 16, 18, 20, 22, 24, 28, 32)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنسيق الخط والألوان والمحاذاة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Text Styles: Bold, Italic, Underline & Alignment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Style Toggles
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Bold
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.isBold) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, !block.isBold, null, null, null, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatBold,
                            contentDescription = "عريض",
                            tint = if (block.isBold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Italic
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.isItalic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, !block.isItalic, null, null, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatItalic,
                            contentDescription = "مائل",
                            tint = if (block.isItalic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Underline
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.isUnderline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, null, !block.isUnderline, null, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatUnderlined,
                            contentDescription = "تسطير",
                            tint = if (block.isUnderline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Alignments
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Right / Start (Arabic RTL default)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.alignment == TextAlignment.START) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, null, null, TextAlignment.START, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignRight,
                            contentDescription = "محاذاة لليمين",
                            tint = if (block.alignment == TextAlignment.START) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Center
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.alignment == TextAlignment.CENTER) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, null, null, TextAlignment.CENTER, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignCenter,
                            contentDescription = "توسيط",
                            tint = if (block.alignment == TextAlignment.CENTER) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Left / End
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.alignment == TextAlignment.END) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, null, null, TextAlignment.END, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignLeft,
                            contentDescription = "محاذاة لليسار",
                            tint = if (block.alignment == TextAlignment.END) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Justify
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (block.alignment == TextAlignment.JUSTIFY) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(null, null, null, null, TextAlignment.JUSTIFY, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignJustify,
                            contentDescription = "ضبط النص",
                            tint = if (block.alignment == TextAlignment.JUSTIFY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Font Size Horizontal Selector
            Text(
                text = "حجم الخط (${block.fontSizeSp} pt):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fontSizes.forEach { size ->
                    val isSelected = block.fontSizeSp == size
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onUpdateStyle(size, null, null, null, null, null, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$size",
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Line Spacing & Vertical Block Spacing Controls (الأعلى / الأسفل)
            Text(
                text = "تباعد الأسطر والمسافة للأعلى والأسفل:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))

            SpacingStepperRow(
                label = "تباعد الأسطر",
                valueLabel = "${block.lineSpacingExtraSp} pt",
                onDecrease = {
                    onUpdateStyle(null, null, null, null, null, null, (block.lineSpacingExtraSp - 2).coerceAtLeast(0), null, null)
                },
                onIncrease = {
                    onUpdateStyle(null, null, null, null, null, null, (block.lineSpacingExtraSp + 2).coerceAtMost(36), null, null)
                }
            )
            SpacingStepperRow(
                label = "التباعد للأعلى",
                valueLabel = "${block.topSpacingDp} dp",
                onDecrease = {
                    onUpdateStyle(null, null, null, null, null, null, null, (block.topSpacingDp - 4).coerceAtLeast(0), null)
                },
                onIncrease = {
                    onUpdateStyle(null, null, null, null, null, null, null, (block.topSpacingDp + 4).coerceAtMost(60), null)
                }
            )
            SpacingStepperRow(
                label = "التباعد للأسفل",
                valueLabel = "${block.bottomSpacingDp} dp",
                onDecrease = {
                    onUpdateStyle(null, null, null, null, null, null, null, null, (block.bottomSpacingDp - 4).coerceAtLeast(0))
                },
                onIncrease = {
                    onUpdateStyle(null, null, null, null, null, null, null, null, (block.bottomSpacingDp + 4).coerceAtMost(60))
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Text Color Palette
            Text(
                text = "لون الخط:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colors.forEach { hex ->
                    val color = Color(android.graphics.Color.parseColor(hex))
                    val isSelected = block.textColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.LightGray,
                                shape = CircleShape
                            )
                            .clickable { onUpdateStyle(null, null, null, null, null, hex, null, null, null) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Numeral Conversion Tools
            Text(
                text = "تحويل الأرقام (عربي / إنجليزي):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onConvertNumerals(true, false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("أرقام عربية (٠-٩)", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { onConvertNumerals(false, false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("أرقام إنجليزية (0-9)", fontSize = 11.sp)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onConvertNumerals(true, true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("كل المستند (٠-٩)", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { onConvertNumerals(false, true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("كل المستند (0-9)", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SpacingStepperRow(
    label: String,
    valueLabel: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(onClick = onDecrease) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "تقليل $label",
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            FilledTonalIconButton(onClick = onIncrease) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "زيادة $label",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
