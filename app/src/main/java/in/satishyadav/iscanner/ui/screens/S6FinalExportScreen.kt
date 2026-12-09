package `in`.satishyadav.iscanner.ui.screens

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.data.export.DocumentExportEngine
import `in`.satishyadav.iscanner.data.export.ExportFormat
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.data.export.PdfEncryptionLevel
import `in`.satishyadav.iscanner.domain.model.DefaultExportFormat
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.model.ScannedPage
import `in`.satishyadav.iscanner.ui.components.RenameDocumentDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S6FinalExportScreen(
    document: ScannedDocument,
    pages: List<ScannedPage>,
    initialFormat: DefaultExportFormat,
    defaultQualityTier: ExportQualityTier,
    documentExportEngine: DocumentExportEngine,
    isWideScreen: Boolean,
    isProcessing: Boolean,
    onNavigateHomeS1: () -> Unit,
    onBackToReviewS5: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onShareFile: (ExportFormat, ExportQualityTier, String?, PdfEncryptionLevel) -> Unit,
    onSaveToDeviceSaf: (ExportFormat, ExportQualityTier, String?, PdfEncryptionLevel) -> Unit,
    onSaveToGallery: (ExportQualityTier) -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedMainFormat by rememberSaveable(initialFormat) { mutableStateOf(initialFormat) }
    var selectedTier by rememberSaveable(defaultQualityTier) { mutableStateOf(defaultQualityTier) }
    var passwordEnabled by rememberSaveable { mutableStateOf(false) }
    var pdfPassword by rememberSaveable { mutableStateOf("") }
    var encryptionLevel by rememberSaveable { mutableStateOf(PdfEncryptionLevel.AES_256) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val isPdf = selectedMainFormat == DefaultExportFormat.PDF
    val resolvedExportFormat = when {
        isPdf -> ExportFormat.PDF
        pages.size <= 1 -> ExportFormat.JPG_SINGLE
        else -> ExportFormat.JPG_ZIP
    }

    val estimatedSizes by produceState<Map<ExportQualityTier, Long>?>(
        initialValue = null,
        key1 = pages,
        key2 = isPdf
    ) {
        value = documentExportEngine.estimateSizesByTier(pages = pages, isPdf = isPdf)
    }

    val canExecuteExport = !isProcessing && pages.isNotEmpty() &&
        (!isPdf || !passwordEnabled || pdfPassword.isNotBlank())

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateHomeS1) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = "Home — My Docs"
                            )
                        }
                        IconButton(onClick = onBackToReviewS5) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back to Document Review"
                            )
                        }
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
                            contentDescription = "Rename file",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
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
            // Bottom Bar (BB): Application name "iScanner" + About "i" button
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "iScanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onOpenAbout) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About iScanner",
                            tint = MaterialTheme.colorScheme.primary
                        )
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FormatAndSecurityCard(
                        selectedFormat = selectedMainFormat,
                        passwordEnabled = passwordEnabled,
                        pdfPassword = pdfPassword,
                        encryptionLevel = encryptionLevel,
                        pageCount = pages.size,
                        onSelectFormat = { selectedMainFormat = it },
                        onTogglePassword = { passwordEnabled = it },
                        onPasswordChanged = { pdfPassword = it },
                        onSelectEncryption = { encryptionLevel = it },
                        modifier = Modifier.weight(1f)
                    )
                    QualityTiersAndActionsColumn(
                        selectedTier = selectedTier,
                        estimatedSizes = estimatedSizes,
                        isPdf = isPdf,
                        pageCount = pages.size,
                        canExecuteExport = canExecuteExport,
                        isProcessing = isProcessing,
                        context = context,
                        onSelectTier = { selectedTier = it },
                        onShareFile = {
                            onShareFile(
                                resolvedExportFormat,
                                selectedTier,
                                pdfPassword.takeIf { isPdf && passwordEnabled },
                                if (isPdf && passwordEnabled) encryptionLevel else PdfEncryptionLevel.NONE
                            )
                        },
                        onSaveToDeviceSaf = {
                            onSaveToDeviceSaf(
                                resolvedExportFormat,
                                selectedTier,
                                pdfPassword.takeIf { isPdf && passwordEnabled },
                                if (isPdf && passwordEnabled) encryptionLevel else PdfEncryptionLevel.NONE
                            )
                        },
                        onSaveToGallery = { onSaveToGallery(selectedTier) },
                        modifier = Modifier.weight(1.1f)
                    )
                }
            } else {
                FormatAndSecurityCard(
                    selectedFormat = selectedMainFormat,
                    passwordEnabled = passwordEnabled,
                    pdfPassword = pdfPassword,
                    encryptionLevel = encryptionLevel,
                    pageCount = pages.size,
                    onSelectFormat = { selectedMainFormat = it },
                    onTogglePassword = { passwordEnabled = it },
                    onPasswordChanged = { pdfPassword = it },
                    onSelectEncryption = { encryptionLevel = it },
                    modifier = Modifier.fillMaxWidth()
                )
                QualityTiersAndActionsColumn(
                    selectedTier = selectedTier,
                    estimatedSizes = estimatedSizes,
                    isPdf = isPdf,
                    pageCount = pages.size,
                    canExecuteExport = canExecuteExport,
                    isProcessing = isProcessing,
                    context = context,
                    onSelectTier = { selectedTier = it },
                    onShareFile = {
                        onShareFile(
                            resolvedExportFormat,
                            selectedTier,
                            pdfPassword.takeIf { isPdf && passwordEnabled },
                            if (isPdf && passwordEnabled) encryptionLevel else PdfEncryptionLevel.NONE
                        )
                    },
                    onSaveToDeviceSaf = {
                        onSaveToDeviceSaf(
                            resolvedExportFormat,
                            selectedTier,
                            pdfPassword.takeIf { isPdf && passwordEnabled },
                            if (isPdf && passwordEnabled) encryptionLevel else PdfEncryptionLevel.NONE
                        )
                    },
                    onSaveToGallery = { onSaveToGallery(selectedTier) },
                    modifier = Modifier.fillMaxWidth()
                )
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
}

