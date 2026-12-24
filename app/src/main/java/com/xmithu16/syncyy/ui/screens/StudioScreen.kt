package com.xmithu16.syncyy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.data.model.TimingMode
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.ui.SyncyyUiState
import com.xmithu16.syncyy.ui.components.WaveformScrubber
import com.xmithu16.syncyy.ui.components.WordCardGrid
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

@Composable
fun StudioScreen(
    state: SyncyyUiState,
    onPickAudio: () -> Unit,
    onOpenLyricsSheet: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleTimingMode: () -> Unit,
    onTapWord: (WordPointer) -> Unit,
    onLongPressWord: (WordPointer) -> Unit,
    onOpenLineMenu: (Int) -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Restrained Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Syncyy",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "by xMithu16",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Strict / Balanced Switch Pill
                val isBalanced = state.project.timingMode == TimingMode.BALANCED
                Surface(
                    onClick = onToggleTimingMode,
                    shape = CircleShape,
                    color = if (isBalanced) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = if (isBalanced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isBalanced) "Balanced" else "Strict",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBalanced) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onOpenLyricsSheet,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Import lyrics",
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About Syncyy",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Interactive Waveform & Millisecond Readout
        WaveformScrubber(
            fileName = state.project.audioFileName,
            waveform = state.waveform,
            positionMs = state.player.positionMs,
            durationMs = state.player.durationMs,
            playbackSpeed = state.player.playbackSpeed,
            isLoaded = state.player.isLoaded,
            onSeek = onSeek,
            onCycleSpeed = onCycleSpeed,
            onPickAudio = onPickAudio
        )

        if (state.project.lines.isEmpty()) {
            // Clean empty state
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 140.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                        .border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable { onOpenLyricsSheet() }
                        .padding(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Ready to Sync",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Load an audio track (MP3, FLAC, WAV, OGG, M4A) and paste lyrics or import an .lrc file to generate word cards.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Subtle progress readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.project.lines.size} lines • Tap card to seek, long-press to edit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${state.stampedCount}/${state.totalWordCount}",
                    style = TabularMonoStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            WordCardGrid(
                lines = state.project.lines,
                balancedTimings = state.balancedTimings,
                selectedPointer = state.selectedPointer,
                activePlaybackWordId = state.activePlaybackWordId,
                activePlaybackLineId = state.activePlaybackLineId,
                isPlaying = state.player.isPlaying,
                onTapWord = onTapWord,
                onLongPressWord = onLongPressWord,
                onOpenLineMenu = onOpenLineMenu,
                contentPadding = PaddingValues(bottom = 175.dp),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
