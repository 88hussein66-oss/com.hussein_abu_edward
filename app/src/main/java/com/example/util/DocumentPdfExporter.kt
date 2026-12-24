package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DocumentPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 standard width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 standard height in points
    private const val MARGIN = 36f

    fun generatePdfFile(context: Context, content: DocumentContent): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawDocumentContent(context, canvas, content, PAGE_WIDTH, PAGE_HEIGHT)

        document.finishPage(page)

        val outputDir = File(context.cacheDir, "exported_documents")
        if (!outputDir.exists()) outputDir.mkdirs()

        val safeTitle = content.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_").take(30)
        val file = File(outputDir, "${safeTitle}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun sharePdf(context: Context, content: DocumentContent) {
        val file = generatePdfFile(context, content)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, content.title)
            putExtra(Intent.EXTRA_TEXT, "مستند مصدّر: ${content.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة المستند PDF"))
    }

    fun printDocument(context: Context, content: DocumentContent) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${content.title.ifBlank { "مستند" }}_طباعة"

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var pdfFile: File? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }

                    val info = PrintDocumentInfo.Builder(jobName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()

                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        pdfFile = generatePdfFile(context, content)
                        val inStream = FileInputStream(pdfFile)
                        val outStream = FileOutputStream(destination?.fileDescriptor)

                        val buf = ByteArray(16384)
                        var bytesRead: Int
                        while (inStream.read(buf).also { bytesRead = it } > 0) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                inStream.close()
                                outStream.close()
                                return
                            }
                            outStream.write(buf, 0, bytesRead)
                        }
                        inStream.close()
                        outStream.close()
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            },
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()
        )
    }

    private fun drawDocumentContent(
        context: Context,
        canvas: Canvas,
        content: DocumentContent,
        width: Int,
        height: Int
    ) {
        // Draw elegant page background
        val bgPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Draw decorative outer border
        val borderPaint = Paint().apply {
            color = if (content.isIraqiExam) Color.rgb(30, 58, 138) else Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = if (content.isIraqiExam) 2f else 1.5f
        }
        canvas.drawRect(16f, 16f, width - 16f, height - 16f, borderPaint)

        if (content.isIraqiExam) {
            // Secondary inner border for official exam look
            val innerBorderPaint = Paint().apply {
                color = Color.rgb(180, 83, 9) // subtle gold/amber
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            canvas.drawRect(20f, 20f, width - 20f, height - 20f, innerBorderPaint)
        }

        var currentY = MARGIN + 6f

        // Draw Iraqi Official Exam Header
        if (content.isIraqiExam) {
            val labelPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerBasmalah = Paint().apply {
                color = Color.rgb(30, 58, 138)
                textSize = 11.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerExamTitle = Paint().apply {
                color = Color.rgb(180, 83, 9)
                textSize = 10.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textPaint = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 9.5f
                isAntiAlias = true
            }

            // Line 1:
            // Right: Ministry
            val ministryText = content.examMinistry
            canvas.drawText(ministryText, width - MARGIN - labelPaint.measureText(ministryText), currentY + 10f, labelPaint)

            // Center: Basmalah
            val basmalah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
            canvas.drawText(basmalah, (width - centerBasmalah.measureText(basmalah)) / 2f, currentY + 10f, centerBasmalah)

            // Left: Subject
            val subjectText = "المادة: ${content.examSubject}"
            canvas.drawText(subjectText, MARGIN, currentY + 10f, labelPaint)

            currentY += 15f

            // Line 2:
            // Right: School
            val schoolText = content.examSchool
            canvas.drawText(schoolText, width - MARGIN - textPaint.measureText(schoolText), currentY + 10f, textPaint)

            // Center: Exam Term
            val termText = content.examTerm
            canvas.drawText(termText, (width - centerExamTitle.measureText(termText)) / 2f, currentY + 10f, centerExamTitle)

            // Left: Grade
            val gradeText = "الصف: ${content.examGrade}"
            canvas.drawText(gradeText, MARGIN, currentY + 10f, labelPaint)

            currentY += 15f

            // Line 3:
            // Center: Year
            val yearText = "العام الدراسي: ${content.examYear}"
            canvas.drawText(yearText, (width - textPaint.measureText(yearText)) / 2f, currentY + 10f, textPaint)

            // Left: Time
            val timeText = "الوقت: ${content.examTime}"
            canvas.drawText(timeText, MARGIN, currentY + 10f, textPaint)

            currentY += 18f

            // Header dividing line
            val dividerPaint = Paint().apply {
                color = Color.rgb(30, 58, 138)
                strokeWidth = 1.2f
            }
            canvas.drawLine(MARGIN, currentY, width - MARGIN, currentY, dividerPaint)
            currentY += 10f

            // Note Banner (ملاحظة: أجب عن خمسة أسئلة فقط...)
            if (content.examNote.isNotBlank()) {
                val bannerPaint = Paint().apply {
                    color = Color.rgb(254, 243, 199) // amber light container
                    style = Paint.Style.FILL
                }
                val bannerRect = RectF(MARGIN, currentY, width - MARGIN, currentY + 20f)
                canvas.drawRoundRect(bannerRect, 4f, 4f, bannerPaint)

                val notePaint = Paint().apply {
                    color = Color.rgb(180, 83, 9)
                    textSize = 9.5f
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val noteX = (width - notePaint.measureText(content.examNote)) / 2f
                canvas.drawText(content.examNote, noteX.coerceAtLeast(MARGIN + 6f), currentY + 14f, notePaint)
                currentY += 28f
            }
        } else if (content.institutionHeader.isNotBlank() || content.documentDate.isNotBlank()) {
            // General Header
            val headerPaint = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 10f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            if (content.institutionHeader.isNotBlank()) {
                canvas.drawText(content.institutionHeader, width - MARGIN - headerPaint.measureText(content.institutionHeader), currentY, headerPaint)
            }
            if (content.documentDate.isNotBlank()) {
                canvas.drawText(content.documentDate, MARGIN, currentY, headerPaint)
            }
            currentY += 18f

            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            canvas.drawLine(MARGIN, currentY, width - MARGIN, currentY, linePaint)
            currentY += 15f
        }

        // Draw each block
        for (block in content.blocks) {
            if (currentY > height - MARGIN - 30f) break // Stop if page bounds reached

            // Draw score indicator if present on question heading or paragraph
            if (block.scoreText.isNotBlank()) {
                val scorePaint = Paint().apply {
                    color = Color.rgb(180, 83, 9)
                    textSize = 10f
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(block.scoreText, MARGIN, currentY + 14f, scorePaint)
            }

            when (block.type) {
                BlockType.HEADING -> {
                    val paint = Paint().apply {
                        color = parseColor(block.textColorHex, Color.rgb(30, 58, 138))
                        textSize = block.fontSizeSp.toFloat().coerceIn(14f, 22f)
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, if (block.isBold) Typeface.BOLD else Typeface.NORMAL)
                        isUnderlineText = block.isUnderline
                    }
                    val text = block.text
                    val x = when (block.alignment) {
                        TextAlignment.CENTER -> (width - paint.measureText(text)) / 2f
                        TextAlignment.START -> width - MARGIN - paint.measureText(text) // RTL default
                        TextAlignment.END -> MARGIN
                        TextAlignment.JUSTIFY -> width - MARGIN - paint.measureText(text)
                    }
                    canvas.drawText(text, x.coerceAtLeast(MARGIN), currentY + paint.textSize, paint)
                    currentY += paint.textSize + 8f
                }

                BlockType.PARAGRAPH -> {
                    val paint = Paint().apply {
                        color = parseColor(block.textColorHex, Color.rgb(15, 23, 42))
                        textSize = block.fontSizeSp.toFloat().coerceIn(11f, 16f)
                        isAntiAlias = true
                        val style = when {
                            block.isBold && block.isItalic -> Typeface.BOLD_ITALIC
                            block.isBold -> Typeface.BOLD
                            block.isItalic -> Typeface.ITALIC
                            else -> Typeface.NORMAL
                        }
                        typeface = Typeface.create(Typeface.DEFAULT, style)
                        isUnderlineText = block.isUnderline
                    }

                    // Word wrap paragraph
                    val availableWidth = width - (MARGIN * 2) - if (block.scoreText.isNotBlank()) 60f else 0f
                    val words = block.text.split(" ", "\n")
                    var lineBuffer = StringBuilder()

                    for (word in words) {
                        val testLine = if (lineBuffer.isEmpty()) word else "${lineBuffer} $word"
                        if (paint.measureText(testLine) > availableWidth) {
                            if (lineBuffer.isNotEmpty()) {
                                val lineStr = lineBuffer.toString()
                                val x = when (block.alignment) {
                                    TextAlignment.CENTER -> (width - paint.measureText(lineStr)) / 2f
                                    TextAlignment.START -> width - MARGIN - paint.measureText(lineStr)
                                    TextAlignment.END -> MARGIN
                                    TextAlignment.JUSTIFY -> width - MARGIN - paint.measureText(lineStr)
                                }
                                canvas.drawText(lineStr, x.coerceAtLeast(MARGIN), currentY + paint.textSize, paint)
                                currentY += paint.textSize + 5f
                                lineBuffer = StringBuilder(word)
                            } else {
                                canvas.drawText(word, MARGIN, currentY + paint.textSize, paint)
                                currentY += paint.textSize + 5f
                            }
                        } else {
                            lineBuffer.append(if (lineBuffer.isEmpty()) word else " $word")
                        }
                    }

                    if (lineBuffer.isNotEmpty()) {
                        val lineStr = lineBuffer.toString()
                        val x = when (block.alignment) {
                            TextAlignment.CENTER -> (width - paint.measureText(lineStr)) / 2f
                            TextAlignment.START -> width - MARGIN - paint.measureText(lineStr)
                            TextAlignment.END -> MARGIN
                            TextAlignment.JUSTIFY -> width - MARGIN - paint.measureText(lineStr)
                        }
                        canvas.drawText(lineStr, x.coerceAtLeast(MARGIN), currentY + paint.textSize, paint)
                        currentY += paint.textSize + 8f
                    }
                }

                BlockType.MATH_FORMULA -> {
                    // Draw math box
                    val boxPaint = Paint().apply {
                        color = Color.rgb(241, 245, 249)
                        style = Paint.Style.FILL
                    }
                    val boxRect = RectF(MARGIN, currentY, width - MARGIN, currentY + 38f)
                    canvas.drawRoundRect(boxRect, 6f, 6f, boxPaint)

                    val mathPaint = Paint().apply {
                        color = Color.rgb(30, 58, 138)
                        textSize = 14f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val formulaX = (width - mathPaint.measureText(block.text)) / 2f
                    canvas.drawText(block.text, formulaX.coerceAtLeast(MARGIN + 10f), currentY + 18f, mathPaint)

                    if (block.secondaryText.isNotBlank()) {
                        val secPaint = Paint().apply {
                            color = Color.rgb(100, 116, 139)
                            textSize = 10f
                            isAntiAlias = true
                        }
                        val secX = (width - secPaint.measureText(block.secondaryText)) / 2f
                        canvas.drawText(block.secondaryText, secX.coerceAtLeast(MARGIN + 10f), currentY + 32f, secPaint)
                    }
                    currentY += 46f
                }

                BlockType.LIST -> {
                    val listPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 11.5f
                        isAntiAlias = true
                    }
                    for ((index, item) in block.listItems.withIndex()) {
                        val prefix = when (block.listType) {
                            "NUMBERED_AR" -> "${ArabicAndMathSymbols.toArabicNumerals((index + 1).toString())}) "
                            "NUMBERED_EN" -> "${index + 1}) "
                            else -> "• "
                        }
                        val fullLine = "$prefix$item"
                        val x = width - MARGIN - listPaint.measureText(fullLine)
                        canvas.drawText(fullLine, x.coerceAtLeast(MARGIN), currentY + listPaint.textSize, listPaint)
                        currentY += listPaint.textSize + 6f
                    }
                    currentY += 6f
                }

                BlockType.TABLE -> {
                    val tableWidth = width - (MARGIN * 2)
                    val cols = block.tableHeaders.size.coerceAtLeast(1)
                    val colWidth = tableWidth / cols
                    val cellHeight = 20f

                    // Draw Table Header
                    val headerBg = Paint().apply {
                        color = Color.rgb(224, 231, 255)
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(MARGIN, currentY, width - MARGIN, currentY + cellHeight, headerBg)

                    val textPaint = Paint().apply {
                        color = Color.rgb(30, 58, 138)
                        textSize = 10f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }

                    for (c in 0 until cols) {
                        val hText = block.tableHeaders.getOrNull(c) ?: ""
                        val cx = width - MARGIN - ((c + 1) * colWidth) + (colWidth - textPaint.measureText(hText)) / 2f
                        canvas.drawText(hText, cx.coerceAtLeast(MARGIN), currentY + 14f, textPaint)
                    }

                    val gridPaint = Paint().apply {
                        color = Color.rgb(203, 213, 225)
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                    canvas.drawRect(MARGIN, currentY, width - MARGIN, currentY + cellHeight, gridPaint)
                    currentY += cellHeight

                    // Draw Table Rows
                    val cellTextPaint = Paint().apply {
                        color = Color.rgb(51, 65, 85)
                        textSize = 10f
                        isAntiAlias = true
                    }

                    for (row in block.tableRows) {
                        canvas.drawRect(MARGIN, currentY, width - MARGIN, currentY + cellHeight, gridPaint)
                        for (c in 0 until cols) {
                            val cellText = row.getOrNull(c) ?: ""
                            val cx = width - MARGIN - ((c + 1) * colWidth) + (colWidth - cellTextPaint.measureText(cellText)) / 2f
                            canvas.drawText(cellText, cx.coerceAtLeast(MARGIN), currentY + 14f, cellTextPaint)
                        }
                        currentY += cellHeight
                    }
                    currentY += 10f
                }

                BlockType.IMAGE -> {
                    if (!block.imageUri.isNullOrBlank()) {
                        try {
                            val bitmap = loadBitmap(context, block.imageUri!!)
                            if (bitmap != null) {
                                val targetWidth = ((width - (MARGIN * 2)) * (block.imageWidthPercent / 100f)).coerceAtLeast(100f)
                                val aspectRatio = bitmap.height.toFloat() / bitmap.width.toFloat()
                                val targetHeight = (targetWidth * aspectRatio).coerceAtMost(160f)

                                val x = when (block.alignment) {
                                    TextAlignment.CENTER -> (width - targetWidth) / 2f
                                    TextAlignment.START -> width - MARGIN - targetWidth
                                    TextAlignment.END -> MARGIN
                                    TextAlignment.JUSTIFY -> (width - targetWidth) / 2f
                                }

                                val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
                                val dstRect = RectF(x, currentY, x + targetWidth, currentY + targetHeight)
                                canvas.drawBitmap(bitmap, srcRect, dstRect, null)
                                currentY += targetHeight + 10f
                            }
                        } catch (e: Exception) {
                            // ignore image error
                        }
                    }
                }

                BlockType.DIVIDER -> {
                    val divPaint = Paint().apply {
                        color = if (content.isIraqiExam) Color.rgb(203, 213, 225) else Color.rgb(226, 232, 240)
                        strokeWidth = 0.8f
                    }
                    canvas.drawLine(MARGIN, currentY, width - MARGIN, currentY, divPaint)
                    currentY += 10f
                }

                BlockType.SIGNATURE -> {
                    val sigPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 11f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val rolePaint = Paint().apply {
                        color = Color.rgb(100, 116, 139)
                        textSize = 10f
                        isAntiAlias = true
                    }
                    val nameX = width - MARGIN - sigPaint.measureText(block.signatureName)
                    canvas.drawText(block.signatureName, nameX.coerceAtLeast(MARGIN), currentY + 14f, sigPaint)
                    val roleX = width - MARGIN - rolePaint.measureText(block.signatureRole)
                    canvas.drawText(block.signatureRole, roleX.coerceAtLeast(MARGIN), currentY + 28f, rolePaint)
                    currentY += 38f
                }
            }
        }

        // Footer note
        if (content.footerNotes.isNotBlank()) {
            val footerPaint = Paint().apply {
                color = Color.rgb(148, 163, 184)
                textSize = 9f
                isAntiAlias = true
            }
            val fx = (width - footerPaint.measureText(content.footerNotes)) / 2f
            canvas.drawText(content.footerNotes, fx.coerceAtLeast(MARGIN), height - 26f, footerPaint)
        }
    }

    private fun loadBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseColor(hex: String, fallback: Int): Int {
        return try {
            if (hex.startsWith("#")) Color.parseColor(hex) else fallback
        } catch (e: Exception) {
            fallback
        }
    }
}
