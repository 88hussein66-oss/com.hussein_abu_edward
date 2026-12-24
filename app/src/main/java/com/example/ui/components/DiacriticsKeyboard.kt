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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.util.ArabicAndMathSymbols
import com.example.util.SymbolItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiacriticsAndSymbolsPanel(
    initialCategoryId: String = "diacritics",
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
                    text = "لوحة الحركات والفواصل والكسور والرموز",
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

            // Direct Word-style 1-tap Math Inserters (immediately inserts interactive stacked fraction/root/division at cursor!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onSymbolClick("\\frac{}{}") },
                    modifier = Modifier.height(40.dp)
                ) { Text("+ كسر عمودي", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                OutlinedButton(
                    onClick = { onSymbolClick("\\arsqrt{}") },
                    modifier = Modifier.height(40.dp)
                ) { Text("+ جذر عربي", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                OutlinedButton(
                    onClick = { onSymbolClick("\\sqrt{}") },
                    modifier = Modifier.height(40.dp)
                ) { Text("+ جذر قياسي", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                OutlinedButton(
                    onClick = { onSymbolClick("\\longdiv{}{}") },
                    modifier = Modifier.height(40.dp)
                ) { Text("+ قسمة طويلة", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                OutlinedButton(
                    onClick = { onSymbolClick("\\box{}") },
                    modifier = Modifier.height(40.dp)
                ) { Text("+ مربع فراغ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
    val shortName = item.labelAr.substringBefore(" (").trim()
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = if (item.isDiacritic) 64.dp else 48.dp)
            .height(if (item.isDiacritic) 54.dp else 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (item.isDiacritic) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "ب${item.char}",
                    fontFamily = CairoFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = shortName,
                    fontFamily = CairoFontFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Text(
                text = item.char,
                fontFamily = CairoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
