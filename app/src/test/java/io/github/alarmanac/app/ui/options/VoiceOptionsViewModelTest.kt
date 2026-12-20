package io.github.alarmanac.app.ui.options

import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.data.SpeechRate
import io.github.alarmanac.app.data.ThemeMode
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult
import io.github.alarmanac.app.speech.TtsEngine
import io.github.alarmanac.app.speech.VoiceCatalog
import io.github.alarmanac.app.speech.VoiceCatalogData
import io.github.alarmanac.app.speech.VoiceInfo
import io.github.alarmanac.app.ui.MainDispatcherRule
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoiceOptionsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val state = MutableStateFlow(initial)
        override val settings = state
        override suspend fun setTimeFormat(format: TimeFormat) = state.update { it.copy(timeFormat = format) }
        override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
        override suspend fun setExcludedCalendars(ids: Set<Long>) = state.update { it.copy(excludedCalendarIds = ids) }
        override suspend fun setUpcomingNoticeMinutes(minutes: Int) = state.update { it.copy(upcomingNoticeMinutes = minutes) }
        override suspend fun setTtsEngine(engine: String?) = state.update { it.copy(ttsEngine = engine, ttsVoice = null) }
        override suspend fun setTtsVoice(voice: String?) = state.update { it.copy(ttsVoice = voice) }
        override suspend fun setSpeechRate(rate: SpeechRate) = state.update { it.copy(speechRate = rate) }
    }

    private val google = TtsEngine("com.google.android.tts", "Google")
    private val espeak = TtsEngine("com.reecedunn.espeak", "eSpeak")
    private val itLocal = VoiceInfo("it-local", Locale.ITALY, 300, needsNetwork = false, notInstalled = false)
    private val itNetwork = VoiceInfo("it-network", Locale.ITALY, 500, needsNetwork = true, notInstalled = false)
    private val enLocal = VoiceInfo("en-local", Locale.US, 300, needsNetwork = false, notInstalled = false)

    /** Engines and voices by engine; the engine asked for, if not installed, answers as the default. */
    private class FakeCatalog(
        private val engines: List<TtsEngine>,
        private val voices: Map<String, List<VoiceInfo>>,
    ) : VoiceCatalog {
        val asked = mutableListOf<String?>()
        override suspend fun load(engine: String?): VoiceCatalogData? {
            asked += engine
            if (engines.isEmpty()) return null
            val used = engine?.takeIf { e -> engines.any { it.packageName == e } } ?: engines.first().packageName
            return VoiceCatalogData(engines, engines.first().packageName, voices[used].orEmpty())
        }
    }

    private fun viewModel(
        settings: FakeSettings = FakeSettings(),
        catalog: VoiceCatalog = FakeCatalog(listOf(google, espeak), mapOf(google.packageName to listOf(itNetwork, itLocal))),
        speaker: BriefingSpeaker = BriefingSpeaker { SpeechResult.SPOKEN },
    ) = VoiceOptionsViewModel(settings, catalog, speaker, language = { Locale.ITALY }, testSentence = { "Prova" })

    @Test
    fun refresh_listsOnlyOfflineVoicesOfTheAppLanguage() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        val state = vm.state.value
        assertFalse(state.loading)
        assertEquals(listOf(google, espeak), state.engines)
        assertEquals(google, state.defaultEngine)
        assertEquals(listOf(itLocal), state.voices)
        assertFalse(state.missingLanguage)
    }

    @Test
    fun engineWithoutVoiceForTheLanguage_isMissingLanguage() = runTest(UnconfinedTestDispatcher()) {
        val settings = FakeSettings(AppSettings(ttsEngine = espeak.packageName))
        val vm = viewModel(
            settings = settings,
            catalog = FakeCatalog(listOf(google, espeak), mapOf(espeak.packageName to listOf(enLocal))),
        )
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertTrue(vm.state.value.missingLanguage)
    }

    @Test
    fun noEngine_isReported() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(catalog = FakeCatalog(emptyList(), emptyMap()))
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertTrue(vm.state.value.noEngine)
        assertFalse(vm.state.value.missingLanguage)
    }

    @Test
    fun uninstalledEngine_fallsBackToDefault_andIsForgotten() = runTest(UnconfinedTestDispatcher()) {
        val settings = FakeSettings(AppSettings(ttsEngine = "org.removed.tts", ttsVoice = "old"))
        val vm = viewModel(settings = settings)
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertNull(settings.state.value.ttsEngine)
        assertNull(settings.state.value.ttsVoice)
        assertEquals(listOf(itLocal), vm.state.value.voices)
    }

    @Test
    fun selectEngine_storesItAndReloadsItsVoices() = runTest(UnconfinedTestDispatcher()) {
        val settings = FakeSettings(AppSettings(ttsVoice = "it-local"))
        val catalog = FakeCatalog(listOf(google, espeak), mapOf(google.packageName to listOf(itLocal)))
        val vm = viewModel(settings = settings, catalog = catalog)
        backgroundScope.launch { vm.state.collect {} }
        vm.selectEngine(espeak.packageName)
        assertEquals(espeak.packageName, settings.state.value.ttsEngine)
        assertNull(settings.state.value.ttsVoice)
        assertEquals(espeak.packageName, catalog.asked.last())
    }

    @Test
    fun storedVoiceThatIsNotListed_showsAsAutomatic() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(settings = FakeSettings(AppSettings(ttsVoice = "it-network")))
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertNull(vm.state.value.selectedVoice)
    }

    @Test
    fun rateAndVoice_areStored() = runTest(UnconfinedTestDispatcher()) {
        val settings = FakeSettings()
        val vm = viewModel(settings = settings)
        vm.setRate(SpeechRate.SLOW)
        vm.selectVoice("it-local")
        assertEquals(SpeechRate.SLOW, settings.state.value.speechRate)
        assertEquals("it-local", settings.state.value.ttsVoice)
    }

    @Test
    fun testVoice_speaksTheSentence_andSecondTapStopsIt() = runTest(UnconfinedTestDispatcher()) {
        val spoken = mutableListOf<String>()
        val never = CompletableDeferred<SpeechResult>()
        val vm = viewModel(speaker = BriefingSpeaker { text -> spoken += text; never.await() })
        backgroundScope.launch { vm.state.collect {} }
        vm.testVoice()
        assertEquals(listOf("Prova"), spoken)
        assertTrue(vm.state.value.testing)
        vm.testVoice()
        assertFalse(vm.state.value.testing)
        assertEquals(1, spoken.size)
    }

    @Test
    fun storedVoiceGone_isReported() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(settings = FakeSettings(AppSettings(ttsVoice = "it-network")))
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertTrue(vm.state.value.voiceRemoved)
        assertNull(vm.state.value.selectedVoice)

        vm.selectVoice("it-local")
        assertFalse(vm.state.value.voiceRemoved)
    }
}
