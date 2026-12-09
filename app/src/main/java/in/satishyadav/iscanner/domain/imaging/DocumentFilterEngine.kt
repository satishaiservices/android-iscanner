package `in`.satishyadav.iscanner.domain.imaging

import android.graphics.Bitmap
import `in`.satishyadav.iscanner.domain.model.FilterMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * High-speed pure offline document enhancement pipeline using precomputed 256-entry LUTs
 * and downsampled local illumination maps.
 */
class DocumentFilterEngine {

    fun applyFilter(
        source: Bitmap,
        filterMode: FilterMode,
        isBlackAndWhite: Boolean
    ): Bitmap {
        val width = source.width
        val height = source.height
        if (filterMode == FilterMode.ORIGINAL && !isBlackAndWhite) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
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
            FilterMode.ORIGINAL -> if (isBlackAndWhite) pixels else pixels.copyOf()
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
        val (low, high) = percentileBounds(pixels, lowPct = 0.02f, highPct = 0.98f)
        val span = max(1, high - low).toFloat()
        val rLut = IntArray(256) { v -> (((v - low) * 255f / span) * 1.03f).roundToInt().coerceIn(0, 255) }
        val gLut = IntArray(256) { v -> (((v - low) * 255f / span) * 1.01f).roundToInt().coerceIn(0, 255) }
        val bLut = IntArray(256) { v -> (((v - low) * 255f / span) * 0.97f).roundToInt().coerceIn(0, 255) }

        val stretched = IntArray(pixels.size)
        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val r = rLut[(argb ushr 16) and 0xFF]
            val g = gLut[(argb ushr 8) and 0xFF]
            val b = bLut[argb and 0xFF]
            stretched[i] = a or (r shl 16) or (g shl 8) or b
        }

