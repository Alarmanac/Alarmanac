package io.github.alarmanac.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Version history (schemas in `app/schemas`, migrations tested in `MigrationTest`):
 * 1. First release (0.1.0).
 * 2. `alarms.ringtoneUri` and `alarms.volumeRampSeconds`.
 * 3. `alarms.skippedUntil`.
 * 4. `alarms.vibrate` (default on).
 * 5. `alarms.color` (null: no color).
 */
@Database(
    entities = [AlarmEntity::class],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun alarmDao(): AlarmDao

    companion object {
        private const val NAME = "alarmanac.db"

        /** Call once per process (see [io.github.alarmanac.app.AlarmanacApplication]). */
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build()
    }
}
