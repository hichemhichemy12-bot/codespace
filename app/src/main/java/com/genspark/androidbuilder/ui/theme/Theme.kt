package com.genspark.androidbuilder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Green500,
    onPrimary = Slate50,
    primaryContainer = GreenLight,
    onPrimaryContainer = Slate900,
    secondary = GreenDark,
    onSecondary = Slate50,
    background = Slate100,
    onBackground = Slate900,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Slate200,
    error = ErrorRed,
)

private val DarkColors = darkColorScheme(
    primary = Green500,
    onPrimary = Slate50,
    primaryContainer = GreenDark,
    onPrimaryContainer = Slate50,
    secondary = GreenLight,
    onSecondary = Slate900,
    background = Slate900,
    onBackground = Slate100,
    surface = Slate800,
    onSurface = Slate100,
    surfaceVariant = Slate900,
    error = ErrorRed,
)

@Composable
fun AndroidBuilderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
