package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek.MONDAY
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmSchedulerTest {

    private val rome = ZoneId.of("Europe/Rome")

    /** 2026-12-11 (a Friday) 06:00 in Rome. */
    private val now = ZonedDateTime.of(2026, 12, 11, 6, 0, 0, 0, rome)

    private val clock = RecordingExactAlarmClock()
    private val scheduler = AlarmScheduler(clock) { now }

    private fun millis(month: Int, day: Int, hour: Int, minute: Int) =
        ZonedDateTime.of(2026, month, day, hour, minute, 0, 0, rome).toInstant().toEpochMilli()

    @Test
    fun enabledAlarm_isSetAtNextTrigger() {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30))
        assertEquals(listOf("set 4 at ${millis(12, 11, 7, 30)}"), clock.calls)
    }

    @Test
    fun repeatingAlarm_usesNextMatchingDay() {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30, repeatDays = setOf(MONDAY)))
        assertEquals(listOf("set 4 at ${millis(12, 14, 7, 30)}"), clock.calls)
    }

    @Test
    fun disabledAlarm_isCancelled() {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30, enabled = false))
        assertEquals(listOf("cancel 4"), clock.calls)
    }

    @Test
    fun cancel_isForwarded() {
        scheduler.cancel(9)
        assertEquals(listOf("cancel 9"), clock.calls)
    }
}

/** Records calls instead of talking to the system AlarmManager. */
class RecordingExactAlarmClock : ExactAlarmClock {
    val calls = mutableListOf<String>()
    override fun set(alarmId: Long, triggerAtMillis: Long) {
        calls += "set $alarmId at $triggerAtMillis"
    }
    override fun cancel(alarmId: Long) {
        calls += "cancel $alarmId"
    }
}
