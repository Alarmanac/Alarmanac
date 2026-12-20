package io.github.alarmanac.app.ui.list

import io.github.alarmanac.app.speech.VoiceIssue
import io.github.alarmanac.app.alarm.ReliabilityIssue
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.data.FakeAlarmRepository
import io.github.alarmanac.app.ui.MainDispatcherRule
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AlarmListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialState_isLoading() {
        val viewModel = AlarmListViewModel(FakeAlarmRepository())
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun uiState_reflectsRepository() = runTest {
        val alarm = Alarm(id = 1, hour = 7, minute = 0)
        val viewModel = AlarmListViewModel(FakeAlarmRepository(listOf(alarm)))

        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(listOf(alarm), state.alarms)
    }

    @Test
    fun longPress_startsSelection_andTogglingTheLastOneOff_endsIt() = runTest {
        val viewModel = AlarmListViewModel(
            FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0), Alarm(id = 2, hour = 8, minute = 0))),
            ticks = flowOf(Unit),
        )
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.toggleSelection(1)
        viewModel.toggleSelection(2)
        assertEquals(setOf(1L, 2L), viewModel.uiState.first { it.selected.size == 2 }.selected)

        viewModel.toggleSelection(1)
        viewModel.toggleSelection(2)
        assertFalse(viewModel.uiState.first { it.selected.isEmpty() && !it.isLoading }.isSelecting)
    }

    @Test
    fun selectAll_selectsEveryAlarm_andClearSelectionLeaves() = runTest {
        val viewModel = AlarmListViewModel(
            FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0), Alarm(id = 2, hour = 8, minute = 0))),
            ticks = flowOf(Unit),
        )
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.toggleSelection(1)
        viewModel.selectAll()
        assertEquals(setOf(1L, 2L), viewModel.uiState.first { it.selected.size == 2 }.selected)

        viewModel.clearSelection()
        assertFalse(viewModel.uiState.first { it.selected.isEmpty() && !it.isLoading }.isSelecting)
    }

    @Test
    fun deleteSelected_deletesOnlyThem_andOffersUndo() = runTest {
        val kept = Alarm(id = 3, hour = 9, minute = 0)
        val repository = FakeAlarmRepository(
            listOf(Alarm(id = 1, hour = 7, minute = 0), Alarm(id = 2, hour = 8, minute = 0), kept),
        )
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))

        viewModel.toggleSelection(1)
        viewModel.toggleSelection(2)
        viewModel.deleteSelected()

        assertEquals(listOf(kept), repository.alarms.value)
        assertEquals(setOf(1L, 2L), viewModel.lastChange.value!!.alarms.map { it.id }.toSet())
        assertTrue(viewModel.uiState.first { !it.isLoading }.selected.isEmpty())
    }

    @Test
    fun undoDelete_bringsBackTheSameSettings() = runTest {
        val gym = Alarm(
            id = 1, hour = 6, minute = 45, repeatDays = setOf(MONDAY, THURSDAY), label = "Gym",
            readBriefing = true, ringtoneUri = "content://sound/1", volumeRampSeconds = 60, vibrate = false,
        )
        val repository = FakeAlarmRepository(listOf(gym))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))
        viewModel.toggleSelection(1)
        viewModel.deleteSelected()
        assertTrue(repository.alarms.value.isEmpty())

        viewModel.undo(viewModel.lastChange.value!!)

        // Saved again as a new alarm (saving schedules it): only the id may differ.
        val restored = repository.alarms.value.single()
        assertEquals(gym, restored.copy(id = gym.id))
        assertNull(viewModel.lastChange.value)
    }

    @Test
    fun deletedShown_forgetsOnlyThatDeletion() = runTest {
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0), Alarm(id = 2, hour = 8, minute = 0)))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))
        viewModel.toggleSelection(1)
        viewModel.deleteSelected()
        val first = viewModel.lastChange.value!!
        viewModel.toggleSelection(2)
        viewModel.deleteSelected()
        val second = viewModel.lastChange.value!!

        viewModel.changeShown(first)
        assertEquals(second, viewModel.lastChange.value)
        viewModel.changeShown(second)
        assertNull(viewModel.lastChange.value)
    }

    @Test
    fun duplicateSelected_copiesEverything_butOffAndNotSkipped() = runTest {
        val gym = Alarm(
            id = 1, hour = 6, minute = 45, repeatDays = setOf(MONDAY, THURSDAY), label = "Gym",
            readBriefing = true, ringtoneUri = "content://sound/1", volumeRampSeconds = 60, vibrate = false,
            color = AlarmColor.PURPLE, skippedUntil = 123L, snoozedUntil = 456L,
        )
        val other = Alarm(id = 2, hour = 8, minute = 0)
        val repository = FakeAlarmRepository(listOf(gym, other))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))

        viewModel.toggleSelection(1)
        viewModel.duplicateSelected()

        val alarms = repository.alarms.value
        assertEquals(3, alarms.size)
        assertEquals(gym, alarms.first { it.id == 1L })
        val copy = alarms.single { it.id !in setOf(1L, 2L) }
        assertEquals(gym.copy(enabled = false, skippedUntil = null, snoozedUntil = null), copy.copy(id = gym.id))
        val change = viewModel.lastChange.value!!
        assertEquals(UndoableChange.Kind.DUPLICATED, change.kind)
        assertEquals(listOf(copy.id), change.alarms.map { it.id })
        assertTrue(viewModel.uiState.first { !it.isLoading }.selected.isEmpty())
    }

    @Test
    fun undoDuplicate_deletesOnlyTheCopies() = runTest {
        val original = Alarm(id = 1, hour = 7, minute = 0)
        val repository = FakeAlarmRepository(listOf(original))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))
        viewModel.toggleSelection(1)
        viewModel.duplicateSelected()
        assertEquals(2, repository.alarms.value.size)

        viewModel.undo(viewModel.lastChange.value!!)

        assertEquals(listOf(original), repository.alarms.value)
        assertNull(viewModel.lastChange.value)
    }

    @Test
    fun skipNextSelected_skipsRepeatingRing_turnsOneTimeOff_andLeavesOffAlarms() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        // Tuesday 15 December 2026, 22:00.
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        val weekdays = Alarm(id = 1, hour = 7, minute = 0, repeatDays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY))
        val once = Alarm(id = 2, hour = 23, minute = 0)
        val off = Alarm(id = 3, hour = 8, minute = 0, enabled = false)
        val repository = FakeAlarmRepository(listOf(weekdays, once, off))
        val viewModel = AlarmListViewModel(repository, now = { now }, ticks = flowOf(Unit))
        listOf(1L, 2L, 3L).forEach(viewModel::toggleSelection)

        viewModel.skipNextSelected()

        val wednesday7 = ZonedDateTime.of(2026, 12, 16, 7, 0, 0, 0, rome).toInstant().toEpochMilli()
        assertEquals(wednesday7, repository.get(1)!!.skippedUntil)
        assertFalse(repository.get(2)!!.enabled)
        assertEquals(off, repository.get(3))
        val change = viewModel.lastChange.value!!
        assertEquals(UndoableChange.Kind.SKIPPED, change.kind)
        assertEquals(listOf(weekdays, once), change.alarms)
        // The list shows the skip and the ring after it (Thursday).
        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 7, 0, 0, 0, rome),
            viewModel.uiState.first { !it.isLoading }.skipped[1L],
        )
    }

    @Test
    fun undoSkipNext_restoresThePreviousState() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        val weekdays = Alarm(id = 1, hour = 7, minute = 0, repeatDays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY))
        val once = Alarm(id = 2, hour = 23, minute = 0)
        val repository = FakeAlarmRepository(listOf(weekdays, once))
        val viewModel = AlarmListViewModel(repository, now = { now }, ticks = flowOf(Unit))
        viewModel.selectAll()
        viewModel.uiState.first { it.selected.size == 2 }
        viewModel.skipNextSelected()

        viewModel.undo(viewModel.lastChange.value!!)

        assertEquals(listOf(weekdays, once), repository.alarms.value)
    }

    @Test
    fun skipNextSelected_withOnlyOffAlarms_changesNothing_andSaysSo() = runTest {
        val off = Alarm(id = 1, hour = 7, minute = 0, enabled = false)
        val repository = FakeAlarmRepository(listOf(off))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))
        viewModel.toggleSelection(1)

        viewModel.skipNextSelected()

        assertEquals(listOf(off), repository.alarms.value)
        val change = viewModel.lastChange.value!!
        assertEquals(UndoableChange.Kind.SKIPPED, change.kind)
        assertTrue(change.alarms.isEmpty())
    }

    @Test
    fun setEnabled_updatesRepository() = runTest {
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0)))
        val viewModel = AlarmListViewModel(repository)

        viewModel.setEnabled(1, false)

        assertFalse(repository.get(1)!!.enabled)
    }

    @Test
    fun nextRing_isTheEarliestEnabledAlarm_andOneTimeAlarmsGetTheirDay() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        // Tuesday 2026-12-15, 22:00.
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        val alarms = listOf(
            Alarm(id = 1, hour = 23, minute = 0), // today
            Alarm(id = 2, hour = 7, minute = 0), // tomorrow
            Alarm(id = 3, hour = 6, minute = 0, enabled = false),
            Alarm(id = 4, hour = 8, minute = 0, repeatDays = setOf(FRIDAY)),
            Alarm(id = 5, hour = 23, minute = 30, snoozedUntil = null, skippedUntil = null),
        )
        val viewModel = AlarmListViewModel(FakeAlarmRepository(alarms), now = { now }, ticks = flowOf(Unit))

        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(ZonedDateTime.of(2026, 12, 15, 23, 0, 0, 0, rome), state.nextRing)
        assertEquals(RingDay.Today, state.nextRingDay)
        assertEquals(mapOf(1L to RingDay.Today, 2L to RingDay.Tomorrow, 5L to RingDay.Today), state.oneTimeDays)
    }

    @Test
    fun nextRingColor_isTheColorOfTheAlarmThatRingsFirst() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        suspend fun state(vararg alarms: Alarm) =
            AlarmListViewModel(FakeAlarmRepository(alarms.toList()), now = { now }, ticks = flowOf(Unit))
                .uiState.first { !it.isLoading }

        // The earlier alarm decides, wherever it is in the list; a disabled one never does.
        assertEquals(
            AlarmColor.BLUE,
            state(
                Alarm(id = 1, hour = 7, minute = 0, color = AlarmColor.RED),
                Alarm(id = 2, hour = 23, minute = 0, color = AlarmColor.BLUE),
                Alarm(id = 3, hour = 22, minute = 30, enabled = false, color = AlarmColor.PINK),
            ).nextRingColor,
        )
        // The first alarm that rings has no color: the card has none either.
        assertNull(
            state(
                Alarm(id = 1, hour = 23, minute = 0),
                Alarm(id = 2, hour = 23, minute = 30, color = AlarmColor.GREEN),
            ).nextRingColor,
        )
        // Two alarms at the same time: the first one in the list decides.
        assertEquals(
            AlarmColor.YELLOW,
            state(
                Alarm(id = 1, hour = 23, minute = 0, color = AlarmColor.YELLOW),
                Alarm(id = 2, hour = 23, minute = 0, color = AlarmColor.GREEN),
            ).nextRingColor,
        )
        assertNull(state(Alarm(id = 1, hour = 23, minute = 0, enabled = false, color = AlarmColor.RED)).nextRingColor)
    }

    @Test
    fun undoDelete_keepsTheColor() = runTest {
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0, color = AlarmColor.PURPLE)))
        val viewModel = AlarmListViewModel(repository, ticks = flowOf(Unit))
        val deleted = UndoableChange(UndoableChange.Kind.DELETED, listOf(repository.get(1)!!))
        repository.delete(1)

        viewModel.undo(deleted)

        assertEquals(listOf(AlarmColor.PURPLE), repository.alarms.first().map { it.color })
    }

    @Test
    fun noEnabledAlarm_hasNoNextRing() = runTest {
        val viewModel = AlarmListViewModel(
            FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0, enabled = false))),
            ticks = flowOf(Unit),
        )
        val state = viewModel.uiState.first { !it.isLoading }
        assertNull(state.nextRing)
        assertNull(state.nextRingDay)
    }

    @Test
    fun enabling_asksForTheRingNotice_disablingDoesNot() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0, enabled = false)))
        val viewModel = AlarmListViewModel(repository, now = { now })

        viewModel.setEnabled(1, true)
        assertEquals(ZonedDateTime.of(2026, 12, 16, 7, 0, 0, 0, rome), viewModel.ringNotice.value)

        viewModel.ringNoticeShown()
        viewModel.setEnabled(1, false)
        assertNull(viewModel.ringNotice.value)
    }

    @Test
    fun skippedRing_isListedWithTheFollowingRing_andUndoClearsIt() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        // Thursday 2026-12-10, 22:00; Friday 7:00 skipped, so the next ring is Monday.
        val now = ZonedDateTime.of(2026, 12, 10, 22, 0, 0, 0, rome)
        val friday = ZonedDateTime.of(2026, 12, 11, 7, 0, 0, 0, rome)
        val alarm = Alarm(
            id = 1, hour = 7, minute = 0,
            repeatDays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY),
            skippedUntil = friday.toInstant().toEpochMilli(),
        )
        val repository = FakeAlarmRepository(listOf(alarm, Alarm(id = 2, hour = 8, minute = 0)))
        val viewModel = AlarmListViewModel(repository, now = { now })

        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(mapOf(1L to ZonedDateTime.of(2026, 12, 14, 7, 0, 0, 0, rome)), state.skipped)

        viewModel.undoSkip(1)
        assertNull(repository.get(1)!!.skippedUntil)
    }

    @Test
    fun issues_emptyUntilRefreshed_thenFollowChecker() {
        var current = listOf(ReliabilityIssue.NOTIFICATIONS)
        val viewModel = AlarmListViewModel(FakeAlarmRepository()) { current }
        assertEquals(emptyList<ReliabilityIssue>(), viewModel.issues.value)

        viewModel.refreshIssues()
        assertEquals(listOf(ReliabilityIssue.NOTIFICATIONS), viewModel.issues.value)

        current = emptyList() // e.g. the user allowed notifications in Settings
        viewModel.refreshIssues()
        assertEquals(emptyList<ReliabilityIssue>(), viewModel.issues.value)
    }

    @Test
    fun voiceIssue_onlyWhileAnEnabledAlarmReadsTheBriefing() = runTest(UnconfinedTestDispatcher()) {
        val briefing = Alarm(id = 1, hour = 7, minute = 0, readBriefing = true)
        val repository = FakeAlarmRepository(listOf(briefing))
        var checks = 0
        val viewModel = AlarmListViewModel(repository, voiceChecker = { checks++; VoiceIssue.NO_VOICE })
        backgroundScope.launch { viewModel.voiceIssue.collect {} }

        assertEquals(VoiceIssue.NO_VOICE, viewModel.voiceIssue.value)
        viewModel.refreshIssues() // back to the front: checked again
        assertEquals(2, checks)

        repository.setEnabled(1, false) // the banner goes away with the alarm
        assertNull(viewModel.voiceIssue.value)

        viewModel.refreshIssues() // no alarm reads the briefing: the engine is not started
        assertEquals(2, checks)

        repository.setEnabled(1, true) // turned on again from the list: checked at once
        assertEquals(VoiceIssue.NO_VOICE, viewModel.voiceIssue.value)
        assertEquals(3, checks)
    }
}
