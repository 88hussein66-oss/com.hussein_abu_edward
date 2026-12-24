package com.example.data.template

import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment
import java.util.UUID

enum class IraqiSchoolStage(val displayNameAr: String, val levelGroup: String) {
    PRIMARY_4("الرابع الابتدائي", "الابتدائية"),
    PRIMARY_5("الخامس الابتدائي", "الابتدائية"),
    PRIMARY_6("السادس الابتدائي (الوزاري)", "الابتدائية"),
    INTERMEDIATE_1("الأول المتوسط", "المتوسطة"),
    INTERMEDIATE_2("الثاني المتوسط", "المتوسطة"),
    INTERMEDIATE_3("الثالث المتوسط (الوزاري)", "المتوسطة"),
    PREPARATORY_4("الرابع الإعدادي (علمي/أدبي)", "الإعدادية"),
    PREPARATORY_5("الخامس الإعدادي (علمي/أدبي)", "الإعدادية"),
    PREPARATORY_6("السادس الإعدادي (الوزاري العام)", "الإعدادية")
}

enum class IraqiSubject(val displayNameAr: String, val displayNameEn: String, val icon: String) {
    ARABIC("اللغة العربية والقواعد", "Arabic Language", "menu_book"),
    MATHEMATICS("الرياضيات", "Mathematics", "calculate"),
    ENGLISH("اللغة الإنجليزية", "English Language", "language"),
    SCIENCE("العلوم / الفيزياء والكيمياء", "Science & Physics", "science"),
    ISLAMIC("التربية الإسلامية والقرآن", "Islamic Education", "auto_stories"),
    SOCIAL("الاجتماعيات (تاريخ وجغرافية)", "Social Studies", "public")
}

enum class IraqiExamTerm(val displayNameAr: String) {
    FIRST_MONTH("امتحان الشهر الأول"),
    SECOND_MONTH("امتحان الشهر الثاني"),
    MID_YEAR("امتحانات نصف السنة"),
    FINAL_ROUND_1("امتحانات نهاية السنة (الدور الأول)"),
    FINAL_ROUND_2("امتحانات نهاية السنة (الدور الثاني)"),
    MINISTERIAL_MOCK("الامتحان الوزاري التمهيدي")
}

object IraqiExamTemplates {

    fun generateIraqiExam(
        stage: IraqiSchoolStage,
        subject: IraqiSubject,
        term: IraqiExamTerm = IraqiExamTerm.FINAL_ROUND_1,
        schoolName: String = "إدارة مدرسة ............ الابتدائية / م",
        teacherName: String = "معلم / مدرس المادة",
        isBlankTemplate: Boolean = true
    ): DocumentContent {
        if (isBlankTemplate) {
            return createIraqiBlankFillableExam(stage, subject, term, schoolName, teacherName)
        }
        return when (subject) {
            IraqiSubject.ARABIC -> createIraqiArabicExam(stage, term, schoolName, teacherName)
            IraqiSubject.MATHEMATICS -> createIraqiMathExam(stage, term, schoolName, teacherName)
            IraqiSubject.ENGLISH -> createIraqiEnglishExam(stage, term, schoolName, teacherName)
            IraqiSubject.SCIENCE -> createIraqiScienceExam(stage, term, schoolName, teacherName)
            IraqiSubject.ISLAMIC -> createIraqiIslamicExam(stage, term, schoolName, teacherName)
            IraqiSubject.SOCIAL -> createIraqiSocialExam(stage, term, schoolName, teacherName)
        }
    }

