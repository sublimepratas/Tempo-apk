package com.tempo.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TempoColors = darkColorScheme(
    primary = Color(0xFF8FB5FF),
    secondary = Color(0xFFB5C8E8),
    background = Color(0xFF101319),
    surface = Color(0xFF191F29),
    onPrimary = Color(0xFF10213A),
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun TempoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TempoColors, content = content)
}
