package com.tempo.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TempoDao {
    @Query("SELECT * FROM activities ORDER BY startMinuteOfDay")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActivity(activity: ActivityEntity): Long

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

    @Query("SELECT * FROM daily_checkins WHERE dateKey = :dateKey")
    fun observeDailyCheckIns(dateKey: String): Flow<List<DailyCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDailyCheckIn(checkIn: DailyCheckInEntity)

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
