package io.github.alarmanac.app.ui.list

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RingDayTest {

    private val today = LocalDate.of(2026, 12, 31)

    @Test
    fun todayTomorrowAndLater() {
        assertEquals(RingDay.Today, ringDay(today, today))
        assertEquals(RingDay.Tomorrow, ringDay(today, LocalDate.of(2027, 1, 1)))
        assertEquals(RingDay.Date(LocalDate.of(2027, 1, 2)), ringDay(today, LocalDate.of(2027, 1, 2)))
    }
}
