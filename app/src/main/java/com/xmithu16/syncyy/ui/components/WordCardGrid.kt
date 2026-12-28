package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material3.IconButton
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
    contentPadding: PaddingValues = PaddingValues(bottom = 180.dp),
    modifier: Modifier = Modifier,
    showWordTimes: Boolean = true,
    isDuet: Boolean = false,
    singerOne: String = "",
    singerTwo: String = "",
    activeWordIds: Set<String> = emptySet(),
    activeLineIds: Set<String> = emptySet()
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    // Subtle haptic feedback when active playback word changes
    LaunchedEffect(activePlaybackWordId, isPlaying) {
        if (isPlaying && activePlaybackWordId != null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Auto-scroll to active playback line during playback
    LaunchedEffect(activePlaybackLineId, isPlaying) {
        if (isPlaying && activePlaybackLineId != null) {
            val idx = lines.indexOfFirst { it.id == activePlaybackLineId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        itemsIndexed(
            items = lines,
            key = { _, line -> line.id }
        ) { lineIndex, line ->
            val lineTiming = balancedTimings[line.id]
            val isActiveLine = line.id in activeLineIds

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isActiveLine) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                        }
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (isActiveLine) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Line header: Line index + role badge + line range + menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "L${lineIndex + 1}",
                            style = TabularMonoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (line.role == LineRole.BACKING) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "BG VOCAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        } else if (line.role == LineRole.INSTRUMENTAL) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "INSTRUMENTAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        if (isDuet && !line.isInstrumental) {
                            Text(
                                text = when (line.singer) {
                                    Singer.ONE -> singerOne.ifBlank { "Singer 1" }
                                    Singer.TWO -> singerTwo.ifBlank { "Singer 2" }
                                    Singer.BOTH -> "Both"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (line.singer) {
                                    Singer.ONE -> MaterialTheme.colorScheme.primary
                                    Singer.TWO -> MaterialTheme.colorScheme.secondary
                                    Singer.BOTH -> MaterialTheme.colorScheme.tertiary
                                },
                                maxLines = 1
                            )
                        }
                        if (lineTiming != null) {
                            Text(
                                text = "${TtmlExporter.formatDisplayTime(lineTiming.beginMs)} → ${TtmlExporter.formatDisplayTime(lineTiming.endMs)}",
                                style = TabularMonoStyle,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        }
                    }

                    IconButton(
                        onClick = { onOpenLineMenu(lineIndex) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Line options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (line.isInstrumental) {
                    val ptr = WordPointer(lineIndex, 0)
                    val isSelected = selectedPointer == ptr
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .combinedClickable(
                                onClick = { onTapWord(ptr) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressWord(ptr)
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Instrumental Break",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordCardChip(
    text: String,
    beginMs: Long?,
    isSelected: Boolean,
    isPlaybackActive: Boolean,
    isStamped: Boolean,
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

    val bgColor by animateColorAsState(
        targetValue = when {
            isPlaybackActive -> MaterialTheme.colorScheme.primary
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isStamped -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        label = "WordCardBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaybackActive -> MaterialTheme.colorScheme.primary
            isSelected -> MaterialTheme.colorScheme.primary
            isStamped -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        label = "WordCardBorder"
    )

    val textColor = when {
        isPlaybackActive -> MaterialTheme.colorScheme.onPrimary
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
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
                width = if (isSelected || isPlaybackActive) 1.25.dp else 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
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
                color = if (isPlaybackActive) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}
