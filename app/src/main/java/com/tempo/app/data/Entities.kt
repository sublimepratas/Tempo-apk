package com.tempo.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val durationMinutes: Int,
    val daysOfWeek: String,
    val isFixed: Boolean = false,
    val useFocusSessions: Boolean = false,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_segments")
data class FocusSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val orderIndex: Int,
    val kind: String,
    val durationMinutes: Int
)

@Entity(tableName = "water_entries")
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val timestampEpochMillis: Long = System.currentTimeMillis()
)


@Entity(tableName = "active_run")
data class ActiveRunEntity(
    @PrimaryKey val id: Int = 1,
    val activityId: Long,
    val startedAtEpochMillis: Long,
    val elapsedBeforePauseMillis: Long = 0,
    val isRunning: Boolean = true,
    val status: String = "RUNNING",
    val currentSegmentIndex: Int = 0
)


@Entity(tableName = "daily_checkins")
data class DailyCheckInEntity(
    @PrimaryKey val id: String,
    val activityId: Long,
    val dateKey: String,
    val completed: Boolean = true,
    val completedAtEpochMillis: Long = System.currentTimeMillis()
)


@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int = 9 * 60,
    val notify: Boolean = true,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
