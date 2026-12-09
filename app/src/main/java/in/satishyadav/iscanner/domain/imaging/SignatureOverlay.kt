package `in`.satishyadav.iscanner.domain.imaging

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SignaturePoint(
    val x: Float,
    val y: Float
)

@Serializable
data class SignatureStroke(
    val points: List<SignaturePoint>,
    val strokeWidthFraction: Float = 0.014f
)

@Serializable
data class SignatureOverlayPlacement(
    val signatureId: String,
    val strokePathsJson: String,
    val centerX: Float = 0.74f,
    val centerY: Float = 0.84f,
    val widthFraction: Float = 0.28f,
    val colorArgb: Long = 0xFF18110D
)

object SignatureCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeStrokes(strokes: List<SignatureStroke>): String = json.encodeToString(strokes)

    fun decodeStrokes(rawJson: String): List<SignatureStroke> =
        runCatching { json.decodeFromString<List<SignatureStroke>>(rawJson) }
            .getOrDefault(emptyList())

    fun encodeOverlay(overlay: SignatureOverlayPlacement): String = json.encodeToString(overlay)

    fun decodeOverlay(rawJson: String?): SignatureOverlayPlacement? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<SignatureOverlayPlacement>(rawJson) }.getOrNull()
    }
}

/**
 * Renders smooth quadratic Bezier signature strokes onto an Android Canvas for S5 preview and export.
 */
object SignatureBitmapRenderer {

    fun drawOverlayOnCanvas(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        overlay: SignatureOverlayPlacement
    ) {
        val strokes = SignatureCodec.decodeStrokes(overlay.strokePathsJson)
        if (strokes.isEmpty()) return

        val boxWidth = pageWidth * overlay.widthFraction.coerceIn(0.08f, 0.90f)
        val boxHeight = boxWidth * 0.45f
        val left = pageWidth * overlay.centerX.coerceIn(0.05f, 0.95f) - boxWidth * 0.5f
        val top = pageHeight * overlay.centerY.coerceIn(0.05f, 0.95f) - boxHeight * 0.5f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = overlay.colorArgb.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        strokes.forEach { stroke ->
            val pts = stroke.points
            if (pts.isEmpty()) return@forEach
            paint.strokeWidth = (boxWidth * stroke.strokeWidthFraction).coerceAtLeast(2f)

            val path = Path()
            val firstX = left + pts.first().x * boxWidth
            val firstY = top + pts.first().y * boxHeight
            path.moveTo(firstX, firstY)

            if (pts.size == 1) {
                path.lineTo(firstX + 0.1f, firstY + 0.1f)
            } else {
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val prevX = left + prev.x * boxWidth
                    val prevY = top + prev.y * boxHeight
                    val currX = left + curr.x * boxWidth
                    val currY = top + curr.y * boxHeight
                    val midX = (prevX + currX) * 0.5f
                    val midY = (prevY + currY) * 0.5f
                    path.quadTo(prevX, prevY, midX, midY)
                }
                val last = pts.last()
                path.lineTo(left + last.x * boxWidth, top + last.y * boxHeight)
            }
            canvas.drawPath(path, paint)
        }
    }
}
