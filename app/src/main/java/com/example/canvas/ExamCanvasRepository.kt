package com.example.canvas

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PersistedCanvasPrefs(
    val activeDocument: ExamDocument,
    val savedDocuments: List<ExamDocument>,
    val englishDigits: Boolean,
    val showBorderOnPdf: Boolean
)

class ExamCanvasRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedCanvasPrefs {
        val savedRaw = prefs.getString(KEY_SAVED_DOCS, "").orEmpty()
        val savedList = ExamCanvasJson.decodeDocumentsList(savedRaw)
        val activeRaw = prefs.getString(KEY_ACTIVE_DOC, "").orEmpty()
        val active = ExamCanvasJson.decodeDocument(activeRaw)
            ?: savedList.firstOrNull()
            ?: ExamDocument()
        return PersistedCanvasPrefs(
            activeDocument = active,
            savedDocuments = savedList,
            englishDigits = prefs.getBoolean(KEY_ENGLISH_DIGITS, false),
            showBorderOnPdf = prefs.getBoolean(KEY_SHOW_BORDER_PDF, true)
        )
    }

    fun saveActiveDocument(doc: ExamDocument) {
        prefs.edit()
            .putString(KEY_ACTIVE_DOC, ExamCanvasJson.encodeDocument(doc))
            .apply()
    }

    fun saveDocumentsList(docs: List<ExamDocument>) {
        prefs.edit()
            .putString(KEY_SAVED_DOCS, ExamCanvasJson.encodeDocumentsList(docs))
            .apply()
    }

    fun saveEnglishDigits(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENGLISH_DIGITS, enabled).apply()
    }

    fun saveShowBorderOnPdf(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_BORDER_PDF, enabled).apply()
    }

    /**
     * Copies a picked gallery image URI into app-private storage so the image
     * remains readable across app restarts and PDF exports without needing
     * persistent external storage permissions.
     *
     * Returns Pair(internalFilePath, aspectRatioWidthOverHeight).
     */
    fun copyImageToInternalStorage(uri: Uri): Pair<String, Float>? {
        return try {
            val imagesDir = File(context.filesDir, "exam_images").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destFile.absolutePath, bounds)
            val aspect = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                (bounds.outWidth.toFloat() / bounds.outHeight.toFloat()).coerceIn(0.25f, 4.0f)
            } else {
                1.16f
            }
            destFile.absolutePath to aspect
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "ketaba_exam_canvas_prefs"
        private const val KEY_ACTIVE_DOC = "active_document_json"
        private const val KEY_SAVED_DOCS = "saved_documents_json"
        private const val KEY_ENGLISH_DIGITS = "use_english_digits"
        private const val KEY_SHOW_BORDER_PDF = "show_border_on_pdf"
    }
}
