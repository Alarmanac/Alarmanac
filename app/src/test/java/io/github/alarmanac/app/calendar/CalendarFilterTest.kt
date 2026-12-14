package io.github.alarmanac.app.calendar

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarFilterTest {

    private fun event(title: String, calendarId: Long) =
        CalendarInstance(title, Instant.EPOCH, Instant.EPOCH.plusSeconds(3600), allDay = false, calendarId = calendarId)

    private val events = listOf(event("A", 1), event("B", 2), event("C", 3))

    @Test
    fun nothingExcluded_keepsEverything() {
        assertEquals(events, events.fromCalendarsToRead(emptySet()))
    }

    @Test
    fun excludedCalendar_isLeftOut() {
        assertEquals(listOf("A", "C"), events.fromCalendarsToRead(setOf(2)).map { it.title })
    }

    @Test
    fun newCalendar_isRead() {
        // Calendar 4 did not exist when the user excluded calendar 2.
        val withNew = events + event("D", 4)
        assertEquals(listOf("A", "C", "D"), withNew.fromCalendarsToRead(setOf(2)).map { it.title })
    }

    @Test
    fun staleIds_matchNothing() {
        assertEquals(events, events.fromCalendarsToRead(setOf(99)))
    }

    @Test
    fun allExcluded_leavesNoEvents() {
        assertTrue(events.fromCalendarsToRead(setOf(1, 2, 3)).isEmpty())
    }
}
