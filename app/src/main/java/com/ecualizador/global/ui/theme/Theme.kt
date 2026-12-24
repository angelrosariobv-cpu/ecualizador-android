package com.ecualizador.global.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AppBackground = Color(0xFF090B0F)
private val AppOnBackground = Color(0xFFE8ECF4)
private val AppOnSurfaceVariant = Color(0xFF9AA4B6)
private val AppError = Color(0xFFFB7185)

private val AppTypography = Typography().copy(
    headlineSmall = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.6.sp
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun EqualizerTheme(
    palette: EqPalette = paletteAt(0),
    content: @Composable () -> Unit
) {
    val colorSpec = tween<Color>(durationMillis = 650, easing = FastOutSlowInEasing)
    val primary by animateColorAsState(palette.primary, colorSpec, label = "primary")
    val secondary by animateColorAsState(palette.secondary, colorSpec, label = "secondary")
    val accent by animateColorAsState(palette.accent, colorSpec, label = "accent")

    val colorScheme = remember(primary, secondary, accent) {
        val surface = lerp(Color(0xFF121419), accent, 0.4f)
        val surfaceVariant = lerp(Color(0xFF1A1D26), accent, 0.4f)
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF0B0B12),
            primaryContainer = lerp(Color(0xFF1B1C26), primary, 0.28f),
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = secondary,
            onSecondary = Color(0xFF0B0B12),
            secondaryContainer = lerp(Color(0xFF1B1C26), secondary, 0.24f),
            onSecondaryContainer = Color(0xFFF8FAFC),
            background = AppBackground,
            onBackground = AppOnBackground,
            surface = surface,
            onSurface = AppOnBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = AppOnSurfaceVariant,
            surfaceContainerLowest = AppBackground,
            surfaceContainerLow = lerp(surface, Color(0xFF0C0E13), 0.5f),
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = lerp(surfaceVariant, primary, 0.08f),
            outline = lerp(Color(0xFF2B3040), primary, 0.28f),
            outlineVariant = lerp(Color(0xFF202430), primary, 0.2f),
            error = AppError,
            onError = Color(0xFF3B0610)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
