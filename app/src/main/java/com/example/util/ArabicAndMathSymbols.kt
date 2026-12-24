package com.example.util

data class SymbolCategory(
    val id: String,
    val titleAr: String,
    val symbols: List<SymbolItem>
)

data class SymbolItem(
    val char: String,
    val labelAr: String,
    val isDiacritic: Boolean = false
)

object ArabicAndMathSymbols {

    val diacritics = listOf(
        SymbolItem("\u064E", "فتحة (َ)", true),
        SymbolItem("\u064F", "ضمة (ُ)", true),
        SymbolItem("\u0650", "كسرة (ِ)", true),
        SymbolItem("\u0652", "سكون (ْ)", true),
        SymbolItem("\u0651", "شدة (ّ)", true),
        SymbolItem("\u0651\u064E", "شدة+فتحة (َّ)", true),
        SymbolItem("\u0651\u064F", "شدة+ضمة (ُّ)", true),
        SymbolItem("\u0651\u0650", "شدة+كسرة (ِّ)", true),
        SymbolItem("\u064B", "تنوين فتح (ً)", true),
        SymbolItem("\u064C", "تنوين ضم (ٌ)", true),
        SymbolItem("\u064D", "تنوين كسر (ٍ)", true),
        SymbolItem("\u0653", "مدة (ٓ)", true),
        SymbolItem("\u0670", "ألف خنجرية (ٰ)", true),
        SymbolItem("\u0640", "تطويل (ـ)", false),
        SymbolItem("ء", "همزة"),
        SymbolItem("أ", "ألف فوق"),
        SymbolItem("إ", "ألف تحت"),
        SymbolItem("آ", "ألف مد"),
        SymbolItem("ؤ", "واو همزة"),
        SymbolItem("ئ", "ياء همزة"),
        SymbolItem("ة", "تاء مربوطة"),
        SymbolItem("ى", "ألف مقصورة")
    )

    val punctuation = listOf(
        SymbolItem("،", "فاصلة عربية"),
        SymbolItem(",", "فاصلة إنجليزية/عشرية"),
        SymbolItem("؛", "فاصلة منقوطة"),
        SymbolItem("؟", "علامة استفهام"),
        SymbolItem("?", "استفهام إنجليزي"),
        SymbolItem(".", "نقطة"),
        SymbolItem("٫", "فاصلة عشرية عربية"),
        SymbolItem("٬", "فاصلة آلاف"),
        SymbolItem(":", "نقطتان رأسيتان"),
        SymbolItem("-", "شرطة"),
        SymbolItem("—", "شرطة طويلة"),
        SymbolItem("(", "قوس مفتوح"),
        SymbolItem(")", "قوس مغلق"),
        SymbolItem("«", "قوس اقتباس أيمن"),
        SymbolItem("»", "قوس اقتباس أيسر"),
        SymbolItem("\"", "علامة تنصيص"),
        SymbolItem("٪", "نسبة مئوية عربية"),
        SymbolItem("%", "نسبة مئوية"),
        SymbolItem("!", "علامة تعجب"),
        SymbolItem("...", "نقاط الحذف"),
        SymbolItem("[", "قوس معقوف"),
        SymbolItem("]", "قوس معقوف"),
        SymbolItem("ﷺ", "صلى الله عليه وسلم"),
        SymbolItem("ﷻ", "جل جلاله")
    )

    val arabicDigits = listOf(
        SymbolItem("٠", "صفر"),
        SymbolItem("١", "واحد"),
        SymbolItem("٢", "اثنان"),
        SymbolItem("٣", "ثلاثة"),
        SymbolItem("٤", "أربعة"),
        SymbolItem("٥", "خمسة"),
        SymbolItem("٦", "ستة"),
        SymbolItem("٧", "سبعة"),
        SymbolItem("٨", "ثمانية"),
        SymbolItem("٩", "تسعة")
    )

    val englishDigits = listOf(
        SymbolItem("0", "Zero"),
        SymbolItem("1", "One"),
        SymbolItem("2", "Two"),
        SymbolItem("3", "Three"),
        SymbolItem("4", "Four"),
        SymbolItem("5", "Five"),
        SymbolItem("6", "Six"),
        SymbolItem("7", "Seven"),
        SymbolItem("8", "Eight"),
        SymbolItem("9", "Nine")
    )

    val mathBasic = listOf(
        SymbolItem("+", "جمع"),
        SymbolItem("−", "طرح"),
        SymbolItem("×", "ضرب"),
        SymbolItem("÷", "قسمة"),
        SymbolItem("=", "يساوي"),
        SymbolItem("≠", "لا يساوي"),
        SymbolItem("±", "زائد أو ناقص"),
        SymbolItem("∓", "ناقص أو زائد"),
        SymbolItem("<", "أصغر من"),
        SymbolItem(">", "أكبر من"),
        SymbolItem("≤", "أصغر من أو يساوي"),
        SymbolItem("≥", "أكبر من أو يساوي"),
        SymbolItem("≈", "تقريباً"),
        SymbolItem("≡", "تطابق"),
        SymbolItem("∝", "يتناسب مع")
    )

