package com.example.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class NormalizedCropRect(
    val left: Float = 0.08f,
    val top: Float = 0.12f,
    val right: Float = 0.92f,
    val bottom: Float = 0.65f
) {
    fun clamped(minSpan: Float = 0.08f): NormalizedCropRect {
        val l = left.coerceIn(0f, 1f - minSpan)
        val t = top.coerceIn(0f, 1f - minSpan)
        val r = right.coerceIn(l + minSpan, 1f)
        val b = bottom.coerceIn(t + minSpan, 1f)
        return NormalizedCropRect(l, t, r, b)
    }

    val width: Float get() = (right - left).coerceAtLeast(0.01f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.01f)
}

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

    private fun imagesDir(): File = File(context.filesDir, "exam_images").apply {
        if (!exists()) mkdirs()
    }

    /**
     * Copies a picked gallery image URI into app-private storage so the image
     * remains readable across app restarts and PDF exports without needing
     * persistent external storage permissions.
     */
    fun copyImageToInternalStorage(uri: Uri): Pair<String, Float>? {
        return try {
            val destFile = File(imagesDir(), "img_${UUID.randomUUID()}.jpg")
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

    fun saveImageBytes(bytes: ByteArray, extension: String = "png"): Pair<String, Float>? {
        if (bytes.size < 16) return null
        return try {
            val cleanExt = extension.lowercase().takeIf { it in setOf("png", "jpg", "jpeg", "webp") } ?: "png"
            val destFile = File(imagesDir(), "docx_${UUID.randomUUID()}.$cleanExt")
            FileOutputStream(destFile).use { out -> out.write(bytes) }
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

    /**
     * Loads a memory-safe EXIF-oriented Bitmap for interactive cropping.
     */
    fun decodeOrientedBitmap(sourceFile: File, maxDimensionPx: Int = 2048): Bitmap? {
        if (!sourceFile.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimensionPx || bounds.outHeight / sampleSize > maxDimensionPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, opts) ?: return null

            val orientation = try {
                ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (rotation == 0f) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated !== decoded) decoded.recycle()
                rotated
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Crops a normalized region out of an already copied local image file and
     * saves the cropped question image to app-private storage.
     */
    fun cropAndSaveFile(sourcePath: String, cropRect: NormalizedCropRect): Pair<String, Float>? {
        val srcFile = File(sourcePath)
        val full = decodeOrientedBitmap(srcFile, maxDimensionPx = 2200) ?: return null
        return try {
            val safe = cropRect.clamped(minSpan = 0.05f)
            val leftPx = (safe.left * full.width).toInt().coerceIn(0, (full.width - 1).coerceAtLeast(0))
            val topPx = (safe.top * full.height).toInt().coerceIn(0, (full.height - 1).coerceAtLeast(0))
            val cropW = (safe.width * full.width).toInt().coerceIn(1, (full.width - leftPx).coerceAtLeast(1))
            val cropH = (safe.height * full.height).toInt().coerceIn(1, (full.height - topPx).coerceAtLeast(1))

            val cropped = Bitmap.createBitmap(full, leftPx, topPx, cropW, cropH)
            val outFile = File(imagesDir(), "crop_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            val aspect = (cropped.width.toFloat() / cropped.height.toFloat()).coerceIn(0.20f, 5.0f)
            if (cropped !== full) cropped.recycle()
            full.recycle()
            outFile.absolutePath to aspect
        } catch (_: Exception) {
            full.recycle()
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
