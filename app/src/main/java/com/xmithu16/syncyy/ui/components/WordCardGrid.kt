package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import com.xmithu16.syncyy.data.persistence.WordMarker
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.data.model.BalancedLineTiming
import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun WordCardGrid(
    lines: List<LyricLine>,
    balancedTimings: Map<String, BalancedLineTiming>,
    selectedPointer: WordPointer?,
    activePlaybackWordId: String?,
    activePlaybackLineId: String?,
    isPlaying: Boolean,
    onTapWord: (WordPointer) -> Unit,
    onLongPressWord: (WordPointer) -> Unit,
    onOpenLineMenu: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showWordTimes: Boolean = true,
    isDuet: Boolean = false,
    singerOne: String = "",
    singerTwo: String = "",
    activeWordIds: Set<String> = emptySet(),
    activeLineIds: Set<String> = emptySet(),
    marker: WordMarker = WordMarker.UNDERLINE
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    // Subtle haptic feedback when active playback word changes
    LaunchedEffect(activePlaybackWordId, isPlaying) {
        if (isPlaying && activePlaybackWordId != null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Like Apple Music: the line being worked on sits at the top and finished ones leave.
    // While syncing that is the selected line, afterwards it follows the music.
    val selectedLine = selectedPointer?.lineIndex?.let { lines.getOrNull(it) }
    val syncing = selectedLine != null && if (selectedLine.isInstrumental) {
        selectedLine.instrumentalBeginMs == null
    } else {
        selectedLine.words.any { !it.isStamped }
    }
    val playingIndex = lines.indexOfFirst { it.id == activePlaybackLineId }
    val focus = if (syncing || !isPlaying) selectedPointer?.lineIndex ?: -1 else playingIndex

    LaunchedEffect(focus) {
        if (focus !in lines.indices) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == focus }
        if (visible != null) {
            listState.animateScrollBy(visible.offset.toFloat(), tween(550, easing = FastOutSlowInEasing))
        } else {
            listState.animateScrollToItem(focus)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    // Room below the last line so it can reach the top too
    val tail = (maxHeight - 120.dp).coerceAtLeast(180.dp)
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = tail),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(
            items = lines,
            key = { _, line -> line.id }
        ) { lineIndex, line ->
            val lineTiming = balancedTimings[line.id]
            val isActiveLine = line.id in activeLineIds

            val singerColor = when {
                line.isInstrumental -> MaterialTheme.colorScheme.tertiary
                !isDuet || line.singer == Singer.ONE -> MaterialTheme.colorScheme.primary
                line.singer == Singer.TWO -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.tertiary
            }
            val done = if (line.isInstrumental) {
                if (line.instrumentalBeginMs != null) 1 else 0
            } else {
                line.words.count { it.isStamped }
            }
            val total = if (line.isInstrumental) 1 else line.words.size.coerceAtLeast(1)
            val cardShape = RoundedCornerShape(26.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Fade out while sliding off the top
                    .graphicsLayer {
                        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == lineIndex }
                        alpha = if (item == null || item.offset >= 0) 1f
                        else (1f + item.offset * 1.4f / item.size).coerceIn(0f, 1f)
                    }
                    .clip(cardShape)
                    .background(
                        if (isActiveLine) singerColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f)
                    )
                    .border(
                        width = if (isActiveLine) 1.5.dp else 0.75.dp,
                        color = if (isActiveLine) singerColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = cardShape
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Line number with a stamping progress ring. Tap to jump here
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(singerColor.copy(alpha = 0.16f))
                            .clickable { onTapWord(WordPointer(lineIndex, 0)) }
                    ) {
                        CircularProgressIndicator(
                            progress = { done.toFloat() / total },
                            color = singerColor,
                            trackColor = Color.Transparent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "${lineIndex + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        val who = when {
                            line.isInstrumental -> "Instrumental"
                            isDuet && line.singer == Singer.ONE -> singerOne.ifBlank { "Singer 1" }
                            isDuet && line.singer == Singer.TWO -> singerTwo.ifBlank { "Singer 2" }
                            isDuet -> "Both"
                            line.role == LineRole.BACKING -> "Backing"
                            else -> "Vocal"
                        }
                        Text(
                            text = if (isDuet && line.role == LineRole.BACKING) "$who • backing" else who,
                            style = MaterialTheme.typography.labelLarge,
                            color = singerColor,
                            maxLines = 1
                        )
                        Text(
                            text = if (lineTiming != null) {
                                "${TtmlExporter.formatDisplayTime(lineTiming.beginMs)} → ${TtmlExporter.formatDisplayTime(lineTiming.endMs)}"
                            } else {
                                "Not stamped yet"
                            },
                            style = TabularMonoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { onOpenLineMenu(lineIndex) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Line options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (line.isInstrumental) {
                    val ptr = WordPointer(lineIndex, 0)
                    val isSelected = selectedPointer == ptr
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected || isActiveLine) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .combinedClickable(
                                onClick = { onTapWord(ptr) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressWord(ptr)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                lineTiming != null -> "Break • " +
                                    String.format(java.util.Locale.US, "%.1f s", (lineTiming.endMs - lineTiming.beginMs) / 1000f)
                                isSelected -> "Tap STAMP when the break starts"
                                else -> "Instrumental break"
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        line.words.forEachIndexed { wordIndex, word ->
                            val ptr = WordPointer(lineIndex, wordIndex)
                            val isSelected = selectedPointer == ptr
                            val isPlaybackActive = word.id in activeWordIds
                            val balancedWord = lineTiming?.words?.get(word.id)

                            WordCardChip(
                                text = word.text,
                                beginMs = (balancedWord?.beginMs ?: word.beginMs).takeIf { showWordTimes },
                                isSelected = isSelected,
                                isPlaybackActive = isPlaybackActive,
                                isStamped = word.isStamped,
                                marker = marker,
                                onClick = { onTapWord(ptr) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressWord(ptr)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordCardChip(
    text: String,
    beginMs: Long?,
    isSelected: Boolean,
    isPlaybackActive: Boolean,
    isStamped: Boolean,
    marker: WordMarker,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = when {
            isPlaybackActive -> 1.06f
            isSelected -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "WordCardScale"
    )

    // Only the highlight style fills the card, the others draw a mark under the word
    val fill = marker == WordMarker.HIGHLIGHT
    val marked = isPlaybackActive || isSelected
    val markColor = MaterialTheme.colorScheme.primary

    val bgColor by animateColorAsState(
        targetValue = when {
            fill && isPlaybackActive -> MaterialTheme.colorScheme.primary
            fill && isSelected -> MaterialTheme.colorScheme.primaryContainer
            isStamped -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        label = "WordCardBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            fill && marked -> MaterialTheme.colorScheme.primary
            isStamped -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        label = "WordCardBorder"
    )

    val textColor = when {
        fill && isPlaybackActive -> MaterialTheme.colorScheme.onPrimary
        fill && isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (fill && marked) 1.25.dp else 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .drawBehind {
                if (!marked || fill) return@drawBehind
                val y = size.height - 4.dp.toPx()
                val x = size.width / 2f
                val stroke = 2.5.dp.toPx()
                when (marker) {
                    WordMarker.UNDERLINE -> drawLine(
                        markColor, Offset(10.dp.toPx(), y), Offset(size.width - 10.dp.toPx(), y), stroke, StrokeCap.Round
                    )
                    WordMarker.DOT -> drawCircle(markColor, 3.dp.toPx(), Offset(x, y))
                    WordMarker.CROSS -> {
                        val r = 3.dp.toPx()
                        drawLine(markColor, Offset(x - r, y - r), Offset(x + r, y + r), stroke, StrokeCap.Round)
                        drawLine(markColor, Offset(x - r, y + r), Offset(x + r, y - r), stroke, StrokeCap.Round)
                    }
                    WordMarker.HIGHLIGHT -> Unit
                }
            }
            .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isPlaybackActive || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor
        )
        if (beginMs != null) {
            Text(
                text = TtmlExporter.formatDisplayTime(beginMs),
                style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = if (fill && isPlaybackActive) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}
