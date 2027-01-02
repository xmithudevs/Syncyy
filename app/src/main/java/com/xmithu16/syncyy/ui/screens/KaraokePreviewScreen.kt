package com.xmithu16.syncyy.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.OutlinedButton
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.isDuet
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.ui.SyncyyUiState
import com.xmithu16.syncyy.ui.TakeState
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

private const val STAGGER_MS = 45f
private const val SLIDE_MS = 520f
private const val CASCADE_MS = SLIDE_MS + 7 * STAGGER_MS
private const val SOFT_EDGE = 0.25f
private val SlideEasing = CubicBezierEasing(0.25f, 1f, 0.35f, 1f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaraokePreviewScreen(
    state: SyncyyUiState,
    onSeek: (Long) -> Unit,
    take: TakeState,
    onRecord: () -> Unit,
    onPlayTake: () -> Unit,
    onShareTake: () -> Unit,
    cover: Bitmap? = null,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val lines = state.project.lines
    val pos = state.player.positionMs
    val textScale = state.preferences.karaokeTextScale
    val glow = state.preferences.appleMusicBetaStyle
    val blurOthers = state.preferences.blurInactiveLines
    val duet = state.project.isDuet
    val meta = state.project.metadata

    // Apple Music style: the new line moves up first and the ones below follow one by one
    val anchorPx = with(LocalDensity.current) { 56.dp.roundToPx() }
    val clock = remember { Animatable(CASCADE_MS) }
    var shift by remember { mutableFloatStateOf(0f) }
    var pivot by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.activePlaybackLineId) {
        val activeId = state.activePlaybackLineId ?: return@LaunchedEffect
        val idx = lines.indexOfFirst { it.id == activeId }
        if (idx < 0) return@LaunchedEffect
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
        if (item == null) {
            // A big jump, such as a seek, just scrolls there
            shift = 0f
            listState.animateScrollToItem(idx, -anchorPx)
        } else {
            val distance = (item.offset - anchorPx).toFloat()
            pivot = idx
            clock.snapTo(0f)
            shift = distance
            shift = listState.scrollBy(distance)
            clock.animateTo(CASCADE_MS, tween(CASCADE_MS.toInt(), easing = LinearEasing))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                    )
                )
            )
    ) {
        if (cover != null && state.preferences.albumArtBackground) {
            ArtBackground(cover, state.player.isPlaying)
        }
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // Minimalist Karaoke Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.project.metadata.title.ifBlank { "Karaoke Preview" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.project.timingMode.name.lowercase().replaceFirstChar { it.uppercase() }} anti-jump flow",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = TtmlExporter.formatDisplayTime(pos),
                    style = TabularMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.player.isLoaded) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onRecord) { Text(if (take.recording) "Stop" else "Sing along") }
                    if (take.hasTake) {
                        OutlinedButton(onClick = onPlayTake) { Text(if (take.playing) "Stop take" else "Play take") }
                        TextButton(onClick = onShareTake) { Text("Share") }
                    }
                }
                if (take.recording) {
                    Text(
                        "Recording your voice. Use headphones so the track isn't picked up.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Add & stamp lyrics in Studio to preview",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 24.dp,
                        bottom = 420.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = lines,
                        key = { _, line -> line.id }
                    ) { index, line ->
                        val lineTiming = state.balancedTimings[line.id]
                        val isActiveLine = line.id in state.activeLineIds
                        val isPastLine = lineTiming != null && pos > lineTiming.endMs

                        val lineScale by animateFloatAsState(
                            targetValue = if (isActiveLine) 1f else 0.93f,
                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
                            label = "KaraokeLineScale"
                        )
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                isActiveLine -> 1f
                                isPastLine -> 0.34f
                                else -> 0.46f
                            },
                            label = "KaraokeLineAlpha"
                        )

                        val singer = if (duet && !line.isInstrumental) line.singer else Singer.ONE
                        val accent = when (singer) {
                            Singer.ONE -> MaterialTheme.colorScheme.primary
                            Singer.TWO -> MaterialTheme.colorScheme.secondary
                            Singer.BOTH -> MaterialTheme.colorScheme.tertiary
                        }

                        Box(
                            contentAlignment = when (singer) {
                                Singer.ONE -> Alignment.CenterStart
                                Singer.TWO -> Alignment.CenterEnd
                                Singer.BOTH -> Alignment.Center
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val step = (index - pivot + 1).coerceIn(0, 7)
                                    val t = ((clock.value - step * STAGGER_MS) / SLIDE_MS).coerceIn(0f, 1f)
                                    translationY = shift * (1f - SlideEasing.transform(t))
                                }
                                .then(if (blurOthers && !isActiveLine) Modifier.blur(2.dp) else Modifier)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(
                                        when (singer) {
                                            Singer.ONE -> 0f
                                            Singer.TWO -> 1f
                                            Singer.BOTH -> 0.5f
                                        },
                                        0.5f
                                    )
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    alpha = lineAlpha
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = lineTiming != null) {
                                    lineTiming?.let { onSeek(it.beginMs) }
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            if (line.isInstrumental) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = if (isActiveLine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "• • •",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActiveLine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                val fontSize = (if (line.role == LineRole.BACKING) 20.sp else 27.sp) * textScale
                                Column(
                                    horizontalAlignment = when (singer) {
                                        Singer.ONE -> Alignment.Start
                                        Singer.TWO -> Alignment.End
                                        Singer.BOTH -> Alignment.CenterHorizontally
                                    }
                                ) {
                                if (duet) {
                                    Text(
                                        text = when (singer) {
                                            Singer.ONE -> meta.singerOne.ifBlank { "Singer 1" }
                                            Singer.TWO -> meta.singerTwo.ifBlank { "Singer 2" }
                                            Singer.BOTH -> "Both"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(
                                        8.dp,
                                        when (singer) {
                                            Singer.ONE -> Alignment.Start
                                            Singer.TWO -> Alignment.End
                                            Singer.BOTH -> Alignment.CenterHorizontally
                                        }
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    line.words.forEach { word ->
                                        val wt = lineTiming?.words?.get(word.id)
                                        val wordProgress = when {
                                            wt == null -> 0f
                                            pos < wt.beginMs -> 0f
                                            pos >= wt.endMs -> 1f
                                            else -> {
                                                val span = (wt.endMs - wt.beginMs).coerceAtLeast(1L)
                                                ((pos - wt.beginMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                                            }
                                        }
                                        val isWordActive = wt != null && pos in wt.beginMs..wt.endMs
                                        val sung = MaterialTheme.colorScheme.onBackground
                                        val waiting = sung.copy(alpha = 0.38f)
                                        val wordColor = if (isActiveLine) waiting else MaterialTheme.colorScheme.onSurface
                                        val wordLift by animateFloatAsState(
                                            targetValue = if (isWordActive) -2.5f else 0f,
                                            label = "WordLift"
                                        )

                                        // The light slides across the word as it is sung
                                        val sweep = if (isActiveLine) {
                                            val edge = wordProgress * (1f + SOFT_EDGE) - SOFT_EDGE
                                            Brush.horizontalGradient(
                                                0f to sung,
                                                edge.coerceIn(0f, 1f) to sung,
                                                (edge + SOFT_EDGE).coerceIn(0f, 1f) to waiting,
                                                1f to waiting
                                            )
                                        } else {
                                            null
                                        }
                                        val shadow = if (glow && isWordActive) Shadow(accent, blurRadius = 28f) else null

                                        Text(
                                            text = word.text,
                                            fontSize = fontSize,
                                            lineHeight = fontSize * 1.25f,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sweep == null) wordColor else Color.Unspecified,
                                            style = if (sweep != null) {
                                                TextStyle(brush = sweep, shadow = shadow)
                                            } else {
                                                TextStyle.Default
                                            },
                                            modifier = Modifier.graphicsLayer {
                                                translationY = wordLift
                                            }
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The song's cover, huge and soft, slowly turning while it plays. */
@Composable
private fun ArtBackground(cover: Bitmap, isPlaying: Boolean) {
    val turn = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            turn.animateTo(turn.value + 360f, tween(60_000, easing = LinearEasing))
        }
    }
    val image = remember(cover) { cover.asImageBitmap() }
    val shade = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Big enough that no corner shows while it turns
                    scaleX = 2.4f
                    scaleY = 2.4f
                    rotationZ = turn.value
                }
                .blur(40.dp)
        )
        Box(Modifier.fillMaxSize().background(shade.copy(alpha = 0.66f)))
    }
}
