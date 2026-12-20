package io.github.alarmanac.app.widget

import io.github.alarmanac.app.alarm.nextTrigger
import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime

/** How the widget names the day of the next alarm. */
sealed interface NextAlarmDay {
    data object Today : NextAlarmDay
    data object Tomorrow : NextAlarmDay

    /** Within the next week: the weekday name ("Wednesday at 13:10"). */
    data class Weekday(val day: DayOfWeek) : NextAlarmDay

    /** A week or more ahead: a short date. */
    data class Date(val date: LocalDate) : NextAlarmDay
}

/** The [NextAlarmDay] of a ring on [ring], seen from [today]. */
fun nextAlarmDay(today: LocalDate, ring: LocalDate): NextAlarmDay = when {
    ring == today -> NextAlarmDay.Today
    ring == today.plusDays(1) -> NextAlarmDay.Tomorrow
    // Up to 6 days ahead the weekday is unambiguous; a 7th day would repeat today's name.
    ring.isAfter(today) && ring.isBefore(today.plusDays(7)) -> NextAlarmDay.Weekday(ring.dayOfWeek)
    else -> NextAlarmDay.Date(ring)
}

/** The earliest next ring of [alarms] (skips and snoozes included), or null if none is on. */
fun nextRing(alarms: List<Alarm>, now: ZonedDateTime): ZonedDateTime? =
    alarms.mapNotNull { nextTrigger(it, now) }.minOrNull()
