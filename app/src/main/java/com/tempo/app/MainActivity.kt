package com.tempo.app

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.lifecycleScope
import androidx.glance.appwidget.updateAll
import com.tempo.app.widget.NowWidget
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
import kotlinx.coroutines.launch
import com.tempo.app.data.TempoDatabase
import com.tempo.app.data.TempoDao
import com.tempo.app.data.ActivityEntity
import com.tempo.app.data.DailyCheckInEntity
import com.tempo.app.ui.*
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { runCatching { NowWidget().updateAll(this@MainActivity) } }
        TempoNotifications.createChannels(this)
        val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val waterPrefs = getSharedPreferences("tempo_water", MODE_PRIVATE)
        TempoNotifications.scheduleWater(this, waterPrefs.getBoolean("reminders", true))
        val preferenceStore = getSharedPreferences("tempo_preferences", MODE_PRIVATE)
        TempoNotifications.scheduleBedtime(this, preferenceStore.getBoolean("bedtime_reminder", true), preferenceStore.getInt("bedtime_weekday_hour", preferenceStore.getInt("bedtime_hour", 22)), preferenceStore.getInt("bedtime_weekend_hour", 23), preferenceStore.getString("bedtime_routine_days", "1,2,3,4,5")!!.split(",").mapNotNull { it.toIntOrNull() }.toSet())
        val dao = Room.databaseBuilder(applicationContext, TempoDatabase::class.java, "tempo_database")
             .addMigrations(TempoDatabase.MIGRATION_1_2, TempoDatabase.MIGRATION_2_3, TempoDatabase.MIGRATION_3_4, TempoDatabase.MIGRATION_4_5).build().tempoDao()
        setContent { TempoTheme { TempoHome(dao) } }
    }
}

