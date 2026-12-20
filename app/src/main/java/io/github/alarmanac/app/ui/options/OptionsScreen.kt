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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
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
import java.util.Locale

/** Options: time format, theme, upcoming notice, the calendars to read and the briefing voice. Stateless. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsScreen(
    settings: AppSettings?,
    onTimeFormatChange: (TimeFormat) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUpcomingNoticeChange: (Int) -> Unit,
    calendars: CalendarsState,
    onOpenCalendars: () -> Unit,
    voice: VoiceUiState,
    voiceLanguage: Locale,
    voiceActions: VoiceActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opened from the voice warning above the alarms: scroll to "Briefing voice". */
    scrollToVoice: Boolean = false,
    /** Called once the screen has scrolled there. */
    onScrolledToVoice: () -> Unit = {},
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
        val scroll = rememberScrollState()
        // Top of the voice section inside the scrolled column; known after the first layout.
        var voiceTop by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(scrollToVoice, voiceTop, voice.loading) {
            val top = voiceTop
            // Wait for the voices: their notes change the height of the screen.
            if (scrollToVoice && top != null && !voice.loading) {
                scroll.animateScrollTo(top)
                onScrolledToVoice()
            }
        }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(scroll)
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
            ChoiceGroup(
                title = R.string.options_upcoming,
                choices = listOf(
                    0 to R.string.options_upcoming_off,
                    30 to R.string.options_upcoming_30,
                    60 to R.string.options_upcoming_60,
                    120 to R.string.options_upcoming_120,
                ),
                selected = settings.upcomingNoticeMinutes,
                onSelect = onUpcomingNoticeChange,
            )
            SectionTitle(R.string.options_briefing)
            CalendarsEntry(calendars, settings.excludedCalendarIds, onClick = onOpenCalendars)
            Column(modifier = Modifier.onGloballyPositioned { voiceTop = it.positionInParent().y.toInt() }) {
                VoiceSection(voice, voiceLanguage, voiceActions)
            }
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

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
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
    SectionTitle(title)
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

/**
 * "Select calendars" row; its second line says how many calendars are read, or that
 * calendar access is missing.
 */
@Composable
private fun CalendarsEntry(calendars: CalendarsState, excluded: Set<Long>, onClick: () -> Unit) {
    val summary = when (calendars) {
        CalendarsState.Loading -> null
        CalendarsState.NoAccess -> stringResource(R.string.options_calendars_no_access_short)
        is CalendarsState.Loaded -> {
            val total = calendars.calendars.size
            val read = calendars.calendars.count { it.id !in excluded }
            when {
                total == 0 -> stringResource(R.string.options_calendars_none)
                read == total -> stringResource(R.string.options_calendars_all)
                read == 0 -> stringResource(R.string.options_calendars_none_ticked)
                else -> pluralStringResource(R.plurals.options_calendars_read, total, read, total)
            }
        }
    }
    // A filled button like "Save" and "Test the voice"; the summary above it says what is read.
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        if (summary != null) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.options_select_calendars))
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
            onUpcomingNoticeChange = {},
            calendars = CalendarsState.Loaded(
                listOf(DeviceCalendar(id = 1, name = "Personal", account = "me@example.com", color = 0xFF3F51B5.toInt())),
            ),
            onOpenCalendars = {},
            voice = VoiceUiState(loading = false),
            voiceLanguage = Locale.ITALY,
            voiceActions = VoiceActions({}, {}, {}, {}, {}, {}),
            onBack = {},
        )
    }
}
