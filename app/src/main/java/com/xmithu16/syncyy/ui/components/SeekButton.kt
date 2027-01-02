package com.xmithu16.syncyy.ui.components

import com.xmithu16.syncyy.ui.apple.PressSurface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import java.util.Locale

private val STEPS = listOf(500, 1000, 2000, 5000, 10000)

private fun seconds(ms: Int) =
    String.format(Locale.US, "%.1f", ms / 1000f).removeSuffix(".0") + "s"

/** Tap to jump by the chosen step. Hold to choose another step, which also jumps. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SeekButton(
    forward: Boolean,
    stepMs: Int,
    enabled: Boolean,
    onSeekBy: (Long) -> Unit,
    onSetStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val open = remember { MutableTransitionState(false) }
    val haptics = LocalHapticFeedback.current
    val sign = if (forward) 1 else -1

    Box(modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
                .combinedClickable(
                    enabled = enabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeekBy(sign * stepMs.toLong())
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        open.targetState = true
                    }
                )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (forward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    contentDescription = if (forward) "Forward. Hold to choose how far" else "Back. Hold to choose how far",
                    modifier = Modifier.size(18.dp)
                )
                Text(seconds(stepMs), style = MaterialTheme.typography.labelSmall)
            }
        }

        if (open.currentState || open.targetState) {
            Popup(
                popupPositionProvider = AboveOrBelow,
                onDismissRequest = { open.targetState = false },
                properties = PopupProperties(focusable = true)
            ) {
                AnimatedVisibility(
                    visibleState = open,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 300f), initialScale = 0.3f) +
                        slideInVertically(spring(dampingRatio = 0.55f, stiffness = 300f)) { it / 2 } + fadeIn(),
                    exit = scaleOut(targetScale = 0.3f) + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        STEPS.reversed().forEach { ms ->
                            PressSurface(
                                onClick = {
                                    onSetStep(ms)
                                    onSeekBy(sign * ms.toLong())
                                    open.targetState = false
                                },
                                shape = CircleShape,
                                shadowElevation = 6.dp,
                                color = if (ms == stepMs) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text((if (forward) "+" else "−") + seconds(ms), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
