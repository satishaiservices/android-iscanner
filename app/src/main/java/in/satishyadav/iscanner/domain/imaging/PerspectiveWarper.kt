package `in`.satishyadav.iscanner.domain.imaging

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Deterministic pure-Kotlin/Android Bitmap document edge detector and homography perspective warper.
 */
class PerspectiveWarper {

    fun fallbackQuad(): List<NormalizedPoint> = listOf(
        NormalizedPoint(FALLBACK_INSET, FALLBACK_INSET),
        NormalizedPoint(1f - FALLBACK_INSET, FALLBACK_INSET),
        NormalizedPoint(1f - FALLBACK_INSET, 1f - FALLBACK_INSET),
        NormalizedPoint(FALLBACK_INSET, 1f - FALLBACK_INSET)
    )

    fun detectDocumentQuad(bitmap: Bitmap): List<NormalizedPoint> {
        if (bitmap.width < 12 || bitmap.height < 12) {
            return fallbackQuad()
        }
        val maxDim = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scale = if (maxDim > ANALYSIS_MAX_DIM) ANALYSIS_MAX_DIM.toFloat() / maxDim else 1f
        val targetW = if (scale < 1f) max(12, (bitmap.width * scale).roundToInt()) else bitmap.width
        val targetH = if (scale < 1f) max(12, (bitmap.height * scale).roundToInt()) else bitmap.height

        val analysisBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }

        val pixels = IntArray(targetW * targetH)
        analysisBitmap.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        if (analysisBitmap !== bitmap) {
            analysisBitmap.recycle()
        }

