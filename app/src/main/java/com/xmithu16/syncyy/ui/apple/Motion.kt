package com.xmithu16.syncyy.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/** The springs used everywhere, so the whole app moves the same way. */
object AppleSpring {
    val press = tween<Float>(durationMillis = 90)
    val release = spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
    val slide = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
}

/** True while a finger is down, false when it lifts or scrolls away. */
private fun InteractionSource.presses(): Flow<Boolean> = channelFlow {
    val down = mutableSetOf<PressInteraction.Press>()
    interactions.collect {
        when (it) {
            is PressInteraction.Press -> down.add(it)
            is PressInteraction.Release -> down.remove(it.press)
            is PressInteraction.Cancel -> down.remove(it.press)
        }
        send(down.isNotEmpty())
    }
}

/** Shrinks, then bounces back. Even a quick tap gets the full press first. */
private suspend fun Animatable<Float, *>.follow(source: InteractionSource, depth: Float, onFrame: () -> Unit = {}) {
    kotlinx.coroutines.coroutineScope {
        var pressing: Job? = null
        var releasing: Job? = null
        source.presses().collect { down ->
            if (down) {
                releasing?.cancel()
                pressing = launch { animateTo(depth, AppleSpring.press) { onFrame() } }
            } else {
                val wait = pressing
                releasing = launch {
                    wait?.join()
                    animateTo(1f, AppleSpring.release) { onFrame() }
                }
            }
        }
    }
}

/** Replaces the Material ripple on every plain `clickable`. */
object BounceIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = BounceNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = 31
}

private class BounceNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val amount = Animatable(1f)

    override fun onAttach() {
        coroutineScope.launch { amount.follow(source, 0.95f) { invalidateDraw() } }
    }

    override fun ContentDrawScope.draw() {
        scale(amount.value) { this@draw.drawContent() }
    }
}

/** Bouncy click that scales the whole control, background and all. Put it before the background. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.appleClick(
    enabled: Boolean = true,
    depth: Float = 0.93f,
    role: Role = Role.Button,
    interaction: MutableInteractionSource? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val source = interaction ?: remember { MutableInteractionSource() }
    val amount = remember { Animatable(1f) }
    LaunchedEffect(source) { amount.follow(source, depth) }
    graphicsLayer {
        scaleX = amount.value
        scaleY = amount.value
    }.combinedClickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = role,
        onLongClick = onLongClick,
        onClick = onClick
    )
}
