package io.github.alarmanac.app.ui.list

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.alarm.ReliabilityIssue
import io.github.alarmanac.app.speech.VoiceIssue
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.dayName
import io.github.alarmanac.app.ui.firstDayOfWeek
import io.github.alarmanac.app.ui.formatTime
import io.github.alarmanac.app.ui.info.AppLogo
import io.github.alarmanac.app.ui.repeatSummaryText
import io.github.alarmanac.app.ui.ringDayText
import io.github.alarmanac.app.ui.timeUntil
import io.github.alarmanac.app.ui.timeUntilText
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import io.github.alarmanac.app.ui.theme.tint
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.TextStyle
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Main screen: the list of alarms. Stateless: data comes from [uiState],
 * user actions go out through the lambdas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    uiState: AlarmListUiState,
    onAddAlarm: () -> Unit,
    onAlarmClick: (id: Long) -> Unit,
    onEnabledChange: (id: Long, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onUndoSkip: (id: Long) -> Unit = {},
    issues: List<ReliabilityIssue> = emptyList(),
    onFixIssue: (ReliabilityIssue) -> Unit = {},
    voiceIssue: VoiceIssue? = null,
    onFixVoice: () -> Unit = {},
    onOpenOptions: () -> Unit = {},
    onReportBug: () -> Unit = {},
    onOpenInfo: () -> Unit = {},
    ringNoticeAt: ZonedDateTime? = null,
    onRingNoticeShown: () -> Unit = {},
    selection: SelectionActions = SelectionActions(),
    lastChange: UndoableChange? = null,
    onUndo: (UndoableChange) -> Unit = {},
    onChangeShown: (UndoableChange) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    // System Back leaves selection mode instead of closing the app.
    BackHandler(enabled = uiState.isSelecting, onBack = selection.onClear)
    ChangeSnackbar(snackbarHostState, lastChange, onUndo, onChangeShown)
    val noticeText = ringNoticeAt?.let {
        stringResource(R.string.alarm_rings_in, timeUntilText(timeUntil(ZonedDateTime.now(it.zone), it)))
    }
    // Runs again whenever a new notice arrives; forgetting it only after it was shown
    // keeps it on screen (a null key would cancel the effect and hide the snackbar).
    LaunchedEffect(ringNoticeAt) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onRingNoticeShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (uiState.isSelecting) {
                SelectionTopBar(uiState.selected.size, selection)
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.alarm_list_title)) },
                    actions = { OverflowMenu(onOpenOptions, onReportBug, onOpenInfo) },
                )
            }
        },
        floatingActionButton = {
            if (!uiState.isSelecting) {
                FloatingActionButton(onClick = onAddAlarm) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.action_add_alarm),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
            issues.forEach { issue ->
                IssueBanner(
                    issue = issue,
                    onFix = { onFixIssue(issue) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
            }
            voiceIssue?.let { issue ->
                Banner(
                    text = voiceIssueText(issue),
                    action = stringResource(R.string.voice_section),
                    onAction = onFixVoice,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
            }
            AlarmListContent(uiState, innerPadding, onAddAlarm, onAlarmClick, onEnabledChange, onUndoSkip, selection)
        }
    }
}

/** What the user can do in selection mode (started with a long press on an alarm). */
data class SelectionActions(
    /** Selects or deselects one alarm; the first one starts selection mode. */
    val onToggle: (id: Long) -> Unit = {},
    val onSelectAll: () -> Unit = {},
    /** Leaves selection mode. */
    val onClear: () -> Unit = {},
    /** Deletes the selected alarms. */
    val onDelete: () -> Unit = {},
    /** Copies the selected alarms (the copies are off). */
    val onDuplicate: () -> Unit = {},
    /** Skips the next ring of the selected alarms that are on. */
    val onSkipNext: () -> Unit = {},
)

/** How long a message with Undo stays on screen, before accessibility adjustments. */
private const val UNDO_MILLIS = 5_000L

/**
 * "2 alarms deleted · Undo" (or duplicated, or skipped) at the bottom for 5 seconds.
 * Snackbar durations are fixed (4 or 10 seconds), so the snackbar is shown without a
 * limit and dismissed by a timer. A skip that changed nothing (no selected alarm was on)
 * says so, without Undo.
 */
@Composable
private fun ChangeSnackbar(
    hostState: SnackbarHostState,
    change: UndoableChange?,
    onUndo: (UndoableChange) -> Unit,
    onShown: (UndoableChange) -> Unit,
) {
    val count = change?.alarms?.size ?: 0
    val message = when {
        change == null -> ""
        change.kind == UndoableChange.Kind.SKIPPED && count == 0 -> stringResource(R.string.alarms_skip_none)
        else -> pluralStringResource(
            when (change.kind) {
                UndoableChange.Kind.DELETED -> R.plurals.alarms_deleted
                UndoableChange.Kind.DUPLICATED -> R.plurals.alarms_duplicated
                UndoableChange.Kind.SKIPPED -> R.plurals.alarms_skipped
            },
            count,
            count,
        )
    }
    val undoLabel = stringResource(R.string.action_undo).takeIf { count > 0 }
    // Users who need more time (an accessibility setting) get it, as with standard snackbars.
    val timeoutMillis = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        UNDO_MILLIS, containsIcons = false, containsText = true, containsControls = undoLabel != null,
    ) ?: UNDO_MILLIS
    LaunchedEffect(change) {
        if (change == null) return@LaunchedEffect
        // withTimeoutOrNull cancels showSnackbar after the timeout, which hides the snackbar.
        val result = withTimeoutOrNull(timeoutMillis) {
            hostState.showSnackbar(message, actionLabel = undoLabel, duration = SnackbarDuration.Indefinite)
        }
        if (result == SnackbarResult.ActionPerformed) onUndo(change) else onShown(change)
    }
}

