package `in`.satishyadav.iscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import `in`.satishyadav.iscanner.ui.screens.rotateQuadCcw
import `in`.satishyadav.iscanner.ui.screens.rotateQuadCw
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PerspectiveAndFilterEngineTest {

    private val warper = PerspectiveWarper()
    private val filterEngine = DocumentFilterEngine()

    @Test
    fun `4-point perspective warp produces clean bitmap matching quad geometry`() {
        val source = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)
        Canvas(source).drawColor(Color.WHITE)

        val quad = listOf(
            NormalizedPoint(0.10f, 0.12f),
            NormalizedPoint(0.88f, 0.08f),
            NormalizedPoint(0.92f, 0.90f),
            NormalizedPoint(0.08f, 0.86f)
        )

        val warped = warper.warpPerspective(source, quad)
        assertNotNull(warped)
        assertTrue(warped.width in 210..270)
        assertTrue(warped.height in 280..340)
        assertEquals(Bitmap.Config.ARGB_8888, warped.config)
        warped.recycle()
        source.recycle()
    }

    @Test
    fun `90, 180, and 270 degree rotations preserve quad consistency and swap dimensions properly`() {
        val source = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
        val quad = listOf(
            NormalizedPoint(0.1f, 0.2f),
            NormalizedPoint(0.8f, 0.2f),
            NormalizedPoint(0.8f, 0.9f),
            NormalizedPoint(0.1f, 0.9f)
        )

        val m90 = Matrix().apply { postRotate(90f) }
        val r90 = Bitmap.createBitmap(source, 0, 0, source.width, source.height, m90, true)
        assertEquals(200, r90.width)
        assertEquals(120, r90.height)

        val m180 = Matrix().apply { postRotate(180f) }
        val r180 = Bitmap.createBitmap(source, 0, 0, source.width, source.height, m180, true)
        assertEquals(120, r180.width)
        assertEquals(200, r180.height)

        val m270 = Matrix().apply { postRotate(270f) }
        val r270 = Bitmap.createBitmap(source, 0, 0, source.width, source.height, m270, true)
        assertEquals(200, r270.width)
        assertEquals(120, r270.height)

        val rotated360 = rotateQuadCw(rotateQuadCw(rotateQuadCw(rotateQuadCw(quad))))
        quad.indices.forEach { i ->
            assertEquals(quad[i].x, rotated360[i].x, 1e-5f)
            assertEquals(quad[i].y, rotated360[i].y, 1e-5f)
        }
        val cwThenCcw = rotateQuadCcw(rotateQuadCw(quad))
        quad.indices.forEach { i ->
            assertEquals(quad[i].x, cwThenCcw[i].x, 1e-5f)
            assertEquals(quad[i].y, cwThenCcw[i].y, 1e-5f)
        }

        listOf(source, r90, r180, r270).forEach { it.recycle() }
    }

    @Test
    fun `Original, Photo, Docs, Clear, and B&W filters execute cleanly on Android Bitmaps`() {
        val source = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        for (y in 0 until 48) {
            for (x in 0 until 48) {
                val color = if (x in 18..28 && y in 18..28) {
                    Color.rgb(30, 30, 30)
                } else {
                    val shade = (220 - x * 2).coerceIn(130, 230)
                    Color.rgb(shade, shade - 4, shade - 8)
                }
                source.setPixel(x, y, color)
            }
        }

        FilterMode.entries.forEach { mode ->
            val colorFiltered = filterEngine.applyFilter(source, mode, isBlackAndWhite = false)
            assertEquals(48, colorFiltered.width)
            assertEquals(48, colorFiltered.height)

            val bwFiltered = filterEngine.applyFilter(source, mode, isBlackAndWhite = true)
            assertEquals(48, bwFiltered.width)
            val sample = bwFiltered.getPixel(5, 5)
            assertEquals(Color.red(sample), Color.green(sample))
            assertEquals(Color.green(sample), Color.blue(sample))

            colorFiltered.recycle()
            bwFiltered.recycle()
        }
        source.recycle()
    }

    @Test
    fun `null, missing, and corrupt bitmaps fail safely without crashes or OOM`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertNull(warper.decodeNormalizedBitmap("/nonexistent/missing_image.jpg"))
        assertNull(warper.decodeNormalizedBitmap(context.contentResolver, Uri.parse("file:///nonexistent/missing.jpg")))

        val corruptFile = File.createTempFile("corrupt_scan", ".jpg").apply {
            writeBytes(byteArrayOf(0x00, 0x11, 0x22, 0x33, 0x44, 0x55))
            deleteOnExit()
        }
        assertNull(warper.decodeNormalizedBitmap(corruptFile.absolutePath))

        val tiny = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        Canvas(tiny).drawColor(Color.GRAY)
        val quad = warper.detectDocumentQuad(tiny)
        assertEquals(warper.fallbackQuad(), quad)
        tiny.recycle()
    }
}
