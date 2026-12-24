package com.example.data.template

import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment

enum class IraqiSchoolStage(
    val displayNameAr: String,
    val shortGradeNameAr: String,
    val levelGroup: String,
    val defaultSchoolSuffix: String,
    val defaultExamTime: String
) {
    PRIMARY_4("الرابع الابتدائي", "الرابع", "الابتدائية", "إدارة مدرسة ............ الابتدائية", "ساعتان"),
    PRIMARY_5("الخامس الابتدائي", "الخامس", "الابتدائية", "إدارة مدرسة ............ الابتدائية", "ساعتان"),
    PRIMARY_6("السادس الابتدائي", "السادس", "الابتدائية", "إدارة مدرسة ............ الابتدائية", "ساعتان"),
    INTERMEDIATE_1("الأول المتوسط", "الأول المتوسط", "المتوسطة", "إدارة مدرسة ............ المتوسطة", "ساعتان"),
    INTERMEDIATE_2("الثاني المتوسط", "الثاني المتوسط", "المتوسطة", "إدارة مدرسة ............ المتوسطة", "ساعتان"),
    INTERMEDIATE_3("الثالث المتوسط", "الثالث المتوسط", "المتوسطة", "إدارة مدرسة ............ المتوسطة", "ساعتان ونصف"),
    PREPARATORY_4("الرابع الإعدادي", "الرابع الإعدادي", "الإعدادية", "إدارة مدرسة ............ الإعدادية", "ساعتان ونصف"),
    PREPARATORY_5("الخامس الإعدادي", "الخامس الإعدادي", "الإعدادية", "إدارة مدرسة ............ الإعدادية", "ساعتان ونصف"),
    PREPARATORY_6("السادس الإعدادي", "السادس الإعدادي", "الإعدادية", "إدارة مدرسة ............ الإعدادية", "ثلاث ساعات")
}

enum class IraqiSubject(val displayNameAr: String) {
    MATHEMATICS("الرياضيات"),
    ARABIC("اللغة العربية"),
    ENGLISH("اللغة الإنجليزية"),
    SCIENCE("العلوم"),
    ISLAMIC("التربية الإسلامية"),
    SOCIAL("الاجتماعيات")
}

enum class IraqiExamTerm(val displayNameAr: String) {
    FIRST_MONTH("أسئلة امتحان الشهر الأول"),
    SECOND_MONTH("أسئلة امتحان الشهر الثاني"),
    MID_YEAR("أسئلة امتحان نصف السنة"),
    FINAL_ROUND_1("أسئلة الامتحان النهائي"),
    FINAL_ROUND_2("أسئلة الامتحان النهائي (الدور الثاني)")
}

object IraqiExamTemplates {

    fun generateIraqiExam(
        stage: IraqiSchoolStage,
        subject: IraqiSubject,
        term: IraqiExamTerm = IraqiExamTerm.FINAL_ROUND_1,
        schoolName: String = stage.defaultSchoolSuffix,
        teacherName: String = "معلم / مدرس المادة",
        subjectCustomName: String = subject.displayNameAr,
        examYear: String = "٢٠٢٥ / ٢٠٢٦",
        examTime: String = stage.defaultExamTime
    ): DocumentContent {
        val cleanSubject = subjectCustomName.trim().ifBlank { subject.displayNameAr }
        val cleanSchool = schoolName.trim().ifBlank { stage.defaultSchoolSuffix }
        val cleanTeacher = teacherName.trim().ifBlank { "معلم / مدرس المادة" }
        val cleanYear = examYear.trim().ifBlank { "٢٠٢٥ / ٢٠٢٦" }
        val cleanTime = examTime.trim().ifBlank { stage.defaultExamTime }

        val isEnglish = subject == IraqiSubject.ENGLISH &&
            (cleanSubject.equals("English", ignoreCase = true) || cleanSubject.contains("إنجليز") || cleanSubject.contains("انكليز"))

        return if (isEnglish) {
            DocumentContent(
                title = "أسئلة $cleanSubject - ${stage.displayNameAr}",
                category = "النموذج الرسمي",
                isIraqiExam = true,
                examMinistry = "إدارة المدرسة",
                examSchool = cleanSchool,
                examSubject = cleanSubject,
                examGrade = stage.shortGradeNameAr,
                examTerm = term.displayNameAr,
                examYear = cleanYear,
                examTime = cleanTime,
                examNote = "ملاحظة: أجب عن جميع الأسئلة بوضوح",
                teacherName = cleanTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q1/ A) ..................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1) ..............................................................\n2) ..............................................................\nB) ..............................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q2/ A) ..................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1) ..............................................................\n2) ..............................................................\nB) ..............................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q3/ A) ..................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1) ..............................................................\nB) ..............................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q4/ A) ..................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1) ..............................................................\nB) ..............................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q5/ A) ..................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1) ..............................................................\nB) ..............................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureRole = "المعلم العضو\n.......................",
                        signatureName = "معلم المادة\n$cleanTeacher"
                    )
                ),
                footerNotes = "انتهت الأسئلة • مع تمنياتنا لكم بالتوفيق والنجاح"
            )
        } else {
            DocumentContent(
                title = "أسئلة $cleanSubject - ${stage.displayNameAr}",
                category = "النموذج الرسمي",
                isIraqiExam = true,
                examMinistry = "إدارة",
                examSchool = cleanSchool,
                examSubject = cleanSubject,
                examGrade = stage.shortGradeNameAr,
                examTerm = term.displayNameAr,
                examYear = cleanYear,
                examTime = cleanTime,
                examNote = "ملاحظة: أجب عن خمسة أسئلة فقط ولكل سؤال (٢٠ درجة)",
                teacherName = cleanTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س١ / أ / ......................................................................................",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "١) ....................................................     ٢) ....................................................\n٣) ....................................................     ٤) ....................................................\nب / ....................................................................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٢ / أجب عما يأتي :",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ / ....................................................................................................\nب / ....................................................................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٣ / أجب عما يأتي :",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ / ....................................................................................................\nب / ....................................................................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٤ / أجب عما يأتي :",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ / ....................................................................................................\nب / ....................................................................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٥ / أجب عما يأتي :",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ / ....................................................................................................\nب / ....................................................................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureRole = "المعلم العضو\n.......................",
                        signatureName = "معلم المادة\n$cleanTeacher"
                    )
                ),
                footerNotes = "انتهت الأسئلة • مع تمنياتنا لكم بالتوفيق والنجاح"
            )
        }
    }
}