@Composable
private fun TempoHome(dao: TempoDao) {
    var selectedTab by remember { mutableStateOf("Hoje") }
    var showSettings by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("tempo_preferences", android.content.Context.MODE_PRIVATE) }
    var sounds by remember { mutableStateOf(prefs.getBoolean("sounds", true)) }
    var bedtimeReminder by remember { mutableStateOf(prefs.getBoolean("bedtime_reminder", true)) }
    var weekdayBedtimeHour by remember { mutableIntStateOf(prefs.getInt("bedtime_weekday_hour", prefs.getInt("bedtime_hour", 22)).coerceIn(0, 23)) }
    var weekendBedtimeHour by remember { mutableIntStateOf(prefs.getInt("bedtime_weekend_hour", prefs.getInt("bedtime_hour", 23)).coerceIn(0, 23)) }
    var routineDays by remember { mutableStateOf(prefs.getString("bedtime_routine_days", "1,2,3,4,5")!!.split(",").mapNotNull { it.toIntOrNull() }.toSet()) }
    var overlayPermissionCheck by remember { mutableIntStateOf(0) }
    var userGoal by remember { mutableStateOf(prefs.getString("user_goal", tempoGoalOptions.first()) ?: tempoGoalOptions.first()) }
    var selectedGoal by remember { mutableStateOf(userGoal) }
    var onboardingStep by remember { mutableStateOf(if (prefs.getBoolean("onboarding_done", false)) "none" else "goal") }
    val targetBounds = remember { mutableStateMapOf<String, Rect>() }
    var createActivitySignal by remember { mutableIntStateOf(0) }
    val (feedback, view) = rememberTempoFeedback()
    val backupScope = rememberCoroutineScope()
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) backupScope.launch {
            backupStatus = runCatching {
                val stream = context.contentResolver.openOutputStream(uri) ?: error("Não foi possível criar o arquivo.")
                TempoLocalBackup.write(context, dao, stream)
                "Backup salvo com sucesso. Guarde o arquivo fora do celular também."
            }.getOrElse { "Não foi possível salvar o backup: ${it.message ?: "erro desconhecido"}" }
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) backupScope.launch {
            backupStatus = runCatching {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Não foi possível abrir o arquivo.")
                TempoLocalBackup.restore(context, dao, stream)
                val waterPrefs = context.getSharedPreferences("tempo_water", android.content.Context.MODE_PRIVATE)
                val restoredPrefs = context.getSharedPreferences("tempo_preferences", android.content.Context.MODE_PRIVATE)
                sounds = restoredPrefs.getBoolean("sounds", true)
                bedtimeReminder = restoredPrefs.getBoolean("bedtime_reminder", true)
                weekdayBedtimeHour = restoredPrefs.getInt("bedtime_weekday_hour", restoredPrefs.getInt("bedtime_hour", 22)).coerceIn(0, 23)
                weekendBedtimeHour = restoredPrefs.getInt("bedtime_weekend_hour", restoredPrefs.getInt("bedtime_hour", 23)).coerceIn(0, 23)
                routineDays = restoredPrefs.getString("bedtime_routine_days", "1,2,3,4,5")!!.split(",").mapNotNull { it.toIntOrNull() }.toSet()
                TempoNotifications.scheduleBedtime(context, bedtimeReminder, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                TempoNotifications.scheduleWater(context, waterPrefs.getBoolean("reminders", true))
                "Backup restaurado. Suas atividades, sessões, água, check-ins e configurações foram recuperados."
            }.getOrElse { "Não foi possível restaurar: ${it.message ?: "arquivo inválido"}" }
        }
    }
    val tabs = listOf("Hoje", "Rotina", "Calendário", "Foco", "Água", "Progresso")
    val activities by dao.observeActivities().collectAsState(initial = emptyList())
    val todayKey = java.time.LocalDate.now().toString()
    val todayCheckIns by dao.observeDailyCheckIns(todayKey).collectAsState(initial = emptyList())

    fun finishTutorial() {
        prefs.edit().putBoolean("onboarding_done", true).apply()
        onboardingStep = "none"
    }

    Box(Modifier.fillMaxSize()) {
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
                                "Rotina" -> Icons.Rounded.Checklist
                                "Calendário" -> Icons.Rounded.CalendarMonth
                                "Foco" -> Icons.Rounded.PlayCircle
                                "Água" -> Icons.Rounded.WaterDrop
                                else -> Icons.Rounded.Insights
                            }
                            val selected = selectedTab == tab
                            if (tab == "Foco") {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Surface(
                                        onClick = { feedback.play(TempoSoundCue.FOCUS, view); selectedTab = tab },
                                        shape = CircleShape, color = Color.Transparent,
                                        modifier = Modifier.size(54.dp).onGloballyPositioned {
                                            targetBounds["tab_Foco"] = it.boundsInRoot()
                                        }, shadowElevation = 10.dp
                                    ) {
                                        Box(Modifier.background(Brush.linearGradient(listOf(TempoVisual.accentBright, Color(0xFF6BD27A)))), contentAlignment = Alignment.Center) {
                                            Icon(icon, null, tint = Color(0xFF102014), modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                        .onGloballyPositioned { targetBounds["tab_$tab"] = it.boundsInRoot() }
                                        .clickable {
                                            feedback.play(TempoSoundCue.NAVIGATION, view)
                                            selectedTab = tab
                                        }.padding(vertical = 5.dp),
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
                        "Rotina" -> RoutineScreen(
                            dao = dao,
                            tutorialActive = onboardingStep == "create_habit",
                            openCreateSignal = createActivitySignal,
                            onCreateHabitOpened = { if (onboardingStep == "create_habit") onboardingStep = "habit_form" },
                            onActivitySaved = {
                                if (onboardingStep == "habit_form") {
                                    feedback.play(TempoSoundCue.SUCCESS, view)
                                    selectedTab = "Foco"
                                    onboardingStep = "focus_tab"
                                }
                            },
                            onCreateTargetBounds = { targetBounds["create_habit"] = it },
                            onTutorialCreateDismissed = { if (onboardingStep == "habit_form") onboardingStep = "create_habit" }
                        )
                        "Calendário" -> TempoCalendarScreen(dao)
                        "Foco" -> ExecutionScreen(dao)
                        "Água" -> WaterScreen(
                            dao = dao,
                            startOnboardingSetup = onboardingStep == "water_setup",
                            onOnboardingSetupComplete = {
                                onboardingStep = "sleep_setup"
                            },
                            onOnboardingSetupDismiss = { if (onboardingStep == "water_setup") onboardingStep = "water_tab" }
                        )
                        "Progresso" -> TempoProgressScreen(dao)
                        else -> TodayScreen(
                            activities,
                            dao,
                            todayKey,
                            todayCheckIns,
                            { feedback.play(TempoSoundCue.NAVIGATION, view); selectedTab = "Rotina" },
                            { feedback.play(TempoSoundCue.FOCUS, view); selectedTab = "Foco" },
                            { feedback.play(TempoSoundCue.WATER_DROP, view); selectedTab = "Água" },
                            { showSettings = true },
                            feedback,
                            view
                        )
                    }
                }
            }
        }

        when (onboardingStep) {
            "goal" -> TempoGoalDialog(
                selectedGoal = selectedGoal,
                onGoalSelected = { selectedGoal = it },
                onContinue = {
                    userGoal = selectedGoal
                    prefs.edit().putString("user_goal", selectedGoal).apply()
                    onboardingStep = "intro"
                }
            )
            "intro" -> TempoTutorialOverlay(
                stepNumber = 1, totalSteps = 10,
                title = "Seu tempo começa aqui.",
                description = "Na aba Hoje você acompanha o dia, vê o que vem a seguir e encontra atalhos. Rotina guarda atividades recorrentes; Calendário é para compromissos pontuais; Foco organiza sessões; Água acompanha hidratação; e Progresso mostra sua evolução.",
                targetBounds = null, primaryLabel = "Começar",
                onPrimary = { onboardingStep = "routine_tab" },
                onSkip = { finishTutorial() }
            )
            "routine_tab" -> TempoTutorialOverlay(
                stepNumber = 2, totalSteps = 10,
                title = "Sua rotina.",
                description = "Cadastre atividades recorrentes, escolha os dias, horários e duração. Marque horários fixos quando não puderem ser deslocados. O Tempo usa isso para avaliar conflitos e ajudar a reorganizar o dia.",
                targetBounds = targetBounds["tab_Rotina"], primaryLabel = "Ir para Rotina",
                onPrimary = { selectedTab = "Rotina"; onboardingStep = "create_habit" },
                onSkip = { finishTutorial() },
                onTargetClick = { selectedTab = "Rotina"; onboardingStep = "create_habit" }
            )
            "create_habit" -> TempoTutorialOverlay(
                stepNumber = 3, totalSteps = 10,
                title = "Crie seu primeiro hábito.",
                description = "Crie uma atividade de exemplo: dê nome, categoria, dias e horários. Ative sessões de foco para dividir o trabalho em concentração e pausas. Atividades fixas não devem ser movidas ao reorganizar o dia.",
                targetBounds = targetBounds["create_habit"], primaryLabel = "Abrir criação",
                secondaryLabel = "Pular esta etapa",
                onPrimary = {
                    selectedTab = "Rotina"
                    createActivitySignal += 1
                },
                onSkip = {
                    selectedTab = "Foco"
                    onboardingStep = "focus_tab"
                },
                onTargetClick = { selectedTab = "Rotina"; createActivitySignal += 1 }
            )
            "focus_tab" -> TempoTutorialOverlay(
                stepNumber = 4, totalSteps = 10,
                title = "Hora de entrar em foco.",
                description = "O Foco acompanha blocos de concentração e pausas. Use-o quando uma atividade exigir atenção contínua; o cronômetro não é obrigatório para tarefas comuns. Você pode pausar e retomar sessões.",
                targetBounds = targetBounds["tab_Foco"], primaryLabel = "Próximo",
                onPrimary = { selectedTab = "Água"; onboardingStep = "water_tab" },
                onSkip = { finishTutorial() },
                onTargetClick = { selectedTab = "Foco" }
            )
            "water_tab" -> TempoTutorialOverlay(
                stepNumber = 5, totalSteps = 10,
                title = "Hidratação também faz parte da rotina.",
                description = "Registre o que bebeu, acompanhe a meta e personalize lembretes. A meta e os avisos podem ser ajustados depois; eles não precisam atrapalhar seus horários de descanso.",
                targetBounds = targetBounds["tab_Água"], primaryLabel = "Configurar água",
                onPrimary = { selectedTab = "Água"; onboardingStep = "water_setup" },
                onSkip = { finishTutorial() },
                onTargetClick = { selectedTab = "Água"; onboardingStep = "water_setup" }
            )
            "sleep_setup" -> TempoSleepSetupDialog(
                enabled = bedtimeReminder,
                weekdayHour = weekdayBedtimeHour,
                weekendHour = weekendBedtimeHour,
                routineDays = routineDays,
                onRoutineDaysChange = { routineDays = it },
                onEnabledChange = { bedtimeReminder = it },
                onWeekdayHourChange = { weekdayBedtimeHour = it },
                onWeekendHourChange = { weekendBedtimeHour = it },
                onContinue = {
                    prefs.edit()
                        .putBoolean("bedtime_reminder", bedtimeReminder)
                        .putInt("bedtime_weekday_hour", weekdayBedtimeHour)
                        .putInt("bedtime_weekend_hour", weekendBedtimeHour)
                        .putInt("bedtime_hour", weekdayBedtimeHour)
                        .putString("bedtime_routine_days", routineDays.sorted().joinToString(","))
                        .apply()
                    TempoNotifications.scheduleBedtime(context, bedtimeReminder, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                    onboardingStep = "overlay_permission"
                },
                onSkip = { onboardingStep = "overlay_permission" }
            )
            "overlay_permission" -> {
                val hasOverlayPermission = remember(overlayPermissionCheck) {
                    Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)
                }
                TempoOverlayPermissionDialog(
                    granted = hasOverlayPermission,
                    onOpenSettings = {
                        if (Build.VERSION.SDK_INT >= 23) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } else {
                            overlayPermissionCheck++
                        }
                    },
                    onCheckAgain = { overlayPermissionCheck++ },
                    onContinue = { onboardingStep = "finish" },
                    onSkip = { onboardingStep = "finish" }
                )
            }
            "finish" -> TempoTutorialOverlay(
                stepNumber = 10, totalSteps = 10,
                title = "Tudo pronto para começar.",
                description = "Seu objetivo — $userGoal — personaliza mensagens. Você escolheu seus próprios dias de rotina e configurou horários de descanso para dias de rotina e dias livres. Na Rotina, Calendário e Foco você pode ajustar seus planos.",
                targetBounds = null, primaryLabel = "Concluir",
                onPrimary = { finishTutorial() },
                onSkip = { finishTutorial() }
            )
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = Color(0xFF17271D), shape = RoundedCornerShape(26.dp),
            title = { Text("Seu espaço", color = TempoVisual.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text("Ajustes do Tempo", color = TempoVisual.muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Efeitos sonoros", color = TempoVisual.text)
                            Text("Gotas, toques, transições e confirmações.", color = TempoVisual.muted, fontSize = 11.sp)
                        }
                        Switch(checked = sounds, onCheckedChange = {
                            sounds = it
                            prefs.edit().putBoolean("sounds", it).apply()
                            if (it) feedback.play(TempoSoundCue.SUCCESS, view)
                        })
                    }
                    HorizontalDivider(color = TempoVisual.border)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lembrete para desacelerar", color = TempoVisual.text)
                            Text("Mensagem noturna personalizada pelo seu objetivo.", color = TempoVisual.muted, fontSize = 11.sp)
                        }
                        Switch(checked = bedtimeReminder, onCheckedChange = {
                            bedtimeReminder = it
                            prefs.edit().putBoolean("bedtime_reminder", it).apply()
                            TempoNotifications.scheduleBedtime(context, it, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                            feedback.play(TempoSoundCue.CLICK, view)
                        })
                    }
                    if (bedtimeReminder) {
                        Text("SELECIONE SEUS DIAS DE ROTINA", color = TempoVisual.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        val settingsDayNames = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                            settingsDayNames.forEachIndexed { index, day ->
                                val dayNumber = index + 1
                                val selected = dayNumber in routineDays
                                Surface(onClick = {
                                    routineDays = if (selected) routineDays - dayNumber else routineDays + dayNumber
                                    prefs.edit().putString("bedtime_routine_days", routineDays.sorted().joinToString(",")).apply()
                                    TempoNotifications.scheduleBedtime(context, true, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                                }, shape = RoundedCornerShape(10.dp), color = if (selected) Color(0xFF34543A) else Color(0xFF25352A), modifier = Modifier.weight(1f)) {
                                    Text(day, color = if (selected) TempoVisual.accent else TempoVisual.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 9.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                }
                            }
                        }
                        Text("${routineDays.size} dias de rotina · ${7-routineDays.size} dias livres", color = TempoVisual.muted, fontSize = 10.sp)
                        Text("Dias de rotina: %02d:00".format(weekdayBedtimeHour), color = TempoVisual.text, fontSize = 12.sp)
                        Slider(value = weekdayBedtimeHour.toFloat(), onValueChange = { weekdayBedtimeHour = it.toInt().coerceIn(0, 23) }, onValueChangeFinished = {
                            prefs.edit().putInt("bedtime_weekday_hour", weekdayBedtimeHour).putInt("bedtime_hour", weekdayBedtimeHour).apply()
                            TempoNotifications.scheduleBedtime(context, true, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                        }, valueRange = 0f..23f, steps = 22)
                        Text("Dias livres: %02d:00".format(weekendBedtimeHour), color = TempoVisual.text, fontSize = 12.sp)
                        Slider(value = weekendBedtimeHour.toFloat(), onValueChange = { weekendBedtimeHour = it.toInt().coerceIn(0, 23) }, onValueChangeFinished = {
                            prefs.edit().putInt("bedtime_weekend_hour", weekendBedtimeHour).apply()
                            TempoNotifications.scheduleBedtime(context, true, weekdayBedtimeHour, weekendBedtimeHour, routineDays)
                        }, valueRange = 0f..23f, steps = 22)
                        Text("Os dias livres são todos os dias que você não selecionar acima.", color = TempoVisual.muted, fontSize = 10.sp)
                    }
                    HorizontalDivider(color = TempoVisual.border)
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("POP-UPS PERSONALIZADOS", color = TempoVisual.accent, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)) "Permissão ativada: avisos personalizados podem aparecer sobre outros aplicativos." else "Permissão necessária para mostrar os avisos personalizados por cima de outros aplicativos.",
                            color = TempoVisual.muted, fontSize = 11.sp
                        )
                        OutlinedButton(onClick = {
                            feedback.play(TempoSoundCue.CLICK, view)
                            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(context)) {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                            } else {
                                overlayPermissionCheck++
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Layers, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)) "Permissão de sobreposição ativada" else "Ativar pop-ups sobre outros apps")
                        }
                        TextButton(onClick = { overlayPermissionCheck++ }) { Text("Atualizar status da permissão", color = TempoVisual.accent) }
                    }
                    HorizontalDivider(color = TempoVisual.border)
                    Text("BACKUP E RESTAURAÇÃO", color = TempoVisual.accent, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                    Text("Crie um arquivo com suas atividades, sessões de foco, registros de água, check-ins e preferências. Salve em Documentos ou no Google Drive para não depender dos dados internos do app.", color = TempoVisual.muted, fontSize = 11.sp)
                    OutlinedButton(
                        onClick = {
                            feedback.play(TempoSoundCue.CLICK, view)
                            val date = java.time.LocalDate.now().toString()
                            exportBackup.launch("Tempo-backup-$date.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Icon(Icons.Rounded.Upload, null); Spacer(Modifier.width(8.dp)); Text("Exportar backup") }
                    OutlinedButton(
                        onClick = {
                            feedback.play(TempoSoundCue.CLICK, view)
                            importBackup.launch(arrayOf("application/json", "text/json"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Restaurar backup") }
                    backupStatus?.let { Text(it, color = if (it.startsWith("Não foi")) MaterialTheme.colorScheme.error else TempoVisual.accent, fontSize = 11.sp) }
                    Text("O backup é um arquivo seu. A restauração substitui os dados atuais do Tempo pelos dados do arquivo escolhido.", color = TempoVisual.muted, fontSize = 10.sp)
                    Text("Objetivo atual: $userGoal", color = TempoVisual.muted, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { feedback.play(TempoSoundCue.BACK, view); showSettings = false }) {
                    Text("Concluir", color = TempoVisual.accent)
                }
            }
        )
    }
}

@Composable
private fun TempoSleepSetupDialog(
    enabled: Boolean,
    weekdayHour: Int,
    weekendHour: Int,
    routineDays: Set<Int>,
    onRoutineDaysChange: (Set<Int>) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onWeekdayHourChange: (Int) -> Unit,
    onWeekendHourChange: (Int) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val (feedback, feedbackView) = rememberTempoFeedback()
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF17271D),
        shape = RoundedCornerShape(26.dp),
        title = { Text("Seu descanso também tem rotina 🌙", color = TempoVisual.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escolha quais dias fazem parte da sua rotina. Todos os dias não selecionados serão considerados dias livres, sem depender do calendário tradicional.", color = TempoVisual.muted, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Lembrete para desacelerar", color = TempoVisual.text)
                        Text("Aviso personalizado antes do descanso.", color = TempoVisual.muted, fontSize = 11.sp)
                    }
                    Switch(checked = enabled, onCheckedChange = onEnabledChange)
                }
                if (enabled) {
                    Text("QUAIS SÃO SEUS DIAS DE ROTINA?", color = TempoVisual.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    val dayNames = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        dayNames.forEachIndexed { index, day ->
                            val dayNumber = index + 1
                            val selected = dayNumber in routineDays
                            Surface(onClick = { onRoutineDaysChange(if (selected) routineDays - dayNumber else routineDays + dayNumber) }, shape = RoundedCornerShape(10.dp), color = if (selected) Color(0xFF34543A) else Color(0xFF25352A), modifier = Modifier.weight(1f)) {
                                Text(day, color = if (selected) TempoVisual.accent else TempoVisual.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                    Text("${routineDays.size} dias de rotina · ${7-routineDays.size} dias livres", color = TempoVisual.muted, fontSize = 11.sp)
                    Text("Hora de começar a desacelerar: %02d:00".format(weekdayHour), color = TempoVisual.text, fontSize = 12.sp)
                    Slider(value = weekdayHour.toFloat(), onValueChange = { onWeekdayHourChange(it.toInt().coerceIn(0, 23)) }, valueRange = 0f..23f, steps = 22)
                    Text("HORÁRIO PARA DIAS DE ROTINA", color = TempoVisual.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Hora de começar a desacelerar: %02d:00".format(weekendHour), color = TempoVisual.text, fontSize = 12.sp)
                    Slider(value = weekendHour.toFloat(), onValueChange = { onWeekendHourChange(it.toInt().coerceIn(0, 23)) }, valueRange = 0f..23f, steps = 22)
                    Text("HORÁRIO PARA DIAS LIVRES", color = TempoVisual.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Esses horários são independentes. Você pode selecionar qualquer combinação de dias, inclusive todos ou nenhum.", color = TempoVisual.muted, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { feedback.play(TempoSoundCue.SUCCESS, feedbackView); onContinue() }) { Text("Salvar e continuar") }
        },
        dismissButton = {
            TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); onSkip() }) { Text("Configurar depois", color = TempoVisual.muted) }
        }
    )
}

@Composable
private fun TempoOverlayPermissionDialog(
    granted: Boolean,
    onOpenSettings: () -> Unit,
    onCheckAgain: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val (feedback, feedbackView) = rememberTempoFeedback()
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF17271D),
        shape = RoundedCornerShape(26.dp),
        title = { Text("Ative os avisos flutuantes", color = TempoVisual.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Para permitir que o Tempo mostre um pequeno aviso flutuante sobre outros aplicativos, abra a configuração especial abaixo e autorize “Exibir sobre outros apps”.",
                    color = TempoVisual.muted, fontSize = 13.sp
                )
                Surface(
                    color = if (granted) Color(0xFF294630) else Color(0xFF26352B),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (granted) "✓ Permissão concedida" else "Permissão ainda não concedida",
                        color = if (granted) TempoVisual.accent else TempoVisual.text,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        fontSize = 12.sp
                    )
                }
                Text(
                    "Você pode continuar sem autorizar. Os lembretes normais continuam funcionando como notificações do Android.",
                    color = TempoVisual.muted, fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                Button(onClick = {
                    feedback.play(TempoSoundCue.NAVIGATION, feedbackView)
                    if (granted) onContinue() else onOpenSettings()
                }) {
                    Text(if (granted) "Continuar" else "Abrir configurações")
                }
                if (!granted) {
                    TextButton(onClick = {
                        feedback.play(TempoSoundCue.CLICK, feedbackView)
                        onCheckAgain()
                    }) { Text("Já ativei, verificar", color = TempoVisual.accent) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); onSkip() }) {
                Text("Agora não", color = TempoVisual.muted)
            }
        }
    )
}

@Composable
private fun TodayScreen(
    activities: List<ActivityEntity>,
    dao: TempoDao,
    todayKey: String,
    checkIns: List<DailyCheckInEntity>,
    onRoutine: () -> Unit,
    onFocus: () -> Unit,
    onWater: () -> Unit,
    onSettings: () -> Unit,
    feedback: TempoFeedback,
    feedbackView: android.view.View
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
                IconButton(onClick = { feedback.play(TempoSoundCue.CLICK, feedbackView); onSettings() }) { Icon(Icons.Rounded.Tune, "Configurações", tint = TempoVisual.text) }
            }
        }
        item {
            TempoPhotoHero(
                title = greeting + ".\nFaça o dia acontecer.",
                subtitle = "Pequenos passos constroem grandes mudanças.",
                modifier = Modifier.fillMaxWidth().height(276.dp),
                eyebrow = "SEU DIA, NO SEU RITMO",
                action = {
                    Surface(onClick = { feedback.play(TempoSoundCue.NAVIGATION, feedbackView); onRoutine() }, shape = RoundedCornerShape(12.dp), color = Color(0xFFC0FA85)) {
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
            val dayNumber = java.time.LocalDate.now().dayOfWeek.value
            val plannedToday = activities.filter { it.daysOfWeek.split(",").contains(dayNumber.toString()) }
            val doneCount = plannedToday.count { task -> checkIns.any { it.activityId == task.id && it.completed } }
            val checkInScope = rememberCoroutineScope()
            TempoGlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        TempoEyebrow("CHECK-IN DIÁRIO")
                        Text("O que você já fez hoje?", color = TempoVisual.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("$doneCount/${plannedToday.size}", color = TempoVisual.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                if (plannedToday.isEmpty()) {
                    Text("Suas atividades programadas para hoje aparecerão aqui. Adicione dias na aba Rotina.", color = TempoVisual.muted, fontSize = 12.sp)
                } else {
                    plannedToday.forEach { task ->
                        val completed = checkIns.any { it.activityId == task.id && it.completed }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = completed,
                                onCheckedChange = { checked ->
                                    feedback.play(if (checked) TempoSoundCue.SUCCESS else TempoSoundCue.CLICK, feedbackView)
                                    val checkInId = "${todayKey}_${task.id}"
                                    checkInScope.launch {
                                        if (checked) dao.saveDailyCheckIn(DailyCheckInEntity(id = checkInId, activityId = task.id, dateKey = todayKey))
                                        else dao.deleteDailyCheckIn(checkInId)
                                    }
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(task.title, color = if (completed) TempoVisual.muted else TempoVisual.text, fontSize = 13.sp, textDecoration = if (completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                                Text("%02d:%02d – %02d:%02d".format(task.startMinuteOfDay / 60, task.startMinuteOfDay % 60, task.endMinuteOfDay / 60, task.endMinuteOfDay % 60), color = TempoVisual.muted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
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
                TextButton(onClick = { feedback.play(TempoSoundCue.NAVIGATION, feedbackView); onRoutine() }) { Text("Ver tudo ↗", color = TempoVisual.accent, fontSize = 11.sp) }
            }
        }
        if (activities.isEmpty()) {
            item {
                TempoGlassCard(Modifier.fillMaxWidth()) {
                    Text("Sua jornada começa aqui", color = TempoVisual.text, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Adicione seu primeiro hábito ou atividade para preencher sua agenda.", color = TempoVisual.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { feedback.play(TempoSoundCue.CLICK, feedbackView); onRoutine() }) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(5.dp)); Text("Criar primeira atividade") }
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
                            Text(if (activity.useFocusSessions) activity.category + " · " + activity.durationMinutes + " min de foco" else activity.category, color = TempoVisual.muted, fontSize = 11.sp)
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
