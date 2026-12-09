package `in`.satishyadav.iscanner

import android.app.Application
import android.content.Context
import `in`.satishyadav.iscanner.data.export.DocumentExportEngine
import `in`.satishyadav.iscanner.data.export.DocumentPrintHelper
import `in`.satishyadav.iscanner.data.imaging.MlKitOcrTextExtractor
import `in`.satishyadav.iscanner.data.local.IScannerDatabase
import `in`.satishyadav.iscanner.data.local.dao.DocumentDao
import `in`.satishyadav.iscanner.data.local.dao.SignatureDao
import `in`.satishyadav.iscanner.data.preferences.ScannerSettingsDataSource
import `in`.satishyadav.iscanner.data.preferences.ThemePreferencesDataSource
import `in`.satishyadav.iscanner.data.repository.DocumentRepositoryImpl
import `in`.satishyadav.iscanner.data.repository.ThemePreferencesRepositoryImpl
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.data.storage.ScanStorageManager
import `in`.satishyadav.iscanner.data.time.SystemTimeChangeObserver
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.IdCardLayoutComposer
import `in`.satishyadav.iscanner.domain.imaging.OcrTextExtractor
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.repository.DocumentRepository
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

    val scannerSettingsDataSource: ScannerSettingsDataSource by lazy {
        ScannerSettingsDataSource(appContext)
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

    val database: IScannerDatabase by lazy {
        IScannerDatabase.create(appContext)
    }

    val documentDao: DocumentDao by lazy {
        database.documentDao()
    }

    val signatureDao: SignatureDao by lazy {
        database.signatureDao()
    }

    val scanStorageManager: ScanStorageManager by lazy {
        ScanStorageManager(appContext)
    }

    val documentRepository: DocumentRepository by lazy {
        DocumentRepositoryImpl(
            database = database,
            documentDao = documentDao,
            signatureDao = signatureDao,
            scanStorageManager = scanStorageManager
        )
    }

    val perspectiveWarper: PerspectiveWarper by lazy {
        PerspectiveWarper()
    }

    val documentFilterEngine: DocumentFilterEngine by lazy {
        DocumentFilterEngine()
    }

    val idCardLayoutComposer: IdCardLayoutComposer by lazy {
        IdCardLayoutComposer()
    }

    val ocrTextExtractor: OcrTextExtractor by lazy {
        MlKitOcrTextExtractor(perspectiveWarper)
    }

    val documentExportEngine: DocumentExportEngine by lazy {
        DocumentExportEngine(
            appContext = appContext,
            secureDocumentFileProvider = secureDocumentFileProvider,
            perspectiveWarper = perspectiveWarper,
            filterEngine = documentFilterEngine
        )
    }

    val documentPrintHelper: DocumentPrintHelper by lazy {
        DocumentPrintHelper(
            perspectiveWarper = perspectiveWarper,
            filterEngine = documentFilterEngine
        )
    }
}

class IScannerApplication : Application() {

    val appContainer: AppContainer by lazy {
        AppContainer(applicationContext)
    }
}
