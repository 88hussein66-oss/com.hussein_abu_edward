package com.example.data.template

import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment

enum class IraqiSchoolStage(
    val displayNameAr: String,
    val shortGradeNameAr: String,
    val shortGradeNameEn: String,
    val levelGroup: String,
    val defaultSchoolSuffix: String,
    val defaultExamTime: String
) {
    PRIMARY_4("الرابع الابتدائي", "الرابع الابتدائي", "4th", "الابتدائية", "مدرسة ............ الابتدائية", "ساعتان"),
    PRIMARY_5("الخامس الابتدائي", "الخامس الابتدائي", "5th", "الابتدائية", "مدرسة ............ الابتدائية", "ساعتان"),
    PRIMARY_6("السادس الابتدائي", "السادس الابتدائي", "6th", "الابتدائية", "مدرسة ............ الابتدائية", "ساعتان"),
    INTERMEDIATE_1("الأول المتوسط", "الأول المتوسط", "1st Int.", "المتوسطة", "مدرسة ............ المتوسطة", "ساعتان"),
    INTERMEDIATE_2("الثاني المتوسط", "الثاني المتوسط", "2nd Int.", "المتوسطة", "مدرسة ............ المتوسطة", "ساعتان"),
    INTERMEDIATE_3("الثالث المتوسط", "الثالث المتوسط", "3rd Int.", "المتوسطة", "مدرسة ............ المتوسطة", "ساعتان ونصف"),
    PREPARATORY_4("الرابع الإعدادي", "الرابع الإعدادي", "4th Prep.", "الإعدادية", "مدرسة ............ الإعدادية", "ساعتان ونصف"),
    PREPARATORY_5("الخامس الإعدادي", "الخامس الإعدادي", "5th Prep.", "الإعدادية", "مدرسة ............ الإعدادية", "ساعتان ونصف"),
    PREPARATORY_6("السادس الإعدادي", "السادس الإعدادي", "6th Prep.", "الإعدادية", "مدرسة ............ الإعدادية", "ثلاث ساعات")
}

enum class IraqiSubject(val displayNameAr: String) {
    MATHEMATICS("الرياضيات"),
    ARABIC("اللغة العربية"),
    ENGLISH("اللغة الإنجليزية"),
    SCIENCE("العلوم"),
    ISLAMIC("التربية الإسلامية"),
    SOCIAL("الاجتماعيات")
}

enum class IraqiExamTerm(val displayNameAr: String, val displayNameEn: String) {
    FIRST_MONTH("أسئلة امتحان الشهر الأول", "First Monthly Examination"),
    SECOND_MONTH("أسئلة امتحان الشهر الثاني", "Second Monthly Examination"),
    MID_YEAR("أسئلة امتحانات نصف السنة", "Mid-Year Examination"),
    FINAL_ROUND_1("أسئلة الامتحان النهائي", "Final Examination in English"),
    FINAL_ROUND_2("أسئلة الامتحان النهائي (الدور الثاني)", "Final Examination (Second Trial)")
}

object IraqiExamTemplates {

    fun generateIraqiExam(
        stage: IraqiSchoolStage,
        subject: IraqiSubject,
        term: IraqiExamTerm = IraqiExamTerm.FINAL_ROUND_1,
        schoolName: String = stage.defaultSchoolSuffix,
        teacherName: String = "....................",
        subjectCustomName: String = subject.displayNameAr,
        examYear: String = "٢٠٢٥ / ٢٠٢٦",
        examTime: String = stage.defaultExamTime
    ): DocumentContent {
        val cleanSubject = subjectCustomName.trim().ifBlank { subject.displayNameAr }
        val cleanSchool = schoolName.trim().ifBlank { stage.defaultSchoolSuffix }
        val cleanTeacher = teacherName.trim().ifBlank { "...................." }
        val cleanYear = examYear.trim().ifBlank { "٢٠٢٥ / ٢٠٢٦" }
        val cleanTime = examTime.trim().ifBlank { stage.defaultExamTime }

        val isEnglish = subject == IraqiSubject.ENGLISH &&
            (cleanSubject.equals("English", ignoreCase = true) || cleanSubject.contains("إنجليز") || cleanSubject.contains("انكليز"))

        return if (isEnglish) {
            DocumentContent(
                title = "أسئلة $cleanSubject - ${stage.displayNameAr}",
                category = "النموذج الرسمي",
                isIraqiExam = true,
                examMinistry = "Al Hashimiya",
                examSchool = "primary school",
                examSubject = "Date :   /   / 2026",
                examGrade = stage.shortGradeNameEn,
                examTerm = term.displayNameEn,
                examYear = "2025 - 2026 (First Trial)",
                examTime = "1:30",
                examNote = "",
                teacherName = cleanTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureRole = "Member Teacher\n.......................",
                        signatureName = "Teacher of English\n$cleanTeacher"
                    )
                ),
                footerNotes = ""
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
                examNote = "ملاحظة:- الإجابة عن خمس أسئلة فقط لكل سؤال ٢٠ درجة.",
                teacherName = cleanTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureRole = "المعلم العضو\n.......................",
                        signatureName = "معلم المادة\n$cleanTeacher"
                    )
                ),
                footerNotes = ""
            )
        }
    }
}
