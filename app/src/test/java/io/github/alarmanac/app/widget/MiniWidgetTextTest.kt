package io.github.alarmanac.app.widget

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MiniWidgetTextTest {

    // A Sunday.
    private val today = LocalDate.of(2026, 12, 20)
    private val zone = ZoneId.of("Europe/Rome")
    private val italian = Locale.ITALIAN

    private fun text(ring: ZonedDateTime?) = miniWidgetText(
        today = today,
        ring = ring,
        none = "--:--",
        time = { it.format(DateTimeFormatter.ofPattern("H:mm")) },
        weekday = { it.getDisplayName(TextStyle.SHORT_STANDALONE, italian).replaceFirstChar { c -> c.titlecase(italian) } },
        date = { it.format(DateTimeFormatter.ofPattern("d MMM", italian)) },
    )

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(date, LocalTime.of(hour, minute), zone)

    @Test
    fun noAlarmShowsDashes() {
        assertEquals(MiniWidgetText(null, "--:--"), text(null))
    }

    @Test
    fun todayAndTomorrowShowOnlyTheTime() {
        assertEquals(MiniWidgetText(null, "23:30"), text(at(today, 23, 30)))
        assertEquals(MiniWidgetText(null, "7:00"), text(at(today.plusDays(1), 7)))
    }

    @Test
    fun laterThisWeekShowsTheShortWeekdayAbove() {
        // Wednesday.
        assertEquals(MiniWidgetText("Mer", "7:00"), text(at(today.plusDays(3), 7)))
        // Saturday, the last day before the weekday name would repeat today's.
        assertEquals(MiniWidgetText("Sab", "7:00"), text(at(today.plusDays(6), 7)))
    }

    @Test
    fun aWeekOrMoreAheadShowsTheDate() {
        assertEquals(MiniWidgetText("27 dic", "7:00"), text(at(today.plusDays(7), 7)))
    }

    @Test
    fun the24HourPatternLosesTheLeadingZero() {
        assertEquals("H:mm", withoutLeadingZero("HH:mm"))
        assertEquals("H.mm", withoutLeadingZero("HH.mm"))
        assertEquals("h:mm a", withoutLeadingZero("h:mm a"))
    }
}
