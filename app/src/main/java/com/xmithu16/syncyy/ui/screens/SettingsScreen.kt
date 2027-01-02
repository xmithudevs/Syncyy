package com.xmithu16.syncyy.ui.screens

import com.xmithu16.syncyy.ui.apple.TextSegments
import com.xmithu16.syncyy.domain.LINK_FETCH_ENABLED
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PrivacyTip
import com.xmithu16.syncyy.ui.apple.AlertDialog
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.IconButton
import androidx.compose.material3.MaterialTheme
import com.xmithu16.syncyy.ui.apple.OutlinedButton
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import com.xmithu16.syncyy.ui.apple.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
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
import com.xmithu16.syncyy.data.persistence.AppTheme
import com.xmithu16.syncyy.data.persistence.SyncyyPreferences
import com.xmithu16.syncyy.data.persistence.ThemeMode
import com.xmithu16.syncyy.data.persistence.WordMarker
import com.xmithu16.syncyy.ui.components.LegalDocType
import com.xmithu16.syncyy.ui.components.LegalRow
import com.xmithu16.syncyy.ui.components.SectionCard
import com.xmithu16.syncyy.ui.components.SwitchRow
import com.xmithu16.syncyy.ui.theme.accentsFor
import com.xmithu16.syncyy.ui.theme.isDarkFor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: SyncyyPreferences,
    onUpdate: ((SyncyyPreferences) -> SyncyyPreferences) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onShiftTimings: (Long) -> Unit,
    onClearTimings: () -> Unit,
    onChooseBackupFolder: () -> Unit,
    onChooseExportFolder: () -> Unit,
    onReplayIntro: () -> Unit,
    onShowWhatsNew: () -> Unit,
    onClose: () -> Unit
) {
    var apiKey by remember(prefs.geminiApiKey) { mutableStateOf(prefs.geminiApiKey) }
    var legalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val dark = isDarkFor(prefs.themeMode)

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                Text("Settings", style = MaterialTheme.typography.displaySmall)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard("Material Glass") {
                    SwitchRow("Glass effect", "Refraction on Android 13+. Off = solid surfaces.", prefs.glassEnabled) { on ->
                        onUpdate { it.copy(glassEnabled = on) }
                    }
                    if (prefs.glassEnabled) {
                        SliderRow("Refraction", "${(prefs.glassStrength * 100).roundToInt()}%", prefs.glassStrength, 0f..2f) { v ->
                            onUpdate { it.copy(glassStrength = v) }
                        }
                        SliderRow("Blur", "${prefs.glassBlur.roundToInt()} dp", prefs.glassBlur, 0f..16f) { v ->
                            onUpdate { it.copy(glassBlur = v) }
                        }
                        SliderRow("Frost", "${(prefs.glassTint * 100).roundToInt()}%", prefs.glassTint, 0f..0.8f) { v ->
                            onUpdate { it.copy(glassTint = v) }
                        }
                        TextButton(onClick = {
                            onUpdate { it.copy(glassStrength = 1f, glassBlur = 2f, glassTint = 0.28f) }
                        }) { Text("Reset glass") }
                    }
                }

                SectionCard("Theme") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTheme.entries.forEach { theme ->
                            val accents = accentsFor(theme).let { if (dark) it.dark else it.light }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onUpdate { it.copy(theme = theme) } }
                            ) {
                                Box(
                                    Modifier
                                        .size(52.dp)
                                        .border(
                                            width = if (prefs.theme == theme) 3.dp else 0.dp,
                                            color = if (prefs.theme == theme) colors.onSurface else colors.surfaceContainer,
                                            shape = CircleShape
                                        )
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                ) {
                                    Row(Modifier.fillMaxSize()) {
                                        accents.forEach { Box(Modifier.weight(1f).fillMaxSize().background(it)) }
                                    }
                                }
                                Text(theme.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    TextSegments(ThemeMode.entries, prefs.themeMode, { it.label }) { mode -> onUpdate { it.copy(themeMode = mode) } }
                }

                SectionCard("Basics") {
                    SwitchRow("Volume key stamping", "Vol Down stamps, Vol Up plays / pauses", prefs.volumeKeysEnabled) { on ->
                        onUpdate { it.copy(volumeKeysEnabled = on) }
                    }
                    SwitchRow("Haptics", "Vibrate on stamps and taps", prefs.hapticsEnabled) { on ->
                        onUpdate { it.copy(hapticsEnabled = on) }
                    }
                    SwitchRow("Keep screen on", "No dimming while you sync", prefs.keepScreenOn) { on ->
                        onUpdate { it.copy(keepScreenOn = on) }
                    }
                    SwitchRow("Hold to stamp", "Press when a word starts, let go when it ends", prefs.holdToStamp) { on ->
                        onUpdate { it.copy(holdToStamp = on) }
                    }
                }

                SectionCard("Auto backup") {
                    Text(
                        if (prefs.backupFolder.isBlank()) {
                            "Pick a folder and your projects are copied there as you work. They survive uninstalling; pick the same folder again to restore."
                        } else {
                            "On. After reinstalling, pick the same folder to restore. Audio files may need to be added again."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Button(onClick = onChooseBackupFolder) {
                        Text(if (prefs.backupFolder.isBlank()) "Choose folder" else "Change folder")
                    }
                    if (prefs.backupFolder.isNotBlank()) {
                        TextButton(onClick = { onUpdate { it.copy(backupFolder = "") } }) { Text("Turn off") }
                    }
                }

                SectionCard("Current word style") {
                    TextSegments(WordMarker.entries, prefs.wordMarker, { it.label }) { marker -> onUpdate { it.copy(wordMarker = marker) } }
                }

                SectionCard("Karaoke") {
                    SwitchRow("Glow style (beta)", "Glow around the word being sung", prefs.appleMusicBetaStyle) { on ->
                        onUpdate { it.copy(appleMusicBetaStyle = on) }
                    }
                    SwitchRow("Album art background", "A soft moving cover behind the lyrics", prefs.albumArtBackground) { on ->
                        onUpdate { it.copy(albumArtBackground = on) }
                    }
                    SwitchRow("Blur other lines", "Only the line being sung stays sharp (Android 12+)", prefs.blurInactiveLines) { on ->
                        onUpdate { it.copy(blurInactiveLines = on) }
                    }
                    SliderRow("Lyric size", "${(prefs.karaokeTextScale * 100).roundToInt()}%", prefs.karaokeTextScale, 0.7f..1.5f) { v ->
                        onUpdate { it.copy(karaokeTextScale = v) }
                    }
                }

                SectionCard("Export folder") {
                    val place = android.net.Uri.decode(prefs.exportFolder).substringAfterLast(':')
                    Text(
                        if (prefs.exportFolder.isBlank()) {
                            "Not set. You choose where to save each time."
                        } else {
                            "Saving to ${place.ifBlank { "the top of your storage" }}. A file with the same name is replaced."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Button(onClick = onChooseExportFolder) {
                        Text(if (prefs.exportFolder.isBlank()) "Choose folder" else "Change folder")
                    }
                    if (prefs.exportFolder.isNotBlank()) {
                        TextButton(onClick = { onUpdate { it.copy(exportFolder = "") } }) { Text("Ask me every time") }
                    }
                }

                SectionCard("TTML export") {
                    SwitchRow(
                        "Instrumental tags",
                        "Off leaves a gap, which most Apple Music style players turn into dots",
                        prefs.instrumentalTags
                    ) { on -> onUpdate { it.copy(instrumentalTags = on) } }
                }

                SectionCard("Advanced") {
                    SliderRow("Reaction offset", "${prefs.stampOffsetMs} ms earlier", prefs.stampOffsetMs.toFloat(), 0f..400f) { v ->
                        onUpdate { it.copy(stampOffsetMs = (v / 10).roundToInt() * 10) }
                    }
                    SwitchRow("Times on word cards", "Show each word's timestamp", prefs.showWordTimes) { on ->
                        onUpdate { it.copy(showWordTimes = on) }
                    }
                    Text("Shift all stamps", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-100L, -50L, 50L, 100L).forEach { delta ->
                            OutlinedButton(onClick = { onShiftTimings(delta) }) {
                                Text("${if (delta > 0) "+" else ""}$delta")
                            }
                        }
                    }
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Clear all stamps", color = colors.error)
                    }
                }

                if (LINK_FETCH_ENABLED) {
                    SectionCard("Link Fetch") {
                        var server by remember(prefs.cobaltServer) { mutableStateOf(prefs.cobaltServer) }
                        var serverKey by remember(prefs.cobaltKey) { mutableStateOf(prefs.cobaltKey) }
                        var youtubeKey by remember(prefs.youtubeKey) { mutableStateOf(prefs.youtubeKey) }
                        Text(
                            "Downloads go through a cobalt server that you run, or one whose owner said you can use it. " +
                                "Setup steps are in docs/LINK_FETCH.md on the Syncyy GitHub page.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = server,
                            onValueChange = { server = it },
                            label = { Text("cobalt server address (https)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = serverKey,
                            onValueChange = { serverKey = it },
                            label = { Text("Server key (if it needs one)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = youtubeKey,
                            onValueChange = { youtubeKey = it },
                            label = { Text("YouTube API key (for name search)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            onUpdate { it.copy(cobaltServer = server, cobaltKey = serverKey, youtubeKey = youtubeKey) }
                        }) { Text("Save") }
                    }
                }

                SectionCard("AI Sync (beta)") {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { onSaveGeminiApiKey(apiKey) }) { Text("Save key") }
                    Text("Hold the AI Sync button to change the Gemini model.", style = MaterialTheme.typography.bodySmall)
                }

                SectionCard("About") {
                    Text("Syncyy by xMithu16", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Keyboard: Space play/pause, Enter stamp, Backspace undo, arrows move",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        "Glass effect adapted from Rahkeen/MaterialGlass (MIT)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    TextButton(onClick = onShowWhatsNew) { Text("What's new") }
                    LegalRow(Icons.Rounded.Copyright, "Copyright", "© 2026 xMithu16") { legalDoc = LegalDocType.COPYRIGHT }
                    LegalRow(Icons.Rounded.PrivacyTip, "Privacy Policy", "How your data is handled") { legalDoc = LegalDocType.PRIVACY }
                    LegalRow(Icons.Rounded.Description, "Terms & Conditions", "Usage terms") { legalDoc = LegalDocType.TERMS }
                }

                SectionCard("Developer options") {
                    Text("For testing", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    OutlinedButton(onClick = onReplayIntro) { Text("Replay intro screens") }
                }
            }
        }
    }

    legalDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { legalDoc = null },
            title = { Text(doc.title) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(doc.body) } },
            confirmButton = { TextButton(onClick = { legalDoc = null }) { Text("Close") } }
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all stamps?") },
            text = { Text("Every word timing in this project is removed. Undo can bring it back.") },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearTimings() }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    // Local while dragging, saved on release
    var draft by remember(value) { mutableStateOf(value) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = draft, onValueChange = { draft = it }, valueRange = range, onValueChangeFinished = { onChange(draft) })
    }
}
