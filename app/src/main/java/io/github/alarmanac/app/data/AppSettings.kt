package io.github.alarmanac.app.data

/** How times are shown: like the phone, or always 12-hour or 24-hour. */
enum class TimeFormat { SYSTEM, H12, H24 }

/** App theme: like the phone, or always light or dark. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** How fast the briefing is read; [factor] is the text-to-speech rate (1 = normal). */
enum class SpeechRate(val factor: Float) { SLOW(0.8f), NORMAL(1.0f), FAST(1.25f) }

/**
 * The app options chosen on the Options screen.
 *
 * @property excludedCalendarIds calendars ([android.provider.CalendarContract.Calendars]
 *   `_ID`) that the briefing does not read. Excluded rather than included ones are
 *   stored, so that a calendar added later is read until the user turns it off.
 * @property upcomingNoticeMinutes minutes before a ring at which the upcoming-alarm
 *   notification (with "Skip") is shown; 0 = off. One of [io.github.alarmanac.app.alarm.UPCOMING_NOTICE_CHOICES].
 * @property ttsEngine package name of the text-to-speech engine for the briefing; null =
 *   the system default. An engine that is no longer installed falls back to the default.
 * @property ttsVoice name of the chosen voice of [ttsEngine]; null = picked automatically.
 *   Only offline voices are used, whatever is stored here.
 */
data class AppSettings(
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val excludedCalendarIds: Set<Long> = emptySet(),
    val upcomingNoticeMinutes: Int = io.github.alarmanac.app.alarm.DEFAULT_UPCOMING_NOTICE_MINUTES,
    val ttsEngine: String? = null,
    val ttsVoice: String? = null,
    val speechRate: SpeechRate = SpeechRate.NORMAL,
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
