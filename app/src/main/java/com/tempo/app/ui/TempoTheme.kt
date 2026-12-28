package com.tempo.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

data class TempoPalette(
    val id: String = "forest",
    val name: String = "Forest",
    val accent: Color = TempoVisual.accent,
    val accentSoft: Color = Color(0xFF29442E),
    val background: Color = TempoVisual.background,
    val surface: Color = TempoVisual.surface,
    val surfaceElevated: Color = TempoVisual.surfaceHigh
)

object TempoPalettes {
    val all = listOf(TempoPalette())
    fun byId(id: String): TempoPalette = TempoPalette()
}

@Composable
fun TempoTheme(palette: TempoPalette = TempoPalette(), content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = TempoVisual.accent,
        onPrimary = Color(0xFF102014),
        secondary = Color(0xFF82D88A),
        onSecondary = Color(0xFF102014),
        tertiary = Color(0xFF83C8D0),
        background = TempoVisual.background,
        onBackground = TempoVisual.text,
        surface = TempoVisual.surface,
        onSurface = TempoVisual.text,
        surfaceVariant = TempoVisual.surfaceHigh,
        onSurfaceVariant = TempoVisual.muted,
        secondaryContainer = Color(0xFF29442E),
        onSecondaryContainer = TempoVisual.text,
        outline = Color(0xFF405448),
        error = Color(0xFFFF8B83)
    )
    MaterialTheme(
        colorScheme = colors,
        typography = MaterialTheme.typography.copy(
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(color = TempoVisual.text),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(color = TempoVisual.text),
            titleLarge = MaterialTheme.typography.titleLarge.copy(color = TempoVisual.text),
            titleMedium = MaterialTheme.typography.titleMedium.copy(color = TempoVisual.text),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(color = TempoVisual.text),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(color = TempoVisual.text),
            bodySmall = MaterialTheme.typography.bodySmall.copy(color = TempoVisual.muted),
            labelSmall = MaterialTheme.typography.labelSmall.copy(color = TempoVisual.muted)
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(10.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
