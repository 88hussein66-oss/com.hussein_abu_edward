package com.example.canvas

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExamCanvasPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 width in pt (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in pt (72 dpi)

    fun generatePdfFile(
        context: Context,
        documentModel: ExamDocument,
        drawBorder: Boolean = true
    ): File {
        val pdf = PdfDocument()
        val baseTypeface = try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        documentModel.pages.forEachIndexed { pageIndex, page ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val pdfPage = pdf.startPage(pageInfo)
            drawPage(
                canvas = pdfPage.canvas,
                page = page,
                headerFooter = documentModel.headerFooter,
                isFirstPage = pageIndex == 0,
                baseTypeface = baseTypeface,
                drawBorder = drawBorder
            )
            pdf.finishPage(pdfPage)
        }

        val outDir = File(context.cacheDir, "exported_documents").apply {
            if (!exists()) mkdirs()
        }
        val safeName = documentModel.title
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_")
            .take(32)
            .ifBlank { "exam_paper" }
        val file = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    fun sharePdf(context: Context, documentModel: ExamDocument, drawBorder: Boolean = true) {
        val file = generatePdfFile(context, documentModel, drawBorder)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, documentModel.title)
            putExtra(Intent.EXTRA_TEXT, documentModel.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ورقة الأسئلة PDF"))
    }

    fun printDocument(context: Context, documentModel: ExamDocument, drawBorder: Boolean = true) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = documentModel.title.ifBlank { "طباعة الاسئلة الامتحانية" }

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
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
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(documentModel.pages.size.coerceAtLeast(1))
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
                        val file = generatePdfFile(context, documentModel, drawBorder)
                        FileInputStream(file).use { input ->
                            FileOutputStream(destination?.fileDescriptor).use { output ->
                                val buf = ByteArray(16384)
                                var read: Int
                                while (input.read(buf).also { read = it } > 0) {
                                    if (cancellationSignal?.isCanceled == true) {
                                        callback?.onWriteCancelled()
                                        return
                                    }
                                    output.write(buf, 0, read)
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

    private fun drawPage(
        canvas: Canvas,
        page: ExamPage,
        headerFooter: ExamHeaderFooter,
        isFirstPage: Boolean,
        baseTypeface: Typeface,
        drawBorder: Boolean
    ) {
        // Pure white A4 background
        canvas.drawColor(Color.WHITE)

        // Official outer frame, Basmalah, 3-column header with swallow-tail ribbon, and bottom signatures
        drawOfficialFrameOverlayPdf(
            canvas = canvas,
            hf = headerFooter,
            isFirstPage = isFirstPage,
            baseTypeface = baseTypeface,
            allowBorder = drawBorder
        )

        val orderedItems = page.items.sortedBy { it.zIndex }
        for (item in orderedItems) {
            val itemX = (item.x.coerceIn(0f, 0.96f)) * PAGE_WIDTH
            val itemY = (item.y.coerceIn(0f, 0.96f)) * PAGE_HEIGHT
            val itemColor = parseHexColor(item.colorHex)
            val typeface = Typeface.create(
                baseTypeface,
                if (item.bold) Typeface.BOLD else Typeface.NORMAL
            )

            when (item.type) {
                ExamItemType.IMAGE -> drawImageItem(canvas, item, itemX, itemY)
                ExamItemType.TEXT -> drawTextItem(canvas, item, itemX, itemY, itemColor, typeface)
                ExamItemType.ANGLE -> drawPdfAngleItem(canvas, item, itemX, itemY, itemColor, typeface)
                ExamItemType.SHAPE -> drawPdfShapeItem(canvas, item, itemX, itemY, itemColor, typeface)
                ExamItemType.DIVIDER -> drawPdfDividerItem(canvas, item, itemX, itemY, itemColor)
                ExamItemType.FRACTION -> drawFractionItem(canvas, item, itemX, itemY, itemColor, typeface)
                ExamItemType.ROOT -> drawRootItem(canvas, item, itemX, itemY, itemColor, typeface)
            }
        }
    }

    private fun drawOfficialFrameOverlayPdf(
        canvas: Canvas,
        hf: ExamHeaderFooter,
        isFirstPage: Boolean,
        baseTypeface: Typeface,
        allowBorder: Boolean
    ) {
        val inset = OfficialHeaderMetrics.BORDER_INSET
        val boldTf = Typeface.create(baseTypeface, Typeface.BOLD)
        val regularTf = Typeface.create(baseTypeface, Typeface.NORMAL)

        // 1. Outer frame matching ExamCanvasHeaderFooter
        if (allowBorder && hf.borderStyle != PageBorderStyle.NONE) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = if (hf.borderStyle == PageBorderStyle.DASH_DOT) 3.4f else 1.8f
                if (hf.borderStyle == PageBorderStyle.DASH_DOT) {
                    pathEffect = DashPathEffect(floatArrayOf(14f, 6f, 3f, 6f), 0f)
                }
            }
            canvas.drawRect(inset, inset, PAGE_WIDTH - inset, PAGE_HEIGHT - inset, borderPaint)
        }

        // 2. Basmalah sitting cleanly across the top border line with white cutout
        if (isFirstPage && hf.showHeader && hf.basmalah.isNotBlank()) {
            val basPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 15f
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val textW = basPaint.measureText(hf.basmalah)
            val centerX = PAGE_WIDTH / 2f
            val bgPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRect(centerX - textW / 2f - 10f, inset - 11f, centerX + textW / 2f + 10f, inset + 11f, bgPaint)
            val fm = basPaint.fontMetrics
            canvas.drawText(hf.basmalah, centerX, inset - (fm.ascent + fm.descent) / 2f, basPaint)
        }

        // 3. Official 3-Column Header with folded swallow-tail banner ribbon
        if (isFirstPage && hf.showHeader) {
            val sideInset = inset + 12f
            val totalW = PAGE_WIDTH - sideInset * 2f
            val leftColW = totalW * (1.05f / 3.45f)
            val centerColW = totalW * (1.45f / 3.45f)
            val rightColW = totalW * (0.95f / 3.45f)

            val centerY = OfficialHeaderMetrics.HEADER_TOP + OfficialHeaderMetrics.HEADER_HEIGHT / 2f

            // Left side (صف / مادة / وقت) — matching RTL row End
            val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11f
                typeface = boldTf
                textAlign = Paint.Align.RIGHT
            }
            val leftAnchorX = sideInset + leftColW - 4f
            drawHeaderColumnPdf(canvas, listOf(hf.leftLine1, hf.leftLine2, hf.leftLine3), leftAnchorX, centerY, leftPaint)

            // Center folded swallow-tail ribbon
            val ribbonLeft = sideInset + leftColW
            val ribbonH = 68f
            val ribbonTop = centerY - ribbonH / 2f
            canvas.save()
            canvas.translate(ribbonLeft, ribbonTop)
            drawSwallowTailRibbonPdf(canvas, centerColW, ribbonH)
            canvas.restore()

            val ribbonTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11.2f
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val ribbonCenterX = ribbonLeft + centerColW / 2f
            val ribbonCenterY = ribbonTop + ribbonH * 0.42f
            canvas.drawText(hf.centerTitle, ribbonCenterX, ribbonCenterY - 4f, ribbonTitlePaint)
            val yearPaint = Paint(ribbonTitlePaint).apply { textSize = 10.3f }
            canvas.drawText(hf.centerYear, ribbonCenterX, ribbonCenterY + 13f, yearPaint)

            // Right side (إدارة / مدرسة / الابتدائية) — matching RTL row Start
            val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11f
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val rightCenterX = sideInset + leftColW + centerColW + rightColW / 2f
            drawHeaderColumnPdf(canvas, listOf(hf.rightLine1, hf.rightLine2, hf.rightLine3), rightCenterX, centerY, rightPaint)

            // Double horizontal divider below header
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
            val divX1 = inset + 8f
            val divX2 = PAGE_WIDTH - inset - 8f
            val divY = OfficialHeaderMetrics.HEADER_DIVIDER_Y
            canvas.drawLine(divX1, divY, divX2, divY, divPaint)
            canvas.drawLine(divX1, divY + 2.6f, divX2, divY + 2.6f, divPaint)
        }

        // 4. Bottom signature divider & editable teachers (Right: المعلم العضو, Left: معلم المادة)
        if (hf.showFooter) {
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            val divX1 = inset + 8f
            val divX2 = PAGE_WIDTH - inset - 8f
            canvas.drawLine(divX1, OfficialHeaderMetrics.FOOTER_DIVIDER_Y, divX2, OfficialHeaderMetrics.FOOTER_DIVIDER_Y, divPaint)

            val footerCenterY = OfficialHeaderMetrics.FOOTER_TOP + OfficialHeaderMetrics.FOOTER_HEIGHT / 2f
            val sidePad = inset + 18f
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11.2f
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 10.8f
                typeface = regularTf
                textAlign = Paint.Align.CENTER
            }

            // Left: معلم المادة
            val leftSigX = sidePad + 90f
            canvas.drawText(hf.subjectTeacherTitle, leftSigX, footerCenterY - 4f, titlePaint)
            canvas.drawText(hf.subjectTeacherName, leftSigX, footerCenterY + 13f, namePaint)

            // Right: المعلم العضو
            val rightSigX = PAGE_WIDTH - sidePad - 90f
            canvas.drawText(hf.memberTeacherTitle, rightSigX, footerCenterY - 4f, titlePaint)
            canvas.drawText(hf.memberTeacherName, rightSigX, footerCenterY + 13f, namePaint)
        }
    }

    private fun drawHeaderColumnPdf(canvas: Canvas, lines: List<String>, x: Float, centerY: Float, paint: Paint) {
        val visible = lines.filter { it.isNotBlank() }
        if (visible.isEmpty()) return
        val step = 15.5f
        val startY = centerY - ((visible.size - 1) * step) / 2f + 4f
        visible.forEachIndexed { idx, line ->
            canvas.drawText(line, x, startY + idx * step, paint)
        }
    }

    private fun drawSwallowTailRibbonPdf(canvas: Canvas, w: Float, h: Float) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val foldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1D5DB")
            style = Paint.Style.FILL
        }

        val mainLeft = w * 0.16f
        val mainRight = w * 0.84f
        val mainTop = h * 0.06f
        val mainBot = h * 0.78f
        val tailTop = h * 0.22f
        val tailBot = h * 0.90f
        val tailNotch = w * 0.075f
        val foldDrop = h * 0.12f

        val leftTail = Path().apply {
            moveTo(mainLeft + w * 0.05f, tailTop)
            lineTo(0f, tailTop)
            lineTo(tailNotch, (tailTop + tailBot) / 2f)
            lineTo(0f, tailBot)
            lineTo(mainLeft + w * 0.05f, tailBot)
            close()
        }
        canvas.drawPath(leftTail, whiteFill)
        canvas.drawPath(leftTail, strokePaint)

        val rightTail = Path().apply {
            moveTo(mainRight - w * 0.05f, tailTop)
            lineTo(w, tailTop)
            lineTo(w - tailNotch, (tailTop + tailBot) / 2f)
            lineTo(w, tailBot)
            lineTo(mainRight - w * 0.05f, tailBot)
            close()
        }
        canvas.drawPath(rightTail, whiteFill)
        canvas.drawPath(rightTail, strokePaint)

        val leftFold = Path().apply {
            moveTo(mainLeft, mainBot)
            lineTo(mainLeft + w * 0.05f, mainBot)
            lineTo(mainLeft + w * 0.05f, tailBot)
            close()
        }
        canvas.drawPath(leftFold, foldFill)
        canvas.drawPath(leftFold, strokePaint)

        val rightFold = Path().apply {
            moveTo(mainRight, mainBot)
            lineTo(mainRight - w * 0.05f, mainBot)
            lineTo(mainRight - w * 0.05f, tailBot)
            close()
        }
        canvas.drawPath(rightFold, foldFill)
        canvas.drawPath(rightFold, strokePaint)

        val mainRect = Path().apply {
            moveTo(mainLeft, mainTop)
            lineTo(mainRight, mainTop)
            lineTo(mainRight, mainBot)
            lineTo(mainLeft, mainBot)
            close()
        }
        canvas.drawPath(mainRect, whiteFill)
        canvas.drawPath(mainRect, strokePaint)

        val subtlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, 0, 0, 0)
            strokeWidth = 0.55f
        }
        canvas.drawLine(mainLeft + 2f, mainTop + foldDrop * 0.1f, mainRight - 2f, mainTop + foldDrop * 0.1f, subtlePaint)
    }

    private fun drawImageItem(canvas: Canvas, item: ExamItem, x: Float, y: Float) {
        val path = item.imagePath ?: return
        val file = File(path)
        if (!file.exists()) return
        val bitmap = try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        } ?: return

        val width = (item.imageWidthFraction.coerceIn(0.08f, 0.98f) * PAGE_WIDTH)
        val aspect = if (bitmap.height > 0) bitmap.width.toFloat() / bitmap.height.toFloat() else item.imageAspectRatio
        val height = (width / aspect.coerceIn(0.2f, 5f)).coerceAtMost(PAGE_HEIGHT - 16f)

        val src = Rect(0, 0, bitmap.width, bitmap.height)
        val dst = RectF(x, y, x + width, y + height)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (item.imageAlpha.coerceIn(0.15f, 1f) * 255).toInt()
        }
        canvas.drawBitmap(bitmap, src, dst, paint)
    }

    private fun drawTextItem(
        canvas: Canvas,
        item: ExamItem,
        x: Float,
        y: Float,
        color: Int,
        typeface: Typeface
    ) {
        if (item.text.isEmpty()) return
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = item.sizeSp.coerceIn(8f, 64f)
            this.typeface = typeface
        }
        val maxW = ((PAGE_WIDTH * 0.88f) - 12f).coerceAtLeast(120f).coerceAtMost((PAGE_WIDTH - x - 12f).coerceAtLeast(80f)).toInt()
        val isRtl = ExamCanvasDefaults.hasArabic(item.text)
        val heuristic = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
        val layout = StaticLayout.Builder
            .obtain(item.text, 0, item.text.length, paint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(heuristic)
            .setLineSpacing(0f, 1.2f)
            .setIncludePad(false)
            .build()

        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }


    private fun drawFractionItem(
        canvas: Canvas,
        item: ExamItem,
        x: Float,
        y: Float,
        color: Int,
        typeface: Typeface
    ) {
        val num = item.numerator.ifBlank { " " }
        val den = item.denominator.ifBlank { " " }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = item.sizeSp.coerceIn(10f, 56f) * 0.92f
            this.typeface = typeface
        }
        val numW = paint.measureText(num)
        val denW = paint.measureText(den)
        val barW = maxOf(numW, denW, paint.textSize * 1.4f) + 12f
        val barY = y + paint.textSize + 5f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = (item.sizeSp / 12f).coerceIn(1.2f, 3.0f)
            strokeCap = Paint.Cap.ROUND
        }

        canvas.drawText(num, x + (barW - numW) / 2f, y + paint.textSize * 0.92f, paint)
        canvas.drawLine(x, barY, x + barW, barY, strokePaint)
        canvas.drawText(den, x + (barW - denW) / 2f, barY + paint.textSize + 2f, paint)
    }

    private fun drawRootItem(
        canvas: Canvas,
        item: ExamItem,
        x: Float,
        y: Float,
        color: Int,
        typeface: Typeface
    ) {
        val radicand = item.text.ifBlank { " " }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = item.sizeSp.coerceIn(10f, 56f) * 0.95f
            this.typeface = typeface
        }
        val bodyW = bodyPaint.measureText(radicand).coerceAtLeast(18f)
        val hookW = (bodyPaint.textSize * 0.85f).coerceAtLeast(14f)
        val pad = 8f
        val totalW = hookW + bodyW + pad * 2
        val topBarY = y + 4f
        val bottomY = topBarY + bodyPaint.textSize * 1.15f
        val midY = topBarY + bodyPaint.textSize * 0.62f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = (item.sizeSp / 12f).coerceIn(1.3f, 2.8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val path = Path()
        if (item.rootArabicRtl) {
            val rightX = x + totalW
            val hookCornerX = rightX - hookW
            path.moveTo(rightX, midY)
            path.lineTo(rightX - hookW * 0.55f, midY)
            path.lineTo(rightX - hookW * 0.28f, bottomY)
            path.lineTo(hookCornerX, topBarY)
            path.lineTo(x, topBarY)
            canvas.drawPath(path, strokePaint)
            val textX = x + pad + ((hookCornerX - x - pad - bodyW) / 2f).coerceAtLeast(0f)
            canvas.drawText(radicand, textX, topBarY + bodyPaint.textSize * 0.95f, bodyPaint)
            if (item.rootIndex.isNotBlank()) {
                val idxPaint = Paint(bodyPaint).apply { textSize = bodyPaint.textSize * 0.58f }
                canvas.drawText(item.rootIndex, rightX - hookW * 0.35f, topBarY + idxPaint.textSize * 0.7f, idxPaint)
            }
        } else {
            val hookCornerX = x + hookW
            val rightX = x + totalW
            path.moveTo(x, midY)
            path.lineTo(x + hookW * 0.42f, midY)
            path.lineTo(x + hookW * 0.68f, bottomY)
            path.lineTo(hookCornerX, topBarY)
            path.lineTo(rightX, topBarY)
            canvas.drawPath(path, strokePaint)
            canvas.drawText(radicand, hookCornerX + pad * 0.7f, topBarY + bodyPaint.textSize * 0.95f, bodyPaint)
            if (item.rootIndex.isNotBlank()) {
                val idxPaint = Paint(bodyPaint).apply { textSize = bodyPaint.textSize * 0.58f }
                canvas.drawText(item.rootIndex, x, topBarY + idxPaint.textSize * 0.7f, idxPaint)
            }
        }
    }

    private fun parseHexColor(hex: String): Int = try {
        Color.parseColor(hex)
    } catch (_: Exception) {
        Color.BLACK
    }
}