        return applyUnsharpMaskInPlace(stretched, width, height, amount = 0.25f)
    }

    private fun applyDocsPreset(pixels: IntArray, width: Int, height: Int): IntArray {
        val localMean = computeLocalIlluminationMap(pixels, width, height)
        val out = IntArray(pixels.size)

        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val bg = localMean[i]
            val normRatio = 244f / bg

            val r = DOCS_PAPER_LUT[(((argb ushr 16) and 0xFF) * normRatio).toInt().coerceIn(0, 255)]
            val g = DOCS_PAPER_LUT[(((argb ushr 8) and 0xFF) * normRatio).toInt().coerceIn(0, 255)]
            val b = DOCS_PAPER_LUT[((argb and 0xFF) * normRatio).toInt().coerceIn(0, 255)]
            out[i] = a or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    private fun applyClearPreset(pixels: IntArray, width: Int, height: Int): IntArray {
        val flattened = applyDocsPreset(pixels, width, height)
        val sharpened = applyUnsharpMaskInPlace(flattened, width, height, amount = 0.65f)

        for (i in sharpened.indices) {
            val argb = sharpened[i]
            val a = argb and 0xFF000000.toInt()
            val r = CLEAR_CURVE_LUT[(argb ushr 16) and 0xFF]
            val g = CLEAR_CURVE_LUT[(argb ushr 8) and 0xFF]
            val b = CLEAR_CURVE_LUT[argb and 0xFF]
            sharpened[i] = a or (r shl 16) or (g shl 8) or b
        }
        return sharpened
    }

    private fun applyBlackAndWhiteModifier(pixels: IntArray, mode: FilterMode): IntArray {
        val lut = if (mode == FilterMode.DOCS || mode == FilterMode.CLEAR) BW_DOC_LUT else BW_SMOOTH_LUT
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb and 0xFF000000.toInt()
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val mono = lut[(77 * r + 150 * g + 29 * b) ushr 8]
            out[i] = a or (mono shl 16) or (mono shl 8) or mono
        }
        return out
    }

    private fun computeLocalIlluminationMap(
        pixels: IntArray,
        width: Int,
        height: Int
    ): FloatArray {
        // Use exact 1:1 integral map on small inputs (e.g. unit tests) and 4x downsampled grid on photos
        val step = if (max(width, height) > 96) 4 else 1
        val dw = if (step == 1) width else max(16, (width + step - 1) / step)
        val dh = if (step == 1) height else max(16, (height + step - 1) / step)

        val lumaSmall = IntArray(dw * dh)
        if (step == 1) {
            for (i in pixels.indices) {
                val argb = pixels[i]
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                lumaSmall[i] = (77 * r + 150 * g + 29 * b) ushr 8
            }
        } else {
            for (sy in 0 until dh) {
                val py = min(height - 1, sy * step)
                val srcRow = py * width
                val dstRow = sy * dw
                for (sx in 0 until dw) {
                    val px = min(width - 1, sx * step)
                    val argb = pixels[srcRow + px]
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    lumaSmall[dstRow + sx] = (77 * r + 150 * g + 29 * b) ushr 8
                }
            }
        }

        val radius = max(4, max(dw, dh) / 14)
        val stride = dw + 1
        val integral = LongArray(stride * (dh + 1))
        for (y in 1..dh) {
            var rowSum = 0L
            val srcOffset = (y - 1) * dw
            val dstOffset = y * stride
            val prevOffset = (y - 1) * stride
            for (x in 1..dw) {
                rowSum += lumaSmall[srcOffset + (x - 1)]
                integral[dstOffset + x] = integral[prevOffset + x] + rowSum
            }
        }

        val smallMean = FloatArray(dw * dh)
        for (y in 0 until dh) {
            val y1 = max(0, y - radius)
            val y2 = min(dh - 1, y + radius)
            for (x in 0 until dw) {
                val x1 = max(0, x - radius)
                val x2 = min(dw - 1, x + radius)
                val sum = integral[(y2 + 1) * stride + (x2 + 1)] -
                    integral[y1 * stride + (x2 + 1)] -
                    integral[(y2 + 1) * stride + x1] +
                    integral[y1 * stride + x1]
                val area = (x2 - x1 + 1) * (y2 - y1 + 1)
                smallMean[y * dw + x] = max(24f, sum.toFloat() / area.toFloat())
            }
        }

        if (step == 1) return smallMean

        val fullMean = FloatArray(width * height)
        for (y in 0 until height) {
            val sy = min(dh - 1, y / step)
            val srcRow = sy * dw
            val dstRow = y * width
            for (x in 0 until width) {
                fullMean[dstRow + x] = smallMean[srcRow + min(dw - 1, x / step)]
            }
        }
        return fullMean
    }

    private fun applyUnsharpMaskInPlace(
        pixels: IntArray,
        width: Int,
        height: Int,
        amount: Float
    ): IntArray {
        if (width < 3 || height < 3) return pixels
        val src = pixels.copyOf()
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val idx = row + x
                val c = src[idx]
                val a = c and 0xFF000000.toInt()
                val n = src[idx - width]
                val s = src[idx + width]
                val w = src[idx - 1]
                val e = src[idx + 1]

                val r = sharpenChannel((c ushr 16) and 0xFF, n ushr 16, s ushr 16, w ushr 16, e ushr 16, amount)
                val g = sharpenChannel((c ushr 8) and 0xFF, n ushr 8, s ushr 8, w ushr 8, e ushr 8, amount)
                val b = sharpenChannel(c and 0xFF, n, s, w, e, amount)
                pixels[idx] = a or (r shl 16) or (g shl 8) or b
            }
        }
        return pixels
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
        val stride = if (pixels.size > 160_000) 4 else 1
        var i = 0
        var sampled = 0
        while (i < pixels.size) {
            val argb = pixels[i]
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            hist[(77 * r + 150 * g + 29 * b) ushr 8]++
            sampled++
            i += stride
        }
        val lowTarget = (sampled * lowPct).roundToInt()
        val highTarget = (sampled * highPct).roundToInt()
        var cumulative = 0
        var low = 0
        var high = 255
        var foundLow = false
        for (v in 0..255) {
            cumulative += hist[v]
            if (!foundLow && cumulative >= lowTarget) {
                low = v
                foundLow = true
            }
            if (cumulative >= highTarget) {
                high = v
                break
            }
        }
        return low to max(low + 1, high)
    }

    private companion object {
        val DOCS_PAPER_LUT = IntArray(256) { ch ->
            when {
                ch >= 205 -> 255
                ch <= 50 -> (ch * 0.72f).roundToInt()
                else -> (((ch - 50) * 219f / 155f) + 36f).roundToInt().coerceIn(0, 255)
            }
        }

        val CLEAR_CURVE_LUT = IntArray(256) { ch ->
            val normalized = ch / 255.0
            val sCurve = if (normalized > 0.76) 1.0 else normalized.pow(1.45)
            (sCurve * 255.0).roundToInt().coerceIn(0, 255)
        }

        val BW_DOC_LUT = IntArray(256) { lum ->
            when {
                lum >= 198 -> 255
                lum <= 88 -> 0
                else -> (((lum - 88) * 255f) / 110f).roundToInt().coerceIn(0, 255)
            }
        }

        val BW_SMOOTH_LUT = IntArray(256) { lum ->
            val normalized = lum / 255.0
            val contrasted = (0.5 + (normalized - 0.5) * 1.25).coerceIn(0.0, 1.0)
            (contrasted * 255.0).roundToInt()
        }
    }
}
