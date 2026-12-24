package com.xmithu16.syncyy.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val SyncyyDarkColorScheme = darkColorScheme(
    primary = MintAccent,
    onPrimary = OnMintAccent,
    primaryContainer = MintAccentContainer,
    onPrimaryContainer = MintAccent,
    secondary = IrisSecondary,
    onSecondary = Color(0xFF141833),
    secondaryContainer = IrisContainer,
    onSecondaryContainer = IrisSecondary,
    tertiary = AmberTertiary,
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

private val SyncyyLightColorScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF4F46E5),
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    surfaceVariant = Color(0xFFF1F5F9),
    outlineVariant = Color(0xFFE2E8F0)
)

val SyncyyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SyncyyTheme(
    darkTheme: Boolean = true, // Dark-first Material 3 studio experience
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                // Blend dynamic palette with deep obsidian background for Apple-grade studio contrast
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
        }
        darkTheme -> SyncyyDarkColorScheme
        else -> SyncyyLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SyncyyTypography,
        shapes = SyncyyShapes,
        content = content
    )
}
