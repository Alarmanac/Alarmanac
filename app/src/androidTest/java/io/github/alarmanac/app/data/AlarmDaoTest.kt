package io.github.alarmanac.app.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alarmanac.app.alarm.AlarmScheduler
import io.github.alarmanac.app.alarm.ExactAlarmClock
import java.time.DayOfWeek.SATURDAY
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: RoomAlarmRepository

    /** Ids currently "registered with the system", recorded instead of using AlarmManager. */
    private val scheduled = mutableSetOf<Long>()
    private val clock = object : ExactAlarmClock {
        override fun set(alarmId: Long, triggerAtMillis: Long) {
            scheduled += alarmId
        }
        override fun cancel(alarmId: Long) {
            scheduled -= alarmId
        }
    }

    @Before
    fun createDb() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = RoomAlarmRepository(db.alarmDao(), AlarmScheduler(clock))
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun save_newAlarm_assignsIdAndCanBeRead() = runBlocking {
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 30, label = "Work"))

        val stored = repository.get(id)
        assertEquals(Alarm(id = id, hour = 7, minute = 30, label = "Work"), stored)
    }

    @Test
    fun save_existingAlarm_updatesIt() = runBlocking {
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 30))
        repository.save(Alarm(id = id, hour = 8, minute = 0, repeatDays = setOf(SATURDAY)))

        assertEquals(Alarm(id = id, hour = 8, minute = 0, repeatDays = setOf(SATURDAY)), repository.get(id))
        assertEquals(1, repository.alarms.first().size)
    }

    @Test
    fun save_keepsRingtoneAndVolumeRamp() = runBlocking {
        val sound = "content://media/internal/audio/media/42"
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 0, ringtoneUri = sound, volumeRampSeconds = 60))

        assertEquals(sound, repository.get(id)?.ringtoneUri)
        assertEquals(60, repository.get(id)?.volumeRampSeconds)

        repository.setEnabled(id, false)
        assertEquals(sound, repository.get(id)?.ringtoneUri)
    }

    @Test
    fun alarms_areOrderedByTimeOfDay() = runBlocking {
        repository.save(Alarm(id = NEW_ALARM_ID, hour = 9, minute = 0))
        repository.save(Alarm(id = NEW_ALARM_ID, hour = 6, minute = 15))
        repository.save(Alarm(id = NEW_ALARM_ID, hour = 6, minute = 5))

        val times = repository.alarms.first().map { it.hour to it.minute }
        assertEquals(listOf(6 to 5, 6 to 15, 9 to 0), times)
    }

    @Test
    fun setEnabled_changesOnlyThatFlag() = runBlocking {
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 0, label = "Keep"))
        repository.setEnabled(id, false)

        assertEquals(Alarm(id = id, hour = 7, minute = 0, label = "Keep", enabled = false), repository.get(id))
    }

    @Test
    fun schedulerFollowsSaveToggleAndDelete() = runBlocking {
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 0))
        assertEquals(setOf(id), scheduled)

        repository.setEnabled(id, false)
        assertEquals(emptySet<Long>(), scheduled)

        repository.setEnabled(id, true)
        assertEquals(setOf(id), scheduled)

        repository.delete(id)
        assertEquals(emptySet<Long>(), scheduled)
    }

    @Test
    fun delete_removesAlarm() = runBlocking {
        val id = repository.save(Alarm(id = NEW_ALARM_ID, hour = 7, minute = 0))
        repository.delete(id)

        assertNull(repository.get(id))
        assertEquals(emptyList<Alarm>(), repository.alarms.first())
    }
}
