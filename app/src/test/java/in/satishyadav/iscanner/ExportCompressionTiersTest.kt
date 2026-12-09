package `in`.satishyadav.iscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import `in`.satishyadav.iscanner.data.export.DocumentExportEngine
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.data.export.PdfEncryptionLevel
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.CropQuadCodec
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ExportCompressionTiersTest {

    private fun createDetailedSampleImage(file: File, seed: Int): File {
        val bmp = Bitmap.createBitmap(2000, 2600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val rng = Random(seed)
        val paint = Paint().apply { strokeWidth = 4f }
        for (i in 0 until 320) {
            paint.color = Color.rgb(rng.nextInt(20, 220), rng.nextInt(20, 220), rng.nextInt(20, 220))
            val x1 = rng.nextFloat() * 1900f
            val y1 = rng.nextFloat() * 2500f
            canvas.drawLine(x1, y1, x1 + rng.nextFloat() * 180f, y1 + rng.nextFloat() * 120f, paint)
        }
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 98, out)
        }
        bmp.recycle()
        return file
    }

    private fun createEngine(context: Context): DocumentExportEngine =
        DocumentExportEngine(
            appContext = context,
            secureDocumentFileProvider = SecureDocumentFileProvider(context),
            perspectiveWarper = PerspectiveWarper(),
            filterEngine = DocumentFilterEngine()
        )

    @Test
    fun `PDF and JPG exports produce valid headers and strict size ordering Lower less than Moderate less than Actual`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = createEngine(context)

        val img1 = createDetailedSampleImage(File(context.cacheDir, "sample_1.jpg"), seed = 11)
        val img2 = createDetailedSampleImage(File(context.cacheDir, "sample_2.jpg"), seed = 22)
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val doc = ScannedDocument(
            id = docId,
            title = "TierTestDoc",
            captureMode = CaptureMode.BATCH,
            pageCount = 2,
            thumbnailPath = img1.absolutePath,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            extractedOcrText = ""
        )
        val pages = listOf(
            ScannedPage(
                id = "p1",
                documentId = docId,
                pageOrder = 0,
                rawImagePath = img1.absolutePath,
                processedImagePath = img1.absolutePath,
                cropQuad = CropQuadCodec.DEFAULT_QUAD,
                rotationDegrees = 0,
                filterMode = FilterMode.ORIGINAL,
                isBlackAndWhite = false,
                signatureOverlayJson = null
            ),
            ScannedPage(
                id = "p2",
                documentId = docId,
                pageOrder = 1,
                rawImagePath = img2.absolutePath,
                processedImagePath = img2.absolutePath,
                cropQuad = CropQuadCodec.DEFAULT_QUAD,
                rotationDegrees = 0,
                filterMode = FilterMode.ORIGINAL,
                isBlackAndWhite = false,
                signatureOverlayJson = null
            )
        )

        // PDF across 3 tiers
        val pdfSizes = mutableMapOf<ExportQualityTier, Long>()
        ExportQualityTier.entries.forEach { tier ->
            val res = engine.exportToPdf(doc.copy(title = "Pdf_${tier.name}"), pages, tier)
            val file = res.cacheFile!!
            val bytes = file.readBytes()
            assertTrue("PDF must start with %PDF-", String(bytes.copyOfRange(0, 5), Charsets.US_ASCII) == "%PDF-")
            assertEquals(2, res.pageCount)
            pdfSizes[tier] = res.totalBytes
        }
        assertTrue("PDF Lower < Moderate (${pdfSizes})", pdfSizes[ExportQualityTier.LOWER]!! < pdfSizes[ExportQualityTier.MODERATE]!!)
        assertTrue("PDF Moderate < Actual (${pdfSizes})", pdfSizes[ExportQualityTier.MODERATE]!! < pdfSizes[ExportQualityTier.ACTUAL]!!)

        // Single JPG across 3 tiers
        val jpgSizes = mutableMapOf<ExportQualityTier, Long>()
        ExportQualityTier.entries.forEach { tier ->
            val res = engine.exportToJpgZipOrSingle(doc.copy(title = "Jpg_${tier.name}", pageCount = 1), listOf(pages.first()), tier)
            val bytes = res.cacheFile!!.readBytes()
            assertEquals(0xFF.toByte(), bytes[0])
            assertEquals(0xD8.toByte(), bytes[1])
            assertEquals(0xFF.toByte(), bytes[bytes.size - 2])
            assertEquals(0xD9.toByte(), bytes[bytes.size - 1])
            jpgSizes[tier] = res.totalBytes
        }
        assertTrue("JPG Lower < Moderate (${jpgSizes})", jpgSizes[ExportQualityTier.LOWER]!! < jpgSizes[ExportQualityTier.MODERATE]!!)
        assertTrue("JPG Moderate < Actual (${jpgSizes})", jpgSizes[ExportQualityTier.MODERATE]!! < jpgSizes[ExportQualityTier.ACTUAL]!!)

        // Multi-page ZIP JPG across 3 tiers
        val zipLower = engine.exportToJpgZipOrSingle(doc.copy(title = "Zip_LOWER"), pages, ExportQualityTier.LOWER)
        val zipActual = engine.exportToJpgZipOrSingle(doc.copy(title = "Zip_ACTUAL"), pages, ExportQualityTier.ACTUAL)
        val zipBytes = zipLower.cacheFile!!.readBytes()
        assertEquals('P'.code.toByte(), zipBytes[0])
        assertEquals('K'.code.toByte(), zipBytes[1])
        assertTrue(zipLower.totalBytes < zipActual.totalBytes)
    }

    @Test
    fun `AES-128 and AES-256 PDF password protection rejects wrong password and opens with right password`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = createEngine(context)
        val img = createDetailedSampleImage(File(context.cacheDir, "enc_sample.jpg"), seed = 77)
        val now = System.currentTimeMillis()
        val doc = ScannedDocument(
            id = "doc-enc",
            title = "EncryptedDoc",
            captureMode = CaptureMode.SINGLE,
            pageCount = 1,
            thumbnailPath = img.absolutePath,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            extractedOcrText = ""
        )
        val page = ScannedPage(
            id = "p-enc",
            documentId = "doc-enc",
            pageOrder = 0,
            rawImagePath = img.absolutePath,
            processedImagePath = img.absolutePath,
            cropQuad = CropQuadCodec.DEFAULT_QUAD,
            rotationDegrees = 0,
            filterMode = FilterMode.DOCS,
            isBlackAndWhite = false,
            signatureOverlayJson = null
        )

        listOf(PdfEncryptionLevel.AES_128, PdfEncryptionLevel.AES_256).forEach { level ->
            val result = engine.exportToPdf(
                document = doc.copy(title = "Protected_${level.name}"),
                pages = listOf(page),
                tier = ExportQualityTier.LOWER,
                password = "iScanner#Secret2026",
                encryptionLevel = level
            )
            assertTrue(result.isEncrypted)
            val pdfFile = result.cacheFile!!

            try {
                PDDocument.load(pdfFile, "WrongPass").close()
                fail("Expected InvalidPasswordException for wrong password (${level.name})")
            } catch (_: InvalidPasswordException) {
                // Expected
            }

            PDDocument.load(pdfFile, "iScanner#Secret2026").use { opened ->
                assertTrue(opened.isEncrypted)
                assertEquals(1, opened.numberOfPages)
            }
        }
    }
}
