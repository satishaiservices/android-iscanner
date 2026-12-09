package `in`.satishyadav.iscanner.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.ui.components.DefaultScanQualityDialog
import `in`.satishyadav.iscanner.ui.components.RenameDocumentDialog
import `in`.satishyadav.iscanner.ui.components.ThemeColorSelectorDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S1HomeScreen(
    documents: List<ScannedDocument>,
    searchQuery: String,
    resolvedTheme: ResolvedTheme,
    defaultQualityTier: ExportQualityTier,
    isWideScreen: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onCycleThemeMode: () -> Unit,
    onSelectThemeFamily: (ThemeFamily) -> Unit,
    onSelectDefaultQuality: (ExportQualityTier) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUserManual: () -> Unit,
    onOpenDocument: (ScannedDocument) -> Unit,
    onRenameDocument: (String, String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onShareExportDocument: (ScannedDocument) -> Unit,
    onImportUris: (List<Uri>) -> Unit,
    onNavigateToCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var activeFilterMode by rememberSaveable { mutableStateOf<CaptureMode?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showThemeColorDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showImportChooser by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ScannedDocument?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris)
    }

    val openMultipleDocsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris)
    }

    val filteredDocs = remember(documents, activeFilterMode) {
        if (activeFilterMode == null) documents
        else documents.filter { it.captureMode == activeFilterMode }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onSearchQueryChanged("")
                            searchExpanded = false
                            activeFilterMode = null
                            scope.launch { gridState.animateScrollToItem(0) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Home — reset search & scroll to top"
                        )
                    }
                },
                title = {
                    Text(
                        text = "My Docs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    IconButton(onClick = { searchExpanded = !searchExpanded }) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search documents"
                        )
                    }
                    IconButton(onClick = onCycleThemeMode) {
                        val themeIcon = when (resolvedTheme.mode) {
                            ThemeScheduleMode.AUTO -> Icons.Outlined.BrightnessAuto
                            ThemeScheduleMode.DAY -> Icons.Outlined.LightMode
                            ThemeScheduleMode.NIGHT -> Icons.Outlined.DarkMode
                        }
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = "Theme mode: ${resolvedTheme.mode.displayName}"
                        )
                    }
                    IconButton(onClick = onOpenAbout) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About developer"
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Settings menu"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Theme Color Selector") },
                                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showThemeColorDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Default Scan Quality") },
                                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showQualityDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("User Manual (PDF)") },
                                leadingIcon = { Icon(Icons.Outlined.MenuBook, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenUserManual()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("About Developer (i)") },
                                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenAbout()
                                }
                            )
                        }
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
                S1TwoButtonBottomBar(
                    onImportClick = { showImportChooser = true },
                    onCameraClick = onNavigateToCamera
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideScreen) {
                S1TwoButtonSideDock(
                    onImportClick = { showImportChooser = true },
                    onCameraClick = onNavigateToCamera
                )
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                AnimatedVisibility(visible = searchExpanded || searchQuery.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onSearchQueryChanged("")
                                    searchExpanded = false
                                }
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close search")
                            }
                        },
                        placeholder = { Text("Search title or offline OCR text…") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (filteredDocs.isEmpty()) {
                    S1EmptyState(
                        isFiltered = searchQuery.isNotBlank() || activeFilterMode != null,
                        onScanNow = onNavigateToCamera,
                        onImportNow = { showImportChooser = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isWideScreen) 2 else 1),
                        state = gridState,
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = filteredDocs, key = { it.id }) { doc ->
                            DocumentCardItem(
                                document = doc,
                                onOpen = { onOpenDocument(doc) },
                                onRenameClick = { renameTarget = doc },
                                onDeleteClick = { onDeleteDocument(doc.id) },
                                onShareExportClick = { onShareExportDocument(doc) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeColorDialog) {
        ThemeColorSelectorDialog(
            selectedFamily = resolvedTheme.family,
            onSelectFamily = onSelectThemeFamily,
            onDismiss = { showThemeColorDialog = false }
        )
    }

    if (showQualityDialog) {
        DefaultScanQualityDialog(
            selectedTier = defaultQualityTier,
            onSelectTier = onSelectDefaultQuality,
            onDismiss = { showQualityDialog = false }
        )
    }

    renameTarget?.let { target ->
        RenameDocumentDialog(
            currentTitle = target.title,
            onConfirm = { newTitle -> onRenameDocument(target.id, newTitle) },
            onDismiss = { renameTarget = null }
        )
    }

    if (showImportChooser) {
        ModalBottomSheet(
            onDismissRequest = { showImportChooser = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Import Offline Media",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(
                    onClick = {
                        showImportChooser = false
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Photos (Android Photo Picker)")
                }
                OutlinedButton(
                    onClick = {
                        showImportChooser = false
                        openMultipleDocsLauncher.launch(arrayOf("image/*", "application/pdf"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Images or PDFs (SAF)")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun S1TwoButtonBottomBar(
    onImportClick: () -> Unit,
    onCameraClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onImportClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = "Import Photo or PDF"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gallery / PDF")
            }

            Button(
                onClick = onCameraClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = "Scan with Camera"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Camera Scan")
            }
        }
    }
}

@Composable
private fun S1TwoButtonSideDock(
    onImportClick: () -> Unit,
    onCameraClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxHeight().width(104.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FilledTonalButton(
                onClick = onImportClick,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Gallery / PDF")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Import", style = MaterialTheme.typography.labelMedium)
                }
            }

            Button(
                onClick = onCameraClick,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = "Camera Scan")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Scan", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun DocumentCardItem(
    document: ScannedDocument,
    onOpen: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareExportClick: () -> Unit
) {
    val context = LocalContext.current
    val dateLabel = remember(document.updatedAtEpochMs) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(document.updatedAtEpochMs))
    }

    val sizeLabel by produceState(initialValue = "0 KB", key1 = document.id, key2 = document.updatedAtEpochMs) {
        value = withContext(Dispatchers.IO) {
            val scanDir = File(context.filesDir, "scans/${document.id}")
            val bytes = if (scanDir.exists()) {
                scanDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                0L
            }
            Formatter.formatShortFileSize(context, bytes)
        }
    }

    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = document.thumbnailPath) {
        value = withContext(Dispatchers.IO) {
            if (document.thumbnailPath.isBlank()) return@withContext null
            val file = File(document.thumbnailPath)
            if (!file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // High-clarity page thumbnail
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "${document.title} preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onRenameClick)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when (document.captureMode) {
                                CaptureMode.SINGLE -> "Single"
                                CaptureMode.BATCH -> "Batch"
                                CaptureMode.ID_CARD -> "ID Card"
                                CaptureMode.PASSPORT -> "Passport"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${document.pageCount} pg${if (document.pageCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "$sizeLabel • $dateLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onShareExportClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share or Export",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onRenameClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DriveFileRenameOutline,
                            contentDescription = "Rename",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun S1EmptyState(
    isFiltered: Boolean,
    onScanNow: () -> Unit,
    onImportNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(surfaceVar),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.16f, h * 0.10f),
                    size = Size(w * 0.68f, h * 0.80f),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 4.5f)
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(w * 0.08f, h * 0.50f),
                    end = Offset(w * 0.92f, h * 0.50f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = outline,
                    start = Offset(w * 0.28f, h * 0.30f),
                    end = Offset(w * 0.72f, h * 0.30f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = outline,
                    start = Offset(w * 0.28f, h * 0.68f),
                    end = Offset(w * 0.60f, h * 0.68f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (isFiltered) "No Matching Documents" else "Your Offline Vault is Empty",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isFiltered) {
                "Try a different search term or reset with the Home button."
            } else {
                "Scan physical documents, ID cards, or passports offline, or import photos & PDFs from your device."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isFiltered) {
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onImportNow) {
                    Text("Import Media")
                }
                Button(onClick = onScanNow) {
                    Text("Start Scan")
                }
            }
        }
    }
}
