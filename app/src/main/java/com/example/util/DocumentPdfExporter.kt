package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import com.example.data.model.DocumentContent
import com.example.data.model.TextAlignment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DocumentPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 standard width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 standard height in points
    private const val MARGIN = 34f
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 54f

    fun generatePdfFile(context: Context, content: DocumentContent): File {
        val document = PdfDocument()
        drawDocumentPages(context, document, content)

        val outputDir = File(context.cacheDir, "exported_documents")
        if (!outputDir.exists()) outputDir.mkdirs()

        val safeTitle = content.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_").take(30)
            .ifBlank { "exam_document" }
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
            putExtra(Intent.EXTRA_TEXT, "مستند: ${content.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة المستند PDF عبر التطبيقات"))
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
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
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
                        FileInputStream(pdfFile).use { inStream ->
                            FileOutputStream(destination?.fileDescriptor).use { outStream ->
                                val buf = ByteArray(16384)
                                var bytesRead: Int
                                while (inStream.read(buf).also { bytesRead = it } > 0) {
                                    if (cancellationSignal?.isCanceled == true) {
                                        callback?.onWriteCancelled()
                                        return
                                    }
                                    outStream.write(buf, 0, bytesRead)
                                }
                            }
                        }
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

    private fun startNewPage(
        document: PdfDocument,
        pageNumber: Int
    ): Pair<PdfDocument.Page, Float> {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        // Pure clean white background (no emblem watermark behind questions)
        val bgPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        return page to MARGIN
    }

    private fun drawFooterOnPage(canvas: Canvas, content: DocumentContent, pageNumber: Int) {
        if (content.footerNotes.isNotBlank()) {
            val footerLinePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            canvas.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, footerLinePaint)

            val footerPaint = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 9.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fx = (PAGE_WIDTH - footerPaint.measureText(content.footerNotes)) / 2f
            canvas.drawText(content.footerNotes, fx.coerceAtLeast(MARGIN), PAGE_HEIGHT - 27f, footerPaint)
        }

        if (pageNumber > 1) {
            val pageNumPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
                isAntiAlias = true
            }
            canvas.drawText("- $pageNumber -", MARGIN, PAGE_HEIGHT - 24f, pageNumPaint)
        }
    }

    private fun drawDocumentPages(
        context: Context,
        document: PdfDocument,
        content: DocumentContent
    ) {
        var pageNumber = 1
        var (currentPage, currentY) = startNewPage(document, pageNumber)
        var canvas = currentPage.canvas

        fun ensureSpace(neededHeight: Float) {
            if (currentY + neededHeight > BOTTOM_LIMIT) {
                if (pageNumber == 1) {
                    drawFloatingImages(canvas, context, content, "IN_FRONT_OF_TEXT")
                }
                drawFooterOnPage(canvas, content, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                val next = startNewPage(document, pageNumber)
                currentPage = next.first
                currentY = next.second
                canvas = currentPage.canvas
            }
        }

        // Draw floating images BEHIND text on Page 1
        drawFloatingImages(canvas, context, content, "BEHIND_TEXT")

        // Draw Clean 3-Column Header on Page 1 (No icon, no background image)
        if (content.isIraqiExam) {
            val isEnglishHeader = content.examTerm.contains("Examination", ignoreCase = true) ||
                content.examSubject.startsWith("Date", ignoreCase = true)

            val labelPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerBasmalah = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerExamTitle = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            // Row 1: Right (Ministry / School line 1), Center (Basmalah), Left (Grade or Date)
            val ministryText = content.examMinistry.ifBlank { if (isEnglishHeader) "" else "إدارة" }
            if (ministryText.isNotBlank()) {
                canvas.drawText(ministryText, PAGE_WIDTH - MARGIN - labelPaint.measureText(ministryText), currentY + 10f, labelPaint)
            }

            val basmalah = if (isEnglishHeader) "In the name of Allah" else "بسم الله الرحمن الرحيم"
            canvas.drawText(basmalah, (PAGE_WIDTH - centerBasmalah.measureText(basmalah)) / 2f, currentY + 10f, centerBasmalah)

            val leftRow1 = if (isEnglishHeader) {
                content.examSubject.ifBlank { "Date :" }
            } else {
                "الصف: ${content.examGrade}"
            }
            canvas.drawText(leftRow1, MARGIN, currentY + 10f, labelPaint)

            currentY += 16f

            // Row 2: Right (School line 2), Center (Exam Term), Left (Subject or Time)
            if (content.examSchool.isNotBlank()) {
                canvas.drawText(content.examSchool, PAGE_WIDTH - MARGIN - textPaint.measureText(content.examSchool), currentY + 10f, textPaint)
            }

            val termText = content.examTerm
            canvas.drawText(termText, (PAGE_WIDTH - centerExamTitle.measureText(termText)) / 2f, currentY + 10f, centerExamTitle)

            val leftRow2 = if (isEnglishHeader) {
                "Time : ${content.examTime}"
            } else {
                "المادة: ${content.examSubject}"
            }
            canvas.drawText(leftRow2, MARGIN, currentY + 10f, labelPaint)

            currentY += 16f

            // Row 3: Center (Year), Left (Time or Grade)
            val yearText = if (isEnglishHeader) content.examYear else "للعام الدراسي (${content.examYear})"
            canvas.drawText(yearText, (PAGE_WIDTH - textPaint.measureText(yearText)) / 2f, currentY + 10f, textPaint)

            val leftRow3 = if (isEnglishHeader) {
                "Grade: ${content.examGrade}"
            } else {
                "الوقت: ${content.examTime}"
            }
            canvas.drawText(leftRow3, MARGIN, currentY + 10f, textPaint)

            currentY += 18f

            val dividerPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                strokeWidth = 1.2f
            }
            canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, dividerPaint)
            currentY += 8f

            // Exam Note strip (drawn only when non-blank)
            if (content.examNote.isNotBlank()) {
                val notePaint = Paint().apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 10f
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val noteX = (PAGE_WIDTH - notePaint.measureText(content.examNote)) / 2f
                canvas.drawText(content.examNote, noteX.coerceAtLeast(MARGIN + 4f), currentY + 10f, notePaint)
                currentY += 18f
                canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, Paint().apply {
                    color = Color.rgb(100, 116, 139)
                    strokeWidth = 0.8f
                })
                currentY += 8f
            }
        } else if (content.institutionHeader.isNotBlank() || content.documentDate.isNotBlank()) {
            val headerPaint = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 10f
                isAntiAlias = true
            }
            if (content.institutionHeader.isNotBlank()) {
                canvas.drawText(content.institutionHeader, PAGE_WIDTH - MARGIN - headerPaint.measureText(content.institutionHeader), currentY + 10f, headerPaint)
            }
            if (content.documentDate.isNotBlank()) {
                canvas.drawText(content.documentDate, MARGIN, currentY + 10f, headerPaint)
            }
            currentY += 18f

            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, linePaint)
            currentY += 14f
        }

        // Draw Blocks
        for (block in content.blocks) {
            if (block.topSpacingDp > 0) {
                val topExtra = block.topSpacingDp * 0.75f
                ensureSpace(topExtra)
                currentY += topExtra
            }
            val lineExtra = (block.lineSpacingExtraSp * 0.75f).coerceIn(2f, 28f)
            when (block.type) {
                BlockType.HEADING -> {
                    val paint = Paint().apply {
                        color = parseColor(block.textColorHex, Color.rgb(15, 23, 42))
                        textSize = block.fontSizeSp.toFloat().coerceIn(13f, 20f)
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, if (block.isBold) Typeface.BOLD else Typeface.NORMAL)
                        isUnderlineText = block.isUnderline
                    }
                    if (MathExpressionEngine.containsMathMarkup(block.text)) {
                        for (line in block.text.split("\n")) {
                            if (line.isBlank()) continue
                            val tokens = MathExpressionEngine.parseLine(line)
                            val h = measureTokensHeight(tokens, paint)
                            ensureSpace(h + lineExtra)
                            drawMathTokenLine(canvas, tokens, paint, block.alignment, currentY, h, block.scoreText.isNotBlank())
                            currentY += h + lineExtra
                        }
                    } else {
                        ensureSpace(paint.textSize + lineExtra + 6f)
                        if (block.scoreText.isNotBlank()) {
                            val scorePaint = Paint().apply {
                                color = Color.rgb(15, 23, 42)
                                textSize = 10f
                                isAntiAlias = true
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                            canvas.drawText(block.scoreText, MARGIN, currentY + paint.textSize, scorePaint)
                        }
                        val text = block.text
                        val x = when (block.alignment) {
                            TextAlignment.CENTER -> (PAGE_WIDTH - paint.measureText(text)) / 2f
                            TextAlignment.START -> PAGE_WIDTH - MARGIN - paint.measureText(text)
                            TextAlignment.END -> MARGIN
                            TextAlignment.JUSTIFY -> PAGE_WIDTH - MARGIN - paint.measureText(text)
                        }
                        canvas.drawText(text, x.coerceAtLeast(MARGIN + if (block.scoreText.isNotBlank()) 52f else 0f), currentY + paint.textSize, paint)
                        currentY += paint.textSize + lineExtra
                    }
                }

                BlockType.PARAGRAPH -> {
                    val paint = Paint().apply {
                        color = parseColor(block.textColorHex, Color.rgb(15, 23, 42))
                        textSize = block.fontSizeSp.toFloat().coerceIn(11f, 15.5f)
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

                    val availableWidth = PAGE_WIDTH - (MARGIN * 2) - if (block.scoreText.isNotBlank()) 56f else 0f
                    val paragraphs = block.text.split("\n")

                    for (para in paragraphs) {
                        if (para.isBlank()) {
                            ensureSpace(paint.textSize * 0.6f)
                            currentY += paint.textSize * 0.6f
                            continue
                        }

                        if (MathExpressionEngine.containsMathMarkup(para)) {
                            val tokens = MathExpressionEngine.parseLine(para)
                            val h = measureTokensHeight(tokens, paint)
                            ensureSpace(h + lineExtra)
                            drawMathTokenLine(canvas, tokens, paint, block.alignment, currentY, h, block.scoreText.isNotBlank())
                            currentY += h + lineExtra
                            continue
                        }

                        val words = para.split(" ")
                        var lineBuffer = StringBuilder()

                        for (word in words) {
                            val testLine = if (lineBuffer.isEmpty()) word else "$lineBuffer $word"
                            if (paint.measureText(testLine) > availableWidth) {
                                if (lineBuffer.isNotEmpty()) {
                                    ensureSpace(paint.textSize + lineExtra)
                                    val lineStr = lineBuffer.toString()
                                    val x = when (block.alignment) {
                                        TextAlignment.CENTER -> (PAGE_WIDTH - paint.measureText(lineStr)) / 2f
                                        TextAlignment.START -> PAGE_WIDTH - MARGIN - paint.measureText(lineStr)
                                        TextAlignment.END -> MARGIN
                                        TextAlignment.JUSTIFY -> PAGE_WIDTH - MARGIN - paint.measureText(lineStr)
                                    }
                                    canvas.drawText(lineStr, x.coerceAtLeast(MARGIN), currentY + paint.textSize, paint)
                                    currentY += paint.textSize + lineExtra
                                    lineBuffer = StringBuilder(word)
                                } else {
                                    ensureSpace(paint.textSize + lineExtra)
                                    canvas.drawText(word, MARGIN, currentY + paint.textSize, paint)
                                    currentY += paint.textSize + lineExtra
                                }
                            } else {
                                lineBuffer.append(if (lineBuffer.isEmpty()) word else " $word")
                            }
                        }

                        if (lineBuffer.isNotEmpty()) {
                            ensureSpace(paint.textSize + lineExtra)
                            val lineStr = lineBuffer.toString()
                            val x = when (block.alignment) {
                                TextAlignment.CENTER -> (PAGE_WIDTH - paint.measureText(lineStr)) / 2f
                                TextAlignment.START -> PAGE_WIDTH - MARGIN - paint.measureText(lineStr)
                                TextAlignment.END -> MARGIN
                                TextAlignment.JUSTIFY -> PAGE_WIDTH - MARGIN - paint.measureText(lineStr)
                            }
                            canvas.drawText(lineStr, x.coerceAtLeast(MARGIN), currentY + paint.textSize, paint)
                            currentY += paint.textSize + lineExtra
                        }
                    }
                }

                BlockType.MATH_FORMULA -> {
                    val mathPaint = Paint().apply {
                        color = parseColor(block.textColorHex, Color.rgb(15, 23, 42))
                        textSize = block.fontSizeSp.toFloat().coerceIn(13f, 18f)
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    if (block.secondaryText.isNotBlank()) {
                        val secPaint = Paint().apply {
                            color = Color.rgb(15, 23, 42)
                            textSize = 11.5f
                            isAntiAlias = true
                        }
                        ensureSpace(secPaint.textSize + 8f)
                        val secX = PAGE_WIDTH - MARGIN - secPaint.measureText(block.secondaryText)
                        canvas.drawText(block.secondaryText, secX.coerceAtLeast(MARGIN), currentY + secPaint.textSize, secPaint)
                        currentY += secPaint.textSize + 8f
                    }
                    for (line in block.text.split("\n")) {
                        if (line.isBlank()) continue
                        val tokens = MathExpressionEngine.parseLine(line)
                        val lineH = measureTokensHeight(tokens, mathPaint)
                        ensureSpace(lineH + lineExtra + 4f)
                        drawMathTokenLine(
                            canvas = canvas,
                            tokens = tokens,
                            paint = mathPaint,
                            alignment = TextAlignment.CENTER,
                            topY = currentY,
                            rowHeight = lineH,
                            reserveScoreSpace = false
                        )
                        currentY += lineH + lineExtra + 4f
                    }
                }

                BlockType.LIST -> {
                    val listPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 11.5f
                        isAntiAlias = true
                    }
                    for ((index, item) in block.listItems.withIndex()) {
                        ensureSpace(listPaint.textSize + 8f)
                        val prefix = when (block.listType) {
                            "NUMBERED_AR" -> "${ArabicAndMathSymbols.toArabicNumerals((index + 1).toString())}) "
                            "NUMBERED_EN" -> "${index + 1}) "
                            else -> "• "
                        }
                        val fullLine = "$prefix$item"
                        val x = if (block.listType == "NUMBERED_EN") {
                            MARGIN
                        } else {
                            PAGE_WIDTH - MARGIN - listPaint.measureText(fullLine)
                        }
                        canvas.drawText(fullLine, x.coerceAtLeast(MARGIN), currentY + listPaint.textSize, listPaint)
                        currentY += listPaint.textSize + 6f
                    }
                    currentY += 4f
                }

                BlockType.TABLE -> {
                    val tableWidth = PAGE_WIDTH - (MARGIN * 2)
                    val cols = block.tableHeaders.size.coerceAtLeast(1)
                    val colWidth = tableWidth / cols
                    val cellHeight = 20f

                    ensureSpace(cellHeight * (block.tableRows.size + 1) + 10f)

                    val headerBg = Paint().apply {
                        color = Color.rgb(241, 245, 249)
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + cellHeight, headerBg)

                    val textPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 10f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }

                    for (c in 0 until cols) {
                        val hText = block.tableHeaders.getOrNull(c) ?: ""
                        val cx = PAGE_WIDTH - MARGIN - ((c + 1) * colWidth) + (colWidth - textPaint.measureText(hText)) / 2f
                        canvas.drawText(hText, cx.coerceAtLeast(MARGIN), currentY + 14f, textPaint)
                    }

                    val gridPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                    canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + cellHeight, gridPaint)
                    currentY += cellHeight

                    val cellTextPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 10f
                        isAntiAlias = true
                    }

                    for (row in block.tableRows) {
                        ensureSpace(cellHeight + 4f)
                        canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + cellHeight, gridPaint)
                        for (c in 0 until cols) {
                            val cellText = row.getOrNull(c) ?: ""
                            val cx = PAGE_WIDTH - MARGIN - ((c + 1) * colWidth) + (colWidth - cellTextPaint.measureText(cellText)) / 2f
                            canvas.drawText(cellText, cx.coerceAtLeast(MARGIN), currentY + 14f, cellTextPaint)
                        }
                        currentY += cellHeight
                    }
                    currentY += 10f
                }

                BlockType.IMAGE -> {
                    if (block.imageWrapMode == "BEHIND_TEXT" || block.imageWrapMode == "IN_FRONT_OF_TEXT") {
                        continue
                    }
                    if (!block.imageUri.isNullOrBlank()) {
                        try {
                            val bitmap = loadBitmap(context, block.imageUri!!)
                            if (bitmap != null) {
                                val maxAvailWidth = PAGE_WIDTH - (MARGIN * 2)
                                val targetWidth = (maxAvailWidth * (block.imageWidthPercent.coerceIn(15, 100) / 100f)).coerceAtLeast(48f)
                                val aspectRatio = if (bitmap.width > 0) bitmap.height.toFloat() / bitmap.width.toFloat() else 0.7f
                                val targetHeight = if (block.imageHeightDp > 0) {
                                    (block.imageHeightDp * 0.75f).coerceIn(30f, 480f)
                                } else {
                                    (targetWidth * aspectRatio).coerceAtMost(420f)
                                }

                                ensureSpace(targetHeight + 12f)

                                val x = when (block.alignment) {
                                    TextAlignment.CENTER -> (PAGE_WIDTH - targetWidth) / 2f
                                    TextAlignment.START -> PAGE_WIDTH - MARGIN - targetWidth
                                    TextAlignment.END -> MARGIN
                                    TextAlignment.JUSTIFY -> (PAGE_WIDTH - targetWidth) / 2f
                                }

                                val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
                                val dstRect = RectF(x, currentY, x + targetWidth, currentY + targetHeight)
                                val imgPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                                    alpha = (block.imageAlpha.coerceIn(0.15f, 1f) * 255).toInt()
                                }
                                canvas.drawBitmap(bitmap, srcRect, dstRect, imgPaint)
                                currentY += targetHeight + 10f
                            }
                        } catch (_: Exception) {
                        }
                    }
                }

                BlockType.DIVIDER -> {
                    ensureSpace(12f)
                    val divPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        strokeWidth = 0.9f
                    }
                    canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, divPaint)
                    currentY += 8f
                }

                BlockType.SIGNATURE -> {
                    val rightLines = block.signatureRole.split("\n").filter { it.isNotBlank() }
                    val leftLines = block.signatureName.split("\n").filter { it.isNotBlank() }
                    val maxLines = maxOf(rightLines.size, leftLines.size, 1)
                    val neededHeight = (maxLines * 15f) + 18f
                    ensureSpace(neededHeight)

                    val sigPaint = Paint().apply {
                        color = Color.rgb(15, 23, 42)
                        textSize = 10.5f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val sigSubPaint = Paint().apply {
                        color = Color.rgb(51, 65, 85)
                        textSize = 10f
                        isAntiAlias = true
                    }

                    val colWidth = 170f
                    val rightColStart = PAGE_WIDTH - MARGIN - colWidth
                    val leftColStart = MARGIN

                    // Right side (المعلم العضو)
                    var ry = currentY + 14f
                    rightLines.forEachIndexed { idx, line ->
                        val p = if (idx == 0) sigPaint else sigSubPaint
                        val lineX = rightColStart + (colWidth - p.measureText(line)) / 2f
                        canvas.drawText(line, lineX.coerceAtLeast(rightColStart), ry, p)
                        ry += 14f
                    }

                    // Left side (معلم المادة)
                    var ly = currentY + 14f
                    leftLines.forEachIndexed { idx, line ->
                        val p = if (idx == 0) sigPaint else sigSubPaint
                        val lineX = leftColStart + (colWidth - p.measureText(line)) / 2f
                        canvas.drawText(line, lineX.coerceAtLeast(leftColStart), ly, p)
                        ly += 14f
                    }

                    currentY += neededHeight
                }
            }
            if (block.bottomSpacingDp > 0) {
                currentY += block.bottomSpacingDp * 0.75f
            }
        }

        if (pageNumber == 1) {
            drawFloatingImages(canvas, context, content, "IN_FRONT_OF_TEXT")
        }
        drawFooterOnPage(canvas, content, pageNumber)
        document.finishPage(currentPage)
    }

    private fun drawFloatingImages(
        canvas: Canvas,
        context: Context,
        content: DocumentContent,
        wrapMode: String
    ) {
        val floatingBlocks = content.blocks.filter {
            it.type == BlockType.IMAGE && it.imageWrapMode == wrapMode && !it.imageUri.isNullOrBlank()
        }
        if (floatingBlocks.isEmpty()) return

        for (block in floatingBlocks) {
            try {
                val bitmap = loadBitmap(context, block.imageUri!!) ?: continue
                val usableWidth = PAGE_WIDTH - (MARGIN * 2)
                val targetWidth = (usableWidth * (block.imageWidthPercent.coerceIn(15, 100) / 100f)).coerceAtLeast(48f)
                val aspectRatio = if (bitmap.width > 0) bitmap.height.toFloat() / bitmap.width.toFloat() else 0.7f
                val targetHeight = if (block.imageHeightDp > 0) {
                    (block.imageHeightDp * 0.75f).coerceIn(30f, 520f)
                } else {
                    (targetWidth * aspectRatio).coerceAtMost(560f)
                }

                val maxX = (PAGE_WIDTH - targetWidth).coerceAtLeast(0f)
                val x = (maxX * block.imageOffsetXPercent.coerceIn(0f, 1f))
                val y = (MARGIN + (block.imageOffsetYDp * 0.75f))
                    .coerceIn(0f, (PAGE_HEIGHT - targetHeight).coerceAtLeast(0f))

                val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
                val dstRect = RectF(x, y, x + targetWidth, y + targetHeight)
                val imgPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (block.imageAlpha.coerceIn(0.15f, 1f) * 255).toInt()
                }
                canvas.drawBitmap(bitmap, srcRect, dstRect, imgPaint)
            } catch (_: Exception) {
            }
        }
    }

    private fun measureTokenWidth(token: MathToken, paint: Paint): Float {
        val smallPaint = Paint(paint).apply { textSize = paint.textSize * 0.82f }
        return when (token) {
            is MathToken.PlainText -> paint.measureText(token.text)
            is MathToken.Fraction -> {
                val nw = smallPaint.measureText(token.numerator)
                val dw = smallPaint.measureText(token.denominator)
                maxOf(nw, dw, 22f) + 12f
            }
            is MathToken.Root -> {
                val idxW = if (token.index.isNotBlank()) smallPaint.measureText(token.index) * 0.85f + 2f else 0f
                val bodyW = smallPaint.measureText(token.radicand).coerceAtLeast(16f)
                idxW + 14f + bodyW + 8f
            }
            is MathToken.LongDivision -> {
                val divW = smallPaint.measureText(token.divisor).coerceAtLeast(14f)
                val dndW = smallPaint.measureText(token.dividend).coerceAtLeast(22f)
                divW + 10f + dndW + 10f
            }
            is MathToken.BoxToken -> {
                smallPaint.measureText(token.content).coerceAtLeast(14f) + 12f
            }
        }
    }

    private fun measureTokensHeight(tokens: List<MathToken>, paint: Paint): Float {
        val hasStacked = tokens.any { it is MathToken.Fraction || it is MathToken.Root || it is MathToken.LongDivision }
        return if (hasStacked) (paint.textSize * 2.15f).coerceAtLeast(28f) else (paint.textSize + 4f)
    }

    private fun drawMathTokenLine(
        canvas: Canvas,
        tokens: List<MathToken>,
        paint: Paint,
        alignment: TextAlignment,
        topY: Float,
        rowHeight: Float,
        reserveScoreSpace: Boolean
    ) {
        val gap = 4f
        val totalWidth = tokens.sumOf { (measureTokenWidth(it, paint) + gap).toDouble() }.toFloat() - gap
        val startMargin = if (reserveScoreSpace) MARGIN + 52f else MARGIN
        val isRtlLine = tokens.any {
            (it is MathToken.PlainText && it.text.any { ch -> ch in '\u0600'..'\u06FF' }) ||
                (it is MathToken.Root && it.isArabicRtl)
        }

        val startX = when (alignment) {
            TextAlignment.CENTER -> ((PAGE_WIDTH - totalWidth) / 2f).coerceAtLeast(startMargin)
            TextAlignment.START, TextAlignment.JUSTIFY -> (PAGE_WIDTH - MARGIN - totalWidth).coerceAtLeast(startMargin)
            TextAlignment.END -> startMargin
        }

        val smallPaint = Paint(paint).apply { textSize = paint.textSize * 0.82f }
        val strokePaint = Paint().apply {
            color = paint.color
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val midY = topY + rowHeight / 2f
        val drawOrder = if (isRtlLine) tokens.reversed() else tokens
        var cursorX = startX

        for (token in drawOrder) {
            val tw = measureTokenWidth(token, paint)
            when (token) {
                is MathToken.PlainText -> {
                    canvas.drawText(token.text, cursorX, midY + (paint.textSize * 0.35f), paint)
                }
                is MathToken.Fraction -> {
                    // Numerator above horizontal bar, denominator below horizontal bar
                    val nw = smallPaint.measureText(token.numerator)
                    val dw = smallPaint.measureText(token.denominator)
                    canvas.drawText(token.numerator, cursorX + (tw - nw) / 2f, midY - 4f, smallPaint)
                    canvas.drawLine(cursorX + 2f, midY, cursorX + tw - 2f, midY, strokePaint)
                    canvas.drawText(token.denominator, cursorX + (tw - dw) / 2f, midY + smallPaint.textSize + 2f, smallPaint)
                }
                is MathToken.Root -> {
                    val bodyTop = midY - smallPaint.textSize * 0.65f
                    val bodyBottom = midY + smallPaint.textSize * 0.55f
                    val bodyW = smallPaint.measureText(token.radicand).coerceAtLeast(16f)
                    val path = Path()
                    if (token.isArabicRtl) {
                        val hookRight = cursorX + tw - 3f
                        val hookMid = hookRight - 7f
                        val hookCorner = hookRight - 11f
                        val barEnd = cursorX + 3f
                        path.moveTo(hookRight, midY)
                        path.lineTo(hookMid, midY)
                        path.lineTo(hookMid - 2.5f, bodyBottom)
                        path.lineTo(hookCorner, bodyTop)
                        path.lineTo(barEnd, bodyTop)
                        canvas.drawPath(path, strokePaint)
                        val textX = barEnd + ((hookCorner - barEnd - bodyW) / 2f).coerceAtLeast(2f)
                        canvas.drawText(token.radicand, textX, midY + smallPaint.textSize * 0.35f, smallPaint)
                        if (token.index.isNotBlank()) {
                            val idxPaint = Paint(smallPaint).apply { textSize = smallPaint.textSize * 0.7f }
                            canvas.drawText(token.index, hookRight - 4f, bodyTop + idxPaint.textSize * 0.5f, idxPaint)
                        }
                    } else {
                        val hookLeft = cursorX + 3f
                        val hookCorner = hookLeft + 11f
                        val barEnd = cursorX + tw - 3f
                        path.moveTo(hookLeft, midY)
                        path.lineTo(hookLeft + 4f, midY)
                        path.lineTo(hookLeft + 6.5f, bodyBottom)
                        path.lineTo(hookCorner, bodyTop)
                        path.lineTo(barEnd, bodyTop)
                        canvas.drawPath(path, strokePaint)
                        canvas.drawText(token.radicand, hookCorner + 4f, midY + smallPaint.textSize * 0.35f, smallPaint)
                        if (token.index.isNotBlank()) {
                            val idxPaint = Paint(smallPaint).apply { textSize = smallPaint.textSize * 0.7f }
                            canvas.drawText(token.index, hookLeft, bodyTop + idxPaint.textSize * 0.5f, idxPaint)
                        }
                    }
                }
                is MathToken.LongDivision -> {
                    val divW = smallPaint.measureText(token.divisor).coerceAtLeast(14f)
                    val topBarY = midY - smallPaint.textSize * 0.65f
                    val botBarY = midY + smallPaint.textSize * 0.55f
                    val bracketX = cursorX + divW + 6f
                    canvas.drawText(token.divisor, cursorX + 2f, midY + smallPaint.textSize * 0.35f, smallPaint)
                    canvas.drawLine(bracketX, topBarY, bracketX, botBarY, strokePaint)
                    canvas.drawLine(bracketX, topBarY, cursorX + tw - 2f, topBarY, strokePaint)
                    canvas.drawText(token.dividend, bracketX + 5f, midY + smallPaint.textSize * 0.35f, smallPaint)
                }
                is MathToken.BoxToken -> {
                    val boxTop = midY - smallPaint.textSize * 0.7f
                    val boxBot = midY + smallPaint.textSize * 0.5f
                    canvas.drawRect(cursorX + 2f, boxTop, cursorX + tw - 2f, boxBot, strokePaint)
                    if (token.content.isNotBlank()) {
                        val cw = smallPaint.measureText(token.content)
                        canvas.drawText(token.content, cursorX + (tw - cw) / 2f, midY + smallPaint.textSize * 0.3f, smallPaint)
                    }
                }
            }
            cursorX += tw + gap
        }
    }

    private fun loadBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseColor(hex: String, fallback: Int): Int {
        return try {
            if (hex.startsWith("#")) Color.parseColor(hex) else fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
