package com.example.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.CairoFontFamily
import kotlinx.coroutines.launch

@Composable
fun WebMediaPickerDialog(
    onInsertDownloadedImage: (bytes: ByteArray, extension: String, title: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Images, 1 = Shapes, 2 = Direct URL
    var searchQuery by remember { mutableStateOf("") }
    var directUrl by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WebMediaResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }

    fun runSearch(queryToRun: String, category: WebMediaCategory) {
        val clean = queryToRun.trim()
        if (clean.isEmpty()) {
            errorMessage = "اكتب كلمة بحث أو اختر أحد الاقتراحات الجاهزة."
            return
        }
        isSearching = true
        hasSearched = true
        errorMessage = null
        scope.launch {
            val res = WebMediaRepository.search(clean, category)
            isSearching = false
            res.onSuccess { list ->
                results = list
                if (list.isEmpty()) {
                    errorMessage = "لم يتم العثور على نتائج مطابقة — جرّب كلمة بحث باللغة الإنكليزية أو اقتراحاً آخر."
                }
            }.onFailure { err ->
                results = emptyList()
                errorMessage = err.message ?: "تعذّر البحث الآن."
            }
        }
    }

    fun downloadAndInsert(url: String, title: String) {
        if (isDownloading) return
        isDownloading = true
        errorMessage = null
        scope.launch {
            val res = WebMediaRepository.downloadImageBytes(url)
            isDownloading = false
            res.onSuccess { (bytes, ext) ->
                onInsertDownloadedImage(bytes, ext, title)
                onDismiss()
            }.onFailure { err ->
                errorMessage = err.message ?: "تعذّر تحميل الصورة."
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(min = 420.dp, max = 760.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إضافة صور وأشكال من الإنترنت",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "ابحث وأدرج صوراً أو رسومات هندسية وتعليمية مباشرة",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { if (!isDownloading) onDismiss() },
                            modifier = Modifier.testTag("web_media_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = {
                                selectedTab = 0
                                errorMessage = null
                            },
                            text = { Text("صور", fontFamily = CairoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("web_tab_images")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = {
                                selectedTab = 1
                                errorMessage = null
                            },
                            text = { Text("أشكال ورسومات", fontFamily = CairoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("web_tab_shapes")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = {
                                selectedTab = 2
                                errorMessage = null
                            },
                            text = { Text("رابط مباشر", fontFamily = CairoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("web_tab_url")
                        )
                    }

                    if (selectedTab == 2) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = directUrl,
                                onValueChange = { directUrl = it },
                                label = { Text("رابط الصورة (https://...)", fontFamily = CairoFontFamily) },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { if (directUrl.isNotBlank()) downloadAndInsert(directUrl, "صورة من الإنترنت") }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web_direct_url_input")
                            )

                            if (directUrl.trim().startsWith("https://") || directUrl.trim().startsWith("http://")) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF1F5F9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = directUrl.trim(),
                                        contentDescription = "معاينة الصورة من الرابط",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                    )
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = { downloadAndInsert(directUrl, "صورة من الإنترنت") },
                                enabled = directUrl.isNotBlank() && !isDownloading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("web_url_insert_button")
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جاري التحميل والإدراج...", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("تحميل وإدراج في الصفحة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val activeCategory = if (selectedTab == 0) WebMediaCategory.IMAGES else WebMediaCategory.SHAPES
                        val quickChips = if (selectedTab == 0) WebMediaRepository.imageQuickChips else WebMediaRepository.shapeQuickChips

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            if (selectedTab == 0) "مثال: Iraq map أو lion أو flower" else "مثال: triangle أو circuit",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { runSearch(searchQuery, activeCategory) }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("web_search_input")
                                )
                                Button(
                                    onClick = { runSearch(searchQuery, activeCategory) },
                                    enabled = !isSearching && !isDownloading,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("web_search_button")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "بحث")
                                }
                            }

                            // Quick chips tailored to school exams
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickChips.forEach { (arabicLabel, engQuery) ->
                                    FilterChip(
                                        selected = searchQuery == engQuery,
                                        onClick = {
                                            searchQuery = engQuery
                                            runSearch(engQuery, activeCategory)
                                        },
                                        label = {
                                            Text(arabicLabel, fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isSearching || isDownloading -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator()
                                            Text(
                                                if (isDownloading) "جاري تحميل وإدراج العنصر في الصفحة..." else "جاري البحث في الإنترنت...",
                                                fontFamily = CairoFontFamily,
                                                fontSize = 12.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    results.isNotEmpty() -> {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            contentPadding = PaddingValues(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(results, key = { it.id }) { item ->
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { downloadAndInsert(item.downloadUrl, item.title) }
                                                        .testTag("web_media_item_${item.id}")
                                                ) {
                                                    Column {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1.25f)
                                                                .background(Color(0xFFF8FAFC)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            AsyncImage(
                                                                model = item.thumbUrl,
                                                                contentDescription = item.title,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(6.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = item.title,
                                                            fontFamily = CairoFontFamily,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = Color(0xFF1E293B),
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    !hasSearched -> {
                                        Text(
                                            text = "اختر فئة سريعة من الأعلى أو اكتب كلمة للبحث وسيتم عرض الصور والأشكال الجاهزة للإدراج في ورقة الامتحان.",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
