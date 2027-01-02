package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import com.xmithu16.syncyy.ui.apple.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.xmithu16.syncyy.ui.apple.OutlinedButton
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import com.xmithu16.syncyy.ui.apple.RangeSlider
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.data.model.BalancedWordTiming
import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.WordPointer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordEditSheet(
    pointer: WordPointer,
    line: LyricLine,
    onDismiss: () -> Unit,
    onUpdateWordText: (WordPointer, String) -> Unit,
    onSplitWord: (WordPointer) -> Unit,
    onMergeWithNext: (WordPointer) -> Unit,
    onAddWordAfter: (WordPointer, String) -> Unit,
    onMoveWord: (WordPointer, Int) -> Unit,
    onClearTiming: (WordPointer) -> Unit,
    onDeleteWord: (WordPointer) -> Unit,
    onSetLineRole: (Int, LineRole) -> Unit,
    onAddInstrumentalAfter: (Int) -> Unit,
    onDeleteLine: (Int) -> Unit,
    onSetSinger: (Int, Singer) -> Unit,
    timing: BalancedWordTiming?,
    earliestMs: Long,
    latestMs: Long?,
    onSetTiming: (WordPointer, Long, Long) -> Unit,
    onPlayRange: (Long, Long) -> Unit,
    onRedoLine: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val word = line.words.getOrNull(pointer.wordIndex)
    var editedText by remember(pointer, word?.text) { mutableStateOf(word?.text ?: "") }
    var newWordText by remember { mutableStateOf("") }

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
                text = if (line.isInstrumental) "Line ${pointer.lineIndex + 1} • Instrumental" else "Edit Word & Line ${pointer.lineIndex + 1}",
                style = MaterialTheme.typography.titleMedium
            )

            if (!line.isInstrumental && word != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        label = { Text("Word text") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onUpdateWordText(pointer, editedText)
                            onDismiss()
                        },
                        enabled = editedText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Save")
                    }
                }

                if (word.isStamped && timing != null) {
                    WordTimingControl(
                        beginMs = timing.beginMs,
                        endMs = timing.endMs,
                        earliestMs = earliestMs,
                        latestMs = latestMs ?: (timing.endMs + 3000L),
                        onChange = { begin, end -> onSetTiming(pointer, begin, end) },
                        onPlay = { onPlayRange(timing.beginMs, timing.endMs) }
                    )
                } else {
                    Text("Stamp this word to set its start and end.", style = MaterialTheme.typography.bodyMedium)
                }

                    if (!line.isInstrumental) {
                        OutlinedButton(
                            onClick = {
                                onRedoLine(pointer.lineIndex)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Redo this line") }
                    }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSplitWord(pointer)
                            onDismiss()
                        },
                        enabled = !line.wholeLine && word.text.length >= 2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CallSplit, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Split")
                    }

                    OutlinedButton(
                        onClick = {
                            onMergeWithNext(pointer)
                            onDismiss()
                        },
                        enabled = !line.wholeLine && pointer.wordIndex < line.words.lastIndex,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CallMerge, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Merge Next")
                    }

                    OutlinedButton(
                        onClick = { onMoveWord(pointer, -1) },
                        enabled = pointer.wordIndex > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Left")
                    }

                    OutlinedButton(
                        onClick = { onMoveWord(pointer, 1) },
                        enabled = pointer.wordIndex < line.words.lastIndex,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Right")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(16.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            onClearTiming(pointer)
                            onDismiss()
                        },
                        enabled = word.isStamped,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Clear, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Time")
                    }

                    OutlinedButton(
                        onClick = {
                            onDeleteWord(pointer)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }

                // Add word after
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newWordText,
                        onValueChange = { newWordText = it },
                        label = { Text("Add word after") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            onAddWordAfter(pointer, newWordText)
                            newWordText = ""
                        },
                        enabled = !line.wholeLine && newWordText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text("Line Role", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineRole.entries.forEach { role ->
                    FilterChip(
                        selected = line.role == role,
                        onClick = { onSetLineRole(pointer.lineIndex, role) },
                        label = {
                            Text(
                                when (role) {
                                    LineRole.MAIN -> "Main Vocal"
                                    LineRole.BACKING -> "Backing (x-bg)"
                                    LineRole.INSTRUMENTAL -> "Instrumental"
                                }
                            )
                        }
                    )
                }
            }

            if (!line.isInstrumental) {
                Text("Duet: who sings this line?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Singer.entries.forEach { singer ->
                        FilterChip(
                            selected = line.singer == singer,
                            onClick = { onSetSinger(pointer.lineIndex, singer) },
                            label = {
                                Text(
                                    when (singer) {
                                        Singer.ONE -> "Singer 1"
                                        Singer.TWO -> "Singer 2"
                                        Singer.BOTH -> "Both"
                                    }
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        onAddInstrumentalAfter(pointer.lineIndex)
                        onDismiss()
                    }
                ) {
                    Text("+ Instrumental Break Below")
                }

                TextButton(
                    onClick = {
                        onDeleteLine(pointer.lineIndex)
                        onDismiss()
                    }
                ) {
                    Text("Delete Line", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private const val MIN_WORD_MS = 120L

/** When this one word starts filling and when it is fully sung. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WordTimingControl(
    beginMs: Long,
    endMs: Long,
    earliestMs: Long,
    latestMs: Long,
    onChange: (Long, Long) -> Unit,
    onPlay: () -> Unit
) {
    val low = minOf(earliestMs, beginMs)
    val high = maxOf(latestMs, endMs, low + MIN_WORD_MS)
    var draft by remember(beginMs, endMs) { mutableStateOf(beginMs.toFloat()..endMs.toFloat()) }
    val from = draft.start.toLong()
    val to = draft.endInclusive.toLong()

    fun apply(begin: Long, end: Long) {
        val b = begin.coerceIn(low, high - MIN_WORD_MS)
        val e = end.coerceIn(b + MIN_WORD_MS, high)
        onChange(b, e)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Word timing", style = MaterialTheme.typography.labelLarge)
        Text(
            "${TtmlExporter.formatDisplayTime(from)} → ${TtmlExporter.formatDisplayTime(to)}  (${to - from} ms)",
            style = TabularMonoStyle,
            color = MaterialTheme.colorScheme.primary
        )
        RangeSlider(
            value = draft,
            onValueChange = { draft = it },
            valueRange = low.toFloat()..high.toFloat(),
            onValueChangeFinished = { apply(draft.start.toLong(), draft.endInclusive.toLong()) }
        )
        listOf("Start" to true, "End" to false).forEach { (label, isStart) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(44.dp))
                listOf(-50L, -10L, 10L, 50L).forEach { step ->
                    TextButton(
                        onClick = {
                            if (isStart) apply(beginMs + step, endMs) else apply(beginMs, endMs + step)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (step > 0) "+$step" else "$step") }
                }
            }
        }
        OutlinedButton(onClick = onPlay) { Text("Play this word") }
    }
}
