package `in`.satishyadav.iscanner.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.data.export.DocumentPrintHelper
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.imaging.SignatureOverlayPlacement
import `in`.satishyadav.iscanner.domain.model.DefaultExportFormat
import `in`.satishyadav.iscanner.domain.model.SavedSignature
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import `in`.satishyadav.iscanner.ui.components.RenameDocumentDialog
import `in`.satishyadav.iscanner.ui.components.SignaturePadDialog
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S5DocumentReviewScreen(
    document: ScannedDocument,
    pages: List<ScannedPage>,
    savedSignatures: List<SavedSignature>,
    defaultExportFormat: DefaultExportFormat,
    perspectiveWarper: PerspectiveWarper,
    filterEngine: DocumentFilterEngine,
    printHelper: DocumentPrintHelper,
    isWideScreen: Boolean,
    onBackToHome: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onQuickPdfExport: () -> Unit,
    onNavigateToShareS6: () -> Unit,
    onAddPageViaCamera: () -> Unit,
    onImportPagesToDocument: (List<Uri>) -> Unit,
    onReorderPages: (List<String>) -> Unit,
    onDeletePage: (String) -> Unit,
    onSaveAndApplySignature: (pageId: String, name: String, strokePathsJson: String, colorArgb: Long) -> Unit,
    onUpdatePageSignaturePlacement: (pageId: String, overlay: SignatureOverlayPlacement?) -> Unit,
    onSaveToGallery: () -> Unit,
    onSaveToStorageSaf: () -> Unit,
    onSelectDefaultFormat: (DefaultExportFormat) -> Unit,
    onCopyOcrFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    val activePage = pages.getOrNull(pagerState.currentPage)

    var showRenameDialog by remember { mutableStateOf(false) }
    var showTopOverflowMenu by remember { mutableStateOf(false) }
    var showBottomOverflowMenu by remember { mutableStateOf(false) }
    var showAddPageSheet by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showOcrDialog by remember { mutableStateOf(false) }
    var showDefaultFormatDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) onImportPagesToDocument(uris)
    }

    val openDocsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportPagesToDocument(uris)
    }

    @Composable
    fun SettingsOverflowDropdown(
        expanded: Boolean,
        onDismiss: () -> Unit
    ) {
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text("Print") },
                leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null) },
                onClick = {
                    onDismiss()
                    context.findActivity()?.let { activity ->
                        printHelper.printDocument(activity, document, pages)
                    }
                }
            )
            DropdownMenuItem(
                text = { Text("Save to Gallery") },
                leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onSaveToGallery()
                }
            )
            DropdownMenuItem(
                text = { Text("Save to Storage") },
                leadingIcon = { Icon(Icons.Outlined.SaveAlt, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onSaveToStorageSaf()
                }
            )
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onNavigateToShareS6()
                }
            )
            DropdownMenuItem(
                text = { Text("Select Default Format (${defaultExportFormat.label})") },
                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                onClick = {
                    onDismiss()
                    showDefaultFormatDialog = true
                }
            )
            DropdownMenuItem(
                text = { Text("Add E-Signature") },
                leadingIcon = { Icon(Icons.Outlined.Draw, contentDescription = null) },
                onClick = {
                    onDismiss()
                    if (activePage != null) showSignaturePad = true
                }
            )
            DropdownMenuItem(
                text = { Text("View OCR Text") },
                leadingIcon = { Icon(Icons.Outlined.TextSnippet, contentDescription = null) },
                onClick = {
                    onDismiss()
                    showOcrDialog = true
                }
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackToHome) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to My Docs"
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showRenameDialog = true }
                    ) {
                        Text(
                            text = document.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Rename document",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                actions = {
                    // Quick "PDF" button
                    FilledTonalButton(
                        onClick = onQuickPdfExport,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }

                    Box {
                        IconButton(onClick = { showTopOverflowMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Document options")
                        }
                        SettingsOverflowDropdown(
                            expanded = showTopOverflowMenu,
                            onDismiss = { showTopOverflowMenu = false }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!isWideScreen) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showAddPageSheet = true }) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = "Add Page"
                            )
                        }
                        IconButton(onClick = onNavigateToShareS6) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share"
                            )
                        }
                        Box {
                            IconButton(onClick = { showBottomOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "More Actions"
                                )
                            }
                            SettingsOverflowDropdown(
                                expanded = showBottomOverflowMenu,
                                onDismiss = { showBottomOverflowMenu = false }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Quick Signature scale / OCR pills above pager
                if (activePage != null) {
                    val activeOverlay = SignatureCodec.decodeOverlay(activePage.signatureOverlayJson)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Page ${pagerState.currentPage + 1} of ${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showSignaturePad = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (activeOverlay == null) "Sign" else "Edit Sign",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { showOcrDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Outlined.TextSnippet, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("OCR", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // HorizontalPager Page Viewer
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    if (pages.isEmpty()) {
                        Text(
                            text = "No pages remaining in ${document.title}. Tap Add Page to scan or import.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIdx ->
                            val page = pages[pageIdx]
                            PageReviewCanvas(
                                page = page,
                                perspectiveWarper = perspectiveWarper,
                                filterEngine = filterEngine,
                                onUpdateSignaturePlacement = { updatedOverlay ->
                                    onUpdatePageSignaturePlacement(page.id, updatedOverlay)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Portrait bottom thumbnail strip
                if (!isWideScreen && pages.isNotEmpty()) {
                    PageThumbnailStrip(
                        pages = pages,
                        activeIndex = pagerState.currentPage,
                        vertical = false,
                        onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                        onMovePage = { fromIdx, toIdx ->
                            val mutableIds = pages.map { it.id }.toMutableList()
                            if (fromIdx in mutableIds.indices && toIdx in mutableIds.indices) {
                                val moved = mutableIds.removeAt(fromIdx)
                                mutableIds.add(toIdx, moved)
                                onReorderPages(mutableIds)
                                scope.launch { pagerState.animateScrollToPage(toIdx) }
                            }
                        },
                        onDeletePage = { pageId -> onDeletePage(pageId) }
                    )
                }
            }

            // Landscape right pane: vertical thumbnail strip + side action bar
            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxHeight()) {
                    if (pages.isNotEmpty()) {
                        PageThumbnailStrip(
                            pages = pages,
                            activeIndex = pagerState.currentPage,
                            vertical = true,
                            onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                            onMovePage = { fromIdx, toIdx ->
                                val mutableIds = pages.map { it.id }.toMutableList()
                                if (fromIdx in mutableIds.indices && toIdx in mutableIds.indices) {
                                    val moved = mutableIds.removeAt(fromIdx)
                                    mutableIds.add(toIdx, moved)
                                    onReorderPages(mutableIds)
                                    scope.launch { pagerState.animateScrollToPage(toIdx) }
                                }
                            },
                            onDeletePage = { pageId -> onDeletePage(pageId) }
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(84.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(vertical = 16.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            IconButton(onClick = { showAddPageSheet = true }) {
                                Icon(Icons.Outlined.AddAPhoto, contentDescription = "Add Page")
                            }
                            IconButton(onClick = onNavigateToShareS6) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share")
                            }
                            Box {
                                IconButton(onClick = { showBottomOverflowMenu = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "More Actions")
                                }
                                SettingsOverflowDropdown(
                                    expanded = showBottomOverflowMenu,
                                    onDismiss = { showBottomOverflowMenu = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        RenameDocumentDialog(
            currentTitle = document.title,
            onConfirm = onRenameDocument,
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showAddPageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddPageSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Append Page to ${document.title}", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = {
                        showAddPageSheet = false
                        onAddPageViaCamera()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan New Page (Camera)")
                }
                OutlinedButton(
                    onClick = {
                        showAddPageSheet = false
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Photos (Gallery)")
                }
                OutlinedButton(
                    onClick = {
                        showAddPageSheet = false
                        openDocsLauncher.launch(arrayOf("image/*", "application/pdf"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Image / PDF (SAF)")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSignaturePad && activePage != null) {
        SignaturePadDialog(
            savedSignatures = savedSignatures,
            onDismiss = { showSignaturePad = false },
            onSaveAndApply = { name, json, colorArgb ->
                onSaveAndApplySignature(activePage.id, name, json, colorArgb)
                showSignaturePad = false
            },
            onApplyExisting = { saved, colorArgb ->
                onSaveAndApplySignature(activePage.id, saved.name, saved.strokePathsJson, colorArgb)
                showSignaturePad = false
            }
        )
    }

    if (showOcrDialog) {
        AlertDialog(
            onDismissRequest = { showOcrDialog = false },
            title = { Text("Extracted Offline OCR Text") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = document.extractedOcrText.ifBlank {
                            "No recognizable text was detected in this document."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                if (document.extractedOcrText.isNotBlank()) {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("OCR Text", document.extractedOcrText)
                            )
                            onCopyOcrFeedback("Copied OCR text to clipboard")
                            showOcrDialog = false
                        }
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showOcrDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDefaultFormatDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultFormatDialog = false },
            title = { Text("Default Export Format") },
            text = {
                Column {
                    DefaultExportFormat.entries.forEach { fmt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectDefaultFormat(fmt)
                                    showDefaultFormatDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = defaultExportFormat == fmt,
                                onClick = {
                                    onSelectDefaultFormat(fmt)
                                    showDefaultFormatDialog = false
                                }
                            )
                            Text(fmt.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDefaultFormatDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PageReviewCanvas(
    page: ScannedPage,
    perspectiveWarper: PerspectiveWarper,
    filterEngine: DocumentFilterEngine,
    onUpdateSignaturePlacement: (SignatureOverlayPlacement?) -> Unit,
    modifier: Modifier = Modifier
) {
    var zoomScale by remember(page.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(page.id) { mutableStateOf(Offset.Zero) }
    val overlay = remember(page.signatureOverlayJson) {
        SignatureCodec.decodeOverlay(page.signatureOverlayJson)
    }

    val renderedBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = page.id,
        key2 = page.filterMode,
        key3 = Triple(page.isBlackAndWhite, page.rotationDegrees, page.processedImagePath)
    ) {
        value = withContext(Dispatchers.IO) {
            val path = page.processedImagePath.ifBlank { page.rawImagePath }
            val decoded = perspectiveWarper.decodeNormalizedBitmap(path, maxDimensionPx = 1500)
                ?: return@withContext null
            val rotated = if (page.rotationDegrees != 0) {
                val matrix = Matrix().apply { postRotate(page.rotationDegrees.toFloat()) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val filtered = filterEngine.applyFilter(rotated, page.filterMode, page.isBlackAndWhite)
            if (filtered !== rotated) rotated.recycle()
            filtered
        }
    }

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(page.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (zoomScale > 1.05f) {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            } else {
                                zoomScale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(page.id) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (zoomScale * zoom).coerceIn(1f, 4f)
                        zoomScale = next
                        panOffset = if (next <= 1.02f) Offset.Zero else panOffset + pan
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val bmp = renderedBitmap
            if (bmp != null) {
                val density = LocalDensity.current
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Page ${page.pageOrder + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (overlay != null && boxW > 0f && boxH > 0f) {
                        val strokes = remember(overlay.strokePathsJson) {
                            SignatureCodec.decodeStrokes(overlay.strokePathsJson)
                        }
                        val sigW = boxW * overlay.widthFraction.coerceIn(0.12f, 0.85f)
                        val sigH = sigW * 0.45f
                        val centerPxX = boxW * overlay.centerX
                        val centerPxY = boxH * overlay.centerY
                        val sigWidthDp = with(density) { sigW.toDp() }
                        val sigHeightDp = with(density) { sigH.toDp() }

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .graphicsLayer {
                                    translationX = centerPxX - sigW * 0.5f
                                    translationY = centerPxY - sigH * 0.5f
                                }
                                .size(width = sigWidthDp, height = sigHeightDp)
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                                .pointerInput(overlay) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        val nextX = (overlay.centerX + drag.x / boxW).coerceIn(0.1f, 0.9f)
                                        val nextY = (overlay.centerY + drag.y / boxH).coerceIn(0.1f, 0.9f)
                                        onUpdateSignaturePlacement(
                                            overlay.copy(centerX = nextX, centerY = nextY)
                                        )
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ink = Color(overlay.colorArgb)
                                val stroke = Stroke(
                                    width = (size.width * 0.014f).coerceAtLeast(3f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                                strokes.forEach { s ->
                                    val pts = s.points
                                    if (pts.isEmpty()) return@forEach
                                    val p = Path()
                                    p.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                                    for (i in 1 until pts.size) {
                                        val px = pts[i - 1].x * size.width
                                        val py = pts[i - 1].y * size.height
                                        val cx = pts[i].x * size.width
                                        val cy = pts[i].y * size.height
                                        p.quadraticTo(px, py, (px + cx) * 0.5f, (py + cy) * 0.5f)
                                    }
                                    p.lineTo(pts.last().x * size.width, pts.last().y * size.height)
                                    drawPath(p, color = ink, style = stroke)
                                }
                            }
                            IconButton(
                                onClick = { onUpdateSignaturePlacement(null) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove signature",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Signature scale slider when an overlay is active on this page
        if (overlay != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Signature Size", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(10.dp))
                Slider(
                    value = overlay.widthFraction,
                    onValueChange = { nextSize ->
                        onUpdateSignaturePlacement(overlay.copy(widthFraction = nextSize))
                    },
                    valueRange = 0.14f..0.75f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PageThumbnailStrip(
    pages: List<ScannedPage>,
    activeIndex: Int,
    vertical: Boolean,
    onSelectPage: (Int) -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onDeletePage: (String) -> Unit
) {
    if (vertical) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .width(116.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(items = pages, key = { _, item -> item.id }) { idx, page ->
                ThumbnailTile(
                    page = page,
                    index = idx,
                    total = pages.size,
                    selected = idx == activeIndex,
                    onSelect = { onSelectPage(idx) },
                    onMovePrev = { onMovePage(idx, idx - 1) },
                    onMoveNext = { onMovePage(idx, idx + 1) },
                    onDelete = { onDeletePage(page.id) }
                )
            }
        }
    } else {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(items = pages, key = { _, item -> item.id }) { idx, page ->
                ThumbnailTile(
                    page = page,
                    index = idx,
                    total = pages.size,
                    selected = idx == activeIndex,
                    onSelect = { onSelectPage(idx) },
                    onMovePrev = { onMovePage(idx, idx - 1) },
                    onMoveNext = { onMovePage(idx, idx + 1) },
                    onDelete = { onDeletePage(page.id) }
                )
            }
        }
    }
}

@Composable
private fun ThumbnailTile(
    page: ScannedPage,
    index: Int,
    total: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit,
    onDelete: () -> Unit
) {
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = page.processedImagePath) {
        value = withContext(Dispatchers.IO) {
            val path = page.processedImagePath.ifBlank { page.rawImagePath }
            val file = File(path)
            if (!file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(82.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.background
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onSelect)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page ${index + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Surface(
                color = Color(0xAA18110D),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }

        if (selected) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    enabled = index > 0,
                    onClick = onMovePrev,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Move earlier",
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete page",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    enabled = index < total - 1,
                    onClick = onMoveNext,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Move later",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
