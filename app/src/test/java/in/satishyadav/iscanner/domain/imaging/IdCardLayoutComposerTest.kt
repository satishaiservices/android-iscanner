package `in`.satishyadav.iscanner.domain.imaging

import `in`.satishyadav.iscanner.domain.model.CaptureMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdCardLayoutComposerTest {

    private val composer = IdCardLayoutComposer()

    @Test
    fun `ID_CARD places both cards centered on 2480x3508 A4 at true 1_1 physical scale`() {
        val (front, back) = composer.computeCardPlacementRects(CaptureMode.ID_CARD)

        assertEquals(IdCardLayoutComposer.ID_CARD_WIDTH_PX.toFloat(), front.width, 0.01f)
        assertEquals(IdCardLayoutComposer.ID_CARD_HEIGHT_PX.toFloat(), front.height, 0.01f)
        assertEquals(front.width, back.width, 0.01f)
        assertEquals(front.height, back.height, 0.01f)

        // Centered horizontally inside 2480px A4
        val leftMargin = front.left
        val rightMargin = IdCardLayoutComposer.A4_WIDTH_PX - front.right
        assertEquals(leftMargin, rightMargin, 0.5f)

        // Centered vertically as a pair inside 3508px A4
        val topMargin = front.top
        val bottomMargin = IdCardLayoutComposer.A4_HEIGHT_PX - back.bottom
        assertEquals(topMargin, bottomMargin, 0.5f)
        assertEquals(IdCardLayoutComposer.VERTICAL_CARD_GAP_PX, back.top - front.bottom, 0.01f)
    }

    @Test
    fun `PASSPORT places both spreads at 1476x1039 inside 2480x3508 A4`() {
        val (front, back) = composer.computeCardPlacementRects(CaptureMode.PASSPORT)
        assertEquals(1476f, front.width, 0.01f)
        assertEquals(1039f, front.height, 0.01f)
        assertTrue(front.top > 0f && back.bottom < IdCardLayoutComposer.A4_HEIGHT_PX)
    }

    @Test
    fun `IdCardSessionState guides sequential Front to Back capture`() {
        val initial = IdCardSessionState(captureMode = CaptureMode.ID_CARD)
        assertFalse(initial.isReadyToCompose)
        assertTrue(initial.guidanceLabel.contains("Front"))

        val withFront = initial.copy(frontImagePath = "/tmp/front.jpg", currentSide = IdCaptureSide.BACK)
        assertFalse(withFront.isReadyToCompose)
        assertTrue(withFront.guidanceLabel.contains("Back"))

        val complete = withFront.copy(backImagePath = "/tmp/back.jpg")
        assertTrue(complete.isReadyToCompose)
    }
}
