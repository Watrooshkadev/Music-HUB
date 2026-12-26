package com.watrooshkadev.musichub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MusicHubColors = darkColorScheme(
    primary = HubAccent,
    onPrimary = HubOnBackground,
    secondary = HubAccent,
    onSecondary = HubOnBackground,
    secondaryContainer = Color(0x3DFF2D55),
    onSecondaryContainer = HubOnBackground,
    background = HubBackground,
    onBackground = HubOnBackground,
    surface = HubSurfaceDark,
    onSurface = HubOnBackground,
    surfaceVariant = HubSurfaceVariant,
    onSurfaceVariant = HubOnSurfaceVariant
)

@Composable
fun MusicHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MusicHubColors,
        typography = MusicHubTypography,
        content = content
    )
}
