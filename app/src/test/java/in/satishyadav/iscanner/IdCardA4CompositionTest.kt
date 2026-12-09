package `in`.satishyadav.iscanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import `in`.satishyadav.iscanner.domain.imaging.IdCardLayoutComposer
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class IdCardA4CompositionTest {

    private val composer = IdCardLayoutComposer()

    @Test
    fun `ID_CARD front and back compose proportionally on 2480x3508 white A4 without stretching`() {
        val front = Bitmap.createBitmap(856, 540, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.BLUE)
        }
        val back = Bitmap.createBitmap(856, 540, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.RED)
        }

        val a4 = composer.composeA4Layout(front, back, CaptureMode.ID_CARD)
        assertEquals(IdCardLayoutComposer.A4_WIDTH_PX, a4.width)
        assertEquals(IdCardLayoutComposer.A4_HEIGHT_PX, a4.height)

        // All 4 A4 sheet corners must remain pure white (card never stretched to fill full sheet)
        assertEquals(Color.WHITE, a4.getPixel(0, 0))
        assertEquals(Color.WHITE, a4.getPixel(a4.width - 1, 0))
        assertEquals(Color.WHITE, a4.getPixel(0, a4.height - 1))
        assertEquals(Color.WHITE, a4.getPixel(a4.width - 1, a4.height - 1))

        val (frontRect, backRect) = composer.computeCardPlacementRects(CaptureMode.ID_CARD)
        assertEquals(IdCardLayoutComposer.ID_CARD_WIDTH_PX.toFloat(), frontRect.width, 0.1f)
        assertEquals(IdCardLayoutComposer.ID_CARD_HEIGHT_PX.toFloat(), frontRect.height, 0.1f)

        // Center of front slot should be blue; center of back slot should be red; gap between should be white
        val frontCenter = a4.getPixel(
            ((frontRect.left + frontRect.right) * 0.5f).roundToInt(),
            ((frontRect.top + frontRect.bottom) * 0.5f).roundToInt()
        )
        val backCenter = a4.getPixel(
            ((backRect.left + backRect.right) * 0.5f).roundToInt(),
            ((backRect.top + backRect.bottom) * 0.5f).roundToInt()
        )
        val gapPixel = a4.getPixel(
            a4.width / 2,
            ((frontRect.bottom + backRect.top) * 0.5f).roundToInt()
        )
        assertTrue(Color.blue(frontCenter) > 200 && Color.red(frontCenter) < 30)
        assertTrue(Color.red(backCenter) > 200 && Color.blue(backCenter) < 30)
        assertEquals(Color.WHITE, gapPixel)

        front.recycle()
        back.recycle()
        a4.recycle()
    }

    @Test
    fun `PASSPORT front and back compose proportionally on A4 at 1476x1039 slot scale`() {
        val front = Bitmap.createBitmap(1250, 880, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.GREEN)
        }
        val back = Bitmap.createBitmap(1250, 880, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.MAGENTA)
        }

        val a4 = composer.composeA4Layout(front, back, CaptureMode.PASSPORT)
        assertEquals(IdCardLayoutComposer.A4_WIDTH_PX, a4.width)
        assertEquals(IdCardLayoutComposer.A4_HEIGHT_PX, a4.height)

        val (frontRect, backRect) = composer.computeCardPlacementRects(CaptureMode.PASSPORT)
        assertEquals(IdCardLayoutComposer.PASSPORT_WIDTH_PX.toFloat(), frontRect.width, 0.1f)
        assertEquals(IdCardLayoutComposer.PASSPORT_HEIGHT_PX.toFloat(), frontRect.height, 0.1f)
        assertTrue(frontRect.left > 400f && backRect.bottom < a4.height - 400f)
        assertEquals(Color.WHITE, a4.getPixel(20, 20))

        front.recycle()
        back.recycle()
        a4.recycle()
    }
}
