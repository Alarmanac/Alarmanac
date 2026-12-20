package io.github.alarmanac.app.widget

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextAlarmDayTest {

    // A Sunday.
    private val today = LocalDate.of(2026, 12, 20)

    @Test
    fun todayAndTomorrow() {
        assertEquals(NextAlarmDay.Today, nextAlarmDay(today, today))
        assertEquals(NextAlarmDay.Tomorrow, nextAlarmDay(today, today.plusDays(1)))
    }

    @Test
    fun withinTheWeek_isTheWeekday() {
        assertEquals(NextAlarmDay.Weekday(DayOfWeek.WEDNESDAY), nextAlarmDay(today, today.plusDays(3)))
        assertEquals(NextAlarmDay.Weekday(DayOfWeek.SATURDAY), nextAlarmDay(today, today.plusDays(6)))
    }

    @Test
    fun sevenDaysOrMore_isTheDate() {
        // Next Sunday would read like today: a date instead.
        assertEquals(NextAlarmDay.Date(today.plusDays(7)), nextAlarmDay(today, today.plusDays(7)))
    }

    @Test
    fun nextRing_isTheEarliestEnabledAlarm() {
        val zone = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 20, 10, 0, 0, 0, zone)
        val late = Alarm(id = 1, hour = 18, minute = 30, enabled = true)
        val early = Alarm(id = 2, hour = 7, minute = 0, enabled = true)
        val off = Alarm(id = 3, hour = 11, minute = 0, enabled = false)
        // 18:30 today comes before 7:00 tomorrow; the disabled 11:00 does not count.
        assertEquals(ZonedDateTime.of(2026, 12, 20, 18, 30, 0, 0, zone), nextRing(listOf(early, late, off), now))
    }

    @Test
    fun nextRing_noneEnabled_isNull() {
        val now = ZonedDateTime.of(2026, 12, 20, 10, 0, 0, 0, ZoneId.of("Europe/Rome"))
        assertNull(nextRing(listOf(Alarm(id = 1, hour = 8, minute = 0, enabled = false)), now))
    }
}
