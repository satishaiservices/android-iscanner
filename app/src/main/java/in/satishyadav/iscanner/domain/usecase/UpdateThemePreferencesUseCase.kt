package `in`.satishyadav.iscanner.domain.usecase

import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.domain.repository.ThemePreferencesRepository

class UpdateThemePreferencesUseCase(
    private val repository: ThemePreferencesRepository
) {
    suspend fun selectFamily(family: ThemeFamily) {
        repository.setThemeFamily(family)
    }

    suspend fun selectScheduleMode(mode: ThemeScheduleMode) {
        repository.setScheduleMode(mode)
    }
}
