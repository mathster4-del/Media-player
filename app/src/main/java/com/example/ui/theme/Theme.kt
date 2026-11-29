package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val OmniPlayDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberOnContainer,
    secondary = CyanSecondary,
    onSecondary = CyanOnSecondary,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanOnContainer,
    tertiary = EmeraldGranted,
    background = ObsidianBlack,
    onBackground = AlabasterText,
    surface = ObsidianSurface,
    onSurface = AlabasterText,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = CrimsonError,
    errorContainer = CrimsonContainer,
    onError = AlabasterText,
    onErrorContainer = AlabasterText
)

@Composable
fun OmniPlayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OmniPlayDarkColorScheme,
        typography = OmniPlayTypography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    OmniPlayTheme(content = content)
}
