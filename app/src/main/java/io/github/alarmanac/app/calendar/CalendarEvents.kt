package io.github.alarmanac.app.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * One occurrence of a calendar event, as stored by the Calendar Provider.
 * For all-day events [begin] and [end] are midnights in UTC (provider convention).
 */
data class CalendarInstance(
    val title: String,
    val begin: Instant,
    val end: Instant,
    val allDay: Boolean,
    /** Cancelled event, or one the user declined: not read out. */
    val skipped: Boolean = false,
    /** The calendar it belongs to ([android.provider.CalendarContract.Calendars] `_ID`). */
    val calendarId: Long = 0,
)

/**
 * An event as it concerns one day.
 *
 * @property start time it starts that day, or null if it started on an earlier day.
 * @property end time it ends that day, or null if it lasts past the end of the day.
 */
data class DayEvent(
    val title: String,
    val allDay: Boolean,
    val start: LocalTime? = null,
    val end: LocalTime? = null,
)

/**
 * Returns the events that fall on [date] in [zone], all-day events first, then by start time.
 *
 * All-day events are compared by calendar date in UTC, as they are stored, so that an
 * event for 12 December is on 12 December in every time zone. Timed events are converted
 * to [zone]. Timed events that cover the whole day are treated as all-day.
 */
fun eventsOn(instances: List<CalendarInstance>, date: LocalDate, zone: ZoneId): List<DayEvent> {
    val dayStart = date.atStartOfDay(zone).toInstant()
    val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
    return instances
        .filterNot { it.skipped }
        .mapNotNull { instance ->
            if (instance.allDay) {
                val first = instance.begin.atZone(ZoneOffset.UTC).toLocalDate()
                // The end is exclusive: a one-day event ends at the next midnight.
                val last = instance.end.atZone(ZoneOffset.UTC).toLocalDate().minusDays(1)
                if (date in first..maxOf(first, last)) DayEvent(instance.title, allDay = true) else null
            } else {
                // Starts before the day ends and ends after it starts. The second test also
                // keeps zero-length events (end == begin) that start on this day.
                val overlaps = instance.begin < dayEnd && (instance.end > dayStart || instance.begin >= dayStart)
                if (!overlaps) return@mapNotNull null
                val start = instance.begin.takeIf { it >= dayStart }?.atZone(zone)?.toLocalTime()
                val end = instance.end.takeIf { it < dayEnd }?.atZone(zone)?.toLocalTime()
                if (start == null && end == null) {
                    DayEvent(instance.title, allDay = true)
                } else {
                    DayEvent(instance.title, allDay = false, start = start, end = end)
                }
            }
        }
        .sortedWith(compareBy<DayEvent> { !it.allDay }.thenBy { it.start ?: LocalTime.MIN })
}

/**
 * A calendar on the device, as listed on the Options screen.
 *
 * @property color ARGB color the calendar app uses for it.
 */
data class DeviceCalendar(
    val id: Long,
    val name: String,
    val account: String,
    val color: Int,
)

/**
 * Leaves out the events of the calendars the user turned off. Ids of calendars that no
 * longer exist (for example after an account was removed) simply match nothing.
 */
fun List<CalendarInstance>.fromCalendarsToRead(excludedCalendarIds: Set<Long>): List<CalendarInstance> =
    if (excludedCalendarIds.isEmpty()) this else filterNot { it.calendarId in excludedCalendarIds }
