package `in`.satishyadav.iscanner.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import java.util.UUID

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["updatedAtEpochMs"]),
        Index(value = ["title"]),
        Index(value = ["extractedOcrText"])
    ]
)
data class ScannedDocumentEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val captureMode: CaptureMode = CaptureMode.SINGLE,
    val pageCount: Int = 0,
    val thumbnailPath: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val extractedOcrText: String = ""
)
