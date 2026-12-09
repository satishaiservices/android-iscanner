package `in`.satishyadav.iscanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.domain.time.DayNightScheduleEvaluator
import `in`.satishyadav.iscanner.domain.usecase.ObserveResolvedThemeUseCase
import `in`.satishyadav.iscanner.domain.usecase.UpdateThemePreferencesUseCase
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
    observeResolvedThemeUseCase: ObserveResolvedThemeUseCase,
    private val updateThemePreferencesUseCase: UpdateThemePreferencesUseCase,
    scheduleEvaluator: DayNightScheduleEvaluator
) : ViewModel() {

    val resolvedTheme: StateFlow<ResolvedTheme> = observeResolvedThemeUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = scheduleEvaluator.resolve(ThemePreferences(), ZonedDateTime.now())
        )

    fun selectFamily(family: ThemeFamily) {
        viewModelScope.launch {
            updateThemePreferencesUseCase.selectFamily(family)
        }
    }

    fun selectScheduleMode(mode: ThemeScheduleMode) {
        viewModelScope.launch {
            updateThemePreferencesUseCase.selectScheduleMode(mode)
        }
    }

    class Factory(
        private val observeResolvedThemeUseCase: ObserveResolvedThemeUseCase,
        private val updateThemePreferencesUseCase: UpdateThemePreferencesUseCase,
        private val scheduleEvaluator: DayNightScheduleEvaluator
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ThemeViewModel::class.java))
            return ThemeViewModel(
                observeResolvedThemeUseCase = observeResolvedThemeUseCase,
                updateThemePreferencesUseCase = updateThemePreferencesUseCase,
                scheduleEvaluator = scheduleEvaluator
            ) as T
        }
    }
}
