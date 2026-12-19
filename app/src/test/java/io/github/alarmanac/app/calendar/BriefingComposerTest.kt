package io.github.alarmanac.app.calendar

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** English sentences as in res/values/strings.xml. */
private object EnglishStrings : BriefingStrings {
    override fun greeting(now: LocalTime) = when {
        now.hour < 12 -> "Good morning."
        now.hour < 18 -> "Good afternoon."
        else -> "Good evening."
    }
    override fun noEvents() = "You have no events today."
    override fun eventCount(count: Int) = if (count == 1) "Today you have 1 event." else "Today you have $count events."
    override fun allDay(title: String) = "All day: $title."
    override fun at(time: String, clockHour: Int, title: String) = "At $time, $title."
    override fun until(time: String, clockHour: Int, title: String) = "Until $time, $title."
    override fun more(count: Int) = if (count == 1) "And 1 more event." else "And $count more events."
    override fun untitled() = "an event without a title"
}

/** Italian sentences as in res/values-it/strings.xml. */
private object ItalianStrings : BriefingStrings {
    override fun greeting(now: LocalTime) = when {
        now.hour < 12 -> "Buongiorno."
        now.hour < 18 -> "Buon pomeriggio."
        else -> "Buonasera."
    }
    override fun noEvents() = "Oggi non hai impegni."
    override fun eventCount(count: Int) = if (count == 1) "Oggi hai 1 impegno." else "Oggi hai $count impegni."
    override fun allDay(title: String) = "Tutto il giorno: $title."
    override fun at(time: String, clockHour: Int, title: String) =
        if (clockHour == 1) "All'$time, $title." else "Alle $time, $title."
    override fun until(time: String, clockHour: Int, title: String) =
        if (clockHour == 1) "Fino all'$time, $title." else "Fino alle $time, $title."
    override fun more(count: Int) = if (count == 1) "E ancora 1 impegno." else "E ancora $count impegni."
    override fun untitled() = "un impegno senza titolo"
}

class BriefingComposerTest {

