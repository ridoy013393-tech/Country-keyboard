package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LipiDarkColorScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = MintOnPrimary,
    primaryContainer = MintContainer,
    onPrimaryContainer = MintOnContainer,
    secondary = CyanSecondary,
    onSecondary = MintOnPrimary,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanOnContainer,
    tertiary = CoralTertiary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ColorTokens.Highest,
    outline = ObsidianOutline,
    outlineVariant = ColorTokens.OutlineSubtle
)

private object ColorTokens {
    val Highest = androidx.compose.ui.graphics.Color(0xFF2B3850)
    val OutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1F2A3C)
}

private val LipiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LipiBoardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LipiDarkColorScheme,
        typography = LipiTypography,
        shapes = LipiShapes,
        content = content
    )
}
