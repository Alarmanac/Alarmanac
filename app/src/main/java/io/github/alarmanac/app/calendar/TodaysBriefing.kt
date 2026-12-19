package io.github.alarmanac.app.calendar

import android.content.Context
import android.text.format.DateFormat
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.data.use24Hour
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Produces today's briefing. An interface so that tests can use a fake. */
fun interface BriefingSource {
    /** The briefing for now, or null if calendar access is not allowed. */
    suspend fun todaysBriefing(): Briefing?
}

/** [BriefingSource] that reads the device calendar and uses the app's string resources. */
class CalendarBriefingSource(
    context: Context,
    private val reader: CalendarReader,
    /** The time format chosen in the app options. */
    private val timeFormat: suspend () -> TimeFormat = { TimeFormat.SYSTEM },
    /** Calendars turned off in the app options. */
    private val excludedCalendars: suspend () -> Set<Long> = { emptySet() },
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) : BriefingSource {

    private val context = context.applicationContext

    override suspend fun todaysBriefing(): Briefing? = withContext(Dispatchers.IO) {
        val now = now()
        val instances = reader.instancesAround(now.toLocalDate()) ?: return@withContext null
        val format = timeFormat()
        briefingFor(
            events = eventsOn(instances.fromCalendarsToRead(excludedCalendars()), now.toLocalDate(), now.zone),
            now = now.toLocalTime(),
            strings = ResourceBriefingStrings(context),
            formatTime = timeFormatter(context, format),
            clockHour = clockHourOf(format.use24Hour(DateFormat.is24HourFormat(context))),
        )
    }
}

/** [BriefingStrings] backed by the strings.xml resources (follows the app language). */
class ResourceBriefingStrings(private val context: Context) : BriefingStrings {
    override fun greeting(now: LocalTime) = context.getString(
        when {
            now.hour < 12 -> R.string.briefing_greeting_morning
            now.hour < 18 -> R.string.briefing_greeting_afternoon
            else -> R.string.briefing_greeting_evening
        },
    )

    override fun noEvents() = context.getString(R.string.briefing_no_events)
    override fun eventCount(count: Int) =
        context.resources.getQuantityString(R.plurals.briefing_event_count, count, count)

    override fun allDay(title: String) = context.getString(R.string.briefing_all_day, title)
    override fun at(time: String, clockHour: Int, title: String) =
        context.resources.getQuantityString(R.plurals.briefing_at, clockHour, time, title)
    override fun until(time: String, clockHour: Int, title: String) =
        context.resources.getQuantityString(R.plurals.briefing_until, clockHour, time, title)
    override fun more(count: Int) = context.resources.getQuantityString(R.plurals.briefing_more, count, count)
    override fun untitled() = context.getString(R.string.briefing_untitled)
}

/** The hour as a clock shows it: 0-23, or 1-12 on a 12-hour clock (13:00 shows 1). */
fun clockHourOf(use24Hour: Boolean): (LocalTime) -> Int =
    if (use24Hour) { time -> time.hour } else { time -> (time.hour + 11) % 12 + 1 }

/** Formats times for the app's locale and the chosen (or system) 12/24-hour setting. */
fun timeFormatter(context: Context, timeFormat: TimeFormat): (LocalTime) -> String {
    val locale = context.resources.configuration.locales[0]
    val skeleton = if (timeFormat.use24Hour(DateFormat.is24HourFormat(context))) "Hm" else "hm"
    val formatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    return { it.format(formatter) }
}
