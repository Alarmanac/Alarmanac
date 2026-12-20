package io.github.alarmanac.app.ui.options

import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.data.SpeechRate
import io.github.alarmanac.app.data.ThemeMode
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult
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
        override suspend fun setTtsVoice(voice: String?) = state.update { it.copy(ttsVoice = voice) }
        override suspend fun setSpeechRate(rate: SpeechRate) = state.update { it.copy(speechRate = rate) }
    }

    private val google = "com.google.android.tts"
    private val itLocal = VoiceInfo("it-local", Locale.ITALY, 300, needsNetwork = false, notInstalled = false)
    private val itNetwork = VoiceInfo("it-network", Locale.ITALY, 500, needsNetwork = true, notInstalled = false)
    private val enLocal = VoiceInfo("en-local", Locale.US, 300, needsNetwork = false, notInstalled = false)

    /** The default engine [engine] with [voices]; no engine at all when [engine] is null. */
    private class FakeCatalog(private val engine: String?, private val voices: List<VoiceInfo>) : VoiceCatalog {
        override suspend fun load(): VoiceCatalogData? = engine?.let { VoiceCatalogData(it, voices) }
    }

    private fun viewModel(
        settings: FakeSettings = FakeSettings(),
        catalog: VoiceCatalog = FakeCatalog(google, listOf(itNetwork, itLocal)),
        speaker: BriefingSpeaker = BriefingSpeaker { SpeechResult.SPOKEN },
    ) = VoiceOptionsViewModel(settings, catalog, speaker, language = { Locale.ITALY }, testSentence = { "Prova" })

    @Test
    fun refresh_listsOnlyOfflineVoicesOfTheAppLanguage() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        val state = vm.state.value
        assertFalse(state.loading)
        assertEquals(google, state.defaultEngine)
        assertEquals(listOf(itLocal), state.voices)
        assertFalse(state.missingLanguage)
    }

    @Test
    fun engineWithoutVoiceForTheLanguage_isMissingLanguage() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(catalog = FakeCatalog(google, listOf(enLocal)))
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertTrue(vm.state.value.missingLanguage)
    }

    @Test
    fun noEngine_isReported() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(catalog = FakeCatalog(null, emptyList()))
        backgroundScope.launch { vm.state.collect {} }
        vm.refresh()
        assertTrue(vm.state.value.noEngine)
        assertFalse(vm.state.value.missingLanguage)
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
