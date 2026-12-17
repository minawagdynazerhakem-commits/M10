package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val M10DarkColorScheme = darkColorScheme(
    primary = M10Cyan,
    onPrimary = M10Obsidian,
    primaryContainer = M10CobaltGlow,
    onPrimaryContainer = M10TextPrimary,
    secondary = M10ElectricBlue,
    onSecondary = M10TextPrimary,
    secondaryContainer = M10SurfaceElevated,
    onSecondaryContainer = M10CyanMuted,
    tertiary = M10Emerald,
    onTertiary = M10Obsidian,
    background = M10Obsidian,
    onBackground = M10TextPrimary,
    surface = M10DeepNavy,
    onSurface = M10TextPrimary,
    surfaceVariant = M10SurfaceElevated,
    onSurfaceVariant = M10TextSecondary,
    outline = M10SurfaceBorder,
    outlineVariant = M10SurfaceBorderStrong,
    error = M10Crimson,
    onError = M10TextPrimary
)

val M10Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun M10Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = M10DarkColorScheme,
        typography = M10Typography,
        shapes = M10Shapes,
        content = content
    )
}
