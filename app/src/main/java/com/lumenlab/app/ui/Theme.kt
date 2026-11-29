package com.lumenlab.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class NightTheme { Dark, Red }

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFC107),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1C),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB8B8B8),
    outline = Color(0xFF4A4A4A),
)

// Red-only palette to preserve dark adaptation outdoors.
private val RedColors = darkColorScheme(
    primary = Color(0xFFFF3B30),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFF4A40),
    surface = Color(0xFF120404),
    onSurface = Color(0xFFFF4A40),
    surfaceVariant = Color(0xFF1C0606),
    onSurfaceVariant = Color(0xFFB83228),
    outline = Color(0xFF4A1410),
)

@Composable
fun AstroTheme(night: NightTheme, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (night == NightTheme.Red) RedColors else DarkColors,
        content = content,
    )
}
