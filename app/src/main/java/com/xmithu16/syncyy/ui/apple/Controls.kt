package com.xmithu16.syncyy.ui.apple

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/*
 * Apple-style controls. They keep the Material names and parameters,
 * so screens only swap their imports.
 */

private val Capsule = RoundedCornerShape(50)

/** Soft gray used behind secondary controls, like iOS "fill" colors. */
@Composable
fun fillColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

@Composable
private fun BaseButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    container: Color,
    content: Color,
    minHeight: Dp,
    body: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .appleClick(enabled = enabled, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .defaultMinSize(minWidth = 44.dp, minHeight = minHeight)
            .clip(shape)
            .background(container)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)) { body() }
        }
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule,
    colors: ButtonColors? = null,
    content: @Composable RowScope.() -> Unit
) = BaseButton(
    onClick, modifier, enabled, shape,
    colors?.containerColor ?: MaterialTheme.colorScheme.primary,
    colors?.contentColor ?: MaterialTheme.colorScheme.onPrimary,
    44.dp, content
)

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule,
    colors: ButtonColors? = null,
    content: @Composable RowScope.() -> Unit
) = BaseButton(
    onClick, modifier, enabled, shape,
    colors?.containerColor ?: fillColor(),
    colors?.contentColor ?: MaterialTheme.colorScheme.primary,
    44.dp, content
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule,
    content: @Composable RowScope.() -> Unit
) = BaseButton(onClick, modifier, enabled, shape, fillColor(), MaterialTheme.colorScheme.primary, 40.dp, content)

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule,
    content: @Composable RowScope.() -> Unit
) = BaseButton(onClick, modifier, enabled, shape, Color.Transparent, MaterialTheme.colorScheme.primary, 40.dp, content)

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .appleClick(enabled = enabled, depth = 0.82f, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .defaultMinSize(44.dp, 44.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** A pressable shape, used where Material had a clickable Surface. */
@Composable
fun PressSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .appleClick(enabled = enabled, onClick = onClick)
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape)
            .background(color),
        propagateMinConstraints = true
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .appleClick(depth = 0.86f, onClick = onClick)
            .shadow(10.dp, shape)
            .background(containerColor, shape)
            .defaultMinSize(56.dp, 56.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) scheme.primary else fillColor(), label = "chip")
    val content by animateColorAsState(if (selected) scheme.onPrimary else scheme.onSurface, label = "chipText")
    BaseButton(onClick, modifier, true, Capsule, container, content, 34.dp) { label() }
}

@Composable
fun AssistChip(onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier) =
    BaseButton(onClick, modifier, true, Capsule, fillColor(), MaterialTheme.colorScheme.onSurface, 34.dp) { label() }

/** The iOS switch: green track, and the knob stretches while you hold it. */
@Composable
fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val knob by animateDpAsState(if (pressed) 34.dp else 27.dp, spring(0.65f, 500f), label = "knob")
    val place by animateFloatAsState(if (checked) 1f else 0f, spring(0.68f, 450f), label = "place")
    val track by animateColorAsState(
        if (checked) Color(0xFF30D158) else fillColor(), tween(220), label = "track"
    )
    Box(
        modifier
            .appleClick(depth = 0.96f, role = Role.Switch, interaction = source) { onCheckedChange(!checked) }
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(if (checked) 1f else 0f, 0f..1f) }
            .size(width = 51.dp, height = 31.dp)
            .clip(Capsule)
            .background(track)
    ) {
        Box(
            Modifier
                .offset(x = 2.dp + (47.dp - knob) * place, y = 2.dp)
                .size(width = knob, height = 27.dp)
                .shadow(4.dp, Capsule)
                .background(Color.White, Capsule)
        )
    }
}

@Composable
private fun Knob(x: Dp, grabbed: Boolean) {
    val grow by animateFloatAsState(if (grabbed) 1.25f else 1f, spring(0.45f, 500f), label = "grow")
    Box(
        Modifier
            .offset(x = x)
            .size(28.dp)
            .graphicsLayer {
                scaleX = grow
                scaleY = grow
            }
            .shadow(5.dp, CircleShape)
            .background(Color.White, CircleShape)
    )
}

