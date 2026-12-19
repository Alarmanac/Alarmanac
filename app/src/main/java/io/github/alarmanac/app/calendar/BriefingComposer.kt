package io.github.alarmanac.app.calendar

import java.time.LocalTime

/** The sentences of the briefing, in the app's language. Implemented with string resources. */
interface BriefingStrings {
    fun greeting(now: LocalTime): String
    fun noEvents(): String
    fun eventCount(count: Int): String
    fun allDay(title: String): String
    /**
     * @param clockHour the hour as shown in [time] (1-12 or 0-23): some languages change
     *   the words for 1 o'clock, for example Spanish "a la 1" but "a las 2".
     */
    fun at(time: String, clockHour: Int, title: String): String
    fun until(time: String, clockHour: Int, title: String): String
    fun more(count: Int): String
    fun untitled(): String
}

/** At most this many events are read out; the rest are only counted. */
const val MAX_BRIEFING_EVENTS = 10

/**
 * Today's briefing as sentences, grouped so it can be both spoken and shown.
 *
 * @property header greeting and event count (or "no events").
 * @property events one sentence per event.
 * @property footer "and N more", if some events were not listed.
 */
data class Briefing(
    val header: List<String>,
    val events: List<String> = emptyList(),
    val footer: List<String> = emptyList(),
) {
    /** The text read aloud: every sentence in order, separated by spaces. */
    val spoken: String get() = (header + events + footer).joinToString(" ")

    /** The text shown on screen: the header line, then one line per event, sections apart. */
    val display: String
        get() = listOf(header.joinToString(" "), events.joinToString("\n"), footer.joinToString(" "))
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
}

/**
 * Builds the spoken briefing for today.
 *
 * Rules: events that have already ended at [now] are left out; an event in progress is
 * read as "until <end>"; all-day events come first; after [MAX_BRIEFING_EVENTS] events
 * the rest are summarised as "and N more".
 *
 * @param formatTime formats a time for the current locale and 12/24-hour setting.
 * @param clockHour the hour as [formatTime] shows it (for example 1 for 13:00 on a 12-hour clock).
 */
fun composeBriefing(
    events: List<DayEvent>,
    now: LocalTime,
    strings: BriefingStrings,
    formatTime: (LocalTime) -> String,
    clockHour: (LocalTime) -> Int = { it.hour },
): String = briefingFor(events, now, strings, formatTime, clockHour).spoken

/** Same rules as [composeBriefing], keeping the sentences grouped in a [Briefing]. */
fun briefingFor(
    events: List<DayEvent>,
    now: LocalTime,
    strings: BriefingStrings,
    formatTime: (LocalTime) -> String,
    clockHour: (LocalTime) -> Int = { it.hour },
): Briefing {
    val remaining = events.filter { it.allDay || it.end == null || it.end > now }
    if (remaining.isEmpty()) return Briefing(header = listOf(strings.greeting(now), strings.noEvents()))
    val lines = remaining.take(MAX_BRIEFING_EVENTS).map { event ->
        val title = event.title.ifBlank { strings.untitled() }
        when {
            event.allDay -> strings.allDay(title)
            event.start != null && event.start > now -> strings.at(formatTime(event.start), clockHour(event.start), title)
            event.end != null -> strings.until(formatTime(event.end), clockHour(event.end), title)
            else -> strings.allDay(title) // Started earlier and lasts all day.
        }
    }
    return Briefing(
        header = listOf(strings.greeting(now), strings.eventCount(remaining.size)),
        events = lines,
        footer = if (remaining.size > MAX_BRIEFING_EVENTS) {
            listOf(strings.more(remaining.size - MAX_BRIEFING_EVENTS))
        } else {
            emptyList()
        },
    )
}
