package io.github.alarmanac.app.ui.options

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.calendar.DeviceCalendar
import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.ThemeMode
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.ui.theme.AlarmanacTheme

/** Options: time format and theme (single choices) and the calendars to read. Stateless. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsScreen(
    settings: AppSettings?,
    onTimeFormatChange: (TimeFormat) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    calendars: CalendarsState,
    onCalendarReadChange: (calendarId: Long, read: Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.options_title)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { innerPadding ->
        if (settings == null) return@Scaffold
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            ChoiceGroup(
                title = R.string.options_time_format,
                choices = listOf(
                    TimeFormat.SYSTEM to R.string.options_same_as_system,
                    TimeFormat.H12 to R.string.options_time_12h,
                    TimeFormat.H24 to R.string.options_time_24h,
                ),
                selected = settings.timeFormat,
                onSelect = onTimeFormatChange,
            )
            ChoiceGroup(
                title = R.string.options_theme,
                choices = listOf(
                    ThemeMode.SYSTEM to R.string.options_same_as_system,
                    ThemeMode.LIGHT to R.string.options_theme_light,
                    ThemeMode.DARK to R.string.options_theme_dark,
                ),
                selected = settings.themeMode,
                onSelect = onThemeModeChange,
            )
            CalendarsSection(
                state = calendars,
                excluded = settings.excludedCalendarIds,
                onCalendarReadChange = onCalendarReadChange,
                onRequestCalendarAccess = onRequestCalendarAccess,
            )
        }
    }
}

/** Back arrow for the top app bar of secondary screens. */
@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.action_back),
        )
    }
}

/**
 * A titled list of radio buttons. `<T>` makes it generic: the same composable works
 * for [TimeFormat] and [ThemeMode].
 */
@Composable
private fun <T> ChoiceGroup(
    @StringRes title: Int,
    choices: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
    // selectableGroup + selectable: screen readers announce "1 of 3, selected".
    Column(modifier = Modifier.selectableGroup()) {
        choices.forEach { (value, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = value == selected, onClick = null)
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OptionsScreenPreview() {
    AlarmanacTheme {
        OptionsScreen(
            settings = AppSettings(timeFormat = TimeFormat.H24),
            onTimeFormatChange = {},
            onThemeModeChange = {},
            calendars = CalendarsState.Loaded(
                listOf(DeviceCalendar(id = 1, name = "Personal", account = "me@example.com", color = 0xFF3F51B5.toInt())),
            ),
            onCalendarReadChange = { _, _ -> },
            onRequestCalendarAccess = {},
            onBack = {},
        )
    }
}
