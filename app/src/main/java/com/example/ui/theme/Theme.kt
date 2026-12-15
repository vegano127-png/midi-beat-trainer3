package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StudioDarkColorScheme = darkColorScheme(
    primary = LedAmber,
    onPrimary = StudioObsidian,
    primaryContainer = StudioElevated,
    onPrimaryContainer = TextPrimary,
    secondary = LedCyan,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = LedLime,
    onTertiary = StudioObsidian,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioPanel,
    onSurface = TextPrimary,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
    error = LedCoral,
    onError = TextPrimary
)

@Composable
fun FingerDrumTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
