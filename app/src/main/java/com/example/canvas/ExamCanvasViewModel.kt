package com.example.canvas

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

import androidx.compose.ui.text.TextRange
import com.example.util.DocxImporter

data class ExamCanvasUiState(
    val document: ExamDocument = ExamDocument(),
    val currentPageIndex: Int = 0,
    val selectedItemId: String? = null,
    val wordPageFocused: Boolean = false,
    val wordSelection: TextRange = TextRange.Zero,
    val wordTypingBold: Boolean = false,
    val wordTypingUnderline: Boolean = false,
    val wordTypingSuperscript: Boolean = false,
    val wordTypingSubscript: Boolean = false,
    val wordTypingFontSizeSp: Float? = null,
    val wordFocusRequestToken: Int = 0,
    val pendingWordMathFocusOffset: Int? = null,
    val englishDigits: Boolean = false,
    val showBorderOnPdf: Boolean = true,
    val savedDocuments: List<ExamDocument> = emptyList(),
    val statusMessage: String? = null
) {
    val currentPage: ExamPage
        get() = document.pages.getOrElse(currentPageIndex) { document.pages.first() }

    val selectedItem: ExamItem?
        get() = currentPage.items.firstOrNull { it.id == selectedItemId }

    val activeFontSizeDisplaySp: Float
        get() = selectedItem?.sizeSp
            ?: wordTypingFontSizeSp
            ?: currentPage.wordFontSizeSp
}

class ExamCanvasViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ExamCanvasRepository(application)
    private val _uiState = MutableStateFlow(ExamCanvasUiState())
    val uiState: StateFlow<ExamCanvasUiState> = _uiState.asStateFlow()

    init {
        val loaded = repository.load()
        _uiState.value = ExamCanvasUiState(
            document = loaded.activeDocument,
            currentPageIndex = 0,
            selectedItemId = null,
            englishDigits = loaded.englishDigits,
            showBorderOnPdf = loaded.showBorderOnPdf,
            savedDocuments = loaded.savedDocuments
        )
    }

    private fun persistActive(doc: ExamDocument) {
        val stamped = doc.copy(updatedAtMs = System.currentTimeMillis())
        _uiState.update { state ->
            val updatedSaved = if (state.savedDocuments.any { it.id == stamped.id }) {
                state.savedDocuments.map { if (it.id == stamped.id) stamped else it }
            } else {
                listOf(stamped) + state.savedDocuments
            }
            state.copy(document = stamped, savedDocuments = updatedSaved)
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveActiveDocument(stamped)
            repository.saveDocumentsList(_uiState.value.savedDocuments)
        }
    }

    private fun updateCurrentPage(transform: (ExamPage) -> ExamPage) {
        val state = _uiState.value
        val pageIdx = state.currentPageIndex.coerceIn(state.document.pages.indices)
        val newPages = state.document.pages.toMutableList()
        newPages[pageIdx] = transform(newPages[pageIdx])
        persistActive(state.document.copy(pages = newPages))
    }

    private fun updateCurrentPageItems(transform: (List<ExamItem>) -> List<ExamItem>) {
        updateCurrentPage { oldPage -> oldPage.copy(items = transform(oldPage.items)) }
    }

    private fun nextMaxZ(items: List<ExamItem>): Int = ((items.maxOfOrNull { it.zIndex } ?: 0) + 1).coerceAtLeast(1)
    private fun nextMinZ(items: List<ExamItem>): Int = ((items.minOfOrNull { it.zIndex } ?: 0) - 1).coerceAtMost(-1)

    fun selectItem(id: String?) {
        _uiState.update {
            it.copy(
                selectedItemId = id,
                wordPageFocused = if (id != null) false else it.wordPageFocused
            )
        }
    }

    fun setWordPageFocused(focused: Boolean) {
        _uiState.update {
            it.copy(
                wordPageFocused = focused,
                selectedItemId = if (focused) null else it.selectedItemId
            )
        }
    }

    fun focusWordPageInput() {
        _uiState.update {
            it.copy(
                selectedItemId = null,
                wordPageFocused = true,
                wordFocusRequestToken = it.wordFocusRequestToken + 1
            )
        }
    }

    fun clearPendingWordMathFocus() {
        _uiState.update { it.copy(pendingWordMathFocusOffset = null) }
    }

    fun updateWordSelection(selection: TextRange) {
        val maxLen = _uiState.value.currentPage.wordBody.length
        val safe = TextRange(
            selection.start.coerceIn(0, maxLen),
            selection.end.coerceIn(0, maxLen)
        )
        _uiState.update { it.copy(wordSelection = safe) }
    }

    fun onWordBodyEdited(newText: String, newSelection: TextRange) {
        val state = _uiState.value
        val page = state.currentPage
        val oldText = page.wordBody
        var updatedSpans = ExamRichTextFormat.adjustSpansForTextEdit(page.wordSpans, oldText, newText)

        // Apply active typing format to newly typed characters
        val addedCount = newText.length - oldText.length
        if (addedCount > 0) {
            var prefix = 0
            val minLen = minOf(oldText.length, newText.length)
            while (prefix < minLen && oldText[prefix] == newText[prefix]) {
                prefix++
            }
            val insStart = prefix
            val insEnd = (prefix + addedCount).coerceAtMost(newText.length)
            if (insEnd > insStart && (
                    state.wordTypingBold ||
                        state.wordTypingUnderline ||
                        state.wordTypingSuperscript ||
                        state.wordTypingSubscript ||
                        state.wordTypingFontSizeSp != null
                    )
            ) {
                updatedSpans = ExamRichTextFormat.applyStyleToRange(
                    spans = updatedSpans,
                    textLength = newText.length,
                    rangeStart = insStart,
                    rangeEnd = insEnd,
                    setFontSizeSp = state.wordTypingFontSizeSp,
                    setBold = if (state.wordTypingBold) true else null,
                    setUnderline = if (state.wordTypingUnderline) true else null,
                    setSuperscript = if (state.wordTypingSuperscript) true else null,
                    setSubscript = if (state.wordTypingSubscript) true else null
                )
            }
        }

        val safeSel = TextRange(
            newSelection.start.coerceIn(0, newText.length),
            newSelection.end.coerceIn(0, newText.length)
        )
        updateCurrentPage { it.copy(wordBody = newText, wordSpans = updatedSpans) }
        _uiState.update { it.copy(wordSelection = safeSel) }
    }

    fun insertTextIntoWordBody(textToInsert: String) {
        if (textToInsert.isEmpty()) return
        val state = _uiState.value
        val body = state.currentPage.wordBody
        val sel = state.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, body.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, body.length)
        val before = body.substring(0, s)
        val after = body.substring(e)
        val needsSpace = before.isNotEmpty() &&
            !before.last().isWhitespace() &&
            !textToInsert.first().isWhitespace() &&
            !VoiceExamCommandParser.isCombiningDiacritic(textToInsert.first()) &&
            !VoiceExamCommandParser.isTrailingPunctuation(textToInsert.first())
        val insertion = if (needsSpace) " $textToInsert" else textToInsert
        val newBody = before + insertion + after
        val newCursor = (s + insertion.length).coerceIn(0, newBody.length)
        onWordBodyEdited(newBody, TextRange(newCursor))
        _uiState.update {
            it.copy(
                selectedItemId = null,
                wordPageFocused = true,
                wordFocusRequestToken = it.wordFocusRequestToken + 1
            )
        }
    }

    fun insertMathTokenIntoWordBody(tokenText: String) {
        val state = _uiState.value
        val body = state.currentPage.wordBody
        val sel = state.wordSelection
        val cursor = minOf(sel.start, sel.end).coerceIn(0, body.length)
        val prefix = body.substring(0, cursor)
        val suffix = body.substring(cursor)
        val leadSpace = if (prefix.isNotEmpty() && !prefix.last().isWhitespace()) " " else ""
        val trailSpace = if (suffix.isNotEmpty() && !suffix.first().isWhitespace()) " " else ""
        val inserted = "$leadSpace$tokenText$trailSpace"
        val newBody = prefix + inserted + suffix
        val tokenStart = cursor + leadSpace.length
        onWordBodyEdited(newBody, TextRange(tokenStart + tokenText.length))
        _uiState.update {
            it.copy(
                selectedItemId = null,
                wordPageFocused = true,
                pendingWordMathFocusOffset = tokenStart + 1
            )
        }
    }

    fun selectPage(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(state.document.pages.indices)
            state.copy(currentPageIndex = clamped, selectedItemId = null, wordSelection = TextRange.Zero)
        }
    }

    fun addPage() {
        val state = _uiState.value
        val newPage = ExamPage(
            items = emptyList(),
            wordFontSizeSp = state.currentPage.wordFontSizeSp,
            wordLineSpacing = state.currentPage.wordLineSpacing,
            wordLetterSpacingSp = state.currentPage.wordLetterSpacingSp
        )
        val updatedPages = state.document.pages + newPage
        val newIndex = updatedPages.lastIndex
        persistActive(state.document.copy(pages = updatedPages))
        _uiState.update {
            it.copy(
                currentPageIndex = newIndex,
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                statusMessage = "تمت إضافة صفحة (${newIndex + 1}) وترحيل الفوتر إليها"
            )
        }
    }

    fun updateHeaderFooter(hf: ExamHeaderFooter) {
        persistActive(_uiState.value.document.copy(headerFooter = hf))
        _uiState.update { it.copy(statusMessage = "تم حفظ الهامشة والإطار والتوقيع") }
    }

    fun deleteCurrentPage() {
        val state = _uiState.value
        if (state.document.pages.size <= 1) {
            resetCurrentPage()
            return
        }
        val updatedPages = state.document.pages.toMutableList().apply {
            removeAt(state.currentPageIndex)
        }
        val newIndex = state.currentPageIndex.coerceAtMost(updatedPages.lastIndex)
        persistActive(state.document.copy(pages = updatedPages))
        _uiState.update {
            it.copy(
                currentPageIndex = newIndex,
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                statusMessage = "تم حذف الصفحة"
            )
        }
    }

    fun resetCurrentPage() {
        updateCurrentPage {
            ExamPage(items = ExamCanvasDefaults.defaultStarterItems(), wordBody = "")
        }
        _uiState.update {
            it.copy(
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                statusMessage = "تمت إعادة تعيين الصفحة"
            )
        }
    }

    fun addTextItem(initialText: String = "اكتب السؤال هنا..."): ExamItem {
        val items = _uiState.value.currentPage.items
        val newItem = ExamItem(
            type = ExamItemType.TEXT,
            text = initialText,
            x = 0.08f,
            y = (0.34f + (items.size % 5) * 0.06f).coerceAtMost(0.84f),
            sizeSp = 16f,
            bold = false,
            zIndex = nextMaxZ(items)
        )
        updateCurrentPageItems { it + newItem }
        _uiState.update { it.copy(selectedItemId = newItem.id, wordPageFocused = false) }
        return newItem
    }

    fun updateTextItem(id: String, newText: String) {
        updateCurrentPageItems { items ->
            items.map { if (it.id == id) it.copy(text = newText) else it }
        }
    }

    fun updateStyledTextItem(
        id: String,
        newText: String,
        sizeSp: Float,
        bold: Boolean,
        underlined: Boolean,
        lineSpacing: Float,
        letterSpacing: Float,
        rotationDeg: Float
    ) {
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == id) {
                    it.copy(
                        text = newText,
                        sizeSp = sizeSp.coerceIn(1f, 72f),
                        bold = bold,
                        isUnderlined = underlined,
                        lineSpacingMultiplier = lineSpacing.coerceIn(0.85f, 3.0f),
                        letterSpacingSp = letterSpacing.coerceIn(-1.5f, 6.0f),
                        shapeRotationDeg = ((rotationDeg % 360f) + 360f) % 360f
                    )
                } else it
            }
        }
    }

    fun addOrUpdateFraction(existingId: String?, numerator: String, denominator: String) {
        val num = numerator.trim()
        val den = denominator.trim()
        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) it.copy(numerator = num, denominator = den) else it
                }
            }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.FRACTION,
                numerator = num,
                denominator = den,
                x = 0.42f,
                y = 0.62f,
                sizeSp = 22f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update { it.copy(selectedItemId = newItem.id) }
        }
    }

    fun addOrUpdateAngle(
        existingId: String?,
        degrees: Float,
        label: String,
        lengthFraction: Float,
        rotationDeg: Float,
        strokePt: Float,
        showArc: Boolean,
        showLabel: Boolean
    ) {
        val cleanLabel = label.trim()
        val clampedDeg = degrees.coerceIn(5f, 355f)
        val clampedLen = lengthFraction.coerceIn(0.06f, 0.70f)
        val clampedRot = ((rotationDeg % 360f) + 360f) % 360f
        val clampedStroke = strokePt.coerceIn(0.8f, 5.0f)

        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(
                            text = cleanLabel,
                            angleDegrees = clampedDeg,
                            shapeLengthFraction = clampedLen,
                            shapeRotationDeg = clampedRot,
                            shapeStrokePt = clampedStroke,
                            showAngleArc = showArc,
                            showAngleLabel = showLabel
                        )
                    } else it
                }
            }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.ANGLE,
                text = cleanLabel,
                angleDegrees = clampedDeg,
                shapeLengthFraction = clampedLen,
                shapeRotationDeg = clampedRot,
                shapeStrokePt = clampedStroke,
                showAngleArc = showArc,
                showAngleLabel = showLabel,
                x = 0.28f,
                y = 0.34f,
                sizeSp = 18f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update { it.copy(selectedItemId = newItem.id, statusMessage = "تم إدراج الزاوية الهندسية") }
        }
    }

    fun addOrUpdateShape(
        existingId: String?,
        kind: ExamShapeKind,
        label: String,
        labelTop: String = "",
        labelBottom: String = "",
        labelRight: String = "",
        labelLeft: String = "",
        sizeSp: Float,
        bold: Boolean,
        lengthFraction: Float,
        rotationDeg: Float,
        strokePt: Float,
        showLabel: Boolean = label.isNotBlank() || labelTop.isNotBlank() || labelBottom.isNotBlank() || labelRight.isNotBlank() || labelLeft.isNotBlank()
    ) {
        val cleanLabel = label.trim()
        val cleanTop = labelTop.trim()
        val cleanBottom = labelBottom.trim()
        val cleanRight = labelRight.trim()
        val cleanLeft = labelLeft.trim()
        val clampedSize = sizeSp.coerceIn(8f, 34f)
        val clampedLen = lengthFraction.coerceIn(0.06f, 0.90f)
        val clampedRot = ((rotationDeg % 360f) + 360f) % 360f
        val clampedStroke = strokePt.coerceIn(0.8f, 5.0f)

        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(
                            text = cleanLabel,
                            labelTop = cleanTop,
                            labelBottom = cleanBottom,
                            labelRight = cleanRight,
                            labelLeft = cleanLeft,
                            sizeSp = clampedSize,
                            bold = bold,
                            shapeKind = kind,
                            shapeLengthFraction = clampedLen,
                            shapeRotationDeg = clampedRot,
                            shapeStrokePt = clampedStroke,
                            showAngleLabel = showLabel
                        )
                    } else it
                }
            }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.SHAPE,
                text = cleanLabel,
                labelTop = cleanTop,
                labelBottom = cleanBottom,
                labelRight = cleanRight,
                labelLeft = cleanLeft,
                sizeSp = clampedSize,
                bold = bold,
                shapeKind = kind,
                shapeLengthFraction = clampedLen,
                shapeRotationDeg = clampedRot,
                shapeStrokePt = clampedStroke,
                showAngleLabel = showLabel,
                x = 0.26f,
                y = 0.42f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update { it.copy(selectedItemId = newItem.id, wordPageFocused = false, statusMessage = "تم إدراج ${kind.labelAr}") }
        }
    }

    fun executeVoiceCommand(command: VoiceCanvasCommand) {
        when (command) {
            is VoiceCanvasCommand.InsertFraction -> {
                if (_uiState.value.wordPageFocused) {
                    insertMathTokenIntoWordBody("\\frac{${command.numerator}}{${command.denominator}}")
                } else {
                    addOrUpdateFraction(existingId = null, numerator = command.numerator, denominator = command.denominator)
                }
                _uiState.update { it.copy(statusMessage = "تم تنفيذ الأمر: ${command.summaryAr()}") }
            }
            is VoiceCanvasCommand.InsertAngle -> {
                addOrUpdateAngle(
                    existingId = null,
                    degrees = command.degrees,
                    label = command.label,
                    lengthFraction = 0.18f,
                    rotationDeg = 0f,
                    strokePt = 1.8f,
                    showArc = true,
                    showLabel = command.showLabel
                )
            }
            is VoiceCanvasCommand.InsertShape -> {
                addOrUpdateShape(
                    existingId = null,
                    kind = command.kind,
                    label = command.label,
                    sizeSp = 16f,
                    bold = false,
                    lengthFraction = 0.24f,
                    rotationDeg = 0f,
                    strokePt = 1.8f,
                    showLabel = command.showLabel
                )
            }
            is VoiceCanvasCommand.InsertRoot -> {
                if (_uiState.value.wordPageFocused) {
                    val cmd = if (command.isArabicRtl) "\\arsqrt" else "\\sqrt"
                    val token = if (command.index.isNotBlank()) "$cmd[${command.index}]{${command.radicand}}" else "$cmd{${command.radicand}}"
                    insertMathTokenIntoWordBody(token)
                } else {
                    addOrUpdateRoot(
                        existingId = null,
                        radicand = command.radicand,
                        index = command.index,
                        isArabicRtl = command.isArabicRtl
                    )
                }
                _uiState.update { it.copy(statusMessage = "تم تنفيذ الأمر: ${command.summaryAr()}") }
            }
            VoiceCanvasCommand.InsertDivider -> {
                addDivider()
            }
            is VoiceCanvasCommand.InsertText -> {
                if (command.text.isNotBlank()) {
                    insertTextIntoWordBody(command.text)
                    _uiState.update { it.copy(statusMessage = "تم إدراج النص في الصفحة بالإدخال الصوتي") }
                }
            }
        }
    }

    fun addDivider() {
        val items = _uiState.value.currentPage.items
        val newItem = ExamItem(
            type = ExamItemType.DIVIDER,
            shapeLengthFraction = 0.86f,
            shapeStrokePt = 1.6f,
            x = 0.07f,
            y = (0.30f + (items.size % 6) * 0.08f).coerceAtMost(0.82f),
            zIndex = nextMaxZ(items)
        )
        updateCurrentPageItems { it + newItem }
        _uiState.update { it.copy(selectedItemId = newItem.id, statusMessage = "تم إدراج خط فاصل") }
    }

    fun addOrUpdateRoot(existingId: String?, radicand: String, index: String, isArabicRtl: Boolean) {
        val body = radicand.trim().ifBlank { if (_uiState.value.englishDigits) "144" else "١٤٤" }
        val idx = index.trim()
        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(text = body, rootIndex = idx, rootArabicRtl = isArabicRtl)
                    } else it
                }
            }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.ROOT,
                text = body,
                rootIndex = idx,
                rootArabicRtl = isArabicRtl,
                x = 0.35f,
                y = 0.76f,
                sizeSp = 24f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update { it.copy(selectedItemId = newItem.id) }
        }
    }

    fun addImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                repository.copyImageToInternalStorage(uri)
            }
            if (copied == null) {
                _uiState.update { it.copy(statusMessage = "تعذّر تحميل الصورة، حاول مرة أخرى") }
                return@launch
            }
            val (path, aspect) = copied
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.IMAGE,
                imagePath = path,
                imageWidthFraction = 0.30f,
                imageAspectRatio = aspect,
                x = 0.25f,
                y = 0.50f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update { it.copy(selectedItemId = newItem.id, statusMessage = "تمت إضافة الصورة") }
        }
    }

    fun stageImageForCrop(uri: Uri, onReady: (sourcePath: String) -> Unit) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                repository.copyImageToInternalStorage(uri)
            }
            if (copied == null) {
                _uiState.update { it.copy(statusMessage = "تعذّر تحميل الصورة للقص، حاول مرة أخرى") }
                return@launch
            }
            onReady(copied.first)
        }
    }

    fun commitCroppedQuestion(
        sourcePath: String,
        cropRect: NormalizedCropRect,
        insertWidthFraction: Float,
        replaceItemId: String? = null
    ) {
        viewModelScope.launch {
            val cropped = withContext(Dispatchers.IO) {
                repository.cropAndSaveFile(sourcePath, cropRect)
            }
            if (cropped == null) {
                _uiState.update { it.copy(statusMessage = "تعذّر قص الجزء المحدد من الصورة") }
                return@launch
            }
            val (path, aspect) = cropped
            val safeWidth = insertWidthFraction.coerceIn(0.15f, 0.92f)
            if (replaceItemId != null) {
                updateCurrentPageItems { items ->
                    items.map {
                        if (it.id == replaceItemId) {
                            it.copy(
                                imagePath = path,
                                imageAspectRatio = aspect,
                                imageWidthFraction = safeWidth
                            )
                        } else it
                    }
                }
                _uiState.update { it.copy(statusMessage = "تم قص وتحديث الصورة") }
            } else {
                val items = _uiState.value.currentPage.items
                val newItem = ExamItem(
                    type = ExamItemType.IMAGE,
                    imagePath = path,
                    imageWidthFraction = safeWidth,
                    imageAspectRatio = aspect,
                    x = ((1f - safeWidth) / 2f).coerceIn(0.04f, 0.45f),
                    y = (0.24f + (items.size % 4) * 0.08f).coerceAtMost(0.68f),
                    zIndex = nextMaxZ(items)
                )
                updateCurrentPageItems { it + newItem }
                _uiState.update {
                    it.copy(
                        selectedItemId = newItem.id,
                        statusMessage = "تم إدراج السؤال المقصوص من الصورة"
                    )
                }
            }
        }
    }

    fun replaceImageFromUri(itemId: String, uri: Uri) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                repository.copyImageToInternalStorage(uri)
            } ?: return@launch
            val (path, aspect) = copied
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == itemId) it.copy(imagePath = path, imageAspectRatio = aspect) else it
                }
            }
            _uiState.update { it.copy(statusMessage = "تم استبدال الصورة") }
        }
    }

    fun moveItem(id: String, x: Float, y: Float) {
        val clampedX = x.coerceIn(-0.04f, 0.94f)
        val clampedY = y.coerceIn(0f, 0.95f)
        updateCurrentPageItems { items ->
            items.map { if (it.id == id) it.copy(x = clampedX, y = clampedY) else it }
        }
    }

    fun nudgeSelectedItem(dx: Float, dy: Float) {
        val item = _uiState.value.selectedItem ?: return
        moveItem(item.id, item.x + dx, item.y + dy)
    }

    fun rotateSelectedItem(deltaDeg: Float) {
        val item = _uiState.value.selectedItem ?: return
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == item.id) {
                    val next = ((it.shapeRotationDeg + deltaDeg) % 360f + 360f) % 360f
                    it.copy(shapeRotationDeg = next)
                } else it
            }
        }
    }

    fun resizeSelectedImage(deltaWidthFraction: Float) {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == id && it.type == ExamItemType.IMAGE) {
                    it.copy(imageWidthFraction = (it.imageWidthFraction + deltaWidthFraction).coerceIn(0.08f, 0.95f))
                } else it
            }
        }
    }

    fun resizeSelectedShapeDelta(deltaWidthFraction: Float) {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == id) {
                    when (it.type) {
                        ExamItemType.ANGLE -> it.copy(
                            shapeLengthFraction = (it.shapeLengthFraction + deltaWidthFraction * 0.5f).coerceIn(0.06f, 0.60f)
                        )
                        ExamItemType.SHAPE -> it.copy(
                            shapeLengthFraction = (it.shapeLengthFraction + deltaWidthFraction).coerceIn(0.06f, 0.88f)
                        )
                        ExamItemType.DIVIDER -> it.copy(
                            shapeLengthFraction = (it.shapeLengthFraction + deltaWidthFraction).coerceIn(0.10f, 0.92f)
                        )
                        else -> it
                    }
                } else it
            }
        }
    }

    fun updateImageStyle(id: String, widthFraction: Float, alpha: Float) {
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == id && it.type == ExamItemType.IMAGE) {
                    it.copy(
                        imageWidthFraction = widthFraction.coerceIn(0.08f, 0.95f),
                        imageAlpha = alpha.coerceIn(0.15f, 1.0f)
                    )
                } else it
            }
        }
    }

    fun adjustSelectedSize(deltaSp: Float) {
        val id = _uiState.value.selectedItemId
        if (id != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == id) {
                        when (it.type) {
                            ExamItemType.IMAGE -> {
                                val step = if (deltaSp > 0) 0.05f else -0.05f
                                it.copy(imageWidthFraction = (it.imageWidthFraction + step).coerceIn(0.08f, 0.95f))
                            }
                            ExamItemType.ANGLE -> {
                                val step = if (deltaSp > 0) 0.03f else -0.03f
                                it.copy(shapeLengthFraction = (it.shapeLengthFraction + step).coerceIn(0.06f, 0.60f))
                            }
                            ExamItemType.SHAPE, ExamItemType.DIVIDER -> {
                                val step = if (deltaSp > 0) 0.04f else -0.04f
                                it.copy(shapeLengthFraction = (it.shapeLengthFraction + step).coerceIn(0.08f, 0.92f))
                            }
                            else -> it.copy(sizeSp = (it.sizeSp + deltaSp).coerceIn(1f, 72f))
                        }
                    } else it
                }
            }
            return
        }
        val currSize = _uiState.value.wordTypingFontSizeSp ?: _uiState.value.currentPage.wordFontSizeSp
        setWordFontSize((currSize + deltaSp).coerceIn(1f, 72f))
    }

    fun setWordFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(1f, 72f)
        val selItem = _uiState.value.selectedItem
        if (selItem != null && selItem.type != ExamItemType.IMAGE && selItem.type != ExamItemType.DIVIDER) {
            updateCurrentPageItems { items ->
                items.map { if (it.id == selItem.id) it.copy(sizeSp = clamped) else it }
            }
            return
        }
        val page = _uiState.value.currentPage
        val sel = _uiState.value.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setFontSizeSp = clamped
            )
            updateCurrentPage { it.copy(wordSpans = nextSpans) }
        } else {
            updateCurrentPage { it.copy(wordFontSizeSp = clamped) }
            _uiState.update { it.copy(wordTypingFontSizeSp = clamped) }
        }
    }

    fun toggleSelectedBold() {
        val id = _uiState.value.selectedItemId
        if (id != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == id && it.type != ExamItemType.IMAGE && it.type != ExamItemType.DIVIDER) {
                        it.copy(bold = !it.bold)
                    } else it
                }
            }
            return
        }
        val page = _uiState.value.currentPage
        val sel = _uiState.value.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val currentlyBold = ExamRichTextFormat.hasStyleInRange(page.wordSpans, s, e) { it.bold }
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setBold = !currentlyBold
            )
            updateCurrentPage { it.copy(wordSpans = nextSpans) }
        } else {
            _uiState.update { it.copy(wordTypingBold = !it.wordTypingBold) }
        }
    }

    fun toggleUnderline() {
        val item = _uiState.value.selectedItem
        if (item != null && item.type == ExamItemType.TEXT) {
            updateCurrentPageItems { items ->
                items.map { if (it.id == item.id) it.copy(isUnderlined = !it.isUnderlined) else it }
            }
            return
        }
        val page = _uiState.value.currentPage
        val sel = _uiState.value.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val hasU = ExamRichTextFormat.hasStyleInRange(page.wordSpans, s, e) { it.underline }
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setUnderline = !hasU
            )
            updateCurrentPage { it.copy(wordSpans = nextSpans) }
        } else {
            _uiState.update { it.copy(wordTypingUnderline = !it.wordTypingUnderline) }
        }
    }

    fun toggleWordSuperscript() {
        val page = _uiState.value.currentPage
        val sel = _uiState.value.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val hasSup = ExamRichTextFormat.hasStyleInRange(page.wordSpans, s, e) { it.superscript }
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setSuperscript = !hasSup,
                setSubscript = false
            )
            updateCurrentPage { it.copy(wordSpans = nextSpans) }
        } else {
            _uiState.update {
                val next = !it.wordTypingSuperscript
                it.copy(
                    wordTypingSuperscript = next,
                    wordTypingSubscript = if (next) false else it.wordTypingSubscript,
                    statusMessage = if (next) "تم تفعيل وضع الأس (رقم/حرف صغير بالأعلى)" else "تم إيقاف وضع الأس"
                )
            }
        }
    }

    fun toggleWordSubscript() {
        val page = _uiState.value.currentPage
        val sel = _uiState.value.wordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val hasSub = ExamRichTextFormat.hasStyleInRange(page.wordSpans, s, e) { it.subscript }
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setSubscript = !hasSub,
                setSuperscript = false
            )
            updateCurrentPage { it.copy(wordSpans = nextSpans) }
        } else {
            _uiState.update {
                val next = !it.wordTypingSubscript
                it.copy(
                    wordTypingSubscript = next,
                    wordTypingSuperscript = if (next) false else it.wordTypingSuperscript,
                    statusMessage = if (next) "تم تفعيل وضع الدليل السفلي" else "تم إيقاف وضع الدليل السفلي"
                )
            }
        }
    }

    fun updateSpacing(lineSpacing: Float, letterSpacing: Float) {
        val item = _uiState.value.selectedItem
        if (item != null && item.type == ExamItemType.TEXT) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == item.id) {
                        it.copy(
                            lineSpacingMultiplier = lineSpacing.coerceIn(0.85f, 3.0f),
                            letterSpacingSp = letterSpacing.coerceIn(-1.5f, 6.0f)
                        )
                    } else it
                }
            }
            return
        }
        updateCurrentPage {
            it.copy(
                wordLineSpacing = lineSpacing.coerceIn(0.85f, 3.0f),
                wordLetterSpacingSp = letterSpacing.coerceIn(-1.5f, 6.0f)
            )
        }
        _uiState.update { it.copy(statusMessage = "تم تحديث تباعد الأسطر والنصوص") }
    }

    fun importWordUri(uri: Uri, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                DocxImporter.importFromUri(getApplication(), uri, repository)
            }
            val importedDoc = result.document
            if (importedDoc == null) {
                _uiState.update {
                    it.copy(statusMessage = result.errorMessage ?: "تعذّر استيراد ملف Word")
                }
                onComplete(false)
                return@launch
            }
            persistActive(importedDoc)
            _uiState.update {
                it.copy(
                    currentPageIndex = 0,
                    selectedItemId = null,
                    wordSelection = TextRange.Zero,
                    statusMessage = "تم استيراد «${importedDoc.title}» (${importedDoc.pages.size} صفحة)"
                )
            }
            onComplete(true)
        }
    }

    fun sendSelectedToBack() {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items ->
            val minZ = nextMinZ(items)
            items.map { if (it.id == id) it.copy(zIndex = minZ) else it }
        }
        _uiState.update { it.copy(statusMessage = "تم إرسال العنصر خلف النص") }
    }

    fun bringSelectedToFront() {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items ->
            val maxZ = nextMaxZ(items)
            items.map { if (it.id == id) it.copy(zIndex = maxZ) else it }
        }
        _uiState.update { it.copy(statusMessage = "تم إحضار العنصر أمام النص") }
    }

    fun deleteSelectedItem() {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items -> items.filterNot { it.id == id } }
        _uiState.update { it.copy(selectedItemId = null, statusMessage = "تم حذف العنصر") }
    }

    fun toggleEnglishDigits() {
        val next = !_uiState.value.englishDigits
        _uiState.update {
            it.copy(
                englishDigits = next,
                statusMessage = if (next) "الأرقام الافتراضية: الإنكليزية (0-9)" else "الأرقام الافتراضية: العربية (٠-٩)"
            )
        }
        repository.saveEnglishDigits(next)
    }

    fun togglePdfBorder() {
        val next = !_uiState.value.showBorderOnPdf
        _uiState.update {
            it.copy(
                showBorderOnPdf = next,
                statusMessage = if (next) "تم تفعيل إطار الصفحة عند الطباعة" else "تم إخفاء إطار الصفحة عند الطباعة"
            )
        }
        repository.saveShowBorderOnPdf(next)
    }

    fun renameCurrentDocument(title: String) {
        val clean = title.trim().ifBlank { "أسئلة امتحان" }
        persistActive(_uiState.value.document.copy(title = clean))
    }

    fun createNewDocument(title: String = "ورقة أسئلة جديدة") {
        val newDoc = ExamDocument(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "ورقة أسئلة جديدة" },
            pages = defaultStarterPages()
        )
        persistActive(newDoc)
        _uiState.update {
            it.copy(currentPageIndex = 0, selectedItemId = null, statusMessage = "تم إنشاء ورقة جديدة")
        }
    }

    fun openDocument(doc: ExamDocument) {
        persistActive(doc)
        _uiState.update {
            it.copy(currentPageIndex = 0, selectedItemId = null, statusMessage = "تم فتح: ${doc.title}")
        }
    }

    fun deleteSavedDocument(docId: String) {
        val remaining = _uiState.value.savedDocuments.filterNot { it.id == docId }
        val newActive = if (_uiState.value.document.id == docId) {
            remaining.firstOrNull() ?: ExamDocument()
        } else {
            _uiState.value.document
        }
        _uiState.update {
            it.copy(
                document = newActive,
                savedDocuments = remaining,
                currentPageIndex = 0,
                selectedItemId = null,
                statusMessage = "تم حذف المستند"
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveActiveDocument(newActive)
            repository.saveDocumentsList(remaining)
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
