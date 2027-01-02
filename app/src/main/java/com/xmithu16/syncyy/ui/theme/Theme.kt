package com.xmithu16.syncyy.ui.theme

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import com.xmithu16.syncyy.ui.apple.BounceIndication
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.data.persistence.AppTheme
import com.xmithu16.syncyy.data.persistence.ThemeMode

/** Primary, secondary and tertiary accents for dark and light. */
data class Accents(val dark: List<Color>, val light: List<Color>)

fun accentsFor(theme: AppTheme): Accents = when (theme) {
    AppTheme.OBSIDIAN, AppTheme.DYNAMIC, AppTheme.ALBUM -> Accents(
        listOf(MintAccent, IrisSecondary, AmberTertiary),
        listOf(Color(0xFF007AFF), Color(0xFF248A3D), Color(0xFFC93400))
    )
    AppTheme.AURORA -> Accents(
        listOf(Color(0xFF5EEAD4), Color(0xFFA78BFA), Color(0xFF86EFAC)),
        listOf(Color(0xFF0F766E), Color(0xFF6D28D9), Color(0xFF15803D))
    )
    AppTheme.SUNSET -> Accents(
        listOf(Color(0xFFFDBA74), Color(0xFFF9A8D4), Color(0xFFFDE047)),
        listOf(Color(0xFFC2410C), Color(0xFFBE185D), Color(0xFFA16207))
    )
    AppTheme.OCEAN -> Accents(
        listOf(Color(0xFF7DD3FC), Color(0xFF5EEAD4), Color(0xFFA5B4FC)),
        listOf(Color(0xFF0369A1), Color(0xFF0F766E), Color(0xFF4338CA))
    )
    AppTheme.SAKURA -> Accents(
        listOf(Color(0xFFF9A8D4), Color(0xFFD8B4FE), Color(0xFFFDA4AF)),
        listOf(Color(0xFFBE185D), Color(0xFF7E22CE), Color(0xFFBE123C))
    )
}

/** The cover's hue, turned bright: a dark brown becomes a warm peach. */
internal fun glow(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    // Near-grey covers stay neutral instead of picking up a random tint
    val saturation = if (hsv[1] < 0.08f) hsv[1] else hsv[1].coerceIn(0.4f, 0.65f)
    var bright = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], saturation, 1f)))
    // Blues and purples still look dim at full brightness
    while (bright.luminance() < 0.42f) bright = lerp(bright, Color.White, 0.12f)
    return bright
}

private fun ink(color: Color): Color {
    var deep = color
    while (deep.luminance() > 0.14f) deep = lerp(deep, Color.Black, 0.12f)
    return deep
}

private fun textOn(color: Color): Color = if (color.luminance() > 0.35f) Color.Black else Color.White

private fun schemeFor(theme: AppTheme, dark: Boolean, albumColor: Color?): ColorScheme {
    // Without cover art the album theme falls back to Obsidian
    val accents = if (theme == AppTheme.ALBUM && albumColor != null) {
        val soft = glow(albumColor)
        val deep = ink(albumColor)
        Accents(
            listOf(soft, lerp(soft, IrisSecondary, 0.5f), lerp(soft, AmberTertiary, 0.5f)),
            listOf(deep, lerp(deep, Color(0xFF047857), 0.5f), lerp(deep, Color(0xFFB45309), 0.5f))
        )
    } else {
        accentsFor(theme)
    }
    val (primary, secondary, tertiary) = if (dark) accents.dark else accents.light
    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = if (primary == MintAccent) Color.White else textOn(primary),
            primaryContainer = lerp(primary, ObsidianBackground, 0.75f),
            onPrimaryContainer = lerp(primary, Color.White, 0.3f),
            secondary = secondary,
            onSecondary = OnMintAccent,
            secondaryContainer = lerp(secondary, ObsidianBackground, 0.75f),
            onSecondaryContainer = secondary,
            tertiary = tertiary,
            error = CoralError,
            background = ObsidianBackground,
            onBackground = TextPrimary,
            surface = ObsidianSurface,
            onSurface = TextPrimary,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceElevated,
            surfaceContainerHigh = ObsidianSurfaceBright,
            outline = HairlineOutline,
            outlineVariant = HairlineOutline
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = textOn(primary),
            primaryContainer = lerp(primary, Color.White, 0.82f),
            onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
            secondary = secondary,
            secondaryContainer = lerp(secondary, Color.White, 0.82f),
            onSecondaryContainer = lerp(secondary, Color.Black, 0.45f),
            tertiary = tertiary,
            background = Color(0xFFF2F2F7),
            onBackground = Color.Black,
            surface = Color.White,
            onSurface = Color.Black,
            surfaceVariant = Color(0xFFE9E9EE),
            onSurfaceVariant = Color(0xFF6C6C70),
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF2F2F7),
            outline = Color(0xFFC6C6C8),
            outlineVariant = Color(0xFFD1D1D6)
        )
    }
}

val SyncyyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun isDarkFor(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.AMOLED -> true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncyyTheme(
    theme: AppTheme = AppTheme.OBSIDIAN,
    mode: ThemeMode = ThemeMode.DARK,
    albumColor: Color? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dark = isDarkFor(mode)
    var colorScheme = if (theme == AppTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) {
            dynamicDarkColorScheme(context).copy(
                background = ObsidianBackground,
                surface = ObsidianSurface,
                surfaceContainerLow = ObsidianSurface,
                surfaceContainer = ObsidianSurfaceElevated,
                surfaceContainerHigh = ObsidianSurfaceBright
            )
        } else {
            dynamicLightColorScheme(context)
        }
    } else {
        schemeFor(theme, dark, albumColor)
    }
    if (mode == ThemeMode.AMOLED) {
        colorScheme = colorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLow = Color(0xFF07070A),
            surfaceContainer = Color(0xFF0E0F13),
            surfaceContainerHigh = Color(0xFF191A20)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SyncyyTypography,
        shapes = SyncyyShapes
    ) {
        // No ripples anywhere: presses bounce instead
        CompositionLocalProvider(
            LocalRippleConfiguration provides null,
            LocalIndication provides BounceIndication,
            content = content
        )
    }
}
