package com.tempo.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ActivityEntity::class,
        FocusSegmentEntity::class,
        WaterEntryEntity::class,
        ActiveRunEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class TempoDatabase : RoomDatabase() {
    abstract fun tempoDao(): TempoDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS active_run (
                        id INTEGER NOT NULL PRIMARY KEY,
                        activityId INTEGER NOT NULL,
                        startedAtEpochMillis INTEGER NOT NULL,
                        elapsedBeforePauseMillis INTEGER NOT NULL,
                        isRunning INTEGER NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE active_run ADD COLUMN currentSegmentIndex INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
}
