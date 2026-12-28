package com.tempo.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.tempo.app.data.ActiveRunEntity
import com.tempo.app.data.ActivityEntity
import com.tempo.app.data.FocusSegmentEntity
import com.tempo.app.data.TempoDao
import com.tempo.app.ui.TempoBackgroundBrush
import com.tempo.app.ui.TempoVisual
import com.tempo.app.ui.TempoPhotoHero
import com.tempo.app.ui.TempoEyebrow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExecutionScreen(dao: TempoDao) {
    val activities by dao.observeActivities().collectAsState(initial = emptyList())
    val focusActivities = activities.filter { it.useFocusSessions }
    val run by dao.observeActiveRun().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val (feedback, feedbackView) = rememberTempoFeedback()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var segments by remember { mutableStateOf<List<FocusSegmentEntity>>(emptyList()) }

    val currentRun = run
    val activity = activities.firstOrNull { it.id == currentRun?.activityId && it.useFocusSessions }

    LaunchedEffect(activity?.id, activity?.useFocusSessions) {
        segments = if (activity?.useFocusSessions == true) dao.getSegments(activity.id) else emptyList()
    }

    LaunchedEffect(currentRun?.isRunning, currentRun?.startedAtEpochMillis) {
        while (currentRun?.isRunning == true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val focusPlanReady = activity?.useFocusSessions != true || segments.isNotEmpty()
    val hasFocusPlan = activity?.useFocusSessions == true && segments.isNotEmpty()
    val safeSegmentIndex = currentRun?.currentSegmentIndex?.coerceIn(0, (segments.size - 1).coerceAtLeast(0)) ?: 0
    val currentSegment = if (hasFocusPlan) segments.getOrNull(safeSegmentIndex) else null
    val phaseDurationMillis = ((currentSegment?.durationMinutes ?: activity?.durationMinutes ?: 0) * 60_000L)
    val phaseElapsed = currentRun?.let {
        it.elapsedBeforePauseMillis +
            if (it.isRunning) (now - it.startedAtEpochMillis).coerceAtLeast(0) else 0
    } ?: 0L
    val phaseRemaining = (phaseDurationMillis - phaseElapsed).coerceAtLeast(0)
    val animatedPhaseProgress by animateFloatAsState(targetValue = if (phaseDurationMillis > 0) (phaseElapsed.toFloat() / phaseDurationMillis).coerceIn(0f, 1f) else 0f, animationSpec = tween(650), label = "focus-progress")
    val planTotalMillis = if (hasFocusPlan) segments.sumOf { it.durationMinutes } * 60_000L
        else (activity?.durationMinutes ?: 0) * 60_000L
    val completedBeforePhase = if (hasFocusPlan) {
        segments.take(safeSegmentIndex).sumOf { it.durationMinutes } * 60_000L
    } else 0L
    val overallElapsed = (completedBeforePhase + phaseElapsed).coerceAtMost(planTotalMillis)
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(
        currentRun?.id, currentRun?.status, currentRun?.isRunning,
        currentRun?.currentSegmentIndex, phaseElapsed, phaseDurationMillis,
        hasFocusPlan, segments.size
    ) {
        val active = currentRun
        if (active != null && active.status == "RUNNING" && active.isRunning &&
            focusPlanReady && phaseDurationMillis > 0 && phaseElapsed >= phaseDurationMillis
        ) {
            if (hasFocusPlan && active.currentSegmentIndex < segments.lastIndex) {
                dao.saveActiveRun(active.copy(
                    startedAtEpochMillis = System.currentTimeMillis(),
                    elapsedBeforePauseMillis = 0,
                    currentSegmentIndex = active.currentSegmentIndex + 1,
                    isRunning = true
                ))
            } else {
                dao.saveActiveRun(active.copy(
                    elapsedBeforePauseMillis = phaseDurationMillis,
                    isRunning = false,
                    status = "COMPLETED"
                ))
            }
        }
    }

    if (currentRun == null || currentRun.status == "COMPLETED" || activity == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(TempoBackgroundBrush),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TempoPhotoHero(
                    title = "Entre no foco.",
                    subtitle = "Proteja um espaço para o que importa.",
                    modifier = Modifier.fillMaxWidth().height(205.dp),
                    imageUrl = TempoVisual.photoForest,
                    eyebrow = "PRESENÇA • CONCENTRAÇÃO"
                )
                TempoEyebrow("ESCOLHA SEU PRÓXIMO PASSO")
                Text("Atividades disponíveis", color = TempoVisual.text, fontSize = 19.sp)
            }
            if (currentRun?.status == "COMPLETED") {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Atividade concluída!", color = colors.onSurface, fontSize = 20.sp)
                            Text("Você reservou tempo para o que importa.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                            TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); scope.launch { dao.clearActiveRun() } }) { Text("Voltar às atividades") }
                        }
                    }
                }
            }
            item { Text("Atividades disponíveis", color = colors.onBackground, fontSize = 17.sp) }
            if (focusActivities.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Suas sessões vão aparecer aqui.", color = colors.onSurface, fontSize = 18.sp)
                            Text(
                                "Quando você criar uma atividade na aba Rotina e ativar “Usar sessões de foco”, os blocos de concentração e as pausas aparecerão nesta área. Atividades comuns, como tarefas de casa ou compromissos, continuam apenas com horário de início e término.",
                                color = colors.onSurfaceVariant, fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(focusActivities, key = { it.id }) { item ->
                    StartActivityCard(item) {
                        feedback.play(TempoSoundCue.FOCUS, feedbackView)
                        scope.launch {
                            dao.saveActiveRun(
                                ActiveRunEntity(
                                    activityId = item.id,
                                    startedAtEpochMillis = System.currentTimeMillis(),
                                    elapsedBeforePauseMillis = 0,
                                    isRunning = true,
                                    status = "RUNNING",
                                    currentSegmentIndex = 0
                                )
                            )
                        }
                    }
                }
            }
        }
    } else if (!focusPlanReady) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().background(TempoBackgroundBrush).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(4.dp))
            TempoEyebrow(if (currentSegment?.kind == "BREAK") "PAUSA • RESPIRE" else "MOMENTO DE CONCENTRAÇÃO")
            Text(activity.title, color = colors.onBackground, fontSize = 25.sp)
            Text(
                if (currentSegment?.kind == "BREAK") "Descanse um pouco. Você está indo bem."
                else activity.category,
                color = colors.onSurfaceVariant, fontSize = 13.sp
            )
            if (hasFocusPlan) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    segments.forEachIndexed { index, segment ->
                        val active = index == safeSegmentIndex
                        val passed = index < safeSegmentIndex
                        Surface(
                            color = when {
                                active -> colors.primary
                                passed -> colors.primary.copy(alpha = 0.35f)
                                else -> colors.surfaceVariant
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(segment.durationMinutes.toFloat().coerceAtLeast(1f)).height(6.dp)
                        ) {}
                    }
                }
                Text(
                    "Etapa ${safeSegmentIndex + 1} de ${segments.size} • ${if (currentSegment?.kind == "BREAK") "Intervalo" else "Foco"}",
                    color = colors.onSurfaceVariant, fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(250.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x333D9B52), Color.Transparent)), RoundedCornerShape(50))) {
                CircularProgressIndicator(
                    progress = { animatedPhaseProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    color = colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatDuration(phaseRemaining), color = colors.onBackground, fontSize = 38.sp)
                    Text(if (currentRun.isRunning) "restantes" else "pausado", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            Text(
                "${formatDuration(overallElapsed)} de ${formatDuration(planTotalMillis)} no total",
                color = colors.onSurfaceVariant, fontSize = 12.sp
            )
            LinearProgressIndicator(
                progress = { if (planTotalMillis > 0) (overallElapsed.toFloat() / planTotalMillis).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth(),
                color = colors.primary,
                trackColor = colors.surfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (currentRun.isRunning) {
                    Button(onClick = {
                        feedback.play(TempoSoundCue.CLICK, feedbackView)
                        val active = currentRun
                        val accumulated = active.elapsedBeforePauseMillis +
                            (System.currentTimeMillis() - active.startedAtEpochMillis).coerceAtLeast(0)
                        scope.launch {
                            dao.saveActiveRun(active.copy(
                                elapsedBeforePauseMillis = accumulated,
                                isRunning = false
                            ))
                        }
                    }) {
                        Icon(Icons.Rounded.Pause, null)
                        Spacer(Modifier.width(5.dp))
                        Text("Pausar")
                    }
                } else {
                    Button(onClick = {
                        feedback.play(TempoSoundCue.FOCUS, feedbackView)
                        scope.launch {
                            dao.saveActiveRun(currentRun.copy(
                                startedAtEpochMillis = System.currentTimeMillis(),
                                isRunning = true,
                                status = "RUNNING"
                            ))
                        }
                    }) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(5.dp))
                        Text("Continuar")
                    }
                }
                if (hasFocusPlan && safeSegmentIndex < segments.lastIndex) {
                    OutlinedButton(onClick = {
                        feedback.play(TempoSoundCue.NAVIGATION, feedbackView)
                        scope.launch {
                            dao.saveActiveRun(currentRun.copy(
                                startedAtEpochMillis = System.currentTimeMillis(),
                                elapsedBeforePauseMillis = 0,
                                currentSegmentIndex = currentRun.currentSegmentIndex + 1,
                                isRunning = true
                            ))
                        }
                    }) {
                        Icon(Icons.Rounded.SkipNext, null)
                        Spacer(Modifier.width(5.dp))
                        Text("Pular etapa")
                    }
                }
                OutlinedButton(onClick = {
                    feedback.play(TempoSoundCue.SUCCESS, feedbackView)
                    scope.launch {
                        dao.saveActiveRun(currentRun.copy(
                            elapsedBeforePauseMillis = phaseDurationMillis,
                            isRunning = false,
                            status = "COMPLETED"
                        ))
                    }
                }) {
                    Icon(Icons.Rounded.Stop, null)
                    Spacer(Modifier.width(5.dp))
                    Text("Concluir")
                }
            }
            Text("O progresso é salvo automaticamente neste aparelho.", color = colors.onSurfaceVariant, fontSize = 11.sp)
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
