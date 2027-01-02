package com.tempo.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.tempo.app.data.TempoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Calendar
import java.util.concurrent.TimeUnit

object TempoNotifications {
    const val TASK_CHANNEL = "tempo_tasks_v2"
    const val WATER_CHANNEL = "tempo_water_reminders_v2"
    const val BEDTIME_CHANNEL = "tempo_bedtime_v2"
    const val CALENDAR_CHANNEL = "tempo_calendar_v1"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(TASK_CHANNEL, "Lembretes da rotina", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisos antes das atividades cadastradas"
            })
            manager.createNotificationChannel(NotificationChannel(WATER_CHANNEL, "Lembretes de hidratação", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Lembretes gentis para fazer uma pausa e beber água"
            })
            manager.createNotificationChannel(NotificationChannel(CALENDAR_CHANNEL, "Calendário e compromissos", NotificationManager.IMPORTANCE_HIGH).apply { description = "Lembretes dos eventos que você adicionou ao calendário" })
            manager.createNotificationChannel(NotificationChannel(BEDTIME_CHANNEL, "Desacelerar e descansar", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Mensagens noturnas personalizadas pelo seu objetivo"
            })
        }
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, channel: String, id: Int, title: String, message: String) {
        if (!canNotify(context)) return
        createChannels(context)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_tempo_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(if (channel == BEDTIME_CHANNEL || channel == CALENDAR_CHANNEL || channel == TASK_CHANNEL || channel == WATER_CHANNEL) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (channel == BEDTIME_CHANNEL || channel == CALENDAR_CHANNEL || channel == TASK_CHANNEL || channel == WATER_CHANNEL) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_EVENT)
            .setColor(0xFFC3FF8B.toInt())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun scheduleWater(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context)
        val name = "tempo_water_periodic"
        if (!enabled) {
            manager.cancelUniqueWork(name)
            return
        }
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(2, TimeUnit.HOURS)
            .setInitialDelay(2, TimeUnit.HOURS)
            .build()
        manager.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun scheduleBedtime(context: Context, enabled: Boolean, weekdayHour: Int = 22, weekendHour: Int = 23, routineDays: Set<Int> = setOf(1, 2, 3, 4, 5)) {
        val manager = WorkManager.getInstance(context)
        val name = "tempo_bedtime_reminder"
        manager.cancelUniqueWork(name)
        if (!enabled) return
        val now = LocalDateTime.now()
        var targetDate = now.toLocalDate()
        fun hourFor(date: LocalDate): Int = if (date.dayOfWeek.value in routineDays) weekdayHour.coerceIn(0, 23) else weekendHour.coerceIn(0, 23)
        var target = targetDate.atTime(hourFor(targetDate), 0)
        if (!target.isAfter(now)) {
            targetDate = targetDate.plusDays(1)
            target = targetDate.atTime(hourFor(targetDate), 0)
        }
        val request = OneTimeWorkRequestBuilder<BedtimeReminderWorker>()
            .setInitialDelay(Duration.between(now, target).toMillis().coerceAtLeast(1_000), TimeUnit.MILLISECONDS)
            .build()
        manager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun showCustomReminder(context: Context, title: String, message: String, notificationId: Int, channel: String) {
        if (TempoOverlayWindow.hasPermission(context)) {
            val shown = runCatching { TempoOverlayWindow.showBedtime(context, title, message) }.isSuccess
            if (shown) return
        }
        if (canNotify(context)) show(context, channel, notificationId, title, message)
    }

    fun scheduleCalendarEvent(context: Context, event: com.tempo.app.data.CalendarEventEntity) {
        val manager = WorkManager.getInstance(context)
        val tag = "tempo_calendar_event_${event.id}"
        manager.cancelAllWorkByTag(tag)
        if (!event.notify) return
        val date = LocalDate.ofEpochDay(event.dateEpochDay)
        val times = listOf(
            Triple(date.minusDays(1), 8, "Amanhã"),
            Triple(date.minusDays(1), 14, "Lembrete para amanhã"),
            Triple(date.minusDays(1), 20, "Não esqueça: amanhã"),
            Triple(date, 8, "É hoje")
        )
        times.forEachIndexed { index, item ->
            val target = item.first.atTime(item.second, 0)
            val delay = Duration.between(LocalDateTime.now(), target).toMillis()
            if (delay > 0) {
                val request = OneTimeWorkRequestBuilder<CalendarEventReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf(
                        CalendarEventReminderWorker.KEY_ID to event.id,
                        CalendarEventReminderWorker.KEY_TITLE to event.title,
                        CalendarEventReminderWorker.KEY_NOTES to event.notes,
                        CalendarEventReminderWorker.KEY_STAGE to item.third,
                        CalendarEventReminderWorker.KEY_INDEX to index
                    ))
                    .addTag(tag)
                    .build()
                manager.enqueue(request)
            }
        }
    }

    fun cancelCalendarEvent(context: Context, eventId: Long) {
        WorkManager.getInstance(context).cancelAllWorkByTag("tempo_calendar_event_$eventId")
    }

    fun scheduleTasks(context: Context, activities: List<com.tempo.app.data.ActivityEntity>) {
        val manager = WorkManager.getInstance(context)
        manager.cancelAllWorkByTag("tempo_task_reminder")
        val now = LocalDateTime.now()
        activities.forEach { activity ->
            val days = activity.daysOfWeek.split(",").mapNotNull { it.toIntOrNull() }.toSet()
            if (days.isEmpty()) return@forEach
            var next = now.toLocalDate().atTime(LocalTime.MIDNIGHT)
            var found = false
            for (offset in 0..7) {
                val candidateDate = now.toLocalDate().plusDays(offset.toLong())
                val candidate = candidateDate.atTime(activity.startMinuteOfDay / 60, activity.startMinuteOfDay % 60)
                if (candidateDate.dayOfWeek.value in days && candidate.isAfter(now.plusMinutes(1))) {
                    next = candidate
                    found = true
                    break
                }
            }
            if (!found) return@forEach
            val delay = Duration.between(now, next).toMillis().coerceAtLeast(1_000)
            val request = PeriodicWorkRequestBuilder<TaskReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(
                    TaskReminderWorker.KEY_ID to activity.id,
                    TaskReminderWorker.KEY_TITLE to activity.title,
                    TaskReminderWorker.KEY_CATEGORY to activity.category,
                    TaskReminderWorker.KEY_DAYS to activity.daysOfWeek,
                    TaskReminderWorker.KEY_START to activity.startMinuteOfDay
                ))
                .addTag("tempo_task_reminder")
                .build()
            manager.enqueueUniquePeriodicWork("tempo_task_" + activity.id, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}

class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = applicationContext.getSharedPreferences("tempo_water", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("reminders", true) || !TempoNotifications.canNotify(applicationContext)) return@withContext Result.success()
        val goal = prefs.getInt("goal_ml", 2000).coerceAtLeast(250)
        val glass = prefs.getInt("glass_ml", 250).coerceAtLeast(100)
        val reason = prefs.getString("reason", "Criar um hábito saudável") ?: "Criar um hábito saudável"
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val database = androidx.room.Room.databaseBuilder(applicationContext, TempoDatabase::class.java, "tempo_database")
            .addMigrations(TempoDatabase.MIGRATION_1_2, TempoDatabase.MIGRATION_2_3, TempoDatabase.MIGRATION_3_4, TempoDatabase.MIGRATION_4_5)
            .build()
        try {
            val consumed = database.tempoDao().getWaterTotal(start, end)
            val percent = (consumed * 100 / goal).coerceIn(0, 100)
            val remaining = (goal - consumed).coerceAtLeast(0)
            val glasses = (remaining + glass - 1) / glass
            if (remaining == 0) {
                TempoNotifications.show(applicationContext, TempoNotifications.WATER_CHANNEL, 7101, "Meta de hidratação concluída", "Você já alcançou sua meta de hoje. Parabéns pela constância!")
            } else {
                val message = when (reason) {
                    "Pele mais saudável" -> "Um momento de autocuidado: você já completou ${percent}% da sua meta. Faltam ${glasses} copos."
                    "Melhorar meu desempenho nos treinos" -> "Hidratação também faz parte da rotina de treino. Faltam ${glasses} copos para sua meta."
                    "Cuidar da saúde" -> "Você já chegou a ${percent}% da sua meta. Faça uma pausa e cuide de você."
                    "Mais disposição" -> "Respire, faça uma pausa e beba água. Faltam ${glasses} copos para sua meta."
                    else -> "Um copo de cada vez: faltam ${glasses} copos para completar sua meta de hoje."
                }
                TempoNotifications.show(applicationContext, TempoNotifications.WATER_CHANNEL, 7101, "Hora de se hidratar 💧", message)
            }
        } finally {
            database.close()
        }
        Result.success()
    }
}

class BedtimeReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val preferences = applicationContext.getSharedPreferences("tempo_preferences", Context.MODE_PRIVATE)
        val enabled = preferences.getBoolean("bedtime_reminder", true)
        val today = LocalDate.now()
        val routineDays = preferences.getString("bedtime_routine_days", "1,2,3,4,5").orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
        val hour = if (today.dayOfWeek.value in routineDays) preferences.getInt("bedtime_weekday_hour", preferences.getInt("bedtime_hour", 22)).coerceIn(0, 23) else preferences.getInt("bedtime_weekend_hour", 23).coerceIn(0, 23)
        if (enabled) {
            val defaultGoal = "Ter mais saúde e disposição"
            val goal = preferences.getString("user_goal", defaultGoal) ?: defaultGoal
            val title = "Hora de encerrar o dia"
            val message = when (goal) {
                "Estudar melhor e aprender mais" ->
                    "Um sono regular favorece a atenção e a consolidação da memória. Amanhã você continua avançando nos estudos."
                "Ter mais saúde e disposição" ->
                    "Seu corpo também precisa de recuperação. Encerre o dia com calma e preserve um horário de descanso."
                "Treinar e manter constância" ->
                    "A recuperação faz parte da evolução. Prepare-se para descansar e voltar aos treinos no seu ritmo amanhã."
                "Organizar meu trabalho e minhas tarefas" ->
                    "Feche o dia sem tentar resolver tudo agora. Um bom descanso ajuda você a começar amanhã com mais clareza."
                else ->
                    "Você não precisa resolver tudo hoje. Desacelere, cuide de si e reserve espaço para descansar."
            }

            TempoNotifications.showCustomReminder(applicationContext, "$title 🌙", message, 7201, TempoNotifications.BEDTIME_CHANNEL)
        }
        TempoNotifications.scheduleBedtime(applicationContext, enabled, preferences.getInt("bedtime_weekday_hour", preferences.getInt("bedtime_hour", 22)), preferences.getInt("bedtime_weekend_hour", 23), routineDays)
        return Result.success()
    }
}

class TaskReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!TempoNotifications.canNotify(applicationContext)) return Result.success()
        val id = inputData.getLong(KEY_ID, -1L)
        val title = inputData.getString(KEY_TITLE) ?: "Sua atividade"
        val category = inputData.getString(KEY_CATEGORY) ?: "Rotina"
        val days = inputData.getString(KEY_DAYS).orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val isoDay = if (today == Calendar.SUNDAY) 7 else today - 1
        if (isoDay in days) {
            val start = inputData.getInt(KEY_START, 0)
            val time = "%02d:%02d".format(start / 60, start % 60)
            val preferences = applicationContext.getSharedPreferences("tempo_preferences", Context.MODE_PRIVATE)
            val goal = preferences.getString("user_goal", "Ter mais saúde e disposição") ?: "Ter mais saúde e disposição"
            val nudge = when (goal) {
                "Estudar melhor e aprender mais" -> "Um bloco de cada vez ajuda você a avançar nos estudos."
                "Ter mais saúde e disposição" -> "Pequenas escolhas consistentes também contam para seu bem-estar."
                "Treinar e manter constância" -> "A constância é construída sessão por sessão."
                "Organizar meu trabalho e minhas tarefas" -> "Siga no seu ritmo e priorize o próximo passo."
                else -> "Faça o que for possível hoje e reserve espaço para descansar."
            }
            TempoNotifications.showCustomReminder(
                applicationContext,
                "Está na hora: $title",
                "Sua atividade de $category começa às $time. $nudge",
                (id % Int.MAX_VALUE).toInt(),
                TempoNotifications.TASK_CHANNEL
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_ID = "activity_id"
        const val KEY_TITLE = "activity_title"
        const val KEY_CATEGORY = "activity_category"
        const val KEY_DAYS = "activity_days"
        const val KEY_START = "activity_start"
    }
}


class CalendarEventReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!TempoNotifications.canNotify(applicationContext)) return Result.success()
        val id = inputData.getLong(KEY_ID, -1L)
        val title = inputData.getString(KEY_TITLE) ?: "Compromisso"
        val notes = inputData.getString(KEY_NOTES).orEmpty()
        val stage = inputData.getString(KEY_STAGE) ?: "Lembrete"
        val index = inputData.getInt(KEY_INDEX, 0)
        val message = when (index) {
            0 -> "Amanhã você tem: $title. Deixe o que precisa preparado hoje."
            1 -> "Passando para lembrar: amanhã está marcado $title."
            2 -> "Antes de encerrar o dia, não esqueça: amanhã você tem $title."
            else -> "Chegou o dia de $title. Confira seus planos e organize seu tempo."
        } + if (notes.isNotBlank()) " $notes" else ""
        TempoNotifications.showCustomReminder(
            applicationContext,
            "$stage · $title",
            message,
            (id.hashCode() * 10 + index).toInt(),
            TempoNotifications.CALENDAR_CHANNEL
        )
        return Result.success()
    }

    companion object {
        const val KEY_ID = "event_id"
        const val KEY_TITLE = "event_title"
        const val KEY_NOTES = "event_notes"
        const val KEY_STAGE = "event_stage"
        const val KEY_INDEX = "event_index"
    }
}
