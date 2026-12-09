package `in`.satishyadav.iscanner

import android.app.Application
import android.content.Context
import `in`.satishyadav.iscanner.data.preferences.ThemePreferencesDataSource
import `in`.satishyadav.iscanner.data.repository.ThemePreferencesRepositoryImpl
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.data.time.SystemTimeChangeObserver
import `in`.satishyadav.iscanner.domain.repository.ThemePreferencesRepository
import `in`.satishyadav.iscanner.domain.time.DayNightScheduleEvaluator
import `in`.satishyadav.iscanner.domain.time.TimeChangeSignal
import `in`.satishyadav.iscanner.domain.usecase.ObserveResolvedThemeUseCase
import `in`.satishyadav.iscanner.domain.usecase.UpdateThemePreferencesUseCase

/**
 * Manual lazy dependency injection container for iScanner.
 */
class AppContainer(appContext: Context) {

    val dayNightScheduleEvaluator: DayNightScheduleEvaluator by lazy {
        DayNightScheduleEvaluator()
    }

    private val themePreferencesDataSource: ThemePreferencesDataSource by lazy {
        ThemePreferencesDataSource(appContext)
    }

    val themePreferencesRepository: ThemePreferencesRepository by lazy {
        ThemePreferencesRepositoryImpl(themePreferencesDataSource)
    }

    val timeChangeSignal: TimeChangeSignal by lazy {
        SystemTimeChangeObserver(
            appContext = appContext,
            scheduleEvaluator = dayNightScheduleEvaluator
        )
    }

    val observeResolvedThemeUseCase: ObserveResolvedThemeUseCase by lazy {
        ObserveResolvedThemeUseCase(
            repository = themePreferencesRepository,
            timeChangeSignal = timeChangeSignal,
            scheduleEvaluator = dayNightScheduleEvaluator
        )
    }

    val updateThemePreferencesUseCase: UpdateThemePreferencesUseCase by lazy {
        UpdateThemePreferencesUseCase(themePreferencesRepository)
    }

    val secureDocumentFileProvider: SecureDocumentFileProvider by lazy {
        SecureDocumentFileProvider(appContext)
    }
}

class IScannerApplication : Application() {

    val appContainer: AppContainer by lazy {
        AppContainer(applicationContext)
    }
}
