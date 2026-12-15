package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object CricSquadMetrics {
    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 20.dp
    val SpaceXxl = 24.dp

    val RadiusChip = 8.dp
    val RadiusControl = 10.dp
    val RadiusCard = 12.dp
    val RadiusSheet = 16.dp

    val ButtonHeight = 48.dp
    val CompactButtonHeight = 40.dp
    val DividerThickness = 0.5.dp
}

private val CricSquadDarkColorScheme = darkColorScheme(
    primary = CricketGreenDark,
    onPrimary = Color.White,
    primaryContainer = CricketGreenSoftDark,
    onPrimaryContainer = CricketGreenTintTextDark,
    secondary = WarmSandDark,
    onSecondary = Color(0xFF1B150B),
    secondaryContainer = WarmSandContainerDark,
    onSecondaryContainer = WarmSandDark,
    tertiary = StadiumPitchTealLight,
    onTertiary = Color(0xFF0A1F1D),
    background = LuxuryDarkBackground,
    onBackground = LuxuryDarkOnSurface,
    surface = LuxuryDarkSurface,
    onSurface = LuxuryDarkOnSurface,
    surfaceVariant = LuxuryDarkSurfaceContainer,
    onSurfaceVariant = LuxuryDarkOnSurfaceMuted,
    surfaceContainerLowest = LuxuryDarkBackground,
    surfaceContainerLow = LuxuryDarkSurfaceLow,
    surfaceContainer = LuxuryDarkSurfaceContainer,
    surfaceContainerHigh = LuxuryDarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF272B33),
    outline = LuxuryDarkOutline,
    outlineVariant = LuxuryDarkDivider,
    error = Color(0xFFE06C6C),
    onError = Color(0xFF2B0B0B),
    errorContainer = CricketCrimsonContainerDark,
    onErrorContainer = Color(0xFFF6B8B8)
)

private val CricSquadLightColorScheme = lightColorScheme(
    primary = CricketGreenLight,
    onPrimary = Color.White,
    primaryContainer = CricketGreenSoftLight,
    onPrimaryContainer = CricketGreenTintTextLight,
    secondary = WarmSandLight,
    onSecondary = Color.White,
    secondaryContainer = WarmSandContainerLight,
    onSecondaryContainer = Color(0xFF5A4520),
    tertiary = StadiumPitchTeal,
    onTertiary = Color.White,
    background = LuxuryLightBackground,
    onBackground = LuxuryLightOnSurface,
    surface = LuxuryLightSurface,
    onSurface = LuxuryLightOnSurface,
    surfaceVariant = LuxuryLightSurfaceContainer,
    onSurfaceVariant = LuxuryLightOnSurfaceMuted,
    surfaceContainerLowest = LuxuryLightBackground,
    surfaceContainerLow = LuxuryLightSurfaceLow,
    surfaceContainer = LuxuryLightSurfaceContainer,
    surfaceContainerHigh = LuxuryLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE1E4E8),
    outline = LuxuryLightOutline,
    outlineVariant = LuxuryLightDivider,
    error = CricketCrimson,
    onError = Color.White,
    errorContainer = CricketCrimsonContainerLight,
    onErrorContainer = Color(0xFF7D2222)
)

val CricSquadShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun CricSquadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CricSquadDarkColorScheme else CricSquadLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CricSquadTypography,
        shapes = CricSquadShapes,
        content = content
    )
}
