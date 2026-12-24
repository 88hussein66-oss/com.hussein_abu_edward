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
import com.example.R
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
        pageNumber: Int,
        isIraqiExam: Boolean,
        emblemBitmap: Bitmap?
    ): Pair<PdfDocument.Page, Float> {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        // White page background
        val bgPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Subtle watermark of school emblem in page center
        if (emblemBitmap != null) {
            val watermarkPaint = Paint().apply {
                alpha = 18
                isFilterBitmap = true
            }
            val wmSize = 210f
            val wmLeft = (PAGE_WIDTH - wmSize) / 2f
            val wmTop = (PAGE_HEIGHT - wmSize) / 2f
            canvas.drawBitmap(
                emblemBitmap,
                Rect(0, 0, emblemBitmap.width, emblemBitmap.height),
                RectF(wmLeft, wmTop, wmLeft + wmSize, wmTop + wmSize),
                watermarkPaint
            )
        }

        // Double decorative crimson border matching the Iraqi exam sheet
        val borderPaint = Paint().apply {
            color = if (isIraqiExam) Color.rgb(185, 28, 28) else Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = if (isIraqiExam) 2.6f else 1.2f
        }
        canvas.drawRect(14f, 14f, PAGE_WIDTH - 14f, PAGE_HEIGHT - 14f, borderPaint)

        if (isIraqiExam) {
            val innerBorderPaint = Paint().apply {
                color = Color.rgb(185, 28, 28)
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            canvas.drawRect(18.5f, 18.5f, PAGE_WIDTH - 18.5f, PAGE_HEIGHT - 18.5f, innerBorderPaint)
        }

        return page to (MARGIN + 4f)
    }

    private fun drawFooterOnPage(canvas: Canvas, content: DocumentContent, pageNumber: Int) {
        val footerLinePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, footerLinePaint)

        if (content.footerNotes.isNotBlank()) {
            val footerPaint = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 9.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fx = (PAGE_WIDTH - footerPaint.measureText(content.footerNotes)) / 2f
            canvas.drawText(content.footerNotes, fx.coerceAtLeast(MARGIN), PAGE_HEIGHT - 27f, footerPaint)
        }

        val pageNumPaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 8.5f
            isAntiAlias = true
        }
        val pageLabel = "- $pageNumber -"
        canvas.drawText(pageLabel, MARGIN, PAGE_HEIGHT - 27f, pageNumPaint)
    }

    private fun drawDocumentPages(
        context: Context,
        document: PdfDocument,
        content: DocumentContent
    ) {
        val emblemBitmap = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.school_emblem)
        } catch (_: Exception) {
            null
        }

        var pageNumber = 1
        var (currentPage, currentY) = startNewPage(document, pageNumber, content.isIraqiExam, emblemBitmap)
        var canvas = currentPage.canvas

        fun ensureSpace(neededHeight: Float) {
            if (currentY + neededHeight > BOTTOM_LIMIT) {
                drawFooterOnPage(canvas, content, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                val next = startNewPage(document, pageNumber, content.isIraqiExam, emblemBitmap)
                currentPage = next.first
                currentY = next.second
                canvas = currentPage.canvas
            }
        }

        // Draw Header on Page 1 (3-Column layout matching reference Iraqi exam sheet)
        if (content.isIraqiExam) {
            val labelPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerBasmalah = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val centerExamTitle = Paint().apply {
                color = Color.rgb(185, 28, 28)
                textSize = 10.5f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textPaint = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 10f
                isAntiAlias = true
            }

            // Small header emblem in top-center
            if (emblemBitmap != null) {
                val logoSize = 24f
                val logoX = (PAGE_WIDTH - logoSize) / 2f
                canvas.drawBitmap(
                    emblemBitmap,
                    Rect(0, 0, emblemBitmap.width, emblemBitmap.height),
                    RectF(logoX, currentY - 4f, logoX + logoSize, currentY + logoSize - 4f),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                currentY += 24f
            }

            // Row 1: Right (Ministry / إدارة), Center (بسم الله الرحمن الرحيم), Left (الصف)
            val ministryText = content.examMinistry.ifBlank { "إدارة" }
            canvas.drawText(ministryText, PAGE_WIDTH - MARGIN - labelPaint.measureText(ministryText), currentY + 10f, labelPaint)

            val basmalah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
            canvas.drawText(basmalah, (PAGE_WIDTH - centerBasmalah.measureText(basmalah)) / 2f, currentY + 10f, centerBasmalah)

            val gradeText = "الصف: ${content.examGrade}"
            canvas.drawText(gradeText, MARGIN, currentY + 10f, labelPaint)

            currentY += 16f

            // Row 2: Right (School), Center (Exam Term), Left (Subject)
            val schoolText = content.examSchool
            canvas.drawText(schoolText, PAGE_WIDTH - MARGIN - textPaint.measureText(schoolText), currentY + 10f, textPaint)

            val termText = content.examTerm
            canvas.drawText(termText, (PAGE_WIDTH - centerExamTitle.measureText(termText)) / 2f, currentY + 10f, centerExamTitle)

            val subjectText = "المادة: ${content.examSubject}"
            canvas.drawText(subjectText, MARGIN, currentY + 10f, labelPaint)

            currentY += 16f

            // Row 3: Center (Year), Left (Time)
            val yearText = "للعام الدراسي (${content.examYear})"
            canvas.drawText(yearText, (PAGE_WIDTH - textPaint.measureText(yearText)) / 2f, currentY + 10f, textPaint)

            val timeText = "الوقت: ${content.examTime}"
            canvas.drawText(timeText, MARGIN, currentY + 10f, textPaint)

            currentY += 18f

            val dividerPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                strokeWidth = 1.2f
            }
            canvas.drawLine(18.5f, currentY, PAGE_WIDTH - 18.5f, currentY, dividerPaint)
            currentY += 8f

            // Exam Note strip
            if (content.examNote.isNotBlank()) {
                val notePaint = Paint().apply {
                    color = Color.rgb(30, 58, 138)
                    textSize = 9.5f
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val noteX = (PAGE_WIDTH - notePaint.measureText(content.examNote)) / 2f
                canvas.drawText(content.examNote, noteX.coerceAtLeast(MARGIN + 4f), currentY + 10f, notePaint)
                currentY += 18f
                canvas.drawLine(18.5f, currentY, PAGE_WIDTH - 18.5f, currentY, Paint().apply {
                    color = Color.rgb(148, 163, 184)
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
                        color = parseColor(block.textColorHex, Color.rgb(30, 58, 138))
                        textSize = block.fontSizeSp.toFloat().coerceIn(13f, 20f)
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, if (block.isBold) Typeface.BOLD else Typeface.NORMAL)
                        isUnderlineText = block.isUnderline
                    }
                    ensureSpace(paint.textSize + lineExtra + 6f)

                    if (block.scoreText.isNotBlank()) {
                        val scorePaint = Paint().apply {
                            color = Color.rgb(180, 83, 9)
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
                    canvas.drawText(text, x.coerceAtLeast(MARGIN + 52f), currentY + paint.textSize, paint)
                    currentY += paint.textSize + lineExtra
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
                    ensureSpace(46f)
                    val boxPaint = Paint().apply {
                        color = Color.rgb(241, 245, 249)
                        style = Paint.Style.FILL
                    }
                    val boxRect = RectF(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + 38f)
                    canvas.drawRoundRect(boxRect, 6f, 6f, boxPaint)

                    val mathPaint = Paint().apply {
                        color = Color.rgb(30, 58, 138)
                        textSize = 13.5f
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val formulaX = (PAGE_WIDTH - mathPaint.measureText(block.text)) / 2f
                    canvas.drawText(block.text, formulaX.coerceAtLeast(MARGIN + 10f), currentY + 18f, mathPaint)

                    if (block.secondaryText.isNotBlank()) {
                        val secPaint = Paint().apply {
                            color = Color.rgb(100, 116, 139)
                            textSize = 9.5f
                            isAntiAlias = true
                        }
                        val secX = (PAGE_WIDTH - secPaint.measureText(block.secondaryText)) / 2f
                        canvas.drawText(block.secondaryText, secX.coerceAtLeast(MARGIN + 10f), currentY + 32f, secPaint)
                    }
                    currentY += 44f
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
                        color = Color.rgb(224, 231, 255)
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + cellHeight, headerBg)

                    val textPaint = Paint().apply {
                        color = Color.rgb(30, 58, 138)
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
                        color = Color.rgb(203, 213, 225)
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                    canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + cellHeight, gridPaint)
                    currentY += cellHeight

                    val cellTextPaint = Paint().apply {
                        color = Color.rgb(51, 65, 85)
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
                    if (!block.imageUri.isNullOrBlank()) {
                        try {
                            val bitmap = loadBitmap(context, block.imageUri!!)
                            if (bitmap != null) {
                                val targetWidth = ((PAGE_WIDTH - (MARGIN * 2)) * (block.imageWidthPercent / 100f)).coerceAtLeast(100f)
                                val aspectRatio = bitmap.height.toFloat() / bitmap.width.toFloat()
                                val targetHeight = (targetWidth * aspectRatio).coerceAtMost(160f)

                                ensureSpace(targetHeight + 12f)

                                val x = when (block.alignment) {
                                    TextAlignment.CENTER -> (PAGE_WIDTH - targetWidth) / 2f
                                    TextAlignment.START -> PAGE_WIDTH - MARGIN - targetWidth
                                    TextAlignment.END -> MARGIN
                                    TextAlignment.JUSTIFY -> (PAGE_WIDTH - targetWidth) / 2f
                                }

                                val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
                                val dstRect = RectF(x, currentY, x + targetWidth, currentY + targetHeight)
                                canvas.drawBitmap(bitmap, srcRect, dstRect, null)
                                currentY += targetHeight + 10f
                            }
                        } catch (_: Exception) {
                        }
                    }
                }

                BlockType.DIVIDER -> {
                    ensureSpace(12f)
                    val divPaint = Paint().apply {
                        color = if (content.isIraqiExam) Color.rgb(71, 85, 105) else Color.rgb(226, 232, 240)
                        strokeWidth = 0.8f
                    }
                    canvas.drawLine(18.5f, currentY, PAGE_WIDTH - 18.5f, currentY, divPaint)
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

        drawFooterOnPage(canvas, content, pageNumber)
        document.finishPage(currentPage)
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
