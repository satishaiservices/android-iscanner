package `in`.satishyadav.iscanner.domain.model

data class ScannedDocument(
    val id: String,
    val title: String,
    val captureMode: CaptureMode,
    val pageCount: Int,
    val thumbnailPath: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val extractedOcrText: String
)

data class ScannedPage(
    val id: String,
    val documentId: String,
    val pageOrder: Int,
    val rawImagePath: String,
    val processedImagePath: String,
    val cropQuad: List<NormalizedPoint>,
    val rotationDegrees: Int,
    val filterMode: FilterMode,
    val isBlackAndWhite: Boolean,
    val signatureOverlayJson: String?
)

data class SavedSignature(
    val id: String,
    val name: String,
    val strokePathsJson: String,
    val createdAtEpochMs: Long
)
