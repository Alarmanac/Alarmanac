package io.github.alarmanac.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alarmanac.app.data.NEW_ALARM_ID
import io.github.alarmanac.app.ui.edit.AlarmEditScreen
import io.github.alarmanac.app.ui.edit.AlarmEditViewModel
import io.github.alarmanac.app.ui.list.AlarmListScreen
import io.github.alarmanac.app.ui.list.AlarmListViewModel
import io.github.alarmanac.app.ui.list.openSettingsFor

/**
 * Root composable. Switches between the list and the edit screen with plain state
 * instead of a navigation library (two screens only, see docs/MVP_PLAN.md).
 */
@Composable
fun AlarmanacApp() {
    // Id of the alarm being edited (NEW_ALARM_ID for a new one), or null when showing the list.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Incremented each time the edit screen opens, so every edit session gets a fresh
    // ViewModel (which still survives screen rotation). Finished sessions keep a small
    // idle ViewModel until the activity is destroyed; acceptable for the MVP.
    var editSession by rememberSaveable { mutableIntStateOf(0) }

    fun openEditor(id: Long) {
        editSession++
        editingId = id
    }

    // Asked when an alarm is enabled or saved (saving always enables it).
    val requestNotificationPermission = rememberNotificationPermissionRequest()

    // Set by the edit screen while it is shown; receives the calendar permission result.
    var onCalendarResult by remember { mutableStateOf<(Boolean) -> Unit>({}) }
    val requestCalendarPermission = rememberCalendarPermissionRequest { granted -> onCalendarResult(granted) }

    val id = editingId
    if (id == null) {
        val listViewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.Factory)
        val uiState by listViewModel.uiState.collectAsStateWithLifecycle()
        val issues by listViewModel.issues.collectAsStateWithLifecycle()
        val context = LocalContext.current
        // Permissions can change in Settings while the app is in the background.
        LifecycleResumeEffect(listViewModel) {
            listViewModel.refreshIssues()
            onPauseOrDispose {}
        }
        AlarmListScreen(
            uiState = uiState,
            onAddAlarm = { openEditor(NEW_ALARM_ID) },
            onAlarmClick = ::openEditor,
            onEnabledChange = { alarmId, enabled ->
                if (enabled) requestNotificationPermission()
                listViewModel.setEnabled(alarmId, enabled)
            },
            issues = issues,
            onFixIssue = { openSettingsFor(context, it) },
        )
    } else {
        val editViewModel: AlarmEditViewModel = viewModel(
            key = "edit-$editSession",
            factory = AlarmEditViewModel.factory(id),
        )
        val uiState by editViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(uiState.isFinished) {
            if (uiState.isFinished) editingId = null
        }
        AlarmEditScreen(
            uiState = uiState,
            onTimeChange = editViewModel::setTime,
            onToggleDay = editViewModel::toggleDay,
            onLabelChange = editViewModel::setLabel,
            onReadBriefingChange = { enabled ->
                if (enabled) {
                    // The switch turns on only once calendar access is allowed.
                    onCalendarResult = editViewModel::setReadBriefing
                    requestCalendarPermission()
                } else {
                    editViewModel.setReadBriefing(false)
                }
            },
            onPreviewBriefing = editViewModel::previewBriefing,
            onClosePreview = editViewModel::closeBriefingPreview,
            onSave = {
                requestNotificationPermission()
                editViewModel.save()
            },
            onDelete = editViewModel::delete,
            onBack = { editingId = null },
        )
    }
}
