package io.github.alarmanac.app.ui.list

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.alarm.ReliabilityIssue
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.ui.dayName
import io.github.alarmanac.app.ui.firstDayOfWeek
import io.github.alarmanac.app.ui.formatTime
import io.github.alarmanac.app.ui.info.AppLogo
import io.github.alarmanac.app.ui.repeatSummaryText
import io.github.alarmanac.app.ui.ringDayText
import io.github.alarmanac.app.ui.timeUntil
import io.github.alarmanac.app.ui.timeUntilText
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.TextStyle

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
    onOpenOptions: () -> Unit = {},
    onReportBug: () -> Unit = {},
    onOpenInfo: () -> Unit = {},
    ringNoticeAt: ZonedDateTime? = null,
    onRingNoticeShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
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
            TopAppBar(
                title = { Text(stringResource(R.string.alarm_list_title)) },
                actions = { OverflowMenu(onOpenOptions, onReportBug, onOpenInfo) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarm) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.action_add_alarm),
                )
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
            AlarmListContent(uiState, innerPadding, onAddAlarm, onAlarmClick, onEnabledChange, onUndoSkip)
        }
    }
}

/** The ⋮ button and its menu: Options, Report a bug, Info. */
@Composable
private fun OverflowMenu(onOpenOptions: () -> Unit, onReportBug: () -> Unit, onOpenInfo: () -> Unit) {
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
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                R.string.menu_options to onOpenOptions,
                R.string.menu_report_bug to onReportBug,
                R.string.menu_info to onOpenInfo,
            ).forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        expanded = false
                        action()
                    },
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
                item(key = "next") { NextAlarmCard(nextRing, nextRingDay, now) }
            }
            items(uiState.alarms, key = { it.id }) { alarm ->
                AlarmRow(
                    alarm = alarm,
                    oneTimeDay = uiState.oneTimeDays[alarm.id],
                    skippedNext = uiState.skipped[alarm.id],
                    onClick = { onAlarmClick(alarm.id) },
                    onEnabledChange = { onEnabledChange(alarm.id, it) },
                    onUndoSkip = { onUndoSkip(alarm.id) },
                )
            }
        }
    }
}

/** "Next alarm · Tomorrow · 7:00 · In 8 hours and 10 minutes", above the alarms. */
@Composable
private fun NextAlarmCard(ring: ZonedDateTime, day: RingDay, now: ZonedDateTime) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
    onClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onUndoSkip: () -> Unit,
) {
    val time = formatTime(alarm.hour, alarm.minute)
    val contentColor = if (alarm.enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val switchDescription = stringResource(R.string.alarm_enabled_switch, time)

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (alarm.readBriefing) {
                        Spacer(modifier = Modifier.width(12.dp))
                        // Megaphone: this alarm reads today's events after Dismiss.
                        Icon(
                            painter = painterResource(R.drawable.ic_campaign),
                            contentDescription = stringResource(R.string.alarm_reads_briefing),
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (skippedNext != null) SkippedLine(skippedNext, onUndoSkip)
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onEnabledChange,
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
private fun SkippedLine(next: ZonedDateTime, onUndo: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(
                R.string.alarm_skipped_next,
                dayName(next.dayOfWeek, TextStyle.SHORT),
                formatTime(next.hour, next.minute),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f, fill = false),
        )
        TextButton(onClick = onUndo) { Text(stringResource(R.string.alarm_skip_undo)) }
    }
}

@Composable
private fun IssueBanner(issue: ReliabilityIssue, onFix: () -> Unit, modifier: Modifier = Modifier) {
    val text = when (issue) {
        ReliabilityIssue.NOTIFICATIONS -> R.string.issue_notifications
        ReliabilityIssue.FULL_SCREEN -> R.string.issue_full_screen
        ReliabilityIssue.EXACT_ALARMS -> R.string.issue_exact_alarms
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = onFix,
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text(stringResource(R.string.issue_open_settings))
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
