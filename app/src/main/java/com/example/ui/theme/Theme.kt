package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FlixDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = TextPrimary,
    secondary = CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = CinemaSurfaceHighlight,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldRating,
    onTertiary = CinemaObsidian,
    background = CinemaObsidian,
    onBackground = TextPrimary,
    surface = CinemaSurface,
    onSurface = TextPrimary,
    surfaceVariant = CinemaSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = CinemaSurfaceHighlight,
    error = CoralAccent,
    onError = Color.White
)

private val FlixShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FlixStreamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FlixDarkColorScheme,
        typography = FlixTypography,
        shapes = FlixShapes,
        content = content
    )
}
