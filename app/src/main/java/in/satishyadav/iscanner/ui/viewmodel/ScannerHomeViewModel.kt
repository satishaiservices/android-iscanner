package `in`.satishyadav.iscanner.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.satishyadav.iscanner.data.export.DocumentExportEngine
import `in`.satishyadav.iscanner.data.export.ExportFormat
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.data.export.PdfEncryptionLevel
import `in`.satishyadav.iscanner.data.preferences.ScannerSettingsDataSource
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.data.storage.ScanStorageManager
import `in`.satishyadav.iscanner.domain.imaging.IdCaptureSide
import `in`.satishyadav.iscanner.domain.imaging.IdCardLayoutComposer
import `in`.satishyadav.iscanner.domain.imaging.IdCardSessionState
import `in`.satishyadav.iscanner.domain.imaging.OcrTextExtractor
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.imaging.SignatureOverlayPlacement
import `in`.satishyadav.iscanner.domain.model.CameraResolutionPreset
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import `in`.satishyadav.iscanner.domain.model.SavedSignature
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import `in`.satishyadav.iscanner.domain.model.ScannerSettings
import `in`.satishyadav.iscanner.domain.repository.DocumentRepository
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DraftScanPage(
    val id: String = UUID.randomUUID().toString(),
    val rawImagePath: String,
    val initialQuad: List<NormalizedPoint>,
    val confirmedQuad: List<NormalizedPoint>? = null,
    val rotationDegrees: Int = 0
)

sealed interface AppRoute {
    data object Home : AppRoute
    data object CameraScanner : AppRoute
    data object BorderAdjustment : AppRoute
    data class PageStudio(val documentId: String) : AppRoute
}

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class LaunchIntent(val intent: Intent) : UiEvent
}