/** Replaces the title bar in selection mode: ← to leave, the count, Select all, Delete and ⋮ (Duplicate, Skip next). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(count: Int, selection: SelectionActions) {
    TopAppBar(
        title = { Text(pluralStringResource(R.plurals.alarms_selected, count, count)) },
        navigationIcon = {
            IconButton(onClick = selection.onClear) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_close_selection),
                )
            }
        },
        actions = {
            IconButton(onClick = selection.onSelectAll) {
                Icon(
                    painter = painterResource(R.drawable.ic_select_all),
                    contentDescription = stringResource(R.string.action_select_all),
                )
            }
            IconButton(onClick = selection.onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.action_delete),
                )
            }
            MenuButton(
                listOf(
                    MenuEntry(R.string.action_duplicate, R.drawable.ic_content_copy, selection.onDuplicate),
                    MenuEntry(R.string.action_skip_next, R.drawable.ic_skip_next, selection.onSkipNext),
                ),
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}

/** The ⋮ button and its menu: Options, Report a bug, Info. */
@Composable
private fun OverflowMenu(onOpenOptions: () -> Unit, onReportBug: () -> Unit, onOpenInfo: () -> Unit) {
    MenuButton(
        listOf(
            MenuEntry(R.string.menu_options, R.drawable.ic_settings, onOpenOptions),
            MenuEntry(R.string.menu_report_bug, R.drawable.ic_bug_report, onReportBug),
            MenuEntry(R.string.menu_info, R.drawable.ic_info, onOpenInfo),
        ),
    )
}

/** One line of a ⋮ menu: its label, its icon and what it does. */
private class MenuEntry(@StringRes val label: Int, @DrawableRes val icon: Int, val action: () -> Unit)

/**
 * A ⋮ button with a menu of [items]: a rounded panel in the theme colors, each line with
 * an icon and a larger label, no dividers.
 */
@Composable
private fun MenuButton(items: List<MenuEntry>) {
    // `by remember { mutableStateOf(...) }`: state kept across recompositions; changing
    // it redraws the menu.
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.action_more_options),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(MENU_CORNER),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(stringResource(item.label), style = MaterialTheme.typography.titleMedium) },
                    leadingIcon = { Icon(painterResource(item.icon), contentDescription = null) },
                    onClick = {
                        expanded = false
                        item.action()
                    },
                    modifier = Modifier.heightIn(min = MENU_ITEM_HEIGHT),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.AlarmListContent(
    uiState: AlarmListUiState,
    innerPadding: PaddingValues,
    onAddAlarm: () -> Unit,
    onAlarmClick: (id: Long) -> Unit,
    onEnabledChange: (id: Long, enabled: Boolean) -> Unit,
    onUndoSkip: (id: Long) -> Unit,
    selection: SelectionActions,
) {
    when {
        uiState.isLoading -> Unit // Loading is near-instant; avoid flashing the empty state.
        uiState.alarms.isEmpty() -> EmptyAlarmList(
            onAddAlarm = onAddAlarm,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        )
        else -> LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                // Leave room so the FAB does not cover the last row's switch.
                bottom = innerPadding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val nextRing = uiState.nextRing
            val nextRingDay = uiState.nextRingDay
            val now = uiState.now
            if (nextRing != null && nextRingDay != null && now != null) {
                item(key = "next") { NextAlarmCard(nextRing, nextRingDay, now, uiState.nextRingColor) }
            }
            items(uiState.alarms, key = { it.id }) { alarm ->
                AlarmRow(
                    alarm = alarm,
                    oneTimeDay = uiState.oneTimeDays[alarm.id],
                    skippedNext = uiState.skipped[alarm.id],
                    selecting = uiState.isSelecting,
                    selected = alarm.id in uiState.selected,
                    // In selection mode a tap selects or deselects instead of opening the alarm.
                    onClick = {
                        if (uiState.isSelecting) selection.onToggle(alarm.id) else onAlarmClick(alarm.id)
                    },
                    onLongClick = { selection.onToggle(alarm.id) },
                    onEnabledChange = { onEnabledChange(alarm.id, it) },
                    onUndoSkip = { onUndoSkip(alarm.id) },
                )
            }
        }
    }
}

