package io.github.alarmanac.app.ui.edit

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.alarm.VOLUME_RAMP_CHOICES
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.theme.nameRes
import io.github.alarmanac.app.ui.theme.tint

/**
 * Collapsible "Advanced options" at the bottom of the alarm detail. It starts open when
 * one of its options differs from the default, so that a changed setting is never hidden.
 */
@Composable
fun AdvancedOptions(
    uiState: AlarmEditUiState,
    onRingtoneChange: (String?) -> Unit,
    onVolumeRampChange: (Int) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onColorChange: (AlarmColor?) -> Unit = {},
) {
    var expanded by rememberSaveable {
        mutableStateOf(
            uiState.ringtoneUri != null || uiState.volumeRampSeconds != 0 || !uiState.vibrate ||
                uiState.color != null,
        )
    }
    val stateText = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = stateText }
                .padding(vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.advanced_options),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                modifier = Modifier.rotate(if (expanded) 180f else 0f),
            )
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RingtoneRow(uiState = uiState, onRingtoneChange = onRingtoneChange)
                VolumeRampRow(seconds = uiState.volumeRampSeconds, onChange = onVolumeRampChange)
                VibrateRow(checked = uiState.vibrate, onChange = onVibrateChange)
                ColorRow(color = uiState.color, onChange = onColorChange)
            }
        }
    }
}

@Composable
private fun RingtoneRow(uiState: AlarmEditUiState, onRingtoneChange: (String?) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(PickAlarmRingtone()) { pick ->
        if (pick != null) onRingtoneChange(pick.uri)
    }
    val summary = when {
        uiState.ringtoneUri == null -> stringResource(R.string.ringtone_default)
        !uiState.ringtoneChecked -> ""
        else -> uiState.ringtoneTitle ?: stringResource(R.string.ringtone_unavailable)
    }
    val pickerMissing = stringResource(R.string.ringtone_picker_missing)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                try {
                    picker.launch(uiState.ringtoneUri)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, pickerMissing, Toast.LENGTH_LONG).show()
                }
            }
            .padding(vertical = 8.dp),
    ) {
        Text(text = stringResource(R.string.alarm_ringtone), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Shows the ramp duration; a tap opens a dialog with [VOLUME_RAMP_CHOICES]. */
@Composable
private fun VolumeRampRow(seconds: Int, onChange: (Int) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { choosing = true }
            .padding(vertical = 8.dp),
    ) {
        Text(text = stringResource(R.string.volume_ramp), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = volumeRampText(seconds),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.volume_ramp)) },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    for (choice in VOLUME_RAMP_CHOICES) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = choice == seconds, role = Role.RadioButton) {
                                    onChange(choice)
                                    choosing = false
                                }
                                .padding(vertical = 4.dp),
                        ) {
                            // The whole row handles the click.
                            RadioButton(selected = choice == seconds, onClick = null)
                            Text(text = volumeRampText(choice), modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/** "Off", "30 seconds", "1 minute", "2 minutes"... in the app language. */
@Composable
private fun volumeRampText(seconds: Int): String = when {
    seconds <= 0 -> stringResource(R.string.volume_ramp_off)
    seconds % 60 == 0 -> pluralStringResource(R.plurals.duration_minutes, seconds / 60, seconds / 60)
    else -> pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
}

/** "Vibrate" with a switch; the whole row toggles it. */
@Composable
private fun VibrateRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.alarm_vibrate),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        // onCheckedChange = null: the row above handles the click, so TalkBack sees one control.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/**
 * "Change color" with the current color as summary; a tap opens a dialog with the colors
 * as circles, "No color" first. Picking one applies it and closes the dialog.
 */
@Composable
private fun ColorRow(color: AlarmColor?, onChange: (AlarmColor?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { choosing = true }
            .padding(vertical = 8.dp),
    ) {
        Text(text = stringResource(R.string.alarm_color), style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorSwatch(color = color, selected = false, modifier = Modifier.size(14.dp))
            Text(
                text = colorName(color),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.alarm_color)) },
            text = {
                ColorChoices(selected = color) {
                    onChange(it)
                    choosing = false
                }
            },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/** Choices of [ColorChoices]: null is "No color". */
private val COLOR_CHOICES: List<AlarmColor?> = listOf(null) + AlarmColor.entries

/** Circles per row: nine circles do not fit one row of a dialog on a 360dp-wide screen. */
private const val COLORS_PER_ROW = 5

/**
 * The colors as a grid of circles. Every cell takes an equal share of the width (at least
 * about 46dp in the narrowest dialog) and is 48dp tall, so each circle is easy to touch.
 */
@Composable
private fun ColorChoices(selected: AlarmColor?, onPick: (AlarmColor?) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        for (row in COLOR_CHOICES.chunked(COLORS_PER_ROW)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (choice in row) {
                    val name = colorName(choice)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .selectable(selected = choice == selected, role = Role.RadioButton) { onPick(choice) }
                            .semantics { contentDescription = name },
                    ) {
                        ColorSwatch(
                            color = choice,
                            selected = choice == selected,
                            modifier = Modifier
                                .padding(4.dp)
                                .widthIn(max = 40.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f),
                        )
                    }
                }
                // Keeps the circles of a shorter last row in the same columns as above.
                repeat(COLORS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** A filled circle of [color], or an outlined circle with a slash for no color; a check if [selected]. */
@Composable
private fun ColorSwatch(color: AlarmColor?, selected: Boolean, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    val tint = color?.tint()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (tint != null) {
                    Modifier.background(tint.accent)
                } else {
                    Modifier
                        .border(1.dp, outline, CircleShape)
                        // The slash of "none" (hidden behind the check when selected).
                        .drawBehind {
                            if (selected) return@drawBehind
                            val inset = size.minDimension * 0.15f
                            drawLine(
                                color = outline,
                                start = Offset(size.width - inset, inset),
                                end = Offset(inset, size.height - inset),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                },
            ),
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null, // The cell says "selected" instead.
                tint = tint?.onAccent ?: MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun colorName(color: AlarmColor?): String =
    stringResource(color?.nameRes ?: R.string.alarm_color_none)
