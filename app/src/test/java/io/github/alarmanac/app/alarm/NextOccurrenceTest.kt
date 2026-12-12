package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextOccurrenceTest {

    private val rome = ZoneId.of("Europe/Rome")
    private val newYork = ZoneId.of("America/New_York")
    private val weekdays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)

    /** 2026-12-11 is a Friday. */
    private fun rome(month: Int, day: Int, hour: Int, minute: Int, year: Int = 2026) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, rome)

    private fun alarm(hour: Int, minute: Int, vararg days: DayOfWeek) =
        Alarm(id = 1, hour = hour, minute = minute, repeatDays = days.toSet())

    // One-shot

    @Test
    fun oneShot_laterToday_ringsToday() {
        assertEquals(rome(12, 11, 7, 0), nextTrigger(alarm(7, 0), rome(12, 11, 6, 0)))
    }

    @Test
    fun oneShot_alreadyPassed_ringsTomorrow() {
        assertEquals(rome(12, 12, 7, 0), nextTrigger(alarm(7, 0), rome(12, 11, 8, 0)))
    }

    @Test
    fun oneShot_exactlyNow_ringsTomorrow() {
        assertEquals(rome(12, 12, 7, 0), nextTrigger(alarm(7, 0), rome(12, 11, 7, 0)))
    }

    @Test
    fun oneShot_endOfYear_rollsOverToNextYear() {
        assertEquals(
            rome(1, 1, 7, 0, year = 2027),
            nextTrigger(alarm(7, 0), rome(12, 31, 23, 0)),
        )
    }

    @Test
    fun disabled_returnsNull() {
        assertNull(nextTrigger(alarm(7, 0).copy(enabled = false), rome(12, 11, 6, 0)))
    }

    @Test
    fun result_hasZeroSecondsAndNanos() {
        val now = ZonedDateTime.of(2026, 12, 11, 6, 0, 42, 123, rome)
        val next = nextTrigger(alarm(7, 0), now)!!
        assertEquals(0, next.second)
        assertEquals(0, next.nano)
    }

    // Repeating

    @Test
    fun weekdays_onFridayBeforeTime_ringsToday() {
        assertEquals(rome(12, 11, 7, 0), nextTrigger(alarm(7, 0, *weekdays.toTypedArray()), rome(12, 11, 6, 0)))
    }

    @Test
    fun weekdays_onFridayAfterTime_skipsWeekendToMonday() {
        assertEquals(rome(12, 14, 7, 0), nextTrigger(alarm(7, 0, *weekdays.toTypedArray()), rome(12, 11, 8, 0)))
    }

    @Test
    fun weekdays_onSunday_ringsMonday() {
        assertEquals(rome(12, 14, 7, 0), nextTrigger(alarm(7, 0, *weekdays.toTypedArray()), rome(12, 13, 6, 0)))
    }

    @Test
    fun weekendOnly_fromFriday_ringsSaturday() {
        assertEquals(rome(12, 12, 9, 0), nextTrigger(alarm(9, 0, SATURDAY, SUNDAY), rome(12, 11, 10, 0)))
    }

    @Test
    fun weekendOnly_onSundayAfterTime_crossesWeekToSaturday() {
        assertEquals(rome(12, 19, 9, 0), nextTrigger(alarm(9, 0, SATURDAY, SUNDAY), rome(12, 13, 10, 0)))
    }

    @Test
    fun singleDay_todayPassed_ringsInSevenDays() {
        assertEquals(rome(12, 18, 7, 0), nextTrigger(alarm(7, 0, FRIDAY), rome(12, 11, 8, 0)))
    }

    @Test
    fun singleDay_laterInWeek() {
        assertEquals(rome(12, 16, 7, 0), nextTrigger(alarm(7, 0, WEDNESDAY), rome(12, 11, 8, 0)))
    }

    // Snooze

    @Test
    fun snoozeInFuture_wins() {
        val snooze = rome(12, 11, 7, 9)
        val alarm = alarm(7, 0).copy(snoozedUntil = snooze.toInstant().toEpochMilli())
        assertEquals(snooze, nextTrigger(alarm, rome(12, 11, 7, 1)))
    }

    @Test
    fun snoozeInPast_isIgnored() {
        val alarm = alarm(7, 0).copy(snoozedUntil = rome(12, 10, 7, 9).toInstant().toEpochMilli())
        assertEquals(rome(12, 11, 7, 0), nextTrigger(alarm, rome(12, 11, 6, 0)))
    }

    @Test
    fun snooze_onDisabledAlarm_returnsNull() {
        val alarm = alarm(7, 0).copy(
            enabled = false,
            snoozedUntil = rome(12, 11, 7, 9).toInstant().toEpochMilli(),
        )
        assertNull(nextTrigger(alarm, rome(12, 11, 7, 1)))
    }

    // Daylight saving time (Europe/Rome: 2026-03-29 02:00 -> 03:00, 2026-10-25 03:00 -> 02:00)

    @Test
    fun dstGap_nonexistentTime_isShiftedForwardByGap() {
        val next = nextTrigger(alarm(2, 30), rome(3, 29, 0, 0))!!
        assertEquals(3, next.hour)
        assertEquals(30, next.minute)
        assertEquals(ZoneOffset.ofHours(2), next.offset)
    }

    @Test
    fun dstOverlap_ambiguousTime_ringsAtFirstOccurrence() {
        val next = nextTrigger(alarm(2, 30), rome(10, 25, 0, 0))!!
        assertEquals(2, next.hour)
        assertEquals(30, next.minute)
        assertEquals(ZoneOffset.ofHours(2), next.offset)
    }

    @Test
    fun dstOverlap_afterFirstOccurrence_doesNotRingTwice() {
        val now = ZonedDateTime.ofLocal(
            LocalDateTime.of(2026, 10, 25, 2, 45), rome, ZoneOffset.ofHours(2),
        )
        assertEquals(rome(10, 26, 2, 30), nextTrigger(alarm(2, 30), now))
    }

    // Time zone change

    @Test
    fun zoneChange_usesLocalTimeOfNewZone() {
        val now = ZonedDateTime.of(2026, 12, 11, 6, 0, 0, 0, newYork)
        val next = nextTrigger(alarm(7, 0), now)!!
        assertEquals(ZonedDateTime.of(2026, 12, 11, 7, 0, 0, 0, newYork), next)
        assertEquals(ZoneOffset.ofHours(-5), next.offset)
    }

    // Validation

    @Test(expected = IllegalArgumentException::class)
    fun invalidHour_throws() {
        alarm(24, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidMinute_throws() {
        alarm(7, 60)
    }
}
