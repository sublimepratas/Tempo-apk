package com.tempo.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import com.tempo.app.data.TempoDatabase
import com.tempo.app.data.TempoDao
import com.tempo.app.data.ActivityEntity
import com.tempo.app.ui.*
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TempoNotifications.createChannels(this)
        val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val waterPrefs = getSharedPreferences("tempo_water", MODE_PRIVATE)
        TempoNotifications.scheduleWater(this, waterPrefs.getBoolean("reminders", true))
        val preferenceStore = getSharedPreferences("tempo_preferences", MODE_PRIVATE)
        TempoNotifications.scheduleBedtime(this, preferenceStore.getBoolean("bedtime_reminder", true), preferenceStore.getInt("bedtime_hour", 22))
        val dao = Room.databaseBuilder(applicationContext, TempoDatabase::class.java, "tempo_database")
            .addMigrations(TempoDatabase.MIGRATION_1_2, TempoDatabase.MIGRATION_2_3).build().tempoDao()
        setContent { TempoTheme { TempoHome(dao) } }
    }
}

@Composable
private fun TempoHome(dao: TempoDao) {
    var selectedTab by remember { mutableStateOf("Hoje") }
    var showSettings by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("tempo_preferences", android.content.Context.MODE_PRIVATE) }
    var sounds by remember { mutableStateOf(prefs.getBoolean("sounds", false)) }
    val (feedback, view) = rememberTempoFeedback()
    val tabs = listOf("Hoje", "Rotina", "Foco", "Água", "Progresso")
    val activities by dao.observeActivities().collectAsState(initial = emptyList())

    Scaffold(
        containerColor = TempoVisual.background,
        bottomBar = {
            Surface(color = Color(0xF20B1710), tonalElevation = 0.dp, shadowElevation = 16.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().height(72.dp).padding(horizontal = 5.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEach { tab ->
                        val icon = when (tab) {
                            "Hoje" -> Icons.Rounded.Home
                            "Rotina" -> Icons.Rounded.CalendarMonth
                            "Foco" -> Icons.Rounded.PlayCircle
                            "Água" -> Icons.Rounded.WaterDrop
                            else -> Icons.Rounded.Insights
                        }
                        val selected = selectedTab == tab
                        if (tab == "Foco") {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Surface(
                                    onClick = { feedback.tap(view, sounds); selectedTab = tab },
                                    shape = CircleShape, color = Color.Transparent,
                                    modifier = Modifier.size(54.dp), shadowElevation = 10.dp
                                ) {
                                    Box(Modifier.background(Brush.linearGradient(listOf(TempoVisual.accentBright, Color(0xFF6BD27A)))), contentAlignment = Alignment.Center) {
                                        Icon(icon, null, tint = Color(0xFF102014), modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                        } else {
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { feedback.tap(view, sounds); selectedTab = tab }.padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = tab, tint = if (selected) TempoVisual.accent else Color(0xFF809287), modifier = Modifier.size(21.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(tab, color = if (selected) TempoVisual.accent else Color(0xFF809287), fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        TempoScreenBackground(Modifier.padding(padding)) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { (fadeIn() + slideInVertically { it / 18 }) togetherWith (fadeOut() + slideOutVertically { -it / 24 }) },
                label = "tempo-tab-transition"
            ) { tab ->
                when (tab) {
                    "Rotina" -> RoutineScreen(dao)
                    "Foco" -> ExecutionScreen(dao)
                    "Água" -> WaterScreen(dao)
                    "Progresso" -> TempoProgressScreen(dao)
                    else -> TodayScreen(activities, { selectedTab = "Rotina" }, { selectedTab = "Foco" }, { selectedTab = "Água" }, { showSettings = true })
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = Color(0xFF17271D), shape = RoundedCornerShape(26.dp),
            title = { Text("Seu espaço", color = TempoVisual.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ajustes do Tempo", color = TempoVisual.muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Sons sutis", color = TempoVisual.text)
                            Text("Pequenos sinais sonoros ao interagir.", color = TempoVisual.muted, fontSize = 11.sp)
                        }
                        Switch(checked = sounds, onCheckedChange = {
                            sounds = it
                            prefs.edit().putBoolean("sounds", it).apply()
                            feedback.tap(view, it)
                        })
                    }
                    Text("O Tempo mantém seus dados salvos localmente neste aparelho.", color = TempoVisual.muted, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Concluir", color = TempoVisual.accent) } }
        )
    }
}

@Composable
private fun TodayScreen(
    activities: List<ActivityEntity>,
    onRoutine: () -> Unit,
    onFocus: () -> Unit,
    onWater: () -> Unit,
    onSettings: () -> Unit
) {
    val today = LocalDate.now()
    val dateText = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() } +
        ", " + today.dayOfMonth + " de " + today.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR"))
    val hour = java.time.LocalTime.now().hour
    val greeting = when (hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("tempo.", color = TempoVisual.text, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                    Text(dateText.uppercase(), color = TempoVisual.muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                }
                IconButton(onClick = onSettings) { Icon(Icons.Rounded.Tune, "Configurações", tint = TempoVisual.text) }
            }
        }
        item {
            TempoPhotoHero(
                title = greeting + ".\nFaça o dia acontecer.",
                subtitle = "Pequenos passos constroem grandes mudanças.",
                modifier = Modifier.fillMaxWidth().height(276.dp),
                eyebrow = "SEU DIA, NO SEU RITMO",
                action = {
                    Surface(onClick = onRoutine, shape = RoundedCornerShape(12.dp), color = Color(0xFFC0FA85)) {
                        Row(Modifier.padding(horizontal = 15.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Ver minha rotina", color = Color(0xFF102014), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Spacer(Modifier.width(15.dp))
                            Icon(Icons.Rounded.ArrowOutward, null, tint = Color(0xFF102014), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TempoEyebrow("VISÃO GERAL")
                    Text("Seu dia em números", color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Text("HOJE", color = TempoVisual.accent, fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TodayMetric("◷", "—", "Tempo de foco", Modifier.weight(1f))
                TodayMetric("✓", activities.size.toString(), "Atividades", Modifier.weight(1f))
                TodayMetric("⌁", "Água", "Acompanhar", Modifier.weight(1f))
            }
        }
        item {
            Column {
                TempoEyebrow("CONTINUE EM MOVIMENTO")
                Text("Atalhos do seu dia", color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTempoAction("Entrar em foco", "Uma sessão de cada vez", Icons.Rounded.PlayArrow, Modifier.weight(1f), onFocus, true)
                QuickTempoAction("Novo hábito", "Organize seu próximo passo", Icons.Rounded.Add, Modifier.weight(1f), onRoutine, false)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TempoEyebrow("PLANEJADO PARA HOJE")
                    Text("Sua rotina", color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onRoutine) { Text("Ver tudo ↗", color = TempoVisual.accent, fontSize = 11.sp) }
            }
        }
        if (activities.isEmpty()) {
            item {
                TempoGlassCard(Modifier.fillMaxWidth()) {
                    Text("Sua jornada começa aqui", color = TempoVisual.text, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Adicione seu primeiro hábito ou atividade para preencher sua agenda.", color = TempoVisual.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRoutine) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(5.dp)); Text("Criar primeira atividade") }
                }
            }
        } else {
            items(activities.take(4), key = { it.id }) { activity ->
                TempoGlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF29422E)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Schedule, null, tint = TempoVisual.accent)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(activity.title, color = TempoVisual.text, fontWeight = FontWeight.SemiBold)
                            Text(activity.category + " · " + activity.durationMinutes + " min", color = TempoVisual.muted, fontSize = 11.sp)
                        }
                        Text("%02d:%02d".format(activity.startMinuteOfDay / 60, activity.startMinuteOfDay % 60), color = TempoVisual.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayMetric(icon: String, value: String, label: String, modifier: Modifier) {
    TempoGlassCard(modifier) {
        Text(icon, color = TempoVisual.accent, fontSize = 19.sp)
        Spacer(Modifier.height(10.dp))
        Text(value, color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = TempoVisual.muted, fontSize = 9.sp)
    }
}

@Composable
private fun QuickTempoAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit, highlighted: Boolean) {
    Surface(onClick = onClick, modifier = modifier, color = Color.Transparent, shape = RoundedCornerShape(19.dp)) {
        Column(
            Modifier.background(if (highlighted) Brush.linearGradient(listOf(Color(0xFF294630), Color(0xFF14231A))) else Brush.linearGradient(listOf(Color(0xFF1A2A20), Color(0xFF111D16))))
                .padding(14.dp)
        ) {
            Icon(icon, null, tint = TempoVisual.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(13.dp))
            Text(title, color = TempoVisual.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TempoVisual.muted, fontSize = 9.sp)
        }
    }
}
