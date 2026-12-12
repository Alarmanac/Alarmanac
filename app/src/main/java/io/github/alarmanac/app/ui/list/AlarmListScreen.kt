package io.github.alarmanac.app.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.ui.firstDayOfWeek
import io.github.alarmanac.app.ui.formatTime
import io.github.alarmanac.app.ui.repeatSummaryText
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import java.time.DayOfWeek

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
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.alarm_list_title)) })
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
        when {
            uiState.isLoading -> Unit // Loading is near-instant; avoid flashing the empty state.
            uiState.alarms.isEmpty() -> EmptyAlarmList(modifier = Modifier.padding(innerPadding))
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    // Leave room so the FAB does not cover the last row's switch.
                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        onClick = { onAlarmClick(alarm.id) },
                        onEnabledChange = { onEnabledChange(alarm.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    onClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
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
                if (alarm.label.isNotEmpty()) {
                    Text(text = alarm.label, style = MaterialTheme.typography.bodyLarge, color = contentColor)
                }
                Text(
                    text = repeatSummaryText(repeatSummary(alarm.repeatDays, firstDayOfWeek())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.semantics { contentDescription = switchDescription },
            )
        }
    }
}

@Composable
private fun EmptyAlarmList(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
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
