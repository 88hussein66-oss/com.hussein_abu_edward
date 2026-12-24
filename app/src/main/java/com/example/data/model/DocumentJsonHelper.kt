package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

object DocumentJsonHelper {

    fun toJson(content: DocumentContent): String {
        val root = JSONObject()
        root.put("title", content.title)
        root.put("category", content.category)
        root.put("institutionHeader", content.institutionHeader)
        root.put("documentDate", content.documentDate)
        root.put("footerNotes", content.footerNotes)

        // Iraqi Exam fields
        root.put("isIraqiExam", content.isIraqiExam)
        root.put("examMinistry", content.examMinistry)
        root.put("examSchool", content.examSchool)
        root.put("examSubject", content.examSubject)
        root.put("examGrade", content.examGrade)
        root.put("examTerm", content.examTerm)
        root.put("examYear", content.examYear)
        root.put("examTime", content.examTime)
        root.put("examNote", content.examNote)
        root.put("teacherName", content.teacherName)

        val blocksArray = JSONArray()
        for (block in content.blocks) {
            val bObj = JSONObject()
            bObj.put("id", block.id)
            bObj.put("type", block.type.name)
            bObj.put("text", block.text)
            bObj.put("secondaryText", block.secondaryText)
            bObj.put("scoreText", block.scoreText)
            bObj.put("alignment", block.alignment.name)
            bObj.put("fontSizeSp", block.fontSizeSp)
            bObj.put("lineSpacingExtraSp", block.lineSpacingExtraSp)
            bObj.put("topSpacingDp", block.topSpacingDp)
            bObj.put("bottomSpacingDp", block.bottomSpacingDp)
            bObj.put("isBold", block.isBold)
            bObj.put("isItalic", block.isItalic)
            bObj.put("isUnderline", block.isUnderline)
            bObj.put("textColorHex", block.textColorHex)
            bObj.put("backgroundColorHex", block.backgroundColorHex)
            bObj.put("imageUri", block.imageUri ?: "")
            bObj.put("imageWidthPercent", block.imageWidthPercent)
            bObj.put("imageWrapMode", block.imageWrapMode)
            bObj.put("imageHeightDp", block.imageHeightDp)
            bObj.put("imageOffsetXPercent", block.imageOffsetXPercent.toDouble())
            bObj.put("imageOffsetYDp", block.imageOffsetYDp.toDouble())
            bObj.put("imageAlpha", block.imageAlpha.toDouble())
            bObj.put("listType", block.listType)
            bObj.put("signatureName", block.signatureName)
            bObj.put("signatureRole", block.signatureRole)

            val listArr = JSONArray()
            for (item in block.listItems) {
                listArr.put(item)
            }
            bObj.put("listItems", listArr)

            val headersArr = JSONArray()
            for (h in block.tableHeaders) {
                headersArr.put(h)
            }
            bObj.put("tableHeaders", headersArr)

            val rowsArr = JSONArray()
            for (row in block.tableRows) {
                val rowArr = JSONArray()
                for (cell in row) {
                    rowArr.put(cell)
                }
                rowsArr.put(rowArr)
            }
            bObj.put("tableRows", rowsArr)

            blocksArray.put(bObj)
        }
        root.put("blocks", blocksArray)

        return root.toString()
    }

