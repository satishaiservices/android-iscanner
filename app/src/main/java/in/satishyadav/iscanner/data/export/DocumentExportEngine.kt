package `in`.satishyadav.iscanner.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.imaging.SignatureBitmapRenderer
import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.Security
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.bouncycastle.jce.provider.BouncyCastleProvider

/**
 * Exact 3-tier quality presets shared across PDF and JPG exports.
 */
enum class ExportQualityTier(
    val label: String,
    val dpiEquivalent: Int,
    val maxWidthPx: Int,
    val jpegQuality: Int
) {
    LOWER(
        label = "Lower (Compressed)",
        dpiEquivalent = 100,
        maxWidthPx = 1000,
        jpegQuality = 45
    ),
    MODERATE(
        label = "Moderate (Balanced)",
        dpiEquivalent = 180,
        maxWidthPx = 1650,
        jpegQuality = 75
    ),
    ACTUAL(
        label = "Actual (Original High-Res)",
        dpiEquivalent = 300,
        maxWidthPx = 2480,
        jpegQuality = 95
    )
}

enum class PdfEncryptionLevel(val keyLengthBits: Int) {
    NONE(0),
    AES_128(128),
    AES_256(256)
}

enum class ExportFormat {
    PDF,
    JPG_SINGLE,
    JPG_ZIP,
    JPG_GALLERY
}

data class ExportResult(
    val format: ExportFormat,
    val tier: ExportQualityTier,
    val pageCount: Int,
    val totalBytes: Long,
    val cacheFile: File? = null,
    val exportedUris: List<Uri> = emptyList(),
    val isEncrypted: Boolean = false
)

/**
 * Multi-tier offline PDF & JPG export engine.
 * - PDF via android.graphics.pdf.PdfDocument with optional AES-128/256 encryption via pdfbox-android.
 * - JPG via single file, multi-page ZIP, or MediaStore gallery export (zero storage permissions on API 29+).
 */
