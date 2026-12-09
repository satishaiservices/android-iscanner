package `in`.satishyadav.iscanner.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.domain.model.CameraResolutionPreset
import `in`.satishyadav.iscanner.domain.model.DefaultExportFormat
import `in`.satishyadav.iscanner.domain.model.ScannerSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.scannerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "iscanner_scanner_settings"
)

class ScannerSettingsDataSource(
    private val context: Context
) {
    val settings: Flow<ScannerSettings> = context.scannerSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            ScannerSettings(
                defaultQualityTier = ExportQualityTier.entries.firstOrNull {
                    it.name == prefs[KEY_DEFAULT_QUALITY]
                } ?: ExportQualityTier.MODERATE,
                defaultExportFormat = DefaultExportFormat.fromStorageKey(prefs[KEY_DEFAULT_FORMAT]),
                cameraResolution = CameraResolutionPreset.fromStorageKey(prefs[KEY_CAMERA_RESOLUTION]),
                showGridLines = prefs[KEY_SHOW_GRID] ?: true,
                captureSoundEnabled = prefs[KEY_CAPTURE_SOUND] ?: true
            )
        }

    suspend fun setDefaultQualityTier(tier: ExportQualityTier) {
        context.scannerSettingsDataStore.edit { it[KEY_DEFAULT_QUALITY] = tier.name }
    }

    suspend fun setDefaultExportFormat(format: DefaultExportFormat) {
        context.scannerSettingsDataStore.edit { it[KEY_DEFAULT_FORMAT] = format.name }
    }

    suspend fun setCameraResolution(preset: CameraResolutionPreset) {
        context.scannerSettingsDataStore.edit { it[KEY_CAMERA_RESOLUTION] = preset.name }
    }

    suspend fun setShowGridLines(enabled: Boolean) {
        context.scannerSettingsDataStore.edit { it[KEY_SHOW_GRID] = enabled }
    }

    suspend fun setCaptureSoundEnabled(enabled: Boolean) {
        context.scannerSettingsDataStore.edit { it[KEY_CAPTURE_SOUND] = enabled }
    }

    private companion object {
        val KEY_DEFAULT_QUALITY = stringPreferencesKey("default_quality_tier")
        val KEY_DEFAULT_FORMAT = stringPreferencesKey("default_export_format")
        val KEY_CAMERA_RESOLUTION = stringPreferencesKey("camera_resolution")
        val KEY_SHOW_GRID = booleanPreferencesKey("show_grid_lines")
        val KEY_CAPTURE_SOUND = booleanPreferencesKey("capture_sound_enabled")
    }
}
