package `in`.satishyadav.iscanner.domain.imaging

import android.graphics.Bitmap
import `in`.satishyadav.iscanner.domain.model.FilterMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure offline document enhancement pipeline supporting:
 * - ORIGINAL, PHOTO, DOCS, CLEAR
 * - Orthogonal isBlackAndWhite modifier combinable with any of the 4 modes.
 */
class DocumentFilterEngine {

    fun applyFilter(
        source: Bitmap,
        filterMode: FilterMode,
        isBlackAndWhite: Boolean
    ): Bitmap {
        val width = source.width
        val height = source.height
        val inputPixels = IntArray(width * height)
        source.getPixels(inputPixels, 0, width, 0, 0, width, height)

        val outputPixels = applyFilterToPixels(
            pixels = inputPixels,
            width = width,
            height = height,
            filterMode = filterMode,
            isBlackAndWhite = isBlackAndWhite
        )

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(outputPixels, 0, width, 0, 0, width, height)
        }
    }

    fun applyFilterToPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        filterMode: FilterMode,
        isBlackAndWhite: Boolean
    ): IntArray {
        require(pixels.size == width * height) {
            "Pixel buffer size (${pixels.size}) must match ${width}x$height"
        }

        val styled = when (filterMode) {
            FilterMode.ORIGINAL -> pixels.copyOf()
            FilterMode.PHOTO -> applyPhotoPreset(pixels, width, height)
            FilterMode.DOCS -> applyDocsPreset(pixels, width, height)
            FilterMode.CLEAR -> applyClearPreset(pixels, width, height)
        }

        return if (isBlackAndWhite) {
            applyBlackAndWhiteModifier(styled, filterMode)
        } else {
            styled
        }
    }

    private fun applyPhotoPreset(pixels: IntArray, width: Int, height: Int): IntArray {
        // Gentle auto-contrast + warmth balance + subtle sharpening
        val (low, high) = percentileBounds(pixels, lowPct = 0.02f, highPct = 0.98f)
        val span = max(1, high - low)
        val stretched = IntArray(pixels.size)

        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val r = (((((argb ushr 16) and 0xFF) - low) * 255f / span) * 1.03f).roundToInt().coerceIn(0, 255)
            val g = (((((argb ushr 8) and 0xFF) - low) * 255f / span) * 1.01f).roundToInt().coerceIn(0, 255)
            val b = ((((argb and 0xFF) - low) * 255f / span) * 0.97f).roundToInt().coerceIn(0, 255)
            stretched[i] = a or (r shl 16) or (g shl 8) or b
        }

        return applyUnsharpMask(stretched, width, height, amount = 0.25f)
    }

    private fun applyDocsPreset(pixels: IntArray, width: Int, height: Int): IntArray {
        // Adaptive local illumination flattening to remove uneven shadows, then crisp contrast boost
        val luma = extractLuma(pixels)
        val localMean = computeLocalBoxMean(luma, width, height, radius = max(4, max(width, height) / 14))
        val out = IntArray(pixels.size)

        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val bg = max(24f, localMean[i])
            val normRatio = (244f / bg).coerceIn(0.6f, 2.8f)

            val r = enhancePaperCurve((((argb ushr 16) and 0xFF) * normRatio).roundToInt().coerceIn(0, 255))
            val g = enhancePaperCurve((((argb ushr 8) and 0xFF) * normRatio).roundToInt().coerceIn(0, 255))
            val b = enhancePaperCurve(((argb and 0xFF) * normRatio).roundToInt().coerceIn(0, 255))
            out[i] = a or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    private fun applyClearPreset(pixels: IntArray, width: Int, height: Int): IntArray {
        // Illumination flattening + stronger unsharp mask + background noise suppression
        val flattened = applyDocsPreset(pixels, width, height)
        val sharpened = applyUnsharpMask(flattened, width, height, amount = 0.65f)
        val out = IntArray(sharpened.size)

        for (i in sharpened.indices) {
            val argb = sharpened[i]
            val a = argb and 0xFF000000.toInt()
            val r = suppressNoiseAndBoost((argb ushr 16) and 0xFF)
            val g = suppressNoiseAndBoost((argb ushr 8) and 0xFF)
            val b = suppressNoiseAndBoost(argb and 0xFF)
            out[i] = a or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    private fun applyBlackAndWhiteModifier(pixels: IntArray, mode: FilterMode): IntArray {
        val out = IntArray(pixels.size)
        val highContrastDocument = mode == FilterMode.DOCS || mode == FilterMode.CLEAR
        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val lum = (77 * r + 150 * g + 29 * b) ushr 8
            val mono = if (highContrastDocument) {
                when {
                    lum >= 198 -> 255
                    lum <= 88 -> 0
                    else -> (((lum - 88) * 255f) / 110f).roundToInt().coerceIn(0, 255)
                }
            } else {
                // Smooth high-contrast monochrome curve
                val normalized = lum / 255.0
                val contrasted = (0.5 + (normalized - 0.5) * 1.25).coerceIn(0.0, 1.0)
                (contrasted * 255.0).roundToInt()
            }
            out[i] = a or (mono shl 16) or (mono shl 8) or mono
        }
        return out
    }

    private fun enhancePaperCurve(channel: Int): Int {
        // Pull bright paper tones cleanly to white while deepening ink strokes
        return when {
            channel >= 205 -> 255
            channel <= 50 -> (channel * 0.72f).roundToInt()
            else -> (((channel - 50) * 219f / 155f) + 36f).roundToInt().coerceIn(0, 255)
        }
    }

    private fun suppressNoiseAndBoost(channel: Int): Int {
        val normalized = channel / 255.0
        val sCurve = if (normalized > 0.76) {
            1.0
        } else {
            normalized.pow(1.45)
        }
        return (sCurve * 255.0).roundToInt().coerceIn(0, 255)
    }

    private fun extractLuma(pixels: IntArray): IntArray = IntArray(pixels.size) { i ->
        val argb = pixels[i]
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        (77 * r + 150 * g + 29 * b) ushr 8
    }

    private fun computeLocalBoxMean(
        luma: IntArray,
        width: Int,
        height: Int,
        radius: Int
    ): FloatArray {
        val integral = LongArray((width + 1) * (height + 1))
        val stride = width + 1
        for (y in 1..height) {
            var rowSum = 0L
            val srcOffset = (y - 1) * width
            val dstOffset = y * stride
            val prevOffset = (y - 1) * stride
            for (x in 1..width) {
                rowSum += luma[srcOffset + (x - 1)]
                integral[dstOffset + x] = integral[prevOffset + x] + rowSum
            }
        }

        val out = FloatArray(luma.size)
        for (y in 0 until height) {
            val y1 = max(0, y - radius)
            val y2 = min(height - 1, y + radius)
            for (x in 0 until width) {
                val x1 = max(0, x - radius)
                val x2 = min(width - 1, x + radius)
                val sum = integral[(y2 + 1) * stride + (x2 + 1)] -
                    integral[y1 * stride + (x2 + 1)] -
                    integral[(y2 + 1) * stride + x1] +
                    integral[y1 * stride + x1]
                val area = (x2 - x1 + 1) * (y2 - y1 + 1)
                out[y * width + x] = sum.toFloat() / area.toFloat()
            }
        }
        return out
    }

    private fun applyUnsharpMask(
        pixels: IntArray,
        width: Int,
        height: Int,
        amount: Float
    ): IntArray {
        if (width < 3 || height < 3) return pixels
        val out = pixels.copyOf()
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val idx = row + x
                val c = pixels[idx]
                val a = c and 0xFF000000.toInt()
                val n = pixels[idx - width]
                val s = pixels[idx + width]
                val w = pixels[idx - 1]
                val e = pixels[idx + 1]

                val r = sharpenChannel((c ushr 16) and 0xFF, n ushr 16, s ushr 16, w ushr 16, e ushr 16, amount)
                val g = sharpenChannel((c ushr 8) and 0xFF, n ushr 8, s ushr 8, w ushr 8, e ushr 8, amount)
                val b = sharpenChannel(c and 0xFF, n, s, w, e, amount)
                out[idx] = a or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    private fun sharpenChannel(
        center: Int,
        north: Int,
        south: Int,
        west: Int,
        east: Int,
        amount: Float
    ): Int {
        val blur = ((north and 0xFF) + (south and 0xFF) + (west and 0xFF) + (east and 0xFF)) * 0.25f
        return (center + (center - blur) * amount).roundToInt().coerceIn(0, 255)
    }

    private fun percentileBounds(pixels: IntArray, lowPct: Float, highPct: Float): Pair<Int, Int> {
        val hist = IntArray(256)
        for (argb in pixels) {
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            hist[(77 * r + 150 * g + 29 * b) ushr 8]++
        }
        val total = pixels.size
        val lowTarget = (total * lowPct).roundToInt()
        val highTarget = (total * highPct).roundToInt()
        var cumulative = 0
        var low = 0
        var high = 255
        var foundLow = false
        for (i in 0..255) {
            cumulative += hist[i]
            if (!foundLow && cumulative >= lowTarget) {
                low = i
                foundLow = true
            }
            if (cumulative >= highTarget) {
                high = i
                break
            }
        }
        return low to max(low + 1, high)
    }
}