data class ScannerHomeUiState(
    val route: AppRoute = AppRoute.Home,
    val searchQuery: String = "",
    val documents: List<ScannedDocument> = emptyList(),
    val activeDocument: ScannedDocument? = null,
    val activeDocumentPages: List<ScannedPage> = emptyList(),
    val savedSignatures: List<SavedSignature> = emptyList(),
    val scannerSettings: ScannerSettings = ScannerSettings(),
    val captureMode: CaptureMode = CaptureMode.SINGLE,
    val draftQueue: List<DraftScanPage> = emptyList(),
    val activeDraftIndex: Int = 0,
    val idCardSession: IdCardSessionState = IdCardSessionState(),
    val isProcessing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerHomeViewModel(
    private val appContext: Context,
    private val documentRepository: DocumentRepository,
    private val scannerSettingsDataSource: ScannerSettingsDataSource,
    private val scanStorageManager: ScanStorageManager,
    private val perspectiveWarper: PerspectiveWarper,
    private val idCardLayoutComposer: IdCardLayoutComposer,
    private val ocrTextExtractor: OcrTextExtractor,
    private val documentExportEngine: DocumentExportEngine,
    private val secureDocumentFileProvider: SecureDocumentFileProvider
) : ViewModel() {

    private val routeState = MutableStateFlow<AppRoute>(AppRoute.Home)
    private val searchQuery = MutableStateFlow("")
    private val captureModeState = MutableStateFlow(CaptureMode.SINGLE)
    private val draftQueueState = MutableStateFlow<List<DraftScanPage>>(emptyList())
    private val activeDraftIndexState = MutableStateFlow(0)
    private val idCardSessionState = MutableStateFlow(IdCardSessionState())
    private val isProcessingState = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val documentsFlow = searchQuery.flatMapLatest { query ->
        documentRepository.searchDocuments(query)
    }

    private val activeDocFlow = routeState.flatMapLatest { route ->
        if (route is AppRoute.PageStudio) {
            documentRepository.observeDocument(route.documentId)
        } else {
            flowOf(null)
        }
    }

    private val activePagesFlow = routeState.flatMapLatest { route ->
        if (route is AppRoute.PageStudio) {
            documentRepository.observePages(route.documentId)
        } else {
            flowOf(emptyList())
        }
    }

    private val flowGroupA = combine(
        routeState,
        searchQuery,
        documentsFlow,
        activeDocFlow,
        activePagesFlow
    ) { route, query, docs, activeDoc, activePages ->
        GroupA(route, query, docs, activeDoc, activePages)
    }

    private val flowGroupB = combine(
        documentRepository.observeSignatures(),
        scannerSettingsDataSource.settings,
        captureModeState,
        draftQueueState,
        activeDraftIndexState
    ) { sigs, settings, mode, drafts, draftIdx ->
        GroupB(sigs, settings, mode, drafts, draftIdx)
    }

    val uiState: StateFlow<ScannerHomeUiState> = combine(
        flowGroupA,
        flowGroupB,
        idCardSessionState,
        isProcessingState
    ) { a, b, idSession, busy ->
        ScannerHomeUiState(
            route = a.route,
            searchQuery = a.query,
            documents = a.docs,
            activeDocument = a.activeDoc,
            activeDocumentPages = a.activePages,
            savedSignatures = b.sigs,
            scannerSettings = b.settings,
            captureMode = b.mode,
            draftQueue = b.drafts,
            activeDraftIndex = b.draftIdx,
            idCardSession = idSession,
            isProcessing = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = ScannerHomeUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun navigateToHome() {
        draftQueueState.value = emptyList()
        activeDraftIndexState.value = 0
        idCardSessionState.value = IdCardSessionState(captureMode = captureModeState.value)
        routeState.value = AppRoute.Home
    }

    fun navigateToCamera() {
        draftQueueState.value = emptyList()
        activeDraftIndexState.value = 0
        idCardSessionState.value = IdCardSessionState(captureMode = captureModeState.value)
        routeState.value = AppRoute.CameraScanner
    }

    fun openDocument(document: ScannedDocument) {
        routeState.value = AppRoute.PageStudio(document.id)
    }

    fun selectCaptureMode(mode: CaptureMode) {
        captureModeState.value = mode
        draftQueueState.value = emptyList()
        activeDraftIndexState.value = 0
        idCardSessionState.value = IdCardSessionState(captureMode = mode)
    }

    fun setDefaultQualityTier(tier: ExportQualityTier) {
        viewModelScope.launch { scannerSettingsDataSource.setDefaultQualityTier(tier) }
    }

    fun setCameraResolution(preset: CameraResolutionPreset) {
        viewModelScope.launch { scannerSettingsDataSource.setCameraResolution(preset) }
    }

    fun setShowGridLines(enabled: Boolean) {
        viewModelScope.launch { scannerSettingsDataSource.setShowGridLines(enabled) }
    }

    fun setCaptureSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { scannerSettingsDataSource.setCaptureSoundEnabled(enabled) }
    }

    fun onCameraPhotoCaptured(
        rawImagePath: String,
        detectedQuad: List<NormalizedPoint>,
        autoTilt: Boolean
    ) {
        val mode = captureModeState.value
        val draft = DraftScanPage(
            rawImagePath = rawImagePath,
            initialQuad = if (autoTilt) detectedQuad else perspectiveWarper.fallbackQuad()
        )
        when (mode) {
            CaptureMode.SINGLE, CaptureMode.ID_CARD, CaptureMode.PASSPORT -> {
                draftQueueState.value = listOf(draft)
                activeDraftIndexState.value = 0
                routeState.value = AppRoute.BorderAdjustment
            }

            CaptureMode.BATCH -> {
                draftQueueState.update { it + draft }
                _events.tryEmit(UiEvent.ShowMessage("Added page ${draftQueueState.value.size} to batch"))
            }
        }
    }

    fun finishBatchCapture() {
        if (draftQueueState.value.isNotEmpty()) {
            activeDraftIndexState.value = 0
            routeState.value = AppRoute.BorderAdjustment
        }
    }

    fun onRetakeCurrentBorder() {
        val drafts = draftQueueState.value.toMutableList()
        val idx = activeDraftIndexState.value
        if (idx in drafts.indices) {
            runCatching { File(drafts[idx].rawImagePath).delete() }
            drafts.removeAt(idx)
            draftQueueState.value = drafts
        }
        routeState.value = AppRoute.CameraScanner
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val importedDrafts = withContext(Dispatchers.IO) {
                    val draftDir = File(appContext.cacheDir, "draft_imports").apply { mkdirs() }
                    val results = mutableListOf<DraftScanPage>()

                    uris.forEach { uri ->
                        val mime = appContext.contentResolver.getType(uri).orEmpty()
                        if (mime == "application/pdf") {
                            results += renderPdfUriToDrafts(uri, draftDir)
                        } else {
                            val bmp = perspectiveWarper.decodeNormalizedBitmap(appContext.contentResolver, uri)
                            if (bmp != null) {
                                val outFile = File(draftDir, "imp_${UUID.randomUUID()}.jpg")
                                FileOutputStream(outFile).use { out ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                                }
                                val quad = perspectiveWarper.detectDocumentQuad(bmp)
                                bmp.recycle()
                                results += DraftScanPage(
                                    rawImagePath = outFile.absolutePath,
                                    initialQuad = quad
                                )
                            }
                        }
                    }
                    results
                }

                if (importedDrafts.isEmpty()) {
                    _events.tryEmit(UiEvent.ShowMessage("Could not decode selected media"))
                } else {
                    captureModeState.value = if (importedDrafts.size > 1) CaptureMode.BATCH else CaptureMode.SINGLE
                    draftQueueState.value = importedDrafts
                    activeDraftIndexState.value = 0
                    routeState.value = AppRoute.BorderAdjustment
                }
            } finally {
                isProcessingState.value = false
            }
        }
    }

    fun confirmBorderAdjustment(quad: List<NormalizedPoint>, rotationDegrees: Int) {
        val drafts = draftQueueState.value.toMutableList()
        val idx = activeDraftIndexState.value
        if (idx !in drafts.indices) return

        drafts[idx] = drafts[idx].copy(
            confirmedQuad = quad,
            rotationDegrees = rotationDegrees
        )
        draftQueueState.value = drafts

        val mode = captureModeState.value
        if (mode == CaptureMode.ID_CARD || mode == CaptureMode.PASSPORT) {
            handleIdOrPassportStep(drafts[idx], mode)
            return
        }

        if (idx + 1 < drafts.size) {
            activeDraftIndexState.value = idx + 1
        } else {
            finalizeDraftQueueToDatabase(drafts, mode)
        }
    }

    private fun handleIdOrPassportStep(draft: DraftScanPage, mode: CaptureMode) {
        val currentSession = idCardSessionState.value
        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val croppedPath = withContext(Dispatchers.IO) {
                    val tempDir = File(appContext.cacheDir, "id_sides").apply { mkdirs() }
                    val sideFile = File(tempDir, "side_${UUID.randomUUID()}.jpg")
                    warpDraftToFile(draft, sideFile)
                    sideFile.absolutePath
                }

                if (currentSession.frontImagePath.isNullOrBlank()) {
                    idCardSessionState.value = currentSession.copy(
                        captureMode = mode,
                        currentSide = IdCaptureSide.BACK,
                        frontImagePath = croppedPath
                    )
                    draftQueueState.value = emptyList()
                    routeState.value = AppRoute.CameraScanner
                } else {
                    val frontPath = currentSession.frontImagePath
                    val documentId = UUID.randomUUID().toString()
                    val title = documentRepository.allocateNextDocumentTitle()
                    val now = System.currentTimeMillis()
                    val docDir = scanStorageManager.documentDir(documentId)
                    val a4OutFile = File(docDir, "page_01_a4.jpg")

                    val ocrText = withContext(Dispatchers.IO) {
                        val frontBmp = perspectiveWarper.decodeNormalizedBitmap(frontPath)
                        val backBmp = perspectiveWarper.decodeNormalizedBitmap(croppedPath)
                        if (frontBmp != null && backBmp != null) {
                            val composed = idCardLayoutComposer.composeA4Layout(frontBmp, backBmp, mode)
                            FileOutputStream(a4OutFile).use { out ->
                                composed.compress(Bitmap.CompressFormat.JPEG, 94, out)
                            }
                            frontBmp.recycle()
                            backBmp.recycle()
                            val text = runCatching { ocrTextExtractor.extractText(composed) }.getOrDefault("")
                            composed.recycle()
                            text
                        } else {
                            ""
                        }
                    }

                    val doc = ScannedDocument(
                        id = documentId,
                        title = title,
                        captureMode = mode,
                        pageCount = 1,
                        thumbnailPath = a4OutFile.absolutePath,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                        extractedOcrText = ocrText
                    )
                    val page = ScannedPage(
                        id = UUID.randomUUID().toString(),
                        documentId = documentId,
                        pageOrder = 0,
                        rawImagePath = frontPath,
                        processedImagePath = a4OutFile.absolutePath,
                        cropQuad = draft.confirmedQuad ?: draft.initialQuad,
                        rotationDegrees = 0,
                        filterMode = FilterMode.ORIGINAL,
                        isBlackAndWhite = false,
                        signatureOverlayJson = null
                    )
                    documentRepository.saveDocumentWithPages(doc, listOf(page))
                    idCardSessionState.value = IdCardSessionState(captureMode = mode)
                    draftQueueState.value = emptyList()
                    routeState.value = AppRoute.PageStudio(documentId)
                }
            } finally {
                isProcessingState.value = false
            }
        }
    }

    private fun finalizeDraftQueueToDatabase(drafts: List<DraftScanPage>, mode: CaptureMode) {
        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val documentId = UUID.randomUUID().toString()
                val title = documentRepository.allocateNextDocumentTitle()
                val now = System.currentTimeMillis()
                val docDir = scanStorageManager.documentDir(documentId)

                val (pages, ocrCombined) = withContext(Dispatchers.IO) {
                    val createdPages = mutableListOf<ScannedPage>()
                    val ocrBuilder = StringBuilder()

                    drafts.forEachIndexed { index, draft ->
                        val rawDest = File(docDir, "raw_${index + 1}.jpg")
                        File(draft.rawImagePath).copyTo(rawDest, overwrite = true)

                        val procDest = File(docDir, "proc_${index + 1}.jpg")
                        warpDraftToFile(draft, procDest)

                        val pageText = runCatching {
                            ocrTextExtractor.extractTextFromFile(procDest.absolutePath)
                        }.getOrDefault("")
                        if (pageText.isNotBlank()) {
                            if (ocrBuilder.isNotEmpty()) ocrBuilder.append('\n')
                            ocrBuilder.append(pageText)
                        }

                        createdPages += ScannedPage(
                            id = UUID.randomUUID().toString(),
                            documentId = documentId,
                            pageOrder = index,
                            rawImagePath = rawDest.absolutePath,
                            processedImagePath = procDest.absolutePath,
                            cropQuad = draft.confirmedQuad ?: draft.initialQuad,
                            rotationDegrees = 0,
                            filterMode = FilterMode.ORIGINAL,
                            isBlackAndWhite = false,
                            signatureOverlayJson = null
                        )
                    }
                    createdPages to ocrBuilder.toString()
                }

                val doc = ScannedDocument(
                    id = documentId,
                    title = title,
                    captureMode = mode,
                    pageCount = pages.size,
                    thumbnailPath = pages.firstOrNull()?.processedImagePath.orEmpty(),
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                    extractedOcrText = ocrCombined
                )
                documentRepository.saveDocumentWithPages(doc, pages)
                draftQueueState.value = emptyList()
                routeState.value = AppRoute.PageStudio(documentId)
            } finally {
                isProcessingState.value = false
            }
        }
    }

    private fun warpDraftToFile(draft: DraftScanPage, outFile: File) {
        val decoded = perspectiveWarper.decodeNormalizedBitmap(draft.rawImagePath) ?: return
        val rotated = if (draft.rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(draft.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        val quad = draft.confirmedQuad ?: draft.initialQuad
        val warped = perspectiveWarper.warpPerspective(rotated, quad)
        if (warped !== rotated) rotated.recycle()

        FileOutputStream(outFile).use { out ->
            warped.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }
        warped.recycle()
    }

    private fun renderPdfUriToDrafts(uri: Uri, draftDir: File): List<DraftScanPage> {
        val tempPdf = File(draftDir, "src_${UUID.randomUUID()}.pdf")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
        } ?: return emptyList()

        val drafts = mutableListOf<DraftScanPage>()
        runCatching {
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceIn(600, 2200),
                                (page.height * 2).coerceIn(600, 3100),
                                Bitmap.Config.ARGB_8888
                            ).apply {
                                eraseColor(android.graphics.Color.WHITE)
                                page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                            val outImg = File(draftDir, "pdf_p_${i}_${UUID.randomUUID()}.jpg")
                            FileOutputStream(outImg).use { out ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                            }
                            bmp.recycle()
                            drafts += DraftScanPage(
                                rawImagePath = outImg.absolutePath,
                                initialQuad = perspectiveWarper.fallbackQuad()
                            )
                        }
                    }
                }
            }
        }
        tempPdf.delete()
        return drafts
    }

    fun renameDocument(documentId: String, newTitle: String) {
        viewModelScope.launch { documentRepository.renameDocument(documentId, newTitle) }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch {
            documentRepository.deleteDocument(documentId)
            if ((routeState.value as? AppRoute.PageStudio)?.documentId == documentId) {
                routeState.value = AppRoute.Home
            }
        }
    }

    fun updatePageFilter(pageId: String, filterMode: FilterMode, isBlackAndWhite: Boolean) {
        viewModelScope.launch {
            documentRepository.updatePageFilter(pageId, filterMode, isBlackAndWhite)
        }
    }

    fun saveSignatureAndApply(
        pageId: String,
        name: String,
        strokePathsJson: String,
        colorArgb: Long
    ) {
        viewModelScope.launch {
            val sigId = UUID.randomUUID().toString()
            documentRepository.saveSignature(
                SavedSignature(
                    id = sigId,
                    name = name,
                    strokePathsJson = strokePathsJson,
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            val overlay = SignatureOverlayPlacement(
                signatureId = sigId,
                strokePathsJson = strokePathsJson,
                colorArgb = colorArgb
            )
            documentRepository.updatePageSignatureOverlay(pageId, SignatureCodec.encodeOverlay(overlay))
            _events.tryEmit(UiEvent.ShowMessage("Signature applied to page"))
        }
    }

    fun exportAndShare(
        document: ScannedDocument,
        format: ExportFormat,
        tier: ExportQualityTier,
        password: String?,
        encryptionLevel: PdfEncryptionLevel,
        safUri: Uri? = null
    ) {
        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val pages = withContext(Dispatchers.IO) {
                    documentRepository.observePages(document.id).firstOrNull().orEmpty()
                }
                if (pages.isEmpty()) {
                    _events.tryEmit(UiEvent.ShowMessage("Document has no pages to export"))
                    return@launch
                }

                val result = when (format) {
                    ExportFormat.PDF -> documentExportEngine.exportToPdf(
                        document = document,
                        pages = pages,
                        tier = tier,
                        password = password,
                        encryptionLevel = encryptionLevel,
                        destinationSafUri = safUri
                    )

                    ExportFormat.JPG_SINGLE, ExportFormat.JPG_ZIP -> documentExportEngine.exportToJpgZipOrSingle(
                        document = document,
                        pages = pages,
                        tier = tier,
                        destinationSafUri = safUri
                    )

                    ExportFormat.JPG_GALLERY -> documentExportEngine.exportPagesToGallery(
                        document = document,
                        pages = pages,
                        tier = tier
                    )
                }

                if (format == ExportFormat.JPG_GALLERY || safUri != null) {
                    _events.tryEmit(
                        UiEvent.ShowMessage("Exported ${result.pageCount} page(s) (${result.totalBytes / 1024} KB)")
                    )
                } else {
                    val file = result.cacheFile ?: return@launch
                    val mime = when (result.format) {
                        ExportFormat.PDF -> "application/pdf"
                        ExportFormat.JPG_SINGLE -> "image/jpeg"
                        ExportFormat.JPG_ZIP -> "application/zip"
                        ExportFormat.JPG_GALLERY -> "image/*"
                    }
                    _events.tryEmit(
                        UiEvent.LaunchIntent(
                            secureDocumentFileProvider.createShareIntent(
                                file = file,
                                mimeType = mime,
                                chooserTitle = "Share ${document.title}"
                            )
                        )
                    )
                }
            } catch (t: Throwable) {
                _events.tryEmit(UiEvent.ShowMessage("Export failed: ${t.localizedMessage ?: "unknown error"}"))
            } finally {
                isProcessingState.value = false
            }
        }
    }

    private data class GroupA(
        val route: AppRoute,
        val query: String,
        val docs: List<ScannedDocument>,
        val activeDoc: ScannedDocument?,
        val activePages: List<ScannedPage>
    )

    private data class GroupB(
        val sigs: List<SavedSignature>,
        val settings: ScannerSettings,
        val mode: CaptureMode,
        val drafts: List<DraftScanPage>,
        val draftIdx: Int
    )

    class Factory(
        private val appContext: Context,
        private val documentRepository: DocumentRepository,
        private val scannerSettingsDataSource: ScannerSettingsDataSource,
        private val scanStorageManager: ScanStorageManager,
        private val perspectiveWarper: PerspectiveWarper,
        private val idCardLayoutComposer: IdCardLayoutComposer,
        private val ocrTextExtractor: OcrTextExtractor,
        private val documentExportEngine: DocumentExportEngine,
        private val secureDocumentFileProvider: SecureDocumentFileProvider
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ScannerHomeViewModel::class.java))
            return ScannerHomeViewModel(
                appContext = appContext,
                documentRepository = documentRepository,
                scannerSettingsDataSource = scannerSettingsDataSource,
                scanStorageManager = scanStorageManager,
                perspectiveWarper = perspectiveWarper,
                idCardLayoutComposer = idCardLayoutComposer,
                ocrTextExtractor = ocrTextExtractor,
                documentExportEngine = documentExportEngine,
                secureDocumentFileProvider = secureDocumentFileProvider
            ) as T
        }
    }
}
