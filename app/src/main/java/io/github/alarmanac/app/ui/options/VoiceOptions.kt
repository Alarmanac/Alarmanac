package io.github.alarmanac.app.ui.options

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.SpeechRate
import io.github.alarmanac.app.speech.VoiceInfo
import java.util.Locale

/** Actions of the "Briefing voice" section. */
class VoiceActions(
    val onSelectEngine: (String?) -> Unit,
    val onSelectVoice: (String?) -> Unit,
    val onRateChange: (SpeechRate) -> Unit,
    val onTest: () -> Unit,
    val onDownloadVoices: () -> Unit,
    val onOpenEnginePage: (String) -> Unit,
)

/**
 * "Briefing voice": engine, voice, speed, a test button, a warning when the engine has
 * no offline voice for the app language, and a short guide to other free engines.
 */
@Composable
fun VoiceSection(state: VoiceUiState, language: Locale, actions: VoiceActions) {
    var dialog by rememberSaveable { mutableStateOf(VoiceDialog.NONE) }

    VoiceSectionTitle()
    if (state.noEngine) {
        Note(stringResource(R.string.voice_no_engine))
    } else {
        val defaultLabel = state.defaultEngine?.label
            ?.let { stringResource(R.string.voice_engine_default_named, it) }
            ?: stringResource(R.string.voice_engine_default)
        val engineLabel = state.engines.firstOrNull { it.packageName == state.selectedEngine }?.label ?: defaultLabel
        ValueRow(stringResource(R.string.voice_engine), engineLabel) { dialog = VoiceDialog.ENGINE }

        val voiceLabel = state.voices.indexOfFirst { it.name == state.selectedVoice }
            .takeIf { it >= 0 }
            ?.let { voiceLabel(it, state.voices) }
            ?: stringResource(R.string.voice_automatic)
        if (state.voices.isNotEmpty()) {
            ValueRow(stringResource(R.string.voice_voice), voiceLabel) { dialog = VoiceDialog.VOICE }
        }
    }

    RateSlider(state.rate, actions.onRateChange)

    if (!state.noEngine) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Button(onClick = actions.onTest, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (state.testing) R.string.voice_test_stop else R.string.voice_test))
            }
        }
    }
    if (state.voiceRemoved) Note(stringResource(R.string.voice_issue_voice_removed))
    if (state.missingLanguage) {
        Note(stringResource(R.string.voice_missing_language, language.getDisplayLanguage(language)))
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Button(onClick = actions.onDownloadVoices, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.voice_download))
            }
        }
    }
    Note(stringResource(R.string.voice_offline_only))
    ValueRow(stringResource(R.string.voice_more_engines), null) { dialog = VoiceDialog.GUIDE }

    when (dialog) {
        VoiceDialog.ENGINE -> ChoiceDialog(
            title = stringResource(R.string.voice_engine),
            choices = listOf<Pair<String?, String>>(
                null to (state.defaultEngine?.label?.let { stringResource(R.string.voice_engine_default_named, it) }
                    ?: stringResource(R.string.voice_engine_default)),
            ) + state.engines.map { it.packageName to it.label },
            selected = state.selectedEngine,
            onSelect = {
                actions.onSelectEngine(it)
                dialog = VoiceDialog.NONE
            },
            onDismiss = { dialog = VoiceDialog.NONE },
        )
        VoiceDialog.VOICE -> ChoiceDialog(
            title = stringResource(R.string.voice_voice),
            choices = listOf<Pair<String?, String>>(null to stringResource(R.string.voice_automatic)) +
                state.voices.indices.map { index -> state.voices[index].name to voiceLabel(index, state.voices) },
            selected = state.selectedVoice,
            onSelect = {
                actions.onSelectVoice(it)
                dialog = VoiceDialog.NONE
            },
            onDismiss = { dialog = VoiceDialog.NONE },
        )
        VoiceDialog.GUIDE -> EnginesGuideDialog(
            onOpen = actions.onOpenEnginePage,
            onDismiss = { dialog = VoiceDialog.NONE },
        )
        VoiceDialog.NONE -> Unit
    }
}

private enum class VoiceDialog { NONE, ENGINE, VOICE, GUIDE }

@Composable
private fun VoiceSectionTitle() {
    Text(
        text = stringResource(R.string.voice_section),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

/**
 * "Voice 2 (United Kingdom), high quality": a readable name for voices[index] instead of
 * the engine's code. The country and the quality are added only when the listed voices
 * differ in them, so that they help to tell the voices apart.
 */
@Composable
private fun voiceLabel(index: Int, voices: List<VoiceInfo>): String {
    val voice = voices[index]
    val language = LocalConfiguration.current.locales[0]
    var label = stringResource(R.string.voice_number, index + 1)
    if (voices.map { it.locale.country }.distinct().size > 1 && voice.locale.country.isNotEmpty()) {
        label = stringResource(R.string.voice_with_region, label, voice.locale.getDisplayCountry(language))
    }
    val mixedQuality = voices.map { it.quality >= android.speech.tts.Voice.QUALITY_HIGH }.distinct().size > 1
    if (mixedQuality && voice.quality >= android.speech.tts.Voice.QUALITY_HIGH) {
        label = stringResource(R.string.voice_high_quality, label)
    }
    return label
}

/** A row with a label and, below it, the current value; opens a choice when tapped. */
@Composable
private fun ValueRow(label: String, value: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Speed: a slider with three positions (slow, normal, fast), labelled under it. */
@Composable
private fun RateSlider(rate: SpeechRate, onChange: (SpeechRate) -> Unit) {
    val rates = SpeechRate.entries
    val names = rates.map { stringResource(it.label()) }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.voice_speed), style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = rate.ordinal.toFloat(),
            // steps = positions between the two ends: one, so three in all.
            onValueChange = { onChange(rates[it.toInt().coerceIn(0, rates.lastIndex)]) },
            valueRange = 0f..rates.lastIndex.toFloat(),
            steps = rates.size - 2,
            // Screen readers say "Normal" instead of a number.
            modifier = Modifier.semantics { stateDescription = names[rate.ordinal] },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            names.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun SpeechRate.label(): Int = when (this) {
    SpeechRate.SLOW -> R.string.voice_speed_slow
    SpeechRate.NORMAL -> R.string.voice_speed_normal
    SpeechRate.FAST -> R.string.voice_speed_fast
}

/** A dialog with one radio button per choice; picking one closes it. */
@Composable
private fun ChoiceDialog(
    title: String,
    choices: List<Pair<String?, String>>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                choices.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == selected, onClick = { onSelect(value) }, role = Role.RadioButton)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Short guide to free offline engines, with a button to each one's store page. */
@Composable
private fun EnginesGuideDialog(onOpen: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.voice_more_engines)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.voice_guide_intro))
                Text(stringResource(R.string.voice_guide_google), modifier = Modifier.padding(top = 12.dp))
                Button(onClick = { onOpen(VoiceEngineLinks.GOOGLE_TTS) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(stringResource(R.string.voice_guide_google_button))
                }
                Text(stringResource(R.string.voice_guide_espeak), modifier = Modifier.padding(top = 12.dp))
                Button(onClick = { onOpen(VoiceEngineLinks.ESPEAK_NG) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(stringResource(R.string.voice_guide_espeak_button))
                }
                Text(stringResource(R.string.voice_guide_after), modifier = Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
    )
}