    private val h24: (LocalTime) -> String = { it.format(DateTimeFormatter.ofPattern("H:mm")) }
    private val h12: (LocalTime) -> String = { it.format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)) }
    private val morning = LocalTime.of(7, 0)

    private fun timed(title: String, start: Int, end: Int) =
        DayEvent(title, allDay = false, start = LocalTime.of(start, 0), end = LocalTime.of(end, 0))

    @Test
    fun noEvents() {
        assertEquals(
            "Good morning. You have no events today.",
            composeBriefing(emptyList(), morning, EnglishStrings, h24),
        )
    }

    @Test
    fun oneEvent_singular() {
        assertEquals(
            "Good morning. Today you have 1 event. At 9:00, Dentist.",
            composeBriefing(listOf(timed("Dentist", 9, 10)), morning, EnglishStrings, h24),
        )
    }

    @Test
    fun manyEvents_allDayFirstAsGiven() {
        val events = listOf(DayEvent("Birthday", allDay = true), timed("Dentist", 9, 10), timed("Gym", 20, 21))
        assertEquals(
            "Good morning. Today you have 3 events. All day: Birthday. At 9:00, Dentist. At 20:00, Gym.",
            composeBriefing(events, morning, EnglishStrings, h24),
        )
    }

    @Test
    fun endedEventsAreLeftOut_andInProgressIsReadAsUntil() {
        val events = listOf(timed("Breakfast", 8, 9), timed("Meeting", 9, 11), timed("Lunch", 13, 14))
        assertEquals(
            "Good morning. Today you have 2 events. Until 11:00, Meeting. At 13:00, Lunch.",
            composeBriefing(events, LocalTime.of(10, 0), EnglishStrings, h24),
        )
    }

    @Test
    fun allEventsEnded_saysNoEvents() {
        assertEquals(
            "Good afternoon. You have no events today.",
            composeBriefing(listOf(timed("Breakfast", 8, 9)), LocalTime.of(15, 0), EnglishStrings, h24),
        )
    }

    @Test
    fun eventFromYesterday_isReadAsUntil() {
        val night = DayEvent("Night shift", allDay = false, start = null, end = LocalTime.of(9, 0))
        assertEquals(
            "Good morning. Today you have 1 event. Until 9:00, Night shift.",
            composeBriefing(listOf(night), morning, EnglishStrings, h24),
        )
    }

    @Test
    fun eventLastingPastMidnight_isReadWithStartTime() {
        val party = DayEvent("Party", allDay = false, start = LocalTime.of(22, 0), end = null)
        assertEquals(
            "Good morning. Today you have 1 event. At 22:00, Party.",
            composeBriefing(listOf(party), morning, EnglishStrings, h24),
        )
    }

    @Test
    fun twelveHourClock() {
        assertEquals(
            "Good morning. Today you have 1 event. At 6:30 PM, Dentist.",
            composeBriefing(
                listOf(DayEvent("Dentist", false, LocalTime.of(18, 30), LocalTime.of(19, 0))),
                morning,
                EnglishStrings,
                h12,
            ),
        )
    }

    @Test
    fun italian() {
        val events = listOf(DayEvent("Compleanno", allDay = true), timed("Dentista", 18, 19))
        assertEquals(
            "Buongiorno. Oggi hai 2 impegni. Tutto il giorno: Compleanno. Alle 18:00, Dentista.",
            composeBriefing(events, morning, ItalianStrings, h24),
        )
        assertEquals(
            "Buonasera. Oggi hai 1 impegno. Fino alle 19:00, Dentista.",
            composeBriefing(listOf(timed("Dentista", 18, 19)), LocalTime.of(18, 30), ItalianStrings, h24),
        )
    }

    @Test
    fun blankTitle_isReadAsUntitled() {
        assertEquals(
            "Good morning. Today you have 1 event. At 9:00, an event without a title.",
            composeBriefing(listOf(timed("  ", 9, 10)), morning, EnglishStrings, h24),
        )
    }

    @Test
    fun moreThanTheCap_areCounted() {
        val events = (8..19).map { timed("E$it", it, it + 1) } // 12 events
        val text = composeBriefing(events, morning, EnglishStrings, h24)
        assertEquals(
            "Good morning. Today you have 12 events. " +
                (8..17).joinToString(" ") { "At $it:00, E$it." } +
                " And 2 more events.",
            text,
        )
    }

    @Test
    fun exactlyTheCap_hasNoMoreSentence() {
        val events = (8..17).map { timed("E$it", it, it + 1) }
        val text = composeBriefing(events, morning, EnglishStrings, h24)
        assertEquals(false, text.contains("more"))
    }

    @Test
    fun display_putsEachEventOnItsOwnLine() {
        val events = listOf(DayEvent("Trip", allDay = true), timed("Dentist", 9, 10))
        assertEquals(
            "Good morning. Today you have 2 events.\n\nAll day: Trip.\nAt 9:00, Dentist.",
            briefingFor(events, morning, EnglishStrings, h24).display,
        )
    }

    @Test
    fun display_withMoreThanTheCap_endsWithTheCount() {
        val events = (8..19).map { timed("E$it", it, it + 1) }
        val lines = briefingFor(events, morning, EnglishStrings, h24).display.lines()
        assertEquals("Good morning. Today you have 12 events.", lines.first())
        assertEquals(listOf("", "And 2 more events."), lines.takeLast(2))
        assertEquals(10, lines.count { it.startsWith("At ") })
    }

    @Test
    fun display_withoutEvents_isOneLine() {
        assertEquals(
            "Good morning. You have no events today.",
            briefingFor(emptyList(), morning, EnglishStrings, h24).display,
        )
    }

    @Test
    fun spoken_isTheSameAsComposeBriefing() {
        val events = listOf(DayEvent("Trip", allDay = true)) + (8..19).map { timed("E$it", it, it + 1) }
        assertEquals(
            composeBriefing(events, morning, EnglishStrings, h24),
            briefingFor(events, morning, EnglishStrings, h24).spoken,
        )
    }

    @Test
    fun clockHour_onA12HourClock_countsFrom1To12() {
        val hour = clockHourOf(use24Hour = false)
        assertEquals(listOf(12, 1, 11, 12, 1, 11), listOf(0, 1, 11, 12, 13, 23).map { hour(LocalTime.of(it, 0)) })
    }

    @Test
    fun clockHour_onA24HourClock_isTheHour() {
        val hour = clockHourOf(use24Hour = true)
        assertEquals(listOf(0, 1, 13, 23), listOf(0, 1, 13, 23).map { hour(LocalTime.of(it, 0)) })
    }

    @Test
    fun oneOClock_usesTheClockHour() {
        val events = listOf(timed("Pranzo", 13, 14), timed("Riunione", 15, 16))
        assertEquals(
            "Buongiorno. Oggi hai 2 impegni. Alle 13:00, Pranzo. Alle 15:00, Riunione.",
            composeBriefing(events, morning, ItalianStrings, h24, clockHourOf(use24Hour = true)),
        )
        assertEquals(
            "Buongiorno. Oggi hai 2 impegni. All'1:00 PM, Pranzo. Alle 3:00 PM, Riunione.",
            composeBriefing(events, morning, ItalianStrings, h12, clockHourOf(use24Hour = false)),
        )
    }
}
