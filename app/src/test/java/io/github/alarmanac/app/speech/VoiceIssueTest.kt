package io.github.alarmanac.app.speech

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceIssueTest {

    private val italy = Locale.ITALY
    private val google = TtsEngine("com.google.android.tts", "Google")
    private val itLocal = VoiceInfo("it-local", italy, 300, needsNetwork = false, notInstalled = false)
    private val itNetwork = VoiceInfo("it-network", italy, 500, needsNetwork = true, notInstalled = false)
    private val enUs = VoiceInfo("en-us", Locale.US, 300, needsNetwork = false, notInstalled = false)

    private fun data(vararg voices: VoiceInfo) = VoiceCatalogData(listOf(google), google.packageName, voices.toList())

    @Test
    fun noEngine() {
        assertEquals(VoiceIssue.NO_ENGINE, voiceIssue(null, null, null, italy))
    }

    @Test
    fun chosenEngineUninstalled() {
        assertEquals(VoiceIssue.ENGINE_REMOVED, voiceIssue(data(itLocal), "org.removed", null, italy))
    }

    @Test
    fun noOfflineVoiceForLanguage() {
        // A network voice does not count: the events never leave the phone.
        assertEquals(VoiceIssue.NO_VOICE, voiceIssue(data(itNetwork, enUs), null, null, italy))
    }

    @Test
    fun chosenVoiceGone() {
        assertEquals(VoiceIssue.VOICE_REMOVED, voiceIssue(data(itLocal, itNetwork), null, "it-network", italy))
    }

    @Test
    fun allFine() {
        assertNull(voiceIssue(data(itLocal), google.packageName, "it-local", italy))
        assertNull(voiceIssue(data(itLocal), null, null, italy))
    }
}
