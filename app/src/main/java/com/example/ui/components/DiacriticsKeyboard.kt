package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.ArabicAndMathSymbols
import com.example.util.SymbolItem

private enum class PanelMathTemplate {
    FRACTION,
    MIXED_FRACTION,
    ARABIC_ROOT,
    STANDARD_ROOT,
    LONG_DIVISION
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiacriticsAndSymbolsPanel(
    initialCategoryId: String = "punctuation",
    onSymbolClick: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = ArabicAndMathSymbols.categories
    var selectedCategoryIndex by remember {
        mutableIntStateOf(
            categories.indexOfFirst { it.id == initialCategoryId }.takeIf { it >= 0 } ?: 0
        )
    }

    LaunchedEffect(initialCategoryId) {
        val idx = categories.indexOfFirst { it.id == initialCategoryId }
        if (idx >= 0) {
            selectedCategoryIndex = idx
        }
    }

    var activeTemplate by remember { mutableStateOf<PanelMathTemplate?>(null) }
    var inputA by remember { mutableStateOf("") }
    var inputB by remember { mutableStateOf("") }
    var inputC by remember { mutableStateOf("") }

    activeTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { activeTemplate = null },
            title = {
                Text(
                    when (tpl) {
                        PanelMathTemplate.FRACTION -> "إدراج كسر عمودي مطبوع"
                        PanelMathTemplate.MIXED_FRACTION -> "إدراج عدد كسري (صحيح + كسر)"
                        PanelMathTemplate.ARABIC_ROOT -> "إدراج جذر عربي مع خط علوي"
                        PanelMathTemplate.STANDARD_ROOT -> "إدراج جذر قياسي مع خط علوي"
                        PanelMathTemplate.LONG_DIVISION -> "إدراج قسمة طويلة"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (tpl) {
                        PanelMathTemplate.FRACTION -> {
                            OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("البسط (الأعلى) مثل: ٥") }, singleLine = true)
                            OutlinedTextField(value = inputB, onValueChange = { inputB = it }, label = { Text("المقام (الأسفل) مثل: ١٢") }, singleLine = true)
                        }
                        PanelMathTemplate.MIXED_FRACTION -> {
                            OutlinedTextField(value = inputC, onValueChange = { inputC = it }, label = { Text("العدد الصحيح مثل: ٣") }, singleLine = true)
                            OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("البسط مثل: ٣") }, singleLine = true)
                            OutlinedTextField(value = inputB, onValueChange = { inputB = it }, label = { Text("المقام مثل: ٤") }, singleLine = true)
                        }
                        PanelMathTemplate.ARABIC_ROOT, PanelMathTemplate.STANDARD_ROOT -> {
                            OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("العدد تحت الجذر مثل: ١٩٦") }, singleLine = true)
                            OutlinedTextField(value = inputB, onValueChange = { inputB = it }, label = { Text("دليل الجذر (اختياري مثل: ٣)") }, singleLine = true)
                        }
                        PanelMathTemplate.LONG_DIVISION -> {
                            OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("المقسوم عليه مثل: ٢٥") }, singleLine = true)
                            OutlinedTextField(value = inputB, onValueChange = { inputB = it }, label = { Text("المقسوم مثل: ٥٦٥٠") }, singleLine = true)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val snippet = when (tpl) {
                            PanelMathTemplate.FRACTION -> " \\frac{${inputA.ifBlank { "١" }}}{${inputB.ifBlank { "٢" }}} "
                            PanelMathTemplate.MIXED_FRACTION -> " ${inputC.ifBlank { "١" }} \\frac{${inputA.ifBlank { "١" }}}{${inputB.ifBlank { "٢" }}} "
                            PanelMathTemplate.ARABIC_ROOT -> if (inputB.isBlank()) " \\arsqrt{${inputA.ifBlank { "٢٥" }}} " else " \\arsqrt[${inputB.trim()}]{${inputA.ifBlank { "٢٧" }}} "
                            PanelMathTemplate.STANDARD_ROOT -> if (inputB.isBlank()) " \\sqrt{${inputA.ifBlank { "196" }}} " else " \\sqrt[${inputB.trim()}]{${inputA.ifBlank { "27" }}} "
                            PanelMathTemplate.LONG_DIVISION -> " \\longdiv{${inputA.ifBlank { "٢٥" }}}{${inputB.ifBlank { "٥٦٥٠" }}} "
                        }
                        onSymbolClick(snippet)
                        inputA = ""; inputB = ""; inputC = ""
                        activeTemplate = null
                    }
                ) { Text("إدراج") }
            },
            dismissButton = {
                TextButton(onClick = { activeTemplate = null }) { Text("إلغاء") }
            }
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "لوحة الفواصل والحركات والكسور والرموز",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق اللوحة"
                    )
                }
            }

            // Quick Printed Math Builders (Fractions, Arabic/Standard Roots, Long Division)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { inputA = ""; inputB = ""; activeTemplate = PanelMathTemplate.FRACTION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ كسر عمودي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { inputA = ""; inputB = ""; inputC = ""; activeTemplate = PanelMathTemplate.MIXED_FRACTION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ عدد كسري", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { inputA = ""; inputB = ""; activeTemplate = PanelMathTemplate.ARABIC_ROOT },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ جذر عربي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { inputA = ""; inputB = ""; activeTemplate = PanelMathTemplate.STANDARD_ROOT },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ جذر قياسي", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { inputA = ""; inputB = ""; activeTemplate = PanelMathTemplate.LONG_DIVISION },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ قسمة طويلة", fontSize = 11.sp) }

                OutlinedButton(
                    onClick = { onSymbolClick(" \\box{} ") },
                    modifier = Modifier.height(36.dp)
                ) { Text("+ مربع فراغ", fontSize = 11.sp) }
            }

            // Categories horizontal bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEachIndexed { index, cat ->
                    FilterChip(
                        selected = selectedCategoryIndex == index,
                        onClick = { selectedCategoryIndex = index },
                        label = { Text(cat.titleAr, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Scrollable Symbols grid
            val currentSymbols = categories.getOrNull(selectedCategoryIndex)?.symbols ?: emptyList()
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 210.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 7
            ) {
                currentSymbols.forEach { item ->
                    SymbolButton(
                        item = item,
                        onClick = { onSymbolClick(item.char) }
                    )
                }
            }
        }
    }
}

@Composable
fun SymbolButton(
    item: SymbolItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (item.isDiacritic) "ـ${item.char}" else item.char,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
