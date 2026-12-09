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
            secureDocumentFileProvider = appContainer.secureDocumentFileProvider,
            documentRepository = appContainer.documentRepository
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
                    scannerUiState = scannerUiState,
                    secureDocumentFileProvider = appContainer.secureDocumentFileProvider,
                    onSelectThemeFamily = themeViewModel::selectFamily,
                    onSelectScheduleMode = themeViewModel::selectScheduleMode,
                    onCameraPermissionResult = scannerHomeViewModel::onCameraPermissionResult,
                    onDocumentImported = scannerHomeViewModel::onDocumentImported,
                    onDocumentExported = scannerHomeViewModel::onDocumentExported,
                    onSearchQueryChanged = scannerHomeViewModel::onSearchQueryChanged,
                    onCreateDocument = scannerHomeViewModel::createNewDocument,
                    onDeleteDocument = scannerHomeViewModel::deleteDocument
                )
            }
        }
    }
}
