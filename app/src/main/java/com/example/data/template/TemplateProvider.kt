package com.example.data.template

import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment
import java.util.UUID

data class DocumentTemplate(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val category: String,
    val iconName: String,
    val isIraqiExam: Boolean = false,
    val initialContent: DocumentContent
)

object TemplateProvider {

    val templates: List<DocumentTemplate> = listOf(
        // ==================== نماذج المدارس العراقية (رابع ابتدائي - سادس إعدادي) ====================
        DocumentTemplate(
            id = "iraqi_blank_exam",
            titleAr = "نموذج امتحاني فارغ للتعبئة (هيدر وفوتر رسمي)",
            titleEn = "Blank Iraqi Exam Template",
            descriptionAr = "ترويسة وزارية عراقية، ملاحظة الامتحان، ٦ أسئلة مفرغة بفروع ودرجات وفوتر جاهز للتعبئة",
            category = "امتحانات المدارس العراقية",
            iconName = "post_add",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiBlankFillableExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                subject = IraqiSubject.MATHEMATICS,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية / م",
                teacherName = "معلم / مدرس المادة"
            )
        ),
        DocumentTemplate(
            id = "iraqi_blank_arabic",
            titleAr = "نموذج لغة عربية فارغ (تعبير، قواعد، خط، إملاء)",
            titleEn = "Blank Arabic Exam",
            descriptionAr = "نموذج اللغة العربية المفرغ بتوزيع الدرجات الرسمي والترويسة الثلاثية وخاتمة المعلم",
            category = "امتحانات المدارس العراقية",
            iconName = "menu_book",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiBlankFillableExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                subject = IraqiSubject.ARABIC,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية / م",
                teacherName = "معلم مادة اللغة العربية"
            )
        ),
        DocumentTemplate(
            id = "iraqi_arabic_exam",
            titleAr = "أسئلة اللغة العربية (نموذج استرشادي)",
            titleEn = "Iraqi Arabic Exam",
            descriptionAr = "تعبير، قواعد (مفعول به، كان وإن)، إعراب، خط 5 مرات، إملاء، وترويسة رسمية",
            category = "امتحانات المدارس العراقية",
            iconName = "menu_book",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiArabicExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية / م",
                teacherName = "معلم مادة اللغة العربية"
            )
        ),
        DocumentTemplate(
            id = "iraqi_math_exam",
            titleAr = "أسئلة الرياضيات الوزارية (المدارس العراقية)",
            titleEn = "Iraqi Mathematics Exam",
            descriptionAr = "ملاحظة 5 أسئلة، كسور، جذور، معادلات، زوايا، م.م.أ وق.م.أ، ومسائل كلامية",
            category = "امتحانات المدارس العراقية",
            iconName = "calculate",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiMathExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية",
                teacherName = "معلم / مدرس الرياضيات"
            )
        ),
        DocumentTemplate(
            id = "iraqi_english_exam",
            titleAr = "أسئلة اللغة الإنجليزية (English Examination)",
            titleEn = "Iraqi English Exam",
            descriptionAr = "Passage, True/False, Grammar choices, Match List A & B, Word bank, Spelling",
            category = "امتحانات المدارس العراقية",
            iconName = "language",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiEnglishExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                term = IraqiExamTerm.MID_YEAR,
                schoolName = "Primary / Intermediate School",
                teacherName = "Teacher of English"
            )
        ),
        DocumentTemplate(
            id = "iraqi_science_exam",
            titleAr = "أسئلة العلوم والفيزياء (المدارس العراقية)",
            titleEn = "Iraqi Science & Physics Exam",
            descriptionAr = "تعاريف، تعاليل، مقارنات، مسائل قوانين فيزيائية، صح وخطأ، وتوزيع درجات",
            category = "امتحانات المدارس العراقية",
            iconName = "science",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiScienceExam(
                stage = IraqiSchoolStage.INTERMEDIATE_1,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ المتوسطة / الإعدادية",
                teacherName = "مدرس مادة العلوم والفيزياء"
            )
        ),
        DocumentTemplate(
            id = "iraqi_islamic_exam",
            titleAr = "أسئلة التربية الإسلامية والقرآن الكريم",
            titleEn = "Iraqi Islamic Studies Exam",
            descriptionAr = "أحكام التلاوة، القرآن الكريم، التفسير والمعاني، الحديث النبوي الشريف، والعقيدة",
            category = "امتحانات المدارس العراقية",
            iconName = "auto_stories",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiIslamicExam(
                stage = IraqiSchoolStage.PRIMARY_6,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية / المتوسطة",
                teacherName = "معلم التربية الإسلامية"
            )
        ),
        DocumentTemplate(
            id = "iraqi_social_exam",
            titleAr = "أسئلة الاجتماعيات (التاريخ والجغرافية)",
            titleEn = "Iraqi Social Studies Exam",
            descriptionAr = "تعاريف جغرافية، تعاليل، فراغات تاريخية، وسؤال خريطة العراق والمحافظات",
            category = "امتحانات المدارس العراقية",
            iconName = "public",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.createIraqiSocialExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                term = IraqiExamTerm.FINAL_ROUND_1,
                schoolName = "إدارة مدرسة ............ الابتدائية",
                teacherName = "معلم مادة الاجتماعيات"
            )
        ),

        // ==================== نماذج عامة وإدارية ====================
        DocumentTemplate(
            id = "formal_letter",
            titleAr = "نموذج خطاب رسمي / طلب إداري",
            titleEn = "Official Formal Letter",
            descriptionAr = "خطاب رسمي موجه لجهة حكومية أو شركة مع الديباجة والصيغة الرسمية والتوقيع",
            category = "خطابات رسمية",
            iconName = "mail",
            isIraqiExam = false,
            initialContent = DocumentContent(
                title = "خطاب طلب إداري رسمي",
                category = "خطابات رسمية",
                institutionHeader = "جمهورية العراق | طلب رسمي عام",
                documentDate = "التاريخ: ........................ م",
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        alignment = TextAlignment.CENTER,
                        fontSizeSp = 18,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "سعادة الأستاذ / .................................................... المحترم\nالمنصب / الإدارة: ....................................................\nالسلام عليكم ورحمة الله وبركاته،،، أما بعد:",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = false
                    ),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "الموضوع: طلب ....................................................",
                        alignment = TextAlignment.CENTER,
                        fontSizeSp = 17,
                        isBold = true,
                        isUnderline = true,
                        textColorHex = "#0F172A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "يطيب لي في البداية أن أتقدم لسيادتكم بوافر التقدير والاحترام لجهودكم الملموسة. وبالإشارة إلى الموضوع أعلاه، أرجو من سعادتكم التكرم بالموافقة على الطلب الموضح أدناه، وذلك نظراً للحاجة الماسة وفقاً للتفاصيل التالية:",
                        alignment = TextAlignment.JUSTIFY,
                        fontSizeSp = 16
                    ),
                    DocumentBlock(
                        type = BlockType.LIST,
                        listType = "NUMBERED_AR",
                        listItems = listOf(
                            "البيان الأول: ....................................................",
                            "البيان الثاني والمسوغات النظامية: ....................................................",
                            "المرفقات الداعمة للطلب: ...................................................."
                        )
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "شاكراً ومقدراً حسن تعاونكم ودعمكم المستمر.\nوتفضلوا بقبول خالص التحية والتقدير والاحترام.",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16,
                        isBold = true
                    ),
                    DocumentBlock(
                        type = BlockType.SIGNATURE,
                        signatureName = "الاسم: ....................................................",
                        signatureRole = "رقم الهوية / الجوال: ...................................................."
                    )
                ),
                footerNotes = "نسخة محفوظة في السجل الإداري"
            )
        ),

        DocumentTemplate(
            id = "resume_cv",
            titleAr = "سيرة ذاتية احترافية (CV)",
            titleEn = "Professional Resume",
            descriptionAr = "قالب سيرة ذاتية عصري مع أقسام المهارات، الخبرات، والتعليم وإمكانية إضافة صورة شخصية",
            category = "سيرة ذاتية",
            iconName = "badge",
            isIraqiExam = false,
            initialContent = DocumentContent(
                title = "السيرة الذاتية المهنية",
                category = "سيرة ذاتية",
                institutionHeader = "السيرة الذاتية المهنية | Curriculum Vitae",
                documentDate = "تحديث: 2026",
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "الاسم الكامل: أحمد حسين علي",
                        alignment = TextAlignment.START,
                        fontSizeSp = 24,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "المسمى الوظيفي: مدرس / مهندس تقني | بغداد، العراق\nالبريد: email@example.com | الهاتف: +964 770 000 0000",
                        alignment = TextAlignment.START,
                        fontSizeSp = 14,
                        textColorHex = "#475569"
                    ),
                    DocumentBlock(
                        type = BlockType.DIVIDER,
                        text = "---"
                    ),
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "١. النبذة المهنية والملخص التنفيذي",
                        alignment = TextAlignment.START,
                        fontSizeSp = 18,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "متخصص ذو خبرة تزيد عن ٥ سنوات في التعليم وتطوير المناهج وإعداد النماذج الامتحانية بدقة عالية وفق المعايير الوزارية.",
                        alignment = TextAlignment.JUSTIFY,
                        fontSizeSp = 15
                    )
                ),
                footerNotes = "المراجع وشهادات الخبرة متوفرة عند الطلب"
            )
        ),

        DocumentTemplate(
            id = "blank_doc",
            titleAr = "مستند فارغ جديد (مثل وورد)",
            titleEn = "Blank Document",
            descriptionAr = "صفحة بيضاء فارغة لكتابة أي نموذج أو امتحان بحرية تامة وإضافة الصور والرموز",
            category = "مستند فارغ",
            iconName = "note_add",
            isIraqiExam = false,
            initialContent = DocumentContent(
                title = "مستند جديد بدون عنوان",
                category = "مستند فارغ",
                institutionHeader = "",
                documentDate = "",
                blocks = mutableListOf(
                    DocumentBlock(
                        type = BlockType.HEADING,
                        text = "عنوان المستند أو الامتحان",
                        alignment = TextAlignment.START,
                        fontSizeSp = 24,
                        isBold = true,
                        textColorHex = "#1E3A8A"
                    ),
                    DocumentBlock(
                        type = BlockType.PARAGRAPH,
                        text = "ابدأ بكتابة الأسئلة هنا بحرية تامة كما في برنامج وورد، يمكنك استخدام شريط الأدوات بالأسفل لإضافة الحركات والتشكيل العربي، رموز الرياضيات، الإدخال الصوتي، وتغيير حجم الخط والألوان...",
                        alignment = TextAlignment.START,
                        fontSizeSp = 16
                    )
                ),
                footerNotes = ""
            )
        )
    )

    fun getTemplateById(id: String): DocumentTemplate {
        return templates.firstOrNull { it.id == id } ?: templates.last()
    }

    fun createFreshContentFromTemplate(id: String): DocumentContent {
        val template = getTemplateById(id)
        val original = template.initialContent
        return DocumentContent(
            title = original.title,
            category = original.category,
            institutionHeader = original.institutionHeader,
            documentDate = original.documentDate,
            footerNotes = original.footerNotes,
            isIraqiExam = original.isIraqiExam,
            examMinistry = original.examMinistry,
            examSchool = original.examSchool,
            examSubject = original.examSubject,
            examGrade = original.examGrade,
            examTerm = original.examTerm,
            examYear = original.examYear,
            examTime = original.examTime,
            examNote = original.examNote,
            teacherName = original.teacherName,
            blocks = original.blocks.map { b ->
                b.copy(
                    id = UUID.randomUUID().toString(),
                    listItems = b.listItems.toList(),
                    tableHeaders = b.tableHeaders.toList(),
                    tableRows = b.tableRows.map { it.toList() }
                )
            }.toMutableList()
        )
    }
}
