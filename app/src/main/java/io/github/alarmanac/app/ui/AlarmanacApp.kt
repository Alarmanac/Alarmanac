package io.github.alarmanac.app.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import io.github.alarmanac.app.BuildConfig
import io.github.alarmanac.app.R
import io.github.alarmanac.app.crash.CrashReport
import io.github.alarmanac.app.crash.CrashReportStore
import io.github.alarmanac.app.crash.sendCrashReportByEmail
import io.github.alarmanac.app.crash.sendCrashReportOnGitHub
import io.github.alarmanac.app.crash.toText
import io.github.alarmanac.app.data.NEW_ALARM_ID
import io.github.alarmanac.app.ui.info.ChangelogScreen
import io.github.alarmanac.app.ui.info.InfoScreen
import io.github.alarmanac.app.ui.info.Links
import io.github.alarmanac.app.ui.info.bugReportUrl
import io.github.alarmanac.app.ui.info.currentBugReportInfo
import io.github.alarmanac.app.ui.info.openContactEmail
import io.github.alarmanac.app.ui.info.openInBrowser
import io.github.alarmanac.app.ui.options.CalendarsScreen
import io.github.alarmanac.app.ui.options.OptionsScreen
import io.github.alarmanac.app.ui.options.OptionsViewModel
import io.github.alarmanac.app.ui.options.VoiceActions
import io.github.alarmanac.app.ui.options.VoiceOptionsViewModel
import io.github.alarmanac.app.ui.options.openEnginePage
import io.github.alarmanac.app.ui.options.openVoiceDownload
import androidx.compose.ui.platform.LocalConfiguration
import io.github.alarmanac.app.ui.edit.AlarmEditScreen
import io.github.alarmanac.app.ui.edit.AlarmEditViewModel
import io.github.alarmanac.app.ui.list.AlarmListScreen
import io.github.alarmanac.app.ui.list.AlarmListViewModel
import io.github.alarmanac.app.ui.list.SelectionActions
import io.github.alarmanac.app.ui.list.openSettingsFor
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Page { LIST, OPTIONS, CALENDARS, INFO, CHANGELOG }

