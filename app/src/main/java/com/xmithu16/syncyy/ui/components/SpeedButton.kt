package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.xmithu16.syncyy.ui.theme.TabularMonoStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MIN_SPEED = 0.25f
private const val MAX_SPEED = 2f

private fun label(speed: Float) =
    String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.') + "x"

private fun snap(speed: Float) = (speed.coerceIn(MIN_SPEED, MAX_SPEED) * 20).roundToInt() / 20f

/** Opens above the button when there is room, otherwise below it. */
internal object AboveOrBelow : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - popupContentSize.height
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom)
    }
}

/** Pitch in semitones, shared by every speed button. */
data class PitchControl(val semitones: Int = 0, val set: (Int) -> Unit = {})

val LocalPitchControl = compositionLocalOf { PitchControl() }

/** Tap to cycle speeds; press and hold for a liquid slider. */
@Composable
fun SpeedButton(
    speed: Float,
    onCycle: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = remember { MutableTransitionState(false) }
    var dragging by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(speed) }
    val current by rememberUpdatedState(speed)
    val cycle by rememberUpdatedState(onCycle)
    val set by rememberUpdatedState(onSetSpeed)
    val haptics = LocalHapticFeedback.current
    val open = visible.targetState

    fun change(value: Float) {
        val next = value.coerceIn(MIN_SPEED, MAX_SPEED)
        if (snap(next) != snap(draft)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            set(snap(next))
        }
        draft = next
    }

    fun show() {
        draft = current
        visible.targetState = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (open) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "SpeedButtonScale"
    )

    Box(modifier) {
        Surface(
            shape = CircleShape,
            color = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (open) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size((46 * buttonScale).dp)
                .clip(CircleShape)
                .pointerInput(Unit) { detectTapGestures(onTap = { cycle() }, onLongPress = {}) }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { dragging = true; show() },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { pointer, amount ->
                        pointer.consume()
                        change(draft - amount.y / 180.dp.toPx() * (MAX_SPEED - MIN_SPEED))
                    }
                }
                .semantics(mergeDescendants = true) {
                    contentDescription = "Playback speed. Hold for slider"
                    onClick { cycle(); true }
                    onLongClick { show(); true }
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(label(speed), style = TabularMonoStyle)
            }
        }

        if (visible.currentState || visible.targetState) {
            Popup(
                popupPositionProvider = AboveOrBelow,
                onDismissRequest = { visible.targetState = false },
                properties = PopupProperties(focusable = !dragging)
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 300f), initialScale = 0.3f) + fadeIn(),
                    exit = scaleOut(targetScale = 0.3f) + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shadowElevation = 12.dp,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(label(speed), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            LiquidTube((draft - MIN_SPEED) / (MAX_SPEED - MIN_SPEED)) { fraction ->
                                change(MIN_SPEED + fraction * (MAX_SPEED - MIN_SPEED))
                            }
                            TextButton(onClick = { change(1f) }) { Text("1x") }
                            val pitch = LocalPitchControl.current
                            Text("Pitch", style = MaterialTheme.typography.labelSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { pitch.set(pitch.semitones - 1) }) { Text("−") }
                                TextButton(onClick = { pitch.set(0) }) {
                                    Text(if (pitch.semitones > 0) "+${pitch.semitones}" else "${pitch.semitones}")
                                }
                                TextButton(onClick = { pitch.set(pitch.semitones + 1) }) { Text("+") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidTube(level: Float, onLevel: (Float) -> Unit) {
    val emit by rememberUpdatedState(onLevel)
    val fill by animateFloatAsState(level, spring(dampingRatio = 0.6f, stiffness = 400f), label = "Liquid")
    val waves = rememberInfiniteTransition(label = "Waves")
    val phase by waves.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "Phase"
    )
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(
        Modifier
            .size(width = 56.dp, height = 180.dp)
            .clip(RoundedCornerShape(28.dp))
            .pointerInput(Unit) {
                detectTapGestures { emit((1f - it.y / size.height).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    emit((1f - change.position.y / size.height).coerceIn(0f, 1f))
                }
            }
    ) {
        drawRect(track)
        val top = size.height * (1f - fill.coerceIn(0f, 1f))
        listOf(0f to 0.45f, PI.toFloat() to 1f).forEach { (shift, alpha) ->
            val path = Path().apply {
                moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width + 4f) {
                    lineTo(x, top + sin(x / size.width * 2 * PI.toFloat() + phase + shift) * 4.dp.toPx())
                    x += 4f
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, color.copy(alpha = alpha))
        }
        drawCircle(track.copy(alpha = 0.5f), radius = 3.dp.toPx(), center = Offset(size.width / 2, size.height - 14.dp.toPx()))
    }
}
