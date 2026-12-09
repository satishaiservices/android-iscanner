package `in`.satishyadav.iscanner.domain.repository

import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import kotlinx.coroutines.flow.Flow

interface ThemePreferencesRepository {
    val preferences: Flow<ThemePreferences>
    suspend fun setThemeFamily(family: ThemeFamily)
    suspend fun setScheduleMode(mode: ThemeScheduleMode)
}
