package `in`.satishyadav.iscanner

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import `in`.satishyadav.iscanner.data.local.IScannerDatabase
import `in`.satishyadav.iscanner.data.repository.DocumentRepositoryImpl
import `in`.satishyadav.iscanner.data.storage.ScanStorageManager
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.CropQuadCodec
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DocumentRepositoryAndSearchTest {

    private lateinit var context: Context
    private lateinit var database: IScannerDatabase
    private lateinit var storageManager: ScanStorageManager
    private lateinit var repository: DocumentRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val dbFile = File(context.cacheDir, "test_iscanner_${UUID.randomUUID()}.db")
        database = Room.databaseBuilder(context, IScannerDatabase::class.java, dbFile.absolutePath)
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .allowMainThreadQueries()
            .build()
        storageManager = ScanStorageManager(context)
        repository = DocumentRepositoryImpl(
            database = database,
            documentDao = database.documentDao(),
            signatureDao = database.signatureDao(),
            scanStorageManager = storageManager
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `auto-incremented DocumentXX naming, tap-to-rename, multi-page append, reorder, OCR search, and cascading cleanup`() = runTest {
        // 1. Auto-incremented Document01 & Document02 naming
        val doc1 = repository.createEmptyDocument(CaptureMode.SINGLE)
        assertEquals("Document01", doc1.title)

        val doc2 = repository.createEmptyDocument(CaptureMode.BATCH)
        assertEquals("Document02", doc2.title)

        // 2. Tap-to-rename
        repository.renameDocument(doc1.id, "Medical Insurance")
        val renamed = repository.observeDocument(doc1.id).first()
        assertEquals("Medical Insurance", renamed?.title)

        // 3. Multi-page save & append inside filesDir/scans/<documentId>/
        val docDir = storageManager.documentDir(doc2.id)
        val p1File = File(docDir, "proc_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val p2File = File(docDir, "proc_2.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val p3File = File(docDir, "proc_3.jpg").apply { writeBytes(byteArrayOf(7, 8, 9)) }

        val pages = listOf(p1File, p2File, p3File).mapIndexed { idx, file ->
            ScannedPage(
                id = "page-${idx + 1}",
                documentId = doc2.id,
                pageOrder = idx,
                rawImagePath = file.absolutePath,
                processedImagePath = file.absolutePath,
                cropQuad = CropQuadCodec.DEFAULT_QUAD,
                rotationDegrees = 0,
                filterMode = FilterMode.DOCS,
                isBlackAndWhite = false,
                signatureOverlayJson = null
            )
        }
        repository.saveDocumentWithPages(
            doc2.copy(
                pageCount = 3,
                thumbnailPath = p1File.absolutePath,
                extractedOcrText = "Quarterly Tax Invoice 9042"
            ),
            pages
        )

        // 4. Page reordering
        repository.reorderPages(doc2.id, listOf("page-3", "page-1", "page-2"))
        val reordered = repository.observePages(doc2.id).first()
        assertEquals(listOf("page-3", "page-1", "page-2"), reordered.map { it.id })
        assertEquals(listOf(0, 1, 2), reordered.map { it.pageOrder })

        // 5. Instant search by title AND extractedOcrText
        val byTitle = repository.searchDocuments("Medical").first()
        assertEquals(listOf(doc1.id), byTitle.map { it.id })

        val byOcr = repository.searchDocuments("Invoice 9042").first()
        assertEquals(listOf(doc2.id), byOcr.map { it.id })

        // 6. Single page delete cleans file & updates pageCount
        repository.deletePage(doc2.id, "page-2")
        assertFalse("Deleted page bitmap must be removed from disk", p2File.exists())
        assertEquals(2, repository.observeDocument(doc2.id).first()?.pageCount)

        // 7. Atomic cascading document deletion removes DB rows AND filesDir/scans/<documentId>/
        assertTrue(docDir.exists())
        repository.deleteDocument(doc2.id)
        assertNull(repository.observeDocument(doc2.id).first())
        assertTrue(repository.observePages(doc2.id).first().isEmpty())
        assertFalse("Scan directory filesDir/scans/<documentId>/ must be deleted", docDir.exists())
    }
}
