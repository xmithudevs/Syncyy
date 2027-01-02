package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileOpen
import com.xmithu16.syncyy.ui.apple.AlertDialog
import com.xmithu16.syncyy.ui.apple.AssistChip
import com.xmithu16.syncyy.ui.apple.TextButton
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.xmithu16.syncyy.ui.apple.OutlinedButton
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsImportSheet(
    songName: String,
    artistName: String,
    onDismiss: () -> Unit,
    onImportText: (String, Boolean) -> Unit,
    onPickLrcFile: () -> Unit,
    onPickSyncedFile: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rawText by remember { mutableStateOf("") }
    var finding by remember { mutableStateOf(false) }
    var askStyle by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val lineCount = rawText.lines().count { it.isNotBlank() }
    val wordCount = rawText.split(Regex("\\s+")).count { it.isNotBlank() }
    fun startLine(tag: String) {
        rawText = if (rawText.isEmpty() || rawText.endsWith("\n")) rawText + tag else rawText + "\n" + tag
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add your lyrics",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Paste plain lyrics or LRC text. Any existing timestamps will be stripped automatically so you can stamp cleanly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { finding = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Find lyrics online") }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { clipboard.getText()?.let { rawText += it.text } },
                    label = { Text("Paste") }
                )
                AssistChip(onClick = { startLine("v1: ") }, label = { Text("Singer 1") })
                AssistChip(onClick = { startLine("v2: ") }, label = { Text("Singer 2") })
                AssistChip(onClick = { startLine("both: ") }, label = { Text("Both") })
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                placeholder = {
                    Text("Paste lyrics here...\n(Use [Instrumental] or ♪ for instrumental breaks)")
                },
                minLines = 6,
                maxLines = 12,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "$lineCount lines • $wordCount words • (brackets) = backing vocals",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedButton(
                onClick = { onDismiss(); onPickSyncedFile() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Edit a synced .ttml / .lrc") }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickLrcFile()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Text from .lrc")
                }

                Button(
                    onClick = { askStyle = true },
                    enabled = rawText.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Add lyrics")
                }
            }
        }
    }

    if (finding) {
        FindLyricsDialog(
            initialSong = songName,
            initialArtist = artistName,
            onPick = { rawText = it; finding = false },
            onDismiss = { finding = false }
        )
    }

    if (askStyle) {
        AlertDialog(
            onDismissRequest = { askStyle = false },
            title = { Text("How do you want to sync?") },
            text = { Text("Line by line: one tap for each line.\nWord by word: one tap for each word.") },
            confirmButton = {
                TextButton(onClick = { askStyle = false; onImportText(rawText, false); onDismiss() }) { Text("Word by word") }
            },
            dismissButton = {
                TextButton(onClick = { askStyle = false; onImportText(rawText, true); onDismiss() }) { Text("Line by line") }
            }
        )
    }
}
