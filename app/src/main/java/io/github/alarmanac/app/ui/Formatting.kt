package io.github.alarmanac.app.ui

import android.icu.text.ListFormatter
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.data.use24Hour
import io.github.alarmanac.app.ui.list.RepeatSummary
import io.github.alarmanac.app.ui.list.RingDay
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The app's current locale (follows the per-app language setting). */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** The time format chosen in the app options, provided by [AlarmanacContent]. */
val LocalTimeFormat = staticCompositionLocalOf { TimeFormat.SYSTEM }

/** Whether times use the 24-hour clock: the app option, or else the phone setting. */
@Composable
fun is24HourClock(): Boolean =
    LocalTimeFormat.current.use24Hour(DateFormat.is24HourFormat(LocalContext.current))

@Composable
fun firstDayOfWeek(): DayOfWeek = WeekFields.of(currentLocale()).firstDayOfWeek

/** Formats a time of day for the current locale and the user's 12/24-hour setting. */
@Composable
fun formatTime(hour: Int, minute: Int): String {
    val locale = currentLocale()
    val skeleton = if (is24HourClock()) "Hm" else "hm"
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
fun dayName(day: DayOfWeek, style: TextStyle): String = day.getDisplayName(style, currentLocale())

/** "Today", "Tomorrow" or a short date such as "Wed, Dec 17" (locale dependent). */
@Composable
fun ringDayText(day: RingDay): String = when (day) {
    RingDay.Today -> stringResource(R.string.day_today)
    RingDay.Tomorrow -> stringResource(R.string.day_tomorrow)
    is RingDay.Date -> {
        val locale = currentLocale()
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMM")
        day.date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

@Composable
fun repeatSummaryText(summary: RepeatSummary): String = when (summary) {
    RepeatSummary.Once -> stringResource(R.string.repeat_once)
    RepeatSummary.EveryDay -> stringResource(R.string.repeat_every_day)
    RepeatSummary.Weekdays -> stringResource(R.string.repeat_weekdays)
    RepeatSummary.Weekends -> stringResource(R.string.repeat_weekends)
    is RepeatSummary.Days -> {
        // ICU joins the names with the locale's own list separators.
        val locale = currentLocale()
        ListFormatter.getInstance(locale)
            .format(summary.days.map { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) })
    }
}
