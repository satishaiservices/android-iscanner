package `in`.satishyadav.iscanner.ui.screens

import `in`.satishyadav.iscanner.data.sensor.DeviceTiltState
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerScreenMathTest {

    @Test
    fun `rotateQuadCw and rotateQuadCcw preserve corner ordering across 4 turns`() {
        val quad = listOf(
            NormalizedPoint(0.10f, 0.20f),
            NormalizedPoint(0.85f, 0.15f),
            NormalizedPoint(0.90f, 0.85f),
            NormalizedPoint(0.15f, 0.90f)
        )
        val cwOnce = rotateQuadCw(quad)
        val backToOrigin = rotateQuadCcw(cwOnce)
        quad.indices.forEach { i ->
            assertEquals(quad[i].x, backToOrigin[i].x, 1e-5f)
            assertEquals(quad[i].y, backToOrigin[i].y, 1e-5f)
        }

        val fullCircle = rotateQuadCw(rotateQuadCw(rotateQuadCw(rotateQuadCw(quad))))
        quad.indices.forEach { i ->
            assertEquals(quad[i].x, fullCircle[i].x, 1e-5f)
            assertEquals(quad[i].y, fullCircle[i].y, 1e-5f)
        }
    }

    @Test
    fun `DeviceTiltState reports level only when pitch and roll are within 3_5 degrees`() {
        assertTrue(DeviceTiltState(pitchDegrees = 1.2f, rollDegrees = -2.8f).isLevel)
        assertTrue(DeviceTiltState(pitchDegrees = 3.5f, rollDegrees = -3.5f).isLevel)
        assertFalse(DeviceTiltState(pitchDegrees = 4.0f, rollDegrees = 0.0f).isLevel)
        assertFalse(DeviceTiltState(pitchDegrees = 0.0f, rollDegrees = -5.2f).isLevel)
    }
}
