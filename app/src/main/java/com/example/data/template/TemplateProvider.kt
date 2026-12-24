package com.example.data.template

import com.example.data.model.DocumentContent
import java.util.UUID

data class DocumentTemplate(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val category: String,
    val iconName: String,
    val isIraqiExam: Boolean = true,
    val initialContent: DocumentContent
)

object TemplateProvider {

    val templates: List<DocumentTemplate> = listOf(
        DocumentTemplate(
            id = "official_iraqi_exam",
            titleAr = "النموذج الرسمي للأسئلة الامتحانية",
            titleEn = "Official Iraqi Exam Sheet",
            descriptionAr = "النموذج الموحد المفرغ بالترويسة الرسمية والأسئلة (س١ - س٥) وتوزيع الدرجات والذيل المؤطر",
            category = "امتحانات المدارس العراقية",
            iconName = "school",
            isIraqiExam = true,
            initialContent = IraqiExamTemplates.generateIraqiExam(
                stage = IraqiSchoolStage.PRIMARY_5,
                subject = IraqiSubject.MATHEMATICS,
                term = IraqiExamTerm.FINAL_ROUND_1
            )
        )
    )

    fun getTemplateById(id: String): DocumentTemplate {
        return templates.firstOrNull { it.id == id } ?: templates.first()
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
