package `in`.satishyadav.iscanner.data.repository

import androidx.room.withTransaction
import `in`.satishyadav.iscanner.data.local.IScannerDatabase
import `in`.satishyadav.iscanner.data.local.dao.DocumentDao
import `in`.satishyadav.iscanner.data.local.dao.SignatureDao
import `in`.satishyadav.iscanner.data.local.entity.SavedSignatureEntity
import `in`.satishyadav.iscanner.data.local.entity.ScannedDocumentEntity
import `in`.satishyadav.iscanner.data.local.entity.ScannedPageEntity
import `in`.satishyadav.iscanner.data.storage.ScanStorageManager
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.CropQuadCodec
import `in`.satishyadav.iscanner.domain.model.DocumentTitleGenerator
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.SavedSignature
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import `in`.satishyadav.iscanner.domain.repository.DocumentRepository
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DocumentRepositoryImpl(
    private val database: IScannerDatabase,
    private val documentDao: DocumentDao,
    private val signatureDao: SignatureDao,
    private val scanStorageManager: ScanStorageManager
) : DocumentRepository {

    override fun observeDocuments(): Flow<List<ScannedDocument>> =
        documentDao.observeAllDocuments().map { list -> list.map { it.toDomain() } }

    override fun searchDocuments(query: String): Flow<List<ScannedDocument>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            observeDocuments()
        } else {
            documentDao.searchDocuments(trimmed).map { list -> list.map { it.toDomain() } }
        }
    }

    override fun observeDocument(documentId: String): Flow<ScannedDocument?> =
        documentDao.observeDocumentById(documentId).map { it?.toDomain() }

    override fun observePages(documentId: String): Flow<List<ScannedPage>> =
        documentDao.observePagesForDocument(documentId).map { list -> list.map { it.toDomain() } }

    override suspend fun allocateNextDocumentTitle(): String = withContext(Dispatchers.IO) {
        DocumentTitleGenerator.nextTitle(documentDao.getAutoTitledDocumentNames())
    }

    override suspend fun saveDocumentWithPages(
        document: ScannedDocument,
        pages: List<ScannedPage>
    ) = withContext(Dispatchers.IO) {
        documentDao.insertDocumentWithPages(
            document = document.toEntity(),
            pages = pages.map { it.toEntity() }
        )
    }

    override suspend fun createEmptyDocument(captureMode: CaptureMode): ScannedDocument =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val title = allocateNextDocumentTitle()
            val entity = ScannedDocumentEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                captureMode = captureMode,
                pageCount = 0,
                thumbnailPath = "",
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                extractedOcrText = ""
            )
            scanStorageManager.documentDir(entity.id)
            documentDao.upsertDocument(entity)
            entity.toDomain()
        }

    override suspend fun renameDocument(documentId: String, newTitle: String) =
        withContext(Dispatchers.IO) {
            val sanitized = newTitle.trim()
            if (sanitized.isEmpty()) return@withContext
            documentDao.renameDocument(
                documentId = documentId,
                newTitle = sanitized,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }

    override suspend fun updateDocumentOcrText(documentId: String, extractedOcrText: String) =
        withContext(Dispatchers.IO) {
            documentDao.updateDocumentOcrText(
                documentId = documentId,
                extractedOcrText = extractedOcrText.trim(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }

    override suspend fun updatePageFilter(
        pageId: String,
        filterMode: FilterMode,
        isBlackAndWhite: Boolean
    ) = withContext(Dispatchers.IO) {
        documentDao.updatePageFilter(pageId, filterMode, isBlackAndWhite)
    }

    override suspend fun updatePageSignatureOverlay(
        pageId: String,
        signatureOverlayJson: String?
    ) = withContext(Dispatchers.IO) {
        documentDao.updatePageSignatureOverlay(pageId, signatureOverlayJson)
    }

    override suspend fun reorderPages(documentId: String, orderedPageIds: List<String>) =
        withContext(Dispatchers.IO) {
            documentDao.reorderPages(
                documentId = documentId,
                orderedPageIds = orderedPageIds,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }

    override suspend fun deletePage(documentId: String, pageId: String) =
        withContext(Dispatchers.IO) {
            val deletedPage = database.withTransaction {
                documentDao.deletePageAndReindex(
                    documentId = documentId,
                    pageId = pageId,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            if (deletedPage != null) {
                scanStorageManager.deletePageFiles(
                    rawImagePath = deletedPage.rawImagePath,
                    processedImagePath = deletedPage.processedImagePath
                )
            }
        }

    override suspend fun deleteDocument(documentId: String) = withContext(Dispatchers.IO) {
        val deletedRows = database.withTransaction {
            documentDao.deleteDocumentById(documentId)
        }
        if (deletedRows > 0) {
            scanStorageManager.deleteDocumentDirectory(documentId)
        }
        Unit
    }

    override fun observeSignatures(): Flow<List<SavedSignature>> =
        signatureDao.observeAllSignatures().map { list -> list.map { it.toDomain() } }

    override suspend fun saveSignature(signature: SavedSignature) = withContext(Dispatchers.IO) {
        signatureDao.upsertSignature(signature.toEntity())
    }

    override suspend fun deleteSignature(signatureId: String) = withContext(Dispatchers.IO) {
        signatureDao.deleteSignatureById(signatureId)
        Unit
    }

    private fun ScannedDocumentEntity.toDomain() = ScannedDocument(
        id = id,
        title = title,
        captureMode = captureMode,
        pageCount = pageCount,
        thumbnailPath = thumbnailPath,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        extractedOcrText = extractedOcrText
    )

    private fun ScannedDocument.toEntity() = ScannedDocumentEntity(
        id = id,
        title = title,
        captureMode = captureMode,
        pageCount = pageCount,
        thumbnailPath = thumbnailPath,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        extractedOcrText = extractedOcrText
    )

    private fun ScannedPageEntity.toDomain() = ScannedPage(
        id = id,
        documentId = documentId,
        pageOrder = pageOrder,
        rawImagePath = rawImagePath,
        processedImagePath = processedImagePath,
        cropQuad = CropQuadCodec.decode(cropQuadJson),
        rotationDegrees = rotationDegrees,
        filterMode = filterMode,
        isBlackAndWhite = isBlackAndWhite,
        signatureOverlayJson = signatureOverlayJson
    )

    private fun ScannedPage.toEntity() = ScannedPageEntity(
        id = id,
        documentId = documentId,
        pageOrder = pageOrder,
        rawImagePath = rawImagePath,
        processedImagePath = processedImagePath,
        cropQuadJson = CropQuadCodec.encode(cropQuad),
        rotationDegrees = rotationDegrees,
        filterMode = filterMode,
        isBlackAndWhite = isBlackAndWhite,
        signatureOverlayJson = signatureOverlayJson
    )

    private fun SavedSignatureEntity.toDomain() = SavedSignature(
        id = id,
        name = name,
        strokePathsJson = strokePathsJson,
        createdAtEpochMs = createdAtEpochMs
    )

    private fun SavedSignature.toEntity() = SavedSignatureEntity(
        id = id,
        name = name,
        strokePathsJson = strokePathsJson,
        createdAtEpochMs = createdAtEpochMs
    )
}
