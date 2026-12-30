package com.grokalert.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GrokalertColors = darkColorScheme(
    primary = Color(0xFFFF1744),
    onPrimary = Color.White,
    secondary = Color(0xFFFF8A80),
    onSecondary = Color(0xFF120306),
    background = Color(0xFF120306),
    onBackground = Color.White,
    surface = Color(0xFF1E0A0E),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2A1218),
    onSurfaceVariant = Color(0xFFFFCDD2),
)

@Composable
fun GrokalertTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrokalertColors,
        content = content,
    )
}
