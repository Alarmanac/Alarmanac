package io.github.alarmanac.app.data

/** How times are shown: like the phone, or always 12-hour or 24-hour. */
enum class TimeFormat { SYSTEM, H12, H24 }

/** App theme: like the phone, or always light or dark. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * The app options chosen on the Options screen.
 *
 * @property excludedCalendarIds calendars ([android.provider.CalendarContract.Calendars]
 *   `_ID`) that the briefing does not read. Excluded rather than included ones are
 *   stored, so that a calendar added later is read until the user turns it off.
 */
data class AppSettings(
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val excludedCalendarIds: Set<Long> = emptySet(),
)

/** Whether times use the 24-hour clock, given the phone's own 12/24-hour setting. */
fun TimeFormat.use24Hour(system24Hour: Boolean): Boolean = when (this) {
    TimeFormat.SYSTEM -> system24Hour
    TimeFormat.H12 -> false
    TimeFormat.H24 -> true
}

/** Whether the dark theme is used, given the phone's own dark-theme setting. */
fun ThemeMode.useDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
