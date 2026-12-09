package `in`.satishyadav.iscanner.domain.model

import kotlinx.serialization.Serializable

/**
 * Local offline metadata record for scanned documents stored in app-private storage.
 */
@Serializable
data class DocumentMetadata(
    val id: String,
    val title: String,
    val pageCount: Int,
    val mimeType: String,
    val relativePath: String,
    val createdAtEpochMillis: Long
)
