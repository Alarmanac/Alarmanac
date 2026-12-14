package io.github.alarmanac.app.ui.options

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.alarm.rescheduleAll
import io.github.alarmanac.app.calendar.CalendarReader
import io.github.alarmanac.app.calendar.DeviceCalendar
import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.data.ThemeMode
import io.github.alarmanac.app.data.TimeFormat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The device's calendars as the Options screen shows them. */
sealed interface CalendarsState {
    data object Loading : CalendarsState

    /** Calendar access is not allowed: the screen explains why it is needed. */
    data object NoAccess : CalendarsState

    data class Loaded(val calendars: List<DeviceCalendar>) : CalendarsState
}

/** Options screen: shows the stored app options and saves changes. */
class OptionsViewModel(
    private val repository: SettingsRepository,
    private val calendarReader: CalendarReader,
    /** Plans the upcoming-alarm notifications again after their lead time changes. */
    private val rescheduleAlarms: suspend () -> Unit = {},
) : ViewModel() {

    /** The current options, or null while they load. */
    val settings: StateFlow<AppSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _calendars = MutableStateFlow<CalendarsState>(CalendarsState.Loading)
    val calendars: StateFlow<CalendarsState> = _calendars.asStateFlow()

    // A one-off event, not state: the screen shows a message once when the user
    // unticks the last calendar, and not again when it is reopened.
    private val _allCalendarsOff = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val allCalendarsOff: SharedFlow<Unit> = _allCalendarsOff.asSharedFlow()

    fun setTimeFormat(format: TimeFormat) {
        viewModelScope.launch { repository.setTimeFormat(format) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setUpcomingNoticeMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setUpcomingNoticeMinutes(minutes)
            rescheduleAlarms()
        }
    }

    /**
     * Reads the calendar list again. Called whenever the screen comes to the front, so
     * that a permission granted or revoked in the system settings shows up.
     */
    fun refreshCalendars() {
        viewModelScope.launch {
            _calendars.value = calendarReader.calendars()
                ?.let { CalendarsState.Loaded(it) }
                ?: CalendarsState.NoAccess
        }
    }

    /** Turns the briefing on ([read] true) or off for one calendar. */
    fun setCalendarRead(calendarId: Long, read: Boolean) {
        val listed = (_calendars.value as? CalendarsState.Loaded)?.calendars ?: return
        viewModelScope.launch {
            val current = repository.settings.first().excludedCalendarIds
            val updated = updatedExclusions(current, listed.mapTo(mutableSetOf()) { it.id }, calendarId, read)
            repository.setExcludedCalendars(updated)
            if (!read && allCalendarsOff(listed, updated)) _allCalendarsOff.tryEmit(Unit)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                OptionsViewModel(app.settingsRepository, app.calendarReader) {
                    rescheduleAll(app.alarmRepository, app.alarmScheduler)
                }
            }
        }
    }
}

/**
 * The calendars to exclude after the user ticks ([read] true) or unticks [calendarId].
 * Ids that are no longer on the device ([listedIds]) are dropped at the same time, so
 * the stored set does not keep growing with calendars that were removed.
 */
fun updatedExclusions(current: Set<Long>, listedIds: Set<Long>, calendarId: Long, read: Boolean): Set<Long> {
    val stillListed = current intersect listedIds
    return if (read) stillListed - calendarId else stillListed + calendarId
}

/** True if there are calendars and the user turned all of them off. */
fun allCalendarsOff(calendars: List<DeviceCalendar>, excluded: Set<Long>): Boolean =
    calendars.isNotEmpty() && calendars.all { it.id in excluded }
