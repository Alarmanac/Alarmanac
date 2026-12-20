package io.github.alarmanac.app.ui.options

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.calendar.DeviceCalendar
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * "Calendars to read", opened from the Options screen: one checkbox per calendar,
 * grouped by account, with the color the calendar app uses. Without calendar access
 * it explains why and offers to allow it.
 *
 * [allCalendarsOff] fires when the user unticks the last calendar; a snackbar (the
 * short message at the bottom) then says that the briefing will find no events.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarsScreen(
    state: CalendarsState,
    excluded: Set<Long>,
    allCalendarsOff: Flow<Unit>,
    onCalendarReadChange: (calendarId: Long, read: Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val snackbarHostState = remember { SnackbarHostState() }
    val allOffMessage = stringResource(R.string.options_calendars_all_off)
    // Collects the events while the screen is shown; showSnackbar suspends until the
    // message is gone, so quick repeated events do not pile up on top of each other.
    LaunchedEffect(allCalendarsOff) {
        allCalendarsOff.collect { snackbarHostState.showSnackbar(allOffMessage) }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.options_calendars)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            CalendarList(state, excluded, onCalendarReadChange, onRequestCalendarAccess)
        }
    }
}

@Composable
private fun CalendarList(
    state: CalendarsState,
    excluded: Set<Long>,
    onCalendarReadChange: (calendarId: Long, read: Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
) {
    when (state) {
        CalendarsState.Loading -> Unit
        CalendarsState.NoAccess -> {
            Hint(stringResource(R.string.options_calendars_no_access))
            Button(
                onClick = onRequestCalendarAccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.options_calendars_allow))
            }
        }
        is CalendarsState.Loaded -> {
            if (state.calendars.isEmpty()) {
                Hint(stringResource(R.string.options_calendars_none))
                return
            }
            Hint(stringResource(R.string.options_calendars_summary))
            // The list comes sorted by account, so a header is shown when the account changes.
            var previousAccount: String? = null
            for (calendar in state.calendars) {
                if (calendar.account != previousAccount) {
                    Text(
                        text = calendar.account,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                    previousAccount = calendar.account
                }
                CalendarRow(
                    calendar = calendar,
                    read = calendar.id !in excluded,
                    onReadChange = { read -> onCalendarReadChange(calendar.id, read) },
                )
            }
        }
    }
}

@Composable
private fun CalendarRow(calendar: DeviceCalendar, read: Boolean, onReadChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // The whole row is one checkbox for touch and for screen readers.
            .toggleable(value = read, role = Role.Checkbox, onValueChange = onReadChange)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Checkbox(checked = read, onCheckedChange = null)
        Box(
            modifier = Modifier
                .padding(start = 16.dp)
                .size(12.dp)
                .background(Color(calendar.color), CircleShape),
        )
        Text(
            text = calendar.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun CalendarsScreenPreview() {
    AlarmanacTheme {
        CalendarsScreen(
            state = CalendarsState.Loaded(
                listOf(
                    DeviceCalendar(id = 1, name = "Personal", account = "me@example.com", color = 0xFF3F51B5.toInt()),
                    DeviceCalendar(id = 2, name = "Holidays", account = "me@example.com", color = 0xFF009688.toInt()),
                ),
            ),
            excluded = setOf(2),
            allCalendarsOff = emptyFlow(),
            onCalendarReadChange = { _, _ -> },
            onRequestCalendarAccess = {},
            onBack = {},
        )
    }
}
