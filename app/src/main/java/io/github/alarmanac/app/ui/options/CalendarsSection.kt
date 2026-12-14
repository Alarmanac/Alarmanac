package io.github.alarmanac.app.ui.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.calendar.DeviceCalendar

/**
 * "Calendars to read": one checkbox per calendar, grouped by account, with the color
 * the calendar app uses. Without calendar access it explains why and offers to allow it.
 */
@Composable
fun CalendarsSection(
    state: CalendarsState,
    excluded: Set<Long>,
    onCalendarReadChange: (calendarId: Long, read: Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
) {
    Text(
        text = stringResource(R.string.options_calendars),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
    when (state) {
        CalendarsState.Loading -> Unit
        CalendarsState.NoAccess -> {
            Hint(stringResource(R.string.options_calendars_no_access))
            TextButton(onClick = onRequestCalendarAccess, modifier = Modifier.padding(start = 4.dp)) {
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
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    )
                    previousAccount = calendar.account
                }
                CalendarRow(
                    calendar = calendar,
                    read = calendar.id !in excluded,
                    onReadChange = { read -> onCalendarReadChange(calendar.id, read) },
                )
            }
            if (allCalendarsOff(state.calendars, excluded)) {
                Text(
                    text = stringResource(R.string.options_calendars_all_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
