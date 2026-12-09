package `in`.satishyadav.iscanner.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.satishyadav.iscanner.BuildConfig

private const val DEVELOPER_ATTRIBUTION_TEXT =
    "This Free Application is Created by “Satish Yadav”, A Computer Science Engineer with Engineering and Master’s Degrees in Computer Science Engineering and Information Technology and various Global Tech Certifications like A+, N+, Linux,+ CCNA, JS, CSS, C++, Python, SEO, AI/ML, AI Development, AI Tools, etc. Professionally, a Software Development Engineer and A Creative Freelancer with around 14+ years of experience in Tech Fields like Hardware Administration, Advanced Network Engineering, Web Development, Software Development, Cloud Infrastructure and AI/ML, and have worked with different startups and various global brand names like “Taboola and MSN”"

private const val CONTACT_EMAIL = "hello@satishyadav.in"
private const val CONTACT_WEBSITE_DISPLAY = "www.satishyadav.in"
private const val CONTACT_WEBSITE_URL = "https://www.satishyadav.in"
private const val CONTACT_PHONE_DISPLAY = "+91-973-833-0729 (India)"
private const val CONTACT_PHONE_TEL = "tel:+919738330729"
private const val CONTACT_WHATSAPP_URL = "https://wa.me/919738330729"
private const val CONTACT_LINKEDIN_URL = "https://www.linkedin.com/in/satish-yadav-69133317a/"

@Composable
fun AboutDialog(
    onDismiss: () -> Unit,
    onOpenUserManual: () -> Unit
) {
    val context = LocalContext.current
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header & App Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DocumentScanner,
                                contentDescription = "iScanner Badge",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "iScanner",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} • Offline Edition",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close About dialog"
                        )
                    }
                }

                // Verbatim Developer Attribution Text
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = DEVELOPER_ATTRIBUTION_TEXT,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Open User Manual (PDF) button
                Button(
                    onClick = onOpenUserManual,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open User Manual (PDF)")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Developer Contact",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Email
                ContactActionRow(
                    icon = Icons.Outlined.Email,
                    label = "Email",
                    value = CONTACT_EMAIL,
                    onPrimaryLaunch = {
                        launchSafely(
                            context = context,
                            intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$CONTACT_EMAIL")
                            },
                            onFailure = { feedbackMessage = "No email app available on device" }
                        )
                    },
                    onCopy = {
                        copyToClipboard(context, "Email", CONTACT_EMAIL)
                        feedbackMessage = "Copied email to clipboard"
                    }
                )

                // Website
                ContactActionRow(
                    icon = Icons.Outlined.Language,
                    label = "Website",
                    value = CONTACT_WEBSITE_DISPLAY,
                    onPrimaryLaunch = {
                        launchSafely(
                            context = context,
                            intent = Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_WEBSITE_URL)),
                            onFailure = { feedbackMessage = "No browser app available on device" }
                        )
                    },
                    onCopy = {
                        copyToClipboard(context, "Website", CONTACT_WEBSITE_URL)
                        feedbackMessage = "Copied website URL to clipboard"
                    }
                )

                // Phone / WhatsApp
                ContactActionRow(
                    icon = Icons.Outlined.Call,
                    label = "Phone / WhatsApp",
                    value = CONTACT_PHONE_DISPLAY,
                    onPrimaryLaunch = {
                        launchSafely(
                            context = context,
                            intent = Intent(Intent.ACTION_DIAL, Uri.parse(CONTACT_PHONE_TEL)),
                            onFailure = { feedbackMessage = "No dialer app available on device" }
                        )
                    },
                    secondaryIcon = Icons.Outlined.Chat,
                    secondaryContentDescription = "Open WhatsApp",
                    onSecondaryLaunch = {
                        launchSafely(
                            context = context,
                            intent = Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_WHATSAPP_URL)),
                            onFailure = { feedbackMessage = "Unable to open WhatsApp link" }
                        )
                    },
                    onCopy = {
                        copyToClipboard(context, "Phone", "+919738330729")
                        feedbackMessage = "Copied phone number to clipboard"
                    }
                )

                // LinkedIn
                ContactActionRow(
                    icon = Icons.Outlined.WorkOutline,
                    label = "LinkedIn",
                    value = CONTACT_LINKEDIN_URL,
                    onPrimaryLaunch = {
                        launchSafely(
                            context = context,
                            intent = Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_LINKEDIN_URL)),
                            onFailure = { feedbackMessage = "No browser or LinkedIn app available" }
                        )
                    },
                    onCopy = {
                        copyToClipboard(context, "LinkedIn", CONTACT_LINKEDIN_URL)
                        feedbackMessage = "Copied LinkedIn URL to clipboard"
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    onPrimaryLaunch: () -> Unit,
    onCopy: () -> Unit,
    secondaryIcon: ImageVector? = null,
    secondaryContentDescription: String? = null,
    onSecondaryLaunch: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onPrimaryLaunch) {
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = "Open $label",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            if (secondaryIcon != null && onSecondaryLaunch != null) {
                IconButton(onClick = onSecondaryLaunch) {
                    Icon(
                        imageVector = secondaryIcon,
                        contentDescription = secondaryContentDescription ?: "Secondary action",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun launchSafely(
    context: Context,
    intent: Intent,
    onFailure: () -> Unit
) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        onFailure()
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
