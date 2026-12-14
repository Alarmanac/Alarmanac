package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkipAndNoticeTest {

    private val rome = ZoneId.of("Europe/Rome")
    private val weekdays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)

    /** 2026-12-11 is a Friday. */
    private fun rome(month: Int, day: Int, hour: Int, minute: Int, year: Int = 2026) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, rome)

    private fun millis(time: ZonedDateTime) = time.toInstant().toEpochMilli()

    private val weekdayAlarm = Alarm(id = 1, hour = 7, minute = 0, repeatDays = weekdays)

    // Skip

    @Test
    fun skippedRing_isLeftOut() {
        // Thursday evening: the next ring is Friday 7:00; skipping it moves to Monday.
        val skipped = weekdayAlarm.copy(skippedUntil = millis(rome(12, 11, 7, 0)))
        assertEquals(rome(12, 14, 7, 0), nextTrigger(skipped, rome(12, 10, 22, 0)))
    }

    @Test
    fun skipInThePast_isIgnored() {
        val skipped = weekdayAlarm.copy(skippedUntil = millis(rome(12, 11, 7, 0)))
        // Friday 8:00: the skipped ring is over, the next is Monday as usual.
        assertEquals(rome(12, 14, 7, 0), nextTrigger(skipped, rome(12, 11, 8, 0)))
        // Monday 6:00: Monday rings normally.
        assertEquals(rome(12, 14, 7, 0), nextTrigger(skipped, rome(12, 14, 6, 0)))
    }

    @Test
    fun skip_onlyRepeatDay_movesOneWeek() {
        val sundays = Alarm(id = 1, hour = 9, minute = 30, repeatDays = setOf(SUNDAY))
            .copy(skippedUntil = millis(rome(12, 13, 9, 30)))
        assertEquals(rome(12, 20, 9, 30), nextTrigger(sundays, rome(12, 13, 9, 0)))
    }

    @Test
    fun snooze_winsOverSkip() {
        val alarm = weekdayAlarm.copy(
            snoozedUntil = millis(rome(12, 11, 7, 10)),
            skippedUntil = millis(rome(12, 14, 7, 0)),
        )
        assertEquals(rome(12, 11, 7, 10), nextTrigger(alarm, rome(12, 11, 7, 1)))
    }

    @Test
    fun nextRingAfterSkip_onlyWhileTheSkippedRingIsAhead() {
        val skipped = weekdayAlarm.copy(skippedUntil = millis(rome(12, 11, 7, 0)))
        assertEquals(rome(12, 14, 7, 0), nextRingAfterSkip(skipped, rome(12, 10, 22, 0)))
        assertNull(nextRingAfterSkip(skipped, rome(12, 11, 7, 0))) // the skipped ring is now
        assertNull(nextRingAfterSkip(skipped.copy(enabled = false), rome(12, 10, 22, 0)))
        assertNull(nextRingAfterSkip(weekdayAlarm, rome(12, 10, 22, 0)))
    }

    // Upcoming notice

    @Test
    fun notice_isLeadTimeBeforeTheRing() {
        val notice = upcomingNotice(weekdayAlarm, rome(12, 10, 22, 0), leadMinutes = 60)!!
        assertEquals(rome(12, 11, 6, 0), notice.showAt)
        assertEquals(rome(12, 11, 7, 0), notice.ring)
    }

    @Test
    fun notice_ringCloserThanLeadTime_showsNow() {
        val now = rome(12, 11, 6, 40)
        assertEquals(now, upcomingNotice(weekdayAlarm, now, leadMinutes = 60)!!.showAt)
    }

    @Test
    fun notice_off_disabled_or_snoozed_isNull() {
        val now = rome(12, 10, 22, 0)
        assertNull(upcomingNotice(weekdayAlarm, now, leadMinutes = 0))
        assertNull(upcomingNotice(weekdayAlarm.copy(enabled = false), now, leadMinutes = 60))
        val snoozed = weekdayAlarm.copy(snoozedUntil = millis(rome(12, 11, 7, 10)))
        assertNull(upcomingNotice(snoozed, rome(12, 11, 7, 1), leadMinutes = 60))
    }

    @Test
    fun notice_afterSkip_isForTheFollowingRing() {
        val skipped = weekdayAlarm.copy(skippedUntil = millis(rome(12, 11, 7, 0)))
        val notice = upcomingNotice(skipped, rome(12, 11, 6, 10), leadMinutes = 60)!!
        assertEquals(rome(12, 14, 7, 0), notice.ring)
        assertEquals(rome(12, 14, 6, 0), notice.showAt)
    }

    @Test
    fun notice_acrossSpringForward_isRealElapsedTime() {
        // 2027-03-28: Europe/Rome jumps from 2:00 to 3:00. A 3:30 ring, 2 hours ahead,
        // is announced at 0:30 (real time), not at 1:30.
        val daily = Alarm(id = 1, hour = 3, minute = 30, repeatDays = SUNDAY.let { setOf(it) })
        val notice = upcomingNotice(daily, rome(3, 27, 23, 0, year = 2027), leadMinutes = 120)!!
        assertEquals(rome(3, 28, 3, 30, year = 2027), notice.ring)
        assertEquals(Duration.ofMinutes(120), Duration.between(notice.showAt, notice.ring))
        assertEquals(rome(3, 28, 0, 30, year = 2027), notice.showAt)
    }
}
