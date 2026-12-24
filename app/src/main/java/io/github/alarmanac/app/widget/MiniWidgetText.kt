package io.github.alarmanac.app.widget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** What the mini widget writes on the clock face: an optional day line above the time. */
data class MiniWidgetText(val day: String?, val time: String)

/**
 * The text of the mini widget: only the time when the next alarm rings today or
 * tomorrow ("7:00"), the short weekday above it otherwise ("Wed" / "7:00"), a short date
 * a week or more ahead, and [none] ("--:--") when no alarm is on. The formatting is
 * passed in, so this stays a plain function that unit tests can call.
 */
fun miniWidgetText(
    today: LocalDate,
    ring: ZonedDateTime?,
    none: String,
    time: (LocalTime) -> String,
    weekday: (DayOfWeek) -> String,
    date: (LocalDate) -> String,
): MiniWidgetText {
    if (ring == null) return MiniWidgetText(day = null, time = none)
    val clock = time(ring.toLocalTime())
    return when (val day = nextAlarmDay(today, ring.toLocalDate())) {
        NextAlarmDay.Today, NextAlarmDay.Tomorrow -> MiniWidgetText(day = null, time = clock)
        is NextAlarmDay.Weekday -> MiniWidgetText(day = weekday(day.day), time = clock)
        is NextAlarmDay.Date -> MiniWidgetText(day = date(day.date), time = clock)
    }
}

/**
 * A time pattern without the leading zero of the hour ("H:mm" instead of "HH:mm"), as
 * on the mini widget's small clock face. 12-hour patterns already have none.
 */
fun withoutLeadingZero(pattern: String): String = pattern.replace("HH", "H")
