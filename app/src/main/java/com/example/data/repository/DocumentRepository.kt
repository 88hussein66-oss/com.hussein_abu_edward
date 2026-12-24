package com.example.data.repository

import com.example.data.local.DocumentDao
import com.example.data.local.DocumentEntity
import com.example.data.model.DocumentContent
import com.example.data.model.DocumentJsonHelper
import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val documentDao: DocumentDao) {

    val allDocuments: Flow<List<DocumentEntity>> = documentDao.getAllDocuments()

    fun getDocument(id: Long): Flow<DocumentEntity?> = documentDao.getDocumentById(id)

    suspend fun getDocumentDirect(id: Long): DocumentEntity? = documentDao.getDocumentByIdDirect(id)

    suspend fun saveDocument(
        id: Long = 0,
        content: DocumentContent
    ): Long {
        val snippet = content.blocks.firstOrNull { it.text.isNotBlank() }?.text?.take(100) ?: ""
        val json = DocumentJsonHelper.toJson(content)
        val entity = DocumentEntity(
            id = id,
            title = content.title.ifBlank { "مستند بدون عنوان" },
            category = content.category,
            contentJson = json,
            updatedAt = System.currentTimeMillis(),
            previewSnippet = snippet
        )
        return if (id == 0L) {
            documentDao.insertDocument(entity)
        } else {
            documentDao.updateDocument(entity)
            id
        }
    }

    suspend fun deleteDocument(id: Long) {
        documentDao.deleteDocumentById(id)
    }

    fun search(query: String): Flow<List<DocumentEntity>> {
        return documentDao.searchDocuments(query)
    }

    suspend fun getCount(): Int {
        return documentDao.getCount()
    }
}
