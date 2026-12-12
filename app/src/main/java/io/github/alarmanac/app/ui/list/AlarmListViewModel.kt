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
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlarmListUiState(
    val alarms: List<Alarm> = emptyList(),
    val isLoading: Boolean = true,
)

class AlarmListViewModel(
    private val repository: AlarmRepository,
    private val reliabilityChecker: ReliabilityChecker = ReliabilityChecker { emptyList() },
) : ViewModel() {

    val uiState: StateFlow<AlarmListUiState> = repository.alarms
        .map { AlarmListUiState(alarms = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AlarmListUiState())

    private val _issues = MutableStateFlow<List<ReliabilityIssue>>(emptyList())

    /** Settings that stop alarms from working properly; shown as banners. */
    val issues: StateFlow<List<ReliabilityIssue>> = _issues.asStateFlow()

    /** Reads the permission state again; called whenever the screen comes back to the front. */
    fun refreshIssues() {
        _issues.value = reliabilityChecker.currentIssues()
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(id, enabled) }
    }

    companion object {
        /** Keeps the database subscription alive across short gaps such as screen rotation. */
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                AlarmListViewModel(app.alarmRepository, SystemReliabilityChecker(app))
            }
        }
    }
}
