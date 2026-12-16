package io.github.alarmanac.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens a database written by an older version of the app and checks that Room migrates
 * it, keeping the alarms. Room also checks the migrated tables against the current
 * entities and fails to open the database if they differ.
 *
 * The old databases are built from the SQL in the exported schemas (`app/schemas`).
 * Room's MigrationTestHelper (room-testing) is not used: on this project it crashes at
 * runtime, because the app's kotlinx-serialization version is older than the one it needs.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun migrate1ToLatest_keepsAlarmsAndFillsDefaults() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_NAME), null).use { db ->
            // From app/schemas/.../1.json.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `repeatDays` INTEGER NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `label` TEXT NOT NULL, `readBriefing` INTEGER NOT NULL, " +
                    "`snoozedUntil` INTEGER)",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V1_IDENTITY_HASH')")
            db.execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatDays, enabled, label, readBriefing, snoozedUntil) " +
                    "VALUES (7, 6, 30, 31, 1, 'Work', 1, 1700000000000)",
            )
            db.version = 1
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).build()
        try {
            val migrated = database.alarmDao().getById(7)?.toAlarm()
            assertEquals(
                Alarm(
                    id = 7,
                    hour = 6,
                    minute = 30,
                    repeatDays = 31.toDaySet(),
                    enabled = true,
                    label = "Work",
                    readBriefing = true,
                    snoozedUntil = 1_700_000_000_000,
                    ringtoneUri = null,
                    volumeRampSeconds = 0,
                    skippedUntil = null,
                ),
                migrated,
            )
            assertEquals(5, database.openHelper.readableDatabase.version)
        } finally {
            database.close()
        }
    }

    @Test
    fun migrate2To3_keepsAlarmsAndAddsNoSkip() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_NAME), null).use { db ->
            // From app/schemas/.../2.json.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `repeatDays` INTEGER NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `label` TEXT NOT NULL, `readBriefing` INTEGER NOT NULL, " +
                    "`snoozedUntil` INTEGER, `ringtoneUri` TEXT, `volumeRampSeconds` INTEGER NOT NULL DEFAULT 0)",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V2_IDENTITY_HASH')")
            db.execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatDays, enabled, label, readBriefing, snoozedUntil, " +
                    "ringtoneUri, volumeRampSeconds) VALUES (3, 7, 15, 96, 0, '', 0, NULL, 'content://x', 60)",
            )
            db.version = 2
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).build()
        try {
            val migrated = database.alarmDao().getById(3)?.toAlarm()
            assertEquals(
                Alarm(
                    id = 3,
                    hour = 7,
                    minute = 15,
                    repeatDays = 96.toDaySet(),
                    enabled = false,
                    ringtoneUri = "content://x",
                    volumeRampSeconds = 60,
                    skippedUntil = null,
                ),
                migrated,
            )
            assertEquals(5, database.openHelper.readableDatabase.version)
        } finally {
            database.close()
        }
    }

    @Test
    fun migrate3To4_keepsAlarmsAndKeepsVibrationOn() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_NAME), null).use { db ->
            // From app/schemas/.../3.json.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `repeatDays` INTEGER NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `label` TEXT NOT NULL, `readBriefing` INTEGER NOT NULL, " +
                    "`snoozedUntil` INTEGER, `ringtoneUri` TEXT, `volumeRampSeconds` INTEGER NOT NULL DEFAULT 0, " +
                    "`skippedUntil` INTEGER)",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V3_IDENTITY_HASH')")
            db.execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatDays, enabled, label, readBriefing, snoozedUntil, " +
                    "ringtoneUri, volumeRampSeconds, skippedUntil) " +
                    "VALUES (4, 6, 45, 31, 1, 'Work', 1, NULL, NULL, 30, 1765000000000)",
            )
            db.version = 3
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).build()
        try {
            val migrated = database.alarmDao().getById(4)?.toAlarm()
            assertEquals(
                Alarm(
                    id = 4,
                    hour = 6,
                    minute = 45,
                    repeatDays = 31.toDaySet(),
                    enabled = true,
                    label = "Work",
                    readBriefing = true,
                    volumeRampSeconds = 30,
                    skippedUntil = 1765000000000,
                    vibrate = true,
                ),
                migrated,
            )
            assertEquals(5, database.openHelper.readableDatabase.version)
        } finally {
            database.close()
        }
    }

    @Test
    fun migrate4To5_keepsAlarmsWithoutColor_andStoresColors() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_NAME), null).use { db ->
            // From app/schemas/.../4.json.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `repeatDays` INTEGER NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `label` TEXT NOT NULL, `readBriefing` INTEGER NOT NULL, " +
                    "`snoozedUntil` INTEGER, `ringtoneUri` TEXT, `volumeRampSeconds` INTEGER NOT NULL DEFAULT 0, " +
                    "`skippedUntil` INTEGER, `vibrate` INTEGER NOT NULL DEFAULT 1)",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V4_IDENTITY_HASH')")
            db.execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatDays, enabled, label, readBriefing, snoozedUntil, " +
                    "ringtoneUri, volumeRampSeconds, skippedUntil, vibrate) " +
                    "VALUES (5, 7, 0, 16, 1, 'Thursday', 1, NULL, NULL, 0, NULL, 0)",
            )
            db.version = 4
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).build()
        try {
            val dao = database.alarmDao()
            assertEquals(
                Alarm(
                    id = 5,
                    hour = 7,
                    minute = 0,
                    repeatDays = 16.toDaySet(),
                    enabled = true,
                    label = "Thursday",
                    readBriefing = true,
                    vibrate = false,
                    color = null,
                ),
                dao.getById(5)?.toAlarm(),
            )
            assertEquals(5, database.openHelper.readableDatabase.version)

            // The new column takes a color and gives it back.
            val colored = dao.getById(5)!!.toAlarm().copy(color = AlarmColor.GREEN)
            dao.update(colored.toEntity())
            assertEquals(colored, dao.getById(5)?.toAlarm())
        } finally {
            database.close()
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"

        /** identityHash in app/schemas/.../4.json. */
        const val V4_IDENTITY_HASH = "7557fcbd84ffee3bea066c1595552034"

        /** identityHash in app/schemas/.../3.json. */
        const val V3_IDENTITY_HASH = "fd514babf136c3276ab54d273559215c"

        /** identityHash in app/schemas/.../1.json. */
        const val V1_IDENTITY_HASH = "d21b24e8242cd343ea071dca8f21e1a9"

        /** identityHash in app/schemas/.../2.json. */
        const val V2_IDENTITY_HASH = "8833cbc0b431a8a3662117f2ea32d671"
    }
}
