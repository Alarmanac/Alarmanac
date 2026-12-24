package io.github.alarmanac.app.ui.options

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
    onCalendarsConfirm: (excluded: Set<Long>) -> Unit,
    onRequestCalendarAccess: () -> Unit,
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
            ChoiceRow(
                title = R.string.options_time_format,
                choices = listOf(
                    TimeFormat.SYSTEM to R.string.options_same_as_system,
                    TimeFormat.H12 to R.string.options_time_12h,
                    TimeFormat.H24 to R.string.options_time_24h,
                ),
                selected = settings.timeFormat,
                onSelect = onTimeFormatChange,
            )
            ChoiceRow(
                title = R.string.options_theme,
                choices = listOf(
                    ThemeMode.SYSTEM to R.string.options_same_as_system,
                    ThemeMode.LIGHT to R.string.options_theme_light,
                    ThemeMode.DARK to R.string.options_theme_dark,
                ),
                selected = settings.themeMode,
                onSelect = onThemeModeChange,
            )
            ChoiceRow(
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
            var calendarsOpen by rememberSaveable { mutableStateOf(false) }
            CalendarsEntry(calendars, settings.excludedCalendarIds, onClick = { calendarsOpen = true })
            if (calendarsOpen) {
                CalendarsDialog(
                    state = calendars,
                    excluded = settings.excludedCalendarIds,
                    onConfirm = {
                        onCalendarsConfirm(it)
                        calendarsOpen = false
                    },
                    onRequestCalendarAccess = onRequestCalendarAccess,
                    onDismiss = { calendarsOpen = false },
                )
            }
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
 * One option as a row: its name and, below, the chosen value. A tap opens a dialog with
 * all the choices. `<T>` makes it generic: the same composable works for [TimeFormat],
 * [ThemeMode] and the notice minutes.
 */
@Composable
private fun <T> ChoiceRow(
    @StringRes title: Int,
    choices: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val labels = choices.map { (value, label) -> value to stringResource(label) }
    ValueRow(
        label = stringResource(title),
        value = labels.firstOrNull { it.first == selected }?.second,
        onClick = { open = true },
    )
    if (open) {
        ChoiceDialog(
            title = stringResource(title),
            choices = labels,
            selected = selected,
            onSelect = {
                onSelect(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}


/**
 * "Calendars to read" row; its second line says how many calendars are read, or that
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
    // A row like the other options: a tap opens the calendars dialog.
    ValueRow(label = stringResource(R.string.options_calendars), value = summary, onClick = onClick)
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
            onCalendarsConfirm = {},
            onRequestCalendarAccess = {},
            voice = VoiceUiState(loading = false),
            voiceLanguage = Locale.ITALY,
            voiceActions = VoiceActions({}, {}, {}, {}),
            onBack = {},
        )
    }
}
