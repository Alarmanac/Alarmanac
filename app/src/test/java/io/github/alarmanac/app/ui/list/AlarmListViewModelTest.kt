package io.github.alarmanac.app.ui.list

import io.github.alarmanac.app.alarm.ReliabilityIssue
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.FakeAlarmRepository
import io.github.alarmanac.app.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun setEnabled_updatesRepository() = runTest {
        val repository = FakeAlarmRepository(listOf(Alarm(id = 1, hour = 7, minute = 0)))
        val viewModel = AlarmListViewModel(repository)

        viewModel.setEnabled(1, false)

        assertFalse(repository.get(1)!!.enabled)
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
}
