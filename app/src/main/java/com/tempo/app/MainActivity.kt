package com.tempo.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import com.tempo.app.data.TempoDatabase
import com.tempo.app.data.TempoDao
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.ui.TempoPalette
import com.tempo.app.ui.TempoPalettes
import com.tempo.app.ui.TempoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TempoNotifications.createChannels(this)
        val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val waterPrefs = getSharedPreferences("tempo_water", MODE_PRIVATE)
        TempoNotifications.scheduleWater(this, waterPrefs.getBoolean("reminders", true))
        val prefs = getSharedPreferences("tempo_preferences", MODE_PRIVATE)
        val dao = Room.databaseBuilder(
            applicationContext,
            TempoDatabase::class.java,
            "tempo_database"
        ).addMigrations(TempoDatabase.MIGRATION_1_2, TempoDatabase.MIGRATION_2_3).build().tempoDao()
        setContent {
            var paletteId by remember { mutableStateOf(prefs.getString("accent_palette", "lime") ?: "lime") }
            var customHex by remember { mutableStateOf(prefs.getString("custom_accent_hex", "FF4D8D") ?: "FF4D8D") }
            val customColor = remember(customHex) {
                runCatching { Color(android.graphics.Color.parseColor("#$customHex")) }
                    .getOrDefault(Color(0xFFFF4D8D))
            }
            val palette = if (paletteId == "custom") {
                TempoPalette("custom", "Personalizada", customColor, customColor.copy(alpha = 0.22f))
            } else TempoPalettes.byId(paletteId)
            TempoTheme(palette) {
                TempoHome(
                    dao = dao,
                    palette = palette,
                    customHex = customHex,
                    onCustomColorChange = { value ->
                        customHex = value
                        prefs.edit().putString("custom_accent_hex", value).apply()
                        if (value.length == 6) {
                            paletteId = "custom"
                            prefs.edit().putString("accent_palette", "custom").apply()
                        }
                    },
                    onPaletteChange = {
                        paletteId = it
                        prefs.edit().putString("accent_palette", it).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun TempoHome(
    dao: TempoDao,
    palette: TempoPalette,
    customHex: String,
    onCustomColorChange: (String) -> Unit,
    onPaletteChange: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf("Hoje") }
    var showSettings by remember { mutableStateOf(false) }
    val tabs = listOf("Hoje", "Rotina", "Foco", "Água", "Progresso")
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                tabs.forEach { tab ->
                    val icon = when (tab) {
                        "Hoje" -> Icons.Rounded.Home
                        "Rotina" -> Icons.Rounded.CalendarMonth
                        "Foco" -> Icons.Rounded.Timer
                        "Água" -> Icons.Rounded.WaterDrop
                        else -> Icons.Rounded.Insights
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab && !showSettings,
                        onClick = { selectedTab = tab; showSettings = false },
                        icon = { Icon(icon, contentDescription = tab) },
                        label = { Text(tab) }
                    )
                }
            }
        }
    ) { padding ->
        if (showSettings) {
            ThemeSettings(
                modifier = Modifier.padding(padding),
                selectedPalette = palette.id,
                customHex = customHex,
                onPaletteChange = onPaletteChange,
                onCustomColorChange = onCustomColorChange,
                onBack = { showSettings = false }
            )
        } else if (selectedTab == "Rotina") {
            RoutineScreen(dao = dao)
        } else if (selectedTab == "Foco") {
            ExecutionScreen(dao = dao)
        } else if (selectedTab == "Água") {
            Box(Modifier.fillMaxSize().padding(padding)) {
                WaterScreen(dao = dao)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("tempo.", color = colors.onBackground, fontSize = 30.sp)
                            Text("SEU DIA, NO SEU RITMO.", color = colors.onSurfaceVariant, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Personalizar aparência", tint = colors.onBackground)
                        }
                    }
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = palette.accentSoft, shape = CircleShape) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accent, modifier = Modifier.padding(9.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text("SEU PRÓXIMO PASSO", color = colors.onSurfaceVariant, fontSize = 11.sp, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("Um dia de cada vez.", color = colors.onBackground, fontSize = 23.sp)
                            Text("Monte sua rotina e transforme seus planos em progresso.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = { selectedTab = "Rotina" }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Criar minha rotina")
                            }
                        }
                    }
                }
                item { SectionHeading("Seu dia", "Acompanhe o que vem pela frente") }
                item {
                    EmptyCard(
                        title = "Sua jornada começa aqui",
                        subtitle = "Adicione sua primeira atividade para preencher sua agenda."
                    )
                }
                item { SectionHeading("Continue evoluindo", "Pequenas ações, todos os dias") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuickAction("Foco", "Sessões Pomodoro", Icons.Rounded.Timer, Modifier.weight(1f))
                        QuickAction("Hidratação", "Acompanhe sua água", Icons.Rounded.WaterDrop, Modifier.weight(1f))
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = palette.accent, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Sua consistência merece destaque", color = colors.onSurface)
                                Text("Conquistas e sequências aparecerão conforme você usa o Tempo.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSettings(
    modifier: Modifier,
    selectedPalette: String,
    customHex: String,
    onPaletteChange: (String) -> Unit,
    onCustomColorChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar") }
                Text("Aparência", color = colors.onBackground, fontSize = 24.sp)
            }
        }
        item {
            Text("Sua cor, seu Tempo.", color = colors.onBackground, fontSize = 20.sp)
            Text("Escolha uma cor de destaque. Ela será aplicada aos botões, ícones, indicadores e detalhes do aplicativo.", color = colors.onSurfaceVariant, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("TEMAS DE COR", color = colors.onSurface, fontSize = 12.sp, letterSpacing = 1.sp)
                    TempoPalettes.all.chunked(3).forEach { rowPalettes ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowPalettes.forEach { item ->
                                val selected = item.id == selectedPalette
                                Column(
                                    modifier = Modifier.weight(1f).clickable { onPaletteChange(item.id) }.padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp)
                                            .background(item.accent, CircleShape)
                                            .then(if (selected) Modifier.border(3.dp, colors.onBackground, CircleShape) else Modifier),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) Icon(Icons.Rounded.Check, null, tint = Color(0xFF111318))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(item.name, color = colors.onSurfaceVariant, fontSize = 11.sp)
                                }
                            }
                            repeat(3 - rowPalettes.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("COR PERSONALIZADA", color = colors.onSurface, fontSize = 12.sp, letterSpacing = 1.sp)
                    Text("Use qualquer cor em hexadecimal para criar seu próprio destaque.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    OutlinedTextField(
                        value = customHex,
                        onValueChange = { value ->
                            onCustomColorChange(value.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.take(6).uppercase())
                        },
                        label = { Text("Hexadecimal (ex.: FF4D8D)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) }
                    )
                    Text(
                        if (customHex.length == 6) "Sua cor personalizada está aplicada." else "Digite 6 caracteres para aplicar a cor.",
                        color = colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Tema escuro", color = colors.onBackground)
                    Text("O visual escuro continua como padrão. Mais opções de aparência poderão ser adicionadas sem alterar sua rotina.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column {
        Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyCard(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(5.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun QuickAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}
