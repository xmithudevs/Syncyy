package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle

@Composable
fun WaveformScrubber(
    fileName: String?,
    waveform: List<Float>,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    isLoaded: Boolean,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onPickAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val needleColor = MaterialTheme.colorScheme.onSurface
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val bars = if (waveform.isEmpty()) List(72) { 0.22f } else waveform
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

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
            Surface(
                onClick = onPickAudio,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = fileName ?: "Tap to load audio (MP3, FLAC, WAV, M4A)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (fileName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                onClick = onCycleSpeed,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "${playbackSpeed}x",
                    style = TabularMonoStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Interactive waveform canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(durationMs, isLoaded) {
                    if (!isLoaded || durationMs <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek((ratio * durationMs).toLong())
                    }
                }
                .pointerInput(durationMs, isLoaded) {
                    if (!isLoaded || durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek((ratio * durationMs).toLong())
                    }
                }
        ) {
            val count = bars.size
            val gap = 3.dp.toPx()
            val totalGap = gap * (count - 1).coerceAtLeast(0)
            val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2f)
            val centerY = size.height / 2f

            bars.forEachIndexed { index, amp ->
                val x = index * (barWidth + gap)
                val barProgress = index.toFloat() / count.toFloat()
                val h = (amp.coerceIn(0.1f, 1f) * size.height).coerceAtLeast(4.dp.toPx())
                val color = if (barProgress <= progress) activeColor else inactiveColor
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, centerY - h / 2f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            // Playhead needle
            if (isLoaded && durationMs > 0L) {
                val headX = progress * size.width
                drawLine(
                    color = needleColor,
                    start = Offset(headX, 0f),
                    end = Offset(headX, size.height),
                    strokeWidth = 1.75.dp.toPx()
                )
            }
        }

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
