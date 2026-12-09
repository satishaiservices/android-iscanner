package `in`.satishyadav.iscanner.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "signatures",
    indices = [
        Index(value = ["createdAtEpochMs"])
    ]
)
data class SavedSignatureEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val strokePathsJson: String,
    val createdAtEpochMs: Long
)
