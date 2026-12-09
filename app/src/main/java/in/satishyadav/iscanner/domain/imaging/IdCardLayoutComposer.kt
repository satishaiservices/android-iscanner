package `in`.satishyadav.iscanner.domain.imaging

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import kotlin.math.min
import kotlin.math.roundToInt

enum class IdCaptureSide {
    FRONT,
    BACK
}

data class IdCardSessionState(
    val captureMode: CaptureMode = CaptureMode.ID_CARD,
    val currentSide: IdCaptureSide = IdCaptureSide.FRONT,
    val frontImagePath: String? = null,
    val backImagePath: String? = null
) {
    val isReadyToCompose: Boolean
        get() = !frontImagePath.isNullOrBlank() && !backImagePath.isNullOrBlank()

    val guidanceLabel: String
        get() = when {
            frontImagePath.isNullOrBlank() -> "Capture Front Side of ${modeTitle()}"
            backImagePath.isNullOrBlank() -> "Now Capture Back Side of ${modeTitle()}"
            else -> "Both sides captured — ready for A4 1:1 layout"
        }

    private fun modeTitle(): String = when (captureMode) {
        CaptureMode.PASSPORT -> "Passport"
        else -> "ID Card"
    }
}

data class CardPlacementRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * Option A ID Card & Passport A4 Layout Composer:
 * Places Front and Back sides vertically centered on a standard white A4 canvas (2480 x 3508 px at 300 DPI)
 * scaled to true 1:1 physical card dimensions with crisp 1dp border hairlines.
 */
class IdCardLayoutComposer {

    fun computeCardPlacementRects(
        captureMode: CaptureMode
    ): Pair<CardPlacementRect, CardPlacementRect> {
        val (cardW, cardH) = when (captureMode) {
            CaptureMode.PASSPORT -> PASSPORT_WIDTH_PX.toFloat() to PASSPORT_HEIGHT_PX.toFloat()
            else -> ID_CARD_WIDTH_PX.toFloat() to ID_CARD_HEIGHT_PX.toFloat()
        }

        val totalBlockHeight = cardH * 2f + VERTICAL_CARD_GAP_PX
        val startTop = (A4_HEIGHT_PX - totalBlockHeight) * 0.5f
        val left = (A4_WIDTH_PX - cardW) * 0.5f

        val frontRect = CardPlacementRect(
            left = left,
            top = startTop,
            right = left + cardW,
            bottom = startTop + cardH
        )
        val backTop = frontRect.bottom + VERTICAL_CARD_GAP_PX
        val backRect = CardPlacementRect(
            left = left,
            top = backTop,
            right = left + cardW,
            bottom = backTop + cardH
        )
        return frontRect to backRect
    }

    fun composeA4Layout(
        frontBitmap: Bitmap,
        backBitmap: Bitmap,
        captureMode: CaptureMode
    ): Bitmap {
        val canvasBitmap = Bitmap.createBitmap(A4_WIDTH_PX, A4_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(Color.WHITE)

        val (frontTarget, backTarget) = computeCardPlacementRects(captureMode)
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = HAIRLINE_STROKE_PX
            color = BORDER_HAIRLINE_COLOR
        }

        drawFittedCard(canvas, frontBitmap, frontTarget, bitmapPaint, borderPaint)
        drawFittedCard(canvas, backBitmap, backTarget, bitmapPaint, borderPaint)

        return canvasBitmap
    }

    private fun drawFittedCard(
        canvas: Canvas,
        bitmap: Bitmap,
        targetSlot: CardPlacementRect,
        bitmapPaint: Paint,
        borderPaint: Paint
    ) {
        val scale = min(
            targetSlot.width / bitmap.width.coerceAtLeast(1),
            targetSlot.height / bitmap.height.coerceAtLeast(1)
        )
        val drawW = (bitmap.width * scale).roundToInt().toFloat()
        val drawH = (bitmap.height * scale).roundToInt().toFloat()
        val drawLeft = targetSlot.left + (targetSlot.width - drawW) * 0.5f
        val drawTop = targetSlot.top + (targetSlot.height - drawH) * 0.5f
        val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)

        canvas.drawBitmap(bitmap, null, destRect, bitmapPaint)
        canvas.drawRect(destRect, borderPaint)
    }

    companion object {
        const val A4_WIDTH_PX = 2480
        const val A4_HEIGHT_PX = 3508

        // True 1:1 physical dimensions at 300 DPI (300 / 25.4 = 11.811 px/mm):
        // ISO/IEC 7810 ID-1 Card: 85.60mm x 53.98mm -> 1011 x 638 px
        const val ID_CARD_WIDTH_PX = 1011
        const val ID_CARD_HEIGHT_PX = 638

        // Passport ID page: 125.0mm x 88.0mm -> 1476 x 1039 px
        const val PASSPORT_WIDTH_PX = 1476
        const val PASSPORT_HEIGHT_PX = 1039

        const val VERTICAL_CARD_GAP_PX = 220f
        const val HAIRLINE_STROKE_PX = 3f // ~1dp hairline at 300 DPI
        const val BORDER_HAIRLINE_COLOR = 0xFFB8ACA0.toInt()
    }
}
