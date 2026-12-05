package com.example.monitortemblores.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = SageTealPrimary,
    onPrimary = SageTealOnPrimary,
    primaryContainer = SageTealDark,
    onPrimaryContainer = SageTealContainer,
    secondary = SoftSlateSecondary,
    onSecondary = SoftSlateOnSecondary,
    secondaryContainer = SoftSlateOnContainer,
    onSecondaryContainer = SoftSlateContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface
)

private val LightColorScheme = lightColorScheme(
    primary = SageTealPrimary,
    onPrimary = SageTealOnPrimary,
    primaryContainer = SageTealContainer,
    onPrimaryContainer = SageTealOnContainer,
    secondary = SoftSlateSecondary,
    onSecondary = SoftSlateOnSecondary,
    secondaryContainer = SoftSlateContainer,
    onSecondaryContainer = SoftSlateOnContainer,
    background = SandBackgroundLight,
    onBackground = SandOnBackgroundLight,
    surface = SandSurfaceLight,
    onSurface = SandOnSurfaceLight
)

@Composable
fun MonitortembloresTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