/**
 * "Next alarm · Tomorrow · 7:00 · In 8 hours and 10 minutes", above the alarms, in the
 * color of that alarm (or the theme's primary container if it has none).
 */
@Composable
private fun NextAlarmCard(ring: ZonedDateTime, day: RingDay, now: ZonedDateTime, color: AlarmColor?) {
    val tint = color?.tint()
    Card(
        modifier = Modifier.fillMaxWidth().testTag(NEXT_ALARM_CARD_TAG),
        colors = CardDefaults.cardColors(
            containerColor = tint?.container ?: MaterialTheme.colorScheme.primaryContainer,
            contentColor = tint?.onContainer ?: MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(text = stringResource(R.string.next_alarm_title), style = MaterialTheme.typography.labelLarge)
            Text(
                text = stringResource(R.string.next_alarm_when, ringDayText(day), formatTime(ring.hour, ring.minute)),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.next_alarm_in, timeUntilText(timeUntil(now, ring))),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    oneTimeDay: RingDay?,
    skippedNext: ZonedDateTime?,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onUndoSkip: () -> Unit,
) {
    val time = formatTime(alarm.hour, alarm.minute)
    val colors = MaterialTheme.colorScheme
    // A selected card always looks the same (with a check and a border), whatever its color.
    val tint = if (selected) null else alarm.color?.tint()
    val secondaryColor = tint?.onContainerVariant ?: colors.onSurfaceVariant
    val contentColor = when {
        selected -> colors.onSecondaryContainer
        !alarm.enabled -> secondaryColor
        else -> tint?.onContainer ?: colors.onSurface
    }
    val switchDescription = stringResource(R.string.alarm_enabled_switch, time)
    val selectLabel = stringResource(R.string.action_select)
    val shape = CardDefaults.shape

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(alarmCardTag(alarm.id))
            // clip: the touch ripple follows the card's rounded corners.
            .clip(shape)
            // combinedClickable: tap and long press; a long press also gives haptic feedback.
            .combinedClickable(onLongClickLabel = selectLabel, onLongClick = onLongClick, onClick = onClick)
            // TalkBack says "selected" or "not selected" while selecting.
            .semantics { if (selecting) this.selected = selected },
        shape = shape,
        colors = when {
            selected -> CardDefaults.cardColors(containerColor = colors.secondaryContainer)
            tint != null -> CardDefaults.cardColors(containerColor = tint.container)
            else -> CardDefaults.cardColors()
        },
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_circle),
                    contentDescription = null, // The row's "selected" state is announced instead.
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = time, style = MaterialTheme.typography.displaySmall, color = contentColor)
                // IntrinsicSize.Min: the row is as tall as its text lines, so the icon
                // (fillMaxHeight) spans the label and the repeat line together.
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        if (alarm.label.isNotEmpty()) {
                            Text(text = alarm.label, style = MaterialTheme.typography.bodyLarge, color = contentColor)
                        }
                        Text(
                            // A one-time alarm that is on shows its day; otherwise the repeat days.
                            text = oneTimeDay?.let { ringDayText(it) }
                                ?: repeatSummaryText(repeatSummary(alarm.repeatDays, firstDayOfWeek())),
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryColor,
                        )
                    }
                    if (alarm.readBriefing) {
                        Spacer(modifier = Modifier.width(12.dp))
                        // Megaphone: this alarm reads today's events after Dismiss.
                        Icon(
                            painter = painterResource(R.drawable.ic_campaign),
                            contentDescription = stringResource(R.string.alarm_reads_briefing),
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f),
                            tint = secondaryColor,
                        )
                    }
                }
                if (skippedNext != null) SkippedLine(skippedNext, onUndoSkip, tint?.accent ?: colors.primary)
            }
            Switch(
                checked = alarm.enabled,
                // Locked while selecting, so that a tap meant for the row cannot turn an alarm off.
                // null (instead of enabled = false) keeps the normal colors: a disabled switch
                // looks off even when the alarm is on.
                onCheckedChange = if (selecting) null else onEnabledChange,
                modifier = Modifier.semantics { contentDescription = switchDescription },
            )
        }
    }
}

