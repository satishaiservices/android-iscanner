package `in`.satishyadav.iscanner.domain.usecase

import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.repository.ThemePreferencesRepository
import `in`.satishyadav.iscanner.domain.time.DayNightScheduleEvaluator
import `in`.satishyadav.iscanner.domain.time.TimeChangeSignal
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class ObserveResolvedThemeUseCase(
    private val repository: ThemePreferencesRepository,
    private val timeChangeSignal: TimeChangeSignal,
    private val scheduleEvaluator: DayNightScheduleEvaluator,
    private val clockProvider: () -> ZonedDateTime = { ZonedDateTime.now() }
) {
    operator fun invoke(): Flow<ResolvedTheme> =
        combine(
            repository.preferences,
            timeChangeSignal.observeTimeTransitions()
        ) { prefs, _ ->
            scheduleEvaluator.resolve(prefs, clockProvider())
        }.distinctUntilChanged()
}
