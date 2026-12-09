package `in`.satishyadav.iscanner.domain.imaging

import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PerspectiveWarperTest {

    private val warper = PerspectiveWarper()

    @Test
    fun `detectQuadFromLuma falls back to 6 percent inset on low contrast uniform frame`() {
        val width = 80
        val height = 100
        val uniform = IntArray(width * height) { 128 }

        val quad = warper.detectQuadFromLuma(uniform, width, height)
        assertEquals(4, quad.size)
        assertEquals(NormalizedPoint(0.06f, 0.06f), quad[0])
        assertEquals(NormalizedPoint(0.94f, 0.06f), quad[1])
        assertEquals(NormalizedPoint(0.94f, 0.94f), quad[2])
        assertEquals(NormalizedPoint(0.06f, 0.94f), quad[3])
    }

    @Test
    fun `detectQuadFromLuma locates bright document rectangle on dark background`() {
        val width = 100
        val height = 120
        val luma = IntArray(width * height) { 20 }

        // Draw crisp white document from (15, 20) to (85, 100)
        for (y in 20..100) {
            for (x in 15..85) {
                luma[y * width + x] = 240
            }
        }

        val quad = warper.detectQuadFromLuma(luma, width, height)
        assertEquals(4, quad.size)
        // Top-left near (0.15, 0.17), Bottom-right near (0.85, 0.83)
        assertTrue(quad[0].x in 0.10f..0.22f)
        assertTrue(quad[0].y in 0.12f..0.24f)
        assertTrue(quad[2].x in 0.78f..0.90f)
        assertTrue(quad[2].y in 0.76f..0.88f)
    }
}
