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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

import androidx.compose.ui.text.TextRange
import com.example.ui.theme.ExamFontOption
import com.example.util.ArabicAndMathSymbols
import com.example.util.DocxImporter

data class ExamCanvasUiState(
    val document: ExamDocument = ExamDocument(),
    val currentPageIndex: Int = 0,
    val selectedItemId: String? = null,
    val wordPageFocused: Boolean = false,
    val wordSelection: TextRange = TextRange.Zero,
    val preservedWordSelection: TextRange = TextRange.Zero,
    val wordTypingBold: Boolean = false,
    val wordTypingUnderline: Boolean = false,
    val wordTypingSuperscript: Boolean = false,
    val wordTypingSubscript: Boolean = false,
    val wordTypingFontSizeSp: Float? = null,
    val wordTypingFontFamilyName: String? = null,
    val wordFocusRequestToken: Int = 0,
    val pendingWordMathFocusOffset: Int? = null,
    val englishDigits: Boolean = false,
    val geminiKeyboardAssistEnabled: Boolean = true,
    val showBorderOnPdf: Boolean = true,
    val paperZoom: Float = 1.0f,
    val scrollToPageToken: Int = 0,
    val scrollToPageTarget: Int = 0,
    val tableDrawMode: Boolean = false,
    val tableDrawRows: Int = 3,
    val tableDrawCols: Int = 3,
    val marginDragMode: Boolean = false,
    val savedDocuments: List<ExamDocument> = emptyList(),
    val statusMessage: String? = null
) {
    val currentPage: ExamPage
        get() = document.pages.getOrElse(currentPageIndex) { document.pages.first() }

    val selectedItem: ExamItem?
        get() = currentPage.items.firstOrNull { it.id == selectedItemId }

    val effectiveWordSelection: TextRange
        get() = when {
            wordSelection.end > wordSelection.start -> wordSelection
            preservedWordSelection.end > preservedWordSelection.start -> preservedWordSelection
            else -> wordSelection
        }

    val activeFontSizeDisplaySp: Float
        get() = selectedItem?.sizeSp
            ?: run {
                val sel = effectiveWordSelection
                if (sel.end > sel.start) {
                    val s = minOf(sel.start, sel.end)
                    val e = maxOf(sel.start, sel.end)
                    currentPage.wordSpans.firstOrNull { it.end > s && it.start < e && it.fontSizeSp != null }?.fontSizeSp
                } else null
            }
            ?: wordTypingFontSizeSp
            ?: currentPage.wordFontSizeSp

    val activeFontFamilyNameDisplay: String
        get() = selectedItem?.fontFamilyName
            ?: run {
                val sel = effectiveWordSelection
                if (sel.end > sel.start) {
                    val s = minOf(sel.start, sel.end)
                    val e = maxOf(sel.start, sel.end)
                    currentPage.wordSpans.firstOrNull { it.end > s && it.start < e && it.fontFamilyName != null }?.fontFamilyName
                } else null
            }
            ?: wordTypingFontFamilyName
            ?: currentPage.fontFamilyName

    val isCurrentBoldActive: Boolean
        get() = when {
            selectedItem != null -> selectedItem?.bold == true
            effectiveWordSelection.end > effectiveWordSelection.start -> {
                val sel = effectiveWordSelection
                ExamRichTextFormat.hasStyleInRange(
                    currentPage.wordSpans,
                    minOf(sel.start, sel.end),
                    maxOf(sel.start, sel.end)
                ) { it.bold } || currentPage.wordBold
            }
            else -> wordTypingBold
        }

    val isCurrentUnderlineActive: Boolean
        get() = when {
            selectedItem != null -> selectedItem?.isUnderlined == true
            effectiveWordSelection.end > effectiveWordSelection.start -> {
                val sel = effectiveWordSelection
                ExamRichTextFormat.hasStyleInRange(
                    currentPage.wordSpans,
                    minOf(sel.start, sel.end),
                    maxOf(sel.start, sel.end)
                ) { it.underline } || currentPage.wordUnderline
            }
            else -> wordTypingUnderline
        }
}

class ExamCanvasViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ExamCanvasRepository(application)
    private val _uiState = MutableStateFlow(ExamCanvasUiState())
    val uiState: StateFlow<ExamCanvasUiState> = _uiState.asStateFlow()
    private var keyboardGeminiJob: Job? = null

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

    private fun updatePageAt(pageIndex: Int, transform: (ExamPage) -> ExamPage) {
        val state = _uiState.value
        val idx = pageIndex.coerceIn(state.document.pages.indices)
        val newPages = state.document.pages.toMutableList()
        newPages[idx] = transform(newPages[idx])
        persistActive(state.document.copy(pages = newPages))
    }

    fun selectItemOnPage(pageIndex: Int, id: String?) {
        _uiState.update { state ->
            val idx = pageIndex.coerceIn(state.document.pages.indices)
            state.copy(
                currentPageIndex = idx,
                selectedItemId = id,
                wordPageFocused = if (id != null) false else state.wordPageFocused
            )
        }
    }

    fun selectItem(id: String?) {
        selectItemOnPage(_uiState.value.currentPageIndex, id)
    }

    fun setWordPageFocusedOnPage(pageIndex: Int, focused: Boolean) {
        _uiState.update { state ->
            val idx = if (focused) pageIndex.coerceIn(state.document.pages.indices) else state.currentPageIndex
            state.copy(
                currentPageIndex = idx,
                wordPageFocused = focused,
                selectedItemId = if (focused) null else state.selectedItemId
            )
        }
    }

    fun setWordPageFocused(focused: Boolean) {
        setWordPageFocusedOnPage(_uiState.value.currentPageIndex, focused)
    }

    fun focusWordPageInput(pageIndex: Int = _uiState.value.currentPageIndex) {
        _uiState.update { state ->
            val idx = pageIndex.coerceIn(state.document.pages.indices)
            state.copy(
                currentPageIndex = idx,
                selectedItemId = null,
                wordPageFocused = true,
                wordFocusRequestToken = state.wordFocusRequestToken + 1
            )
        }
    }

    fun clearPendingWordMathFocus() {
        _uiState.update { it.copy(pendingWordMathFocusOffset = null) }
    }

    fun updateWordSelectionOnPage(pageIndex: Int, selection: TextRange) {
        val state = _uiState.value
        val idx = pageIndex.coerceIn(state.document.pages.indices)
        val maxLen = state.document.pages[idx].wordBody.length
        val safe = TextRange(
            selection.start.coerceIn(0, maxLen),
            selection.end.coerceIn(0, maxLen)
        )
        _uiState.update { st ->
            val nextPreserved = when {
                safe.end > safe.start -> safe
                // Keep preserved range when losing focus to a toolbar/dialog button
                st.currentPageIndex == idx && !st.wordPageFocused -> st.preservedWordSelection
                else -> TextRange.Zero
            }
            st.copy(
                currentPageIndex = idx,
                wordSelection = safe,
                preservedWordSelection = nextPreserved
            )
        }
    }

    fun updateWordSelection(selection: TextRange) {
        updateWordSelectionOnPage(_uiState.value.currentPageIndex, selection)
    }

    fun onWordBodyEditedOnPage(
        pageIndex: Int,
        newText: String,
        newSelection: TextRange,
        keyboardIsEnglish: Boolean? = null
    ) {
        val state = _uiState.value
        val idx = pageIndex.coerceIn(state.document.pages.indices)
        val page = state.document.pages[idx]
        val oldText = page.wordBody

        // Instantly normalize Google Keyboard (Gboard) spoken Arabic numbers, math & punctuation
        val norm = VoiceExamCommandParser.normalizeDirectKeyboardInput(
            oldText = oldText,
            newText = newText,
            newCursorPos = newSelection.start,
            englishDigits = state.englishDigits,
            keyboardIsEnglish = keyboardIsEnglish
        )
        val processedText = norm.text
        val processedCursor = if (norm.changed) {
            norm.cursorPos
        } else {
            newSelection.start.coerceIn(0, processedText.length)
        }
        val processedSelection = if (norm.changed || newSelection.collapsed) {
            TextRange(processedCursor)
        } else {
            TextRange(
                newSelection.start.coerceIn(0, processedText.length),
                newSelection.end.coerceIn(0, processedText.length)
            )
        }

        var updatedSpans = ExamRichTextFormat.adjustSpansForTextEdit(page.wordSpans, oldText, processedText)

        // Apply active typing format to newly typed/dictated characters
        val addedCount = processedText.length - oldText.length
        if (addedCount > 0) {
            var prefix = 0
            val minLen = minOf(oldText.length, processedText.length)
            while (prefix < minLen && oldText[prefix] == processedText[prefix]) {
                prefix++
            }
            val insStart = prefix
            val insEnd = (prefix + addedCount).coerceAtMost(processedText.length)
            if (insEnd > insStart && (
                    state.wordTypingBold ||
                        state.wordTypingUnderline ||
                        state.wordTypingSuperscript ||
                        state.wordTypingSubscript ||
                        state.wordTypingFontSizeSp != null ||
                        state.wordTypingFontFamilyName != null
                    )
            ) {
                updatedSpans = ExamRichTextFormat.applyStyleToRange(
                    spans = updatedSpans,
                    textLength = processedText.length,
                    rangeStart = insStart,
                    rangeEnd = insEnd,
                    setFontSizeSp = state.wordTypingFontSizeSp,
                    setFontFamilyName = state.wordTypingFontFamilyName,
                    setBold = if (state.wordTypingBold) true else null,
                    setUnderline = if (state.wordTypingUnderline) true else null,
                    setSuperscript = if (state.wordTypingSuperscript) true else null,
                    setSubscript = if (state.wordTypingSubscript) true else null
                )
            }
        }

        // Word-like behavior: if user erased the content of a secondary page so it's now empty,
        // automatically remove that page and move focus back to the end of the previous page.
        if (idx > 0 &&
            newText.length < oldText.length &&
            processedText.isEmpty() &&
            page.items.isEmpty() &&
            state.document.pages.size > 1
        ) {
            removeEmptySecondaryPageAndFocusPrev(idx)
            return
        }

        updatePageAt(idx) { it.copy(wordBody = processedText, wordSpans = updatedSpans) }
        _uiState.update {
            it.copy(
                currentPageIndex = idx,
                wordSelection = processedSelection,
                preservedWordSelection = if (processedSelection.end > processedSelection.start) {
                    processedSelection
                } else {
                    TextRange.Zero
                }
            )
        }

        // Background Gemini AI polish when Gboard voice dictation commits a multi-word phrase
        if (state.geminiKeyboardAssistEnabled && norm.shouldOfferGeminiPolish) {
            val phraseStart = norm.phraseStart.coerceIn(0, processedText.length)
            val phraseEnd = norm.phraseEnd.coerceIn(phraseStart, processedText.length)
            val chunkSnapshot = processedText.substring(phraseStart, phraseEnd)
            val targetPageId = page.id
            val englishDigits = state.englishDigits
            if (chunkSnapshot.length >= 6) {
                keyboardGeminiJob?.cancel()
                keyboardGeminiJob = viewModelScope.launch {
                    delay(900L)
                    val polished = try {
                        withContext(Dispatchers.IO) {
                            GeminiVoiceCommandService.polishKeyboardDictationChunk(chunkSnapshot, englishDigits)
                        }
                    } catch (_: Exception) {
                        null
                    } ?: return@launch

                    val latestState = _uiState.value
                    val livePageIdx = latestState.document.pages.indexOfFirst { it.id == targetPageId }
                    if (livePageIdx < 0) return@launch
                    val livePage = latestState.document.pages[livePageIdx]
                    val liveBody = livePage.wordBody
                    val endIdx = phraseStart + chunkSnapshot.length
                    if (endIdx > liveBody.length) return@launch
                    if (liveBody.substring(phraseStart, endIdx) != chunkSnapshot) return@launch

                    val refinedBody = liveBody.substring(0, phraseStart) + polished + liveBody.substring(endIdx)
                    val adjustedSpans = ExamRichTextFormat.adjustSpansForTextEdit(livePage.wordSpans, liveBody, refinedBody)
                    val delta = polished.length - chunkSnapshot.length
                    val currSel = latestState.wordSelection
                    val nextSel = if (currSel.start >= endIdx) {
                        TextRange((currSel.start + delta).coerceIn(0, refinedBody.length))
                    } else if (currSel.start >= phraseStart) {
                        TextRange((phraseStart + polished.length).coerceIn(0, refinedBody.length))
                    } else {
                        currSel
                    }
                    updatePageAt(livePageIdx) { it.copy(wordBody = refinedBody, wordSpans = adjustedSpans) }
                    _uiState.update { st ->
                        if (st.currentPageIndex == livePageIdx) st.copy(wordSelection = nextSel) else st
                    }
                }
            }
        }
    }

    fun onWordBodyEdited(newText: String, newSelection: TextRange) {
        onWordBodyEditedOnPage(_uiState.value.currentPageIndex, newText, newSelection)
    }

    fun handlePageWordOverflow(
        pageIndex: Int,
        keepText: String,
        overflowText: String,
        cursorInOverflow: Int
    ) {
        val state = _uiState.value
        if (pageIndex !in state.document.pages.indices) return
        val page = state.document.pages[pageIndex]
        val fullText = page.wordBody
        if (keepText.isEmpty() || keepText.length >= fullText.length) return

        keyboardGeminiJob?.cancel()

        // Partition spans between the kept portion and the overflowed portion
        val overflowStartInFull = fullText.indexOf(overflowText, startIndex = keepText.length)
            .let { if (it >= 0) it else keepText.length }

        val keepSpans = ExamRichTextFormat.normalizeSpans(
            page.wordSpans.mapNotNull { sp ->
                val s = sp.start.coerceIn(0, keepText.length)
                val e = sp.end.coerceIn(0, keepText.length)
                if (e > s) sp.copy(start = s, end = e) else null
            }
        )
        val overflowSpansRaw = ExamRichTextFormat.normalizeSpans(
            page.wordSpans.mapNotNull { sp ->
                val s = (sp.start - overflowStartInFull).coerceIn(0, overflowText.length)
                val e = (sp.end - overflowStartInFull).coerceIn(0, overflowText.length)
                if (e > s) sp.copy(start = s, end = e) else null
            }
        )

        val newPages = state.document.pages.toMutableList()
        newPages[pageIndex] = page.copy(wordBody = keepText, wordSpans = keepSpans)

        val nextIdx = pageIndex + 1
        val isCreatingNewPageBelow = nextIdx >= newPages.size
        val nextCursorTarget: Int
        if (!isCreatingNewPageBelow) {
            val existingNext = newPages[nextIdx]
            val mergedNextBody = when {
                existingNext.wordBody.isBlank() -> overflowText
                overflowText.isEmpty() -> existingNext.wordBody
                else -> "$overflowText\n${existingNext.wordBody}"
            }
            val existingShift = if (existingNext.wordBody.isBlank() || overflowText.isEmpty()) 0 else overflowText.length + 1
            val shiftedExistingSpans = existingNext.wordSpans.map { sp ->
                sp.copy(
                    start = (sp.start + existingShift).coerceIn(0, mergedNextBody.length),
                    end = (sp.end + existingShift).coerceIn(0, mergedNextBody.length)
                )
            }
            newPages[nextIdx] = existingNext.copy(
                wordBody = mergedNextBody,
                wordSpans = ExamRichTextFormat.normalizeSpans(overflowSpansRaw + shiftedExistingSpans)
            )
            nextCursorTarget = if (cursorInOverflow >= 0) {
                cursorInOverflow.coerceIn(0, mergedNextBody.length)
            } else {
                0
            }
        } else {
            val newPageBelow = ExamPage(
                items = emptyList(),
                wordBody = overflowText,
                wordSpans = overflowSpansRaw,
                wordFontSizeSp = page.wordFontSizeSp,
                wordBold = page.wordBold,
                wordUnderline = page.wordUnderline,
                wordLineSpacing = page.wordLineSpacing,
                wordLetterSpacingSp = page.wordLetterSpacingSp,
                fontFamilyName = page.fontFamilyName,
                topMarginPt = if (state.document.headerFooter.repeatHeaderOnAllPages) page.topMarginPt else null,
                bottomMarginPt = page.bottomMarginPt,
                sideMarginPt = page.sideMarginPt
            )
            newPages.add(newPageBelow)
            nextCursorTarget = if (cursorInOverflow >= 0) {
                cursorInOverflow.coerceIn(0, overflowText.length)
            } else {
                overflowText.length
            }
        }

        persistActive(state.document.copy(pages = newPages))
        if (cursorInOverflow >= 0 || isCreatingNewPageBelow) {
            _uiState.update { st ->
                st.copy(
                    currentPageIndex = nextIdx,
                    selectedItemId = null,
                    wordPageFocused = true,
                    wordSelection = TextRange(nextCursorTarget),
                    wordFocusRequestToken = st.wordFocusRequestToken + 1,
                    scrollToPageTarget = nextIdx,
                    scrollToPageToken = st.scrollToPageToken + 1,
                    statusMessage = if (isCreatingNewPageBelow) {
                        "تم فتح الصفحة (${nextIdx + 1}) أسفل الصفحة تلقائياً لإكمال الكتابة"
                    } else {
                        st.statusMessage
                    }
                )
            }
        }
    }

    fun removeEmptySecondaryPageAndFocusPrev(pageIndex: Int) {
        val state = _uiState.value
        val pages = state.document.pages
        if (pageIndex <= 0 || pageIndex !in pages.indices || pages.size <= 1) return
        val targetPage = pages[pageIndex]
        if (targetPage.wordBody.isNotEmpty() || targetPage.items.isNotEmpty()) return

        keyboardGeminiJob?.cancel()
        val newPages = pages.toMutableList().apply { removeAt(pageIndex) }
        val prevIdx = (pageIndex - 1).coerceIn(0, newPages.lastIndex)
        val prevEndCursor = newPages[prevIdx].wordBody.length

        persistActive(state.document.copy(pages = newPages))
        _uiState.update { st ->
            st.copy(
                currentPageIndex = prevIdx,
                selectedItemId = null,
                wordPageFocused = true,
                wordSelection = TextRange(prevEndCursor),
                preservedWordSelection = TextRange.Zero,
                wordFocusRequestToken = st.wordFocusRequestToken + 1,
                scrollToPageTarget = prevIdx,
                scrollToPageToken = st.scrollToPageToken + 1
            )
        }
    }

    /**
     * Pulls fitting lines UP from pageIndex + 1 onto pageIndex while keeping spans and cursor synced.
     * Removes pageIndex + 1 cleanly if it becomes empty with no floating items.
     */
    fun handlePullFromNextPage(
        pageIndex: Int,
        pulledRawLenFromNext: Int,
        newCurrentText: String,
        remainingNextText: String
    ) {
        val state = _uiState.value
        val pages = state.document.pages
        val nextIdx = pageIndex + 1
        if (pageIndex !in pages.indices || nextIdx !in pages.indices) return
        val currPage = pages[pageIndex]
        val nextPage = pages[nextIdx]
        if (newCurrentText == currPage.wordBody && remainingNextText == nextPage.wordBody) return

        val currTrimmedLen = currPage.wordBody.trimEnd('\n').length
        val sepLen = if (currTrimmedLen == 0) 0 else 1
        val pulledOffsetInCurr = currTrimmedLen + sepLen
        val safePulledLen = pulledRawLenFromNext.coerceIn(0, nextPage.wordBody.length)

        val keptCurrSpans = currPage.wordSpans.mapNotNull { sp ->
            val s = sp.start.coerceIn(0, newCurrentText.length)
            val e = sp.end.coerceIn(0, newCurrentText.length)
            if (e > s) sp.copy(start = s, end = e) else null
        }
        val movedFromNextSpans = nextPage.wordSpans.mapNotNull { sp ->
            if (sp.start >= safePulledLen) return@mapNotNull null
            val s = (sp.start + pulledOffsetInCurr).coerceIn(0, newCurrentText.length)
            val e = (sp.end.coerceAtMost(safePulledLen) + pulledOffsetInCurr).coerceIn(0, newCurrentText.length)
            if (e > s) sp.copy(start = s, end = e) else null
        }
        val remainingNextSpans = nextPage.wordSpans.mapNotNull { sp ->
            if (sp.end <= safePulledLen) return@mapNotNull null
            val s = (sp.start - safePulledLen).coerceIn(0, remainingNextText.length)
            val e = (sp.end - safePulledLen).coerceIn(0, remainingNextText.length)
            if (e > s) sp.copy(start = s, end = e) else null
        }

        val newPages = pages.toMutableList()
        newPages[pageIndex] = currPage.copy(
            wordBody = newCurrentText,
            wordSpans = ExamRichTextFormat.normalizeSpans(keptCurrSpans + movedFromNextSpans)
        )

        val removedNextPage = remainingNextText.isEmpty() && nextPage.items.isEmpty() && newPages.size > 1
        if (removedNextPage) {
            newPages.removeAt(nextIdx)
        } else {
            newPages[nextIdx] = nextPage.copy(
                wordBody = remainingNextText,
                wordSpans = ExamRichTextFormat.normalizeSpans(remainingNextSpans)
            )
        }

        persistActive(state.document.copy(pages = newPages))
        if (removedNextPage && state.currentPageIndex >= nextIdx) {
            val newIdx = (state.currentPageIndex - 1).coerceIn(0, newPages.lastIndex)
            _uiState.update { st ->
                st.copy(
                    currentPageIndex = newIdx,
                    wordSelection = TextRange(newPages[newIdx].wordBody.length.coerceAtLeast(0))
                )
            }
        }
    }

    /**
     * Triggered when pressing Backspace at offset 0 of a secondary page: joins its text
     * back onto the end of the previous page (Word-like continuous pages).
     */
    fun mergePageWithPrevAtStart(pageIndex: Int) {
        val state = _uiState.value
        val pages = state.document.pages
        if (pageIndex <= 0 || pageIndex !in pages.indices) return
        val prevIdx = pageIndex - 1
        val prevPage = pages[prevIdx]
        val currPage = pages[pageIndex]

        val prevTrimmed = prevPage.wordBody.trimEnd('\n')
        val joinedCursor = prevTrimmed.length
        val joinedBody = when {
            prevTrimmed.isEmpty() -> currPage.wordBody
            currPage.wordBody.isEmpty() -> prevTrimmed
            else -> "$prevTrimmed ${currPage.wordBody}"
        }
        val currShift = when {
            prevTrimmed.isEmpty() -> 0
            currPage.wordBody.isEmpty() -> 0
            else -> prevTrimmed.length + 1
        }
        val shiftedSpans = currPage.wordSpans.mapNotNull { sp ->
            val s = (sp.start + currShift).coerceIn(0, joinedBody.length)
            val e = (sp.end + currShift).coerceIn(0, joinedBody.length)
            if (e > s) sp.copy(start = s, end = e) else null
        }
        val newPages = pages.toMutableList()
        newPages[prevIdx] = prevPage.copy(
            wordBody = joinedBody,
            wordSpans = ExamRichTextFormat.normalizeSpans(prevPage.wordSpans + shiftedSpans)
        )
        if (currPage.items.isEmpty()) {
            newPages.removeAt(pageIndex)
        } else {
            newPages[pageIndex] = currPage.copy(wordBody = "", wordSpans = emptyList())
        }

        persistActive(state.document.copy(pages = newPages))
        _uiState.update { st ->
            st.copy(
                currentPageIndex = prevIdx,
                selectedItemId = null,
                wordPageFocused = true,
                wordSelection = TextRange(joinedCursor.coerceIn(0, joinedBody.length)),
                wordFocusRequestToken = st.wordFocusRequestToken + 1,
                scrollToPageTarget = prevIdx,
                scrollToPageToken = st.scrollToPageToken + 1
            )
        }
    }

    fun toggleGeminiKeyboardAssist() {
        _uiState.update { st ->
            val next = !st.geminiKeyboardAssistEnabled
            st.copy(
                geminiKeyboardAssistEnabled = next,
                statusMessage = if (next) {
                    "تم تفعيل التحسين الذكي للإدخال الصوتي"
                } else {
                    "تم إيقاف التحسين الذكي التلقائي (يعمل التحويل الفوري دون إنترنت)"
                }
            )
        }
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

    fun selectPage(index: Int, requestScroll: Boolean = false) {
        _uiState.update { state ->
            val clamped = index.coerceIn(state.document.pages.indices)
            state.copy(
                currentPageIndex = clamped,
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                preservedWordSelection = TextRange.Zero,
                scrollToPageTarget = if (requestScroll) clamped else state.scrollToPageTarget,
                scrollToPageToken = if (requestScroll) state.scrollToPageToken + 1 else state.scrollToPageToken
            )
        }
    }

    fun addPage() {
        val state = _uiState.value
        val newPage = ExamPage(
            items = emptyList(),
            wordFontSizeSp = state.currentPage.wordFontSizeSp,
            wordBold = state.currentPage.wordBold,
            wordUnderline = state.currentPage.wordUnderline,
            wordLineSpacing = state.currentPage.wordLineSpacing,
            wordLetterSpacingSp = state.currentPage.wordLetterSpacingSp,
            fontFamilyName = state.currentPage.fontFamilyName,
            topMarginPt = if (state.document.headerFooter.repeatHeaderOnAllPages) state.currentPage.topMarginPt else null,
            bottomMarginPt = state.currentPage.bottomMarginPt,
            sideMarginPt = state.currentPage.sideMarginPt
        )
        val updatedPages = state.document.pages + newPage
        val newIndex = updatedPages.lastIndex
        persistActive(state.document.copy(pages = updatedPages))
        _uiState.update {
            it.copy(
                currentPageIndex = newIndex,
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                scrollToPageTarget = newIndex,
                scrollToPageToken = it.scrollToPageToken + 1,
                statusMessage = "تمت إضافة صفحة (${newIndex + 1}) أسفل السابقة وترحيل التذييل إليها"
            )
        }
    }

    fun updateHeaderFooter(hf: ExamHeaderFooter) {
        persistActive(_uiState.value.document.copy(headerFooter = hf))
        _uiState.update { it.copy(statusMessage = "تم حفظ الهامشة والإطار والتوقيع") }
    }

    fun updateHeaderRibbonTransform(
        widthScale: Float,
        heightScale: Float,
        offsetXPt: Float,
        offsetYPt: Float
    ) {
        val doc = _uiState.value.document
        val nextHf = doc.headerFooter.copy(
            headerRibbonWidthScale = widthScale.coerceIn(0.55f, 1.85f),
            headerRibbonHeightScale = heightScale.coerceIn(0.60f, 1.75f),
            headerRibbonOffsetXPt = offsetXPt.coerceIn(-160f, 160f),
            headerRibbonOffsetYPt = offsetYPt.coerceIn(-28f, 48f)
        )
        persistActive(doc.copy(headerFooter = nextHf))
    }

    fun toggleMarginDragMode() {
        setMarginDragMode(!_uiState.value.marginDragMode)
    }

    fun setMarginDragMode(enabled: Boolean) {
        _uiState.update { st ->
            st.copy(
                marginDragMode = enabled,
                tableDrawMode = if (enabled) false else st.tableDrawMode,
                wordPageFocused = if (enabled) false else st.wordPageFocused,
                selectedItemId = if (enabled) null else st.selectedItemId,
                statusMessage = if (enabled) {
                    "اسحب خطوط الهوامش أو نصوص الترويسة والتذييل أو الخط السفلي لتغيير أماكنها"
                } else {
                    "تم حفظ مواقع الهوامش والنصوص"
                }
            )
        }
    }

    fun toggleFooterDivider() {
        val doc = _uiState.value.document
        val next = !doc.headerFooter.showFooterDivider
        persistActive(doc.copy(headerFooter = doc.headerFooter.copy(showFooterDivider = next)))
        _uiState.update {
            it.copy(
                statusMessage = if (next) "تم إظهار الخط في الهامش السفلي" else "تم حذف الخط من الهامش السفلي"
            )
        }
    }

    fun resetAllHeaderFooterPositions() {
        val doc = _uiState.value.document
        val resetHf = doc.headerFooter.copy(
            basmalahOffsetXPt = 0f,
            basmalahOffsetYPt = 0f,
            headerRightOffsetXPt = 0f,
            headerRightOffsetYPt = 0f,
            headerLeftOffsetXPt = 0f,
            headerLeftOffsetYPt = 0f,
            headerRibbonOffsetXPt = 0f,
            headerRibbonOffsetYPt = 0f,
            headerRibbonWidthScale = 1f,
            headerRibbonHeightScale = 1f,
            footerMemberOffsetXPt = 0f,
            footerMemberOffsetYPt = 0f,
            footerSubjectOffsetXPt = 0f,
            footerSubjectOffsetYPt = 0f,
            footerDividerOffsetYPt = 0f
        )
        persistActive(doc.copy(headerFooter = resetHf))
        _uiState.update { it.copy(statusMessage = "تمت إعادة جميع نصوص الهوامش والخط السفلي لمواقعها الأصلية") }
    }

    fun setFontFamily(
        fontOption: ExamFontOption,
        applyToAllPages: Boolean = false,
        applyToHeaderFooter: Boolean = false
    ) {
        val state = _uiState.value
        val doc = state.document
        val currIdx = state.currentPageIndex.coerceIn(doc.pages.indices)
        val page = doc.pages[currIdx]
        val selItem = state.selectedItem
        val sel = state.effectiveWordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)

        // Optionally update header/footer independently if requested
        val updatedHf = if (applyToHeaderFooter) {
            doc.headerFooter.copy(fontFamilyName = fontOption.name)
        } else {
            doc.headerFooter
        }

        // Case 1: Floating TEXT / TABLE item selected (unless user explicitly asked for All Pages)
        if (!applyToAllPages && selItem != null && (selItem.type == ExamItemType.TEXT || selItem.type == ExamItemType.TABLE)) {
            val updatedItems = page.items.map {
                if (it.id == selItem.id) it.copy(fontFamilyName = fontOption.name) else it
            }
            val updatedPages = doc.pages.toMutableList().apply {
                this[currIdx] = page.copy(items = updatedItems)
            }
            persistActive(doc.copy(headerFooter = updatedHf, pages = updatedPages))
            _uiState.update { it.copy(statusMessage = "تم تغيير خط العنصر المحدد إلى ${fontOption.labelAr}") }
            return
        }

        // Case 2: Text range selected inside Word body (Word behavior: apply ONLY to selected part!)
        if (!applyToAllPages && e > s) {
            val nextSpans = ExamRichTextFormat.applyStyleToRange(
                spans = page.wordSpans,
                textLength = page.wordBody.length,
                rangeStart = s,
                rangeEnd = e,
                setFontFamilyName = fontOption.name
            )
            val updatedPages = doc.pages.toMutableList().apply {
                this[currIdx] = page.copy(wordSpans = nextSpans)
            }
            persistActive(doc.copy(headerFooter = updatedHf, pages = updatedPages))
            _uiState.update {
                it.copy(
                    wordTypingFontFamilyName = fontOption.name,
                    statusMessage = "تم تغيير خط الجزء المحدد فقط إلى ${fontOption.labelAr}"
                )
            }
            return
        }

        // Case 3: No selection, page already has text, user didn't check "All Pages" -> apply to NEW typing ONLY (like Word!)
        if (!applyToAllPages && page.wordBody.isNotBlank()) {
            if (applyToHeaderFooter) {
                persistActive(doc.copy(headerFooter = updatedHf))
            }
            _uiState.update {
                it.copy(
                    wordTypingFontFamilyName = fontOption.name,
                    statusMessage = "خط الكتابة الجديدة: ${fontOption.labelAr} — لتغيير نص موجود حدده أولاً"
                )
            }
            return
        }

        // Case 4: Empty page OR explicit "Apply to all pages" -> set page/document base font
        val updatedPages = doc.pages.mapIndexed { idx, p ->
            if (applyToAllPages || idx == currIdx) {
                val clearedSpans = if (applyToAllPages) {
                    ExamRichTextFormat.normalizeSpans(p.wordSpans.map { it.copy(fontFamilyName = null) })
                } else {
                    p.wordSpans
                }
                p.copy(fontFamilyName = fontOption.name, wordSpans = clearedSpans)
            } else {
                p
            }
        }
        persistActive(doc.copy(headerFooter = updatedHf, pages = updatedPages))
        val scopeMsg = when {
            applyToAllPages && applyToHeaderFooter -> "على جميع الصفحات والهوامش"
            applyToAllPages -> "على جميع الصفحات"
            applyToHeaderFooter -> "على الصفحة والهوامش"
            else -> "للصفحة الحالية"
        }
        _uiState.update {
            it.copy(
                wordTypingFontFamilyName = null,
                statusMessage = "تم اختيار خط ${fontOption.labelAr} $scopeMsg"
            )
        }
    }

    fun updatePageMargins(
        pageIndex: Int,
        topMarginPt: Float?,
        bottomMarginPt: Float?,
        sideMarginPt: Float?,
        applyToAllPages: Boolean,
        showHeader: Boolean,
        showFooter: Boolean,
        showFooterDivider: Boolean = _uiState.value.document.headerFooter.showFooterDivider
    ) {
        val doc = _uiState.value.document
        val normTop = topMarginPt?.coerceIn(ExamPageMargins.MIN_TOP_PT, ExamPageMargins.MAX_TOP_PT)
        val normBottom = bottomMarginPt?.coerceIn(ExamPageMargins.MIN_BOTTOM_PT, ExamPageMargins.MAX_BOTTOM_PT)
        val normSide = sideMarginPt?.coerceIn(ExamPageMargins.MIN_SIDE_PT, ExamPageMargins.MAX_SIDE_PT)
        val updatedPages = doc.pages.mapIndexed { idx, p ->
            if (applyToAllPages || idx == pageIndex) {
                p.copy(
                    topMarginPt = normTop,
                    bottomMarginPt = normBottom,
                    sideMarginPt = normSide
                )
            } else {
                p
            }
        }
        val updatedDoc = doc.copy(
            headerFooter = doc.headerFooter.copy(
                showHeader = showHeader,
                showFooter = showFooter,
                showFooterDivider = showFooterDivider
            ),
            pages = updatedPages
        )
        persistActive(updatedDoc)
        val msg = if (applyToAllPages) {
            "تم تطبيق الهوامش على جميع الصفحات"
        } else {
            "تم تحديث هوامش الصفحة ${pageIndex + 1}"
        }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun setPageBorderStyle(style: PageBorderStyle) {
        val curr = _uiState.value.document.headerFooter
        persistActive(_uiState.value.document.copy(headerFooter = curr.copy(borderStyle = style)))
        _uiState.update { it.copy(statusMessage = "تم تطبيق إطار الصفحة: ${style.labelAr}") }
    }

    fun updateWatermark(watermark: WatermarkConfig) {
        persistActive(_uiState.value.document.copy(watermark = watermark))
        _uiState.update {
            it.copy(
                statusMessage = when (watermark.mode) {
                    WatermarkMode.NONE -> "تمت إزالة العلامة المائية"
                    WatermarkMode.TEXT -> "تم تطبيق العلامة المائية النصية على كل الصفحات"
                    WatermarkMode.IMAGE -> "تم تطبيق العلامة المائية الصورية على كل الصفحات"
                }
            )
        }
    }

    fun stageWatermarkImage(uri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                repository.copyImageToInternalStorage(uri)
            }
            if (saved != null) {
                onReady(saved.first)
            } else {
                _uiState.update { it.copy(statusMessage = "تعذّر تحميل صورة العلامة المائية") }
            }
        }
    }

    fun addOrUpdateTable(
        existingId: String?,
        rows: Int,
        cols: Int,
        cells: List<List<String>>,
        headerRow: Boolean,
        widthFraction: Float,
        fontSizeSp: Float,
        borderPt: Float,
        colWeights: List<Float> = emptyList(),
        rowHeightsPt: List<Float> = emptyList()
    ) {
        val safeRows = rows.coerceIn(1, 12)
        val safeCols = cols.coerceIn(1, 8)
        val normalizedCells = List(safeRows) { r ->
            List(safeCols) { c -> cells.getOrNull(r)?.getOrNull(c).orEmpty() }
        }
        val normalizedWeights = ExamTableMetrics.normalizedColWeights(safeCols, colWeights)
        val normalizedRowHeights = ExamTableMetrics.resolvedRowMinHeightsPt(safeRows, rowHeightsPt)
        val safeW = widthFraction.coerceIn(0.25f, 0.94f)
        val safeSz = fontSizeSp.coerceIn(6f, 36f)
        val safeBorder = borderPt.coerceIn(0.4f, 4.0f)

        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(
                            tableRows = safeRows,
                            tableCols = safeCols,
                            tableCells = normalizedCells,
                            tableColWeights = normalizedWeights,
                            tableRowHeightsPt = normalizedRowHeights,
                            tableHeaderRow = headerRow,
                            tableWidthFraction = safeW,
                            sizeSp = safeSz,
                            tableBorderPt = safeBorder
                        )
                    } else it
                }
            }
            _uiState.update { it.copy(statusMessage = "تم تحديث الجدول") }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.TABLE,
                tableRows = safeRows,
                tableCols = safeCols,
                tableCells = normalizedCells,
                tableColWeights = normalizedWeights,
                tableRowHeightsPt = normalizedRowHeights,
                tableHeaderRow = headerRow,
                tableWidthFraction = safeW,
                sizeSp = safeSz,
                tableBorderPt = safeBorder,
                x = ((1f - safeW) / 2f).coerceIn(0.03f, 0.30f),
                y = (0.28f + (items.size % 4) * 0.08f).coerceAtMost(0.70f),
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update {
                it.copy(
                    selectedItemId = newItem.id,
                    wordPageFocused = false,
                    statusMessage = "تم إدراج جدول ($safeRows × $safeCols)"
                )
            }
        }
    }

    fun setTableDrawMode(enabled: Boolean, rows: Int? = null, cols: Int? = null) {
        _uiState.update { st ->
            st.copy(
                tableDrawMode = enabled,
                tableDrawRows = (rows ?: st.tableDrawRows).coerceIn(1, 12),
                tableDrawCols = (cols ?: st.tableDrawCols).coerceIn(1, 8),
                wordPageFocused = if (enabled) false else st.wordPageFocused,
                selectedItemId = if (enabled) null else st.selectedItemId,
                statusMessage = if (enabled) {
                    "وضع رسم الجدول: اسحب بإصبعك على الورقة لتحديد حجم الجدول ومكانه"
                } else {
                    st.statusMessage
                }
            )
        }
    }

    fun setTableDrawDimensions(rows: Int, cols: Int) {
        _uiState.update { st ->
            st.copy(
                tableDrawRows = rows.coerceIn(1, 12),
                tableDrawCols = cols.coerceIn(1, 8)
            )
        }
    }

    fun commitDrawnTable(
        pageIndex: Int,
        leftFrac: Float,
        topFrac: Float,
        widthFrac: Float,
        heightFrac: Float
    ) {
        val state = _uiState.value
        val idx = pageIndex.coerceIn(0, state.document.pages.lastIndex.coerceAtLeast(0))
        val safeRows = state.tableDrawRows.coerceIn(1, 12)
        val safeCols = state.tableDrawCols.coerceIn(1, 8)
        val safeW = widthFrac.coerceIn(0.25f, 0.94f)
        val safeH = heightFrac.coerceIn(0.06f, 0.72f)
        val safeX = leftFrac.coerceIn(0.02f, (0.98f - safeW).coerceAtLeast(0.02f))
        val safeY = topFrac.coerceIn(0.04f, (0.96f - safeH).coerceAtLeast(0.04f))
        val totalHeightPt = safeH * OfficialHeaderMetrics.A4_H
        val eachRowHeightPt = (totalHeightPt / safeRows).coerceIn(
            ExamTableMetrics.MIN_ROW_HEIGHT_PT,
            ExamTableMetrics.MAX_ROW_HEIGHT_PT
        )
        val rowHeights = List(safeRows) { eachRowHeightPt }
        val colWeights = ExamTableMetrics.normalizedColWeights(safeCols, emptyList())
        val emptyCells = List(safeRows) { List(safeCols) { "" } }
        val targetItems = state.document.pages[idx].items
        val newItem = ExamItem(
            type = ExamItemType.TABLE,
            tableRows = safeRows,
            tableCols = safeCols,
            tableCells = emptyCells,
            tableColWeights = colWeights,
            tableRowHeightsPt = rowHeights,
            tableHeaderRow = true,
            tableWidthFraction = safeW,
            sizeSp = 12f,
            tableBorderPt = 1.0f,
            x = safeX,
            y = safeY,
            zIndex = nextMaxZ(targetItems)
        )
        updatePageAt(idx) { it.copy(items = it.items + newItem) }
        _uiState.update {
            it.copy(
                currentPageIndex = idx,
                selectedItemId = newItem.id,
                tableDrawMode = false,
                wordPageFocused = false,
                statusMessage = "تم رسم جدول ($safeRows × $safeCols) — اسحب الفواصل لتعديل عرض الأعمدة وارتفاع الصفوف"
            )
        }
    }

    fun resizeTableColumnDivider(pageIndex: Int, itemId: String, colIndex: Int, deltaWeightFrac: Float) {
        if (deltaWeightFrac == 0f) return
        val state = _uiState.value
        val idx = pageIndex.coerceIn(0, state.document.pages.lastIndex.coerceAtLeast(0))
        updatePageAt(idx) { page ->
            page.copy(
                items = page.items.map { item ->
                    if (item.id != itemId || item.type != ExamItemType.TABLE) return@map item
                    val cols = item.tableCols.coerceIn(1, 8)
                    if (colIndex !in 0 until cols - 1) return@map item
                    val weights = ExamTableMetrics.normalizedColWeights(item).toMutableList()
                    val pairSum = weights[colIndex] + weights[colIndex + 1]
                    val minW = ExamTableMetrics.MIN_COL_WEIGHT.coerceAtMost(pairSum * 0.4f)
                    val newLeft = (weights[colIndex] + deltaWeightFrac).coerceIn(minW, pairSum - minW)
                    weights[colIndex] = newLeft
                    weights[colIndex + 1] = (pairSum - newLeft).coerceAtLeast(minW)
                    item.copy(tableColWeights = ExamTableMetrics.normalizedColWeights(cols, weights))
                }
            )
        }
    }

    fun resizeTableRowHeight(pageIndex: Int, itemId: String, rowIndex: Int, deltaHeightPt: Float) {
        if (deltaHeightPt == 0f) return
        val state = _uiState.value
        val idx = pageIndex.coerceIn(0, state.document.pages.lastIndex.coerceAtLeast(0))
        updatePageAt(idx) { page ->
            page.copy(
                items = page.items.map { item ->
                    if (item.id != itemId || item.type != ExamItemType.TABLE) return@map item
                    val rows = item.tableRows.coerceIn(1, 12)
                    if (rowIndex !in 0 until rows) return@map item
                    val heights = ExamTableMetrics.resolvedRowMinHeightsPt(item).toMutableList()
                    val base = if (heights[rowIndex] >= ExamTableMetrics.MIN_ROW_HEIGHT_PT) {
                        heights[rowIndex]
                    } else {
                        26f
                    }
                    heights[rowIndex] = (base + deltaHeightPt).coerceIn(
                        ExamTableMetrics.MIN_ROW_HEIGHT_PT,
                        ExamTableMetrics.MAX_ROW_HEIGHT_PT
                    )
                    item.copy(tableRowHeightsPt = heights)
                }
            )
        }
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
        val state = _uiState.value
        val pageIdx = state.currentPageIndex.coerceIn(state.document.pages.indices)
        val restoredHf = if (state.document.headerFooter.isEnglishTemplate) {
            ExamHeaderFooter.englishDefault()
        } else {
            ExamHeaderFooter()
        }
        val newPages = state.document.pages.toMutableList()
        newPages[pageIdx] = ExamPage(
            items = ExamCanvasDefaults.defaultStarterItems(),
            wordBody = "",
            topMarginPt = null,
            bottomMarginPt = null,
            sideMarginPt = null
        )
        persistActive(
            state.document.copy(
                headerFooter = restoredHf,
                pages = newPages
            )
        )
        _uiState.update {
            it.copy(
                selectedItemId = null,
                wordSelection = TextRange.Zero,
                preservedWordSelection = TextRange.Zero,
                statusMessage = "تمت إعادة تعيين الصفحة واستعادة الهوامش الافتراضية"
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

    fun addOrUpdateFraction(
        existingId: String?,
        numerator: String,
        denominator: String,
        gapPt: Float = -1.5f
    ) {
        val num = numerator.trim()
        val den = denominator.trim()
        val safeGap = gapPt.coerceIn(-6f, 14f)
        if (existingId != null) {
            updateCurrentPageItems { items ->
                items.map {
                    if (it.id == existingId) {
                        it.copy(numerator = num, denominator = den, fractionGapPt = safeGap)
                    } else it
                }
            }
            _uiState.update { it.copy(statusMessage = "تم تحديث الكسر") }
        } else {
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.FRACTION,
                numerator = num,
                denominator = den,
                fractionGapPt = safeGap,
                x = 0.42f,
                y = (0.34f + (items.size % 5) * 0.08f).coerceAtMost(0.76f),
                sizeSp = 22f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update {
                it.copy(
                    selectedItemId = newItem.id,
                    wordPageFocused = false,
                    statusMessage = "تم إدراج كسر حر — اسحبه لأي مكان أو اضغط مرتين للتعديل"
                )
            }
        }
    }

    fun adjustWordFractionGap(deltaPt: Float) {
        updateCurrentPage { page ->
            page.copy(wordFractionGapPt = (page.wordFractionGapPt + deltaPt).coerceIn(-6f, 14f))
        }
        val current = _uiState.value.currentPage.wordFractionGapPt
        _uiState.update { it.copy(statusMessage = "المسافة بين البسط والمقام: ${"%.1f".format(current)}") }
    }

    fun convertInlineFractionToFloating(
        updatedWordBody: String,
        numerator: String,
        denominator: String
    ) {
        val page = _uiState.value.currentPage
        val items = page.items
        val newItem = ExamItem(
            type = ExamItemType.FRACTION,
            numerator = numerator.trim(),
            denominator = denominator.trim(),
            fractionGapPt = page.wordFractionGapPt.coerceIn(-6f, 14f),
            x = 0.42f,
            y = (0.36f + (items.size % 5) * 0.07f).coerceAtMost(0.76f),
            sizeSp = page.wordFontSizeSp.coerceIn(14f, 48f),
            zIndex = nextMaxZ(items)
        )
        val adjustedSpans = ExamRichTextFormat.adjustSpansForTextEdit(page.wordSpans, page.wordBody, updatedWordBody)
        updateCurrentPage {
            it.copy(
                wordBody = updatedWordBody,
                wordSpans = adjustedSpans,
                items = it.items + newItem
            )
        }
        _uiState.update {
            it.copy(
                selectedItemId = newItem.id,
                wordPageFocused = false,
                wordSelection = TextRange.Zero,
                preservedWordSelection = TextRange.Zero,
                statusMessage = "تم تحويل الكسر إلى عنصر حر — اسحبه الآن لأي مكان في الصفحة"
            )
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

    fun addImageFromBytes(bytes: ByteArray, extension: String, title: String = "صورة من الإنترنت") {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                repository.saveImageBytes(bytes, extension)
            }
            if (saved == null) {
                _uiState.update { it.copy(statusMessage = "تعذّر حفظ الصورة المحمّلة، حاول مرة أخرى") }
                return@launch
            }
            val (path, aspect) = saved
            val items = _uiState.value.currentPage.items
            val newItem = ExamItem(
                type = ExamItemType.IMAGE,
                imagePath = path,
                imageWidthFraction = 0.34f,
                imageAspectRatio = aspect,
                x = 0.28f,
                y = 0.42f,
                zIndex = nextMaxZ(items)
            )
            updateCurrentPageItems { it + newItem }
            _uiState.update {
                it.copy(
                    selectedItemId = newItem.id,
                    statusMessage = "تم إدراج ($title) — يمكنك سحبه وتغيير حجمه"
                )
            }
        }
    }

    fun insertFormattedTextIntoWordBody(text: String, replaceExisting: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        val pageIdx = state.currentPageIndex.coerceIn(0, state.document.pages.lastIndex.coerceAtLeast(0))
        val page = state.document.pages.getOrNull(pageIdx) ?: return
        val nextBody = if (replaceExisting || page.wordBody.isBlank()) {
            clean
        } else {
            "${page.wordBody.trimEnd()}\n\n$clean"
        }
        val nextSpans = if (replaceExisting) emptyList() else page.wordSpans
        updatePageAt(pageIdx) {
            it.copy(wordBody = nextBody, wordSpans = nextSpans)
        }
        _uiState.update {
            it.copy(
                currentPageIndex = pageIdx,
                selectedItemId = null,
                wordPageFocused = true,
                wordSelection = TextRange(nextBody.length),
                wordFocusRequestToken = it.wordFocusRequestToken + 1,
                statusMessage = if (replaceExisting) {
                    "تم استبدال نص الصفحة بالنص المنسق"
                } else {
                    "تم إدراج النص المنسق في الصفحة"
                }
            )
        }
    }

    fun applyStructuredExamPaper(paper: StructuredExamPaper, replaceBody: Boolean = true) {
        val state = _uiState.value
        val updatedHf = paper.applyToHeaderFooter(state.document.headerFooter)
        val cleanBody = paper.bodyText.trim()
        val updatedPages = if (replaceBody && cleanBody.isNotEmpty()) {
            val firstItems = state.document.pages.firstOrNull()?.items.orEmpty()
            mutableListOf(
                ExamPage(
                    items = firstItems,
                    wordBody = cleanBody,
                    wordSpans = emptyList(),
                    wordFontSizeSp = state.document.pages.firstOrNull()?.wordFontSizeSp ?: 16f,
                    wordLineSpacing = state.document.pages.firstOrNull()?.wordLineSpacing ?: 1.35f
                )
            )
        } else {
            val list = state.document.pages.toMutableList()
            if (list.isEmpty()) {
                list.add(ExamPage(wordBody = cleanBody))
            } else {
                val first = list[0]
                val nextBody = when {
                    cleanBody.isEmpty() -> first.wordBody
                    first.wordBody.isBlank() -> cleanBody
                    else -> "${first.wordBody.trimEnd()}\n\n$cleanBody"
                }
                list[0] = first.copy(wordBody = nextBody)
            }
            list
        }
        val finalDoc = state.document.copy(
            headerFooter = updatedHf,
            pages = updatedPages,
            title = paper.centerTitle.ifBlank { state.document.title }
        )
        persistActive(finalDoc)
        _uiState.update {
            it.copy(
                currentPageIndex = 0,
                selectedItemId = null,
                wordPageFocused = true,
                wordSelection = TextRange(updatedPages[0].wordBody.length),
                wordFocusRequestToken = it.wordFocusRequestToken + 1,
                scrollToPageTarget = 0,
                scrollToPageToken = it.scrollToPageToken + 1,
                statusMessage = "تم توزيع الترويسة والأسئلة والتذييل في أماكنها تلقائياً"
            )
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

    fun moveItemOnPage(pageIndex: Int, id: String, x: Float, y: Float) {
        val clampedX = x.coerceIn(-0.45f, 0.99f)
        val clampedY = y.coerceIn(-0.35f, 0.99f)
        updatePageAt(pageIndex) { page ->
            page.copy(items = page.items.map { if (it.id == id) it.copy(x = clampedX, y = clampedY) else it })
        }
    }

    fun moveItem(id: String, x: Float, y: Float) {
        moveItemOnPage(_uiState.value.currentPageIndex, id, x, y)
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
                        ExamItemType.TABLE -> it.copy(
                            tableWidthFraction = (it.tableWidthFraction + deltaWidthFraction).coerceIn(0.25f, 0.94f)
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

    fun adjustPaperZoom(delta: Float) {
        _uiState.update { state ->
            val next = (state.paperZoom + delta).coerceIn(0.65f, 1.85f)
            state.copy(paperZoom = next)
        }
    }

    fun setPaperZoom(zoom: Float) {
        _uiState.update { it.copy(paperZoom = zoom.coerceIn(0.65f, 1.85f)) }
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
                            ExamItemType.TABLE -> {
                                val step = if (deltaSp > 0) 0.05f else -0.05f
                                it.copy(tableWidthFraction = (it.tableWidthFraction + step).coerceIn(0.25f, 0.94f))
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
            _uiState.update { it.copy(statusMessage = "تم تغيير حجم العنصر المحدد إلى ${clamped.toInt()}") }
            return
        }
        val page = _uiState.value.currentPage
        val sel = _uiState.value.effectiveWordSelection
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
            _uiState.update { it.copy(statusMessage = "تم تغيير حجم الجزء المحدد فقط إلى ${clamped.toInt()}") }
        } else if (page.wordBody.isBlank()) {
            updateCurrentPage { it.copy(wordFontSizeSp = clamped) }
            _uiState.update {
                it.copy(
                    wordTypingFontSizeSp = null,
                    statusMessage = "تم ضبط حجم الخط على ${clamped.toInt()}"
                )
            }
        } else {
            // Do NOT overwrite existing page text — apply strictly to newly typed characters
            _uiState.update {
                it.copy(
                    wordTypingFontSizeSp = clamped,
                    statusMessage = "حجم الكتابة الجديدة: ${clamped.toInt()} — لتغيير جزء موجود حدده أولاً"
                )
            }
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
        val sel = _uiState.value.effectiveWordSelection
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
            _uiState.update {
                it.copy(
                    statusMessage = if (!currentlyBold) "تم تغميق الجزء المحدد فقط" else "تم إزالة التغميق عن الجزء المحدد"
                )
            }
        } else if (page.wordBody.isBlank()) {
            val next = !_uiState.value.wordTypingBold
            updateCurrentPage { it.copy(wordBold = next) }
            _uiState.update { it.copy(wordTypingBold = next) }
        } else {
            val next = !_uiState.value.wordTypingBold
            _uiState.update {
                it.copy(
                    wordTypingBold = next,
                    statusMessage = if (next) {
                        "الغامق مفعّل للنص الجديد فقط — لتغميق نص موجود حدده أولاً"
                    } else {
                        "تم إيقاف الغامق للنص الجديد"
                    }
                )
            }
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
        val sel = _uiState.value.effectiveWordSelection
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
            _uiState.update {
                it.copy(
                    statusMessage = if (!hasU) "تم تسطير الجزء المحدد فقط" else "تم إزالة التسطير عن الجزء المحدد"
                )
            }
        } else if (page.wordBody.isBlank()) {
            val next = !_uiState.value.wordTypingUnderline
            updateCurrentPage { it.copy(wordUnderline = next) }
            _uiState.update { it.copy(wordTypingUnderline = next) }
        } else {
            val next = !_uiState.value.wordTypingUnderline
            _uiState.update {
                it.copy(
                    wordTypingUnderline = next,
                    statusMessage = if (next) {
                        "التسطير مفعّل للنص الجديد فقط — لتسطير نص موجود حدده أولاً"
                    } else {
                        "تم إيقاف التسطير للنص الجديد"
                    }
                )
            }
        }
    }

    fun toggleWordSuperscript() {
        val page = _uiState.value.currentPage
        val sel = _uiState.value.effectiveWordSelection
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
            _uiState.update { it.copy(statusMessage = if (!hasSup) "تم تحويل الجزء المحدد إلى أس" else "تم إلغاء الأس") }
        } else {
            _uiState.update {
                val next = !it.wordTypingSuperscript
                it.copy(
                    wordTypingSuperscript = next,
                    wordTypingSubscript = if (next) false else it.wordTypingSubscript,
                    statusMessage = if (next) "تم تفعيل وضع الأس للكتابة الجديدة" else "تم إيقاف وضع الأس"
                )
            }
        }
    }

    fun toggleWordSubscript() {
        val page = _uiState.value.currentPage
        val sel = _uiState.value.effectiveWordSelection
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
            _uiState.update { it.copy(statusMessage = if (!hasSub) "تم تحويل الجزء المحدد إلى دليل سفلي" else "تم إلغاء الدليل السفلي") }
        } else {
            _uiState.update {
                val next = !it.wordTypingSubscript
                it.copy(
                    wordTypingSubscript = next,
                    wordTypingSuperscript = if (next) false else it.wordTypingSuperscript,
                    statusMessage = if (next) "تم تفعيل وضع الدليل السفلي للكتابة الجديدة" else "تم إيقاف وضع الدليل السفلي"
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
            val importedDoc = result.document?.let { doc ->
                doc.copy(headerFooter = doc.headerFooter.copy(showHeader = true, showFooter = true))
            }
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
        val state = _uiState.value
        val next = !state.englishDigits
        val page = state.currentPage
        val sel = state.effectiveWordSelection
        val s = minOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        val e = maxOf(sel.start, sel.end).coerceIn(0, page.wordBody.length)
        if (e > s) {
            val slice = page.wordBody.substring(s, e)
            val converted = if (next) {
                ArabicAndMathSymbols.toEnglishNumerals(slice)
            } else {
                ArabicAndMathSymbols.toArabicNumerals(slice)
            }
            if (converted != slice) {
                val updatedBody = page.wordBody.substring(0, s) + converted + page.wordBody.substring(e)
                val updatedSpans = ExamRichTextFormat.adjustSpansForTextEdit(page.wordSpans, page.wordBody, updatedBody)
                updateCurrentPage { it.copy(wordBody = updatedBody, wordSpans = updatedSpans) }
            }
        }
        _uiState.update {
            it.copy(
                englishDigits = next,
                statusMessage = if (next) {
                    if (e > s) "تم تحويل أرقام الجزء المحدد للإنكليزية (0-9)" else "الأرقام الآن: إنكليزية (0-9)"
                } else {
                    if (e > s) "تم تحويل أرقام الجزء المحدد للعربية (٠-٩)" else "الأرقام الآن: عربية (٠-٩)"
                }
            )
        }
        repository.saveEnglishDigits(next)
    }

    fun convertCurrentPageDigits(toEnglish: Boolean) {
        val page = _uiState.value.currentPage
        val body = page.wordBody
        val convertedBody = if (toEnglish) {
            ArabicAndMathSymbols.toEnglishNumerals(body)
        } else {
            ArabicAndMathSymbols.toArabicNumerals(body)
        }
        updateCurrentPage { it.copy(wordBody = convertedBody) }
        _uiState.update {
            it.copy(
                englishDigits = toEnglish,
                statusMessage = if (toEnglish) {
                    "تم تحويل أرقام الصفحة الحالية إلى إنكليزية (0-9)"
                } else {
                    "تم تحويل أرقام الصفحة الحالية إلى عربية (٠-٩)"
                }
            )
        }
        repository.saveEnglishDigits(toEnglish)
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

    fun openArabicTemplate() {
        if (!_uiState.value.document.headerFooter.isEnglishTemplate) return
        val existingArabic = _uiState.value.savedDocuments.firstOrNull {
            !it.headerFooter.isEnglishTemplate
        }
        val targetDoc = existingArabic ?: ExamDocument(
            id = UUID.randomUUID().toString(),
            title = "أسئلة امتحانات نصف السنة",
            headerFooter = ExamHeaderFooter(),
            pages = defaultStarterPages()
        )
        persistActive(targetDoc)
        _uiState.update {
            it.copy(
                currentPageIndex = 0,
                selectedItemId = null,
                englishDigits = false,
                statusMessage = "تم فتح نموذج الأسئلة العربي"
            )
        }
    }

    fun openEnglishTemplate() {
        val existingEnglish = _uiState.value.savedDocuments.firstOrNull {
            it.headerFooter.isEnglishTemplate
        }
        val freshHf = ExamHeaderFooter.englishDefault()
        val targetDoc = if (existingEnglish != null) {
            val isOldDefault = existingEnglish.headerFooter.rightLine1 == "Ministry of Education" ||
                existingEnglish.headerFooter.centerTitle == "Mid-Year Examination" ||
                existingEnglish.headerFooter.centerTitle.contains("Al-Yaraa") ||
                existingEnglish.headerFooter.memberTeacherTitle.contains("Nada Majid") ||
                existingEnglish.headerFooter.subjectTeacherTitle.contains("Noor Alhuda")
            if (isOldDefault) {
                existingEnglish.copy(headerFooter = freshHf)
            } else {
                existingEnglish
            }
        } else {
            ExamDocument(
                id = UUID.randomUUID().toString(),
                title = "English Exam Paper",
                headerFooter = freshHf,
                pages = defaultStarterPages()
            )
        }
        persistActive(targetDoc)
        _uiState.update {
            it.copy(
                currentPageIndex = 0,
                selectedItemId = null,
                englishDigits = true,
                statusMessage = "تم فتح نموذج الأسئلة الإنكليزي (الهوامش بالإنكليزية والتعليمات بالعربية)"
            )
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
