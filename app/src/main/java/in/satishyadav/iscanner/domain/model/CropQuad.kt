package `in`.satishyadav.iscanner.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Normalized [0f..1f] coordinate for a document corner quad.
 */
@Serializable
data class NormalizedPoint(
    val x: Float,
    val y: Float
) {
    init {
        require(x in 0f..1f) { "Normalized x must be in 0..1, was $x" }
        require(y in 0f..1f) { "Normalized y must be in 0..1, was $y" }
    }
}

object CropQuadCodec {
    private val json = Json { ignoreUnknownKeys = true }

    val DEFAULT_QUAD: List<NormalizedPoint> = listOf(
        NormalizedPoint(0f, 0f),
        NormalizedPoint(1f, 0f),
        NormalizedPoint(1f, 1f),
        NormalizedPoint(0f, 1f)
    )

    fun encode(points: List<NormalizedPoint>): String {
        require(points.size == 4) { "Crop quad must contain exactly 4 corner coordinates" }
        return json.encodeToString(points)
    }

    fun decode(rawJson: String): List<NormalizedPoint> =
        runCatching {
            val decoded = json.decodeFromString<List<NormalizedPoint>>(rawJson)
            if (decoded.size == 4) decoded else DEFAULT_QUAD
        }.getOrDefault(DEFAULT_QUAD)
}
