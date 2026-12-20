package io.github.alarmanac.app.ui.options

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.data.SpeechRate
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.TtsVoiceCatalog
import io.github.alarmanac.app.speech.VoiceCatalog
import io.github.alarmanac.app.speech.VoiceInfo
import io.github.alarmanac.app.speech.offlineVoicesFor
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The "Briefing voice" part of Options.
 *
 * @property noEngine no text-to-speech engine could be reached.
 * @property defaultEngine package of the system default engine, whose voices are listed and used.
 * @property voices the engine's offline voices for the app language, in display order.
 * @property selectedVoice the stored voice; null = automatic.
 * @property voiceRemoved a voice was chosen, but it is no longer an offline voice of the engine.
 * @property testing "Test the voice" is speaking.
 */
data class VoiceUiState(
    val loading: Boolean = true,
    val noEngine: Boolean = false,
    val defaultEngine: String? = null,
    val voices: List<VoiceInfo> = emptyList(),
    val selectedVoice: String? = null,
    val voiceRemoved: Boolean = false,
    val rate: SpeechRate = SpeechRate.NORMAL,
    val testing: Boolean = false,
) {
    /** The engine has no offline voice for the app language. */
    val missingLanguage: Boolean get() = !loading && !noEngine && voices.isEmpty()
}

/** Engines and voices as last read from the phone. */
private data class Catalog(
    val loading: Boolean = true,
    val noEngine: Boolean = false,
    val defaultEngine: String? = null,
    val voices: List<VoiceInfo> = emptyList(),
)

/** Lets the user choose the voice and speed of the briefing, and try them. */
class VoiceOptionsViewModel(
    private val repository: SettingsRepository,
    private val catalog: VoiceCatalog,
    private val speaker: BriefingSpeaker,
    /** The app language, whose voices are listed. */
    private val language: () -> Locale,
    /** The sentence read by "Test the voice", in the app language. */
    private val testSentence: () -> String,
) : ViewModel() {

    private val catalogState = MutableStateFlow(Catalog())
    private val testing = MutableStateFlow(false)
    private var testJob: Job? = null

    val state: StateFlow<VoiceUiState> = combine(repository.settings, catalogState, testing) { settings, catalog, testing ->
        VoiceUiState(
            loading = catalog.loading,
            noEngine = catalog.noEngine,
            defaultEngine = catalog.defaultEngine,
            voices = catalog.voices,
            selectedVoice = settings.ttsVoice?.takeIf { name -> catalog.voices.any { it.name == name } },
            voiceRemoved = !catalog.loading && settings.ttsVoice != null && catalog.voices.isNotEmpty() &&
                catalog.voices.none { it.name == settings.ttsVoice },
            rate = settings.speechRate,
            testing = testing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceUiState())

    /**
     * Reads the voices again. Called whenever Options comes to the front, so that a
     * voice installed meanwhile shows up.
     */
    fun refresh() {
        viewModelScope.launch {
            val data = catalog.load()
            if (data == null) {
                catalogState.value = Catalog(loading = false, noEngine = true)
                return@launch
            }
            catalogState.value = Catalog(
                loading = false,
                defaultEngine = data.defaultEngine,
                voices = offlineVoicesFor(data.voices, language()),
            )
        }
    }

    fun selectVoice(voice: String?) {
        viewModelScope.launch { repository.setTtsVoice(voice) }
    }

    fun setRate(rate: SpeechRate) {
        viewModelScope.launch { repository.setSpeechRate(rate) }
    }

    /** Reads [testSentence] with the current choices; while it speaks, stops it instead. */
    fun testVoice() {
        testJob?.let {
            it.cancel()
            return
        }
        testJob = viewModelScope.launch {
            testing.value = true
            try {
                speaker.speak(testSentence())
            } finally {
                testing.value = false
                testJob = null
            }
        }
    }

    /** Stops the test when the user leaves Options. */
    fun stopTest() {
        testJob?.cancel()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AlarmanacApplication
                VoiceOptionsViewModel(
                    repository = app.settingsRepository,
                    catalog = TtsVoiceCatalog(app),
                    speaker = app.briefingSpeaker,
                    // The app's resources follow the per-app language.
                    language = { app.resources.configuration.locales[0] },
                    testSentence = { app.getString(io.github.alarmanac.app.R.string.voice_test_sentence) },
                )
            }
        }
    }
}