/** A track with one knob, or two for a range. Drag or tap anywhere on it. */
@Composable
private fun Track(
    values: List<Float>,
    range: ClosedFloatingPointRange<Float>,
    onMove: (index: Int, value: Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier
) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val source = remember { MutableInteractionSource() }
    val dragging by source.collectIsDraggedAsState()
    val latest by rememberUpdatedState(values)
    val move by rememberUpdatedState(onMove)
    val finish by rememberUpdatedState(onFinished)

    BoxWithConstraints(modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
        val density = LocalDensity.current
        val travel = maxWidth - 28.dp
        val travelPx = with(density) { travel.toPx() }.coerceAtLeast(1f)
        val half = with(density) { 14.dp.toPx() }
        fun fraction(value: Float) = ((value - range.start) / span).coerceIn(0f, 1f)
        // Which knob the finger has, and where it is before clamping
        val grab = remember { intArrayOf(0) }
        val finger = remember { floatArrayOf(0f) }

        fun take(x: Float) {
            val at = range.start + ((x - half) / travelPx).coerceIn(0f, 1f) * span
            grab[0] = latest.indices.minByOrNull { kotlin.math.abs(latest[it] - at) } ?: 0
            finger[0] = x
            move(grab[0], at)
        }

        val drag = rememberDraggableState { delta ->
            finger[0] += delta
            move(grab[0], range.start + ((finger[0] - half) / travelPx).coerceIn(0f, 1f) * span)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(travelPx, range) {
                    detectTapGestures {
                        take(it.x)
                        finish()
                    }
                }
                .draggable(
                    drag, Orientation.Horizontal,
                    interactionSource = source,
                    onDragStarted = { take(it.x) },
                    onDragStopped = { finish() }
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 2.dp).height(6.dp).background(fillColor(), Capsule))
            val from = if (values.size > 1) travel * fraction(values[0]) + 14.dp else 2.dp
            val to = travel * fraction(values.last()) + 14.dp
            Box(
                Modifier
                    .offset(x = from)
                    .size(width = (to - from).coerceAtLeast(0.dp), height = 6.dp)
                    .background(MaterialTheme.colorScheme.primary, Capsule)
            )
            values.forEachIndexed { index, value -> Knob(travel * fraction(value), dragging && grab[0] == index) }
        }
    }
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null
) = Track(
    listOf(value), valueRange, { _, next -> onValueChange(next) }, { onValueChangeFinished?.invoke() },
    modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
        setProgress { target ->
            onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
            onValueChangeFinished?.invoke()
            true
        }
    }
)

@Composable
fun RangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val current by rememberUpdatedState(value)
    Track(
        listOf(value.start, value.endInclusive), valueRange,
        { index, next ->
            onValueChange(
                if (index == 0) next.coerceAtMost(current.endInclusive)..current.endInclusive
                else current.start..next.coerceAtLeast(current.start)
            )
        },
        { onValueChangeFinished?.invoke() },
        modifier
    )
}

/** Filled, borderless field with its label above. */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = RoundedCornerShape(14.dp),
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val container = fillColor().compositeOver(MaterialTheme.colorScheme.surface)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() }
            }
        }
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = placeholder,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            shape = shape,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = container,
                unfocusedContainerColor = container,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            )
        )
    }
}

/** An alert that pops in with a bounce, with full-width stacked buttons. */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 420f)) }
    Dialog(onDismissRequest) {
        Column(
            modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val size = 0.8f + 0.2f * pop.value
                    scaleX = size
                    scaleY = size
                    alpha = (pop.value * 2f).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(30.dp))
                .background(containerColor)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                title?.let {
                    ProvideTextStyle(
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                        )
                    ) { it() }
                }
                text?.let {
                    Box(Modifier.weight(1f, fill = false)) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                confirmButton()
                dismissButton?.invoke()
            }
        }
    }
}

/** iOS segmented control: one pill that slides between the choices. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    content: @Composable BoxScope.(option: T, isSelected: Boolean) -> Unit
) {
    val index = options.indexOf(selected).coerceAtLeast(0)
    val place by animateFloatAsState(index.toFloat(), AppleSpring.slide, label = "segment")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(height + 6.dp).clip(Capsule).background(fillColor()).padding(3.dp)
    ) {
        val width = maxWidth / options.size
        Box(
            Modifier
                .offset(x = width * place)
                .size(width, height)
                .shadow(3.dp, Capsule)
                .background(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        .compositeOver(MaterialTheme.colorScheme.surface),
                    Capsule
                )
        )
        Row {
            options.forEach { option ->
                Box(
                    Modifier
                        .size(width, height)
                        .appleClick(role = Role.Tab) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) { content(option, option == selected) }
            }
        }
    }
}

/** Convenience for text-only segments. */
@Composable
fun <T> TextSegments(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    SegmentedControl(options, selected, onSelect) { option, isSelected ->
        Text(
            label(option),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}