/** Explains what "Report a bug" does before leaving the app. */
@Composable
private fun BugReportDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bug_report_title)) },
        text = { Text(stringResource(R.string.bug_report_text)) },
        confirmButton = { TextButton(onClick = onContinue) { Text(stringResource(R.string.bug_report_continue)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/**
 * Root composable. Switches between the list and the edit screen with plain state
 * instead of a navigation library (only a few screens).
 */
@Composable
fun AlarmanacApp() {
    // Id of the alarm being edited (NEW_ALARM_ID for a new one), or null when showing the list.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Incremented each time the edit screen opens, so every edit session gets a fresh
    // ViewModel (which still survives screen rotation). Finished sessions keep a small
    // idle ViewModel until the activity is destroyed; acceptable for the MVP.
    var editSession by rememberSaveable { mutableIntStateOf(0) }
    // Next ring of the alarm the edit screen just saved (epoch millis), handed to the list
    // for its "Alarm in …" message. Millis, because rememberSaveable can store a Long.
    var savedRingAt by rememberSaveable { mutableStateOf<Long?>(null) }

    fun openEditor(id: Long) {
        editSession++
        editingId = id
    }

    // Asked when an alarm is enabled or saved (saving always enables it).
    val requestNotificationPermission = rememberNotificationPermissionRequest()

    // Set by the edit screen while it is shown; receives the calendar permission result.
    var onCalendarResult by remember { mutableStateOf<(Boolean) -> Unit>({}) }
    val requestCalendarPermission = rememberCalendarPermissionRequest { granted -> onCalendarResult(granted) }

    // Secondary screen opened from the list's ⋮ menu.
    var page by rememberSaveable { mutableStateOf(Page.LIST) }
    // Options was opened from the voice warning: it scrolls to the voice section.
    var optionsAtVoice by rememberSaveable { mutableStateOf(false) }
    var showBugReportDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    // A report saved when the app last closed because of an error (see CrashRecorder).
    val crashStore = remember { CrashReportStore.forApp(context) }
    var crashReport by remember { mutableStateOf<CrashReport?>(null) }
    LaunchedEffect(crashStore) { crashReport = withContext(Dispatchers.IO) { crashStore.readFresh() } }
    crashReport?.let { report ->
        fun done() {
            crashStore.delete()
            crashReport = null
        }
        CrashReportDialog(
            reportText = report.toText(),
            // Without a mail app the report stays, so it can still go to GitHub.
            onEmail = { if (sendCrashReportByEmail(context, report)) done() },
            onGitHub = {
                sendCrashReportOnGitHub(context, report)
                done()
            },
            onNoThanks = { done() },
        )
    }

    if (showBugReportDialog) {
        BugReportDialog(
            onContinue = {
                showBugReportDialog = false
                openInBrowser(context, bugReportUrl(currentBugReportInfo(context)))
            },
            onDismiss = { showBugReportDialog = false },
        )
    }

    val id = editingId
    if (id == null && (page == Page.OPTIONS || page == Page.CALENDARS)) {
        // Both pages share one OptionsViewModel (it lives as long as the activity).
        val optionsViewModel: OptionsViewModel = viewModel(factory = OptionsViewModel.Factory)
        val settings by optionsViewModel.settings.collectAsStateWithLifecycle()
        val calendars by optionsViewModel.calendars.collectAsStateWithLifecycle()
        // Also after returning from the system settings, where access may have changed.
        LifecycleResumeEffect(optionsViewModel) {
            optionsViewModel.refreshCalendars()
            onPauseOrDispose {}
        }
        if (page == Page.OPTIONS) {
            val voiceViewModel: VoiceOptionsViewModel = viewModel(factory = VoiceOptionsViewModel.Factory)
            val voice by voiceViewModel.state.collectAsStateWithLifecycle()
            // Also after returning from a store or an engine's settings, where an engine
            // or a voice may have been installed. Leaving Options stops "Test the voice".
            LifecycleResumeEffect(voiceViewModel) {
                voiceViewModel.refresh()
                onPauseOrDispose { voiceViewModel.stopTest() }
            }
            OptionsScreen(
                voice = voice,
                voiceLanguage = LocalConfiguration.current.locales[0],
                voiceActions = VoiceActions(
                    onSelectEngine = voiceViewModel::selectEngine,
                    onSelectVoice = voiceViewModel::selectVoice,
                    onRateChange = voiceViewModel::setRate,
                    onTest = voiceViewModel::testVoice,
                    onDownloadVoices = { openVoiceDownload(context, voice.selectedEngine ?: voice.defaultEngine?.packageName) },
                    onOpenEnginePage = { openEnginePage(context, it) },
                ),
                settings = settings,
                onTimeFormatChange = optionsViewModel::setTimeFormat,
                onThemeModeChange = optionsViewModel::setThemeMode,
                onUpcomingNoticeChange = optionsViewModel::setUpcomingNoticeMinutes,
                calendars = calendars,
                onOpenCalendars = { page = Page.CALENDARS },
                onBack = { page = Page.LIST },
                scrollToVoice = optionsAtVoice,
                onScrolledToVoice = { optionsAtVoice = false },
            )
        } else {
            CalendarsScreen(
                state = calendars,
                excluded = settings?.excludedCalendarIds.orEmpty(),
                allCalendarsOff = optionsViewModel.allCalendarsOff,
                onCalendarReadChange = optionsViewModel::setCalendarRead,
                onRequestCalendarAccess = {
                    onCalendarResult = { granted -> if (granted) optionsViewModel.refreshCalendars() }
                    requestCalendarPermission()
                },
                onBack = { page = Page.OPTIONS },
            )
        }
    } else if (id == null && page == Page.INFO) {
        InfoScreen(
            versionName = BuildConfig.VERSION_NAME,
            onWhatsNew = { page = Page.CHANGELOG },
            onOpenRepository = { openInBrowser(context, Links.REPOSITORY) },
            onContact = { openContactEmail(context, BuildConfig.VERSION_NAME) },
            onBack = { page = Page.LIST },
        )
    } else if (id == null && page == Page.CHANGELOG) {
        ChangelogScreen(onBack = { page = Page.INFO }, onHome = { page = Page.LIST })
    } else if (id == null) {
        val listViewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.Factory)
        val uiState by listViewModel.uiState.collectAsStateWithLifecycle()
        val issues by listViewModel.issues.collectAsStateWithLifecycle()
        val voiceIssue by listViewModel.voiceIssue.collectAsStateWithLifecycle()
        val ringNotice by listViewModel.ringNotice.collectAsStateWithLifecycle()
        val deleted by listViewModel.deleted.collectAsStateWithLifecycle()
        LaunchedEffect(savedRingAt) {
            savedRingAt?.let { listViewModel.showRingNotice(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) }
            savedRingAt = null
        }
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
            onUndoSkip = listViewModel::undoSkip,
            issues = issues,
            onFixIssue = { openSettingsFor(context, it) },
            voiceIssue = voiceIssue,
            onFixVoice = {
                optionsAtVoice = true
                page = Page.OPTIONS
            },
            onOpenOptions = { page = Page.OPTIONS },
            onReportBug = { showBugReportDialog = true },
            onOpenInfo = { page = Page.INFO },
            ringNoticeAt = ringNotice,
            onRingNoticeShown = listViewModel::ringNoticeShown,
            selection = SelectionActions(
                onToggle = listViewModel::toggleSelection,
                onSelectAll = listViewModel::selectAll,
                onClear = listViewModel::clearSelection,
                onDelete = listViewModel::deleteSelected,
            ),
            deleted = deleted,
            onUndoDelete = listViewModel::undoDelete,
            onDeletedShown = listViewModel::deletedShown,
        )
    } else {
        val editViewModel: AlarmEditViewModel = viewModel(
            key = "edit-$editSession",
            factory = AlarmEditViewModel.factory(id),
        )
        val uiState by editViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(uiState.isFinished) {
            if (uiState.isFinished) {
                savedRingAt = uiState.savedNextRing?.toInstant()?.toEpochMilli()
                editingId = null
            }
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
            onRingtoneChange = editViewModel::setRingtone,
            onVolumeRampChange = editViewModel::setVolumeRamp,
            onVibrateChange = editViewModel::setVibrate,
            onColorChange = editViewModel::setColor,
            onSave = {
                requestNotificationPermission()
                editViewModel.save()
            },
            onDelete = editViewModel::delete,
            onBack = { editingId = null },
        )
    }
}
