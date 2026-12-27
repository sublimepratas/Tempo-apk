package com.tempo.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.data.ActiveRunEntity
import com.tempo.app.data.ActivityEntity
import com.tempo.app.data.TempoDao
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExecutionScreen(dao: TempoDao) {
    val activities by dao.observeActivities().collectAsState(initial = emptyList())
    val run by dao.observeActiveRun().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(run?.isRunning) {
        while (run?.isRunning == true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val currentRun = run
    val activity = activities.firstOrNull { it.id == currentRun?.activityId }
    val elapsed = currentRun?.let {
        it.elapsedBeforePauseMillis +
            if (it.isRunning) (now - it.startedAtEpochMillis).coerceAtLeast(0) else 0
    } ?: 0L
    val totalMillis = (activity?.durationMinutes ?: 0) * 60_000L
    val remaining = (totalMillis - elapsed).coerceAtLeast(0)
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(currentRun?.id, currentRun?.status, currentRun?.isRunning, elapsed, totalMillis) {
        val current = currentRun
        if (current != null && current.status == "RUNNING" && current.isRunning &&
            totalMillis > 0 && elapsed >= totalMillis
        ) {
            dao.saveActiveRun(current.copy(
                elapsedBeforePauseMillis = totalMillis,
                isRunning = false,
                status = "COMPLETED"
            ))
        }
    }

    if (currentRun == null || currentRun.status == "COMPLETED" || activity == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Modo de foco", color = colors.onBackground, fontSize = 26.sp)
                Text("Escolha uma atividade e dedique seu tempo a ela.", color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
            if (currentRun?.status == "COMPLETED") {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Atividade concluída!", color = colors.onSurface, fontSize = 20.sp)
                            Text("Você reservou tempo para o que importa.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                            TextButton(onClick = { scope.launch { dao.clearActiveRun() } }) { Text("Voltar às atividades") }
                        }
                    }
                }
            }
            item { Text("Atividades disponíveis", color = colors.onBackground, fontSize = 17.sp) }
            if (activities.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
                        Text("Primeiro, crie uma atividade na seção Rotina.", color = colors.onSurfaceVariant, modifier = Modifier.padding(18.dp))
                    }
                }
            } else {
                items(activities, key = { it.id }) { item ->
                    StartActivityCard(item) {
                        scope.launch {
                            dao.saveActiveRun(
                                ActiveRunEntity(
                                    activityId = item.id,
                                    startedAtEpochMillis = System.currentTimeMillis(),
                                    elapsedBeforePauseMillis = 0,
                                    isRunning = true,
                                    status = "RUNNING"
                                )
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Text("SESSÃO EM ANDAMENTO", color = colors.primary, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text(activity.title, color = colors.onBackground, fontSize = 25.sp)
            Text(activity.category, color = colors.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(236.dp)) {
                CircularProgressIndicator(
                    progress = { if (totalMillis > 0) (elapsed.toFloat() / totalMillis).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    color = colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatDuration(remaining), color = colors.onBackground, fontSize = 38.sp)
                    Text(if (currentRun.isRunning) "restantes" else "pausado", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            Text("${formatDuration(elapsed)} de ${formatDuration(totalMillis)}", color = colors.onSurfaceVariant, fontSize = 13.sp)
            LinearProgressIndicator(
                progress = { if (totalMillis > 0) (elapsed.toFloat() / totalMillis).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth(),
                color = colors.primary,
                trackColor = colors.surfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (currentRun.isRunning) {
                    Button(onClick = {
                        val current = currentRun
                        val accumulated = current.elapsedBeforePauseMillis +
                            (System.currentTimeMillis() - current.startedAtEpochMillis).coerceAtLeast(0)
                        scope.launch {
                            dao.saveActiveRun(current.copy(
                                elapsedBeforePauseMillis = accumulated,
                                isRunning = false
                            ))
                        }
                    }) {
                        Icon(Icons.Rounded.Pause, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pausar")
                    }
                } else {
                    Button(onClick = {
                        val current = currentRun
                        scope.launch {
                            dao.saveActiveRun(current.copy(
                                startedAtEpochMillis = System.currentTimeMillis(),
                                isRunning = true,
                                status = "RUNNING"
                            ))
                        }
                    }) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Continuar")
                    }
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        dao.saveActiveRun(currentRun.copy(
                            elapsedBeforePauseMillis = elapsed.coerceAtMost(totalMillis),
                            isRunning = false,
                            status = "COMPLETED"
                        ))
                    }
                }) {
                    Icon(Icons.Rounded.Stop, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Concluir")
                }
            }
            Text("Seu progresso é salvo automaticamente neste aparelho.", color = colors.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StartActivityCard(activity: ActivityEntity, onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(activity.title, color = colors.onSurface, fontSize = 16.sp)
                Text("${activity.category} • ${activity.durationMinutes} min", color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
            FilledIconButton(onClick = onStart) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Iniciar ${activity.title}")
            }
        }
    }
}

private fun formatDuration(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, remainder)
    else "%02d:%02d".format(minutes, remainder)
}