@Composable
private fun FormatAndSecurityCard(
    selectedFormat: DefaultExportFormat,
    passwordEnabled: Boolean,
    pdfPassword: String,
    encryptionLevel: PdfEncryptionLevel,
    pageCount: Int,
    onSelectFormat: (DefaultExportFormat) -> Unit,
    onTogglePassword: (Boolean) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSelectEncryption: (PdfEncryptionLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Export Format",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormatChoiceCard(
                    title = "PDF",
                    subtitle = "$pageCount page(s) document",
                    icon = Icons.Outlined.PictureAsPdf,
                    selected = selectedFormat == DefaultExportFormat.PDF,
                    onClick = { onSelectFormat(DefaultExportFormat.PDF) },
                    modifier = Modifier.weight(1f)
                )
                FormatChoiceCard(
                    title = "JPG",
                    subtitle = if (pageCount <= 1) "Single image" else "$pageCount images / ZIP",
                    icon = Icons.Outlined.Image,
                    selected = selectedFormat == DefaultExportFormat.JPEG,
                    onClick = { onSelectFormat(DefaultExportFormat.JPEG) },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = selectedFormat == DefaultExportFormat.PDF) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Password Protection", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = passwordEnabled,
                            onCheckedChange = onTogglePassword
                        )
                    }

                    if (passwordEnabled) {
                        OutlinedTextField(
                            value = pdfPassword,
                            onValueChange = onPasswordChanged,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text("Enter PDF password") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = encryptionLevel == PdfEncryptionLevel.AES_128,
                                onClick = { onSelectEncryption(PdfEncryptionLevel.AES_128) },
                                label = { Text("AES-128") }
                            )
                            FilterChip(
                                selected = encryptionLevel == PdfEncryptionLevel.AES_256,
                                onClick = { onSelectEncryption(PdfEncryptionLevel.AES_256) },
                                label = { Text("AES-256") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QualityTiersAndActionsColumn(
    selectedTier: ExportQualityTier,
    estimatedSizes: Map<ExportQualityTier, Long>?,
    isPdf: Boolean,
    pageCount: Int,
    canExecuteExport: Boolean,
    isProcessing: Boolean,
    context: android.content.Context,
    onSelectTier: (ExportQualityTier) -> Unit,
    onShareFile: () -> Unit,
    onSaveToDeviceSaf: () -> Unit,
    onSaveToGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quality & Compression",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                val tiers = listOf(
                    Triple(
                        ExportQualityTier.LOWER,
                        "Lower",
                        "Compressed form with lowest file size (${ExportQualityTier.LOWER.dpiEquivalent} DPI)"
                    ),
                    Triple(
                        ExportQualityTier.MODERATE,
                        "Moderate",
                        "Increased file size with higher clarity (${ExportQualityTier.MODERATE.dpiEquivalent} DPI)"
                    ),
                    Triple(
                        ExportQualityTier.ACTUAL,
                        "Actual",
                        "Maximum resolution & largest file size (${ExportQualityTier.ACTUAL.dpiEquivalent} DPI)"
                    )
                )

                tiers.forEach { (tier, shortTitle, description) ->
                    val selected = selectedTier == tier
                    val estBytes = estimatedSizes?.get(tier)
                    val estLabel = if (estBytes != null) {
                        "~${Formatter.formatShortFileSize(context, estBytes)}"
                    } else {
                        "Calculating…"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.background
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectTier(tier) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = description,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = estLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Actions: Share File + Save to Device
        Button(
            enabled = canExecuteExport,
            onClick = onShareFile,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Outlined.Share, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share File")
        }

        OutlinedButton(
            enabled = canExecuteExport,
            onClick = onSaveToDeviceSaf,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Outlined.SaveAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save to Device")
        }

        if (!isPdf && pageCount > 0) {
            OutlinedButton(
                enabled = !isProcessing,
                onClick = onSaveToGallery,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save All Pages to Gallery")
            }
        }
    }
}
