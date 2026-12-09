package `in`.satishyadav.iscanner.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.themePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "iscanner_theme_preferences"
)

class ThemePreferencesDataSource(
    private val context: Context
) {
    val preferences: Flow<ThemePreferences> = context.themePreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            ThemePreferences(
                family = ThemeFamily.fromStorageKey(prefs[KEY_THEME_FAMILY]),
                mode = ThemeScheduleMode.fromStorageKey(prefs[KEY_THEME_SCHEDULE_MODE])
            )
        }

    suspend fun setThemeFamily(family: ThemeFamily) {
        context.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_FAMILY] = family.storageKey
        }
    }

    suspend fun setScheduleMode(mode: ThemeScheduleMode) {
        context.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_SCHEDULE_MODE] = mode.storageKey
        }
    }

    private companion object {
        val KEY_THEME_FAMILY = stringPreferencesKey("theme_family")
        val KEY_THEME_SCHEDULE_MODE = stringPreferencesKey("theme_schedule_mode")
    }
}
