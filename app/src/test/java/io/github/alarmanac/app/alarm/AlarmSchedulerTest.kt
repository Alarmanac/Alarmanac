package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek.MONDAY
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.test.runTest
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
    fun enabledAlarm_isSetAtNextTrigger() = runTest {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30))
        assertEquals(listOf("set 4 at ${millis(12, 11, 7, 30)}"), clock.calls)
    }

    @Test
    fun repeatingAlarm_usesNextMatchingDay() = runTest {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30, repeatDays = setOf(MONDAY)))
        assertEquals(listOf("set 4 at ${millis(12, 14, 7, 30)}"), clock.calls)
    }

    @Test
    fun disabledAlarm_isCancelled() = runTest {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30, enabled = false))
        assertEquals(listOf("cancel 4"), clock.calls)
    }

    @Test
    fun cancel_isForwarded() {
        scheduler.cancel(9)
        assertEquals(listOf("cancel 9"), clock.calls)
    }

    // Upcoming-alarm notification

    private val notices = RecordingUpcomingNotices()

    private fun withNotices(minutes: Int) = AlarmScheduler(clock, notices, { minutes }) { now }

    @Test
    fun notice_isPlannedLeadTimeBeforeTheRing() = runTest {
        withNotices(60).schedule(Alarm(id = 4, hour = 7, minute = 30))
        assertEquals(listOf("set 4 at ${millis(12, 11, 6, 30)}"), notices.calls)
    }

    @Test
    fun notice_off_disabledOrCancelledAlarm_isCancelled() = runTest {
        withNotices(0).schedule(Alarm(id = 4, hour = 7, minute = 30))
        withNotices(60).schedule(Alarm(id = 5, hour = 7, minute = 30, enabled = false))
        withNotices(60).cancel(6)
        assertEquals(listOf("cancel 4", "cancel 5", "cancel 6"), notices.calls)
    }

    @Test
    fun withoutNotices_onlyTheAlarmIsSet() = runTest {
        scheduler.schedule(Alarm(id = 4, hour = 7, minute = 30))
        assertEquals(emptyList<String>(), notices.calls)
    }
}

/** Records the planned upcoming-alarm notifications. */
class RecordingUpcomingNotices : UpcomingNotices {
    val calls = mutableListOf<String>()
    override fun set(alarmId: Long, showAtMillis: Long) {
        calls += "set $alarmId at $showAtMillis"
    }
    override fun cancel(alarmId: Long) {
        calls += "cancel $alarmId"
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
