package `in`.satishyadav.iscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.satishyadav.iscanner.ui.screens.IScannerApp
import `in`.satishyadav.iscanner.ui.theme.IScannerTheme
import `in`.satishyadav.iscanner.ui.viewmodel.ScannerHomeViewModel
import `in`.satishyadav.iscanner.ui.viewmodel.ThemeViewModel

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as IScannerApplication).appContainer

    private val themeViewModel: ThemeViewModel by viewModels {
        ThemeViewModel.Factory(
            observeResolvedThemeUseCase = appContainer.observeResolvedThemeUseCase,
            updateThemePreferencesUseCase = appContainer.updateThemePreferencesUseCase,
            scheduleEvaluator = appContainer.dayNightScheduleEvaluator
        )
    }

    private val scannerHomeViewModel: ScannerHomeViewModel by viewModels {
        ScannerHomeViewModel.Factory(
            appContext = applicationContext,
            documentRepository = appContainer.documentRepository,
            scannerSettingsDataSource = appContainer.scannerSettingsDataSource,
            scanStorageManager = appContainer.scanStorageManager,
            perspectiveWarper = appContainer.perspectiveWarper,
            idCardLayoutComposer = appContainer.idCardLayoutComposer,
            ocrTextExtractor = appContainer.ocrTextExtractor,
            documentExportEngine = appContainer.documentExportEngine,
            secureDocumentFileProvider = appContainer.secureDocumentFileProvider
        )
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val resolvedTheme by themeViewModel.resolvedTheme.collectAsStateWithLifecycle()
            val scannerUiState by scannerHomeViewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)

            IScannerTheme(resolvedTheme = resolvedTheme) {
                IScannerApp(
                    windowSizeClass = windowSizeClass,
                    resolvedTheme = resolvedTheme,
                    uiState = scannerUiState,
                    events = scannerHomeViewModel.events,
                    perspectiveWarper = appContainer.perspectiveWarper,
                    filterEngine = appContainer.documentFilterEngine,
                    documentExportEngine = appContainer.documentExportEngine,
                    documentPrintHelper = appContainer.documentPrintHelper,
                    secureDocumentFileProvider = appContainer.secureDocumentFileProvider,
                    onSelectThemeFamily = themeViewModel::selectFamily,
                    onSelectScheduleMode = themeViewModel::selectScheduleMode,
                    onSelectDefaultQuality = scannerHomeViewModel::setDefaultQualityTier,
                    onSelectDefaultFormat = scannerHomeViewModel::setDefaultExportFormat,
                    onUpdateCameraResolution = scannerHomeViewModel::setCameraResolution,
                    onToggleGridLines = scannerHomeViewModel::setShowGridLines,
                    onToggleCaptureSound = scannerHomeViewModel::setCaptureSoundEnabled,
                    onSearchQueryChanged = scannerHomeViewModel::onSearchQueryChanged,
                    onNavigateToHome = scannerHomeViewModel::navigateToHome,
                    onNavigateToCamera = scannerHomeViewModel::navigateToCamera,
                    onOpenDocumentReview = scannerHomeViewModel::openDocumentReview,
                    onNavigateToFinalExport = scannerHomeViewModel::navigateToFinalExport,
                    onSelectCaptureMode = scannerHomeViewModel::selectCaptureMode,
                    onPhotoCaptured = scannerHomeViewModel::onCameraPhotoCaptured,
                    onFinishBatch = scannerHomeViewModel::finishBatchCapture,
                    onConfirmBorder = scannerHomeViewModel::confirmBorderAdjustment,
                    onRetakeBorder = scannerHomeViewModel::onRetakeCurrentBorder,
                    onBackFromFilterToBorder = scannerHomeViewModel::backFromFilterStudioToBorderAdjustment,
                    onConfirmFilter = scannerHomeViewModel::confirmFilterStudio,
                    onImportUris = scannerHomeViewModel::importUris,
                    onRenameDocument = scannerHomeViewModel::renameDocument,
                    onDeleteDocument = scannerHomeViewModel::deleteDocument,
                    onReorderPages = scannerHomeViewModel::reorderPages,
                    onDeletePage = scannerHomeViewModel::deletePage,
                    onApplySignature = scannerHomeViewModel::saveSignatureAndApply,
                    onUpdatePageSignaturePlacement = scannerHomeViewModel::updatePageSignaturePlacement,
                    onExportAndShare = scannerHomeViewModel::exportAndShare,
                    onShowMessage = scannerHomeViewModel::showMessage
                )
            }
        }
    }
}
