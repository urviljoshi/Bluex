package com.bluex.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BluexColors: ColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    secondary = Wood,
    onSecondary = Cream,
    background = Ink,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceVariant = SurfacePressed,
    onSurfaceVariant = Dim,
    outline = Line,
)

@Composable
fun BluexTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BluexColors,
        typography = BluexTypography,
        content = content,
    )
}
