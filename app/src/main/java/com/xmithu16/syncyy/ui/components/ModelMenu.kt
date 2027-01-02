package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.xmithu16.syncyy.domain.GeminiModel
import com.xmithu16.syncyy.domain.GeminiModels
import com.xmithu16.syncyy.ui.apple.appleClick
import kotlinx.coroutines.delay

/** Hangs under the button, right edges lined up. */
private object UnderButton : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ) = IntOffset(
        (anchorBounds.right - popupContentSize.width)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
        anchorBounds.bottom
    )
}

/** The Gemini model list that flows out of the AI Sync button. */
@Composable
fun ModelMenu(
    visible: MutableTransitionState<Boolean>,
    selected: String,
    onSelect: (GeminiModel) -> Unit
) {
    if (!visible.currentState && !visible.targetState) return
    val origin = TransformOrigin(0.75f, 0f)
    Popup(
        popupPositionProvider = UnderButton,
        onDismissRequest = { visible.targetState = false },
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = scaleIn(spring(dampingRatio = 0.62f, stiffness = 320f), 0.3f, origin) + fadeIn(),
            exit = scaleOut(spring(stiffness = 600f), 0.3f, origin) + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 12.dp,
                modifier = Modifier.padding(12.dp)
            ) {
                Column(
                    Modifier
                        .width(248.dp)
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    Text(
                        "Gemini model",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    GeminiModels.all.forEachIndexed { index, model ->
                        ModelRow(index, model, model.id == selected) { onSelect(model) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelRow(index: Int, model: GeminiModel, selected: Boolean, onClick: () -> Unit) {
    val arrive = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 35L)
        arrive.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 350f))
    }
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer {
                alpha = arrive.value.coerceIn(0f, 1f)
                translationY = (1f - arrive.value) * -14.dp.toPx()
            }
            .fillMaxWidth()
            .appleClick(depth = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(model.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            Text(model.note, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Rounded.Check, "Selected", Modifier.size(18.dp), tint = colors.primary)
    }
}
