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

data class ExamCanvasUiState(
    val document: ExamDocument = ExamDocument(),
    val currentPageIndex: Int = 0,
    val selectedItemId: String? = null,
    val englishDigits: Boolean = false,
    val showBorderOnPdf: Boolean = true,
    val savedDocuments: List<ExamDocument> = emptyList(),
    val statusMessage: String? = null
) {
    val currentPage: ExamPage
        get() = document.pages.getOrElse(currentPageIndex) { document.pages.first() }

    val selectedItem: ExamItem?
        get() = currentPage.items.firstOrNull { it.id == selectedItemId }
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

    private fun updateCurrentPageItems(transform: (List<ExamItem>) -> List<ExamItem>) {
        val state = _uiState.value
        val pageIdx = state.currentPageIndex.coerceIn(state.document.pages.indices)
        val newPages = state.document.pages.toMutableList()
        val oldPage = newPages[pageIdx]
        newPages[pageIdx] = oldPage.copy(items = transform(oldPage.items))
        persistActive(state.document.copy(pages = newPages))
    }

    private fun nextMaxZ(items: List<ExamItem>): Int = (items.maxOfOrNull { it.zIndex } ?: 0) + 1
    private fun nextMinZ(items: List<ExamItem>): Int = (items.minOfOrNull { it.zIndex } ?: 0) - 1

    fun selectItem(id: String?) {
        _uiState.update { it.copy(selectedItemId = id) }
    }

    fun selectPage(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(state.document.pages.indices)
            state.copy(currentPageIndex = clamped, selectedItemId = null)
        }
    }

    fun addPage() {
        val state = _uiState.value
        val newPage = ExamPage(items = emptyList())
        val updatedPages = state.document.pages + newPage
        val newIndex = updatedPages.lastIndex
        persistActive(state.document.copy(pages = updatedPages))
        _uiState.update {
            it.copy(
                currentPageIndex = newIndex,
                selectedItemId = null,
                statusMessage = "تمت إضافة صفحة جديدة (${newIndex + 1})"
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
                statusMessage = "تم حذف الصفحة"
            )
        }
    }

    fun resetCurrentPage() {
        updateCurrentPageItems { ExamCanvasDefaults.defaultStarterItems() }
        _uiState.update { it.copy(selectedItemId = null, statusMessage = "تمت إعادة تعيين الصفحة") }
    }

    fun addTextItem(initialText: String = "اكتب السؤال هنا..."): ExamItem {
        val items = _uiState.value.currentPage.items
        val newItem = ExamItem(
            type = ExamItemType.TEXT,
            text = initialText,
            x = 0.08f,
            y = (0.44f + (items.size % 5) * 0.06f).coerceAtMost(0.84f),
            sizeSp = 18f,
            bold = false,
            zIndex = nextMaxZ(items)
        )
        updateCurrentPageItems { it + newItem }
        _uiState.update { it.copy(selectedItemId = newItem.id) }
        return newItem
    }

    fun updateTextItem(id: String, newText: String) {
        updateCurrentPageItems { items ->
            items.map { if (it.id == id) it.copy(text = newText) else it }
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
        sizeSp: Float,
        bold: Boolean,
        lengthFraction: Float,
        rotationDeg: Float,
        strokePt: Float,
        showLabel: Boolean = label.isNotBlank()
    ) {
        val cleanLabel = label.trim()
        val clampedSize = sizeSp.coerceIn(10f, 34f)
        val clampedLen = lengthFraction.coerceIn(0.06f, 0.90f)
        val clampedRot = ((rotationDeg % 360f) + 360f) % 360f
        val clampedStroke = strokePt.coerceIn(0.8f, 5.0f)

        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(
                            text = cleanLabel,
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
            _uiState.update { it.copy(selectedItemId = newItem.id, statusMessage = "تم إدراج ${kind.labelAr}") }
        }
    }

    fun executeVoiceCommand(command: VoiceCanvasCommand) {
        when (command) {
            is VoiceCanvasCommand.InsertFraction -> {
                addOrUpdateFraction(existingId = null, numerator = command.numerator, denominator = command.denominator)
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
                addOrUpdateRoot(
                    existingId = null,
                    radicand = command.radicand,
                    index = command.index,
                    isArabicRtl = command.isArabicRtl
                )
                _uiState.update { it.copy(statusMessage = "تم تنفيذ الأمر: ${command.summaryAr()}") }
            }
            VoiceCanvasCommand.InsertDivider -> {
                addDivider()
            }
            is VoiceCanvasCommand.InsertText -> {
                if (command.text.isNotBlank()) {
                    addTextItem(command.text)
                    _uiState.update { it.copy(statusMessage = "تم إدراج النص بالإدخال الصوتي") }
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
        val clampedX = x.coerceIn(0f, 0.92f)
        val clampedY = y.coerceIn(0f, 0.94f)
        updateCurrentPageItems { items ->
            items.map { if (it.id == id) it.copy(x = clampedX, y = clampedY) else it }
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
        val id = _uiState.value.selectedItemId ?: return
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
                        else -> it.copy(sizeSp = (it.sizeSp + deltaSp).coerceIn(10f, 54f))
                    }
                } else it
            }
        }
    }

    fun toggleSelectedBold() {
        val id = _uiState.value.selectedItemId ?: return
        updateCurrentPageItems { items ->
            items.map {
                if (it.id == id && it.type != ExamItemType.IMAGE && it.type != ExamItemType.DIVIDER) {
                    it.copy(bold = !it.bold)
                } else it
            }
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
