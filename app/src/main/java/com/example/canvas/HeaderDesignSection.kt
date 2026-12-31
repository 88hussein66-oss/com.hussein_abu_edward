package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ExamFontOption

/**
 * Interactive top-header designer section with a live preview,
 * selectable ribbon shapes, decorative ornaments, divider line control (including deleting the line),
 * print-safe accent colors, and multi-page margin/footer persistence toggles.
 */
@Composable
fun HeaderDesignSection(
    hf: ExamHeaderFooter,
    onChange: (ExamHeaderFooter) -> Unit
) {
    val accent = HeaderAccentPalette.parseComposeColor(hf.headerAccentColorHex)
    val density = LocalDensity.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Live mini preview of the top header
        Text("معاينة مباشرة للهامش العلوي:", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
        ) {
            if (hf.showHeader) {
                val pxPerPt = density.density * 0.52f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (hf.headerOrnament != HeaderOrnament.NONE) {
                        drawHeaderOrnamentCompose(
                            ornament = hf.headerOrnament,
                            insetPx = 4f * density.density,
                            headerTopPx = 6f * density.density,
                            headerHeightPx = size.height - 20f * density.density,
                            pxPerPt = pxPerPt,
                            accent = accent
                        )
                    }
                    if (hf.headerDividerStyle != HeaderDividerStyle.NONE) {
                        drawHeaderDividerCompose(
                            style = hf.headerDividerStyle,
                            startX = 10f * density.density,
                            endX = size.width - 10f * density.density,
                            y = size.height - 10f * density.density,
                            pxPerPt = pxPerPt,
                            accent = accent
                        )
                    }
                }
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (hf.isEnglishTemplate) LayoutDirection.Ltr else LayoutDirection.Rtl
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hf.rightLine2.ifBlank { if (hf.isEnglishTemplate) "School" else "المدرسة" },
                            fontFamily = CairoFontFamily,
                            fontSize = (hf.headerFontSizeSp * 0.72f).coerceIn(6.5f, 13f).sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1.5f)
                                .height(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawHeaderRibbonCompose(
                                    style = hf.headerRibbonStyle,
                                    w = size.width,
                                    h = size.height,
                                    pxPerPt = pxPerPt * 1.35f,
                                    accent = accent
                                )
                            }
                            Text(
                                text = hf.centerTitle.ifBlank { if (hf.isEnglishTemplate) "Exam Title" else "عنوان الامتحان" },
                                fontFamily = CairoFontFamily,
                                fontSize = (hf.headerTitleFontSizeSp * 0.72f).coerceIn(6.5f, 14f).sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                        Text(
                            text = hf.leftLine1.ifBlank { if (hf.isEnglishTemplate) "Grade" else "الصف" },
                            fontFamily = CairoFontFamily,
                            fontSize = (hf.headerFontSizeSp * 0.72f).coerceIn(6.5f, 13f).sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "الترويسة مخفية — مساحة كاملة للكتابة",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        // Template direction switch (UI instructions remain strictly in Arabic)
        Text("اتجاه الهوامش (عربي / إنكليزي):", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !hf.isEnglishTemplate,
                onClick = { onChange(hf.copy(isEnglishTemplate = false)) },
                label = { Text("هوامش عربية (يمين ← يسار)", fontFamily = CairoFontFamily, fontSize = 11.sp) },
                modifier = Modifier.testTag("header_lang_ar")
            )
            FilterChip(
                selected = hf.isEnglishTemplate,
                onClick = { onChange(hf.copy(isEnglishTemplate = true)) },
                label = { Text("هوامش إنكليزية (يسار ← يمين)", fontFamily = CairoFontFamily, fontSize = 11.sp) },
                modifier = Modifier.testTag("header_lang_en")
            )
        }
        if (hf.isEnglishTemplate) {
            TextButton(
                onClick = { onChange(ExamHeaderFooter.englishDefault()) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("restore_english_default_hf")
            ) {
                Text("استعادة نموذج الهوامش الإنكليزي المعتمد", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
            }
        }

        // Visual ribbon shapes picker (11 frames with live mini Canvas preview)
        Text("شكل إطار العنوان بالوسط (${HeaderRibbonStyle.entries.size} إطارات):", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderRibbonStyle.entries.forEach { style ->
                val selected = hf.headerRibbonStyle == style
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onChange(hf.copy(headerRibbonStyle = style)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("header_ribbon_${style.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 34.dp)
                            .background(Color.White, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (style == HeaderRibbonStyle.NONE) {
                            Text("بدون", fontFamily = CairoFontFamily, fontSize = 9.5.sp, color = Color(0xFF94A3B8))
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                drawHeaderRibbonCompose(
                                    style = style,
                                    w = size.width,
                                    h = size.height,
                                    pxPerPt = density.density * 0.55f,
                                    accent = accent
                                )
                            }
                        }
                    }
                    Text(
                        text = style.labelAr,
                        fontFamily = CairoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }

        // Visual decorative shapes / ornaments (13 attractive shapes with mini Canvas preview)
        Text("إضافة أشكال وزخارف للهامش العلوي (${HeaderOrnament.entries.size} أشكال):", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderOrnament.entries.forEach { ornament ->
                val selected = hf.headerOrnament == ornament
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onChange(hf.copy(headerOrnament = ornament)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("header_ornament_${ornament.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 34.dp)
                            .background(Color.White, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ornament == HeaderOrnament.NONE) {
                            Text("بدون", fontFamily = CairoFontFamily, fontSize = 9.5.sp, color = Color(0xFF94A3B8))
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawHeaderOrnamentCompose(
                                    ornament = ornament,
                                    insetPx = 1f * density.density,
                                    headerTopPx = 3f * density.density,
                                    headerHeightPx = size.height - 6f * density.density,
                                    pxPerPt = density.density * 0.42f,
                                    accent = accent
                                )
                            }
                        }
                    }
                    Text(
                        text = ornament.labelAr,
                        fontFamily = CairoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }

        // Visual divider line picker beneath top header (9 options including NONE to delete line)
        Text("الخط أسفل الهامش العلوي (${HeaderDividerStyle.entries.size} أنماط):", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderDividerStyle.entries.forEach { style ->
                val selected = hf.headerDividerStyle == style
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onChange(hf.copy(headerDividerStyle = style)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("header_divider_${style.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 26.dp)
                            .background(Color.White, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (style == HeaderDividerStyle.NONE) {
                            Text("بدون خط", fontFamily = CairoFontFamily, fontSize = 9.sp, color = Color(0xFF94A3B8))
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawHeaderDividerCompose(
                                    style = style,
                                    startX = 4f * density.density,
                                    endX = size.width - 4f * density.density,
                                    y = size.height / 2f,
                                    pxPerPt = density.density * 0.55f,
                                    accent = accent
                                )
                            }
                        }
                    }
                    Text(
                        text = style.labelAr,
                        fontFamily = CairoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }

        // Print-safe header accent colors
        Text("لون تصميم الهامش العلوي:", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderAccentPalette.options.forEach { (hex, label) ->
                val swatch = HeaderAccentPalette.parseComposeColor(hex)
                val selected = hf.headerAccentColorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onChange(hf.copy(headerAccentColorHex = hex)) }
                        .testTag("header_color_${hex.removePrefix("#").lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Ribbon size & position controls (matches direct touch drag & resize on paper)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حجم وموقع إطار الهامش العلوي:",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                TextButton(
                    onClick = {
                        onChange(
                            hf.copy(
                                headerRibbonWidthScale = 1.0f,
                                headerRibbonHeightScale = 1.0f,
                                headerRibbonOffsetXPt = 0f,
                                headerRibbonOffsetYPt = 0f
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("header_ribbon_reset")
                ) {
                    Text("إعادة ضبط", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                }
            }
            Text(
                text = "يمكنك أيضاً لمس الإطار على الورقة وسحبه أو تكبيره من الزاوية.",
                fontFamily = CairoFontFamily,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "العرض: ${(hf.headerRibbonWidthScale * 100).toInt()}%",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerRibbonWidthScale.coerceIn(0.55f, 1.85f),
                onValueChange = { onChange(hf.copy(headerRibbonWidthScale = it)) },
                valueRange = 0.55f..1.85f,
                modifier = Modifier.testTag("header_ribbon_width_slider")
            )
            Text(
                text = "الارتفاع: ${(hf.headerRibbonHeightScale * 100).toInt()}%",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerRibbonHeightScale.coerceIn(0.60f, 1.75f),
                onValueChange = { onChange(hf.copy(headerRibbonHeightScale = it)) },
                valueRange = 0.60f..1.75f,
                modifier = Modifier.testTag("header_ribbon_height_slider")
            )
            Text(
                text = "تحريك أفقي (يمين / يسار): ${hf.headerRibbonOffsetXPt.toInt()} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerRibbonOffsetXPt.coerceIn(-160f, 160f),
                onValueChange = { onChange(hf.copy(headerRibbonOffsetXPt = it)) },
                valueRange = -160f..160f,
                modifier = Modifier.testTag("header_ribbon_offset_x_slider")
            )
            Text(
                text = "تحريك عمودي (أعلى / أسفل): ${hf.headerRibbonOffsetYPt.toInt()} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerRibbonOffsetYPt.coerceIn(-28f, 48f),
                onValueChange = { onChange(hf.copy(headerRibbonOffsetYPt = it)) },
                valueRange = -28f..48f,
                modifier = Modifier.testTag("header_ribbon_offset_y_slider")
            )
        }

        // Font sizes for Top & Bottom Margins
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أحجام الخطوط في الهوامش العليا والسفلية:",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                TextButton(
                    onClick = {
                        onChange(
                            hf.copy(
                                basmalahFontSizeSp = 15f,
                                headerFontSizeSp = 11f,
                                headerTitleFontSizeSp = 11.2f,
                                footerFontSizeSp = 11f
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("header_fonts_reset")
                ) {
                    Text("افتراضي", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                }
            }
            Text(
                text = "حجم خط البسملة أعلى الصفحة: ${hf.basmalahFontSizeSp.toInt()} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.basmalahFontSizeSp.coerceIn(10f, 28f),
                onValueChange = { onChange(hf.copy(basmalahFontSizeSp = it)) },
                valueRange = 10f..28f,
                modifier = Modifier.testTag("header_basmalah_font_slider")
            )
            Text(
                text = "حجم خط الأطراف العلوية (المدرسة/الصف/المادة): ${"%.1f".format(hf.headerFontSizeSp)} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerFontSizeSp.coerceIn(7f, 20f),
                onValueChange = { onChange(hf.copy(headerFontSizeSp = it)) },
                valueRange = 7f..20f,
                modifier = Modifier.testTag("header_side_font_slider")
            )
            Text(
                text = "حجم خط عنوان الامتحان بالوسط: ${"%.1f".format(hf.headerTitleFontSizeSp)} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.headerTitleFontSizeSp.coerceIn(8f, 22f),
                onValueChange = { onChange(hf.copy(headerTitleFontSizeSp = it)) },
                valueRange = 8f..22f,
                modifier = Modifier.testTag("header_title_font_slider")
            )
            Text(
                text = "حجم خط الهامش السفلي (التوقيع وأسماء المعلمين): ${"%.1f".format(hf.footerFontSizeSp)} pt",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp
            )
            Slider(
                value = hf.footerFontSizeSp.coerceIn(7f, 20f),
                onValueChange = { onChange(hf.copy(footerFontSizeSp = it)) },
                valueRange = 7f..20f,
                modifier = Modifier.testTag("footer_font_slider")
            )
        }

        // Multi-page & writable margin toggles
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ToggleOptionRow(
                label = "تكرار الهامش العلوي في كل الصفحات",
                checked = hf.repeatHeaderOnAllPages,
                testTag = "toggle_repeat_header",
                onToggle = { onChange(hf.copy(repeatHeaderOnAllPages = it)) }
            )
            ToggleOptionRow(
                label = "تكرار الهامش السفلي في كل الصفحات",
                checked = hf.repeatFooterOnAllPages,
                testTag = "toggle_repeat_footer",
                onToggle = { onChange(hf.copy(repeatFooterOnAllPages = it)) }
            )
            ToggleOptionRow(
                label = "إظهار الخط أسفل/أعلى التوقيع",
                checked = hf.showFooterDivider,
                testTag = "toggle_footer_divider",
                onToggle = { onChange(hf.copy(showFooterDivider = it)) }
            )
            ToggleOptionRow(
                label = "السماح بالكتابة في مكان الهامش السفلي",
                checked = hf.allowWriteInFooterMargin,
                testTag = "toggle_write_in_footer",
                onToggle = { onChange(hf.copy(allowWriteInFooterMargin = it)) }
            )
            Text(
                text = "نوع خط الهوامش والترويسة والتذييل:",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExamFontOption.entries.forEach { fontOpt ->
                    val selected = hf.fontFamilyName.equals(fontOpt.name, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onChange(hf.copy(fontFamilyName = fontOpt.name)) },
                        label = {
                            Text(
                                text = fontOpt.labelAr,
                                fontFamily = fontOpt.composeFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.5.sp
                            )
                        }
                    )
                }
            }
            TextButton(
                onClick = {
                    onChange(
                        hf.copy(
                            headerRibbonWidthScale = 1.0f,
                            headerRibbonHeightScale = 1.0f,
                            headerRibbonOffsetXPt = 0f,
                            headerRibbonOffsetYPt = 0f,
                            basmalahOffsetXPt = 0f,
                            basmalahOffsetYPt = 0f,
                            headerRightOffsetXPt = 0f,
                            headerRightOffsetYPt = 0f,
                            headerLeftOffsetXPt = 0f,
                            headerLeftOffsetYPt = 0f,
                            footerMemberOffsetXPt = 0f,
                            footerMemberOffsetYPt = 0f,
                            footerSubjectOffsetXPt = 0f,
                            footerSubjectOffsetYPt = 0f,
                            footerDividerOffsetYPt = 0f
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("reset_all_margin_positions")
            ) {
                Text("إعادة ضبط مواقع جميع نصوص الهوامش والخط السفلي", fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onToggle(!checked) }
            .testTag(testTag)
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Text(
            text = label,
            fontFamily = CairoFontFamily,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
