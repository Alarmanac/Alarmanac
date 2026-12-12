package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.FakeAlarmRepository
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RescheduleAllTest {

    private val rome = ZoneId.of("Europe/Rome")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    /** 2026-12-11 (a Friday) 06:00. */
    private fun at(zone: ZoneId) = ZonedDateTime.of(2026, 12, 11, 6, 0, 0, 0, zone)

    private fun millis(zone: ZoneId, hour: Int, minute: Int) =
        ZonedDateTime.of(2026, 12, 11, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun enabledAlarmsAreSet_disabledAreCancelled() = runTest {
        val repository = FakeAlarmRepository(
            listOf(
                Alarm(id = 1, hour = 7, minute = 0),
                Alarm(id = 2, hour = 8, minute = 0, enabled = false),
                Alarm(id = 3, hour = 9, minute = 30),
            ),
        )
        val clock = RecordingExactAlarmClock()

        rescheduleAll(repository, AlarmScheduler(clock) { at(rome) })

        assertEquals(
            setOf("set 1 at ${millis(rome, 7, 0)}", "cancel 2", "set 3 at ${millis(rome, 9, 30)}"),
            clock.calls.toSet(),
        )
    }

    @Test
    fun noAlarms_noCalls() = runTest {
        val clock = RecordingExactAlarmClock()
        rescheduleAll(FakeAlarmRepository(), AlarmScheduler(clock) { at(rome) })
        assertEquals(emptyList<String>(), clock.calls)
    }

    @Test
    fun afterTimeZoneChange_alarmKeepsLocalTime() = runTest {
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0)))
        val clock = RecordingExactAlarmClock()

        rescheduleAll(repository, AlarmScheduler(clock) { at(tokyo) })

        assertEquals(listOf("set 1 at ${millis(tokyo, 7, 0)}"), clock.calls)
    }
}
