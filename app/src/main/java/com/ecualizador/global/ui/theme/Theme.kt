package com.ecualizador.global.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD1C5),
    onPrimary = Color(0xFF00201D),
    secondary = Color(0xFF9AA3B2),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFE6E8EE),
    surface = Color(0xFF181B22),
    onSurface = Color(0xFFE6E8EE),
    surfaceVariant = Color(0xFF232731),
    onSurfaceVariant = Color(0xFF9AA3B2),
    error = Color(0xFFFF8A80)
)

@Composable
fun EqualizerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
