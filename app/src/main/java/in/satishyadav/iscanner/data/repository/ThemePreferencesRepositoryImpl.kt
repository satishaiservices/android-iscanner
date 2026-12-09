package `in`.satishyadav.iscanner.data.repository

import `in`.satishyadav.iscanner.data.preferences.ThemePreferencesDataSource
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.domain.repository.ThemePreferencesRepository
import kotlinx.coroutines.flow.Flow

class ThemePreferencesRepositoryImpl(
    private val dataSource: ThemePreferencesDataSource
) : ThemePreferencesRepository {

    override val preferences: Flow<ThemePreferences> = dataSource.preferences

    override suspend fun setThemeFamily(family: ThemeFamily) {
        dataSource.setThemeFamily(family)
    }

    override suspend fun setScheduleMode(mode: ThemeScheduleMode) {
        dataSource.setScheduleMode(mode)
    }
}
