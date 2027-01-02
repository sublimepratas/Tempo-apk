package com.tempo.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TempoDao {
    @Query("SELECT * FROM activities ORDER BY startMinuteOfDay")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY dateEpochDay, timeMinutes")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Insert
    suspend fun addCalendarEvent(event: CalendarEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreCalendarEvents(items: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_events")
    suspend fun clearAllCalendarEvents()

    @Delete
    suspend fun deleteCalendarEvent(event: CalendarEventEntity)

    @Query("SELECT * FROM calendar_events ORDER BY dateEpochDay, timeMinutes")
    suspend fun getAllCalendarEvents(): List<CalendarEventEntity>

    @Query("SELECT * FROM activities ORDER BY startMinuteOfDay")
    suspend fun getAllActivities(): List<ActivityEntity>

    @Query("SELECT * FROM focus_segments ORDER BY activityId, orderIndex")
    suspend fun getAllFocusSegments(): List<FocusSegmentEntity>

    @Query("SELECT * FROM water_entries ORDER BY timestampEpochMillis")
    suspend fun getAllWaterEntries(): List<WaterEntryEntity>

    @Query("SELECT * FROM daily_checkins ORDER BY dateKey")
    suspend fun getAllDailyCheckIns(): List<DailyCheckInEntity>

    @Query("SELECT * FROM active_run WHERE id = 1")
    suspend fun getActiveRunForBackup(): ActiveRunEntity?

    @Query("DELETE FROM activities")
    suspend fun clearActivities()

    @Query("DELETE FROM focus_segments")
    suspend fun clearAllFocusSegments()

    @Query("DELETE FROM water_entries")
    suspend fun clearAllWaterEntries()

    @Query("DELETE FROM daily_checkins")
    suspend fun clearAllDailyCheckIns()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActivity(activity: ActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreActivities(items: List<ActivityEntity>)

    @Delete
    suspend fun deleteActivity(activity: ActivityEntity)

    @Query("SELECT * FROM focus_segments WHERE activityId = :activityId ORDER BY orderIndex")
    suspend fun getSegments(activityId: Long): List<FocusSegmentEntity>

    @Query("DELETE FROM focus_segments WHERE activityId = :activityId")
    suspend fun deleteSegments(activityId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSegments(segments: List<FocusSegmentEntity>)

    @Insert
    suspend fun addWaterEntry(entry: WaterEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreWaterEntries(items: List<WaterEntryEntity>)

    @Query("SELECT * FROM daily_checkins WHERE dateKey = :dateKey")
    fun observeDailyCheckIns(dateKey: String): Flow<List<DailyCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDailyCheckIn(checkIn: DailyCheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreDailyCheckIns(items: List<DailyCheckInEntity>)

    @Query("DELETE FROM daily_checkins WHERE id = :checkInId")
    suspend fun deleteDailyCheckIn(checkInId: String)

    @Query("SELECT * FROM active_run WHERE id = 1")
    fun observeActiveRun(): Flow<ActiveRunEntity?>

    @Query("SELECT * FROM active_run WHERE id = 1")
    suspend fun getActiveRun(): ActiveRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveRun(run: ActiveRunEntity)

    @Query("DELETE FROM active_run WHERE id = 1")
    suspend fun clearActiveRun()

    @Query("SELECT SUM(amountMl) FROM water_entries WHERE timestampEpochMillis >= :start AND timestampEpochMillis < :end")
    fun observeWaterTotal(start: Long, end: Long): Flow<Int?>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_entries WHERE timestampEpochMillis >= :start AND timestampEpochMillis < :end")
    suspend fun getWaterTotal(start: Long, end: Long): Int
}
