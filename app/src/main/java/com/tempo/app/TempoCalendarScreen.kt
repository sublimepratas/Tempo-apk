package com.tempo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.tempo.app.data.CalendarEventEntity
import com.tempo.app.data.TempoDao
import com.tempo.app.ui.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TempoCalendarScreen(dao: TempoDao) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val events by dao.observeCalendarEvents().collectAsState(initial = emptyList())
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAdd by remember { mutableStateOf(false) }
    val selectedEvents = events.filter { it.dateEpochDay == selectedDate.toEpochDay() }.sortedBy { it.timeMinutes }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TempoEyebrow("PLANEJAMENTO")
            Text("Calendário", color = TempoVisual.text, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("Guarde compromissos e coisas que não quer esquecer.", color = TempoVisual.muted, fontSize = 12.sp)
        }
        item {
            TempoGlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Rounded.ChevronLeft, null, tint = TempoVisual.text) }
                    Text(month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR"))).replaceFirstChar { it.uppercase() }, color = TempoVisual.text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Rounded.ChevronRight, null, tint = TempoVisual.text) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("S", "T", "Q", "Q", "S", "S", "D").forEach { Text(it, color = TempoVisual.muted, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                }
                val firstOffset = month.atDay(1).dayOfWeek.value - 1
                val days = month.lengthOfMonth()
                val cells = List(firstOffset) { 0 } + (1..days).toList()
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        week.forEach { day ->
                            if (day == 0) Spacer(Modifier.weight(1f).size(40.dp))
                            else {
                                val date = month.atDay(day)
                                val hasEvent = events.any { it.dateEpochDay == date.toEpochDay() }
                                val selected = selectedDate == date
                                Box(Modifier.weight(1f).padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
                                    Column(
                                        Modifier.size(39.dp).clip(CircleShape)
                                            .background(if (selected) TempoVisual.accent else Color.Transparent)
                                            .clickable { selectedDate = date },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(day.toString(), color = if (selected) Color(0xFF102014) else TempoVisual.text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
                                        if (hasEvent) Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) Color(0xFF102014) else TempoVisual.accent))
                                    }
                                }
                            }
                        }
                        repeat(7-week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { selectedDate = LocalDate.now(); month = YearMonth.now() }) { Text("Hoje", color = TempoVisual.accent) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TempoEyebrow(selectedDate.format(DateTimeFormatter.ofPattern("EEEE", Locale("pt", "BR"))).uppercase())
                    Text(selectedDate.format(DateTimeFormatter.ofPattern("dd 'de' MMMM", Locale("pt", "BR"))).replaceFirstChar { it.uppercase() }, color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { showAdd = true }) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(5.dp)); Text("Adicionar") }
            }
        }
        if (selectedEvents.isEmpty()) {
            item {
                TempoGlassCard(Modifier.fillMaxWidth()) {
                    Text("Dia livre por enquanto", color = TempoVisual.text, fontWeight = FontWeight.Bold)
                    Text("Adicione uma tarefa, compromisso ou algo importante para essa data.", color = TempoVisual.muted, fontSize = 12.sp)
                }
            }
        } else {
            items(selectedEvents.size) { index ->
                val event = selectedEvents[index]
                TempoGlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("%02d:%02d".format(event.timeMinutes/60,event.timeMinutes%60), color = TempoVisual.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(event.title, color = TempoVisual.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            if (event.notes.isNotBlank()) Text(event.notes, color = TempoVisual.muted, fontSize = 11.sp)
                            Text(if (event.notify) "Lembretes ativados" else "Sem notificações", color = TempoVisual.muted, fontSize = 10.sp)
                        }
                        IconButton(onClick = {
                            scope.launch { dao.deleteCalendarEvent(event) }
                            TempoNotifications.cancelCalendarEvent(context, event.id)
                        }) { Icon(Icons.Rounded.DeleteOutline, null, tint = TempoVisual.muted) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var hour by remember { mutableStateOf("09") }
        var minute by remember { mutableStateOf("00") }
        var notify by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = Color(0xFF17271D),
            shape = RoundedCornerShape(26.dp),
            title = { Text("Novo compromisso", color = TempoVisual.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = TempoVisual.accent, fontSize = 12.sp)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("O que você precisa fazer?") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Detalhes (opcional)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = hour, onValueChange = { hour = it.filter(Char::isDigit).take(2) }, label = { Text("Hora") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = minute, onValueChange = { minute = it.filter(Char::isDigit).take(2) }, label = { Text("Minuto") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lembretes automáticos", color = TempoVisual.text, fontSize = 13.sp)
                            Text("3 vezes no dia anterior e de manhã no dia.", color = TempoVisual.muted, fontSize = 10.sp)
                        }
                        Switch(checked = notify, onCheckedChange = { notify = it })
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank() && (hour.toIntOrNull() ?: 99) in 0..23 && (minute.toIntOrNull() ?: 99) in 0..59 && !selectedDate.isBefore(LocalDate.now()), onClick = {
                    scope.launch {
                        val event = CalendarEventEntity(
                            title = title.trim(), notes = notes.trim(), dateEpochDay = selectedDate.toEpochDay(),
                            timeMinutes = (hour.toInt() * 60 + minute.toInt()), notify = notify
                        )
                        val id = dao.addCalendarEvent(event)
                        if (notify) TempoNotifications.scheduleCalendarEvent(context, event.copy(id = id))
                    }
                    showAdd = false
                }) { Text("Salvar", color = TempoVisual.accent) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar", color = TempoVisual.muted) } }
        )
    }
}
