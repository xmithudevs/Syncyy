package com.xmithu16.syncyy.ui.components

import com.xmithu16.syncyy.ui.apple.appleClick
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.glass.GlassAppearance
import com.xmithu16.syncyy.glass.GlassScope
import com.xmithu16.syncyy.glass.sizedFor

data class GlassSettings(
    val enabled: Boolean = true,
    val strength: Float = 1f,
    val blur: Float = 2f,
    val tint: Float = 0.28f
)

val LocalGlassSettings = staticCompositionLocalOf { GlassSettings() }

private val LocalGlass = staticCompositionLocalOf<GlassScope?> { null }

/** Real glass on Android 13+ (the shader needs it); a plain Box below that. */
@Composable
fun HomeGlassHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GlassScope(modifier) {
            val scope = this
            androidx.compose.runtime.CompositionLocalProvider(LocalGlass provides scope) { content() }
        }
    } else {
        Box(modifier) { content() }
    }
}

/** A clickable glass surface, with a translucent fallback on older phones. */
@Composable
fun GlassSurface(
    onClick: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = height / 2,
    tint: Color? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val settings = LocalGlassSettings.current
    val scope = LocalGlass.current.takeIf { settings.enabled }
    val glassTint = tint ?: MaterialTheme.colorScheme.surface.copy(alpha = settings.tint)
    val shape = RoundedCornerShape(cornerRadius)
    val surface = if (scope != null) {
        with(scope) {
            Modifier.glass(
                cornerRadius = cornerRadius,
                tint = glassTint,
                appearance = GlassAppearance(
                    strength = 60f * settings.strength,
                    aberration = 16f * settings.strength,
                    blurRadius = settings.blur.dp
                ).sizedFor(height)
            )
        }
    } else {
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f), shape)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    }
    Box(
        modifier = modifier
            .appleClick(onLongClick = onLongClick, onClick = onClick)
            .then(surface)
            .clip(shape),
        contentAlignment = Alignment.Center,
        content = content
    )
}
