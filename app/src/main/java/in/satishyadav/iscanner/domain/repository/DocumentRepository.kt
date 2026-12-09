package `in`.satishyadav.iscanner.domain.repository

import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.SavedSignature
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    fun observeDocuments(): Flow<List<ScannedDocument>>
    fun searchDocuments(query: String): Flow<List<ScannedDocument>>
    fun observeDocument(documentId: String): Flow<ScannedDocument?>
    fun observePages(documentId: String): Flow<List<ScannedPage>>

    suspend fun allocateNextDocumentTitle(): String
    suspend fun saveDocumentWithPages(document: ScannedDocument, pages: List<ScannedPage>)
    suspend fun createEmptyDocument(captureMode: CaptureMode = CaptureMode.SINGLE): ScannedDocument
    suspend fun renameDocument(documentId: String, newTitle: String)
    suspend fun updateDocumentOcrText(documentId: String, extractedOcrText: String)
    suspend fun updatePageFilter(pageId: String, filterMode: FilterMode, isBlackAndWhite: Boolean)
    suspend fun updatePageSignatureOverlay(pageId: String, signatureOverlayJson: String?)
    suspend fun reorderPages(documentId: String, orderedPageIds: List<String>)
    suspend fun deletePage(documentId: String, pageId: String)
    suspend fun deleteDocument(documentId: String)

    fun observeSignatures(): Flow<List<SavedSignature>>
    suspend fun saveSignature(signature: SavedSignature)
    suspend fun deleteSignature(signatureId: String)
}