        val luma = IntArray(pixels.size) { i ->
            val argb = pixels[i]
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            (77 * r + 150 * g + 29 * b) ushr 8
        }
        return detectQuadFromLuma(luma, targetW, targetH)
    }

    /**
     * Pure Kotlin Sobel-gradient quadrilateral corner detector operating on a grayscale luma buffer.
     * Returns 4 normalized [0..1] corners [topLeft, topRight, bottomRight, bottomLeft],
     * falling back to a 6% inset rectangle when contrast is low or geometry is degenerate.
     */
    fun detectQuadFromLuma(luma: IntArray, width: Int, height: Int): List<NormalizedPoint> {
        if (width < 12 || height < 12 || luma.size != width * height) {
            return fallbackQuad()
        }

        val gradients = IntArray(width * height)
        var sumGrad = 0L
        var count = 0

        for (y in 1 until height - 1) {
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val idx = rowOffset + x
                val tl = luma[idx - width - 1]
                val tc = luma[idx - width]
                val tr = luma[idx - width + 1]
                val ml = luma[idx - 1]
                val mr = luma[idx + 1]
                val bl = luma[idx + width - 1]
                val bc = luma[idx + width]
                val br = luma[idx + width + 1]

                val gx = -tl + tr - 2 * ml + 2 * mr - bl + br
                val gy = -tl - 2 * tc - tr + bl + 2 * bc + br
                val mag = abs(gx) + abs(gy)
                gradients[idx] = mag
                sumGrad += mag
                count++
            }
        }

        if (count == 0) return fallbackQuad()
        val meanGrad = sumGrad.toDouble() / count
        if (meanGrad < MIN_MEAN_GRADIENT) return fallbackQuad()

        var varianceSum = 0.0
        for (y in 1 until height - 1) {
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val diff = gradients[rowOffset + x] - meanGrad
                varianceSum += diff * diff
            }
        }
        val stdDev = sqrt(varianceSum / count)
        val threshold = max(MIN_EDGE_THRESHOLD, (meanGrad + 1.4 * stdDev).toInt())

        // Exclude extreme 1px border noise and track extreme corner projections
        var tlX = -1; var tlY = -1; var minSum = Int.MAX_VALUE
        var brX = -1; var brY = -1; var maxSum = Int.MIN_VALUE
        var trX = -1; var trY = -1; var maxDiff = Int.MIN_VALUE // x - y
        var blX = -1; var blY = -1; var minDiff = Int.MAX_VALUE // x - y
        var strongCount = 0

        for (y in 2 until height - 2) {
            val rowOffset = y * width
            for (x in 2 until width - 2) {
                if (gradients[rowOffset + x] >= threshold) {
                    strongCount++
                    val sum = x + y
                    val diff = x - y
                    if (sum < minSum) {
                        minSum = sum; tlX = x; tlY = y
                    }
                    if (sum > maxSum) {
                        maxSum = sum; brX = x; brY = y
                    }
                    if (diff > maxDiff) {
                        maxDiff = diff; trX = x; trY = y
                    }
                    if (diff < minDiff) {
                        minDiff = diff; blX = x; blY = y
                    }
                }
            }
        }

        if (strongCount < MIN_STRONG_EDGE_POINTS || tlX < 0 || trX < 0 || brX < 0 || blX < 0) {
            return fallbackQuad()
        }

        val candidates = listOf(
            NormalizedPoint(tlX.toFloat() / (width - 1), tlY.toFloat() / (height - 1)),
            NormalizedPoint(trX.toFloat() / (width - 1), trY.toFloat() / (height - 1)),
            NormalizedPoint(brX.toFloat() / (width - 1), brY.toFloat() / (height - 1)),
            NormalizedPoint(blX.toFloat() / (width - 1), blY.toFloat() / (height - 1))
        )

        return if (isValidDocumentQuad(candidates)) candidates else fallbackQuad()
    }

    fun warpPerspective(
        source: Bitmap,
        quad: List<NormalizedPoint>,
        maxOutputDimension: Int = MAX_WORKING_DIMENSION
    ): Bitmap {
        val validQuad = if (quad.size == 4 && isValidDocumentQuad(quad)) quad else fallbackQuad()

        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()

        val tlX = validQuad[0].x * srcW
        val tlY = validQuad[0].y * srcH
        val trX = validQuad[1].x * srcW
        val trY = validQuad[1].y * srcH
        val brX = validQuad[2].x * srcW
        val brY = validQuad[2].y * srcH
        val blX = validQuad[3].x * srcW
        val blY = validQuad[3].y * srcH

        val topWidth = hypot((trX - tlX).toDouble(), (trY - tlY).toDouble())
        val bottomWidth = hypot((brX - blX).toDouble(), (brY - blY).toDouble())
        val leftHeight = hypot((blX - tlX).toDouble(), (blY - tlY).toDouble())
        val rightHeight = hypot((brX - trX).toDouble(), (brY - trY).toDouble())

        var outW = max(1, ((topWidth + bottomWidth) * 0.5).roundToInt())
        var outH = max(1, ((leftHeight + rightHeight) * 0.5).roundToInt())

        val longest = max(outW, outH)
        if (longest > maxOutputDimension) {
            val ratio = maxOutputDimension.toFloat() / longest.toFloat()
            outW = max(1, (outW * ratio).roundToInt())
            outH = max(1, (outH * ratio).roundToInt())
        }

        val srcPts = floatArrayOf(
            tlX, tlY,
            trX, trY,
            brX, brY,
            blX, blY
        )
        val dstPts = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )

        val matrix = Matrix().apply {
            setPolyToPoly(srcPts, 0, dstPts, 0, 4)
        }

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return output
    }

    fun decodeNormalizedBitmap(
        filePath: String,
        maxDimensionPx: Int = MAX_WORKING_DIMENSION
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(filePath, decodeOpts) ?: return null
        val orientation = runCatching {
            ExifInterface(filePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        return applyExifOrientation(raw, orientation, maxDimensionPx)
    }

    fun decodeNormalizedBitmap(
        contentResolver: ContentResolver,
        uri: Uri,
        maxDimensionPx: Int = MAX_WORKING_DIMENSION
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(contentResolver, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = openStream(contentResolver, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = openStream(contentResolver, uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        return applyExifOrientation(raw, orientation, maxDimensionPx)
    }

    private fun openStream(contentResolver: ContentResolver, uri: Uri): InputStream? =
        runCatching { contentResolver.openInputStream(uri) }.getOrNull()

    private fun applyExifOrientation(
        bitmap: Bitmap,
        orientation: Int,
        maxDimensionPx: Int
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> Unit
        }

        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        } else {
            bitmap
        }

        val maxDim = max(oriented.width, oriented.height)
        if (maxDim <= maxDimensionPx) return oriented

        val scale = maxDimensionPx.toFloat() / maxDim.toFloat()
        val scaledW = max(1, (oriented.width * scale).roundToInt())
        val scaledH = max(1, (oriented.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(oriented, scaledW, scaledH, true).also {
            if (it !== oriented) oriented.recycle()
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDimension) {
            longest /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun isValidDocumentQuad(quad: List<NormalizedPoint>): Boolean {
        if (quad.size != 4) return false
        val area = shoelaceArea(quad)
        if (area < MIN_QUAD_AREA_FRACTION) return false

        // Verify all cross products have consistent sign (convex polygon)
        var sign = 0
        for (i in 0 until 4) {
            val p0 = quad[i]
            val p1 = quad[(i + 1) % 4]
            val p2 = quad[(i + 2) % 4]
            val cross = (p1.x - p0.x) * (p2.y - p1.y) - (p1.y - p0.y) * (p2.x - p1.x)
            val currentSign = when {
                cross > 1e-5f -> 1
                cross < -1e-5f -> -1
                else -> return false
            }
            if (sign == 0) sign = currentSign else if (sign != currentSign) return false
        }
        return true
    }

    private fun shoelaceArea(pts: List<NormalizedPoint>): Float {
        var sum = 0f
        for (i in pts.indices) {
            val curr = pts[i]
            val next = pts[(i + 1) % pts.size]
            sum += curr.x * next.y - next.x * curr.y
        }
        return abs(sum) * 0.5f
    }

    companion object {
        const val FALLBACK_INSET = 0.06f
        const val MAX_WORKING_DIMENSION = 2480
        private const val ANALYSIS_MAX_DIM = 256
        private const val MIN_MEAN_GRADIENT = 4.0
        private const val MIN_EDGE_THRESHOLD = 48
        private const val MIN_STRONG_EDGE_POINTS = 24
        private const val MIN_QUAD_AREA_FRACTION = 0.18f
    }
}