class DocumentExportEngine(
    private val appContext: Context,
    private val secureDocumentFileProvider: SecureDocumentFileProvider,
    private val perspectiveWarper: PerspectiveWarper,
    private val filterEngine: DocumentFilterEngine
) {
    private val pdfBoxInitialized by lazy {
        PDFBoxResourceLoader.init(appContext)
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
        true
    }

    /**
     * Computes live estimated export byte sizes across all 3 quality tiers in parallel
     * after decoding and filtering the sample page only once.
     */
    suspend fun estimateSizesByTier(
        pages: List<ScannedPage>,
        isPdf: Boolean
    ): Map<ExportQualityTier, Long> = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) {
            return@withContext ExportQualityTier.entries.associateWith { 0L }
        }
        val baseRendered = renderPageForExport(pages.first(), ExportQualityTier.ACTUAL)
        try {
            val overheadMultiplier = if (isPdf) 1.12 else 1.0
            coroutineScope {
                ExportQualityTier.entries.map { tier ->
                    async(Dispatchers.Default) {
                        val scaled = scaleToMaxWidth(baseRendered, tier.maxWidthPx)
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, tier.jpegQuality, baos)
                        if (scaled !== baseRendered) scaled.recycle()
                        val bytes = ((baos.size().toLong() * pages.size) * overheadMultiplier)
                            .toLong()
                            .coerceAtLeast(1024L)
                        tier to bytes
                    }
                }.awaitAll().toMap()
            }
        } finally {
            baseRendered.recycle()
        }
    }

    suspend fun exportToPdf(
        document: ScannedDocument,
        pages: List<ScannedPage>,
        tier: ExportQualityTier,
        password: String? = null,
        encryptionLevel: PdfEncryptionLevel = PdfEncryptionLevel.AES_256,
        destinationSafUri: Uri? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Cannot export an empty document" }

        val safeName = sanitizeFilename(document.title)
        val exportsDir = secureDocumentFileProvider.exportsCacheDir()
        val rawPdfFile = File(exportsDir, "${safeName}_raw.pdf")
        val finalPdfFile = File(exportsDir, "$safeName.pdf")

        val nativePdfGenerated = runCatching {
            val pdfDocument = PdfDocument()
            try {
                pages.sortedBy { it.pageOrder }.forEachIndexed { index, page ->
                    val rendered = renderPageForExport(page, tier)
                    val quantized = recompressViaJpeg(rendered, tier.jpegQuality)
                    if (rendered !== quantized) rendered.recycle()

                    val pageInfo = PdfDocument.PageInfo.Builder(
                        quantized.width,
                        quantized.height,
                        index + 1
                    ).create()
                    val pdfPage = pdfDocument.startPage(pageInfo)
                    pdfPage.canvas.drawBitmap(quantized, 0f, 0f, null)
                    pdfDocument.finishPage(pdfPage)
                    quantized.recycle()
                }

                FileOutputStream(rawPdfFile).use { out ->
                    pdfDocument.writeTo(out)
                }
            } finally {
                runCatching { pdfDocument.close() }
            }
            hasValidPdfHeader(rawPdfFile)
        }.getOrDefault(false)

        // Fallback to PdfBox JPEG-backed PDF generation when running on JVM/Robolectric
        // where android.graphics.pdf.PdfDocument may throw or emit empty/non-PDF output.
        if (!nativePdfGenerated) {
            writePdfViaPdfBox(
                pages = pages.sortedBy { it.pageOrder },
                tier = tier,
                destinationFile = rawPdfFile
            )
        }

        val shouldEncrypt = !password.isNullOrBlank() && encryptionLevel != PdfEncryptionLevel.NONE
        if (shouldEncrypt) {
            encryptPdfWithPdfBox(
                sourceFile = rawPdfFile,
                destinationFile = finalPdfFile,
                password = password!!,
                encryptionLevel = encryptionLevel
            )
            rawPdfFile.delete()
        } else {
            if (finalPdfFile.exists()) finalPdfFile.delete()
            rawPdfFile.renameTo(finalPdfFile)
        }

        val exportedUris = if (destinationSafUri != null) {
            appContext.contentResolver.openOutputStream(destinationSafUri)?.use { out ->
                finalPdfFile.inputStream().use { input -> input.copyTo(out) }
            }
            listOf(destinationSafUri)
        } else {
            listOfNotNull(runCatching { secureDocumentFileProvider.uriForFile(finalPdfFile) }.getOrNull())
        }

        ExportResult(
            format = ExportFormat.PDF,
            tier = tier,
            pageCount = pages.size,
            totalBytes = finalPdfFile.length(),
            cacheFile = finalPdfFile,
            exportedUris = exportedUris,
            isEncrypted = shouldEncrypt
        )
    }

    suspend fun exportToJpgZipOrSingle(
        document: ScannedDocument,
        pages: List<ScannedPage>,
        tier: ExportQualityTier,
        destinationSafUri: Uri? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Cannot export an empty document" }

        val safeName = sanitizeFilename(document.title)
        val exportsDir = secureDocumentFileProvider.exportsCacheDir()
        val sortedPages = pages.sortedBy { it.pageOrder }

        if (sortedPages.size == 1) {
            val outFile = File(exportsDir, "$safeName.jpg")
            val bitmap = renderPageForExport(sortedPages.first(), tier)
            try {
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, tier.jpegQuality, out)
                }
            } finally {
                bitmap.recycle()
            }

            val uris = if (destinationSafUri != null) {
                appContext.contentResolver.openOutputStream(destinationSafUri)?.use { out ->
                    outFile.inputStream().use { input -> input.copyTo(out) }
                }
                listOf(destinationSafUri)
            } else {
                listOfNotNull(runCatching { secureDocumentFileProvider.uriForFile(outFile) }.getOrNull())
            }

            return@withContext ExportResult(
                format = ExportFormat.JPG_SINGLE,
                tier = tier,
                pageCount = 1,
                totalBytes = outFile.length(),
                cacheFile = outFile,
                exportedUris = uris
            )
        }

        // Multi-page ZIP archive of JPEGs
        val zipFile = File(exportsDir, "${safeName}_pages.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zipOut ->
            sortedPages.forEachIndexed { index, page ->
                val bitmap = renderPageForExport(page, tier)
                try {
                    val entryName = "${safeName}_page_${(index + 1).toString().padStart(2, '0')}.jpg"
                    zipOut.putNextEntry(ZipEntry(entryName))
                    bitmap.compress(Bitmap.CompressFormat.JPEG, tier.jpegQuality, zipOut)
                    zipOut.closeEntry()
                } finally {
                    bitmap.recycle()
                }
            }
        }

        val uris = if (destinationSafUri != null) {
            appContext.contentResolver.openOutputStream(destinationSafUri)?.use { out ->
                zipFile.inputStream().use { input -> input.copyTo(out) }
            }
            listOf(destinationSafUri)
        } else {
            listOfNotNull(runCatching { secureDocumentFileProvider.uriForFile(zipFile) }.getOrNull())
        }

        ExportResult(
            format = ExportFormat.JPG_ZIP,
            tier = tier,
            pageCount = sortedPages.size,
            totalBytes = zipFile.length(),
            cacheFile = zipFile,
            exportedUris = uris
        )
    }

    suspend fun exportPagesToGallery(
        document: ScannedDocument,
        pages: List<ScannedPage>,
        tier: ExportQualityTier
    ): ExportResult = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Cannot export an empty document" }

        val safeName = sanitizeFilename(document.title)
        val resolver = appContext.contentResolver
        val sortedPages = pages.sortedBy { it.pageOrder }
        val savedUris = mutableListOf<Uri>()
        var totalBytes = 0L

        sortedPages.forEachIndexed { index, page ->
            val bitmap = renderPageForExport(page, tier)
            val jpegBytes = ByteArrayOutputStream().use { baos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, tier.jpegQuality, baos)
                baos.toByteArray()
            }
            bitmap.recycle()
            totalBytes += jpegBytes.size

            val fileName = "${safeName}_page_${(index + 1).toString().padStart(2, '0')}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/iScanner/$safeName"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@forEachIndexed
            resolver.openOutputStream(itemUri)?.use { out ->
                out.write(jpegBytes)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            savedUris.add(itemUri)
        }

        ExportResult(
            format = ExportFormat.JPG_GALLERY,
            tier = tier,
            pageCount = savedUris.size,
            totalBytes = totalBytes,
            exportedUris = savedUris
        )
    }

    private fun hasValidPdfHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 8L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(5)
                val read = input.read(header)
                read == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
            }
        }.getOrDefault(false)
    }

    private fun writePdfViaPdfBox(
        pages: List<ScannedPage>,
        tier: ExportQualityTier,
        destinationFile: File
    ) {
        check(pdfBoxInitialized)
        PDDocument().use { pdDoc ->
            pages.forEach { page ->
                val rendered = renderPageForExport(page, tier)
                val jpegBytes = ByteArrayOutputStream().use { baos ->
                    rendered.compress(Bitmap.CompressFormat.JPEG, tier.jpegQuality, baos)
                    baos.toByteArray()
                }
                val imgW = rendered.width.toFloat().coerceAtLeast(1f)
                val imgH = rendered.height.toFloat().coerceAtLeast(1f)
                rendered.recycle()

                val pdPage = PDPage(PDRectangle(imgW, imgH))
                pdDoc.addPage(pdPage)
                val pdImage = JPEGFactory.createFromByteArray(pdDoc, jpegBytes)
                PDPageContentStream(pdDoc, pdPage).use { stream ->
                    stream.drawImage(pdImage, 0f, 0f, imgW, imgH)
                }
            }
            pdDoc.save(destinationFile)
        }
    }

    private fun encryptPdfWithPdfBox(
        sourceFile: File,
        destinationFile: File,
        password: String,
        encryptionLevel: PdfEncryptionLevel
    ) {
        check(pdfBoxInitialized)
        PDDocument.load(sourceFile).use { pdDoc ->
            val permissions = AccessPermission().apply {
                setCanPrint(true)
                setCanModify(false)
                setCanExtractContent(true)
            }
            val policy = StandardProtectionPolicy(password, password, permissions).apply {
                encryptionKeyLength = encryptionLevel.keyLengthBits
                isPreferAES = true
            }
            if (encryptionLevel == PdfEncryptionLevel.AES_256) {
                pdDoc.version = 1.5f
            }
            pdDoc.protect(policy)
            pdDoc.save(destinationFile)
        }
    }

    private fun renderPageForExport(page: ScannedPage, tier: ExportQualityTier): Bitmap {
        val sourcePath = page.processedImagePath.ifBlank { page.rawImagePath }
        val decoded = perspectiveWarper.decodeNormalizedBitmap(
            filePath = sourcePath,
            maxDimensionPx = max(tier.maxWidthPx, PerspectiveWarper.MAX_WORKING_DIMENSION)
        ) ?: Bitmap.createBitmap(tier.maxWidthPx, (tier.maxWidthPx * 1.414f).roundToInt(), Bitmap.Config.ARGB_8888)

        val rotated = if (page.rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(page.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val scaled = scaleToMaxWidth(rotated, tier.maxWidthPx)
        if (scaled !== rotated) rotated.recycle()

        val filtered = filterEngine.applyFilter(
            source = scaled,
            filterMode = page.filterMode,
            isBlackAndWhite = page.isBlackAndWhite
        )
        if (filtered !== scaled) scaled.recycle()

        val overlay = SignatureCodec.decodeOverlay(page.signatureOverlayJson) ?: return filtered
        val mutable = filtered.copy(Bitmap.Config.ARGB_8888, true)
        if (mutable !== filtered) filtered.recycle()
        val canvas = Canvas(mutable)
        SignatureBitmapRenderer.drawOverlayOnCanvas(
            canvas = canvas,
            pageWidth = mutable.width,
            pageHeight = mutable.height,
            overlay = overlay
        )
        return mutable
    }

    private fun scaleToMaxWidth(bitmap: Bitmap, maxWidthPx: Int): Bitmap {
        if (bitmap.width <= maxWidthPx) return bitmap
        val ratio = maxWidthPx.toFloat() / bitmap.width.toFloat()
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, maxWidthPx, targetH, true)
    }

    private fun recompressViaJpeg(bitmap: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: bitmap
    }

    private fun sanitizeFilename(raw: String): String =
        raw.trim()
            .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
            .ifBlank { "iScanner_Document" }
}
