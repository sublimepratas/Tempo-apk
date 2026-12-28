package com.tempo.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

object TempoVisual {
    val background = Color(0xFF08130E)
    val backgroundRaised = Color(0xFF0D1A12)
    val surface = Color(0xFF142219)
    val surfaceHigh = Color(0xFF1B2D21)
    val accent = Color(0xFFAAF078)
    val accentBright = Color(0xFFC3FF8B)
    val text = Color(0xFFF0F5EF)
    val muted = Color(0xFF9CAD9F)
    val border = Color(0x1FFFFFFF)
    val photo = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1400&q=85"
    val photoForest = "https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&w=1400&q=85"
}

val TempoBackgroundBrush = Brush.verticalGradient(
    listOf(Color(0xFF0D1D13), Color(0xFF08120D), Color(0xFF07100B))
)
val TempoGlowBrush = Brush.radialGradient(
    colors = listOf(Color(0x332F9C54), Color.Transparent),
    radius = 900f
)
val TempoAccentBrush = Brush.linearGradient(
    listOf(Color(0xFFC4FF8B), Color(0xFF72D77C))
)
val TempoCardBrush = Brush.linearGradient(
    listOf(Color(0xFF203629), Color(0xFF122017))
)

@Composable
fun TempoScreenBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(TempoBackgroundBrush)) {
        Box(Modifier.fillMaxSize().background(TempoGlowBrush))
        content()
    }
}

@Composable
fun TempoPhotoHero(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    imageUrl: String = TempoVisual.photo,
    eyebrow: String = "SEU TEMPO, SEU RITMO",
    action: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .height(250.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(TempoCardBrush)
            .border(1.dp, Color(0x2BFFFFFF), RoundedCornerShape(26.dp))
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0x44040E08), Color(0xCC06120B), Color(0xF008130D)))
        ))
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(eyebrow, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD5E8D8), letterSpacing = 1.5f.sp)
            Spacer(Modifier.weight(1f, fill = false))
            Spacer(Modifier.height(48.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = TempoVisual.text)
            Spacer(Modifier.height(5.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD0DED2))
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}

@Composable
fun TempoSectionTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 1.dp, end = 1.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TempoVisual.text)
        if (subtitle != null) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TempoVisual.muted)
        }
    }
}

@Composable
fun TempoGlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(TempoCardBrush)
            .border(1.dp, TempoVisual.border, RoundedCornerShape(22.dp))
            .animateContentSize()
            .padding(16.dp),
        content = content
    )
}

@Composable
fun TempoEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFA8C3AC), letterSpacing = androidx.compose.ui.unit.sp(1.5f))
}
