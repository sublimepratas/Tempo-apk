package com.tempo.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class TempoPalette(
    val id: String,
    val name: String,
    val accent: Color,
    val accentSoft: Color,
    val background: Color = Color(0xFF101114),
    val surface: Color = Color(0xFF1A1C20),
    val surfaceElevated: Color = Color(0xFF22252A)
)

object TempoPalettes {
    val all = listOf(
        TempoPalette("lime", "Lime", Color(0xFFC4FF35), Color(0xFF34451C)),
        TempoPalette("blue", "Ocean", Color(0xFF62B5FF), Color(0xFF1D3850)),
        TempoPalette("violet", "Violet", Color(0xFFB69CFF), Color(0xFF35294E)),
        TempoPalette("orange", "Sunset", Color(0xFFFFA45B), Color(0xFF4A3020)),
        TempoPalette("rose", "Rose", Color(0xFFFF83AE), Color(0xFF492638)),
        TempoPalette("cyan", "Aqua", Color(0xFF5DE2D0), Color(0xFF1D403D))
    )

    fun byId(id: String): TempoPalette = all.firstOrNull { it.id == id } ?: all.first()
}

@Composable
fun TempoTheme(
    palette: TempoPalette = TempoPalettes.all.first(),
    content: @Composable () -> Unit
) {
    val colors = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color(0xFF111318),
        secondary = palette.accent.copy(alpha = 0.82f),
        onSecondary = Color(0xFF111318),
        background = palette.background,
        onBackground = Color(0xFFF5F6F8),
        surface = palette.surface,
        onSurface = Color(0xFFF5F6F8),
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = Color(0xFFADB3BE),
        secondaryContainer = palette.accentSoft,
        onSecondaryContainer = Color(0xFFF5F6F8)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
