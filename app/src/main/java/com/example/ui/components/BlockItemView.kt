package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.TextAlignment
import com.example.ui.theme.CairoFontFamily
import com.example.util.ArabicAndMathSymbols
import com.example.util.MathExpressionEngine

@Composable
fun BlockItemView(
    block: DocumentBlock,
    index: Int,
    isActive: Boolean,
    onActivate: () -> Unit,
    onUpdateText: (String) -> Unit,
    onUpdateSecondaryText: (String) -> Unit,
    onUpdateBlock: (DocumentBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onOpenStyle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateBlock(block.copy(imageUri = uri.toString()))
        }
    }

    val activeBorder = if (isActive) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(0.5.dp, Color.Transparent)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = block.topSpacingDp.dp, bottom = block.bottomSpacingDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onActivate() },
        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.04f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        border = activeBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            // Active block control bar
            if (isActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (block.type) {
                            BlockType.HEADING -> "عنوان رئيسي"
                            BlockType.PARAGRAPH -> "فقرة نصية"
                            BlockType.MATH_FORMULA -> "صيغة رياضية"
                            BlockType.LIST -> "قائمة عناصر"
                            BlockType.TABLE -> "جدول بيانات"
                            BlockType.IMAGE -> "صورة"
                            BlockType.DIVIDER -> "خط فاصل"
                            BlockType.SIGNATURE -> "توقيع واعتماد"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onMoveUp) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "تحريك للأعلى", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onMoveDown) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "تحريك للأسفل", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onOpenStyle) {
                            Icon(Icons.Default.FormatPaint, contentDescription = "تنسيق الخط والألوان", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الكتلة", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Score Badge or Input (aligned to opposite edge like official Iraqi exam sheets)
            if (block.scoreText.isNotBlank() || isActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isActive) {
                        OutlinedTextField(
                            value = block.scoreText,
                            onValueChange = { onUpdateBlock(block.copy(scoreText = it)) },
                            placeholder = { Text("درجة السؤال (مثل: ٢٠ درجة)", fontSize = 11.sp) },
                            textStyle = TextStyle(
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .width(170.dp)
                                .height(48.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                            )
                        )
                    } else if (block.scoreText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = block.scoreText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Block specific renderer
            when (block.type) {
                BlockType.HEADING -> {
                    HeadingBlockEditor(
                        block = block,
                        onActivate = onActivate,
                        onTextChange = onUpdateText
                    )
                }
                BlockType.PARAGRAPH -> {
                    ParagraphBlockEditor(
                        block = block,
                        onActivate = onActivate,
                        onTextChange = onUpdateText
                    )
                }
                BlockType.MATH_FORMULA -> {
                    MathFormulaBlockEditor(
                        block = block,
                        onActivate = onActivate,
                        onFormulaChange = onUpdateText,
                        onSecondaryTextChange = onUpdateSecondaryText
                    )
                }
                BlockType.LIST -> {
                    ListBlockEditor(
                        block = block,
                        onUpdateBlock = onUpdateBlock
                    )
                }
                BlockType.TABLE -> {
                    TableBlockEditor(
                        block = block,
                        onUpdateBlock = onUpdateBlock
                    )
                }
                BlockType.IMAGE -> {
                    ImageBlockEditor(
                        block = block,
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onUpdateBlock = onUpdateBlock
                    )
                }
                BlockType.DIVIDER -> {
                    Divider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                BlockType.SIGNATURE -> {
                    SignatureBlockEditor(
                        block = block,
                        onUpdateBlock = onUpdateBlock
                    )
                }
            }
        }
    }
}

@Composable
fun HeadingBlockEditor(
    block: DocumentBlock,
    onActivate: () -> Unit,
    onTextChange: (String) -> Unit
) {
    val textAlign = when (block.alignment) {
        TextAlignment.START -> TextAlign.Start
        TextAlignment.CENTER -> TextAlign.Center
        TextAlignment.END -> TextAlign.End
        TextAlignment.JUSTIFY -> TextAlign.Justify
    }
    val textColor = try {
        Color(android.graphics.Color.parseColor(block.textColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = block.text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onActivate() },
            placeholder = { Text("اكتب عنوان السؤال هنا...", fontSize = 14.sp) },
            textStyle = TextStyle(
                fontFamily = CairoFontFamily,
                fontSize = block.fontSizeSp.sp,
                fontWeight = if (block.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (block.isItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (block.isUnderline) TextDecoration.Underline else TextDecoration.None,
                textAlign = textAlign,
                color = textColor,
                lineHeight = (block.fontSizeSp + block.lineSpacingExtraSp).sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
        )
        if (MathExpressionEngine.containsMathMarkup(block.text)) {
            Spacer(modifier = Modifier.height(6.dp))
            PrintedMathPreview(
                expressionText = block.text,
                textColor = textColor,
                fontSizeSp = block.fontSizeSp
            )
        }
    }
}

@Composable
fun ParagraphBlockEditor(
    block: DocumentBlock,
    onActivate: () -> Unit,
    onTextChange: (String) -> Unit
) {
    val textAlign = when (block.alignment) {
        TextAlignment.START -> TextAlign.Start
        TextAlignment.CENTER -> TextAlign.Center
        TextAlignment.END -> TextAlign.End
        TextAlignment.JUSTIFY -> TextAlign.Justify
    }
    val textColor = try {
        Color(android.graphics.Color.parseColor(block.textColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.onSurface
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = block.text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onActivate() },
            placeholder = {
                Text(
                    text = "اكتب الأسئلة هنا أو اضغط «إدخال صوتي» أو «رموز الرياضيات»...",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            },
            textStyle = TextStyle(
                fontFamily = CairoFontFamily,
                fontSize = block.fontSizeSp.sp,
                fontWeight = if (block.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (block.isItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (block.isUnderline) TextDecoration.Underline else TextDecoration.None,
                textAlign = textAlign,
                color = textColor,
                lineHeight = (block.fontSizeSp + block.lineSpacingExtraSp).sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        )
        if (MathExpressionEngine.containsMathMarkup(block.text)) {
            Spacer(modifier = Modifier.height(6.dp))
            PrintedMathPreview(
                expressionText = block.text,
                textColor = textColor,
                fontSizeSp = block.fontSizeSp
            )
        }
    }
}

private enum class MathBuilderKind {
    FRACTION,
    MIXED_FRACTION,
    ARABIC_ROOT,
    STANDARD_ROOT,
    LONG_DIVISION
}

@Composable
fun MathFormulaBlockEditor(
    block: DocumentBlock,
    onActivate: () -> Unit,
    onFormulaChange: (String) -> Unit,
    onSecondaryTextChange: (String) -> Unit
) {
    var activeBuilder by remember { mutableStateOf<MathBuilderKind?>(null) }
    var arg1 by remember { mutableStateOf("") }
    var arg2 by remember { mutableStateOf("") }
    var arg3 by remember { mutableStateOf("") }

    activeBuilder?.let { kind ->
        AlertDialog(
            onDismissRequest = { activeBuilder = null },
            title = {
                Text(
                    when (kind) {
                        MathBuilderKind.FRACTION -> "إدراج كسر عمودي مطبوع"
                        MathBuilderKind.MIXED_FRACTION -> "إدراج عدد كسري (صحيح + كسر)"
                        MathBuilderKind.ARABIC_ROOT -> "إدراج جذر عربي مع خط علوي"
                        MathBuilderKind.STANDARD_ROOT -> "إدراج جذر رياضي مع خط علوي"
                        MathBuilderKind.LONG_DIVISION -> "إدراج قسمة طويلة"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (kind) {
                        MathBuilderKind.FRACTION -> {
                            OutlinedTextField(value = arg1, onValueChange = { arg1 = it }, label = { Text("البسط (الأعلى) مثل: ٥") }, singleLine = true)
                            OutlinedTextField(value = arg2, onValueChange = { arg2 = it }, label = { Text("المقام (الأسفل) مثل: ١٢") }, singleLine = true)
                        }
                        MathBuilderKind.MIXED_FRACTION -> {
                            OutlinedTextField(value = arg3, onValueChange = { arg3 = it }, label = { Text("العدد الصحيح مثل: ٣") }, singleLine = true)
                            OutlinedTextField(value = arg1, onValueChange = { arg1 = it }, label = { Text("البسط (الأعلى) مثل: ٣") }, singleLine = true)
                            OutlinedTextField(value = arg2, onValueChange = { arg2 = it }, label = { Text("المقام (الأسفل) مثل: ٤") }, singleLine = true)
                        }
                        MathBuilderKind.ARABIC_ROOT, MathBuilderKind.STANDARD_ROOT -> {
                            OutlinedTextField(value = arg1, onValueChange = { arg1 = it }, label = { Text("العدد أو المقدار تحت الجذر (مثل: ١٩٦)") }, singleLine = true)
                            OutlinedTextField(value = arg2, onValueChange = { arg2 = it }, label = { Text("دليل الجذر (اختياري، مثل: ٣ للتكعيبي)") }, singleLine = true)
                        }
                        MathBuilderKind.LONG_DIVISION -> {
                            OutlinedTextField(value = arg1, onValueChange = { arg1 = it }, label = { Text("المقسوم عليه (يسار) مثل: ٢٥") }, singleLine = true)
                            OutlinedTextField(value = arg2, onValueChange = { arg2 = it }, label = { Text("المقسوم (داخل القسمة) مثل: ٥٦٥٠") }, singleLine = true)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val snippet = when (kind) {
                            MathBuilderKind.FRACTION -> "\\frac{${arg1.ifBlank { "١" }}}{${arg2.ifBlank { "٢" }}}"
                            MathBuilderKind.MIXED_FRACTION -> "${arg3.ifBlank { "١" }} \\frac{${arg1.ifBlank { "١" }}}{${arg2.ifBlank { "٢" }}}"
                            MathBuilderKind.ARABIC_ROOT -> if (arg2.isBlank()) "\\arsqrt{${arg1.ifBlank { "٢٥" }}}" else "\\arsqrt[${arg2.trim()}]{${arg1.ifBlank { "٢٧" }}}"
                            MathBuilderKind.STANDARD_ROOT -> if (arg2.isBlank()) "\\sqrt{${arg1.ifBlank { "196" }}}" else "\\sqrt[${arg2.trim()}]{${arg1.ifBlank { "27" }}}"
                            MathBuilderKind.LONG_DIVISION -> "\\longdiv{${arg1.ifBlank { "٢٥" }}}{${arg2.ifBlank { "٥٦٥٠" }}}"
                        }
                        val updated = if (block.text.isBlank()) snippet else "${block.text} $snippet"
                        onFormulaChange(updated)
                        arg1 = ""; arg2 = ""; arg3 = ""
                        activeBuilder = null
                    }
                ) {
                    Text("إدراج")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeBuilder = null }) { Text("إلغاء") }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "معادلة / كسر عمودي / جذر مطبوع:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Quick visual builder chips (no manual coding needed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { arg1 = ""; arg2 = ""; activeBuilder = MathBuilderKind.FRACTION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ كسر عمودي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { arg1 = ""; arg2 = ""; arg3 = ""; activeBuilder = MathBuilderKind.MIXED_FRACTION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ عدد كسري", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { arg1 = ""; arg2 = ""; activeBuilder = MathBuilderKind.ARABIC_ROOT },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ جذر عربي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { arg1 = ""; arg2 = ""; activeBuilder = MathBuilderKind.STANDARD_ROOT },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ جذر قياسي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { arg1 = ""; arg2 = ""; activeBuilder = MathBuilderKind.LONG_DIVISION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ قسمة طويلة", fontSize = 11.sp) }
            }

            if (block.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                PrintedMathPreview(
                    expressionText = block.text,
                    textColor = Color(0xFF0F172A),
                    fontSizeSp = block.fontSizeSp.coerceAtLeast(16)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = block.text,
                onValueChange = onFormulaChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onActivate() },
                textStyle = TextStyle(
                    fontFamily = CairoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                ),
                placeholder = { Text("استخدم الأزرار أعلاه لإضافة كسور عمودية أو جذور أو قسمة طويلة") }
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = block.secondaryText,
                onValueChange = onSecondaryTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onActivate() },
                textStyle = TextStyle(
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                placeholder = { Text("نص السؤال أو الشرح المرافق (اختياري)...") }
            )
        }
    }
}

@Composable
fun ListBlockEditor(
    block: DocumentBlock,
    onUpdateBlock: (DocumentBlock) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "نوع القائمة: ${if (block.listType == "NUMBERED_AR") "أرقام عربية (١، ٢)" else if (block.listType == "NUMBERED_EN") "أرقام إنجليزية (1, 2)" else "نقطية (•)"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Row {
                OutlinedButton(
                    onClick = {
                        val nextType = when (block.listType) {
                            "BULLET" -> "NUMBERED_AR"
                            "NUMBERED_AR" -> "NUMBERED_EN"
                            else -> "BULLET"
                        }
                        onUpdateBlock(block.copy(listType = nextType))
                    },
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("تبديل الترقيم", fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        block.listItems.forEachIndexed { itemIdx, itemText ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val prefix = when (block.listType) {
                    "NUMBERED_AR" -> "${ArabicAndMathSymbols.toArabicNumerals((itemIdx + 1).toString())})"
                    "NUMBERED_EN" -> "${itemIdx + 1})"
                    else -> "•"
                }
                Text(
                    text = prefix,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(28.dp)
                )
                OutlinedTextField(
                    value = itemText,
                    onValueChange = { newText ->
                        val updated = block.listItems.toMutableList()
                        updated[itemIdx] = newText
                        onUpdateBlock(block.copy(listItems = updated))
                    },
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 15.sp)
                )
                IconButton(
                    onClick = {
                        val updated = block.listItems.toMutableList()
                        if (updated.size > 1) {
                            updated.removeAt(itemIdx)
                            onUpdateBlock(block.copy(listItems = updated))
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "حذف عنصر", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        OutlinedButton(
            onClick = {
                val updated = block.listItems.toMutableList()
                updated.add("عنصر جديد")
                onUpdateBlock(block.copy(listItems = updated))
            },
            modifier = Modifier
                .padding(top = 4.dp)
                .height(34.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("إضافة عنصر للقائمة", fontSize = 12.sp)
        }
    }
}

@Composable
fun TableBlockEditor(
    block: DocumentBlock,
    onUpdateBlock: (DocumentBlock) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "جدول البيانات (قابل للتعديل):",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))

        // Table headers row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            block.tableHeaders.forEachIndexed { hIdx, headerText ->
                OutlinedTextField(
                    value = headerText,
                    onValueChange = { newH ->
                        val updated = block.tableHeaders.toMutableList()
                        updated[hIdx] = newH
                        onUpdateBlock(block.copy(tableHeaders = updated))
                    },
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                )
            }
        }

        // Table data rows
        block.tableRows.forEachIndexed { rIdx, rowList ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowList.forEachIndexed { cIdx, cellText ->
                    OutlinedTextField(
                        value = cellText,
                        onValueChange = { newCell ->
                            val updatedRows = block.tableRows.map { it.toMutableList() }.toMutableList()
                            if (rIdx in updatedRows.indices && cIdx in updatedRows[rIdx].indices) {
                                updatedRows[rIdx][cIdx] = newCell
                                onUpdateBlock(block.copy(tableRows = updatedRows))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(fontFamily = CairoFontFamily, fontSize = 12.sp, textAlign = TextAlign.Center)
                    )
                }
                IconButton(
                    onClick = {
                        val updatedRows = block.tableRows.toMutableList()
                        if (updatedRows.size > 1) {
                            updatedRows.removeAt(rIdx)
                            onUpdateBlock(block.copy(tableRows = updatedRows))
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "حذف صف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val updatedRows = block.tableRows.map { it.toMutableList() }.toMutableList()
                    val newRow = List(block.tableHeaders.size) { "..." }
                    updatedRows.add(newRow.toMutableList())
                    onUpdateBlock(block.copy(tableRows = updatedRows))
                },
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة صف جديد", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ImageBlockEditor(
    block: DocumentBlock,
    onPickImage: () -> Unit,
    onUpdateBlock: (DocumentBlock) -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(block.imageUri) {
        if (!block.imageUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(block.imageUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "صورة المستند أو المسألة",
                modifier = Modifier
                    .fillMaxWidth(block.imageWidthPercent / 100f)
                    .height(180.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Size toggle (50%, 75%, 100%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("حجم العرض: ", fontSize = 12.sp)
                listOf(50, 75, 100).forEach { pct ->
                    OutlinedButton(
                        onClick = { onUpdateBlock(block.copy(imageWidthPercent = pct)) },
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .height(30.dp)
                    ) {
                        Text("$pct%", fontSize = 11.sp, fontWeight = if (block.imageWidthPercent == pct) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("تغيير الصورة", fontSize = 11.sp)
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPickImage() },
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط لاختيار صورة من جهازك وإدراجها هنا",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun SignatureBlockEditor(
    block: DocumentBlock,
    onUpdateBlock: (DocumentBlock) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "تذييل التواقيع أسفل الأسئلة (يمين: المعلم العضو • يسار: معلم المادة):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            // In RTL app layout, first item is Right side, second item is Left side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = block.signatureRole,
                    onValueChange = { onUpdateBlock(block.copy(signatureRole = it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("الجهة اليمين", fontSize = 10.sp) },
                    placeholder = { Text("المعلم العضو") },
                    textStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
                OutlinedTextField(
                    value = block.signatureName,
                    onValueChange = { onUpdateBlock(block.copy(signatureName = it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("الجهة اليسار", fontSize = 10.sp) },
                    placeholder = { Text("معلم المادة") },
                    textStyle = TextStyle(
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}
