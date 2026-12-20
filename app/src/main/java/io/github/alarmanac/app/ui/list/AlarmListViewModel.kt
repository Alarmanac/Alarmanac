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
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.NEW_ALARM_ID
import io.github.alarmanac.app.speech.VoiceIssue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Emits once at once, then at the start of every minute of [now]'s clock. */
fun minuteTicks(now: () -> ZonedDateTime): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        val time = now()
        val nextMinute = time.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        delay(ChronoUnit.MILLIS.between(time, nextMinute).coerceAtLeast(1))
    }
}

/**
 * @property skipped for each alarm whose next ring was skipped (by id), the ring after it.
 * @property nextRings for each enabled alarm (by id), when it rings next.
 * @property now when this state was computed; refreshed every minute while the list is shown.
 * @property selected ids of the alarms selected with a long press; empty when not selecting.
 */
data class AlarmListUiState(
    val alarms: List<Alarm> = emptyList(),
    val isLoading: Boolean = true,
    val skipped: Map<Long, ZonedDateTime> = emptyMap(),
    val nextRings: Map<Long, ZonedDateTime> = emptyMap(),
    val now: ZonedDateTime? = null,
    val selected: Set<Long> = emptySet(),
) {
    /** Selection mode: taps select alarms instead of opening them, and switches are locked. */
    val isSelecting: Boolean get() = selected.isNotEmpty()

    /** Day of the next ring of each enabled one-time alarm (by id): repeating ones show their days. */
    val oneTimeDays: Map<Long, RingDay>
        get() = now?.let { time ->
            alarms.filter { !it.isRepeating }.mapNotNull { alarm ->
                nextRings[alarm.id]?.let { alarm.id to ringDay(time.toLocalDate(), it.toLocalDate()) }
            }.toMap()
        }.orEmpty()

    /** The earliest of [nextRings]: the alarm that rings first, or null if none is on. */
    val nextRing: ZonedDateTime? get() = nextRings.values.minOrNull()

    /**
     * Color of the alarm that rings at [nextRing], for the card at the top of the list.
     * If several alarms ring then, the first one in the list decides.
     */
    val nextRingColor: AlarmColor?
        get() = nextRing?.let { ring -> alarms.firstOrNull { nextRings[it.id] == ring }?.color }

    /** Day of [nextRing], for the card at the top of the list. */
    val nextRingDay: RingDay?
        get() = nextRing?.let { ring -> now?.let { ringDay(it.toLocalDate(), ring.toLocalDate()) } }
}

/**
 * A change made from the list to several alarms at once, offered back with "Undo" for a
 * few seconds. A class (not a plain list) so that two equal changes are still two
 * different messages.
 *
 * @property alarms for [Kind.DELETED] the deleted alarms, for [Kind.DUPLICATED] the new
 *   copies, for [Kind.SKIPPED] the alarms as they were before the skip.
 */
class UndoableChange(val kind: Kind, val alarms: List<Alarm>) {
    enum class Kind { DELETED, DUPLICATED, SKIPPED }
}

