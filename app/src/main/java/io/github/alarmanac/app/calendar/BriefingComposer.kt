package io.github.alarmanac.app.calendar

import java.time.LocalTime

/** The sentences of the briefing, in the app's language. Implemented with string resources. */
interface BriefingStrings {
    fun greeting(now: LocalTime): String
    fun noEvents(): String
    fun eventCount(count: Int): String
    fun allDay(title: String): String
    fun at(time: String, title: String): String
    fun until(time: String, title: String): String
    fun more(count: Int): String
    fun untitled(): String
}

/** At most this many events are read out; the rest are only counted. */
const val MAX_BRIEFING_EVENTS = 10

/**
 * Builds the spoken briefing for today.
 *
 * Rules: events that have already ended at [now] are left out; an event in progress is
 * read as "until <end>"; all-day events come first; after [MAX_BRIEFING_EVENTS] events
 * the rest are summarised as "and N more".
 *
 * @param formatTime formats a time for the current locale and 12/24-hour setting.
 */
fun composeBriefing(
    events: List<DayEvent>,
    now: LocalTime,
    strings: BriefingStrings,
    formatTime: (LocalTime) -> String,
): String {
    val remaining = events.filter { it.allDay || it.end == null || it.end > now }
    val sentences = mutableListOf(strings.greeting(now))
    if (remaining.isEmpty()) {
        sentences += strings.noEvents()
    } else {
        sentences += strings.eventCount(remaining.size)
        remaining.take(MAX_BRIEFING_EVENTS).forEach { event ->
            val title = event.title.ifBlank { strings.untitled() }
            sentences += when {
                event.allDay -> strings.allDay(title)
                event.start != null && event.start > now -> strings.at(formatTime(event.start), title)
                event.end != null -> strings.until(formatTime(event.end), title)
                else -> strings.allDay(title) // Started earlier and lasts all day.
            }
        }
        if (remaining.size > MAX_BRIEFING_EVENTS) sentences += strings.more(remaining.size - MAX_BRIEFING_EVENTS)
    }
    return sentences.joinToString(" ")
}
