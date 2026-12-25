package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

private enum class LegalDocType(val title: String, val body: String) {
    COPYRIGHT(
        title = "Copyright Notice",
        body = """
            Syncyy — Word-Level TTML Lyrics Studio
            Version 1.0.0

            Copyright © 2026 xMithu16. All rights reserved.

            Syncyy, its user interface design, anti-jump timing balancer, and TTML export engine were crafted by xMithu16.

            Audio files and lyric texts imported into Syncyy remain the intellectual property of their respective copyright holders. Users are solely responsible for ensuring they have the necessary rights to process, synchronize, and distribute any lyrics or audio files.
        """.trimIndent()
    ),
    PRIVACY(
        title = "Privacy Policy",
        body = """
            Effective Date: December 2026
            Developer: xMithu16

            100% Offline & Local-First
            Syncyy operates completely offline with zero backend servers, zero analytics, zero tracking SDKs, and zero telemetry.

            Data Storage
            • Imported audio URIs, lyric drafts, and project settings are stored locally on your device inside Syncyy's private app storage and DataStore.
            • Files you explicitly save or export (.json, .ttml, .xml) are written only to locations you choose via the Android Storage Access Framework (SAF).

            Permissions
            Syncyy uses Android's Storage Access Framework so you grant access only to the specific files you pick. No broad storage scanning or network transmission occurs.
        """.trimIndent()
    ),
    TERMS(
        title = "Terms & Conditions",
        body = """
            Last Updated: December 2026

            1. Acceptance of Terms
            By using Syncyy ("the App"), created by xMithu16, you agree to these Terms & Conditions.

            2. Permitted Use
            Syncyy is provided as an offline creative tool for authoring Timed Text Markup Language (TTML) word-level lyrics. You agree not to use the App for unlawful distribution of copyrighted material.

            3. Local Data Responsibility
            While Syncyy includes automatic local draft saving, you are encouraged to export backups (.json or .ttml) of important projects. xMithu16 is not liable for data loss caused by device failure or uninstallation.

            4. Disclaimer of Warranty
            The App is provided "AS IS", without warranty of any kind, express or implied.
        """.trimIndent()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAndSettingsSheet(
    volumeKeysEnabled: Boolean,
    appleMusicBetaStyle: Boolean,
    geminiApiKey: String,
    onToggleVolumeKeys: (Boolean) -> Unit,
    onToggleAppleMusicBeta: (Boolean) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    var apiKeyInput by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Syncyy",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Made by xMithu16 • Word-Level TTML Studio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Hardware / Keyboard Stamping Shortcuts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hardware Volume Key Stamping",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Vol Down = Stamp word • Vol Up = Play / Pause",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = volumeKeysEnabled,
                        onCheckedChange = onToggleVolumeKeys
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Apple Music Style",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "BETA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Extra blur & glow effects. Warning: may be laggier, crash often, and may not work properly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        )
                    }
                    Switch(
                        checked = appleMusicBetaStyle,
                        onCheckedChange = onToggleAppleMusicBeta
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Gemini AI Sync Key",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "BETA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            placeholder = { Text("Paste Gemini API key") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSaveGeminiApiKey(apiKeyInput) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = "Bluetooth Keyboard: Space = Play/Pause • Enter = Stamp • Backspace = Undo • Arrows = Move",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Clickable Legal & Copyright Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                LegalRow(
                    icon = Icons.Rounded.Copyright,
                    title = "Copyright",
                    subtitle = "© 2026 xMithu16",
                    onClick = { activeLegalDoc = LegalDocType.COPYRIGHT }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                LegalRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "100% offline • Zero data collection",
                    onClick = { activeLegalDoc = LegalDocType.PRIVACY }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                LegalRow(
                    icon = Icons.Rounded.Description,
                    title = "Terms & Conditions",
                    subtitle = "Usage terms & local data notice",
                    onClick = { activeLegalDoc = LegalDocType.TERMS }
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    activeLegalDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { activeLegalDoc = null },
            title = { Text(doc.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = doc.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeLegalDoc = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LegalRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