class AlarmListViewModel(
    private val repository: AlarmRepository,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
    /** Emits at the start of every minute, so the countdown and the days stay current. */
    ticks: Flow<Unit> = minuteTicks(now),
    /** Checks the briefing voice (it starts the speech engine, so it is slow). */
    private val voiceChecker: suspend () -> VoiceIssue? = { null },
    // Last, so that tests can pass it as a trailing lambda.
    private val reliabilityChecker: ReliabilityChecker = ReliabilityChecker { emptyList() },
) : ViewModel() {

    // Kept in the ViewModel, so the selection survives screen rotation.
    private val selection = MutableStateFlow<Set<Long>>(emptySet())

    // combine: a new state whenever the alarms or the selection change, or a minute starts.
    val uiState: StateFlow<AlarmListUiState> = combine(repository.alarms, ticks, selection) { alarms, _, selected ->
        val time = now()
        val ids = alarms.map { it.id }.toSet()
        AlarmListUiState(
            alarms = alarms,
            isLoading = false,
            skipped = alarms.mapNotNull { alarm -> nextRingAfterSkip(alarm, time)?.let { alarm.id to it } }.toMap(),
            nextRings = alarms.mapNotNull { alarm -> nextTrigger(alarm, time)?.let { alarm.id to it } }.toMap(),
            now = time,
            // An alarm deleted elsewhere (e.g. from its edit screen) drops out of the selection.
            selected = selected intersect ids,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AlarmListUiState())

    // Bumped by [refreshIssues], to check the voice again.
    private val voiceRefresh = MutableStateFlow(0)

    /**
     * A problem with the briefing voice, shown as a banner. Checked only while an enabled
     * alarm reads the briefing (the check starts the speech engine), and again whenever
     * that becomes true or the screen comes back to the front.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val voiceIssue: StateFlow<VoiceIssue?> =
        combine(
            repository.alarms.map { alarms -> alarms.any { it.enabled && it.readBriefing } }.distinctUntilChanged(),
            voiceRefresh,
        ) { needsVoice, _ -> needsVoice }
            .mapLatest { needsVoice -> if (needsVoice) voiceChecker() else null }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _issues = MutableStateFlow<List<ReliabilityIssue>>(emptyList())

    /** Settings that stop alarms from working properly; shown as banners. */
    val issues: StateFlow<List<ReliabilityIssue>> = _issues.asStateFlow()

    /** Reads the permission state again; called whenever the screen comes back to the front. */
    fun refreshIssues() {
        _issues.value = reliabilityChecker.currentIssues()
        voiceRefresh.update { it + 1 }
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

    /** Long press: selects the alarm, which starts selection mode, or toggles it. */
    fun toggleSelection(id: Long) {
        selection.update { if (id in it) it - id else it + id }
    }

    fun selectAll() {
        viewModelScope.launch {
            selection.value = repository.alarms.first().map { it.id }.toSet()
        }
    }

    /** Leaves selection mode (back arrow or the system Back). */
    fun clearSelection() {
        selection.value = emptySet()
    }

    private val _lastChange = MutableStateFlow<UndoableChange?>(null)

    /** The last change made to the selected alarms, offered back with "Undo" for a few seconds. */
    val lastChange: StateFlow<UndoableChange?> = _lastChange.asStateFlow()

    /** Deletes the selected alarms and leaves selection mode. Deleting cancels their system alarms. */
    fun deleteSelected() {
        val ids = selection.value
        if (ids.isEmpty()) return
        selection.value = emptySet()
        viewModelScope.launch {
            val alarms = ids.mapNotNull { repository.get(it) }
            alarms.forEach { repository.delete(it.id) }
            if (alarms.isNotEmpty()) _lastChange.value = UndoableChange(UndoableChange.Kind.DELETED, alarms)
        }
    }

    /**
     * Copies the selected alarms with all their settings and leaves selection mode. The
     * copies are off, so that two alarms do not ring at once until the user changes one;
     * a skipped or snoozed ring is not copied.
     */
    fun duplicateSelected() {
        val ids = selection.value
        if (ids.isEmpty()) return
        selection.value = emptySet()
        viewModelScope.launch {
            // In list order, so that the copies are made in the order the user sees.
            val originals = repository.alarms.first().filter { it.id in ids }
            val copies = originals.map { original ->
                val copy = original.copy(id = NEW_ALARM_ID, enabled = false, skippedUntil = null, snoozedUntil = null)
                copy.copy(id = repository.save(copy))
            }
            if (copies.isNotEmpty()) _lastChange.value = UndoableChange(UndoableChange.Kind.DUPLICATED, copies)
        }
    }

    /**
     * Skips the next ring of the selected alarms that are on, as "Skip" in the upcoming-alarm
     * notification does: a repeating alarm skips that ring only, a one-time alarm is turned
     * off. Alarms that are off are left as they are. Leaves selection mode.
     */
    fun skipNextSelected() {
        val ids = selection.value
        if (ids.isEmpty()) return
        selection.value = emptySet()
        viewModelScope.launch {
            val time = now()
            val skipped = mutableListOf<Alarm>()
            for (alarm in repository.alarms.first().filter { it.id in ids && it.enabled }) {
                val next = nextTrigger(alarm, time) ?: continue
                // Saving reschedules the alarm and its upcoming-alarm notification.
                if (alarm.isRepeating) {
                    repository.save(alarm.copy(skippedUntil = next.toInstant().toEpochMilli()))
                } else {
                    repository.setEnabled(alarm.id, false)
                }
                skipped += alarm
            }
            // An empty change tells the user that none of the selected alarms was on.
            _lastChange.value = UndoableChange(UndoableChange.Kind.SKIPPED, skipped)
        }
    }

    /**
     * Undoes [change]. Deleted alarms come back with the same settings, saved as new alarms
     * (new ids); copies are deleted; skipped alarms get their previous state back. Saving
     * schedules the alarms and their upcoming-alarm notifications again.
     */
    fun undo(change: UndoableChange) {
        _lastChange.value = null
        viewModelScope.launch {
            when (change.kind) {
                UndoableChange.Kind.DELETED -> change.alarms.forEach { repository.save(it.copy(id = NEW_ALARM_ID)) }
                UndoableChange.Kind.DUPLICATED -> change.alarms.forEach { repository.delete(it.id) }
                UndoableChange.Kind.SKIPPED -> change.alarms.forEach { repository.save(it) }
            }
        }
    }

    /** The message of [change] was shown, or its time ran out: Undo is no longer offered. */
    fun changeShown(change: UndoableChange) {
        // Only forget this change: a newer one may already be waiting.
        _lastChange.compareAndSet(change, null)
    }

    companion object {
        /** Keeps the database subscription alive across short gaps such as screen rotation. */
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                AlarmListViewModel(
                    app.alarmRepository,
                    reliabilityChecker = SystemReliabilityChecker(app),
                    voiceChecker = { app.checkVoice() },
                )
            }
        }
    }
}
