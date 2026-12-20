package io.github.alarmanac.app.speech

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceIssueTest {

    private val italy = Locale.ITALY
    private val itLocal = VoiceInfo("it-local", italy, 300, needsNetwork = false, notInstalled = false)
    private val itNetwork = VoiceInfo("it-network", italy, 500, needsNetwork = true, notInstalled = false)
    private val enUs = VoiceInfo("en-us", Locale.US, 300, needsNetwork = false, notInstalled = false)

    private fun data(vararg voices: VoiceInfo) = VoiceCatalogData("com.google.android.tts", voices.toList())

    @Test
    fun noEngine() {
        assertEquals(VoiceIssue.NO_ENGINE, voiceIssue(null, null, italy))
    }

    @Test
    fun noOfflineVoiceForLanguage() {
        // A network voice does not count: the events never leave the phone.
        assertEquals(VoiceIssue.NO_VOICE, voiceIssue(data(itNetwork, enUs), null, italy))
    }

    @Test
    fun chosenVoiceGone() {
        assertEquals(VoiceIssue.VOICE_REMOVED, voiceIssue(data(itLocal, itNetwork), "it-network", italy))
    }

    @Test
    fun allFine() {
        assertNull(voiceIssue(data(itLocal), "it-local", italy))
        assertNull(voiceIssue(data(itLocal), null, italy))
    }
}
