package com.example.data.model

import java.util.UUID

enum class BlockType {
    HEADING,
    PARAGRAPH,
    LIST,
    IMAGE,
    MATH_FORMULA,
    TABLE,
    DIVIDER,
    SIGNATURE
}

enum class TextAlignment {
    START,
    CENTER,
    END,
    JUSTIFY
}

data class DocumentBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType,
    var text: String = "",
    var secondaryText: String = "",
    var scoreText: String = "", // e.g. "(٢٠ درجة)" or "(10 Marks)"
    var alignment: TextAlignment = TextAlignment.START,
    var fontSizeSp: Int = 16,
    var lineSpacingExtraSp: Int = 8,
    var topSpacingDp: Int = 0,
    var bottomSpacingDp: Int = 4,
    var isBold: Boolean = false,
    var isItalic: Boolean = false,
    var isUnderline: Boolean = false,
    var textColorHex: String = "#0F172A",
    var backgroundColorHex: String = "TRANSPARENT",
    var imageUri: String? = null,
    var imageWidthPercent: Int = 60, // 15..100
    var imageWrapMode: String = "INLINE", // "INLINE", "BEHIND_TEXT", "IN_FRONT_OF_TEXT"
    var imageHeightDp: Int = 0, // 0 = auto aspect ratio, >0 = custom height
    var imageOffsetXPercent: Float = 0.5f, // 0f..1f horizontal position for floating layers
    var imageOffsetYDp: Float = 60f, // vertical offset in dp for floating layers
    var imageAlpha: Float = 1.0f, // 0.15f..1.0f
    var listItems: List<String> = emptyList(),
    var listType: String = "BULLET", // "BULLET", "NUMBERED_AR", "NUMBERED_EN"
    var tableHeaders: List<String> = emptyList(),
    var tableRows: List<List<String>> = emptyList(),
    var signatureName: String = "",
    var signatureRole: String = ""
)

data class DocumentContent(
    var title: String = "",
    var category: String = "مستند عام",
    var institutionHeader: String = "",
    var documentDate: String = "",
    var blocks: MutableList<DocumentBlock> = mutableListOf(),
    var footerNotes: String = "",
    // Specific Iraqi Exam metadata
    var isIraqiExam: Boolean = false,
    var examMinistry: String = "جمهورية العراق - وزارة التربية",
    var examSchool: String = "إدارة مدرسة ............ الابتدائية",
    var examSubject: String = "اللغة العربية",
    var examGrade: String = "الصف الخامس الابتدائي",
    var examTerm: String = "أسئلة امتحانات نهاية السنة (الدور الأول)",
    var examYear: String = "2025 - 2026 م",
    var examTime: String = "ساعة ونصف",
    var examNote: String = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (20) درجة",
    var teacherName: String = "معلم المادة"
)
