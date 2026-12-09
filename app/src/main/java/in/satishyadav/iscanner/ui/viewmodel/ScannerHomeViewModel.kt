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
import `in`.satishyadav.iscanner.domain.model.DefaultExportFormat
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
    val rotationDegrees: Int = 0,
    val warpedPreviewPath: String? = null,
    val filterMode: FilterMode = FilterMode.ORIGINAL,
    val isBlackAndWhite: Boolean = false
)

sealed interface AppRoute {
    data object Home : AppRoute
    data object CameraScanner : AppRoute
    data object BorderAdjustment : AppRoute
    data object FilterStudio : AppRoute
    data class DocumentReview(val documentId: String) : AppRoute
    data class FinalExport(
        val documentId: String,
        val initialFormat: DefaultExportFormat
    ) : AppRoute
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

    // Tracks target document ID during batch saves or S5 -> Add Page append flows.
    private var targetDocumentIdForSession: String? = null

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val documentsFlow = searchQuery.flatMapLatest { query ->
        documentRepository.searchDocuments(query)
    }

    private fun AppRoute.observedDocumentId(): String? = when (this) {
        is AppRoute.DocumentReview -> documentId
        is AppRoute.FinalExport -> documentId
        else -> null
    }

    private val activeDocFlow = routeState.flatMapLatest { route ->
        val docId = route.observedDocumentId()
        if (docId != null) documentRepository.observeDocument(docId) else flowOf(null)
    }

    private val activePagesFlow = routeState.flatMapLatest { route ->
        val docId = route.observedDocumentId()
        if (docId != null) documentRepository.observePages(docId) else flowOf(emptyList())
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
        targetDocumentIdForSession = null
        draftQueueState.value = emptyList()
        activeDraftIndexState.value = 0
        idCardSessionState.value = IdCardSessionState(captureMode = captureModeState.value)
        routeState.value = AppRoute.Home
    }

    fun navigateToCamera(appendToDocumentId: String? = null) {
        targetDocumentIdForSession = appendToDocumentId
        draftQueueState.value = emptyList()
        activeDraftIndexState.value = 0
        if (appendToDocumentId != null) {
            captureModeState.value = CaptureMode.SINGLE
        }
        idCardSessionState.value = IdCardSessionState(captureMode = captureModeState.value)
        routeState.value = AppRoute.CameraScanner
    }

    fun openDocumentReview(documentId: String) {
        targetDocumentIdForSession = null
        routeState.value = AppRoute.DocumentReview(documentId)
    }

