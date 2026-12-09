package `in`.satishyadav.iscanner.data.imaging

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import `in`.satishyadav.iscanner.domain.imaging.OcrTextExtractor
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline OCR implementation backed by Google ML Kit Text Recognition bundled Latin model.
 * Requires zero network connectivity.
 */
class MlKitOcrTextExtractor(
    private val perspectiveWarper: PerspectiveWarper
) : OcrTextExtractor {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun extractText(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) {
                        continuation.resume(result.text.trim())
                    }
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
        }
    }

    override suspend fun extractTextFromFile(imagePath: String): String = withContext(Dispatchers.IO) {
        val bitmap = perspectiveWarper.decodeNormalizedBitmap(imagePath) ?: return@withContext ""
        try {
            extractText(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
}
