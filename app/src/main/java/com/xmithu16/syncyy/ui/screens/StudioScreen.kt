package com.xmithu16.syncyy.ui.screens

import com.xmithu16.syncyy.domain.GeminiModels
import com.xmithu16.syncyy.ui.components.ModelMenu
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.MutableTransitionState
import com.xmithu16.syncyy.domain.LINK_FETCH_ENABLED
import androidx.compose.material.icons.rounded.Link
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import com.xmithu16.syncyy.ui.apple.FilterChip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.R
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.TimingMode
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.data.model.isDuet
import com.xmithu16.syncyy.ui.LoopRange
import com.xmithu16.syncyy.ui.SyncyyUiState
import com.xmithu16.syncyy.ui.components.GlassSurface
import com.xmithu16.syncyy.ui.components.HomeGlassHost
import com.xmithu16.syncyy.ui.components.WaveformScrubber
import com.xmithu16.syncyy.ui.components.WordCardGrid
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

@Composable
fun StudioScreen(
    state: SyncyyUiState,
    onOpenDrawer: () -> Unit,
    onNewSession: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenLyricsSheet: () -> Unit,
    onAiSync: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleTimingMode: () -> Unit,
    onTapWord: (WordPointer) -> Unit,
    onLongPressWord: (WordPointer) -> Unit,
    onOpenLineMenu: (Int) -> Unit,
    onOpenAbout: () -> Unit,
    onToggleGlass: () -> Unit,
    loop: LoopRange,
    onCycleLoop: () -> Unit,
    stampFilter: Singer?,
    onSetStampFilter: (Singer?) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveLyrics: () -> Unit,
    onOpenLinkFetch: (Rect) -> Unit,
    onAudioBoxPlaced: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var linkButton by remember { mutableStateOf(Rect.Zero) }
    HomeGlassHost(modifier = modifier.fillMaxSize()) {
    // Soft colour blobs give the glass something to refract
    Canvas(Modifier.fillMaxSize()) {
        drawRect(colors.background)
        listOf(
            Triple(colors.primary, Offset(size.width * 0.1f, size.height * 0.08f), size.width * 0.7f),
            Triple(colors.tertiary, Offset(size.width, size.height * 0.22f), size.width * 0.55f),
            Triple(colors.secondary, Offset(size.width * 0.2f, size.height * 0.6f), size.width * 0.8f)
        ).forEach { (color, center, radius) ->
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), center, radius),
                radius = radius,
                center = center
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassSurface(onClick = onOpenDrawer, height = 48.dp, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Menu, "Open Sessions Drawer", tint = colors.onSurface)
            }
            Spacer(Modifier.weight(1f))
            GlassSurface(onClick = onToggleGlass, height = 48.dp, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.BlurOn,
                    if (state.preferences.glassEnabled) "Turn glass off" else "Turn glass on",
                    tint = if (state.preferences.glassEnabled) colors.primary else colors.onSurfaceVariant
                )
            }
            GlassSurface(onClick = onNewSession, height = 48.dp, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Add, "New Session", tint = colors.primary)
            }
            GlassSurface(onClick = onOpenAbout, height = 48.dp, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Settings, "Settings", tint = colors.onSurface)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(
                painter = painterResource(id = R.drawable.syncyy_mark),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Syncyy", style = MaterialTheme.typography.displaySmall, color = colors.onBackground)
                Text(
                    text = state.project.metadata.title.ifBlank { "Untitled Track" } +
                        if (state.hasUnsavedChanges) " • unsaved" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassSurface(onClick = onToggleTimingMode, height = 36.dp) {
                Text(
                    text = if (state.project.timingMode == TimingMode.BALANCED) "Balanced" else "Strict",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }

        // Interactive Waveform & Millisecond Readout
        WaveformScrubber(
            fileName = state.project.audioFileName,
            isPlaying = state.player.isPlaying,
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            onUndo = onUndo,
            onRedo = onRedo,
            positionMs = state.player.positionMs,
            durationMs = state.player.durationMs,
            playbackSpeed = state.player.playbackSpeed,
            isLoaded = state.player.isLoaded,
            onSeek = onSeek,
            onCycleSpeed = onCycleSpeed,
            onSetSpeed = onSetSpeed,
            onPickAudio = onPickAudio,
            modifier = Modifier.onGloballyPositioned { onAudioBoxPlaced(it.boundsInRoot()) }
        )

        if (LINK_FETCH_ENABLED) {
            GlassSurface(
                onClick = { onOpenLinkFetch(linkButton) },
                height = 44.dp,
                modifier = Modifier.fillMaxWidth().height(44.dp)
                    .onGloballyPositioned { linkButton = it.boundsInRoot() }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Link, null, Modifier.size(18.dp), tint = colors.primary)
                    Text("Link Fetch", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                }
            }
        }

        if (state.player.isLoaded || state.project.lines.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.player.isLoaded) {
                    FilterChip(
                        selected = loop.startMs != null,
                        onClick = onCycleLoop,
                        label = {
                            Text(
                                when {
                                    loop.startMs == null -> "Loop: set A"
                                    loop.endMs == null -> "Loop: set B"
                                    else -> "Looping, tap to clear"
                                }
                            )
                        }
                    )
                }
                if (state.project.lines.isNotEmpty()) {
                    FilterChip(selected = false, onClick = onSaveLyrics, label = { Text("Save lyrics") })
                }
                if (state.project.isDuet) {
                    listOf(null to "All", Singer.ONE to "Singer 1", Singer.TWO to "Singer 2", Singer.BOTH to "Both")
                        .forEach { (singer, label) ->
                            FilterChip(
                                selected = stampFilter == singer,
                                onClick = { onSetStampFilter(singer) },
                                label = { Text(label) }
                            )
                        }
                }
            }
        }

        // Lyric tools appear once there are lyrics; the dock covers the empty state
        if (state.project.lines.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassSurface(onClick = onOpenLyricsSheet, height = 52.dp, modifier = Modifier.weight(1f).height(52.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lyrics, null, Modifier.size(18.dp), tint = colors.onSurface)
                    Text(
                        if (state.project.lines.isEmpty()) "Import Lyrics" else "Edit / Import",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface
                    )
                }
            }
            val models = remember { MutableTransitionState(false) }
            val haptics = LocalHapticFeedback.current
            Box(Modifier.weight(1f)) {
                GlassSurface(
                    onClick = { if (!state.isAiSyncing) onAiSync() },
                    onLongClick = {
                        if (!state.isAiSyncing) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            models.targetState = true
                        }
                    },
                    height = 52.dp,
                    tint = colors.primary.copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.isAiSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            GeminiStarIcon(modifier = Modifier.size(18.dp))
                        }
                        Text(
                            if (state.isAiSyncing) "Syncing..." else "AI Sync (Beta)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                    }
                }
                ModelMenu(models, GeminiModels.find(state.preferences.geminiModel).id) {
                    onSelectModel(it.id)
                    models.targetState = false
                }
            }
        }
        }

        if (state.project.lines.isEmpty()) {
            // Plain Material here: ported glass ignores scroll clipping
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 180.dp)
            ) {
                Text("Let's sync a song", style = MaterialTheme.typography.displaySmall, color = colors.onBackground)
                Text(
                    "Add a track, drop in lyrics, then stamp each word.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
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

            LinearProgressIndicator(
                progress = {
                    if (state.totalWordCount == 0) 0f else state.stampedCount.toFloat() / state.totalWordCount
                },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )

            WordCardGrid(
                showWordTimes = state.preferences.showWordTimes,
                isDuet = state.project.isDuet,
                singerOne = state.project.metadata.singerOne,
                singerTwo = state.project.metadata.singerTwo,
                lines = state.project.lines,
                balancedTimings = state.balancedTimings,
                selectedPointer = state.selectedPointer,
                activePlaybackWordId = state.activePlaybackWordId,
                activePlaybackLineId = state.activePlaybackLineId,
                activeWordIds = state.activeWordIds,
                activeLineIds = state.activeLineIds,
                isPlaying = state.player.isPlaying,
                onTapWord = onTapWord,
                onLongPressWord = onLongPressWord,
                onOpenLineMenu = onOpenLineMenu,
                marker = state.preferences.wordMarker,
                modifier = Modifier.weight(1f)
            )
        }
    }
    }
}

@Composable
fun GeminiStarIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx, cy, w, cy)
            quadraticTo(cx, cy, cx, h)
            quadraticTo(cx, cy, 0f, cy)
            quadraticTo(cx, cy, cx, 0f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF60A5FA),
                    Color(0xFFA78BFA),
                    Color(0xFFF472B6)
                )
            )
        )
    }
}
