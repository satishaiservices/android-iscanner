package `in`.satishyadav.iscanner.data.export

import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.imaging.SignatureOverlayPlacement
import `in`.satishyadav.iscanner.domain.imaging.SignaturePoint
import `in`.satishyadav.iscanner.domain.imaging.SignatureStroke
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportQualityTierTest {

    @Test
    fun `three-tier export presets match exact DPI, maxWidthPx, and jpegQuality specification`() {
        assertEquals(100, ExportQualityTier.LOWER.dpiEquivalent)
        assertEquals(1000, ExportQualityTier.LOWER.maxWidthPx)
        assertEquals(45, ExportQualityTier.LOWER.jpegQuality)

        assertEquals(180, ExportQualityTier.MODERATE.dpiEquivalent)
        assertEquals(1650, ExportQualityTier.MODERATE.maxWidthPx)
        assertEquals(75, ExportQualityTier.MODERATE.jpegQuality)

        assertEquals(300, ExportQualityTier.ACTUAL.dpiEquivalent)
        assertEquals(2480, ExportQualityTier.ACTUAL.maxWidthPx)
        assertEquals(95, ExportQualityTier.ACTUAL.jpegQuality)
    }

    @Test
    fun `SignatureCodec roundtrips strokes and placement overlay JSON`() {
        val strokes = listOf(
            SignatureStroke(
                points = listOf(SignaturePoint(0.1f, 0.2f), SignaturePoint(0.8f, 0.6f))
            )
        )
        val strokesJson = SignatureCodec.encodeStrokes(strokes)
        assertEquals(strokes, SignatureCodec.decodeStrokes(strokesJson))

        val overlay = SignatureOverlayPlacement(
            signatureId = "sig-1",
            strokePathsJson = strokesJson,
            centerX = 0.70f,
            centerY = 0.85f,
            widthFraction = 0.30f
        )
        val overlayJson = SignatureCodec.encodeOverlay(overlay)
        assertEquals(overlay, SignatureCodec.decodeOverlay(overlayJson))
    }
}
