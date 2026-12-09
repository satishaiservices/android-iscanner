package `in`.satishyadav.iscanner.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.data.export.ExportFormat
import `in`.satishyadav.iscanner.data.export.ExportQualityTier
import `in`.satishyadav.iscanner.data.export.PdfEncryptionLevel
import `in`.satishyadav.iscanner.domain.model.ScannedDocument

@Composable
fun ExportOptionsDialog(
    document: ScannedDocument,
    defaultTier: ExportQualityTier,
    onExportShare: (
        format: ExportFormat,
        tier: ExportQualityTier,
        password: String?,
        encryptionLevel: PdfEncryptionLevel
    ) -> Unit,
    onSaveViaSaf: (
        format: ExportFormat,
        tier: ExportQualityTier,
        password: String?,
        encryptionLevel: PdfEncryptionLevel
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var selectedTier by remember(defaultTier) { mutableStateOf(defaultTier) }
    var protectWithPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var encryptionLevel by remember { mutableStateOf(PdfEncryptionLevel.AES_256) }

    val availableFormats = remember(document.pageCount) {
        if (document.pageCount <= 1) {
            listOf(ExportFormat.PDF, ExportFormat.JPG_SINGLE, ExportFormat.JPG_GALLERY)
        } else {
            listOf(ExportFormat.PDF, ExportFormat.JPG_ZIP, ExportFormat.JPG_GALLERY)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export & Share: ${document.title}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Format", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableFormats.forEach { fmt ->
                        val label = when (fmt) {
                            ExportFormat.PDF -> "PDF"
                            ExportFormat.JPG_SINGLE -> "JPG"
                            ExportFormat.JPG_ZIP -> "JPG ZIP"
                            ExportFormat.JPG_GALLERY -> "Gallery"
                        }
                        FilterChip(
                            selected = selectedFormat == fmt,
                            onClick = { selectedFormat = fmt },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Quality Preset", style = MaterialTheme.typography.labelMedium)
                ExportQualityTier.entries.forEach { tier ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTier = tier }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(tier.label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${tier.dpiEquivalent} DPI • ${tier.maxWidthPx}px • ${tier.jpegQuality}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedFormat == ExportFormat.PDF) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { protectWithPassword = !protectWithPassword },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = protectWithPassword,
                            onCheckedChange = { protectWithPassword = it }
                        )
                        Text("AES Password Protect PDF")
                    }

                    if (protectWithPassword) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text("PDF password") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = encryptionLevel == PdfEncryptionLevel.AES_128,
                                onClick = { encryptionLevel = PdfEncryptionLevel.AES_128 },
                                label = { Text("AES-128") }
                            )
                            FilterChip(
                                selected = encryptionLevel == PdfEncryptionLevel.AES_256,
                                onClick = { encryptionLevel = PdfEncryptionLevel.AES_256 },
                                label = { Text("AES-256") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedFormat != ExportFormat.JPG_GALLERY) {
                    TextButton(
                        enabled = !protectWithPassword || password.isNotBlank(),
                        onClick = {
                            onSaveViaSaf(
                                selectedFormat,
                                selectedTier,
                                password.takeIf { protectWithPassword },
                                if (protectWithPassword) encryptionLevel else PdfEncryptionLevel.NONE
                            )
                            onDismiss()
                        }
                    ) {
                        Text("Save As…")
                    }
                }
                TextButton(
                    enabled = !protectWithPassword || password.isNotBlank(),
                    onClick = {
                        onExportShare(
                            selectedFormat,
                            selectedTier,
                            password.takeIf { protectWithPassword },
                            if (protectWithPassword) encryptionLevel else PdfEncryptionLevel.NONE
                        )
                        onDismiss()
                    }
                ) {
                    Text(if (selectedFormat == ExportFormat.JPG_GALLERY) "Save to Gallery" else "Share")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
