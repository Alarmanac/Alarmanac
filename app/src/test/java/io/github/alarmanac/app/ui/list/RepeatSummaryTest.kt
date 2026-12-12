package io.github.alarmanac.app.ui.list

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatSummaryTest {

    @Test
    fun specialCases() {
        assertEquals(RepeatSummary.Once, repeatSummary(emptySet(), MONDAY))
        assertEquals(RepeatSummary.EveryDay, repeatSummary(DayOfWeek.entries.toSet(), MONDAY))
        assertEquals(RepeatSummary.Weekdays, repeatSummary(DayOfWeek.entries.toSet() - SATURDAY - SUNDAY, MONDAY))
        assertEquals(RepeatSummary.Weekends, repeatSummary(setOf(SATURDAY, SUNDAY), MONDAY))
    }

    @Test
    fun otherDays_areOrderedFromMonday() {
        assertEquals(
            RepeatSummary.Days(listOf(MONDAY, WEDNESDAY, SUNDAY)),
            repeatSummary(setOf(SUNDAY, WEDNESDAY, MONDAY), MONDAY),
        )
    }

    @Test
    fun otherDays_areOrderedFromSunday() {
        assertEquals(
            RepeatSummary.Days(listOf(SUNDAY, MONDAY, WEDNESDAY)),
            repeatSummary(setOf(SUNDAY, WEDNESDAY, MONDAY), SUNDAY),
        )
    }

    @Test
    fun weekStartingOn_wrapsAround() {
        assertEquals(
            listOf(SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, DayOfWeek.THURSDAY, FRIDAY),
            weekStartingOn(SATURDAY),
        )
    }
}
