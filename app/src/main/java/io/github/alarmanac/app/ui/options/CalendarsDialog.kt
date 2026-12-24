package io.github.alarmanac.app.ui.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

/**
 * "Calendars to read", opened from the Options screen: one checkbox per calendar,
 * grouped by account, with the color the calendar app uses. Ticks are kept in the
 * dialog until OK ([onConfirm] gets the calendars to skip); Cancel drops them. Without
 * calendar access it explains why and offers to allow it.
 */
@Composable
fun CalendarsDialog(
    state: CalendarsState,
    excluded: Set<Long>,
    onConfirm: (excluded: Set<Long>) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    // The ticks while the dialog is open. rememberSaveable keeps them across a screen
    // rotation; a LongArray because a Set cannot be saved directly.
    var draftIds by rememberSaveable { mutableStateOf(excluded.toLongArray()) }
    val draft = draftIds.toSet()
    val calendars = (state as? CalendarsState.Loaded)?.calendars.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.options_calendars)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when {
                    state == CalendarsState.Loading -> Unit
                    state == CalendarsState.NoAccess -> Hint(stringResource(R.string.options_calendars_no_access))
                    calendars.isEmpty() -> Hint(stringResource(R.string.options_calendars_none))
                    else -> {
                        Hint(stringResource(R.string.options_calendars_summary))
                        CalendarList(calendars, draft) { id, read ->
                            val listedIds = calendars.mapTo(mutableSetOf()) { it.id }
                            draftIds = updatedExclusions(draft, listedIds, id, read).toLongArray()
                        }
                        if (allCalendarsOff(calendars, draft)) {
                            Text(
                                text = stringResource(R.string.options_calendars_all_off),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                state == CalendarsState.NoAccess -> TextButton(onClick = onRequestCalendarAccess) {
                    Text(stringResource(R.string.options_calendars_allow))
                }
                calendars.isNotEmpty() -> TextButton(onClick = { onConfirm(draft) }) {
                    Text(stringResource(R.string.action_ok))
                }
                else -> Unit
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun CalendarList(
    calendars: List<DeviceCalendar>,
    excluded: Set<Long>,
    onReadChange: (calendarId: Long, read: Boolean) -> Unit,
) {
    // The list comes sorted by account, so a header is shown when the account changes.
    var previousAccount: String? = null
    for (calendar in calendars) {
        if (calendar.account != previousAccount) {
            Text(
                text = calendar.account,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
            )
            previousAccount = calendar.account
        }
        CalendarRow(
            calendar = calendar,
            read = calendar.id !in excluded,
            onReadChange = { read -> onReadChange(calendar.id, read) },
        )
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
            .padding(vertical = 4.dp),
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
    )
}

@Preview(showBackground = true)
@Composable
private fun CalendarsDialogPreview() {
    AlarmanacTheme {
        CalendarsDialog(
            state = CalendarsState.Loaded(
                listOf(
                    DeviceCalendar(id = 1, name = "Personal", account = "me@example.com", color = 0xFF3F51B5.toInt()),
                    DeviceCalendar(id = 2, name = "Holidays", account = "me@example.com", color = 0xFF009688.toInt()),
                ),
            ),
            excluded = setOf(2),
            onConfirm = {},
            onRequestCalendarAccess = {},
            onDismiss = {},
        )
    }
}
