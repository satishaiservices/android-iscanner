package `in`.satishyadav.iscanner.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import `in`.satishyadav.iscanner.data.local.entity.ScannedDocumentEntity
import `in`.satishyadav.iscanner.data.local.entity.ScannedPageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("SELECT * FROM documents ORDER BY updatedAtEpochMs DESC")
    fun observeAllDocuments(): Flow<List<ScannedDocumentEntity>>

    @Query(
        """
        SELECT * FROM documents
        WHERE title LIKE '%' || :query || '%'
           OR extractedOcrText LIKE '%' || :query || '%'
        ORDER BY updatedAtEpochMs DESC
        """
    )
    fun searchDocuments(query: String): Flow<List<ScannedDocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :documentId LIMIT 1")
    fun observeDocumentById(documentId: String): Flow<ScannedDocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :documentId LIMIT 1")
    suspend fun getDocumentById(documentId: String): ScannedDocumentEntity?

    @Query("SELECT title FROM documents WHERE title LIKE 'Document%'")
    suspend fun getAutoTitledDocumentNames(): List<String>

    @Query("SELECT * FROM pages WHERE documentId = :documentId ORDER BY pageOrder ASC")
    fun observePagesForDocument(documentId: String): Flow<List<ScannedPageEntity>>

    @Query("SELECT * FROM pages WHERE documentId = :documentId ORDER BY pageOrder ASC")
    suspend fun getPagesForDocument(documentId: String): List<ScannedPageEntity>

    @Query("SELECT * FROM pages WHERE id = :pageId LIMIT 1")
    suspend fun getPageById(pageId: String): ScannedPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: ScannedDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPage(page: ScannedPageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPages(pages: List<ScannedPageEntity>)

    @Query(
        """
        UPDATE documents
        SET title = :newTitle, updatedAtEpochMs = :updatedAtEpochMs
        WHERE id = :documentId
        """
    )
    suspend fun renameDocument(documentId: String, newTitle: String, updatedAtEpochMs: Long): Int

    @Query(
        """
        UPDATE documents
        SET pageCount = :pageCount,
            thumbnailPath = :thumbnailPath,
            updatedAtEpochMs = :updatedAtEpochMs
        WHERE id = :documentId
        """
    )
    suspend fun updateDocumentPageSummary(
        documentId: String,
        pageCount: Int,
        thumbnailPath: String,
        updatedAtEpochMs: Long
    )

    @Query(
        """
        UPDATE documents
        SET extractedOcrText = :extractedOcrText,
            updatedAtEpochMs = :updatedAtEpochMs
        WHERE id = :documentId
        """
    )
    suspend fun updateDocumentOcrText(
        documentId: String,
        extractedOcrText: String,
        updatedAtEpochMs: Long
    )

    @Query("UPDATE pages SET pageOrder = :pageOrder WHERE id = :pageId AND documentId = :documentId")
    suspend fun updatePageOrder(documentId: String, pageId: String, pageOrder: Int)

    @Query(
        """
        UPDATE pages
        SET filterMode = :filterMode, isBlackAndWhite = :isBlackAndWhite
        WHERE id = :pageId
        """
    )
    suspend fun updatePageFilter(
        pageId: String,
        filterMode: `in`.satishyadav.iscanner.domain.model.FilterMode,
        isBlackAndWhite: Boolean
    )

    @Query("UPDATE pages SET signatureOverlayJson = :signatureOverlayJson WHERE id = :pageId")
    suspend fun updatePageSignatureOverlay(pageId: String, signatureOverlayJson: String?)

    @Query("DELETE FROM pages WHERE id = :pageId")
    suspend fun deletePageById(pageId: String): Int

    @Query("DELETE FROM documents WHERE id = :documentId")
    suspend fun deleteDocumentById(documentId: String): Int

    @Transaction
    suspend fun insertDocumentWithPages(
        document: ScannedDocumentEntity,
        pages: List<ScannedPageEntity>
    ) {
        val normalizedPages = pages.mapIndexed { index, page ->
            page.copy(documentId = document.id, pageOrder = index)
        }
        val summaryDoc = document.copy(
            pageCount = normalizedPages.size,
            thumbnailPath = normalizedPages.firstOrNull()?.processedImagePath ?: document.thumbnailPath
        )
        upsertDocument(summaryDoc)
        if (normalizedPages.isNotEmpty()) {
            upsertPages(normalizedPages)
        }
    }

    @Transaction
    suspend fun reorderPages(
        documentId: String,
        orderedPageIds: List<String>,
        updatedAtEpochMs: Long
    ) {
        orderedPageIds.forEachIndexed { index, pageId ->
            updatePageOrder(documentId = documentId, pageId = pageId, pageOrder = index)
        }
        val reordered = getPagesForDocument(documentId)
        updateDocumentPageSummary(
            documentId = documentId,
            pageCount = reordered.size,
            thumbnailPath = reordered.firstOrNull()?.processedImagePath.orEmpty(),
            updatedAtEpochMs = updatedAtEpochMs
        )
    }

    @Transaction
    suspend fun deletePageAndReindex(
        documentId: String,
        pageId: String,
        updatedAtEpochMs: Long,
        onCleanupPageFiles: (ScannedPageEntity) -> Unit = {}
    ): ScannedPageEntity? {
        val target = getPageById(pageId) ?: return null
        deletePageById(pageId)
        val remaining = getPagesForDocument(documentId)
        remaining.forEachIndexed { index, page ->
            if (page.pageOrder != index) {
                updatePageOrder(documentId = documentId, pageId = page.id, pageOrder = index)
            }
        }
        updateDocumentPageSummary(
            documentId = documentId,
            pageCount = remaining.size,
            thumbnailPath = remaining.firstOrNull()?.processedImagePath.orEmpty(),
            updatedAtEpochMs = updatedAtEpochMs
        )
        onCleanupPageFiles(target)
        return target
    }

    @Transaction
    suspend fun deleteDocumentCascadeAndCleanStorage(
        documentId: String,
        onCleanupDocumentDir: (String) -> Unit
    ): Int {
        val deletedRows = deleteDocumentById(documentId)
        if (deletedRows > 0) {
            onCleanupDocumentDir(documentId)
        }
        return deletedRows
    }
}
