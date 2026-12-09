package `in`.satishyadav.iscanner.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import `in`.satishyadav.iscanner.domain.model.CropQuadCodec
import `in`.satishyadav.iscanner.domain.model.FilterMode
import java.util.UUID

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = ScannedDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["documentId", "pageOrder"])
    ]
)
data class ScannedPageEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val documentId: String,
    val pageOrder: Int,
    val rawImagePath: String,
    val processedImagePath: String,
    val cropQuadJson: String = CropQuadCodec.encode(CropQuadCodec.DEFAULT_QUAD),
    val rotationDegrees: Int = 0,
    val filterMode: FilterMode = FilterMode.ORIGINAL,
    val isBlackAndWhite: Boolean = false,
    val signatureOverlayJson: String? = null
) {
    init {
        require(rotationDegrees in VALID_ROTATIONS) {
            "rotationDegrees must be one of 0, 90, 180, 270; was $rotationDegrees"
        }
    }

    companion object {
        val VALID_ROTATIONS = setOf(0, 90, 180, 270)
    }
}