/**
 * "Skipped · next: Mon 7:00" with an Undo button, for an alarm whose next ring the user
 * skipped from the upcoming-alarm notification.
 */
@Composable
private fun SkippedLine(next: ZonedDateTime, onUndo: () -> Unit, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(
                R.string.alarm_skipped_next,
                dayName(next.dayOfWeek, TextStyle.SHORT),
                formatTime(next.hour, next.minute),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            modifier = Modifier.weight(1f, fill = false),
        )
        TextButton(onClick = onUndo, colors = ButtonDefaults.textButtonColors(contentColor = accent)) {
            Text(stringResource(R.string.alarm_skip_undo))
        }
    }
}

@Composable
private fun IssueBanner(issue: ReliabilityIssue, onFix: () -> Unit, modifier: Modifier = Modifier) {
    val text = when (issue) {
        ReliabilityIssue.NOTIFICATIONS -> R.string.issue_notifications
        ReliabilityIssue.FULL_SCREEN -> R.string.issue_full_screen
        ReliabilityIssue.EXACT_ALARMS -> R.string.issue_exact_alarms
    }
    Banner(stringResource(text), stringResource(R.string.issue_open_settings), onFix, modifier)
}

/** What [VoiceIssue] means for the briefing, in the app language. */
@Composable
private fun voiceIssueText(issue: VoiceIssue): String = when (issue) {
    VoiceIssue.NO_ENGINE -> stringResource(R.string.voice_issue_no_engine)
    VoiceIssue.NO_VOICE -> {
        val locale = LocalConfiguration.current.locales[0]
        stringResource(R.string.voice_issue_no_voice, locale.getDisplayLanguage(locale))
    }
    VoiceIssue.VOICE_REMOVED -> stringResource(R.string.voice_issue_voice_removed)
}

/** A problem that keeps alarms or the briefing from working, with a button to fix it. */
@Composable
private fun Banner(text: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text(action)
            }
        }
    }
}

/** No alarms yet: the app's artwork, a short invitation and a button to create one. */
@Composable
private fun EmptyAlarmList(onAddAlarm: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppLogo(size = 120.dp)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.alarm_list_empty),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.alarm_list_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilledTonalButton(onClick = onAddAlarm) { Text(stringResource(R.string.alarm_list_empty_action)) }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, locale = "it")
@Composable
private fun AlarmListScreenPreview() {
    AlarmanacTheme {
        AlarmListScreen(
            uiState = AlarmListUiState(
                isLoading = false,
                alarms = listOf(
                    Alarm(id = 1, hour = 6, minute = 30, repeatDays = DayOfWeek.entries.take(5).toSet()),
                    Alarm(id = 2, hour = 9, minute = 0, label = "Gym", enabled = false),
                ),
            ),
            onAddAlarm = {},
            onAlarmClick = {},
            onEnabledChange = { _, _ -> },
            issues = listOf(ReliabilityIssue.FULL_SCREEN),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyAlarmListPreview() {
    AlarmanacTheme {
        AlarmListScreen(
            uiState = AlarmListUiState(isLoading = false),
            onAddAlarm = {},
            onAlarmClick = {},
            onEnabledChange = { _, _ -> },
        )
    }
}

/** Test tag of the "Next alarm" card. */
const val NEXT_ALARM_CARD_TAG = "next_alarm_card"

/** Test tag of the card of the alarm with this [id]. */
fun alarmCardTag(id: Long): String = "alarm_card_$id"

/** Corner radius of the ⋮ menus: large, so the panel reads as a rounded card. */
private val MENU_CORNER = 28.dp

/** Minimum height of a line in the ⋮ menus. */
private val MENU_ITEM_HEIGHT = 56.dp