    // قوالب أسئلة رسمية فارغة مهيأة للتعبئة المباشرة من المعلم حسب المادة والصف (مطابقة لتصميم النماذج العراقية)
    fun createIraqiBlankFillableExam(
        stage: IraqiSchoolStage,
        subject: IraqiSubject,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr
        val safeSchool = schoolName.ifBlank { "إدارة مدرسة ............ الابتدائية / م" }
        val safeTeacher = teacherName.ifBlank { "معلم المادة" }

        return when (subject) {
            IraqiSubject.ENGLISH -> DocumentContent(
                title = "English Examination (Blank Template) - $stageName",
                category = "امتحانات المدارس العراقية",
                isIraqiExam = true,
                examMinistry = "Republic of Iraq - Ministry of Education",
                examSchool = safeSchool,
                examSubject = "English Language",
                examGrade = stageName,
                examTerm = termName,
                examYear = "2025 - 2026",
                examTime = "Time: 2 Hours",
                examNote = "Note: Answer all questions clearly.",
                teacherName = safeTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q1/ Read the passage then answer (True) or (False) (Only 5):",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "(Write reading passage here....................................................................)\n1- .................................................................... (        )\n2- .................................................................... (        )\n3- .................................................................... (        )\n4- .................................................................... (        )\n5- .................................................................... (        )\n6- .................................................................... (        )",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q2/ A) Choose the correct word between brackets (Only 5):",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1- .......................................... ( .......... , .......... )\n2- .......................................... ( .......... , .......... )\n3- .......................................... ( .......... , .......... )\n4- .......................................... ( .......... , .......... )\n5- .......................................... ( .......... , .......... )\n6- .......................................... ( .......... , .......... )",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q2/ B) Match the word in List (A) with the word in List (B):",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.TABLE,
                        tableHeaders = listOf("List A", "List B"),
                        tableRows = listOf(
                            listOf("1- ..............................", "a- .............................."),
                            listOf("2- ..............................", "b- .............................."),
                            listOf("3- ..............................", "c- .............................."),
                            listOf("4- ..............................", "d- .............................."),
                            listOf("5- ..............................", "e- ..............................")
                        )
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q3/ Complete the sentences with words from the box (Only 5):",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "(( ............  —  ............  —  ............  —  ............  —  ............ ))\n1- ........................................................................\n2- ........................................................................\n3- ........................................................................\n4- ........................................................................\n5- ........................................................................",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q4/ Write the missing letters / Spelling (Only 5):",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "1- ...............   2- ...............   3- ...............   4- ...............   5- ...............   6- ...............",
                        alignment = TextAlignment.END,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "Q5/ Re-write the sentence using punctuation marks:",
                        scoreText = "(10M)",
                        alignment = TextAlignment.END,
                        fontSizeSp = 15,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "(( .................................................................................... ))",
                        alignment = TextAlignment.CENTER,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureName = safeTeacher,
                        signatureRole = "Best Wishes of Success • Teacher of English"
                    )
                ),
                footerNotes = "End of Questions • Best Wishes"
            )

