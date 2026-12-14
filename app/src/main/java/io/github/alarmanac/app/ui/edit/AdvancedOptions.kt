package io.github.alarmanac.app.ui.edit

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R

/**
 * Collapsible "Advanced options" at the bottom of the alarm detail. It starts open when
 * one of its options differs from the default, so that a changed setting is never hidden.
 */
@Composable
fun AdvancedOptions(
    uiState: AlarmEditUiState,
    onRingtoneChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable {
        mutableStateOf(uiState.ringtoneUri != null || uiState.volumeRampSeconds != 0)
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
