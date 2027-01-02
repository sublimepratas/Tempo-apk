package com.tempo.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.tempo.app.data.*
import java.io.InputStream
import java.io.OutputStream

object TempoLocalBackup {
    private const val FORMAT = "tempo-local-backup"
    private const val VERSION = 1

    suspend fun write(context: Context, dao: TempoDao, output: OutputStream) {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", System.currentTimeMillis())

        root.put("activities", JSONArray().apply {
            dao.getAllActivities().forEach { a ->
                put(JSONObject()
                    .put("id", a.id).put("title", a.title).put("category", a.category)
                    .put("start", a.startMinuteOfDay).put("end", a.endMinuteOfDay)
                    .put("duration", a.durationMinutes).put("days", a.daysOfWeek)
                    .put("fixed", a.isFixed).put("focus", a.useFocusSessions)
                    .put("created", a.createdAtEpochMillis))
            }
        })
        root.put("segments", JSONArray().apply {
            dao.getAllFocusSegments().forEach { s ->
                put(JSONObject().put("id", s.id).put("activityId", s.activityId)
                    .put("order", s.orderIndex).put("kind", s.kind).put("duration", s.durationMinutes))
            }
        })
        root.put("waterEntries", JSONArray().apply {
            dao.getAllWaterEntries().forEach { w ->
                put(JSONObject().put("id", w.id).put("amount", w.amountMl).put("timestamp", w.timestampEpochMillis))
            }
        })
        root.put("calendarEvents", JSONArray().apply {
            dao.getAllCalendarEvents().forEach { e ->
                put(JSONObject().put("id", e.id).put("title", e.title).put("notes", e.notes)
                    .put("date", e.dateEpochDay).put("time", e.timeMinutes).put("notify", e.notify)
                    .put("created", e.createdAtEpochMillis))
            }
        })
        root.put("checkIns", JSONArray().apply {
            dao.getAllDailyCheckIns().forEach { d ->
                put(JSONObject().put("id", d.id).put("activityId", d.activityId)
                    .put("date", d.dateKey).put("completed", d.completed).put("completedAt", d.completedAtEpochMillis))
            }
        })
        dao.getActiveRunForBackup()?.let { a ->
            root.put("activeRun", JSONObject().put("id", a.id).put("activityId", a.activityId)
                .put("started", a.startedAtEpochMillis).put("elapsed", a.elapsedBeforePauseMillis)
                .put("running", a.isRunning).put("status", a.status).put("segment", a.currentSegmentIndex))
        }
        root.put("preferences", JSONObject().apply {
            put("tempo_preferences", preferencesToJson(context.getSharedPreferences("tempo_preferences", Context.MODE_PRIVATE)))
            put("tempo_water", preferencesToJson(context.getSharedPreferences("tempo_water", Context.MODE_PRIVATE)))
        })
        output.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString(2)) }
    }

    suspend fun restore(context: Context, dao: TempoDao, input: InputStream) {
        val json = JSONObject(input.bufferedReader(Charsets.UTF_8).use { it.readText() })
        require(json.optString("format") == FORMAT) { "Este arquivo não é um backup do Tempo." }
        require(json.optInt("version", -1) == VERSION) { "A versão deste backup não é compatível." }

        val activities = json.getJSONArray("activities").toObjects { o ->
            ActivityEntity(
                id = o.getLong("id"), title = o.getString("title"), category = o.getString("category"),
                startMinuteOfDay = o.getInt("start"), endMinuteOfDay = o.getInt("end"),
                durationMinutes = o.getInt("duration"), daysOfWeek = o.getString("days"),
                isFixed = o.optBoolean("fixed"), useFocusSessions = o.optBoolean("focus"),
                createdAtEpochMillis = o.optLong("created", System.currentTimeMillis())
            )
        }
        val segments = json.getJSONArray("segments").toObjects { o ->
            FocusSegmentEntity(o.getLong("id"), o.getLong("activityId"), o.getInt("order"), o.getString("kind"), o.getInt("duration"))
        }
        val waters = json.getJSONArray("waterEntries").toObjects { o ->
            WaterEntryEntity(o.getLong("id"), o.getInt("amount"), o.getLong("timestamp"))
        }
        val calendarEvents = json.optJSONArray("calendarEvents")?.toObjects { o ->
            CalendarEventEntity(o.getLong("id"), o.getString("title"), o.optString("notes"),
                o.getLong("date"), o.getInt("time"), o.optBoolean("notify", true),
                o.optLong("created", System.currentTimeMillis()))
        } ?: emptyList()
        val checkIns = json.getJSONArray("checkIns").toObjects { o ->
            DailyCheckInEntity(o.getString("id"), o.getLong("activityId"), o.getString("date"),
                o.optBoolean("completed", true), o.optLong("completedAt", System.currentTimeMillis()))
        }

        require(activities.map { it.id }.distinct().size == activities.size) { "Backup contém atividades duplicadas." }
        dao.clearActiveRun()
        dao.clearAllCalendarEvents()
        dao.clearAllDailyCheckIns()
        dao.clearAllWaterEntries()
        dao.clearAllFocusSegments()
        dao.clearActivities()
        dao.restoreActivities(activities)
        if (segments.isNotEmpty()) dao.saveSegments(segments)
        if (waters.isNotEmpty()) dao.restoreWaterEntries(waters)
        if (checkIns.isNotEmpty()) dao.restoreDailyCheckIns(checkIns)
        if (calendarEvents.isNotEmpty()) dao.restoreCalendarEvents(calendarEvents)
        calendarEvents.forEach { TempoNotifications.scheduleCalendarEvent(context, it) }
        if (json.has("activeRun")) {
            val o = json.getJSONObject("activeRun")
            if (activities.any { it.id == o.getLong("activityId") }) {
                dao.saveActiveRun(ActiveRunEntity(
                    id = o.getInt("id"), activityId = o.getLong("activityId"),
                    startedAtEpochMillis = o.getLong("started"), elapsedBeforePauseMillis = o.getLong("elapsed"),
                    isRunning = false, status = o.optString("status", "PAUSED"),
                    currentSegmentIndex = o.optInt("segment", 0)
                ))
            }
        }

        val prefs = json.optJSONObject("preferences") ?: JSONObject()
        restorePreferences(context.getSharedPreferences("tempo_preferences", Context.MODE_PRIVATE), prefs.optJSONObject("tempo_preferences"))
        restorePreferences(context.getSharedPreferences("tempo_water", Context.MODE_PRIVATE), prefs.optJSONObject("tempo_water"))
    }

    private fun preferencesToJson(prefs: android.content.SharedPreferences): JSONObject =
        JSONObject().apply {
            prefs.all.forEach { (key, value) ->
                val item = JSONObject()
                when (value) {
                    is Boolean -> item.put("type", "boolean").put("value", value)
                    is Int -> item.put("type", "int").put("value", value)
                    is Long -> item.put("type", "long").put("value", value)
                    is Float -> item.put("type", "float").put("value", value.toDouble())
                    is String -> item.put("type", "string").put("value", value)
                    is Set<*> -> item.put("type", "strings").put("value", JSONArray(value.filterIsInstance<String>()))
                    else -> return@forEach
                }
                put(key, item)
            }
        }

    private fun restorePreferences(prefs: android.content.SharedPreferences, json: JSONObject?) {
        if (json == null) return
        val editor = prefs.edit().clear()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = json.getJSONObject(key)
            when (item.getString("type")) {
                "boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                "int" -> editor.putInt(key, item.getInt("value"))
                "long" -> editor.putLong(key, item.getLong("value"))
                "float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                "string" -> editor.putString(key, item.getString("value"))
                "strings" -> {
                    val values = item.getJSONArray("value")
                    editor.putStringSet(key, (0 until values.length()).map { values.getString(it) }.toSet())
                }
            }
        }
        editor.apply()
    }

    private fun <T> JSONArray.toObjects(parse: (JSONObject) -> T): List<T> =
        (0 until length()).map { parse(getJSONObject(it)) }
}
