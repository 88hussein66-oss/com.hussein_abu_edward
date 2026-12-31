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
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.LineHeightSpan
import android.text.style.UnderlineSpan
import com.example.util.MathExpressionEngine
import com.example.util.MathToken
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.ExamFontOption
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExamCanvasPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 width in pt (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in pt (72 dpi)

    private fun loadFontPair(context: Context, key: String?): Pair<Typeface, Typeface> {
        val option = ExamFontOption.fromKey(key)
        val reg = try {
            ResourcesCompat.getFont(context, option.regularRes) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        val bold = try {
            ResourcesCompat.getFont(context, option.boldRes) ?: Typeface.create(reg, Typeface.BOLD)
        } catch (_: Exception) {
            Typeface.create(reg, Typeface.BOLD)
        }
        return reg to bold
    }

    fun generatePdfFile(
        context: Context,
        documentModel: ExamDocument,
        drawBorder: Boolean = true
    ): File {
        val pdf = PdfDocument()
        val fontPairCache = mutableMapOf<String, Pair<Typeface, Typeface>>()
        val resolveFontPair: (String?) -> Pair<Typeface, Typeface> = { rawKey ->
            val key = rawKey?.takeIf { it.isNotBlank() } ?: documentModel.headerFooter.fontFamilyName
            fontPairCache.getOrPut(key) { loadFontPair(context, key) }
        }
        val (hfRegularTf, hfBoldTf) = resolveFontPair(documentModel.headerFooter.fontFamilyName)

        documentModel.pages.forEachIndexed { pageIndex, page ->
            val (pageRegularTf, pageBoldTf) = resolveFontPair(page.fontFamilyName)
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val pdfPage = pdf.startPage(pageInfo)
            drawPage(
                canvas = pdfPage.canvas,
                page = page,
                headerFooter = documentModel.headerFooter,
                watermark = documentModel.watermark,
                isFirstPage = pageIndex == 0,
                isLastPage = pageIndex == documentModel.pages.lastIndex,
                baseTypeface = pageRegularTf,
                boldTypeface = pageBoldTf,
                hfRegularTypeface = hfRegularTf,
                hfBoldTypeface = hfBoldTf,
                resolveTypefacePair = { key -> resolveFontPair(key ?: page.fontFamilyName) },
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
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
        )
    }

    internal fun renderPageForTest(
        canvas: Canvas,
        page: ExamPage,
        headerFooter: ExamHeaderFooter,
        watermark: WatermarkConfig = WatermarkConfig(),
        isFirstPage: Boolean,
        isLastPage: Boolean,
        drawBorder: Boolean = true
    ) {
        drawPage(
            canvas = canvas,
            page = page,
            headerFooter = headerFooter,
            watermark = watermark,
            isFirstPage = isFirstPage,
            isLastPage = isLastPage,
            baseTypeface = Typeface.DEFAULT,
            drawBorder = drawBorder
        )
    }

    private fun drawPage(
        canvas: Canvas,
        page: ExamPage,
        headerFooter: ExamHeaderFooter,
        watermark: WatermarkConfig,
        isFirstPage: Boolean,
        isLastPage: Boolean,
        baseTypeface: Typeface,
        boldTypeface: Typeface = Typeface.create(baseTypeface, Typeface.BOLD),
        hfRegularTypeface: Typeface = baseTypeface,
        hfBoldTypeface: Typeface = boldTypeface,
        resolveTypefacePair: ((String?) -> Pair<Typeface, Typeface>)? = null,
        drawBorder: Boolean
    ) {
        // Pure white A4 background
        canvas.drawColor(Color.WHITE)

        // 0. Optional Watermark behind frame, header, body text, and items
        drawWatermarkPdf(canvas, watermark, boldTypeface)

        // Official outer frame, Basmalah, 3-column header with swallow-tail ribbon, and bottom signatures
        drawOfficialFrameOverlayPdf(
            canvas = canvas,
            hf = headerFooter,
            isFirstPage = isFirstPage,
            isLastPage = isLastPage,
            regularTf = hfRegularTypeface,
            boldTf = hfBoldTypeface,
            allowBorder = drawBorder
        )

        val orderedItems = page.items.sortedBy { it.zIndex }
        // 1. Items layered behind text (zIndex < 0)
        for (item in orderedItems.filter { it.zIndex < 0 }) {
            val (itemReg, itemBold) = if (item.fontFamilyName != null && resolveTypefacePair != null) {
                resolveTypefacePair(item.fontFamilyName)
            } else {
                baseTypeface to boldTypeface
            }
            drawSinglePdfItem(canvas, item, itemReg, itemBold)
        }

        // 2. Direct Word-like body text (with spans, font family, font size 1..72, superscripts, underline, inline math)
        if (page.wordBody.isNotBlank()) {
            drawWordBodyPdf(
                canvas = canvas,
                page = page,
                hf = headerFooter,
                isFirstPage = isFirstPage,
                isLastPage = isLastPage,
                baseTypeface = baseTypeface,
                boldTypeface = boldTypeface,
                resolveTypefacePair = resolveTypefacePair
            )
        }

        // 3. Foreground floating items (zIndex >= 0)
        for (item in orderedItems.filter { it.zIndex >= 0 }) {
            val (itemReg, itemBold) = if (item.fontFamilyName != null && resolveTypefacePair != null) {
                resolveTypefacePair(item.fontFamilyName)
            } else {
                baseTypeface to boldTypeface
            }
            drawSinglePdfItem(canvas, item, itemReg, itemBold)
        }
    }

    private fun drawSinglePdfItem(
        canvas: Canvas,
        item: ExamItem,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        val itemX = (item.x.coerceIn(-0.45f, 0.99f)) * PAGE_WIDTH
        val itemY = (item.y.coerceIn(-0.35f, 0.99f)) * PAGE_HEIGHT
        val itemColor = parseHexColor(item.colorHex)
        val typeface = if (item.bold) boldTypeface else baseTypeface

        when (item.type) {
            ExamItemType.IMAGE -> drawImageItem(canvas, item, itemX, itemY)
            ExamItemType.TEXT -> drawTextItem(canvas, item, itemX, itemY, itemColor, typeface)
            ExamItemType.ANGLE -> drawPdfAngleItem(canvas, item, itemX, itemY, itemColor, typeface)
            ExamItemType.SHAPE -> drawPdfShapeItem(canvas, item, itemX, itemY, itemColor, typeface)
            ExamItemType.DIVIDER -> drawPdfDividerItem(canvas, item, itemX, itemY, itemColor)
            ExamItemType.FRACTION -> drawFractionItem(canvas, item, itemX, itemY, itemColor, typeface)
            ExamItemType.ROOT -> drawRootItem(canvas, item, itemX, itemY, itemColor, typeface)
            ExamItemType.TABLE -> drawTableItem(canvas, item, itemX, itemY, itemColor, baseTypeface, boldTypeface)
        }
    }

    private fun drawWatermarkPdf(canvas: Canvas, wm: WatermarkConfig, baseTypeface: Typeface) {
        if (wm.mode == WatermarkMode.NONE) return
        val centerX = PAGE_WIDTH / 2f
        val centerY = PAGE_HEIGHT / 2f
        val alphaInt = (wm.alpha.coerceIn(0.04f, 0.60f) * 255).toInt()

        canvas.save()
        canvas.rotate(wm.rotationDeg, centerX, centerY)
        when (wm.mode) {
            WatermarkMode.NONE -> Unit
            WatermarkMode.TEXT -> {
                val txt = wm.text.trim()
                if (txt.isNotEmpty()) {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = parseHexColor(wm.colorHex)
                        alpha = alphaInt
                        textSize = wm.fontSizeSp.coerceIn(14f, 72f)
                        typeface = Typeface.create(baseTypeface, if (wm.bold) Typeface.BOLD else Typeface.NORMAL)
                        textAlign = Paint.Align.CENTER
                    }
                    val fm = paint.fontMetrics
                    canvas.drawText(txt, centerX, centerY - (fm.ascent + fm.descent) / 2f, paint)
                }
            }
            WatermarkMode.IMAGE -> {
                val path = wm.imagePath
                if (!path.isNullOrBlank()) {
                    val file = File(path)
                    if (file.exists()) {
                        val bmp = try {
                            BitmapFactory.decodeFile(file.absolutePath)
                        } catch (_: Exception) {
                            null
                        }
                        if (bmp != null) {
                            val drawW = (wm.imageWidthFraction.coerceIn(0.15f, 0.90f) * PAGE_WIDTH)
                            val aspect = if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 1f
                            val drawH = (drawW / aspect.coerceIn(0.2f, 5f)).coerceAtMost(PAGE_HEIGHT * 0.7f)
                            val dst = RectF(
                                centerX - drawW / 2f,
                                centerY - drawH / 2f,
                                centerX + drawW / 2f,
                                centerY + drawH / 2f
                            )
                            val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaInt }
                            canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dst, p)
                        }
                    }
                }
            }
        }
        canvas.restore()
    }

    private fun drawTableItem(
        canvas: Canvas,
        item: ExamItem,
        x: Float,
        y: Float,
        borderColor: Int,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        val rows = item.tableRows.coerceIn(1, 12)
        val cols = item.tableCols.coerceIn(1, 8)
        val tableW = (item.tableWidthFraction.coerceIn(0.25f, 0.94f) * PAGE_WIDTH)
        val colWeights = ExamTableMetrics.normalizedColWeights(cols, item.tableColWeights)
        val colWidths = FloatArray(cols) { c -> tableW * colWeights[c] }
        val rowMinHeightsPt = ExamTableMetrics.resolvedRowMinHeightsPt(rows, item.tableRowHeightsPt)
        val pad = 5f
        val fontSizePt = item.sizeSp.coerceIn(6f, 36f)
        val strokeW = item.tableBorderPt.coerceIn(0.4f, 4.0f)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.FILL
        }
        val cellBgPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val regularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = fontSizePt
            typeface = if (item.bold) boldTypeface else baseTypeface
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = fontSizePt
            typeface = boldTypeface
        }

        val rowLayouts = Array(rows) { r ->
            val isHeader = r == 0 && item.tableHeaderRow
            val p = if (isHeader) boldPaint else regularPaint
            Array(cols) { c ->
                // RTL column order: column 0 is on the right side
                val txt = item.tableCells.getOrNull(r)?.getOrNull(c).orEmpty().ifEmpty { " " }
                val innerW = (colWidths[c] - pad * 2f).coerceAtLeast(14f).toInt()
                StaticLayout.Builder
                    .obtain(txt, 0, txt.length, p, innerW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setLineSpacing(0f, 1.2f)
                    .setIncludePad(false)
                    .build()
            }
        }
        val rowHeights = FloatArray(rows) { r ->
            val maxH = rowLayouts[r].maxOfOrNull { it.height.toFloat() } ?: fontSizePt
            val contentH = (maxH + pad * 2f).coerceAtLeast(fontSizePt + pad * 2f)
            val customMin = rowMinHeightsPt.getOrNull(r) ?: 0f
            maxOf(contentH, customMin)
        }
        val totalH = rowHeights.sum()

        // Compute left X coordinate for each RTL column (col 0 sits rightmost)
        val colLefts = FloatArray(cols)
        var rightCursor = tableW
        for (c in 0 until cols) {
            rightCursor -= colWidths[c]
            colLefts[c] = rightCursor
        }

        canvas.save()
        canvas.translate(x, y)
        if (item.shapeRotationDeg != 0f) {
            canvas.rotate(item.shapeRotationDeg, tableW / 2f, totalH / 2f)
        }
        var curY = 0f
        for (r in 0 until rows) {
            val isHeader = r == 0 && item.tableHeaderRow
            val rh = rowHeights[r]
            for (c in 0 until cols) {
                val left = colLefts[c]
                val cw = colWidths[c]
                val rect = RectF(left, curY, left + cw, curY + rh)
                canvas.drawRect(rect, if (isHeader) headerBgPaint else cellBgPaint)
                canvas.drawRect(rect, borderPaint)
                val layout = rowLayouts[r][c]
                canvas.save()
                canvas.translate(left + pad, curY + (rh - layout.height) / 2f)
                layout.draw(canvas)
                canvas.restore()
            }
            curY += rh
        }
        canvas.restore()
    }

    private fun drawOfficialFrameOverlayPdf(
        canvas: Canvas,
        hf: ExamHeaderFooter,
        isFirstPage: Boolean,
        isLastPage: Boolean,
        regularTf: Typeface,
        boldTf: Typeface,
        allowBorder: Boolean
    ) {
        val inset = OfficialHeaderMetrics.BORDER_INSET

        // 1. Outer decorative frame matching ExamCanvasDecorations (all 13 styles)
        if (allowBorder && hf.borderStyle != PageBorderStyle.NONE) {
            drawPageBorderPdf(canvas, hf.borderStyle, inset)
        }

        val accentColor = HeaderAccentPalette.parseAndroidColor(hf.headerAccentColorHex)
        val shouldShowHeader = hf.showHeader && (isFirstPage || hf.repeatHeaderOnAllPages)
        val shouldShowFooter = hf.showFooter && (isLastPage || hf.repeatFooterOnAllPages)

        // 2. Draggable Basmalah sitting cleanly across the top border line with white cutout
        if (shouldShowHeader && hf.basmalah.isNotBlank()) {
            val basPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = hf.basmalahFontSizeSp.coerceIn(10f, 28f)
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val textW = basPaint.measureText(hf.basmalah)
            val centerX = PAGE_WIDTH / 2f + hf.basmalahOffsetXPt
            val centerY = inset + hf.basmalahOffsetYPt
            val bgPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRect(centerX - textW / 2f - 10f, centerY - 11f, centerX + textW / 2f + 10f, centerY + 11f, bgPaint)
            val fm = basPaint.fontMetrics
            canvas.drawText(hf.basmalah, centerX, centerY - (fm.ascent + fm.descent) / 2f, basPaint)
        }

        // 3. Official 3-Column Header with selectable shape, ornament, color, and divider
        if (shouldShowHeader) {
            if (hf.headerOrnament != HeaderOrnament.NONE) {
                HeaderDesignPdfRenderer.drawOrnament(
                    canvas = canvas,
                    ornament = hf.headerOrnament,
                    pageWidth = PAGE_WIDTH.toFloat(),
                    inset = inset,
                    headerTop = OfficialHeaderMetrics.HEADER_TOP,
                    headerHeight = OfficialHeaderMetrics.HEADER_HEIGHT,
                    accent = accentColor
                )
            }

            val sideInset = inset + 12f
            val totalW = PAGE_WIDTH - sideInset * 2f
            val isEnglish = hf.isEnglishTemplate
            val startWeight = if (isEnglish) 0.68f else 0.95f
            val centerWeight = if (isEnglish) 2.20f else 1.45f
            val endWeight = if (isEnglish) 0.84f else 1.05f
            val totalWeight = startWeight + centerWeight + endWeight
            val startColW = totalW * (startWeight / totalWeight)
            val leftColW = totalW * (endWeight / totalWeight)
            val centerColW = totalW * (centerWeight / totalWeight)
            val rightColW = totalW * (startWeight / totalWeight)
            val sideFontPt = hf.headerFontSizeSp.coerceIn(7f, 20f)
            val titleFontBasePt = hf.headerTitleFontSizeSp.coerceIn(8f, 22f)
            val colStep = (sideFontPt * 1.4f).coerceAtLeast(11f)

            val centerY = OfficialHeaderMetrics.HEADER_TOP + OfficialHeaderMetrics.HEADER_HEIGHT / 2f

            if (isEnglish) {
                val engStartPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = sideFontPt
                    typeface = boldTf
                    textAlign = Paint.Align.LEFT
                }
                val engTopY = OfficialHeaderMetrics.HEADER_TOP + 18f
                listOf(hf.rightLine1, hf.rightLine2, hf.rightLine3).filter { it.isNotBlank() }.forEachIndexed { idx, line ->
                    canvas.drawText(line, sideInset + 4f + hf.headerRightOffsetXPt, engTopY + hf.headerRightOffsetYPt + idx * colStep, engStartPaint)
                }

                val engEndPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = sideFontPt
                    typeface = boldTf
                    textAlign = Paint.Align.RIGHT
                }
                listOf(hf.leftLine1, hf.leftLine2, hf.leftLine3).filter { it.isNotBlank() }.forEachIndexed { idx, line ->
                    canvas.drawText(line, PAGE_WIDTH - sideInset - 4f + hf.headerLeftOffsetXPt, engTopY + hf.headerLeftOffsetYPt + idx * colStep, engEndPaint)
                }
            } else {
                // RTL Arabic: Grade/Subject/Time on LEFT, School/Admin on RIGHT (draggable offsets applied)
                val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = sideFontPt
                    typeface = boldTf
                    textAlign = Paint.Align.RIGHT
                }
                val leftAnchorX = sideInset + leftColW - 4f + hf.headerLeftOffsetXPt
                drawHeaderColumnPdf(canvas, listOf(hf.leftLine1, hf.leftLine2, hf.leftLine3), leftAnchorX, centerY + hf.headerLeftOffsetYPt, leftPaint, colStep)

                val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = sideFontPt
                    typeface = boldTf
                    textAlign = Paint.Align.CENTER
                }
                val rightCenterX = sideInset + leftColW + centerColW + rightColW / 2f + hf.headerRightOffsetXPt
                drawHeaderColumnPdf(canvas, listOf(hf.rightLine1, hf.rightLine2, hf.rightLine3), rightCenterX, centerY + hf.headerRightOffsetYPt, rightPaint, colStep)
            }

            // Center customizable, draggable, resizable ribbon shape
            val ribbonW = centerColW * hf.headerRibbonWidthScale.coerceIn(0.55f, 1.85f)
            val ribbonH = 68f * hf.headerRibbonHeightScale.coerceIn(0.60f, 1.75f)
            val baseRibbonCenterX = if (isEnglish) {
                sideInset + startColW + centerColW / 2f
            } else {
                sideInset + leftColW + centerColW / 2f
            }
            val ribbonCenterX = baseRibbonCenterX + hf.headerRibbonOffsetXPt.coerceIn(-160f, 160f)
            val ribbonCenterY = centerY + hf.headerRibbonOffsetYPt.coerceIn(-28f, 48f)
            val ribbonLeft = ribbonCenterX - ribbonW / 2f
            val ribbonTop = ribbonCenterY - ribbonH / 2f
            canvas.save()
            canvas.translate(ribbonLeft, ribbonTop)
            HeaderDesignPdfRenderer.drawRibbon(canvas, hf.headerRibbonStyle, ribbonW, ribbonH, accentColor)
            canvas.restore()

            val hTextScale = hf.headerRibbonHeightScale.coerceIn(0.75f, 1.45f)
            val ribbonTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = titleFontBasePt * hTextScale
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val titleBaselineOffset = -(ribbonTitlePaint.fontMetrics.ascent + ribbonTitlePaint.fontMetrics.descent) / 2f
            val yearPaint = Paint(ribbonTitlePaint).apply {
                textSize = (titleFontBasePt * 0.92f).coerceAtLeast(7f) * hTextScale
            }
            val lineGap = (titleFontBasePt * 0.68f).coerceAtLeast(6.5f) * hTextScale
            canvas.drawText(hf.centerTitle, ribbonCenterX, ribbonCenterY - lineGap + titleBaselineOffset * 0.6f, ribbonTitlePaint)
            canvas.drawText(hf.centerYear, ribbonCenterX, ribbonCenterY + lineGap + titleBaselineOffset * 0.6f, yearPaint)

            // Customizable divider below header (can be deleted by choosing NONE)
            if (hf.headerDividerStyle != HeaderDividerStyle.NONE) {
                val divX1 = inset + 8f
                val divX2 = PAGE_WIDTH - inset - 8f
                HeaderDesignPdfRenderer.drawDivider(
                    canvas = canvas,
                    style = hf.headerDividerStyle,
                    startX = divX1,
                    endX = divX2,
                    y = OfficialHeaderMetrics.HEADER_DIVIDER_Y,
                    accent = accentColor
                )
            }
        }

        // 4. Bottom signature divider & editable teachers — last page or repeated on all pages
        if (shouldShowFooter) {
            val footerDivY = OfficialHeaderMetrics.footerDividerY(hf)
            val footerTop = OfficialHeaderMetrics.footerTop(hf)
            val footerH = OfficialHeaderMetrics.footerHeight(hf)
            val footerFontPt = hf.footerFontSizeSp.coerceIn(7f, 20f)
            val lineOffset = (footerFontPt * 0.72f).coerceAtLeast(6f)
            if (!hf.allowWriteInFooterMargin) {
                val clearPaint = Paint().apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawRect(
                    inset + 2f,
                    footerDivY - 1f,
                    PAGE_WIDTH - inset - 2f,
                    PAGE_HEIGHT - inset - 2f,
                    clearPaint
                )
            }
            if (hf.showFooterDivider) {
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                }
                val divX1 = inset + 8f
                val divX2 = PAGE_WIDTH - inset - 8f
                canvas.drawLine(divX1, footerDivY, divX2, footerDivY, divPaint)
            }

            val footerCenterY = footerTop + footerH / 2f
            val sidePad = inset + 18f
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = footerFontPt
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = (footerFontPt * 0.96f).coerceAtLeast(6.5f)
                typeface = regularTf
                textAlign = Paint.Align.CENTER
            }

            val leftSigX = sidePad + (PAGE_WIDTH - sidePad * 2f) * 0.25f
            val rightSigX = sidePad + (PAGE_WIDTH - sidePad * 2f) * 0.75f
            if (hf.isEnglishTemplate && hf.memberTeacherName.isBlank() && hf.subjectTeacherName.isBlank()) {
                val baselineY = footerCenterY - (titlePaint.fontMetrics.ascent + titlePaint.fontMetrics.descent) / 2f
                val leftAligned = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT }
                val rightAligned = Paint(titlePaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(hf.memberTeacherTitle, sidePad + hf.footerMemberOffsetXPt, baselineY + hf.footerMemberOffsetYPt, leftAligned)
                canvas.drawText(hf.subjectTeacherTitle, PAGE_WIDTH - sidePad + hf.footerSubjectOffsetXPt, baselineY + hf.footerSubjectOffsetYPt, rightAligned)
            } else if (hf.isEnglishTemplate) {
                val mx = leftSigX + hf.footerMemberOffsetXPt
                val my = footerCenterY + hf.footerMemberOffsetYPt
                val sx = rightSigX + hf.footerSubjectOffsetXPt
                val sy = footerCenterY + hf.footerSubjectOffsetYPt
                canvas.drawText(hf.memberTeacherTitle, mx, my - lineOffset * 0.45f, titlePaint)
                canvas.drawText(hf.memberTeacherName, mx, my + lineOffset * 1.45f, namePaint)
                canvas.drawText(hf.subjectTeacherTitle, sx, sy - lineOffset * 0.45f, titlePaint)
                canvas.drawText(hf.subjectTeacherName, sx, sy + lineOffset * 1.45f, namePaint)
            } else {
                // RTL Arabic: معلم المادة on LEFT, المعلم العضو on RIGHT (draggable offsets applied)
                val sx = leftSigX + hf.footerSubjectOffsetXPt
                val sy = footerCenterY + hf.footerSubjectOffsetYPt
                val mx = rightSigX + hf.footerMemberOffsetXPt
                val my = footerCenterY + hf.footerMemberOffsetYPt
                canvas.drawText(hf.subjectTeacherTitle, sx, sy - lineOffset * 0.45f, titlePaint)
                canvas.drawText(hf.subjectTeacherName, sx, sy + lineOffset * 1.45f, namePaint)
                canvas.drawText(hf.memberTeacherTitle, mx, my - lineOffset * 0.45f, titlePaint)
                canvas.drawText(hf.memberTeacherName, mx, my + lineOffset * 1.45f, namePaint)
            }
        }
    }

    private fun drawPageBorderPdf(canvas: Canvas, style: PageBorderStyle, inset: Float) {
        val right = PAGE_WIDTH - inset
        val bottom = PAGE_HEIGHT - inset
        fun strokePaint(w: Float, dash: FloatArray? = null) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.style = Paint.Style.STROKE
            strokeWidth = w
            if (dash != null) pathEffect = DashPathEffect(dash, 0f)
        }
        when (style) {
            PageBorderStyle.NONE -> Unit
            PageBorderStyle.DASH_DOT -> {
                canvas.drawRect(inset, inset, right, bottom, strokePaint(3.4f, floatArrayOf(14f, 6f, 3f, 6f)))
            }
            PageBorderStyle.SOLID -> {
                canvas.drawRect(inset, inset, right, bottom, strokePaint(1.8f))
            }
            PageBorderStyle.DOUBLE_LINE -> {
                val gap = 4.0f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(1.4f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(1.4f))
            }
            PageBorderStyle.THICK_INNER_THIN -> {
                val gap = 4.8f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(3.6f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(1.0f))
            }
            PageBorderStyle.ORNATE_CORNERS -> {
                val gap = 4.0f
                val cs = 18f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(2.0f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(0.9f))
                val whiteFill = Paint().apply { color = Color.WHITE; this.style = Paint.Style.FILL }
                val blackFill = Paint().apply { color = Color.BLACK; this.style = Paint.Style.FILL }
                val sqStroke = strokePaint(1.3f)
                val corners = listOf(
                    inset to inset,
                    (right - cs) to inset,
                    inset to (bottom - cs),
                    (right - cs) to (bottom - cs)
                )
                for ((cx, cy) in corners) {
                    canvas.drawRect(cx, cy, cx + cs, cy + cs, whiteFill)
                    canvas.drawRect(cx, cy, cx + cs, cy + cs, sqStroke)
                    val inner = cs * 0.34f
                    val ox = cx + (cs - inner) / 2f
                    val oy = cy + (cs - inner) / 2f
                    canvas.drawRect(ox, oy, ox + inner, oy + inner, blackFill)
                }
            }
            PageBorderStyle.ROUNDED_FRAME -> {
                val rad = 14f
                val gap = 4.0f
                canvas.drawRoundRect(RectF(inset, inset, right, bottom), rad, rad, strokePaint(2.2f))
                canvas.drawRoundRect(RectF(inset + gap, inset + gap, right - gap, bottom - gap), rad - 2f, rad - 2f, strokePaint(0.9f))
            }
            PageBorderStyle.DOUBLE_ORNATE_DIAMOND -> {
                val gap = 4.2f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(2.0f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(1.0f))
                val dR = 8.5f
                val whiteFill = Paint().apply { color = Color.WHITE; this.style = Paint.Style.FILL }
                val blackFill = Paint().apply { color = Color.BLACK; this.style = Paint.Style.FILL }
                val dStroke = strokePaint(1.3f)
                val corners = listOf(
                    (inset + gap * 0.5f) to (inset + gap * 0.5f),
                    (right - gap * 0.5f) to (inset + gap * 0.5f),
                    (inset + gap * 0.5f) to (bottom - gap * 0.5f),
                    (right - gap * 0.5f) to (bottom - gap * 0.5f)
                )
                for ((cx, cy) in corners) {
                    val p = Path().apply {
                        moveTo(cx, cy - dR)
                        lineTo(cx + dR, cy)
                        lineTo(cx, cy + dR)
                        lineTo(cx - dR, cy)
                        close()
                    }
                    canvas.drawPath(p, whiteFill)
                    canvas.drawPath(p, dStroke)
                    canvas.drawCircle(cx, cy, dR * 0.28f, blackFill)
                }
            }
            PageBorderStyle.TRIPLE_CLASSIC -> {
                val g1 = 3.4f
                val g2 = 6.8f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(2.2f))
                canvas.drawRect(inset + g1, inset + g1, right - g1, bottom - g1, strokePaint(0.9f))
                canvas.drawRect(inset + g2, inset + g2, right - g2, bottom - g2, strokePaint(1.5f))
            }
            PageBorderStyle.SCALLOPED_CORNERS -> {
                val gap = 4.0f
                val r = 14f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(2.0f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(0.9f))
                val whiteFill = Paint().apply { color = Color.WHITE; this.style = Paint.Style.FILL }
                val outerArc = strokePaint(1.6f)
                val innerArc = strokePaint(0.9f)
                val corners = listOf(
                    Triple(inset, inset, 0f),
                    Triple(right, inset, 90f),
                    Triple(inset, bottom, 270f),
                    Triple(right, bottom, 180f)
                )
                for ((cx, cy, startAngle) in corners) {
                    val outerRect = RectF(cx - r, cy - r, cx + r, cy + r)
                    canvas.drawArc(outerRect, startAngle, 90f, true, whiteFill)
                    canvas.drawArc(outerRect, startAngle, 90f, false, outerArc)
                    val ir = r * 0.58f
                    val innerRect = RectF(cx - ir, cy - ir, cx + ir, cy + ir)
                    canvas.drawArc(innerRect, startAngle, 90f, false, innerArc)
                }
            }
            PageBorderStyle.BRAIDED_DASH -> {
                val gap = 4.2f
                val outer = strokePaint(2.4f, floatArrayOf(10f, 5f))
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.6f
                    pathEffect = DashPathEffect(floatArrayOf(10f, 5f), 7.5f)
                }
                canvas.drawRect(inset, inset, right, bottom, outer)
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, inner)
            }
            PageBorderStyle.INNER_DOTS -> {
                val gap = 5.0f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(2.2f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(1.8f, floatArrayOf(2f, 4.5f)))
            }
            PageBorderStyle.BOOK_FRAME -> {
                val gap = 5.5f
                val bar = 14f
                canvas.drawRect(inset, inset, right, bottom, strokePaint(1.4f))
                canvas.drawRect(inset + gap, inset + gap, right - gap, bottom - gap, strokePaint(2.4f))
                val br = strokePaint(2.6f)
                val x1 = inset - 1.5f
                val y1 = inset - 1.5f
                val x2 = right + 1.5f
                val y2 = bottom + 1.5f
                canvas.drawLine(x1, y1, x1 + bar, y1, br)
                canvas.drawLine(x1, y1, x1, y1 + bar, br)
                canvas.drawLine(x2, y1, x2 - bar, y1, br)
                canvas.drawLine(x2, y1, x2, y1 + bar, br)
                canvas.drawLine(x1, y2, x1 + bar, y2, br)
                canvas.drawLine(x1, y2, x1, y2 - bar, br)
                canvas.drawLine(x2, y2, x2 - bar, y2, br)
                canvas.drawLine(x2, y2, x2, y2 - bar, br)
            }
        }
    }

    private fun drawHeaderColumnPdf(canvas: Canvas, lines: List<String>, x: Float, centerY: Float, paint: Paint, step: Float = 15.5f) {
        val visible = lines.filter { it.isNotBlank() }
        if (visible.isEmpty()) return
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
        val height = (width / aspect.coerceIn(0.2f, 5f)).coerceAtMost(PAGE_HEIGHT.toFloat())

        val src = Rect(0, 0, bitmap.width, bitmap.height)
        val dst = RectF(x, y, x + width, y + height)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (item.imageAlpha.coerceIn(0.15f, 1f) * 255).toInt()
        }
        canvas.save()
        if (item.shapeRotationDeg != 0f) {
            canvas.rotate(item.shapeRotationDeg, x + width / 2f, y + height / 2f)
        }
        canvas.drawBitmap(bitmap, src, dst, paint)
        canvas.restore()
    }

    private fun drawWordBodyPdf(
        canvas: Canvas,
        page: ExamPage,
        hf: ExamHeaderFooter,
        isFirstPage: Boolean,
        isLastPage: Boolean,
        baseTypeface: Typeface,
        boldTypeface: Typeface,
        resolveTypefacePair: ((String?) -> Pair<Typeface, Typeface>)? = null
    ) {
        val margins = ExamPageMargins.resolve(
            page = page,
            headerFooter = hf,
            isFirstPage = isFirstPage,
            isLastPage = isLastPage
        )
        val topPt = margins.topPt
        val bottomPt = margins.bottomYpt
        val sidePt = margins.sidePt
        val availW = (PAGE_WIDTH - sidePt * 2f).coerceAtLeast(120f).toInt()
        val fontSizePt = page.wordFontSizeSp.coerceIn(1f, 72f)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = fontSizePt
            typeface = if (page.wordBold) boldTypeface else baseTypeface
            letterSpacing = (page.wordLetterSpacingSp / fontSizePt).coerceIn(-0.15f, 0.5f)
        }

        val targetLineHeightPt = (fontSizePt * page.wordLineSpacing.coerceIn(0.85f, 3.0f)).coerceAtLeast(fontSizePt * 0.85f)
        val exactLineHeightSpan = object : LineHeightSpan {
            override fun chooseHeight(
                text: CharSequence?,
                start: Int,
                end: Int,
                spanstartv: Int,
                lineHeight: Int,
                fm: Paint.FontMetricsInt
            ) {
                val originH = fm.descent - fm.ascent
                val target = kotlin.math.ceil(targetLineHeightPt.toDouble()).toInt().coerceAtLeast(1)
                if (originH <= 0) return
                val diff = target - originH
                val topAdjust = diff / 2
                val botAdjust = diff - topAdjust
                fm.ascent -= topAdjust
                fm.top = fm.ascent
                fm.descent += botAdjust
                fm.bottom = fm.descent
            }
        }

        if (!MathExpressionEngine.containsMathMarkup(page.wordBody)) {
            val spanned = SpannableStringBuilder(
                ExamRichTextFormat.buildSpannableForPdf(
                    text = page.wordBody,
                    spans = page.wordSpans,
                    baseFontSizePt = fontSizePt,
                    baseBold = page.wordBold,
                    baseUnderline = page.wordUnderline,
                    boldTypeface = boldTypeface,
                    resolveTypefacePair = resolveTypefacePair
                )
            )
            if (spanned.isNotEmpty()) {
                spanned.setSpan(exactLineHeightSpan, 0, spanned.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
            }
            val isRtl = if (page.wordBody.isBlank()) {
                !hf.isEnglishTemplate
            } else {
                ExamCanvasDefaults.hasArabic(page.wordBody)
            }
            val heuristic = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
            val layout = StaticLayout.Builder
                .obtain(spanned, 0, spanned.length, paint, availW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(heuristic)
                .setLineSpacing(0f, 1.0f)
                .setIncludePad(false)
                .build()

            canvas.save()
            canvas.clipRect(sidePt, topPt, PAGE_WIDTH - sidePt, bottomPt)
            canvas.translate(sidePt, topPt)
            layout.draw(canvas)
            canvas.restore()
            return
        }

        // Line-by-line draw when body contains inline fractions / roots
        canvas.save()
        canvas.clipRect(sidePt, topPt, PAGE_WIDTH - sidePt, bottomPt)
        var cursorY = topPt
        val lines = page.wordBody.split("\n")
        for (line in lines) {
            if (cursorY >= bottomPt) break
            if (!MathExpressionEngine.containsMathMarkup(line)) {
                val display = SpannableStringBuilder(line.ifEmpty { " " })
                display.setSpan(exactLineHeightSpan, 0, display.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                val isRtl = ExamCanvasDefaults.hasArabic(display.toString())
                val heuristic = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
                val layout = StaticLayout.Builder
                    .obtain(display, 0, display.length, paint, availW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(heuristic)
                    .setLineSpacing(0f, 1.0f)
                    .setIncludePad(false)
                    .build()
                if (cursorY + layout.height > bottomPt + 2f) break
                canvas.save()
                canvas.translate(sidePt, cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height
            } else {
                val mathLineH = drawInlineMathPdfLine(
                    canvas = canvas,
                    line = line,
                    leftX = sidePt,
                    topY = cursorY,
                    availW = availW.toFloat(),
                    textPaint = paint,
                    baseTypeface = baseTypeface,
                    lineSpacingMult = page.wordLineSpacing,
                    fractionGapPt = page.wordFractionGapPt
                )
                cursorY += mathLineH
            }
        }
        canvas.restore()
    }

    private fun drawInlineMathPdfLine(
        canvas: Canvas,
        line: String,
        leftX: Float,
        topY: Float,
        availW: Float,
        textPaint: TextPaint,
        baseTypeface: Typeface,
        lineSpacingMult: Float,
        fractionGapPt: Float
    ): Float {
        val tokens = MathExpressionEngine.parseLine(line)
        val isRtl = ExamCanvasDefaults.hasArabic(line) || tokens.any { it is MathToken.Root && it.isArabicRtl }
        val lineH = (textPaint.textSize * maxOf(1.65f, lineSpacingMult.coerceIn(0.85f, 3.0f) * 1.45f)).coerceAtLeast(24f)
        var curX = if (isRtl) leftX + availW else leftX
        val baseY = topY + lineH * 0.54f
        val gap = fractionGapPt.coerceIn(-6f, 14f)

        for (tok in tokens) {
            when (tok) {
                is MathToken.PlainText -> {
                    val w = textPaint.measureText(tok.text)
                    val drawX = if (isRtl) curX - w else curX
                    canvas.drawText(tok.text, drawX, baseY + textPaint.textSize * 0.3f, textPaint)
                    curX = if (isRtl) curX - w - 3f else curX + w + 3f
                }
                is MathToken.Fraction -> {
                    val fPaint = Paint(textPaint).apply { textSize = (textPaint.textSize * 0.85f).coerceAtLeast(8f) }
                    val fm = fPaint.fontMetrics
                    val numW = fPaint.measureText(tok.numerator)
                    val denW = fPaint.measureText(tok.denominator)
                    val barW = maxOf(numW, denW, fPaint.textSize * 1.3f) + 6f
                    val drawX = if (isRtl) curX - barW else curX
                    val barY = baseY
                    val numBaseline = barY - (fm.descent * 0.35f) - (gap * 0.65f) - 0.5f
                    val denBaseline = barY + (-fm.ascent * 0.80f) + (gap * 0.65f) + 0.5f
                    canvas.drawText(tok.numerator, drawX + (barW - numW) / 2f, numBaseline, fPaint)
                    val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = textPaint.color
                        strokeWidth = 1.2f
                    }
                    canvas.drawLine(drawX, barY, drawX + barW, barY, strokeP)
                    canvas.drawText(tok.denominator, drawX + (barW - denW) / 2f, denBaseline, fPaint)
                    curX = if (isRtl) curX - barW - 4f else curX + barW + 4f
                }
                is MathToken.Root -> {
                    val bodyW = textPaint.measureText(tok.radicand).coerceAtLeast(16f)
                    val totalW = bodyW + 24f
                    val drawX = if (isRtl) curX - totalW else curX
                    drawRootItem(
                        canvas = canvas,
                        item = ExamItem(
                            type = ExamItemType.ROOT,
                            text = tok.radicand,
                            rootIndex = tok.index,
                            rootArabicRtl = tok.isArabicRtl,
                            sizeSp = textPaint.textSize
                        ),
                        x = drawX,
                        y = topY + 2f,
                        color = textPaint.color,
                        typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                    )
                    curX = if (isRtl) curX - totalW - 4f else curX + totalW + 4f
                }
                is MathToken.LongDivision, is MathToken.BoxToken -> {
                    val label = if (tok is MathToken.BoxToken) "[ ${tok.content} ]" else "${(tok as MathToken.LongDivision).dividend} ÷ ${tok.divisor}"
                    val w = textPaint.measureText(label)
                    val drawX = if (isRtl) curX - w else curX
                    canvas.drawText(label, drawX, baseY + textPaint.textSize * 0.3f, textPaint)
                    curX = if (isRtl) curX - w - 4f else curX + w + 4f
                }
            }
        }
        return lineH + 4f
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
        val sz = item.sizeSp.coerceIn(1f, 72f)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sz
            this.typeface = typeface
            letterSpacing = (item.letterSpacingSp / sz).coerceIn(-0.15f, 0.5f)
        }
        val maxW = ((PAGE_WIDTH * 0.88f) - 12f).coerceAtLeast(120f).coerceAtMost((PAGE_WIDTH - x - 12f).coerceAtLeast(80f)).toInt()
        val isRtl = ExamCanvasDefaults.hasArabic(item.text)
        val heuristic = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
        val textCharSeq: CharSequence = if (item.isUnderlined) {
            SpannableStringBuilder(item.text).apply {
                setSpan(UnderlineSpan(), 0, item.text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else {
            item.text
        }
        val layout = StaticLayout.Builder
            .obtain(textCharSeq, 0, textCharSeq.length, paint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(heuristic)
            .setLineSpacing(0f, item.lineSpacingMultiplier.coerceIn(0.85f, 3.0f))
            .setIncludePad(false)
            .build()

        canvas.save()
        canvas.translate(x, y)
        if (item.shapeRotationDeg != 0f) {
            canvas.rotate(item.shapeRotationDeg, layout.width / 2f, layout.height / 2f)
        }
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
        val fm = paint.fontMetrics
        val numW = paint.measureText(num)
        val denW = paint.measureText(den)
        val barW = maxOf(numW, denW, paint.textSize * 1.35f) + 10f
        val gap = item.fractionGapPt.coerceIn(-6f, 14f)
        val numBaseline = y + (-fm.ascent * 0.88f)
        val barY = (numBaseline + (fm.descent * 0.35f) + (gap * 0.65f) + 0.5f).coerceAtLeast(y + 4f)
        val denBaseline = barY + (-fm.ascent * 0.80f) + (gap * 0.65f) + 0.5f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = (item.sizeSp / 12f).coerceIn(1.2f, 3.0f)
            strokeCap = Paint.Cap.ROUND
        }

        canvas.drawText(num, x + (barW - numW) / 2f, numBaseline, paint)
        canvas.drawLine(x, barY, x + barW, barY, strokePaint)
        canvas.drawText(den, x + (barW - denW) / 2f, denBaseline, paint)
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
