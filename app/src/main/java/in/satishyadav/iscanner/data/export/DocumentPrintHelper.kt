package `in`.satishyadav.iscanner.data.export

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.imaging.SignatureBitmapRenderer
import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Offline Android PrintManager integration for printing scanned documents directly.
 */
class DocumentPrintHelper(
    private val perspectiveWarper: PerspectiveWarper,
    private val filterEngine: DocumentFilterEngine
) {
    fun printDocument(
        activity: Activity,
        document: ScannedDocument,
        pages: List<ScannedPage>
    ) {
        if (pages.isEmpty()) return
        val printManager = activity.getSystemService(PrintManager::class.java) ?: return
        val sortedPages = pages.sortedBy { it.pageOrder }
        val adapter = IScannerPrintAdapter(
            context = activity,
            jobName = document.title,
            pages = sortedPages,
            perspectiveWarper = perspectiveWarper,
            filterEngine = filterEngine
        )
        printManager.print(document.title, adapter, PrintAttributes.Builder().build())
    }

    private class IScannerPrintAdapter(
        private val context: Context,
        private val jobName: String,
        private val pages: List<ScannedPage>,
        private val perspectiveWarper: PerspectiveWarper,
        private val filterEngine: DocumentFilterEngine
    ) : PrintDocumentAdapter() {

        private var printAttributes: PrintAttributes = PrintAttributes.Builder().build()

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            printAttributes = newAttributes
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pages.size)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pageRanges: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdfDocument = PrintedPdfDocument(context, printAttributes)
            try {
                pages.forEachIndexed { index, scannedPage ->
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    val pdfPage = pdfDocument.startPage(index)
                    val bitmap = renderPageBitmap(scannedPage)
                    if (bitmap != null) {
                        val canvas = pdfPage.canvas
                        val scale = min(
                            canvas.width.toFloat() / bitmap.width.coerceAtLeast(1),
                            canvas.height.toFloat() / bitmap.height.coerceAtLeast(1)
                        )
                        val drawW = bitmap.width * scale
                        val drawH = bitmap.height * scale
                        val left = (canvas.width - drawW) * 0.5f
                        val top = (canvas.height - drawH) * 0.5f
                        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), null)
                        bitmap.recycle()
                    }
                    pdfDocument.finishPage(pdfPage)
                }

                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDocument.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (t: Throwable) {
                callback.onWriteFailed(t.localizedMessage ?: "Print failed")
            } finally {
                pdfDocument.close()
            }
        }

        private fun renderPageBitmap(page: ScannedPage): Bitmap? {
            val path = page.processedImagePath.ifBlank { page.rawImagePath }
            val decoded = perspectiveWarper.decodeNormalizedBitmap(path, maxDimensionPx = 1800)
                ?: return null
            val rotated = if (page.rotationDegrees != 0) {
                val matrix = Matrix().apply { postRotate(page.rotationDegrees.toFloat()) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val filtered = filterEngine.applyFilter(rotated, page.filterMode, page.isBlackAndWhite)
            if (filtered !== rotated) rotated.recycle()

            val overlay = SignatureCodec.decodeOverlay(page.signatureOverlayJson) ?: return filtered
            val mutable = filtered.copy(Bitmap.Config.ARGB_8888, true)
            if (mutable !== filtered) filtered.recycle()
            SignatureBitmapRenderer.drawOverlayOnCanvas(
                canvas = Canvas(mutable),
                pageWidth = mutable.width,
                pageHeight = mutable.height,
                overlay = overlay
            )
            return mutable
        }
    }
}
