package com.tempo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.tempo.app.data.ActivityEntity
import com.tempo.app.data.FocusSegmentEntity
import com.tempo.app.data.TempoDao
import com.tempo.app.ui.TempoBackgroundBrush
import com.tempo.app.ui.TempoPhotoHero
import com.tempo.app.ui.TempoVisual
import com.tempo.app.ui.TempoEyebrow
import kotlinx.coroutines.launch

private val weekDays = listOf(
    1 to "Seg", 2 to "Ter", 3 to "Qua", 4 to "Qui",
    5 to "Sex", 6 to "Sáb", 7 to "Dom"
)

@Composable
fun RoutineScreen(
    dao: TempoDao,
    tutorialActive: Boolean = false,
    onCreateHabitOpened: () -> Unit = {},
    onActivitySaved: () -> Unit = {},
    onCreateTargetBounds: (Rect) -> Unit = {},
    onTutorialCreateDismissed: () -> Unit = {},
    openCreateSignal: Int = 0
) {
    val activities by dao.observeActivities().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val (feedback, feedbackView) = rememberTempoFeedback()
    LaunchedEffect(activities) {
        TempoNotifications.scheduleTasks(context, activities)
    }
    var editing by remember { mutableStateOf<ActivityEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var tutorialEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ActivityEntity?>(null) }
    LaunchedEffect(openCreateSignal) {
        if (openCreateSignal > 0) {
            editing = null
            tutorialEditor = true
            onCreateHabitOpened()
            showEditor = true
        }
    }
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(TempoBackgroundBrush),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TempoPhotoHero(
                    title = "Sua rotina.",
                    subtitle = "Organize seus horários e respeite seu próprio ritmo.",
                    modifier = Modifier.fillMaxWidth().height(205.dp),
                    imageUrl = TempoVisual.photoForest,
                    eyebrow = "PLANEJAMENTO CONSCIENTE"
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        TempoEyebrow("SEU PLANEJAMENTO")
                        Text("Atividades e hábitos", color = TempoVisual.text, fontSize = 19.sp)
                    }
                    FilledIconButton(
                        onClick = {
                            feedback.play(TempoSoundCue.CLICK, feedbackView)
                            editing = null
                            tutorialEditor = tutorialActive
                            if (tutorialActive) onCreateHabitOpened()
                            showEditor = true
                        },
                        modifier = Modifier.onGloballyPositioned { onCreateTargetBounds(it.boundsInRoot()) }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Adicionar atividade")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, null, tint = colors.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${activities.size} atividades cadastradas", color = colors.onSurface)
                        Text("Toque em uma atividade para editar seus detalhes.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }
        if (activities.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = colors.primary, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Sua rotina começa aqui", color = colors.onSurface, fontSize = 18.sp)
                        Text("Crie atividades como estudar, treinar, ler ou descansar.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = {
                            feedback.play(TempoSoundCue.CLICK, feedbackView)
                            editing = null
                            tutorialEditor = tutorialActive
                            if (tutorialActive) onCreateHabitOpened()
                            showEditor = true
                        }) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Adicionar primeira atividade")
                        }
                    }
                }
            }
        } else {
            items(activities, key = { it.id }) { activity ->
                ActivityCard(
                    activity = activity,
                    onEdit = {
                        feedback.play(TempoSoundCue.CLICK, feedbackView)
                        editing = activity
                        tutorialEditor = false
                        showEditor = true
                    },
                    onDelete = { feedback.play(TempoSoundCue.BACK, feedbackView); pendingDelete = activity }
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    if (showEditor) {
        ActivityEditorDialog(
            activity = editing,
            dao = dao,
            showTutorialHint = tutorialEditor,
            onDismiss = {
                showEditor = false
                if (tutorialEditor) onTutorialCreateDismissed()
                tutorialEditor = false
            },
            onSave = { title, category, start, end, days, fixed, useFocus, sections, work, rest ->
                val savedFromTutorial = tutorialEditor
                scope.launch {
                    val duration = if (useFocus) sections * work + (sections - 1) * rest else 0
                    val actualEnd = if (useFocus) start + duration else end
                    val entity = ActivityEntity(
                        id = editing?.id ?: 0,
                        title = title.trim(),
                        category = category.trim().ifBlank { "Geral" },
                        startMinuteOfDay = start,
                        endMinuteOfDay = actualEnd,
                        durationMinutes = duration,
                        daysOfWeek = days.sorted().joinToString(","),
                        isFixed = fixed,
                        useFocusSessions = useFocus
                    )
                    val id = dao.saveActivity(entity)
                    dao.deleteSegments(id)
                    if (useFocus) {
                        val segments = mutableListOf<FocusSegmentEntity>()
                        var order = 0
                        repeat(sections) { index ->
                            segments += FocusSegmentEntity(
                                activityId = id, orderIndex = order++, kind = "FOCUS",
                                durationMinutes = work
                            )
                            if (index < sections - 1 && rest > 0) {
                                segments += FocusSegmentEntity(
                                    activityId = id, orderIndex = order++, kind = "BREAK",
                                    durationMinutes = rest
                                )
                            }
                        }
                        dao.saveSegments(segments)
                    }
                    if (savedFromTutorial) onActivitySaved()
                }
                showEditor = false
                tutorialEditor = false
            }
        )
    }

    pendingDelete?.let { activity ->
        AlertDialog(
            containerColor = Color(0xFF17271D), shape = RoundedCornerShape(26.dp),
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir atividade?") },
            text = { Text("${activity.title} será removida da sua rotina.") },
            confirmButton = {
                TextButton(onClick = {
                    feedback.play(TempoSoundCue.BACK, feedbackView)
                    scope.launch {
                        dao.deleteSegments(activity.id)
                        dao.deleteActivity(activity)
                    }
                    pendingDelete = null
                }) { Text("Excluir", color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); pendingDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ActivityCard(
    activity: ActivityEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(activity.title, color = colors.onSurface, fontSize = 17.sp)
                    Text(activity.category, color = colors.primary, fontSize = 12.sp)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Editar", tint = colors.onSurfaceVariant) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Excluir", tint = colors.onSurfaceVariant) }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("${formatTime(activity.startMinuteOfDay)} – ${formatTime(activity.endMinuteOfDay)}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.width(12.dp))
                if (activity.useFocusSessions) {
                    Surface(color = colors.surfaceVariant, shape = CircleShape) {
                        Text("${activity.durationMinutes} min de foco", color = colors.onSurface, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 11.sp)
                    }
                }
                if (activity.isFixed) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = colors.surfaceVariant, shape = CircleShape) {
                        Text("Fixa", color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                weekDays.filter { activity.daysOfWeek.split(",").contains(it.first.toString()) }.joinToString("  ") { it.second },
                color = colors.onSurfaceVariant, fontSize = 11.sp
            )
            if (activity.useFocusSessions) {
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = colors.primary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Sessões de foco configuradas", color = colors.primary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ActivityEditorDialog(
    activity: ActivityEntity?,
    dao: TempoDao,
    showTutorialHint: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Set<Int>, Boolean, Boolean, Int, Int, Int) -> Unit
 ) {
    val (feedback, feedbackView) = rememberTempoFeedback()
    var title by remember(activity?.id) { mutableStateOf(activity?.title.orEmpty()) }
    var category by remember(activity?.id) { mutableStateOf(activity?.category ?: "Estudos") }
    var startText by remember(activity?.id) { mutableStateOf(activity?.let { formatTime(it.startMinuteOfDay) } ?: "08:00") }
    var endText by remember(activity?.id) { mutableStateOf(activity?.let { formatTime(it.endMinuteOfDay) } ?: "08:45") }
    val selectedDays = remember(activity?.id) {
        mutableStateListOf<Int>().apply {
            addAll(activity?.daysOfWeek?.split(",")?.mapNotNull { it.toIntOrNull() } ?: listOf(1,2,3,4,5))
        }
    }
    var fixed by remember(activity?.id) { mutableStateOf(activity?.isFixed ?: false) }
    var useFocus by remember(activity?.id) { mutableStateOf(activity?.useFocusSessions ?: false) }
    var sectionsText by remember(activity?.id) { mutableStateOf("2") }
    var workText by remember(activity?.id) { mutableStateOf("20") }
    var restText by remember(activity?.id) { mutableStateOf("5") }
    LaunchedEffect(activity?.id) {
        if (activity != null && activity.useFocusSessions) {
            val segments = dao.getSegments(activity.id)
            val focusSegments = segments.filter { it.kind == "FOCUS" }
            val breaks = segments.filter { it.kind == "BREAK" }
            if (focusSegments.isNotEmpty()) {
                sectionsText = focusSegments.size.toString()
                workText = focusSegments.first().durationMinutes.toString()
                restText = (breaks.firstOrNull()?.durationMinutes ?: 0).toString()
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    val start = parseTime(startText)
    val end = parseTime(endText)
    val sections = sectionsText.toIntOrNull()?.coerceIn(1, 12) ?: 2
    val work = workText.toIntOrNull()?.coerceIn(1, 180) ?: 20
    val rest = restText.toIntOrNull()?.coerceIn(0, 60) ?: 5
    val total = if (useFocus) sections * work + (sections - 1) * rest else if (start != null && end != null) end - start else 0
    val computedEnd = if (start != null) start + total else null
    val valid = title.isNotBlank() && category.isNotBlank() && start != null &&
        (useFocus || (end != null && end > start)) && selectedDays.isNotEmpty() &&
        (!useFocus || (sectionsText.toIntOrNull()?.let { it in 1..12 } == true && workText.toIntOrNull()?.let { it in 1..180 } == true && restText.toIntOrNull()?.let { it in 0..60 } == true)) &&
        computedEnd != null && computedEnd < 1440

    AlertDialog(
        containerColor = Color(0xFF17271D),
        shape = RoundedCornerShape(26.dp),
        onDismissRequest = onDismiss,
        title = { Text(if (activity == null) "Nova atividade" else "Editar atividade") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.foundation.rememberScrollState().let { scroll ->
                    Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (showTutorialHint) {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF294630)), shape = RoundedCornerShape(15.dp)) {
                                Text(
                                    "Um hábito é uma atividade que você quer repetir com constância. Dê um nome claro, escolha quando acontece e, se quiser, transforme o tempo em sessões de foco com pausas.",
                                    modifier = Modifier.padding(12.dp),
                                    color = TempoVisual.text,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        OutlinedTextField(title, { title = it }, label = { Text("Nome da atividade") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(category, { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Dias da semana", style = MaterialTheme.typography.labelMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            weekDays.chunked(4).forEach { dayRow ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    dayRow.forEach { (day, label) ->
                                        val chosen = selectedDays.contains(day)
                                        FilterChip(
                                            selected = chosen,
                                            onClick = {
                                                feedback.play(TempoSoundCue.CLICK, feedbackView)
                                                if (chosen) selectedDays.remove(day) else selectedDays.add(day)
                                            },
                                            label = { Text(label, fontSize = 10.sp) }
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(startText, { startText = it }, label = { Text("Início (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                            if (!useFocus) {
                                OutlinedTextField(endText, { endText = it }, label = { Text("Término") }, singleLine = true, modifier = Modifier.weight(1f))
                            } else {
                                OutlinedTextField(
                                    computedEnd?.let { formatTime(it) } ?: "--:--",
                                    {},
                                    readOnly = true,
                                    label = { Text("Término calculado") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Horário fixo", style = MaterialTheme.typography.bodyMedium)
                                Text("Não será deslocado ao reorganizar atrasos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(fixed, { fixed = it; feedback.play(TempoSoundCue.CLICK, feedbackView) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Usar sessões de foco", style = MaterialTheme.typography.bodyMedium)
                                Text("Configure blocos de concentração e pausas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(useFocus, { useFocus = it; feedback.play(TempoSoundCue.CLICK, feedbackView) })
                        }
                        if (useFocus) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(sectionsText, { sectionsText = it.filter(Char::isDigit).take(2) }, label = { Text("Sessões") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(workText, { workText = it.filter(Char::isDigit).take(3) }, label = { Text("Foco (min)") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(restText, { restText = it.filter(Char::isDigit).take(2) }, label = { Text("Pausa") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            Text("Duração total: $total min • término às ${computedEnd?.let { formatTime(it) } ?: "--:--"}", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            Text("Exemplo: 2 sessões de 20 min + 5 min de pausa = 45 min.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    if (valid && start != null) {
                        feedback.play(TempoSoundCue.SUCCESS, feedbackView)
                        onSave(title, category, start, computedEnd!!, selectedDays.toSet(), fixed, useFocus, sections, work, rest)
                    } else {
                        feedback.play(TempoSoundCue.CLICK, feedbackView)
                        error = "Confira o nome, os horários e selecione pelo menos um dia."
                    }
                }
            ) { Text("Salvar atividade") }
        },
        dismissButton = { TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); onDismiss() }) { Text("Cancelar") } }
    )
}

private fun parseTime(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun formatTime(minutes: Int): String {
    val safe = minutes.coerceIn(0, 1439)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
