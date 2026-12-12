package io.github.alarmanac.app.data

import java.time.DayOfWeek

/**
 * An alarm as the user configured it.
 *
 * @property hour hour of day, 0-23, in the device's current time zone.
 * @property minute minute, 0-59.
 * @property repeatDays days on which the alarm repeats; empty means a one-shot alarm.
 * @property readBriefing whether today's calendar events are read aloud after dismissal.
 * @property snoozedUntil epoch millis of a pending snooze, or null if not snoozed.
 */
data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val enabled: Boolean = true,
    val label: String = "",
    val readBriefing: Boolean = false,
    val snoozedUntil: Long? = null,
) {
    init {
        require(hour in 0..23) { "hour must be in 0..23, was $hour" }
        require(minute in 0..59) { "minute must be in 0..59, was $minute" }
    }

    val isRepeating: Boolean
        get() = repeatDays.isNotEmpty()
}
