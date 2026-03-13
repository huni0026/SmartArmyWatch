package com.platformforge.tiger.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ColorScheme

private val TigerColorScheme = ColorScheme(
    primary = TigerColors.primary,
    onPrimary = TigerColors.onPrimary,
    primaryContainer = TigerColors.primaryContainer,
    onPrimaryContainer = TigerColors.onPrimaryContainer,
    secondary = TigerColors.secondary,
    onSecondary = TigerColors.onSecondary,
    secondaryContainer = TigerColors.secondaryContainer,
    onSecondaryContainer = TigerColors.onSecondaryContainer,
    tertiary = TigerColors.tertiary,
    onTertiary = TigerColors.onTertiary,
    tertiaryContainer = TigerColors.tertiaryContainer,
    onTertiaryContainer = TigerColors.onTertiaryContainer,
    error = TigerColors.error,
    onError = TigerColors.onError,
    errorContainer = TigerColors.errorContainer,
    onErrorContainer = TigerColors.onErrorContainer,
    background = Color(0xFF4F3D00),
    onBackground = TigerColors.onBackground,
    surfaceContainerHigh = TigerColors.surfaceContainerHigh,
    onSurface = TigerColors.onSurface,
    onSurfaceVariant = TigerColors.onSurfaceVariant,
    outline = TigerColors.outline,
    outlineVariant = TigerColors.outlineVariant,
    surfaceContainerLow = TigerColors.surfaceContainerLow,
    surfaceContainer = TigerColors.surfaceContainer,
)

@Composable
fun TigerWatchTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TigerColorScheme,
        content = content
    )
}
