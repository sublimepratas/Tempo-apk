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

    @Query("SELECT SUM(amountMl) FROM water_entries WHERE timestampEpochMillis >= :start AND timestampEpochMillis < :end")
    fun observeWaterTotal(start: Long, end: Long): Flow<Int?>
}
