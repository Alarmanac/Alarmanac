package io.github.alarmanac.app.ui

import android.icu.text.ListFormatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.alarmanac.app.R
import java.time.Duration
import java.time.ZonedDateTime

/** Time left before an alarm, split into whole days, hours and minutes. */
data class TimeUntil(val days: Int, val hours: Int, val minutes: Int) {
    /** True when the alarm is less than a minute away (or already due). */
    val isUnderAMinute: Boolean get() = days == 0 && hours == 0 && minutes == 0
}

/**
 * The time from [now] to [at], with minutes rounded down like a clock: at 6:59:30 an
 * alarm at 7:00 is "less than a minute" away, at 6:58:30 it is "1 minute" away.
 * A time in the past counts as zero.
 */
fun timeUntil(now: ZonedDateTime, at: ZonedDateTime): TimeUntil {
    val totalMinutes = Duration.between(now, at).toMinutes().coerceAtLeast(0)
    return TimeUntil(
        days = (totalMinutes / MINUTES_PER_DAY).toInt(),
        hours = (totalMinutes % MINUTES_PER_DAY / 60).toInt(),
        minutes = (totalMinutes % 60).toInt(),
    )
}

private const val MINUTES_PER_DAY = 24 * 60

/** "2 days, 3 hours and 5 minutes" in the app language; zero parts are left out. */
@Composable
fun timeUntilText(until: TimeUntil): String {
    if (until.isUnderAMinute) return stringResource(R.string.time_until_under_minute)
    val parts = buildList {
        if (until.days > 0) add(pluralStringResource(R.plurals.duration_days, until.days, until.days))
        if (until.hours > 0) add(pluralStringResource(R.plurals.duration_hours, until.hours, until.hours))
        if (until.minutes > 0) add(pluralStringResource(R.plurals.duration_minutes, until.minutes, until.minutes))
    }
    // ICU joins the parts with the locale's own words ("and", "e").
    return ListFormatter.getInstance(currentLocale()).format(parts)
}
