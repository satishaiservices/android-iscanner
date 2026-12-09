package `in`.satishyadav.iscanner.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.FilterMode
import `in`.satishyadav.iscanner.domain.model.SavedSignature
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import `in`.satishyadav.iscanner.ui.components.SignaturePadDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S4PageStudioScreen(
    document: ScannedDocument,
    pages: List<ScannedPage>,
    savedSignatures: List<SavedSignature>,
    perspectiveWarper: PerspectiveWarper,
    filterEngine: DocumentFilterEngine,
    onUpdatePageFilter: (pageId: String, filterMode: FilterMode, isBw: Boolean) -> Unit,
    onApplySignature: (pageId: String, name: String, strokePathsJson: String, colorArgb: Long) -> Unit,
    onExportShare: () -> Unit,
    onOpenAbout: () -> Unit,
    onDoneToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activePageIndex by remember { mutableIntStateOf(0) }
    var showSignaturePad by remember { mutableStateOf(false) }

    val currentPage = pages.getOrNull(activePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = currentPage?.id,
        key2 = currentPage?.filterMode,
        key3 = currentPage?.isBlackAndWhite
    ) {
        val page = currentPage ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val decoded = perspectiveWarper.decodeNormalizedBitmap(
                page.processedImagePath.ifBlank { page.rawImagePath },
                maxDimensionPx = 1400
            ) ?: return@withContext null
            val filtered = filterEngine.applyFilter(decoded, page.filterMode, page.isBlackAndWhite)
            if (filtered !== decoded) decoded.recycle()
            filtered
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDoneToHome) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to My Docs")
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(document.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (pages.isEmpty()) "0 pages" else "Page ${activePageIndex + 1} of ${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onExportShare) {
                        Icon(Icons.Outlined.Share, contentDescription = "Export / Share")
                    }
                    IconButton(onClick = onDoneToHome) {
                        Icon(Icons.Outlined.Check, contentDescription = "Done")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { showSignaturePad = true }) {
                        Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign")
                    }
                    if (document.extractedOcrText.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("OCR Text", document.extractedOcrText)
                                )
                            }
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy OCR")
                        }
                    }
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Outlined.Info, contentDescription = "About iScanner")
                    }
                    Button(onClick = onDoneToHome) {
                        Text("Done")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = document.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }

            if (pages.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pages.forEachIndexed { idx, _ ->
                        FilterChip(
                            selected = idx == activePageIndex,
                            onClick = { activePageIndex = idx },
                            label = { Text("Pg ${idx + 1}") }
                        )
                    }
                }
            }

            currentPage?.let { page ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = page.filterMode == mode,
                            onClick = { onUpdatePageFilter(page.id, mode, page.isBlackAndWhite) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Black & White Mode", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = page.isBlackAndWhite,
                        onCheckedChange = { bw -> onUpdatePageFilter(page.id, page.filterMode, bw) }
                    )
                }
            }
        }
    }

    if (showSignaturePad && currentPage != null) {
        SignaturePadDialog(
            savedSignatures = savedSignatures,
            onDismiss = { showSignaturePad = false },
            onSaveAndApply = { name, json, colorArgb ->
                onApplySignature(currentPage.id, name, json, colorArgb)
                showSignaturePad = false
            },
            onApplyExisting = { saved, colorArgb ->
                onApplySignature(currentPage.id, saved.name, saved.strokePathsJson, colorArgb)
                showSignaturePad = false
            }
        )
    }
}
