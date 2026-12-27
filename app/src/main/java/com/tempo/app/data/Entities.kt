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
