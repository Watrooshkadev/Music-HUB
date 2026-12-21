package com.watrooshkadev.musichub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MusicHubColors = darkColorScheme(
    primary = HubAccent,
    onPrimary = HubBackground,
    background = HubBackground,
    onBackground = HubOnBackground,
    surface = HubSurface,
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
