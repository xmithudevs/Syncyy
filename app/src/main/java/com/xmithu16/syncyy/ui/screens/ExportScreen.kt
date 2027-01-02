package com.xmithu16.syncyy.ui.screens

import com.xmithu16.syncyy.domain.ExportCheck
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.xmithu16.syncyy.ui.apple.OutlinedButton
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import com.xmithu16.syncyy.ui.apple.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xmithu16.syncyy.data.model.ProjectMetadata
import com.xmithu16.syncyy.data.model.TimingMode
import com.xmithu16.syncyy.data.model.isDuet
import com.xmithu16.syncyy.ui.components.SectionCard
import com.xmithu16.syncyy.ui.SyncyyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportScreen(
    state: SyncyyUiState,
    onUpdateMetadata: (ProjectMetadata) -> Unit,
    onToggleTimingMode: () -> Unit,
    onSaveProjectJson: () -> Unit,
    onLoadProjectJson: () -> Unit,
    onSaveLrc: () -> Unit,
    lrcText: () -> String,
    onFix: (WordPointer) -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = state.project.metadata
    val isBalanced = state.project.timingMode == TimingMode.BALANCED

    val clipboard = LocalClipboardManager.current
    val progress = if (state.totalWordCount == 0) 0f else state.stampedCount.toFloat() / state.totalWordCount

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 185.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Export", style = MaterialTheme.typography.displaySmall)
                SectionCard("Ready check") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(56.dp))
                        Column {
                            Text("${(progress * 100).toInt()}% stamped", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${state.stampedCount} of ${state.totalWordCount} words • ${state.project.lines.size} lines" +
                                    if (state.project.isDuet) " • duet" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                val problems = remember(state.project.lines) { ExportCheck.problems(state.project.lines) }
                SectionCard("Export checker") {
                    if (state.project.lines.isEmpty()) {
                        Text("Add lyrics first.", style = MaterialTheme.typography.bodyMedium)
                    } else if (problems.isEmpty()) {
                        Text("All good. Nothing missed.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        problems.take(8).forEach { problem ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(problem.message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onFix(problem.pointer) }) { Text("Fix") }
                            }
                        }
                        if (problems.size > 8) {
                            Text("and ${problems.size - 8} more", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                SectionCard("Other formats") {
                    Text(
                        "TTML save and share are in the bar below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSaveLrc, enabled = state.stampedCount > 0) { Text("Save .lrc") }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(lrcText())) },
                            enabled = state.stampedCount > 0
                        ) { Text("Copy LRC") }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(state.ttmlPreview)) },
                            enabled = state.stampedCount > 0
                        ) { Text("Copy TTML") }
                    }
                }
                SectionCard("Duet singers") {
                    OutlinedTextField(
                        value = meta.singerOne,
                        onValueChange = { onUpdateMetadata(meta.copy(singerOne = it)) },
                        label = { Text("Singer 1 name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = meta.singerTwo,
                        onValueChange = { onUpdateMetadata(meta.copy(singerTwo = it)) },
                        label = { Text("Singer 2 name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Metadata Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("TTML Metadata", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = meta.title,
                    onValueChange = { onUpdateMetadata(meta.copy(title = it)) },
                    label = { Text("Track Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = meta.artist,
                        onValueChange = { onUpdateMetadata(meta.copy(artist = it)) },
                        label = { Text("Artist") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.6f)
                    )
                    OutlinedTextField(
                        value = meta.language,
                        onValueChange = { onUpdateMetadata(meta.copy(language = it)) },
                        label = { Text("Lang") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-Jump Balanced Export",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (isBalanced) "Clamps overlaps, fills end times, smooths tiny gaps"
                            else "Strict mode: exports raw stamped timestamps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isBalanced,
                        onCheckedChange = { onToggleTimingMode() }
                    )
                }
            }
        }

        // JSON Project Save / Load
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveProjectJson,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save .json")
                }
                OutlinedButton(
                    onClick = onLoadProjectJson,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Load .json")
                }
            }
        }

        // Live TTML XML Preview
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Live TTML XML Preview", style = MaterialTheme.typography.titleMedium)

                Text(
                    text = state.ttmlPreview.ifBlank { "<!-- Stamp words in Studio to generate TTML -->" },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.75f))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}
