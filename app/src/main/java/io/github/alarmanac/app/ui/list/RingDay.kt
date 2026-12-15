package io.github.alarmanac.app.ui.list

import java.time.LocalDate

/** The day of a ring as the list shows it: today, tomorrow or a date. */
sealed interface RingDay {
    data object Today : RingDay
    data object Tomorrow : RingDay
    data class Date(val date: LocalDate) : RingDay
}

/** Which [RingDay] a ring on [ring] is, seen from [today]. */
fun ringDay(today: LocalDate, ring: LocalDate): RingDay = when (ring) {
    today -> RingDay.Today
    today.plusDays(1) -> RingDay.Tomorrow
    else -> RingDay.Date(ring)
}
