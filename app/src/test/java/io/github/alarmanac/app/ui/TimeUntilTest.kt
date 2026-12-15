package io.github.alarmanac.app.ui

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUntilTest {

    private val rome = ZoneId.of("Europe/Rome")
    private fun at(day: Int, hour: Int, minute: Int, second: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, second, 0, rome)

    @Test
    fun hoursAndMinutes() {
        assertEquals(TimeUntil(0, 7, 30), timeUntil(at(15, 23, 30), at(16, 7, 0)))
    }

    @Test
    fun daysAreSplitOut() {
        assertEquals(TimeUntil(2, 1, 5), timeUntil(at(15, 6, 55), at(17, 8, 0)))
    }

    @Test
    fun secondsAreDropped() {
        assertEquals(TimeUntil(0, 0, 1), timeUntil(at(15, 6, 58, 30), at(15, 7, 0)))
        assertTrue(timeUntil(at(15, 6, 59, 30), at(15, 7, 0)).isUnderAMinute)
    }

    @Test
    fun pastTimeIsZero() {
        assertTrue(timeUntil(at(15, 8, 0), at(15, 7, 0)).isUnderAMinute)
    }

    @Test
    fun acrossTheSpringForwardChange_countsRealTime() {
        // Europe/Rome, 2026-03-29: 2:00 jumps to 3:00, so 1:00 -> 7:00 is 5 real hours.
        val before = ZonedDateTime.of(2026, 3, 29, 1, 0, 0, 0, rome)
        val after = ZonedDateTime.of(2026, 3, 29, 7, 0, 0, 0, rome)
        assertEquals(TimeUntil(0, 5, 0), timeUntil(before, after))
    }
}
