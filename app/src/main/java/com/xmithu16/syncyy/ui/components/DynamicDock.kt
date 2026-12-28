package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.ui.SyncyyDestination
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun DynamicDock(
    hazeState: HazeState,
    destination: SyncyyDestination,
    hasLyrics: Boolean,
    hasAudio: Boolean,
    isPlaying: Boolean,
    playbackSpeed: Float,
    canUndo: Boolean,
    onSelectDestination: (SyncyyDestination) -> Unit,
    onStamp: () -> Unit,
    onRestamp: () -> Unit,
    onUndo: () -> Unit,
    canRedo: Boolean,
    onRedo: () -> Unit,
    holdToStamp: Boolean,
    onStampPress: () -> Unit,
    onStampRelease: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRestartPlayback: () -> Unit,
    onCycleSpeed: () -> Unit,
    onImportAudio: () -> Unit,
    onOpenLyricsSheet: () -> Unit,
    onSaveTtml: () -> Unit,
    onShareTtml: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(34.dp)
    val glassOn = LocalGlassSettings.current.enabled

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 24.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(dockShape)
                .then(
                    if (glassOn) {
                        Modifier
                            .hazeChild(
                                state = hazeState,
                                style = HazeMaterials.thin(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            )
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f))
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                    }
                )
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    shape = dockShape
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dynamic context-aware primary action deck
            AnimatedContent(
                targetState = Triple(destination, hasLyrics, hasAudio),
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith
                        (fadeOut() + scaleOut(targetScale = 0.96f))
                },
                label = "DockContextDeck"
            ) { (dest, lyricsReady, audioReady) ->
                when (dest) {
                    SyncyyDestination.STUDIO -> {
                        if (lyricsReady) {
                            StudioStampDeck(
                                isPlaying = isPlaying,
                                hasAudio = audioReady,
                                canUndo = canUndo,
                                onTogglePlayPause = onTogglePlayPause,
                                onUndo = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUndo()
                                },
                                canRedo = canRedo,
                                onRedo = onRedo,
                                holdToStamp = holdToStamp,
                                onStampPress = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStampPress()
                                },
                                onStampRelease = onStampRelease,
                                onRestamp = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRestamp()
                                },
                                onStamp = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStamp()
                                }
                            )
                        } else {
                            EmptyStudioDeck(
                                hasAudio = audioReady,
                                onImportAudio = onImportAudio,
                                onOpenLyricsSheet = onOpenLyricsSheet
                            )
                        }
                    }

                    SyncyyDestination.PREVIEW -> {
                        PreviewTransportDeck(
                            isPlaying = isPlaying,
                            hasAudio = audioReady,
                            playbackSpeed = playbackSpeed,
                            onRestart = onRestartPlayback,
                            onTogglePlayPause = onTogglePlayPause,
                            onCycleSpeed = onCycleSpeed
                        )
                    }

                    SyncyyDestination.EXPORT -> {
                        ExportActionDeck(
                            hasLyrics = lyricsReady,
                            onSaveTtml = onSaveTtml,
                            onShareTtml = onShareTtml
                        )
                    }
                }
            }

            // Sleek floating mode switcher capsule
            DockModeSwitcher(
                destination = destination,
                onSelect = { dest ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectDestination(dest)
                }
            )
        }
    }
}

@Composable
private fun StudioStampDeck(
    isPlaying: Boolean,
    hasAudio: Boolean,
    canUndo: Boolean,
    onTogglePlayPause: () -> Unit,
    onUndo: () -> Unit,
    onRestamp: () -> Unit,
    onStamp: () -> Unit,
    canRedo: Boolean,
    onRedo: () -> Unit,
    holdToStamp: Boolean,
    onStampPress: () -> Unit,
    onStampRelease: () -> Unit
) {
    var held by remember { mutableStateOf(false) }
    val press by rememberUpdatedState(onStampPress)
    val release by rememberUpdatedState(onStampRelease)
    val stampInteraction = remember { MutableInteractionSource() }
    val isPressed by stampInteraction.collectIsPressedAsState()
    val stampScale by animateFloatAsState(
        targetValue = if (isPressed || held) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "StampScale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Play / Pause circular pill
        Surface(
            onClick = onTogglePlayPause,
            enabled = hasAudio,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (hasAudio) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Undo button
        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Redo,
                contentDescription = "Redo",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (canRedo) 1f else 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        // Re-stamp button
        IconButton(
            onClick = onRestamp,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = "Re-stamp current word",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }

        // Ergonomic large STAMP pill: tap, or press and hold in hold mode
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .graphicsLayer {
                    scaleX = stampScale
                    scaleY = stampScale
                }
                .clip(RoundedCornerShape(24.dp))
                .then(
                    if (holdToStamp) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                held = true
                                press()
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    held = false
                                    release()
                                }
                            })
                        }
                    } else {
                        Modifier.clickable(interactionSource = stampInteraction, indication = null, onClick = onStamp)
                    }
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (holdToStamp) "HOLD" else "STAMP",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun EmptyStudioDeck(
    hasAudio: Boolean,
    onImportAudio: () -> Unit,
    onOpenLyricsSheet: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onImportAudio,
            shape = RoundedCornerShape(22.dp),
            color = if (hasAudio) {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hasAudio) "Change Audio" else "Import Audio",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Surface(
            onClick = onOpenLyricsSheet,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Add Lyrics",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PreviewTransportDeck(
    isPlaying: Boolean,
    hasAudio: Boolean,
    playbackSpeed: Float,
    onRestart: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onRestart,
            enabled = hasAudio,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = "Restart",
                modifier = Modifier.size(20.dp)
            )
        }

        Surface(
            onClick = onTogglePlayPause,
            enabled = hasAudio,
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPlaying) "Pause Preview" else "Play Karaoke",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Surface(
            onClick = onCycleSpeed,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
            modifier = Modifier.height(44.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                Text(
                    text = "${playbackSpeed}x",
                    style = TabularMonoStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ExportActionDeck(
    hasLyrics: Boolean,
    onSaveTtml: () -> Unit,
    onShareTtml: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onSaveTtml,
            enabled = hasLyrics,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Save .ttml", style = MaterialTheme.typography.labelLarge)
            }
        }

        Surface(
            onClick = onShareTtml,
            enabled = hasLyrics,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            modifier = Modifier
                .weight(0.75f)
                .height(46.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Share", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DockModeSwitcher(
    destination: SyncyyDestination,
    onSelect: (SyncyyDestination) -> Unit
) {
    val items = listOf(
        Triple(SyncyyDestination.STUDIO, "Studio", Icons.Rounded.GraphicEq),
        Triple(SyncyyDestination.PREVIEW, "Preview", Icons.Rounded.AutoAwesome),
        Triple(SyncyyDestination.EXPORT, "Export", Icons.Rounded.Download)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (dest, label, icon) ->
            val selected = destination == dest
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
                label = "DockTabBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "DockTabFg"
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .clickable { onSelect(dest) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = fg
                )
            }
        }
    }
}
