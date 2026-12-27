package com.tempo.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ActivityEntity::class, FocusSegmentEntity::class, WaterEntryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class TempoDatabase : RoomDatabase() {
    abstract fun tempoDao(): TempoDao
}
