package `in`.satishyadav.iscanner.domain.imaging

import `in`.satishyadav.iscanner.domain.model.FilterMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentFilterEngineTest {

    private val filterEngine = DocumentFilterEngine()

    @Test
    fun `ORIGINAL without B&W preserves exact input pixels`() {
        val pixels = intArrayOf(
            0xFF204060.toInt(), 0xFF80A0C0.toInt(),
            0xFFF0E0D0.toInt(), 0xFF102030.toInt()
        )
        val result = filterEngine.applyFilterToPixels(
            pixels = pixels,
            width = 2,
            height = 2,
            filterMode = FilterMode.ORIGINAL,
            isBlackAndWhite = false
        )
        assertArrayEquals(pixels, result)
    }

    @Test
    fun `DOCS flattens illumination and keeps ink darker than paper`() {
        val width = 24
        val height = 24
        val pixels = IntArray(width * height) { i ->
            val x = i % width
            val y = i / width
            // Simulated shadow gradient across paper (brighter left, darker right) + dark ink dot in center
            if (x in 10..13 && y in 10..13) {
                0xFF222222.toInt()
            } else {
                val bg = (220 - x * 3).coerceIn(110, 230)
                (0xFF shl 24) or (bg shl 16) or (bg shl 8) or bg
            }
        }

        val docs = filterEngine.applyFilterToPixels(
            pixels = pixels,
            width = width,
            height = height,
            filterMode = FilterMode.DOCS,
            isBlackAndWhite = false
        )

        val paperRight = docs[12 * width + 22] and 0xFF
        val inkCenter = docs[11 * width + 11] and 0xFF
        assertTrue("Paper background should brighten cleanly ($paperRight)", paperRight >= 230)
        assertTrue("Ink should remain substantially darker than paper ($inkCenter < $paperRight)", inkCenter < paperRight - 100)
    }

    @Test
    fun `isBlackAndWhite modifier produces neutral R=G=B grayscale across every FilterMode`() {
        val pixels = IntArray(16) { i ->
            val r = 40 + i * 12
            val g = 20 + i * 10
            val b = 90 + i * 8
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        FilterMode.entries.forEach { mode ->
            val bw = filterEngine.applyFilterToPixels(
                pixels = pixels,
                width = 4,
                height = 4,
                filterMode = mode,
                isBlackAndWhite = true
            )
            bw.forEach { argb ->
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                assertEquals("Red must equal Green for $mode", r, g)
                assertEquals("Green must equal Blue for $mode", g, b)
            }
        }
    }
}
