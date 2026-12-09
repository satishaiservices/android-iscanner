package `in`.satishyadav.iscanner.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import `in`.satishyadav.iscanner.data.export.ExportFormat
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.data.export.PdfEncryptionLevel
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.CameraResolutionPreset
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.ui.components.AboutDialog
import `in`.satishyadav.iscanner.ui.components.ExportOptionsDialog
import `in`.satishyadav.iscanner.ui.components.UserManualViewerDialog
import `in`.satishyadav.iscanner.ui.viewmodel.AppRoute
import `in`.satishyadav.iscanner.ui.viewmodel.ScannerHomeUiState
import `in`.satishyadav.iscanner.ui.viewmodel.UiEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

private data class PendingSafExport(
    val document: ScannedDocument,
    val format: ExportFormat,
    val tier: ExportQualityTier,
    val password: String?,
    val encryptionLevel: PdfEncryptionLevel
)

@Composable
fun IScannerApp(
    windowSizeClass: WindowSizeClass,
    resolvedTheme: ResolvedTheme,
    uiState: ScannerHomeUiState,
    events: SharedFlow<UiEvent>,
    perspectiveWarper: PerspectiveWarper,
    filterEngine: DocumentFilterEngine,
    secureDocumentFileProvider: SecureDocumentFileProvider,
    onSelectThemeFamily: (ThemeFamily) -> Unit,
    onSelectScheduleMode: (ThemeScheduleMode) -> Unit,
    onSelectDefaultQuality: (ExportQualityTier) -> Unit,
    onUpdateCameraResolution: (CameraResolutionPreset) -> Unit,
    onToggleGridLines: (Boolean) -> Unit,
    onToggleCaptureSound: (Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToCamera: () -> Unit,
    onOpenDocument: (ScannedDocument) -> Unit,
    onSelectCaptureMode: (CaptureMode) -> Unit,
    onPhotoCaptured: (String, List<NormalizedPoint>, Boolean) -> Unit,
    onFinishBatch: () -> Unit,
    onConfirmBorder: (List<NormalizedPoint>, Int) -> Unit,
    onRetakeBorder: () -> Unit,
    onImportUris: (List<Uri>) -> Unit,
    onRenameDocument: (String, String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onUpdatePageFilter: (String, FilterMode, Boolean) -> Unit,
    onApplySignature: (String, String, String, Long) -> Unit,
    onExportAndShare: (ScannedDocument, ExportFormat, ExportQualityTier, String?, PdfEncryptionLevel, Uri?) -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showUserManual by rememberSaveable { mutableStateOf(false) }
    var exportTarget by remember { mutableStateOf<ScannedDocument?>(null) }
    var pendingSafExport by remember { mutableStateOf<PendingSafExport?>(null) }

    val isWideScreen = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val safCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingSafExport
        pendingSafExport = null
        if (uri != null && pending != null) {
            onExportAndShare(
                pending.document,
                pending.format,
                pending.tier,
                pending.password,
                pending.encryptionLevel,
                uri
            )
        }
    }

    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.LaunchIntent -> {
                    runCatching { context.startActivity(event.intent) }
                        .onFailure { snackbarHostState.showSnackbar("No compatible app found") }
                }
            }
        }
    }

    BackHandler(enabled = uiState.route !is AppRoute.Home) {
        when (uiState.route) {
            AppRoute.CameraScanner -> onNavigateToHome()
            AppRoute.BorderAdjustment -> onRetakeBorder()
            is AppRoute.PageStudio -> onNavigateToHome()
            AppRoute.Home -> Unit
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            when (val route = uiState.route) {
                AppRoute.Home -> {
                    S1HomeScreen(
                        documents = uiState.documents,
                        searchQuery = uiState.searchQuery,
                        resolvedTheme = resolvedTheme,
                        defaultQualityTier = uiState.scannerSettings.defaultQualityTier,
                        isWideScreen = isWideScreen,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onCycleThemeMode = {
                            val next = when (resolvedTheme.mode) {
                                ThemeScheduleMode.AUTO -> ThemeScheduleMode.DAY
                                ThemeScheduleMode.DAY -> ThemeScheduleMode.NIGHT
                                ThemeScheduleMode.NIGHT -> ThemeScheduleMode.AUTO
                            }
                            onSelectScheduleMode(next)
                        },
                        onSelectThemeFamily = onSelectThemeFamily,
                        onSelectDefaultQuality = onSelectDefaultQuality,
                        onOpenAbout = { showAboutDialog = true },
                        onOpenUserManual = { showUserManual = true },
                        onOpenDocument = onOpenDocument,
                        onRenameDocument = onRenameDocument,
                        onDeleteDocument = onDeleteDocument,
                        onShareExportDocument = { exportTarget = it },
                        onImportUris = onImportUris,
                        onNavigateToCamera = onNavigateToCamera
                    )
                }

                AppRoute.CameraScanner -> {
                    S2CameraScannerScreen(
                        captureMode = uiState.captureMode,
                        scannerSettings = uiState.scannerSettings,
                        perspectiveWarper = perspectiveWarper,
                        batchThumbnails = uiState.draftQueue.map { it.rawImagePath },
                        idCardSession = uiState.idCardSession,
                        isWideScreen = isWideScreen,
                        onSelectCaptureMode = onSelectCaptureMode,
                        onUpdateResolution = onUpdateCameraResolution,
                        onToggleGridLines = onToggleGridLines,
                        onToggleCaptureSound = onToggleCaptureSound,
                        onPhotoCaptured = onPhotoCaptured,
                        onFinishBatch = onFinishBatch,
                        onBack = onNavigateToHome
                    )
                }

                AppRoute.BorderAdjustment -> {
                    val activeDraft = uiState.draftQueue.getOrNull(uiState.activeDraftIndex)
                    if (activeDraft == null) {
                        LaunchedEffect(Unit) { onNavigateToHome() }
                    } else {
                        val indicator = if (uiState.draftQueue.size > 1) {
                            "Page ${uiState.activeDraftIndex + 1} of ${uiState.draftQueue.size}"
                        } else {
                            null
                        }
                        S3BorderAdjustmentScreen(
                            rawImagePath = activeDraft.rawImagePath,
                            initialQuad = activeDraft.initialQuad,
                            pageIndicator = indicator,
                            perspectiveWarper = perspectiveWarper,
                            isWideScreen = isWideScreen,
                            isProcessing = uiState.isProcessing,
                            onConfirm = onConfirmBorder,
                            onRetake = onRetakeBorder
                        )
                    }
                }

                is AppRoute.PageStudio -> {
                    val doc = uiState.activeDocument
                    if (doc != null) {
                        S4PageStudioScreen(
                            document = doc,
                            pages = uiState.activeDocumentPages,
                            savedSignatures = uiState.savedSignatures,
                            perspectiveWarper = perspectiveWarper,
                            filterEngine = filterEngine,
                            onUpdatePageFilter = onUpdatePageFilter,
                            onApplySignature = onApplySignature,
                            onExportShare = { exportTarget = doc },
                            onOpenAbout = { showAboutDialog = true },
                            onDoneToHome = onNavigateToHome
                        )
                    }
                }
            }
        }
    }

    exportTarget?.let { targetDoc ->
        ExportOptionsDialog(
            document = targetDoc,
            defaultTier = uiState.scannerSettings.defaultQualityTier,
            onExportShare = { fmt, tier, pwd, enc ->
                onExportAndShare(targetDoc, fmt, tier, pwd, enc, null)
            },
            onSaveViaSaf = { fmt, tier, pwd, enc ->
                pendingSafExport = PendingSafExport(targetDoc, fmt, tier, pwd, enc)
                val ext = when (fmt) {
                    ExportFormat.PDF -> "pdf"
                    ExportFormat.JPG_SINGLE -> "jpg"
                    ExportFormat.JPG_ZIP -> "zip"
                    ExportFormat.JPG_GALLERY -> "jpg"
                }
                safCreateDocLauncher.launch("${targetDoc.title}.$ext")
            },
            onDismiss = { exportTarget = null }
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false },
            onOpenUserManual = {
                showAboutDialog = false
                showUserManual = true
            }
        )
    }

    if (showUserManual) {
        UserManualViewerDialog(
            secureDocumentFileProvider = secureDocumentFileProvider,
            onDismiss = { showUserManual = false },
            onLaunchError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}
