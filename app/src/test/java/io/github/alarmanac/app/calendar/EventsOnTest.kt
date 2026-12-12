package io.github.alarmanac.app.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class EventsOnTest {

    private val rome = ZoneId.of("Europe/Rome")
    private val newYork = ZoneId.of("America/New_York")
    private val tokyo = ZoneId.of("Asia/Tokyo")
    private val today = LocalDate.of(2026, 12, 12)

    private fun utcMidnight(date: LocalDate): Instant = date.atStartOfDay(ZoneOffset.UTC).toInstant()
    private fun at(zone: ZoneId, day: Int, hour: Int, minute: Int = 0): Instant =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant()

    private fun allDay(title: String, first: LocalDate, daysLong: Long = 1) =
        CalendarInstance(title, utcMidnight(first), utcMidnight(first.plusDays(daysLong)), allDay = true)

    @Test
    fun allDayEventIsOnItsDate_inEveryTimeZone() {
        val events = listOf(allDay("Birthday", today))
        for (zone in listOf(rome, newYork, tokyo)) {
            assertEquals("in $zone", listOf(DayEvent("Birthday", allDay = true)), eventsOn(events, today, zone))
        }
    }

    @Test
    fun allDayEventOfYesterdayOrTomorrow_isNotToday() {
        val events = listOf(allDay("Yesterday", today.minusDays(1)), allDay("Tomorrow", today.plusDays(1)))
        for (zone in listOf(rome, newYork, tokyo)) {
            assertEquals("in $zone", emptyList<DayEvent>(), eventsOn(events, today, zone))
        }
    }

    @Test
    fun multiDayAllDayEvent_coversEveryDay() {
        val holiday = allDay("Holiday", today.minusDays(1), daysLong = 3)
        assertEquals(listOf(DayEvent("Holiday", allDay = true)), eventsOn(listOf(holiday), today, rome))
        assertEquals(emptyList<DayEvent>(), eventsOn(listOf(holiday), today.plusDays(2), rome))
    }

    @Test
    fun timedEvent_isConvertedToLocalTime() {
        val dentist = CalendarInstance("Dentist", at(rome, 12, 18), at(rome, 12, 19), allDay = false)
        assertEquals(
            listOf(DayEvent("Dentist", allDay = false, start = LocalTime.of(18, 0), end = LocalTime.of(19, 0))),
            eventsOn(listOf(dentist), today, rome),
        )
    }

    @Test
    fun timedEventOnAnotherLocalDay_isLeftOut() {
        // 23:30 on the 11th in Rome is already the 12th in UTC.
        val late = CalendarInstance("Late", at(rome, 11, 23, 30), at(rome, 11, 23, 45), allDay = false)
        assertEquals(emptyList<DayEvent>(), eventsOn(listOf(late), today, rome))
    }

    @Test
    fun eventFromYesterdayNight_endsToday() {
        val night = CalendarInstance("Night shift", at(rome, 11, 22), at(rome, 12, 6), allDay = false)
        assertEquals(
            listOf(DayEvent("Night shift", allDay = false, start = null, end = LocalTime.of(6, 0))),
            eventsOn(listOf(night), today, rome),
        )
    }

    @Test
    fun timedEventCoveringTheWholeDay_isTreatedAsAllDay() {
        val trip = CalendarInstance("Trip", at(rome, 11, 10), at(rome, 13, 10), allDay = false)
        assertEquals(listOf(DayEvent("Trip", allDay = true)), eventsOn(listOf(trip), today, rome))
    }

    @Test
    fun cancelledOrDeclinedEvents_areSkipped() {
        val events = listOf(
            CalendarInstance("Skipped", at(rome, 12, 9), at(rome, 12, 10), allDay = false, skipped = true),
            CalendarInstance("Kept", at(rome, 12, 9), at(rome, 12, 10), allDay = false),
        )
        assertEquals(listOf("Kept"), eventsOn(events, today, rome).map { it.title })
    }

    @Test
    fun allDayEventsComeFirst_thenByStartTime() {
        val events = listOf(
            CalendarInstance("Gym", at(rome, 12, 20), at(rome, 12, 21), allDay = false),
            CalendarInstance("Breakfast", at(rome, 12, 8), at(rome, 12, 9), allDay = false),
            allDay("Birthday", today),
        )
        assertEquals(listOf("Birthday", "Breakfast", "Gym"), eventsOn(events, today, rome).map { it.title })
    }
}
