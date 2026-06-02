package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NeonColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPink,
    tertiary = ElectricViolet,
    background = DarkSlateBg,
    surface = DarkSurfaceCard,
    onBackground = LightTextPrimary,
    onSurface = LightTextPrimary,
    onPrimary = DarkSlateBg,
    onSecondary = LightTextPrimary
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NeonColorScheme,
        typography = Typography,
        content = content
    )
}
