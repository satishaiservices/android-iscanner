package `in`.satishyadav.iscanner.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManualViewerDialog(
    secureDocumentFileProvider: SecureDocumentFileProvider,
    onDismiss: () -> Unit,
    onLaunchError: (String) -> Unit
) {
    val context = LocalContext.current
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var descriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var renderScale by remember { mutableFloatStateOf(2.0f) }
    val renderMutex = remember { Mutex() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val file = secureDocumentFileProvider.prepareAssetInExportsCache(USER_MANUAL_ASSET)
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val pdfRenderer = PdfRenderer(pfd)
                pdfFile = file
                descriptor = pfd
                renderer = pdfRenderer
                pageCount = pdfRenderer.pageCount
            }.onFailure { error ->
                loadError = error.localizedMessage ?: "Unable to open User_Manual.pdf"
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "User Manual",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = if (pageCount > 0) "$pageCount pages • Offline PDF" else "Loading PDF…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close manual"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { renderScale = (renderScale - 0.5f).coerceAtLeast(1.0f) }
                        ) {
                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                        }
                        IconButton(
                            onClick = { renderScale = (renderScale + 0.5f).coerceAtMost(3.5f) }
                        ) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                        }
                        IconButton(
                            enabled = pdfFile != null,
                            onClick = {
                                val file = pdfFile ?: return@IconButton
                                runCatching {
                                    context.startActivity(
                                        secureDocumentFileProvider.createViewIntent(file, PDF_MIME_TYPE)
                                    )
                                }.onFailure {
                                    onLaunchError("No external PDF viewer app installed")
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = "Open externally")
                        }
                        IconButton(
                            enabled = pdfFile != null,
                            onClick = {
                                val file = pdfFile ?: return@IconButton
                                runCatching {
                                    context.startActivity(
                                        secureDocumentFileProvider.createShareIntent(
                                            file = file,
                                            mimeType = PDF_MIME_TYPE,
                                            chooserTitle = "Share User Manual PDF"
                                        )
                                    )
                                }.onFailure {
                                    onLaunchError("Unable to share User Manual PDF")
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share User Manual")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val activeRenderer = renderer
                when {
                    loadError != null -> {
                        Text(
                            text = loadError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }

                    activeRenderer == null -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(count = pageCount, key = { index -> index }) { pageIndex ->
                                PdfPageCard(
                                    renderer = activeRenderer,
                                    pageIndex = pageIndex,
                                    totalPages = pageCount,
                                    scale = renderScale,
                                    renderMutex = renderMutex
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    renderer: PdfRenderer,
    pageIndex: Int,
    totalPages: Int,
    scale: Float,
    renderMutex: Mutex
) {
    var pageBitmap by remember(pageIndex, scale) { mutableStateOf<Bitmap?>(null) }
    var aspectRatio by remember(pageIndex) { mutableFloatStateOf(595f / 842f) }

    LaunchedEffect(renderer, pageIndex, scale) {
        val rendered = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                renderer.openPage(pageIndex).use { page ->
                    aspectRatio = page.width.toFloat() / page.height.toFloat().coerceAtLeast(1f)
                    val widthPx = (page.width * scale).toInt().coerceIn(300, 2400)
                    val heightPx = (page.height * scale).toInt().coerceIn(300, 3400)
                    Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(AndroidColor.WHITE)
                        page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
        pageBitmap = rendered
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Page ${pageIndex + 1} of $totalPages",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "User_Manual.pdf",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val bitmap = pageBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "User Manual page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .background(MaterialTheme.colorScheme.background)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

private const val USER_MANUAL_ASSET = "User_Manual.pdf"
private const val PDF_MIME_TYPE = "application/pdf"
