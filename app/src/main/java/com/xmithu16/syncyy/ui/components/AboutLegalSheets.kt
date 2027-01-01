package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

internal enum class LegalDocType(val title: String, val body: String) {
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

            Local-First
            Syncing, preview, recording and export work offline. Syncyy has no backend servers, analytics or tracking.

            Find lyrics online (optional)
            When you tap Search, the song name and artist you typed are sent to LRCLIB, Unison and LyricsPlus. Their own terms apply.

            Link Fetch (optional)
            If you use Link Fetch, your link is sent to the cobalt server you set up and to YouTube or SoundCloud for the title. Name search sends your words to YouTube with your own API key.

            AI Sync (optional)
            If you use AI Sync, your audio file and lyrics are sent to Google's Gemini API using your own API key, under Google's terms.

            Microphone
            Used only while you record a sing-along take. The take stays on your device unless you share it.

            Data Storage
            • Imported audio URIs, lyric drafts, and project settings are stored locally on your device inside Syncyy's private app storage and DataStore.
            • Files you explicitly save or export (.json, .ttml, .xml) are written only to locations you choose via the Android Storage Access Framework (SAF).

            Permissions
            Files are accessed only when you pick them (or the backup folder you choose). Android's own cloud backup may include app data if you have it turned on.
        """.trimIndent()
    ),
    TERMS(
        title = "Terms & Conditions",
        body = """
            Last Updated: December 2026

            1. Acceptance of Terms
            By using Syncyy ("the App"), created by xMithu16, you agree to these Terms & Conditions.

            2. Permitted Use
            Syncyy is provided as a creative tool for authoring Timed Text Markup Language (TTML) word-level lyrics. You agree not to use the App for unlawful distribution of copyrighted material.

            3. Local Data Responsibility
            While Syncyy includes automatic local draft saving, you are encouraged to export backups (.json or .ttml) of important projects. xMithu16 is not liable for data loss caused by device failure or uninstallation.

            4. Disclaimer of Warranty
            The App is provided "AS IS", without warranty of any kind, express or implied.
        """.trimIndent()
    )
}

@Composable
internal fun LegalRow(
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