            IraqiSubject.ARABIC -> DocumentContent(
                title = "نموذج أسئلة اللغة العربية (فارغ) - $stageName",
                category = "امتحانات المدارس العراقية",
                isIraqiExam = true,
                examMinistry = "جمهورية العراق - وزارة التربية",
                examSchool = safeSchool,
                examSubject = "اللغة العربية",
                examGrade = stageName,
                examTerm = termName,
                examYear = "٢٠٢٥ - ٢٠٢٦ م",
                examTime = "ساعة ونصف",
                examNote = "ملاحظة: أجب عن جميع الأسئلة مع مراعاة دقة الخط والقواعد",
                teacherName = safeTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س١/ التعبير: اكتب في أحد الموضوعين الآتيين:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "١- ......................................................     ٢- ......................................................",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٢/ القواعد:",
                        scoreText = "(٣٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\n   ١- ........................................................................\n   ٢- ........................................................................\nب/ .................................................................................................... (١٠ درجات)\n   ١- ........................................................................\n   ٢- ........................................................................\nج/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٣/ أجب عما يأتي:",
                        scoreText = "(١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (٦ درجات)\n   ١- ........................................   ٢- ........................................\n   ٣- ........................................   ٤- ........................................\nب/ .................................................................................................... (٤ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٤/ أجب عما يأتي:",
                        scoreText = "(١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (٤ درجات)\nب/ .................................................................................................... (٤ درجات)\nج/ أعرب ما تحته خط: ........................................................................ (درجتان)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٥/ الخط: اكتب بخط واضح وجميل (٥) مرات العبارة التالية:",
                        scoreText = "(١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "( .................................................................................................... )",
                        alignment = TextAlignment.CENTER,
                        fontSizeSp = 15,
                        isBold = true
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٦/ الإملاء:",
                        scoreText = "(١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "تُرد القطعة الإملائية من قبل المعلم المراقب (أو اكتب نص الإملاء هنا ........................................)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 14
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureName = safeTeacher,
                        signatureRole = "أسأل الله لكم التوفيق والسداد • معلم المادة"
                    )
                ),
                footerNotes = "أسأل الله لكم التوفيق والسداد"
            )

            else -> DocumentContent(
                title = "نموذج أسئلة ${subject.displayNameAr} (فارغ) - $stageName",
                category = "امتحانات المدارس العراقية",
                isIraqiExam = true,
                examMinistry = "جمهورية العراق - وزارة التربية",
                examSchool = safeSchool,
                examSubject = subject.displayNameAr,
                examGrade = stageName,
                examTerm = termName,
                examYear = "٢٠٢٥ - ٢٠٢٦ م",
                examTime = if (subject == IraqiSubject.MATHEMATICS) "ساعتان ونصف" else "ساعتان",
                examNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (٢٠) درجة",
                teacherName = safeTeacher,
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س١/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\n   ١) ....................................................   ٢) ....................................................\n   ٣) ....................................................   ٤) ....................................................\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٢/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٣/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٤/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٥/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "س٦/ أجب عما يأتي:",
                        scoreText = "(٢٠ درجة)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "أ/ .................................................................................................... (١٠ درجات)\nب/ .................................................................................................... (١٠ درجات)",
                        alignment = TextAlignment.START,
                        fontSizeSp = 15
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureName = safeTeacher,
                        signatureRole = "أسأل الله لكم التوفيق والسداد • معلم / مدرس المادة"
                    )
                ),
                footerNotes = "أسأل الله لكم التوفيق والسداد • انتهت الأسئلة"
            )
        }
    }

    // 1. نموذج أسئلة اللغة العربية للمدارس العراقية (مطابق لصورة 1 وصورة 3)
    fun createIraqiArabicExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "أسئلة امتحان اللغة العربية - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "جمهورية العراق - وزارة التربية",
            examSchool = schoolName,
            examSubject = "اللغة العربية",
            examGrade = stageName,
            examTerm = termName,
            examYear = "2025 - 2026 م",
            examTime = "ساعة ونصف",
            examNote = "ملاحظة: أجب عن جميع الأسئلة مع مراعاة دقة الخط والقواعد",
            teacherName = teacherName,
            blocks = mutableListOf(
                // س١: التعبير والإنشاء
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س١/ التعبير والمحادثة:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "اكتب في أحد الموضوعين الآتيين:\n١- حادثٌ أفزعني (صف الحادث وما شعرت به وكيف تصرفت).\n٢- تهنئةٌ بالنجاح (اكتب رسالة تهنئة لصديقك بمناسبة تفوقه الدراسي).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٢: القواعد
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٢/ القواعد النحوية:",
                    scoreText = "(٣٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ استخرج المفعول به من الجمل التالية ثم بين علامة نصبه: (٤ درجات)\n   ١- ألقى الشاعرُ قصيدةً رائعةً.\n   ٢- يحترمُ الناسُ الإنسانَ المهذّبَ.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ احذف (كان وأخواتها) من إحدى الجملتين وغير ما يلزم تغييره: (٣ درجات)\n   ١- كانَ العالمُ محترماً بين قومه.\n   ٢- ليسَ العنبُ ناضجاً.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ج/ اكتب مفرد الكلمات التالية: (٣ درجات)\n   ١- محترمانِ: .....................  ٢- نخلتانِ: .....................  ٣- عالمانِ: .....................",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٣: الاختيارات والمبتدأ والخبر
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٣/ أجب عما يأتي:",
                    scoreText = "(١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ اختر الإجابة الصحيحة من بين الأقواس لـ (ثلاث فقط) مما يأتي: (٦ درجات)\n   ١- الفعل الماضي من كلمة القراءة هو: (يقرأُ ، قَرَأَ).\n   ٢- علامة بناء فعل الأمر في الفعل الصحيح هي: (السكونُ ، الفتحةُ).\n   ٣- أمسى تفيد التوقيت في: (الصباحِ ، المساءِ).\n   ٤- علامة الاسم المفرد المجرور بحرف الجر هي: (الضمةُ ، الكسرةُ).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ ميّز المبتدأ والخبر في الجمل التالية: (٤ درجات)\n   ١- العدلُ أساسُ الملكِ.\n   ٢- العراقُ موحّدٌ وشعبهُ أبيٌّ.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٤: التثنية وإن وأخواتها والإعراب
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٤/ التطبيقات اللغوية والإعراب:",
                    scoreText = "(١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ ثنّ إحدى الكلمات التالية في حالتي الرفع والنصب والجر: (ملعبٌ ، فائزةٌ). (٤ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ أدخل (إنّ أو كأنّ) على الجملتين التاليتين واضبط أواخر الكلمات بالشكل: (٤ درجات)\n   ١- النظافةُ واجبةٌ.\n   ٢- الصديقُ أخٌ وقتَ الشدة.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ج/ اعرب ما تحته خط لاثنين مما يأتي: (درجتان)\n   ١- الطالبُ نشيطٌ في دروسه.\n   ٢- انتصرَ الجيشُ على الأعداء.\n   ٣- كانَ المعلّمُ أباً مخلصاً.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٥: الخط العربي
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٥/ الخط العربي:",
                    scoreText = "(١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أعد كتابة العبارة التالية بخط الرقعة أو النسخ الواضح والجميل (خمس مرات):\n« الوِقَايَةُ خَيْرٌ مِنَ العِلاَجِ ، وَالعَقْلُ السَّلِيمُ فِي الجِسْمِ السَّلِيمِ »",
                    alignment = TextAlignment.CENTER,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#0F172A"
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٦: الإملاء
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٦/ الإملاء والاختبار الإملائي:",
                    scoreText = "(١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "(ترد القطعة الإملائية من قبل المعلم المراقب على ورقة الامتحان الخارجية)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 14,
                    textColorHex = "#475569"
                ),

                // التوقيع والخاتمة
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "أسأل الله لكم التوفيق والسداد والنجاح الباهر"
                )
            ),
            footerNotes = "انتهت الأسئلة • مع تمنياتنا لطلبتنا الأعزاء بالموفقية والنجاح الدائم"
        )
    }

    // 2. نموذج أسئلة الرياضيات للمدارس العراقية (مطابق لصورة 2 وصورة 4)
    fun createIraqiMathExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "أسئلة امتحان الرياضيات - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "جمهورية العراق - وزارة التربية",
            examSchool = schoolName,
            examSubject = "الرياضيات",
            examGrade = stageName,
            examTerm = termName,
            examYear = "2025 - 2026 م",
            examTime = "ساعتان ونصف",
            examNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (٢٠) درجة",
            teacherName = teacherName,
            blocks = mutableListOf(
                // س١: الفراغات والقسمة
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س١/ أجب عما يأتي:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ املأ الفراغات بما يناسبها لـ (خمس فقط): (١٠ درجات)\n   ١) ٥ مليار = ..................... عشرات الملايين.\n   ٢) العدد (١٥) أولي أو غير أولي: .....................\n   ٣) قرّب العدد لأقرب مليون: ٦٢٨٥٠٥٠ ≈ .....................\n   ٤) جد مكعب العدد ٣: ٣³ = .....................\n   ٥) رتب الأعداد من الأصغر إلى الأكبر (تصاعدياً): -٢٧ ، ١٧ ، -١٧ ، ٠ ، ٢٧\n   ٦) القيمة المكانية للرقم ٧ في العدد ٧٥٣٢١٠٠ هي: .....................",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ جد ناتج القسمة التالية موضحاً خطوات الحل: (١٠ درجات)\n   ١) ٢١٠٠٠ ÷ ٧ = .....................\n   ٢) ١٥٠٠ ÷ ٦٠ = .....................",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٢: المضاعف والقاسم والمساحة
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٢/ أجب عن فرعين فقط مما يأتي:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ جد المضاعف المشترك الأصغر (م. م. أ) والقاسم المشترك الأكبر (ق. م. أ) للأعداد (٩ ، ١٢).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ جد مربع الأعداد التالية: ٧² = ...... ، ١٥² = ...... ، ثم احسب الجذر التكعيبي: ∛٦٤ = ......",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ج/ ما مساحة مثلث طول قاعدته ١٢ سم وارتفاعه ٨ سم؟ (قانون مساحة المثلث = ½ × القاعدة × الارتفاع).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "د/ قرّب إلى أقرب جزء من عشرة:  ٠,٣٩٢ ≈ [     ]  ،  ٠,٠٦٤ ≈ [     ]",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٣: الهندسة والمستقيمات والكسور
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٣/ أجب عما يأتي:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ حدد إذا كان المستقيمان متوازيين (∥) أو متعامدين (⊥) أو متقاطعين وغير متعامدين في الحالات الهندسية المعطاة. (١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ لدى أنيس ٣/٥ لتر من عصير البرتقال شرب منه نصف (١/٢) الكمية، كم لتراً من العصير شرب أنيس؟ (١٠ درجات)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٤: الكسور والجذور والعمليات
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٤/ أجب عن جميع الفروع التالية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.MATH_FORMULA,
                    text = "٢/٣ - ٣/١٥ = ؟",
                    secondaryText = "جد ناتج طرح الكسور الاعتيادية موحداً المقامات وبأبسط صورة"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "١) جد قيمة الجذر التربيعي: √١٩٦ = .....................\n٢) اكتب العدد بالصورة الأسية: ٦٤٨ = (٢ × ٢ × ٢ × ٣ × ٣ × ٣ × ٣) = .....................\n٣) جد ناتج جمع الكسور العشرية: ٥,١١٣ + ١٣,٧٦ = .....................",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٥: التناسب ومسائل المحيط والكتلة
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٥/ أجب عن فرعين فقط مما يأتي:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ حل التناسب التالي باستعمال الكسور المتكافئة:  (١٥ / ٢١ = س / ٣٥)  ،  (ع / ٦٠ = ٤٤ / ١٢٠)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ب/ صحن دائري الشكل طول نصف قطره (٦ سم)، جد محيط الصحن الدائري (استعمل قيمة النسبة التقريبية π = ٣,١٤).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ج/ وزن أسطوانة غاز وهي ممتلئة ٢٥,٧٥٠ كغم ووزنها وهي فارغة ١٥,٣٠٠ كغم، ما وزن كمية الغاز التي تملأ الأسطوانة؟",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // س٦: العبارات الجبرية وترتيب العمليات
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٦/ أجب عما يأتي:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ جد قيمة العبارة الجبرية التالية باستعمال قيمة المتغير المعطاة:\n   ٣ (ح ÷ ٤)  عندما ح = ٢٨ .",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.MATH_FORMULA,
                    text = "(٣/٤ × ٢/٥) + (١/٣ ÷ ١/٩) = ؟",
                    secondaryText = "جد ناتج ترتيب العمليات الحسابية للأعداد والكسور"
                ),

                // التوقيع
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "مع تمنياتي القلبية لجميع طلبتي الأعزاء بالنجاح الباهر والتفوق"
                )
            ),
            footerNotes = "انتهت الأسئلة الوزارية • جمهورية العراق - وزارة التربية"
        )
    }

    // 3. نموذج أسئلة اللغة الإنجليزية للمدارس العراقية (مطابق لصورة 5)
    fun createIraqiEnglishExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "English Examination - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "Republic of Iraq - Ministry of Education",
            examSchool = schoolName,
            examSubject = "English Language",
            examGrade = stageName,
            examTerm = "Mid-Year & Final Examination (2025 - 2026)",
            examYear = "2025 - 2026",
            examTime = "Time: 2 Hours",
            examNote = "Note: Answer all questions clearly. Handwriting and spelling will be assessed.",
            teacherName = teacherName,
            blocks = mutableListOf(
                // Q1: Reading Comprehension
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q1/ Read the passage carefully then answer with (True) or (False) (Only 5):",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "Butterflies are insects. They have four wings. Before you see a butterfly, it starts its life as an egg and then changes into a caterpillar. After that, the caterpillar slowly changes into a beautiful adult butterfly. Most caterpillars eat plants and most butterflies eat the nectar (like honey) from flowers.",
                    alignment = TextAlignment.JUSTIFY,
                    fontSizeSp = 15,
                    textColorHex = "#0F172A"
                ),
                DocumentBlock(
                    type = BlockType.LIST,
                    listType = "NUMBERED_EN",
                    listItems = listOf(
                        "Butterflies have two wings. (          )",
                        "Butterflies are insects. (          )",
                        "Most butterflies eat nectar from flowers. (          )",
                        "The caterpillar changes into a bee. (          )",
                        "Most caterpillars eat plants. (          )",
                        "A butterfly starts its life as an egg. (          )"
                    )
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // Q2: Grammar and Functions
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q2/ A) Choose the correct word between brackets (Only 5):",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.LIST,
                    listType = "NUMBERED_EN",
                    listItems = listOf(
                        "I like karate ( and , but ) I don't like boxing.",
                        "Ali ( isn't , aren't ) from Iraq.",
                        "How many ( wing , wings ) do flies have?",
                        "( What , Where ) is your favorite sport?",
                        "I see my friends ( in , on ) Friday.",
                        "Most ants ( live , lives ) together in a big colony."
                    )
                ),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q2/ B) Match the questions in List (A) with answers in List (B):",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.TABLE,
                    tableHeaders = listOf("List A (Questions)", "List B (Answers)"),
                    tableRows = listOf(
                        listOf("1- What's the capital of Iraq?", "a- It's dangerous and strong."),
                        listOf("2- What's your favorite sport?", "b- It's Baghdad."),
                        listOf("3- Why are flies dangerous?", "c- My favorite sport is football."),
                        listOf("4- How many legs do ladybirds have?", "d- They carry diseases."),
                        listOf("5- What is the lion like?", "e- They have six legs.")
                    )
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // Q3: Vocabulary & Word Bank
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q3/ Complete the sentences with words from the box below (Only 5):",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "(( colony  —  curry  —  swimming  —  year  —  egg  —  hospital ))",
                    alignment = TextAlignment.CENTER,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#D97706"
                ),
                DocumentBlock(
                    type = BlockType.LIST,
                    listType = "NUMBERED_EN",
                    listItems = listOf(
                        "1- ..................... is a famous delicious Indian food.",
                        "2- Most ants live together in a ..................... .",
                        "3- ..................... is the best sport to keep your body healthy.",
                        "4- A butterfly starts its life as an ..................... .",
                        "5- There are twelve months in one ..................... .",
                        "6- A doctor works in a big modern ..................... ."
                    )
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // Q4: Spelling & Missing letters
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q4/ Spelling - Write the missing letters / Odd one out (Only 5):",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.LIST,
                    listType = "NUMBERED_EN",
                    listItems = listOf(
                        "m_c_roni  →  (macaroni)",
                        "Fr_nc_  →  (France)",
                        "r_nn_ng  →  (running)",
                        "T_nn_s  →  (Tennis)",
                        "E_y_t  →  (Egypt)",
                        "Iraqi , French , England , Japanese  (Circle the odd one)"
                    )
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),

                // Q5: Punctuation and Handwriting
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "Q5/ Re-write the sentence using proper punctuation marks and capital letters:",
                    scoreText = "(10 Marks)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "(( what does ali do on tuesday in baghdad ))",
                    alignment = TextAlignment.CENTER,
                    fontSizeSp = 16,
                    isBold = true,
                    textColorHex = "#0F172A"
                ),

                // Signature
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "Best Wishes of Success & Excellence! (Teacher of English)"
                )
            ),
            footerNotes = "End of Questions • Good Luck to All Pupils"
        )
    }

    // 4. نموذج أسئلة العلوم والفيزياء والكيمياء
    fun createIraqiScienceExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "أسئلة امتحان العلوم العامة - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "جمهورية العراق - وزارة التربية",
            examSchool = schoolName,
            examSubject = "العلوم العامة والفيزياء",
            examGrade = stageName,
            examTerm = termName,
            examYear = "2025 - 2026 م",
            examTime = "ساعتان",
            examNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (٢٠) درجة",
            teacherName = teacherName,
            blocks = mutableListOf(
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س١/ التعاريف والمفاهيم العلمية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "عرّف أربعةً فقط مما يأتي:\n١- التبخر والتكاثف.  ٢- المادة النقية.  ٣- الطاقة الشمسية.  ٤- الخلية الحية.  ٥- التيار الكهربائي.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٢/ التعاليل العلمية والتفسير:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "علل أربعةً فقط مما يأتي:\n١- تصنع أسلاك الكهرباء من النحاس وتغطى بالبلاستيك.\n٢- رؤية البرق قبل سماع الرعد في الأيام الممطرة.\n٣- تعد النباتات كائنات حية منتجة للغذاء.\n٤- تطفو قطعة الخشب فوق سطح الماء بينما يغرق المسمار الحديدي.\n٥- تجنب لمس الأجهزة الكهربائية والأيدي مبللة بالماء.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٣/ المقارنات العلمية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "قارن بين اثنين فقط مما يأتي:\n١- المركب الكيميائي والمخلوط.\n٢- الكتلة والوزن من حيث التعريف ووحدة القياس.\n٣- الدائرة الكهربائية المربوطة على التوالي والمربوطة على التوازي.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٤/ المسائل والقوانين الفيزيائية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "جسم كتلته (٢٠ كغم) يتحرك بسرعة معينة، احسب وزنه على سطح الأرض إذا علمت أن التعجيل الأرضي g = 9.8 م/ث².\n(قانون الوزن: و = ك × جـ).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٥/ الفراغات العلمية وصح وخطأ:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ضع كلمة (صح) أو كلمة (خطأ) أمام العبارات التالية مع تصحيح الخطأ إن وجد لـ (خمس فقط):\n١- تقاس القوة بوحدة النيوتن. (     )\n٢- تصنع بطاريات السيارات من خلايا جافة. (     )\n٣- تتكون جزيئة الماء من ذرتي هيدروجين وذرة أوكسجين H₂O. (     )\n٤- الصوت ينتقل في الفراغ المطلق أسرع من الهواء. (     )\n٥- النباتات تتنفس غاز ثنائي أوكسيد الكاربون ليلاً ونهاراً. (     )",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "مدرس مادة العلوم والفيزياء"
                )
            ),
            footerNotes = "تمنياتنا لكم بالتفوق العلمي والنجاح الدائم"
        )
    }

    // 5. نموذج أسئلة التربية الإسلامية والقرآن الكريم
    fun createIraqiIslamicExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "أسئلة امتحان التربية الإسلامية - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "جمهورية العراق - وزارة التربية",
            examSchool = schoolName,
            examSubject = "التربية الإسلامية والقرآن الكريم",
            examGrade = stageName,
            examTerm = termName,
            examYear = "2025 - 2026 م",
            examTime = "ساعتان",
            examNote = "ملاحظة: أجب عن جميع الأسئلة بعناية وتأنٍ",
            teacherName = teacherName,
            blocks = mutableListOf(
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س١/ القرآن الكريم وأحكام التلاوة والحفظ:",
                    scoreText = "(٢٥ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ اكتب من سورة (المائدة / النبأ / القلم) من قوله تعالى: ﴿....................................﴾ إلى قوله تعالى: ﴿....................................﴾ واضبط الكلمات بالشكل التام.\nب/ استخرج أحكام التلاوة (الإظهار القمري والإدغام الشمسي أو القلقلة) من الآية الكريمة المذكورة.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٢/ التفسير والمعاني القرآنية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ اشرح المعنى الإجمالي لقوله تعالى في الآية الكريمة.\nب/ بيّن معاني خمس من الكلمات القرآنية التالية: (العاديات ، ضبحاً ، نقعاً ، سجيل ، أبابيل).",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٣/ الحديث النبوي الشريف:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "اكتب حديثاً نبوياً شريفاً في (بر الوالدين / أو / النهي عن الغش) ثم اذكر أبرز ما يرشد إليه الحديث الشريف.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٤/ العقيدة الإسلامية والسيرة النبوية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "أ/ ما هي أركان الإيمان؟ واذكر صفات الرسل عليهم السلام.\nب/ تكلم بإيجاز عن هجرة النبي محمد ﷺ إلى المدينة المنورة والمؤاخاة بين المهاجرين والأنصار.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "مدرس التربية الإسلامية"
                )
            ),
            footerNotes = "وفقكم الله لكل خير وسدد خطاكم"
        )
    }

    // 6. نموذج أسئلة الاجتماعيات (التاريخ والجغرافية والوطنية)
    fun createIraqiSocialExam(
        stage: IraqiSchoolStage,
        term: IraqiExamTerm,
        schoolName: String,
        teacherName: String
    ): DocumentContent {
        val stageName = stage.displayNameAr
        val termName = term.displayNameAr

        return DocumentContent(
            title = "أسئلة امتحان مادة الاجتماعيات - $stageName",
            category = "امتحانات المدارس العراقية",
            isIraqiExam = true,
            examMinistry = "جمهورية العراق - وزارة التربية",
            examSchool = schoolName,
            examSubject = "الاجتماعيات (تاريخ، جغرافية، وطنية)",
            examGrade = stageName,
            examTerm = termName,
            examYear = "2025 - 2026 م",
            examTime = "ساعتان",
            examNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (٢٠) درجة",
            teacherName = teacherName,
            blocks = mutableListOf(
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س١/ التعاريف الجغرافية والتاريخية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "عرّف أربعةً فقط مما يأتي:\n١- السهل الرسوبي.  ٢- هلكرد.  ٣- نهر دجلة.  ٤- الحضارة السومرية.  ٥- الأهوار والمستنقعات.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٢/ التعاليل الجغرافية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "علل أربعةً فقط مما يأتي:\n١- تركز السكان في منطقة السهل الرسوبي في العراق.\n٢- سمي العراق قديماً ببلاد وادي الرافدين.\n٣- وفرة الموارد المائية في شمال العراق مقارنة بجنوبه.\n٤- انتشار زراعة النخيل في وسط وجنوب العراق.\n٥- تنوع التضاريس والمناخ في وطننا العراق.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٣/ الفراغات الجغرافية والتاريخية:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "املأ الفراغات التالية بما يناسبها لـ (خمس فقط):\n١- يجاور العراق من جهة الشمال دولة .....................\n٢- يقع العراق في الجزء الجنوبي الغربي من قارة .....................\n٣- يلتقي نهرا دجلة والفرات عند مدينة القرنة ليكونا .....................\n٤- أعلى قمة جبلية في العراق هي قمة جبل .....................\n٥- من أشهر ملوك بابل القديمة الملك الذي وضع مسلته الشهيرة هو .....................",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(type = BlockType.DIVIDER, text = "---"),
                DocumentBlock(
                    type = BlockType.HEADING,
                    text = "س٤/ سؤال الخريطة:",
                    scoreText = "(٢٠ درجة)",
                    alignment = TextAlignment.START,
                    fontSizeSp = 17,
                    isBold = true,
                    textColorHex = "#1E3A8A"
                ),
                DocumentBlock(
                    type = BlockType.PARAGRAPH,
                    text = "ارسم خريطة العراق موضحاً عليها:\n١- مجرى نهري دجلة والفرات.\n٢- العاصمة بغداد.\n٣- بحيرة الثرثار وسد الموصل.\n٤- هور الحمار في الجنوب.",
                    alignment = TextAlignment.START,
                    fontSizeSp = 15
                ),
                DocumentBlock(
                    type = BlockType.SIGNATURE,
                    signatureName = teacherName,
                    signatureRole = "مدرس مادة الاجتماعيات"
                )
            ),
            footerNotes = "تمنياتنا لكم بالتوفيق والنجاح الدائم"
        )
    }
}
