package io.github.alarmanac.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Checks each database migration against the schemas exported in `app/schemas`. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2_keepsAlarmsAndFillsDefaults() {
        helper.createDatabase(DB_NAME, 1).apply {
            execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatDays, enabled, label, readBriefing, snoozedUntil) " +
                    "VALUES (7, 6, 30, 31, 1, 'Work', 1, NULL)",
            )
            close()
        }

        // Also validates the migrated schema against 2.json.
        val db = helper.runMigrationsAndValidate(DB_NAME, 2, true)

        db.query("SELECT hour, minute, repeatDays, label, readBriefing, ringtoneUri, volumeRampSeconds FROM alarms WHERE id = 7")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(6, cursor.getInt(0))
                assertEquals(30, cursor.getInt(1))
                assertEquals(31, cursor.getInt(2))
                assertEquals("Work", cursor.getString(3))
                assertEquals(1, cursor.getInt(4))
                assertTrue(cursor.isNull(5))
                assertEquals(0, cursor.getInt(6))
            }
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
