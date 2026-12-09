package `in`.satishyadav.iscanner.domain.model

import `in`.satishyadav.iscanner.data.export.ExportQualityTier

enum class CameraResolutionPreset(val label: String, val targetShortSidePx: Int) {
    HIGH("High", 1920),
    MEDIUM("Medium", 1280),
    STANDARD("Standard", 960);

    companion object {
        fun fromStorageKey(key: String?): CameraResolutionPreset =
            entries.firstOrNull { it.name == key } ?: HIGH
    }
}

enum class DefaultExportFormat(val label: String) {
    PDF("PDF"),
    JPEG("JPEG");

    companion object {
        fun fromStorageKey(key: String?): DefaultExportFormat =
            entries.firstOrNull { it.name == key } ?: PDF
    }
}

data class ScannerSettings(
    val defaultQualityTier: ExportQualityTier = ExportQualityTier.MODERATE,
    val defaultExportFormat: DefaultExportFormat = DefaultExportFormat.PDF,
    val cameraResolution: CameraResolutionPreset = CameraResolutionPreset.HIGH,
    val showGridLines: Boolean = true,
    val captureSoundEnabled: Boolean = true
)
