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
    fun migrate1To2_keepsAlarmsAndFillsDefaults() = runBlocking {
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
                ),
                migrated,
            )
            assertEquals(2, database.openHelper.readableDatabase.version)
        } finally {
            database.close()
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"

        /** identityHash in app/schemas/.../1.json. */
        const val V1_IDENTITY_HASH = "d21b24e8242cd343ea071dca8f21e1a9"
    }
}