    fun navigateToFinalExport(
        documentId: String,
        initialFormat: DefaultExportFormat = uiState.value.scannerSettings.defaultExportFormat
    ) {
        routeState.value = AppRoute.FinalExport(documentId, initialFormat)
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

    fun setDefaultExportFormat(format: DefaultExportFormat) {
        viewModelScope.launch { scannerSettingsDataSource.setDefaultExportFormat(format) }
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

    fun backFromFilterStudioToBorderAdjustment() {
        routeState.value = AppRoute.BorderAdjustment
    }

    fun importUris(uris: List<Uri>, appendToDocumentId: String? = null) {
        if (uris.isEmpty()) return
        targetDocumentIdForSession = appendToDocumentId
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

    /**
     * S3 Confirm: applies perspective warp & rotation, handles ID Card/Passport sequential
     * Front -> Back -> A4 1:1 composition, and advances to S4 Enhancement & Filter Studio.
     */
    fun confirmBorderAdjustment(quad: List<NormalizedPoint>, rotationDegrees: Int) {
        val drafts = draftQueueState.value.toMutableList()
        val idx = activeDraftIndexState.value
        if (idx !in drafts.indices) return

        val updatedDraft = drafts[idx].copy(
            confirmedQuad = quad,
            rotationDegrees = rotationDegrees
        )
        drafts[idx] = updatedDraft
        draftQueueState.value = drafts

        val mode = captureModeState.value
        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val warpedPath = withContext(Dispatchers.IO) {
                    val previewDir = File(appContext.cacheDir, "warped_drafts").apply { mkdirs() }
                    val outFile = File(previewDir, "warped_${UUID.randomUUID()}.jpg")
                    warpDraftToFile(updatedDraft, outFile)
                    outFile.absolutePath
                }

                if (mode == CaptureMode.ID_CARD || mode == CaptureMode.PASSPORT) {
                    val currentSession = idCardSessionState.value
                    if (currentSession.frontImagePath.isNullOrBlank()) {
                        idCardSessionState.value = currentSession.copy(
                            captureMode = mode,
                            currentSide = IdCaptureSide.BACK,
                            frontImagePath = warpedPath
                        )
                        draftQueueState.value = emptyList()
                        routeState.value = AppRoute.CameraScanner
                        return@launch
                    } else {
                        val frontPath = currentSession.frontImagePath
                        val composedA4Path = withContext(Dispatchers.IO) {
                            val previewDir = File(appContext.cacheDir, "warped_drafts").apply { mkdirs() }
                            val a4File = File(previewDir, "a4_${UUID.randomUUID()}.jpg")
                            val frontBmp = perspectiveWarper.decodeNormalizedBitmap(frontPath)
                            val backBmp = perspectiveWarper.decodeNormalizedBitmap(warpedPath)
                            if (frontBmp != null && backBmp != null) {
                                val composed = idCardLayoutComposer.composeA4Layout(frontBmp, backBmp, mode)
                                FileOutputStream(a4File).use { out ->
                                    composed.compress(Bitmap.CompressFormat.JPEG, 94, out)
                                }
                                frontBmp.recycle()
                                backBmp.recycle()
                                composed.recycle()
                            }
                            a4File.absolutePath
                        }
                        drafts[idx] = updatedDraft.copy(warpedPreviewPath = composedA4Path)
                        draftQueueState.value = drafts
                        idCardSessionState.value = IdCardSessionState(captureMode = mode)
                        routeState.value = AppRoute.FilterStudio
                        return@launch
                    }
                }

                drafts[idx] = updatedDraft.copy(warpedPreviewPath = warpedPath)
                draftQueueState.value = drafts
                routeState.value = AppRoute.FilterStudio
            } finally {
                isProcessingState.value = false
            }
        }
    }

    /**
     * S4 Confirm: saves the processed page into the current document in Room (with OCR)
     * and navigates to S5 (or next batch page's S3 if more batch pages remain).
     */
    fun confirmFilterStudio(
        filterMode: FilterMode,
        isBlackAndWhite: Boolean,
        extraRotationDegrees: Int
    ) {
        val drafts = draftQueueState.value.toMutableList()
        val idx = activeDraftIndexState.value
        if (idx !in drafts.indices) return

        val activeDraft = drafts[idx]
        val warpedPath = activeDraft.warpedPreviewPath ?: return

        viewModelScope.launch {
            isProcessingState.value = true
            try {
                val docId = targetDocumentIdForSession ?: UUID.randomUUID().toString()
                targetDocumentIdForSession = docId
                val docDir = scanStorageManager.documentDir(docId)

                val existingDoc = documentRepository.observeDocument(docId).firstOrNull()
                val existingPages = documentRepository.observePages(docId).firstOrNull().orEmpty()
                val nextPageOrder = existingPages.size
                val now = System.currentTimeMillis()

                val rawDest = File(docDir, "raw_${UUID.randomUUID()}.jpg")
                val procDest = File(docDir, "proc_${UUID.randomUUID()}.jpg")

                withContext(Dispatchers.IO) {
                    File(activeDraft.rawImagePath).copyTo(rawDest, overwrite = true)

                    if (extraRotationDegrees == 0) {
                        File(warpedPath).copyTo(procDest, overwrite = true)
                    } else {
                        val decoded = perspectiveWarper.decodeNormalizedBitmap(warpedPath)
                        if (decoded != null) {
                            val m = Matrix().apply { postRotate(extraRotationDegrees.toFloat()) }
                            val rotated = Bitmap.createBitmap(
                                decoded, 0, 0, decoded.width, decoded.height, m, true
                            )
                            if (rotated !== decoded) decoded.recycle()
                            FileOutputStream(procDest).use { out ->
                                rotated.compress(Bitmap.CompressFormat.JPEG, 94, out)
                            }
                            rotated.recycle()
                        } else {
                            File(warpedPath).copyTo(procDest, overwrite = true)
                        }
                    }
                }

                val newPage = ScannedPage(
                    id = UUID.randomUUID().toString(),
                    documentId = docId,
                    pageOrder = nextPageOrder,
                    rawImagePath = rawDest.absolutePath,
                    processedImagePath = procDest.absolutePath,
                    cropQuad = activeDraft.confirmedQuad ?: activeDraft.initialQuad,
                    rotationDegrees = 0,
                    filterMode = filterMode,
                    isBlackAndWhite = isBlackAndWhite,
                    signatureOverlayJson = null
                )

                val combinedPages = existingPages + newPage
                val existingOcr = existingDoc?.extractedOcrText.orEmpty()

                val docToSave = existingDoc?.copy(
                    pageCount = combinedPages.size,
                    thumbnailPath = combinedPages.first().processedImagePath,
                    updatedAtEpochMs = now,
                    extractedOcrText = existingOcr
                ) ?: ScannedDocument(
                    id = docId,
                    title = documentRepository.allocateNextDocumentTitle(),
                    captureMode = captureModeState.value,
                    pageCount = combinedPages.size,
                    thumbnailPath = combinedPages.first().processedImagePath,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                    extractedOcrText = existingOcr
                )

                documentRepository.saveDocumentWithPages(docToSave, combinedPages)

                // Run offline ML Kit OCR asynchronously so S4 -> S5 navigation is instantaneous
                viewModelScope.launch(Dispatchers.IO) {
                    val pageOcr = runCatching {
                        ocrTextExtractor.extractTextFromFile(procDest.absolutePath)
                    }.getOrDefault("")
                    if (pageOcr.isNotBlank()) {
                        val latestDoc = documentRepository.observeDocument(docId).firstOrNull()
                        val merged = listOfNotNull(
                            latestDoc?.extractedOcrText?.takeIf { it.isNotBlank() },
                            pageOcr
                        ).joinToString("\n")
                        documentRepository.updateDocumentOcrText(docId, merged)
                    }
                }

                if (idx + 1 < drafts.size) {
                    activeDraftIndexState.value = idx + 1
                    routeState.value = AppRoute.BorderAdjustment
                } else {
                    draftQueueState.value = emptyList()
                    activeDraftIndexState.value = 0
                    targetDocumentIdForSession = null
                    routeState.value = AppRoute.DocumentReview(docId)
                }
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
            val currentDocId = routeState.value.observedDocumentId()
            if (currentDocId == documentId) {
                routeState.value = AppRoute.Home
            }
        }
    }

    fun reorderPages(documentId: String, orderedPageIds: List<String>) {
        viewModelScope.launch {
            documentRepository.reorderPages(documentId, orderedPageIds)
        }
    }

    fun deletePage(documentId: String, pageId: String) {
        viewModelScope.launch {
            documentRepository.deletePage(documentId, pageId)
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
            _events.tryEmit(UiEvent.ShowMessage("Signature placed on page"))
        }
    }

    fun updatePageSignaturePlacement(pageId: String, overlay: SignatureOverlayPlacement?) {
        viewModelScope.launch {
            val encoded = overlay?.let { SignatureCodec.encodeOverlay(it) }
            documentRepository.updatePageSignatureOverlay(pageId, encoded)
        }
    }

    fun showMessage(message: String) {
        _events.tryEmit(UiEvent.ShowMessage(message))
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
                        UiEvent.ShowMessage("Saved ${result.pageCount} page(s) (${result.totalBytes / 1024} KB)")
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
