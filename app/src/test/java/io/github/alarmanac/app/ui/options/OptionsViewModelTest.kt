package io.github.alarmanac.app.ui.options

import io.github.alarmanac.app.calendar.CalendarInstance
import io.github.alarmanac.app.calendar.CalendarReader
import io.github.alarmanac.app.calendar.DeviceCalendar
import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.data.SpeechRate
import io.github.alarmanac.app.data.ThemeMode
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.ui.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OptionsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val state = MutableStateFlow(initial)
        override val settings = state
        override suspend fun setTimeFormat(format: TimeFormat) = state.update { it.copy(timeFormat = format) }
        override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
        override suspend fun setExcludedCalendars(ids: Set<Long>) = state.update { it.copy(excludedCalendarIds = ids) }
        override suspend fun setUpcomingNoticeMinutes(minutes: Int) = state.update { it.copy(upcomingNoticeMinutes = minutes) }
        override suspend fun setTtsVoice(voice: String?) = state.update { it.copy(ttsVoice = voice) }
        override suspend fun setSpeechRate(rate: SpeechRate) = state.update { it.copy(speechRate = rate) }
    }

    private class FakeReader(private val calendars: List<DeviceCalendar>?) : CalendarReader {
        override suspend fun instancesAround(date: LocalDate): List<CalendarInstance>? = emptyList()
        override suspend fun calendars(): List<DeviceCalendar>? = calendars
    }

    private val work = DeviceCalendar(id = 1, name = "Work", account = "a", color = 0)
    private val home = DeviceCalendar(id = 2, name = "Home", account = "a", color = 0)

    @Test
    fun withoutAccess_showsNoAccess() {
        val viewModel = OptionsViewModel(FakeSettings(), FakeReader(null))
        viewModel.refreshCalendars()
        assertEquals(CalendarsState.NoAccess, viewModel.calendars.value)
    }

    @Test
    fun withAccess_listsCalendars() {
        val viewModel = OptionsViewModel(FakeSettings(), FakeReader(listOf(work, home)))
        viewModel.refreshCalendars()
        assertEquals(CalendarsState.Loaded(listOf(work, home)), viewModel.calendars.value)
    }

    @Test
    fun upcomingNoticeChange_isStoredThenAlarmsAreRescheduled() {
        val settings = FakeSettings()
        var seenWhenRescheduling: Int? = null
        val viewModel = OptionsViewModel(settings, FakeReader(null)) {
            seenWhenRescheduling = settings.state.value.upcomingNoticeMinutes
        }
        viewModel.setUpcomingNoticeMinutes(120)
        assertEquals(120, settings.state.value.upcomingNoticeMinutes)
        assertEquals(120, seenWhenRescheduling)
    }

    @Test
    fun confirmedExclusions_areStored() {
        val settings = FakeSettings()
        val viewModel = OptionsViewModel(settings, FakeReader(listOf(work, home)))
        viewModel.refreshCalendars()

        viewModel.setExcludedCalendars(setOf(work.id))
        assertEquals(setOf(work.id), settings.state.value.excludedCalendarIds)

        viewModel.setExcludedCalendars(emptySet())
        assertEquals(emptySet<Long>(), settings.state.value.excludedCalendarIds)
    }

    @Test
    fun confirm_dropsIdsOfCalendarsThatAreGone() {
        val settings = FakeSettings(AppSettings(excludedCalendarIds = setOf(99)))
        val viewModel = OptionsViewModel(settings, FakeReader(listOf(work, home)))
        viewModel.refreshCalendars()

        viewModel.setExcludedCalendars(setOf(99, home.id))

        assertEquals(setOf(home.id), settings.state.value.excludedCalendarIds)
    }

    @Test
    fun beforeTheListIsLoaded_changesAreIgnored() {
        val settings = FakeSettings()
        val viewModel = OptionsViewModel(settings, FakeReader(listOf(work)))
        viewModel.setExcludedCalendars(setOf(work.id))
        assertEquals(emptySet<Long>(), settings.state.value.excludedCalendarIds)
    }


    @Test
    fun allCalendarsOff_onlyWhenEveryListedCalendarIsExcluded() {
        assertTrue(allCalendarsOff(listOf(work, home), setOf(1, 2)))
        assertFalse(allCalendarsOff(listOf(work, home), setOf(1)))
        assertFalse(allCalendarsOff(emptyList(), emptySet()))
        // A stale id does not count as a listed calendar.
        assertFalse(allCalendarsOff(listOf(work), setOf(99)))
    }

    @Test
    fun updatedExclusions_addsRemovesAndPrunes() {
        assertEquals(setOf(1L), updatedExclusions(emptySet(), setOf(1, 2), 1, read = false))
        assertEquals(emptySet<Long>(), updatedExclusions(setOf(1), setOf(1, 2), 1, read = true))
        assertEquals(setOf(2L), updatedExclusions(setOf(7), setOf(1, 2), 2, read = false))
    }
}
