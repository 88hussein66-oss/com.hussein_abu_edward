package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DocumentEntity
import com.example.data.model.BlockType
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContent
import com.example.data.model.DocumentJsonHelper
import com.example.data.model.TextAlignment
import com.example.data.repository.DeveloperSettingsManager
import com.example.data.repository.DeveloperSettingsState
import com.example.data.repository.DocumentRepository
import com.example.data.repository.SocialPlatform
import com.example.data.template.TemplateProvider
import com.example.util.ArabicAndMathSymbols
import com.example.util.DocumentPdfExporter
import com.example.util.VoiceLanguage
import com.example.util.VoiceState
import com.example.util.VoiceTypingManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScreenState {
    WELCOME,
    HOME,
    EDITOR
}

enum class ActiveBottomSheet {
    NONE,
    DIACRITICS,
    PUNCTUATION,
    MATH_SYMBOLS,
    NUMERALS,
    VOICE_INPUT,
    ADD_BLOCK,
    STYLE_SETTINGS
}

class DocumentViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DocumentRepository
    private val developerSettingsManager = DeveloperSettingsManager(application)
    val voiceManager: VoiceTypingManager = VoiceTypingManager(application)

    val developerState: StateFlow<DeveloperSettingsState> = developerSettingsManager.state

    private val _screenState = MutableStateFlow(ScreenState.WELCOME)
    val screenState: StateFlow<ScreenState> = _screenState.asStateFlow()

    private val _currentDocId = MutableStateFlow<Long>(0L)
    val currentDocId: StateFlow<Long> = _currentDocId.asStateFlow()

    private val _currentDoc = MutableStateFlow(DocumentContent())
    val currentDoc: StateFlow<DocumentContent> = _currentDoc.asStateFlow()

    private val _activeBlockIndex = MutableStateFlow(0)
    val activeBlockIndex: StateFlow<Int> = _activeBlockIndex.asStateFlow()

    private val _activeCursorOffset = MutableStateFlow<Int?>(null)
    val activeCursorOffset: StateFlow<Int?> = _activeCursorOffset.asStateFlow()

    private val _pendingFocusOffset = MutableStateFlow<Int?>(null)
    val pendingFocusOffset: StateFlow<Int?> = _pendingFocusOffset.asStateFlow()

    private val _activeSheet = MutableStateFlow(ActiveBottomSheet.NONE)
    val activeSheet: StateFlow<ActiveBottomSheet> = _activeSheet.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val voiceState: StateFlow<VoiceState> = voiceManager.state

    init {
        val db = AppDatabase.getDatabase(application)
        repository = DocumentRepository(db.documentDao())
    }

    val documents: StateFlow<List<DocumentEntity>> = combine(
        repository.allDocuments,
        _searchQuery
    ) { docs, query ->
        if (query.isBlank()) {
            docs
        } else {
            docs.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.previewSnippet.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun navigateToHome() {
        _activeSheet.value = ActiveBottomSheet.NONE
        voiceManager.stopListening()
        _screenState.value = ScreenState.HOME
    }

    suspend fun isRemotePasswordConfigured(): Result<Boolean> =
        developerSettingsManager.isRemotePasswordConfigured()

    suspend fun verifyDeveloperPin(pin: String): Result<Boolean> =
        developerSettingsManager.verifyRemotePin(pin)

    suspend fun initializeDeveloperPin(pin: String): Result<Unit> =
        developerSettingsManager.initializeRemotePin(pin)

    fun updateSocialLink(id: String, title: String, url: String, isVisible: Boolean) {
        developerSettingsManager.updateSocialLink(id, title, url, isVisible)
        _statusMessage.value = "تم تحديث إعدادات رابط التواصل"
    }

    fun addCustomSocialLink(platform: SocialPlatform, title: String, url: String) {
        developerSettingsManager.addCustomLink(platform, title, url, isVisible = true)
        _statusMessage.value = "تمت إضافة الرابط وتفعيله"
    }

    fun removeSocialLink(id: String) {
        developerSettingsManager.removeCustomLink(id)
        _statusMessage.value = "تم تحديث قائمة الروابط"
    }

    fun updateGithubRepo(repo: String) {
        developerSettingsManager.updateGithubRepo(repo)
        _statusMessage.value = "تم حفظ مستودع GitHub للتحديثات"
    }

    suspend fun updateDeveloperPin(pin: String): Result<Unit> =
        developerSettingsManager.updateRemotePin(pin)

    fun openTemplate(templateId: String) {
        val fresh = TemplateProvider.createFreshContentFromTemplate(templateId)
        _currentDocId.value = 0L
        _currentDoc.value = fresh
        _activeBlockIndex.value = 0
        _activeSheet.value = ActiveBottomSheet.NONE
        _screenState.value = ScreenState.EDITOR
    }

    fun openDocument(entity: DocumentEntity) {
        val content = DocumentJsonHelper.fromJson(entity.contentJson)
        _currentDocId.value = entity.id
        _currentDoc.value = content
        _activeBlockIndex.value = 0
        _activeSheet.value = ActiveBottomSheet.NONE
        _screenState.value = ScreenState.EDITOR
    }

    fun createBlankDocument() {
        openTemplate("official_iraqi_exam")
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setActiveSheet(sheet: ActiveBottomSheet) {
        _activeSheet.value = sheet
    }

    fun setActiveBlock(index: Int) {
        if (index in 0 until _currentDoc.value.blocks.size) {
            if (_activeBlockIndex.value != index) {
                _activeCursorOffset.value = null
            }
            _activeBlockIndex.value = index
        }
    }

    fun setActiveCursorOffset(blockIndex: Int, offset: Int) {
        if (blockIndex in 0 until _currentDoc.value.blocks.size) {
            _activeBlockIndex.value = blockIndex
            _activeCursorOffset.value = offset.coerceAtLeast(0)
        }
    }

    fun clearPendingFocusOffset() {
        _pendingFocusOffset.value = null
    }

    fun updateDocumentTitle(title: String) {
        _currentDoc.value = _currentDoc.value.copy(title = title)
    }

    fun updateInstitutionHeader(header: String) {
        _currentDoc.value = _currentDoc.value.copy(institutionHeader = header)
    }

    fun updateDocumentDate(date: String) {
        _currentDoc.value = _currentDoc.value.copy(documentDate = date)
    }

    fun updateFooterNotes(notes: String) {
        _currentDoc.value = _currentDoc.value.copy(footerNotes = notes)
    }

    fun createIraqiExamCustom(
        stage: com.example.data.template.IraqiSchoolStage,
        subject: com.example.data.template.IraqiSubject,
        term: com.example.data.template.IraqiExamTerm,
        schoolName: String = stage.defaultSchoolSuffix,
        teacherName: String = "معلم / مدرس المادة",
        subjectCustomName: String = subject.displayNameAr,
        examYear: String = "٢٠٢٥ / ٢٠٢٦",
        examTime: String = stage.defaultExamTime
    ) {
        val exam = com.example.data.template.IraqiExamTemplates.generateIraqiExam(
            stage = stage,
            subject = subject,
            term = term,
            schoolName = schoolName,
            teacherName = teacherName,
            subjectCustomName = subjectCustomName,
            examYear = examYear,
            examTime = examTime
        )
        _currentDocId.value = 0L
        _currentDoc.value = exam
        _activeBlockIndex.value = 0
        _activeSheet.value = ActiveBottomSheet.NONE
        _screenState.value = ScreenState.EDITOR
    }

    fun updateIraqiExamDetails(
        ministry: String? = null,
        school: String? = null,
        subject: String? = null,
        grade: String? = null,
        term: String? = null,
        year: String? = null,
        time: String? = null,
        note: String? = null,
        teacher: String? = null
    ) {
        var doc = _currentDoc.value
        ministry?.let { doc = doc.copy(examMinistry = it) }
        school?.let { doc = doc.copy(examSchool = it) }
        subject?.let { doc = doc.copy(examSubject = it) }
        grade?.let { doc = doc.copy(examGrade = it) }
        term?.let { doc = doc.copy(examTerm = it) }
        year?.let { doc = doc.copy(examYear = it) }
        time?.let { doc = doc.copy(examTime = it) }
        note?.let { doc = doc.copy(examNote = it) }
        teacher?.let { doc = doc.copy(teacherName = it) }
        _currentDoc.value = doc
    }

    fun updateBlockScore(index: Int, scoreText: String) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(scoreText = scoreText)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun updateBlock(index: Int, block: DocumentBlock) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (index in list.indices) {
            list[index] = block
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun updateBlockText(index: Int, text: String) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(text = text)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun updateBlockSecondaryText(index: Int, secText: String) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(secondaryText = secText)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun insertTextIntoActiveBlock(inserted: String) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (list.isEmpty()) return
        val currentIdx = _activeBlockIndex.value.coerceIn(list.indices)
        val curr = list[currentIdx]
        val targetIdx = if (curr.type == BlockType.PARAGRAPH || curr.type == BlockType.HEADING || curr.type == BlockType.MATH_FORMULA) {
            currentIdx
        } else {
            val found = list.indexOfFirst {
                it.type == BlockType.PARAGRAPH || it.type == BlockType.HEADING || it.type == BlockType.MATH_FORMULA
            }
            if (found >= 0) {
                _activeBlockIndex.value = found
                _activeCursorOffset.value = null
                found
            } else {
                currentIdx
            }
        }
        val targetBlock = list[targetIdx]
        val oldText = targetBlock.text
        val insertPos = (_activeCursorOffset.value ?: oldText.length).coerceIn(0, oldText.length)
        val newText = oldText.substring(0, insertPos) + inserted + oldText.substring(insertPos)
        list[targetIdx] = targetBlock.copy(text = newText)
        _currentDoc.value = _currentDoc.value.copy(blocks = list)
        val newOffset = insertPos + inserted.length
        _activeCursorOffset.value = newOffset
        if (inserted.contains("\\frac{") || inserted.contains("\\arsqrt") || inserted.contains("\\sqrt") || inserted.contains("\\longdiv{") || inserted.contains("\\box{")) {
            _pendingFocusOffset.value = insertPos
        }
    }

    fun addBlock(type: BlockType, insertAfterIndex: Int = -1) {
        val list = _currentDoc.value.blocks.toMutableList()
        val newBlock = when (type) {
            BlockType.HEADING -> DocumentBlock(
                type = BlockType.HEADING,
                text = "عنوان جديد",
                fontSizeSp = 20,
                isBold = true,
                textColorHex = "#1E3A8A"
            )
            BlockType.PARAGRAPH -> DocumentBlock(
                type = BlockType.PARAGRAPH,
                text = "اكتب النص هنا...",
                fontSizeSp = 16
            )
            BlockType.MATH_FORMULA -> DocumentBlock(
                type = BlockType.MATH_FORMULA,
                text = "x = (-b ± √(b² - 4ac)) / 2a",
                secondaryText = "القانون العام لحل المعادلة التربيعية"
            )
            BlockType.LIST -> DocumentBlock(
                type = BlockType.LIST,
                listItems = listOf("عنصر القائمة الأول", "عنصر القائمة الثاني")
            )
            BlockType.TABLE -> DocumentBlock(
                type = BlockType.TABLE,
                tableHeaders = listOf("الرقم", "البيان", "الدرجة / السعر"),
                tableRows = listOf(
                    listOf("١", "البند الأول", "١٠٠"),
                    listOf("٢", "البند الثاني", "١٥٠")
                )
            )
            BlockType.IMAGE -> DocumentBlock(
                type = BlockType.IMAGE,
                text = "صورة توضيحية",
                imageWidthPercent = 60,
                imageWrapMode = "INLINE"
            )
            BlockType.DIVIDER -> DocumentBlock(
                type = BlockType.DIVIDER,
                text = "---"
            )
            BlockType.SIGNATURE -> DocumentBlock(
                type = BlockType.SIGNATURE,
                signatureRole = "المعلم العضو\n.......................",
                signatureName = "معلم المادة\n......................."
            )
        }

        val targetIndex = if (insertAfterIndex >= 0 && insertAfterIndex < list.size) {
            insertAfterIndex + 1
        } else {
            list.size
        }

        list.add(targetIndex, newBlock)
        _currentDoc.value = _currentDoc.value.copy(blocks = list)
        _activeBlockIndex.value = targetIndex
        _activeSheet.value = ActiveBottomSheet.NONE
    }

    fun removeBlock(index: Int) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (list.size > 1 && index in list.indices) {
            list.removeAt(index)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
            _activeBlockIndex.value = (index - 1).coerceAtLeast(0)
        }
    }

    fun moveBlock(index: Int, directionUp: Boolean) {
        val list = _currentDoc.value.blocks.toMutableList()
        val target = if (directionUp) index - 1 else index + 1
        if (index in list.indices && target in list.indices) {
            val item = list.removeAt(index)
            list.add(target, item)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
            _activeBlockIndex.value = target
        }
    }

    fun updateActiveBlockStyle(
        fontSizeSp: Int? = null,
        isBold: Boolean? = null,
        isItalic: Boolean? = null,
        isUnderline: Boolean? = null,
        alignment: TextAlignment? = null,
        textColorHex: String? = null,
        lineSpacingExtraSp: Int? = null,
        topSpacingDp: Int? = null,
        bottomSpacingDp: Int? = null
    ) {
        val idx = _activeBlockIndex.value
        val list = _currentDoc.value.blocks.toMutableList()
        if (idx in list.indices) {
            var b = list[idx]
            fontSizeSp?.let { b = b.copy(fontSizeSp = it) }
            isBold?.let { b = b.copy(isBold = it) }
            isItalic?.let { b = b.copy(isItalic = it) }
            isUnderline?.let { b = b.copy(isUnderline = it) }
            alignment?.let { b = b.copy(alignment = it) }
            textColorHex?.let { b = b.copy(textColorHex = it) }
            lineSpacingExtraSp?.let { b = b.copy(lineSpacingExtraSp = it.coerceIn(0, 36)) }
            topSpacingDp?.let { b = b.copy(topSpacingDp = it.coerceIn(0, 60)) }
            bottomSpacingDp?.let { b = b.copy(bottomSpacingDp = it.coerceIn(0, 60)) }
            list[idx] = b
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun setBlockImage(index: Int, uri: String) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(imageUri = uri)
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
        }
    }

    fun convertNumerals(toArabic: Boolean, entireDoc: Boolean = false) {
        val list = _currentDoc.value.blocks.toMutableList()
        if (entireDoc) {
            for (i in list.indices) {
                val b = list[i]
                val newText = if (toArabic) ArabicAndMathSymbols.toArabicNumerals(b.text) else ArabicAndMathSymbols.toEnglishNumerals(b.text)
                val newSec = if (toArabic) ArabicAndMathSymbols.toArabicNumerals(b.secondaryText) else ArabicAndMathSymbols.toEnglishNumerals(b.secondaryText)
                val newItems = b.listItems.map { if (toArabic) ArabicAndMathSymbols.toArabicNumerals(it) else ArabicAndMathSymbols.toEnglishNumerals(it) }
                val newRows = b.tableRows.map { r -> r.map { if (toArabic) ArabicAndMathSymbols.toArabicNumerals(it) else ArabicAndMathSymbols.toEnglishNumerals(it) } }
                list[i] = b.copy(text = newText, secondaryText = newSec, listItems = newItems, tableRows = newRows)
            }
            _currentDoc.value = _currentDoc.value.copy(blocks = list)
            _statusMessage.value = if (toArabic) "تم تحويل جميع أرقام المستند إلى أرقام عربية (٠-٩)" else "تم تحويل جميع أرقام المستند إلى أرقام إنجليزية (0-9)"
        } else {
            val idx = _activeBlockIndex.value
            if (idx in list.indices) {
                val b = list[idx]
                val newText = if (toArabic) ArabicAndMathSymbols.toArabicNumerals(b.text) else ArabicAndMathSymbols.toEnglishNumerals(b.text)
                list[idx] = b.copy(text = newText)
                _currentDoc.value = _currentDoc.value.copy(blocks = list)
                _statusMessage.value = if (toArabic) "تم تحويل أرقام الفقرة إلى أرقام عربية (٠-٩)" else "تم تحويل أرقام الفقرة إلى أرقام إنجليزية (0-9)"
            }
        }
    }

    fun saveDocument(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveDocument(
                id = _currentDocId.value,
                content = _currentDoc.value
            )
            _currentDocId.value = id
            _statusMessage.value = "تم حفظ المستند بنجاح!"
            onComplete()
        }
    }

    fun deleteDocument(id: Long) {
        viewModelScope.launch {
            repository.deleteDocument(id)
            _statusMessage.value = "تم حذف المستند."
        }
    }

    fun deleteCurrentDocument() {
        viewModelScope.launch {
            val id = _currentDocId.value
            if (id > 0L) {
                repository.deleteDocument(id)
            }
            _currentDocId.value = 0L
            _statusMessage.value = "تم حذف المستند بنجاح."
            navigateToHome()
        }
    }

    fun printCurrentDocument(context: Context) {
        saveDocument {
            DocumentPdfExporter.printDocument(context, _currentDoc.value)
        }
    }

    fun shareCurrentDocumentPdf(context: Context) {
        saveDocument {
            DocumentPdfExporter.sharePdf(context, _currentDoc.value)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.stopListening()
    }
}