    val mathCalculusAndAlgebra = listOf(
        SymbolItem("√", "جذر تربيعي"),
        SymbolItem("∛", "جذر تكعيبي"),
        SymbolItem("∜", "جذر رابع"),
        SymbolItem("∑", "سيجما مجموع"),
        SymbolItem("∏", "حاصل ضرب"),
        SymbolItem("∫", "تكامل"),
        SymbolItem("∬", "تكامل ثنائي"),
        SymbolItem("∮", "تكامل مغلق"),
        SymbolItem("∂", "تفاضل جزئي"),
        SymbolItem("∇", "نابلا"),
        SymbolItem("Δ", "دلتا فرق"),
        SymbolItem("∞", "لا نهاية"),
        SymbolItem("!", "عاملي (Factorial)")
    )

    val mathPowersAndFractions = listOf(
        SymbolItem("²", "تربيع"),
        SymbolItem("³", "تكعيب"),
        SymbolItem("⁴", "أس 4"),
        SymbolItem("ⁿ", "أس n"),
        SymbolItem("⁰", "أس 0"),
        SymbolItem("¹", "أس 1"),
        SymbolItem("⁺", "أس موجب"),
        SymbolItem("⁻", "أس سالب"),
        SymbolItem("₁", "دليل 1"),
        SymbolItem("₂", "دليل 2"),
        SymbolItem("₀", "دليل 0"),
        SymbolItem("½", "نصف"),
        SymbolItem("⅓", "ثلث"),
        SymbolItem("¼", "ربع"),
        SymbolItem("¾", "ثلاثة أرباع"),
        SymbolItem("⅕", "خمس"),
        SymbolItem("⅔", "ثلثان")
    )

    val mathSetsAndGeometry = listOf(
        SymbolItem("π", "باي (ط)"),
        SymbolItem("θ", "ثيتا (زاوية)"),
        SymbolItem("α", "ألفا"),
        SymbolItem("β", "بيتا"),
        SymbolItem("γ", "جاما"),
        SymbolItem("λ", "لامدا"),
        SymbolItem("μ", "ميكرو"),
        SymbolItem("σ", "سيجما"),
        SymbolItem("ω", "أوميجا"),
        SymbolItem("°", "درجة مئوية/زاوية"),
        SymbolItem("∠", "رمز الزاوية"),
        SymbolItem("⊥", "عمودي على"),
        SymbolItem("∥", "يوازي"),
        SymbolItem("△", "مثلث"),
        SymbolItem("◯", "دائرة"),
        SymbolItem("∈", "ينتمي إلى"),
        SymbolItem("∉", "لا ينتمي إلى"),
        SymbolItem("⊂", "مجموعة جزئية"),
        SymbolItem("⊆", "محتواة أو تساوي"),
        SymbolItem("∪", "اتحاد"),
        SymbolItem("∩", "تقاطع"),
        SymbolItem("∅", "المجموعة الخالية فاي"),
        SymbolItem("ℝ", "مجموعة الأعداد الحقيقية"),
        SymbolItem("ℕ", "مجموعة الأعداد الطبيعية"),
        SymbolItem("ℤ", "مجموعة الأعداد الصحيحة"),
        SymbolItem("ℚ", "مجموعة الأعداد النسبية")
    )

    val categories = listOf(
        SymbolCategory("diacritics", "الحركات والتشكيل", diacritics),
        SymbolCategory("punctuation", "الفواصل والترقيم", punctuation),
        SymbolCategory("ar_digits", "الأرقام العربية (٠-٩)", arabicDigits),
        SymbolCategory("en_digits", "الأرقام الإنجليزية (0-9)", englishDigits),
        SymbolCategory("math_basic", "العمليات الرياضية", mathBasic),
        SymbolCategory("math_advanced", "الجذور والتكامل", mathCalculusAndAlgebra),
        SymbolCategory("math_powers", "الأسس والكسور", mathPowersAndFractions),
        SymbolCategory("math_sets", "المجموعات والهندسة", mathSetsAndGeometry)
    )

    /**
     * Converts western digits (0-9) to eastern Arabic digits (٠-٩).
     */
    fun toArabicNumerals(input: String): String {
        val mapping = mapOf(
            '0' to '٠', '1' to '١', '2' to '٢', '3' to '٣', '4' to '٤',
            '5' to '٥', '6' to '٦', '7' to '٧', '8' to '٨', '9' to '٩'
        )
        val sb = StringBuilder()
        for (ch in input) {
            sb.append(mapping[ch] ?: ch)
        }
        return sb.toString()
    }

    /**
     * Converts eastern Arabic digits (٠-٩) to western digits (0-9).
     */
    fun toEnglishNumerals(input: String): String {
        val mapping = mapOf(
            '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
            '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
        )
        val sb = StringBuilder()
        for (ch in input) {
            sb.append(mapping[ch] ?: ch)
        }
        return sb.toString()
    }
}
