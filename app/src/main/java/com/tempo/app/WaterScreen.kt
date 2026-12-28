package com.tempo.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.tempo.app.data.TempoDao
import com.tempo.app.ui.TempoBackgroundBrush
import com.tempo.app.ui.TempoPhotoHero
import com.tempo.app.ui.TempoVisual
import com.tempo.app.ui.TempoEyebrow
import com.tempo.app.data.WaterEntryEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun WaterScreen(
    dao: TempoDao,
    startOnboardingSetup: Boolean = false,
    onOnboardingSetupComplete: () -> Unit = {},
    onOnboardingSetupDismiss: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tempo_water", android.content.Context.MODE_PRIVATE) }
    val (feedback, feedbackView) = rememberTempoFeedback()
    var goalMl by remember { mutableIntStateOf(prefs.getInt("goal_ml", 2000).coerceAtLeast(250)) }
    var glassMl by remember { mutableIntStateOf(prefs.getInt("glass_ml", 250).coerceAtLeast(100)) }
    var reason by remember { mutableStateOf(prefs.getString("reason", "Mais disposição") ?: "Mais disposição") }
    var reminders by remember { mutableStateOf(prefs.getBoolean("reminders", true)) }
    var showSetup by remember { mutableStateOf(false) }
    var setupPage by remember { mutableIntStateOf(0) }
    var customGoal by remember { mutableStateOf("%.1f".format(java.util.Locale.US, goalMl / 1000.0)) }
    LaunchedEffect(startOnboardingSetup) {
        if (startOnboardingSetup) {
            setupPage = 0
            showSetup = true
        }
    }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val total by dao.observeWaterTotal(start, end).collectAsState(initial = 0)
    val consumed = total ?: 0
    val percent = (consumed * 100 / goalMl).coerceIn(0, 100)
    val animatedPercent by animateFloatAsState(targetValue = percent / 100f, animationSpec = tween(850), label = "hydration-progress")
    val remaining = (goalMl - consumed).coerceAtLeast(0)
    val glassesDone = consumed / glassMl
    val glassesLeft = (remaining + glassMl - 1) / glassMl
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(TempoBackgroundBrush),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TempoPhotoHero(
                    title = "Cuide do seu ritmo.",
                    subtitle = "Pequenos goles também contam. Um hábito de cada vez.",
                    modifier = Modifier.fillMaxWidth().height(205.dp),
                    imageUrl = TempoVisual.photo,
                    eyebrow = "HIDRATAÇÃO CONSCIENTE"
                )
                TempoEyebrow("SEU CUIDADO DIÁRIO")
                Text("Hidratação", fontSize = 20.sp, color = TempoVisual.text)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, null, tint = colors.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("SEU PROGRESSO DE HOJE", fontSize = 11.sp, letterSpacing = 1.sp, color = colors.onSurfaceVariant)
                    }
                    Text("$consumed ml", fontSize = 34.sp, color = colors.onBackground)
                    LinearProgressIndicator(progress = { animatedPercent }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$percent% da meta", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        Text("Meta: ${formatLiters(goalMl)}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Text("Você já bebeu $glassesDone copos e faltam $glassesLeft para alcançar sua meta.", color = colors.onSurface, fontSize = 14.sp)
                    if (remaining == 0) {
                        Text("Meta concluída. Muito bem por manter esse cuidado hoje!", color = colors.primary)
                    } else {
                        Text("Falta apenas $remaining ml. Um copo de cada vez.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Adicionar água", color = colors.onSurface, fontSize = 18.sp)
                    Text("Tamanho do copo: $glassMl ml", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(150, 200, 250, 300, 500).forEach { amount ->
                            FilterChip(selected = glassMl == amount, onClick = {
                                feedback.play(TempoSoundCue.CLICK, feedbackView)
                                glassMl = amount
                                prefs.edit().putInt("glass_ml", amount).apply()
                            }, label = { Text("$amount") })
                        }
                    }
                    Button(onClick = {
                        feedback.play(TempoSoundCue.WATER_DROP, feedbackView)
                        scope.launch { dao.addWaterEntry(WaterEntryEntity(amountMl = glassMl)) }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Registrar 1 copo ($glassMl ml)")
                    }
                    OutlinedButton(onClick = {
                        feedback.play(TempoSoundCue.WATER_DROP, feedbackView)
                        scope.launch { dao.addWaterEntry(WaterEntryEntity(amountMl = 150)) }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Adicionar 150 ml") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sua meta e seus lembretes", color = colors.onSurface, fontSize = 18.sp)
                    Text("Ajuste a meta de acordo com sua rotina. O aplicativo não define uma quantidade universal.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    OutlinedButton(onClick = {
                        feedback.play(TempoSoundCue.CLICK, feedbackView)
                        setupPage = 0
                        showSetup = true
                    }, modifier = Modifier.fillMaxWidth()) { Text("Personalizar hidratação") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lembretes de água", color = colors.onSurface)
                            Text(if (reminders) "Ativados • lembrete a cada 2 horas" else "Desativados", color = colors.onSurfaceVariant, fontSize = 11.sp)
                        }
                        Switch(checked = reminders, onCheckedChange = {
                            reminders = it
                            prefs.edit().putBoolean("reminders", it).apply()
                            TempoNotifications.scheduleWater(context, it)
                            feedback.play(TempoSoundCue.CLICK, feedbackView)
                        })
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Seu motivo", color = colors.onSurface, fontSize = 17.sp)
                    Text(reason, color = colors.primary, fontSize = 14.sp)
                    Text(motivation(reason, glassesLeft, percent), color = colors.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }
    }

    if (showSetup) {
        AlertDialog(
            containerColor = Color(0xFF17271D),
            shape = RoundedCornerShape(26.dp),
            onDismissRequest = {
                showSetup = false
                if (startOnboardingSetup) onOnboardingSetupDismiss()
            },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (setupPage == 0) "Sua meta de água" else "Seu motivo", color = TempoVisual.text)
                    Text(if (setupPage == 0) "GUIA DO TEMPO • 6 DE 8" else "GUIA DO TEMPO • 7 DE 8", color = TempoVisual.accent, fontSize = 9.sp, letterSpacing = 1.2.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (setupPage == 0) {
                        Text("Qual é sua meta diária de água? Informe o volume em litros. Você poderá ajustar depois.", color = TempoVisual.muted, fontSize = 13.sp)
                        OutlinedTextField(
                            value = customGoal,
                            onValueChange = { customGoal = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                            label = { Text("Meta diária (litros)") },
                            singleLine = true
                        )
                        Text("Equivale a ${formatLiters(((customGoal.replace(',', '.').toDoubleOrNull() ?: 2.0) * 1000).toInt().coerceIn(250, 10000))}.", color = TempoVisual.muted, fontSize = 11.sp)
                    } else {
                        Text("O que mais te motiva a beber água?", color = TempoVisual.muted, fontSize = 13.sp)
                        listOf("Mais disposição", "Cuidar da saúde", "Pele mais saudável", "Melhorar meu desempenho nos treinos", "Criar um hábito saudável").forEach { option ->
                            Surface(
                                onClick = { reason = option; feedback.play(TempoSoundCue.WATER_DROP, feedbackView) },
                                color = if (reason == option) Color(0xFF294630) else Color.Transparent,
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = reason == option, onClick = { reason = option; feedback.play(TempoSoundCue.WATER_DROP, feedbackView) })
                                    Text(option, color = TempoVisual.text, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (setupPage == 0) {
                        val liters = (customGoal.replace(',', '.').toDoubleOrNull() ?: 2.0).coerceIn(0.25, 10.0)
                        goalMl = (liters * 1000).toInt()
                        setupPage = 1
                        feedback.play(TempoSoundCue.NAVIGATION, feedbackView)
                    } else {
                        prefs.edit().putInt("goal_ml", goalMl).putString("reason", reason).apply()
                        showSetup = false
                        feedback.play(TempoSoundCue.SUCCESS, feedbackView)
                        if (startOnboardingSetup) onOnboardingSetupComplete()
                    }
                }) { Text(if (setupPage == 0) "Continuar" else "Concluir") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSetup = false
                    feedback.play(TempoSoundCue.BACK, feedbackView)
                    if (startOnboardingSetup) onOnboardingSetupDismiss()
                }) { Text("Cancelar") }
            }
        )
    }
}

private fun formatLiters(ml: Int): String = "%.2f L".format(java.util.Locale("pt", "BR"), ml / 1000.0).replace(",00", ",0")

private fun motivation(reason: String, glassesLeft: Int, percent: Int): String {
    if (glassesLeft == 0) return "Você chegou à sua meta de hoje. Amanhã tem mais um novo dia."
    return when (reason) {
        "Pele mais saudável" -> listOf(
            "Cada copo é um lembrete de autocuidado. Você está em $percent% da sua meta.",
            "Cuide de você por inteiro: faltam $glassesLeft copos para sua meta de hidratação."
        ).random()
        "Melhorar meu desempenho nos treinos" -> "Hidratação também faz parte da rotina de treino. Faltam $glassesLeft copos para sua meta."
        "Cuidar da saúde" -> "Um hábito simples merece constância. Você já completou $percent% da meta."
        "Mais disposição" -> "Faça uma pausa, respire e beba água. Faltam $glassesLeft copos para sua meta."
        else -> "Passo a passo você constrói um hábito. Você já completou $percent% da meta."
    }
}