    fun fromJson(jsonStr: String): DocumentContent {
        if (jsonStr.isBlank()) return DocumentContent()
        return try {
            val root = JSONObject(jsonStr)
            val title = root.optString("title", "")
            val category = root.optString("category", "مستند عام")
            val institutionHeader = root.optString("institutionHeader", "")
            val documentDate = root.optString("documentDate", "")
            val footerNotes = root.optString("footerNotes", "")

            val isIraqiExam = root.optBoolean("isIraqiExam", false)
            val examMinistry = root.optString("examMinistry", "جمهورية العراق - وزارة التربية")
            val examSchool = root.optString("examSchool", "إدارة مدرسة ............ الابتدائية")
            val examSubject = root.optString("examSubject", "اللغة العربية")
            val examGrade = root.optString("examGrade", "الصف الخامس الابتدائي")
            val examTerm = root.optString("examTerm", "أسئلة امتحانات نهاية السنة (الدور الأول)")
            val examYear = root.optString("examYear", "2025 - 2026 م")
            val examTime = root.optString("examTime", "ساعة ونصف")
            val examNote = root.optString("examNote", "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (20) درجة")
            val teacherName = root.optString("teacherName", "معلم المادة")

            val blocks = mutableListOf<DocumentBlock>()
            val blocksArray = root.optJSONArray("blocks")
            if (blocksArray != null) {
                for (i in 0 until blocksArray.length()) {
                    val bObj = blocksArray.optJSONObject(i) ?: continue
                    val typeStr = bObj.optString("type", BlockType.PARAGRAPH.name)
                    val type = try {
                        BlockType.valueOf(typeStr)
                    } catch (e: Exception) {
                        BlockType.PARAGRAPH
                    }
                    val alignStr = bObj.optString("alignment", TextAlignment.START.name)
                    val alignment = try {
                        TextAlignment.valueOf(alignStr)
                    } catch (e: Exception) {
                        TextAlignment.START
                    }

                    val listItems = mutableListOf<String>()
                    val listArr = bObj.optJSONArray("listItems")
                    if (listArr != null) {
                        for (j in 0 until listArr.length()) {
                            listItems.add(listArr.optString(j, ""))
                        }
                    }

                    val tableHeaders = mutableListOf<String>()
                    val headersArr = bObj.optJSONArray("tableHeaders")
                    if (headersArr != null) {
                        for (j in 0 until headersArr.length()) {
                            tableHeaders.add(headersArr.optString(j, ""))
                        }
                    }

                    val tableRows = mutableListOf<List<String>>()
                    val rowsArr = bObj.optJSONArray("tableRows")
                    if (rowsArr != null) {
                        for (j in 0 until rowsArr.length()) {
                            val rowArr = rowsArr.optJSONArray(j)
                            if (rowArr != null) {
                                val row = mutableListOf<String>()
                                for (k in 0 until rowArr.length()) {
                                    row.add(rowArr.optString(k, ""))
                                }
                                tableRows.add(row)
                            }
                        }
                    }

                    val block = DocumentBlock(
                        id = bObj.optString("id", java.util.UUID.randomUUID().toString()),
                        type = type,
                        text = bObj.optString("text", ""),
                        secondaryText = bObj.optString("secondaryText", ""),
                        scoreText = bObj.optString("scoreText", ""),
                        alignment = alignment,
                        fontSizeSp = bObj.optInt("fontSizeSp", 16),
                        lineSpacingExtraSp = bObj.optInt("lineSpacingExtraSp", 8),
                        topSpacingDp = bObj.optInt("topSpacingDp", 0),
                        bottomSpacingDp = bObj.optInt("bottomSpacingDp", 4),
                        isBold = bObj.optBoolean("isBold", false),
                        isItalic = bObj.optBoolean("isItalic", false),
                        isUnderline = bObj.optBoolean("isUnderline", false),
                        textColorHex = bObj.optString("textColorHex", "#0F172A"),
                        backgroundColorHex = bObj.optString("backgroundColorHex", "TRANSPARENT"),
                        imageUri = bObj.optString("imageUri").takeIf { it.isNotBlank() },
                        imageWidthPercent = bObj.optInt("imageWidthPercent", 60),
                        imageWrapMode = bObj.optString("imageWrapMode", "INLINE"),
                        imageHeightDp = bObj.optInt("imageHeightDp", 0),
                        imageOffsetXPercent = bObj.optDouble("imageOffsetXPercent", 0.5).toFloat().coerceIn(0f, 1f),
                        imageOffsetYDp = bObj.optDouble("imageOffsetYDp", 60.0).toFloat().coerceAtLeast(0f),
                        imageAlpha = bObj.optDouble("imageAlpha", 1.0).toFloat().coerceIn(0.15f, 1f),
                        listItems = listItems,
                        listType = bObj.optString("listType", "BULLET"),
                        tableHeaders = tableHeaders,
                        tableRows = tableRows,
                        signatureName = bObj.optString("signatureName", ""),
                        signatureRole = bObj.optString("signatureRole", "")
                    )
                    blocks.add(block)
                }
            }

            DocumentContent(
                title = title,
                category = category,
                institutionHeader = institutionHeader,
                documentDate = documentDate,
                blocks = blocks,
                footerNotes = footerNotes,
                isIraqiExam = isIraqiExam,
                examMinistry = examMinistry,
                examSchool = examSchool,
                examSubject = examSubject,
                examGrade = examGrade,
                examTerm = examTerm,
                examYear = examYear,
                examTime = examTime,
                examNote = examNote,
                teacherName = teacherName
            )
        } catch (e: Exception) {
            DocumentContent(title = "مستند بدون عنوان")
        }
    }
}
