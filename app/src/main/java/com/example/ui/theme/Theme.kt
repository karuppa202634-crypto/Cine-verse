package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CinemaDarkColorScheme = darkColorScheme(
    primary = CinemaRed,
    onPrimary = IvoryText,
    primaryContainer = CinemaRedContainer,
    onPrimaryContainer = CinemaRedOnContainer,
    secondary = GoldAccent,
    onSecondary = ObsidianBlack,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldAccent,
    tertiary = SoftRose,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = SilverText,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = ElevatedSurface,
    surfaceContainerHigh = HigherSurface,
    surfaceContainerHighest = ColorBridge.SurfaceHighest,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
    error = CinemaRedBright,
    onError = IvoryText,
    scrim = ScrimDark
)

private object ColorBridge {
    val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF282836)
}

val CinemaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CinemaAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CinemaDarkColorScheme,
        typography = CinemaTypography,
        shapes = CinemaShapes,
        content = content
    )
}
