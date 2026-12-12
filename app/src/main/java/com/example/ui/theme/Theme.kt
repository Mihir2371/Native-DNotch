package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val NotchAuraColorScheme = darkColorScheme(
    primary = AuraCyan,
    onPrimary = IslandPitchBlack,
    primaryContainer = ObsidianCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = AuraEmerald,
    onSecondary = IslandPitchBlack,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = TextPrimary,
    tertiary = AuraViolet,
    onTertiary = IslandPitchBlack,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = AuraCoral,
    onError = IslandPitchBlack
)

private val NotchAuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NotchAuraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NotchAuraColorScheme,
        typography = NotchAuraTypography,
        shapes = NotchAuraShapes,
        content = content
    )
}
