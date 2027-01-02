package com.xmithu16.syncyy.ui.components

import com.xmithu16.syncyy.ui.apple.PressSurface
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

@Composable
fun WaveformScrubber(
    fileName: String?,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    isLoaded: Boolean,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onPickAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.weight(1f)) {
                PressSurface(
                    onClick = onPickAudio,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = fileName ?: "Tap to load audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (fileName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(42.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", Modifier.size(20.dp))
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(42.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", Modifier.size(20.dp))
            }

            SpeedButton(speed = playbackSpeed, onCycle = onCycleSpeed, onSetSpeed = onSetSpeed)
        }

        WavySlider(positionMs, durationMs, isLoaded, isPlaying, onSeek)

        // Millisecond tabular monospace timestamp readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = TtmlExporter.formatDisplayTime(positionMs),
                style = TabularMonoStyle,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = TtmlExporter.formatDisplayTime(durationMs),
                style = TabularMonoStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Material expressive style: wavy played part, straight rest, tall handle. */
@Composable
private fun WavySlider(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit
) {
    val active = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
    val seek by rememberUpdatedState(onSeek)
    var drag by remember { mutableStateOf<Float?>(null) }
    val fraction = drag ?: if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val amplitude by animateFloatAsState(if (isPlaying && drag == null) 3f else 0f, label = "Amplitude")
    val phase by rememberInfiniteTransition(label = "Wave").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "WavePhase"
    )

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .semantics {
                contentDescription = "Song position"
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { seek((it * durationMs).toLong()); true }
            }
            .pointerInput(durationMs, enabled) {
                if (!enabled || durationMs <= 0L) return@pointerInput
                val inset = 4.dp.toPx()
                detectTapGestures { seek((((it.x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f) * durationMs).toLong()) }
            }
            .pointerInput(durationMs, enabled) {
                if (!enabled || durationMs <= 0L) return@pointerInput
                val inset = 4.dp.toPx()
                fun at(x: Float) = ((x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { drag = at(it.x) },
                    onDragEnd = { drag = null },
                    onDragCancel = { drag = null }
                ) { change, _ ->
                    change.consume()
                    val next = at(change.position.x)
                    drag = next
                    seek((next * durationMs).toLong())
                }
            }
    ) {
        val inset = 4.dp.toPx()
        // Only follow the wave while it shows, so a paused song doesn't redraw every frame
        val shift = if (amplitude > 0.01f) phase else 0f
        val width = size.width - 2 * inset
        val mid = size.height / 2
        val head = inset + width * fraction
        val gap = 7.dp.toPx()
        val line = Stroke(4.dp.toPx(), cap = StrokeCap.Round)

        if (head - gap > inset) {
            val path = Path()
            val wave = 28.dp.toPx()
            var x = inset
            path.moveTo(x, mid + sin(x / wave * 2 * PI.toFloat() - shift) * amplitude.dp.toPx())
            while (x < head - gap) {
                x = minOf(x + 3f, head - gap)
                path.lineTo(x, mid + sin(x / wave * 2 * PI.toFloat() - shift) * amplitude.dp.toPx())
            }
            drawPath(path, active, style = line)
        }
        if (head + gap < inset + width) {
            drawLine(rest, Offset(head + gap, mid), Offset(inset + width, mid), 4.dp.toPx(), StrokeCap.Round)
        }
        drawLine(active, Offset(head, mid - 13.dp.toPx()), Offset(head, mid + 13.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
    }
}
