package io.github.alarmanac.app.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.BuildConfig
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.dayName
import io.github.alarmanac.app.ui.firstDayOfWeek
import io.github.alarmanac.app.ui.is24HourClock
import io.github.alarmanac.app.ui.list.weekStartingOn
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import java.time.DayOfWeek
import java.time.format.TextStyle

/**
 * Create or edit one alarm. Stateless: the form state lives in [AlarmEditViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    uiState: AlarmEditUiState,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onLabelChange: (String) -> Unit,
    onReadBriefingChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviewBriefing: () -> Unit = {},
    onClosePreview: () -> Unit = {},
    onRingtoneChange: (String?) -> Unit = {},
    onVolumeRampChange: (Int) -> Unit = {},
    onVibrateChange: (Boolean) -> Unit = {},
    onColorChange: (AlarmColor?) -> Unit = {},
) {
    BackHandler(onBack = onBack)

    if (uiState.showBriefingPreview) {
        AlertDialog(
            onDismissRequest = onClosePreview,
            title = { Text(stringResource(R.string.briefing_preview)) },
            text = {
                // One event per line: up to ten events can be taller than a small screen.
                Text(
                    text = uiState.briefingPreview ?: stringResource(R.string.briefing_preview_no_access),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = onClosePreview) { Text(stringResource(R.string.action_ok)) }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isNew) R.string.alarm_edit_title_new else R.string.alarm_edit_title,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) return@Scaffold
        AlarmEditForm(
            uiState = uiState,
            onTimeChange = onTimeChange,
            onToggleDay = onToggleDay,
            onLabelChange = onLabelChange,
            onReadBriefingChange = onReadBriefingChange,
            onPreviewBriefing = onPreviewBriefing,
            onRingtoneChange = onRingtoneChange,
            onVolumeRampChange = onVolumeRampChange,
            onVibrateChange = onVibrateChange,
            onColorChange = onColorChange,
            onSave = onSave,
            onDelete = onDelete,
            modifier = Modifier
                .padding(innerPadding)
                .imePadding(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditForm(
    uiState: AlarmEditUiState,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onLabelChange: (String) -> Unit,
    onReadBriefingChange: (Boolean) -> Unit,
    onPreviewBriefing: () -> Unit,
    onRingtoneChange: (String?) -> Unit,
    onVolumeRampChange: (Int) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onColorChange: (AlarmColor?) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The picker keeps its own state (it survives rotation); changes are pushed to the ViewModel.
    val timeState = rememberTimePickerState(
        initialHour = uiState.hour,
        initialMinute = uiState.minute,
        is24Hour = is24HourClock(),
    )
    LaunchedEffect(timeState) {
        snapshotFlow { timeState.hour to timeState.minute }
            .collect { (hour, minute) -> onTimeChange(hour, minute) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TimePicker(state = timeState, modifier = Modifier.align(Alignment.CenterHorizontally))

        Text(text = stringResource(R.string.alarm_repeat), style = MaterialTheme.typography.titleSmall)
        RepeatDaysRow(
            selectedDays = uiState.repeatDays,
            onToggleDay = onToggleDay,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        OutlinedTextField(
            value = uiState.label,
            onValueChange = onLabelChange,
            label = { Text(stringResource(R.string.alarm_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.alarm_read_briefing), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.alarm_read_briefing_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = uiState.readBriefing, onCheckedChange = onReadBriefingChange)
        }

        // Lets developers check the text without waiting for an alarm.
        if (BuildConfig.DEBUG && uiState.readBriefing) {
            OutlinedButton(onClick = onPreviewBriefing) { Text(stringResource(R.string.briefing_preview)) }
        }

        AdvancedOptions(
            uiState = uiState,
            onRingtoneChange = onRingtoneChange,
            onVolumeRampChange = onVolumeRampChange,
            onVibrateChange = onVibrateChange,
            onColorChange = onColorChange,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (!uiState.isNew) {
                TextButton(onClick = onDelete) { Text(stringResource(R.string.action_delete)) }
            }
            Button(onClick = onSave) { Text(stringResource(R.string.action_save)) }
        }
    }
}

/**
 * The seven days as round toggles on one row, starting on the locale's first day of the
 * week. Each shows the day's narrow name (one letter); the full name is read by TalkBack.
 * Every day gets an equal share of the width (at most [DAY_CELL_MAX]), so the row never
 * wraps; the circle shrinks below [DAY_CIRCLE_SIZE] only on very narrow screens.
 */
@Composable
private fun RepeatDaysRow(
    selectedDays: Set<DayOfWeek>,
    onToggleDay: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .widthIn(max = DAY_CELL_MAX * 7)
            .fillMaxWidth(),
    ) {
        for (day in weekStartingOn(firstDayOfWeek())) {
            DayToggle(
                letter = dayName(day, TextStyle.NARROW_STANDALONE),
                fullName = dayName(day, TextStyle.FULL_STANDALONE),
                selected = day in selectedDays,
                onToggle = { onToggleDay(day) },
                // weight(1f): each of the seven cells takes the same share of the row.
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayToggle(
    letter: String,
    fullName: String,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // The whole cell is the touch target (at least 48dp tall); the circle is drawn inside it.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = fullName },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(max = DAY_CIRCLE_SIZE)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .then(
                    if (selected) {
                        Modifier.background(colors.primary)
                    } else {
                        Modifier.border(1.dp, colors.outline, CircleShape)
                    },
                ),
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.onPrimary else colors.onSurface,
                maxLines = 1,
                // The letter alone is ambiguous (two "M"s); TalkBack reads the full name instead.
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private val DAY_CIRCLE_SIZE = 40.dp
private val DAY_CELL_MAX = 56.dp

@Preview(showBackground = true, widthDp = 360, fontScale = 2f)
@Composable
private fun RepeatDaysRowPreview() {
    AlarmanacTheme {
        RepeatDaysRow(selectedDays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), onToggleDay = {})
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AlarmEditScreenPreview() {
    AlarmanacTheme {
        AlarmEditScreen(
            uiState = AlarmEditUiState(isLoading = false, isNew = false, repeatDays = setOf(DayOfWeek.MONDAY)),
            onTimeChange = { _, _ -> },
            onToggleDay = {},
            onLabelChange = {},
            onReadBriefingChange = {},
            onSave = {},
            onDelete = {},
            onBack = {},
        )
    }
}
