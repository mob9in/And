package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FramecraftDarkColorScheme = darkColorScheme(
    primary = DarkroomAmber,
    onPrimary = OnDarkroomAmber,
    primaryContainer = DarkroomAmberSoft,
    onPrimaryContainer = DarkroomAmberLight,
    secondary = StudioCyan,
    onSecondary = OnStudioCyan,
    secondaryContainer = StudioCyanContainer,
    onSecondaryContainer = StudioCyan,
    background = StudioObsidian,
    onBackground = StudioWhite,
    surface = StudioCharcoal,
    onSurface = StudioWhite,
    surfaceVariant = StudioGraphite,
    onSurfaceVariant = StudioSilver,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioCharcoal,
    surfaceContainer = StudioGraphite,
    surfaceContainerHigh = StudioGraphiteHigh,
    surfaceContainerHighest = StudioHairline,
    outline = StudioOutline,
    outlineVariant = StudioHairline,
    error = StudioError,
    onError = StudioObsidian,
    errorContainer = StudioErrorContainer,
    onErrorContainer = StudioError
)

private val FramecraftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FramecraftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FramecraftDarkColorScheme,
        typography = FramecraftTypography,
        shapes = FramecraftShapes,
        content = content
    )
}
