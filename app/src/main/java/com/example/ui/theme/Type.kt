package com.example.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Bundled authentic Arabic font families — every family ships BOTH static Regular (400)
 * and static Bold (700) TTF files so Bold ("غامق") renders crisply in both Compose UI and PDF.
 */
enum class ExamFontOption(
    val labelAr: String,
    val descriptionAr: String,
    @FontRes val regularRes: Int,
    @FontRes val boldRes: Int
) {
    CAIRO(
        labelAr = "كايرو",
        descriptionAr = "واضح ومتوازن",
        regularRes = R.font.cairo,
        boldRes = R.font.cairo_bold
    ),
    AMIRI(
        labelAr = "أميري (نسخ فاخر)",
        descriptionAr = "كلاسيكي للامتحانات العربية والإسلامية",
        regularRes = R.font.amiri,
        boldRes = R.font.amiri_bold
    ),
    TAJAWAL(
        labelAr = "تجوّل",
        descriptionAr = "عصري وخفيف للطباعة",
        regularRes = R.font.tajawal,
        boldRes = R.font.tajawal_bold
    ),
    ALMARAI(
        labelAr = "المراعي",
        descriptionAr = "رسمي وحاد الوضوح",
        regularRes = R.font.almarai,
        boldRes = R.font.almarai_bold
    ),
    NOTO_NASKH(
        labelAr = "نسخ مدرسي",
        descriptionAr = "قريب من خط الكتب المدرسية",
        regularRes = R.font.noto_naskh_arabic,
        boldRes = R.font.noto_naskh_arabic_bold
    ),
    EL_MESSIRI(
        labelAr = "المسيري",
        descriptionAr = "أنيق ومميز للعناوين والأسئلة",
        regularRes = R.font.el_messiri,
        boldRes = R.font.el_messiri_bold
    ),
    REEM_KUFI(
        labelAr = "ريم كوفي",
        descriptionAr = "كوفي مزخرف للعناوين والترويسة",
        regularRes = R.font.reem_kufi,
        boldRes = R.font.reem_kufi_bold
    ),
    IBM_PLEX(
        labelAr = "آي بي إم بليكس",
        descriptionAr = "احترافي ودقيق للأرقام والنصوص",
        regularRes = R.font.ibm_plex_sans_arabic,
        boldRes = R.font.ibm_plex_sans_arabic_bold
    );

    val composeFamily: FontFamily by lazy {
        FontFamily(
            Font(regularRes, FontWeight.Normal),
            Font(regularRes, FontWeight.Medium),
            Font(boldRes, FontWeight.SemiBold),
            Font(boldRes, FontWeight.Bold),
            Font(boldRes, FontWeight.ExtraBold)
        )
    }

    companion object {
        fun fromKey(key: String?): ExamFontOption =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: CAIRO
    }
}

val CairoFontFamily: FontFamily = ExamFontOption.CAIRO.composeFamily

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    )
)
