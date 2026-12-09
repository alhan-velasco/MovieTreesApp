package com.alhan.movietreesapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CineBenchColorScheme = darkColorScheme(
    primary = CineGreen,
    onPrimary = CineBackground,
    primaryContainer = CineSurfaceElevated,
    onPrimaryContainer = CineTextPrimary,
    secondary = CineOrange,
    onSecondary = CineBackground,
    secondaryContainer = CineSurface,
    onSecondaryContainer = CineTextPrimary,
    tertiary = CineBlue,
    onTertiary = CineBackground,
    background = CineBackground,
    onBackground = CineTextPrimary,
    surface = CineSurface,
    onSurface = CineTextPrimary,
    surfaceVariant = CineSurfaceElevated,
    onSurfaceVariant = CineTextSecondary,
    surfaceContainerLow = CineSurface,
    surfaceContainer = CineSurface,
    surfaceContainerHigh = CineSurfaceElevated,
    outline = CineBorder,
    outlineVariant = CineBorder,
    error = CineRed,
    onError = CineTextPrimary
)

@Composable
fun MovieTreesAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CineBenchColorScheme,
        typography = Typography,
        content = content
    )
}
