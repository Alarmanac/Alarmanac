package io.github.alarmanac.app.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.alarm.RingtoneTitles
import io.github.alarmanac.app.alarm.SystemRingtoneTitles
import io.github.alarmanac.app.alarm.nextTrigger
import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.NEW_ALARM_ID
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult
import io.github.alarmanac.app.speech.TtsBriefingSpeaker
import java.time.DayOfWeek
import java.time.ZonedDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlarmEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = 0,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val label: String = "",
    val readBriefing: Boolean = false,
    /** The alarm's sound, or null for the default alarm sound. */
    val ringtoneUri: String? = null,
    /** Name of [ringtoneUri]; null if the sound is no longer available (or not yet checked). */
    val ringtoneTitle: String? = null,
    /** False while [ringtoneTitle] is being read. */
    val ringtoneChecked: Boolean = true,
    /** Seconds over which the alarm sound grows to full volume; 0 = off. */
    val volumeRampSeconds: Int = 0,
    /** Whether the phone vibrates while the alarm rings. */
    val vibrate: Boolean = true,
    /** Color shown in the list and on the ring screen; null for none. */
    val color: AlarmColor? = null,
    /** Debug-only briefing preview: shown or not, and its text (null without calendar access). */
    val showBriefingPreview: Boolean = false,
    val briefingPreview: String? = null,
    /** When the alarm just saved will ring next; set together with [isFinished] after saving. */
    val savedNextRing: ZonedDateTime? = null,
    /** True once the alarm was saved or deleted, or could not be found: the screen should close. */
    val isFinished: Boolean = false,
)

/** Time shown when creating a new alarm. */
const val DEFAULT_HOUR = 7

/**
 * Holds the form state for creating ([NEW_ALARM_ID]) or editing one alarm.
 */
class AlarmEditViewModel(
    private val repository: AlarmRepository,
    private val alarmId: Long,
    private val speaker: BriefingSpeaker = BriefingSpeaker { SpeechResult.FAILED },
    private val ringtoneTitles: RingtoneTitles = RingtoneTitles { null },
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
    // Last, so that tests can pass it as a trailing lambda.
    private val briefingSource: BriefingSource = BriefingSource { null },
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmEditUiState())
    val uiState: StateFlow<AlarmEditUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null
    private var titleJob: Job? = null

    init {
        if (alarmId == NEW_ALARM_ID) {
            _uiState.update { it.copy(isLoading = false) }
        } else {
            viewModelScope.launch {
                val alarm = repository.get(alarmId)
                _uiState.value = alarm?.toUiState() ?: AlarmEditUiState(isLoading = false, isFinished = true)
                alarm?.ringtoneUri?.let(::loadRingtoneTitle)
            }
        }
    }

    fun setTime(hour: Int, minute: Int) = _uiState.update { it.copy(hour = hour, minute = minute) }

    fun toggleDay(day: DayOfWeek) = _uiState.update {
        it.copy(repeatDays = if (day in it.repeatDays) it.repeatDays - day else it.repeatDays + day)
    }

    fun setLabel(label: String) = _uiState.update { it.copy(label = label) }

    fun setReadBriefing(enabled: Boolean) = _uiState.update { it.copy(readBriefing = enabled) }

    fun setVolumeRamp(seconds: Int) = _uiState.update { it.copy(volumeRampSeconds = seconds.coerceAtLeast(0)) }

    fun setVibrate(enabled: Boolean) = _uiState.update { it.copy(vibrate = enabled) }

    fun setColor(color: AlarmColor?) = _uiState.update { it.copy(color = color) }

    /** Sets the alarm's sound; null means the device's default alarm sound. */
    fun setRingtone(uri: String?) {
        titleJob?.cancel()
        _uiState.update { it.copy(ringtoneUri = uri, ringtoneTitle = null, ringtoneChecked = uri == null) }
        if (uri != null) loadRingtoneTitle(uri)
    }

    private fun loadRingtoneTitle(uri: String) {
        titleJob?.cancel()
        titleJob = viewModelScope.launch {
            val title = ringtoneTitles.title(uri)
            _uiState.update { if (it.ringtoneUri == uri) it.copy(ringtoneTitle = title, ringtoneChecked = true) else it }
        }
    }

    /** Builds today's briefing, shows it and reads it aloud (debug builds only). */
    fun previewBriefing() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val briefing = briefingSource.todaysBriefing()
            // The dialog shows one event per line; the voice reads the same sentences as at an alarm.
            _uiState.update { it.copy(showBriefingPreview = true, briefingPreview = briefing?.display) }
            if (briefing != null) speaker.speak(briefing.spoken)
        }
    }

    /** Closes the preview and stops reading it. */
    fun closeBriefingPreview() {
        previewJob?.cancel()
        previewJob = null
        _uiState.update { it.copy(showBriefingPreview = false, briefingPreview = null) }
    }

    /** Saves the alarm. Saving always enables it and clears any pending snooze. */
    fun save() {
        val state = _uiState.value
        if (state.isLoading || state.isFinished) return
        viewModelScope.launch {
            val alarm = Alarm(
                id = alarmId,
                hour = state.hour,
                minute = state.minute,
                repeatDays = state.repeatDays,
                enabled = true,
                label = state.label.trim(),
                readBriefing = state.readBriefing,
                snoozedUntil = null,
                ringtoneUri = state.ringtoneUri,
                volumeRampSeconds = state.volumeRampSeconds,
                vibrate = state.vibrate,
                color = state.color,
            )
            repository.save(alarm)
            _uiState.update { it.copy(isFinished = true, savedNextRing = nextTrigger(alarm, now())) }
        }
    }

    fun delete() {
        if (alarmId == NEW_ALARM_ID || _uiState.value.isFinished) return
        viewModelScope.launch {
            repository.delete(alarmId)
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    private fun Alarm.toUiState() = AlarmEditUiState(
        isLoading = false,
        isNew = false,
        hour = hour,
        minute = minute,
        repeatDays = repeatDays,
        label = label,
        readBriefing = readBriefing,
        ringtoneUri = ringtoneUri,
        ringtoneChecked = ringtoneUri == null,
        volumeRampSeconds = volumeRampSeconds,
        vibrate = vibrate,
        color = color,
    )

    companion object {
        fun factory(alarmId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                AlarmEditViewModel(
                    app.alarmRepository,
                    alarmId,
                    speaker = TtsBriefingSpeaker(app),
                    ringtoneTitles = SystemRingtoneTitles(app),
                    briefingSource = app.briefingSource,
                )
            }
        }
    }
}
