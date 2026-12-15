package io.github.alarmanac.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.alarm.ReliabilityChecker
import io.github.alarmanac.app.alarm.ReliabilityIssue
import io.github.alarmanac.app.alarm.SystemReliabilityChecker
import io.github.alarmanac.app.alarm.nextRingAfterSkip
import io.github.alarmanac.app.alarm.nextTrigger
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * @property skipped for each alarm whose next ring was skipped (by id), the ring after it.
 */
data class AlarmListUiState(
    val alarms: List<Alarm> = emptyList(),
    val isLoading: Boolean = true,
    val skipped: Map<Long, ZonedDateTime> = emptyMap(),
)

class AlarmListViewModel(
    private val repository: AlarmRepository,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
    private val reliabilityChecker: ReliabilityChecker = ReliabilityChecker { emptyList() },
) : ViewModel() {

    val uiState: StateFlow<AlarmListUiState> = repository.alarms
        .map { alarms ->
            val time = now()
            AlarmListUiState(
                alarms = alarms,
                isLoading = false,
                skipped = alarms.mapNotNull { alarm -> nextRingAfterSkip(alarm, time)?.let { alarm.id to it } }.toMap(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AlarmListUiState())

    private val _issues = MutableStateFlow<List<ReliabilityIssue>>(emptyList())

    /** Settings that stop alarms from working properly; shown as banners. */
    val issues: StateFlow<List<ReliabilityIssue>> = _issues.asStateFlow()

    /** Reads the permission state again; called whenever the screen comes back to the front. */
    fun refreshIssues() {
        _issues.value = reliabilityChecker.currentIssues()
    }

    private val _ringNotice = MutableStateFlow<ZonedDateTime?>(null)

    /** When the alarm just saved or turned on will ring; shown once as "Alarm in …". */
    val ringNotice: StateFlow<ZonedDateTime?> = _ringNotice.asStateFlow()

    /** Asks for "Alarm in …" for a ring at [at] (e.g. after the edit screen saved an alarm). */
    fun showRingNotice(at: ZonedDateTime) {
        _ringNotice.value = at
    }

    /** The notice was shown (or replaced): forget it. */
    fun ringNoticeShown() {
        _ringNotice.value = null
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(id, enabled)
            if (enabled) repository.get(id)?.let { nextTrigger(it, now()) }?.let(::showRingNotice)
        }
    }

    /** Undoes "Skip": the skipped ring will sound again. Saving reschedules the alarm. */
    fun undoSkip(id: Long) {
        viewModelScope.launch {
            repository.get(id)?.let { repository.save(it.copy(skippedUntil = null)) }
        }
    }

    companion object {
        /** Keeps the database subscription alive across short gaps such as screen rotation. */
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                AlarmListViewModel(app.alarmRepository, reliabilityChecker = SystemReliabilityChecker(app))
            }
        }
    }
}
