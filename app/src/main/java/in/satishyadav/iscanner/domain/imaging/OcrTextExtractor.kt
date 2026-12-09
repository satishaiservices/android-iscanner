package `in`.satishyadav.iscanner.domain.imaging

import android.graphics.Bitmap

/**
 * 100% offline text recognition contract for indexing scanned pages and copying text.
 */
interface OcrTextExtractor {
    suspend fun extractText(bitmap: Bitmap): String
    suspend fun extractTextFromFile(imagePath: String): String
}
