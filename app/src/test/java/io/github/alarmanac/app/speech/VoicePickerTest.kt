package io.github.alarmanac.app.speech

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoicePickerTest {

    private fun voice(
        name: String,
        locale: Locale,
        quality: Int = 300,
        network: Boolean = false,
        notInstalled: Boolean = false,
    ) = VoiceInfo(name, locale, quality, network, notInstalled)

    private val italy = Locale.ITALY
    private val itLocal = voice("it-local", italy)
    private val itHigh = voice("it-high", italy, quality = 400)
    private val itNetwork = voice("it-network", italy, quality = 500, network = true)
    private val itMissing = voice("it-missing", italy, quality = 500, notInstalled = true)
    private val itSwiss = voice("it-ch", Locale("it", "CH"), quality = 500)
    private val enUs = voice("en-us", Locale.US)

    @Test
    fun offlineVoices_dropNetworkAndNotDownloaded_andOtherLanguages() {
        val list = offlineVoicesFor(listOf(itLocal, itNetwork, itMissing, enUs), italy)
        assertEquals(listOf(itLocal), list)
    }

    @Test
    fun offlineVoices_ownCountryFirst_thenQuality_thenName() {
        val list = offlineVoicesFor(listOf(itSwiss, itLocal, itHigh), italy)
        assertEquals(listOf(itHigh, itLocal, itSwiss), list)
    }

    @Test
    fun pick_keepsPreferredOfflineVoice() {
        assertEquals(itLocal, pickVoice(listOf(itHigh, itLocal), italy, preferred = "it-local"))
    }

    @Test
    fun pick_ignoresPreferredNetworkVoice() {
        // Stored earlier or set by another app: a network voice is never used.
        assertEquals(itLocal, pickVoice(listOf(itLocal, itNetwork), italy, preferred = "it-network"))
    }

    @Test
    fun pick_withoutPreference_takesFirstListed() {
        assertEquals(itHigh, pickVoice(listOf(itLocal, itHigh), italy, preferred = null))
    }

    @Test
    fun pick_noOfflineVoiceForLanguage_isNull() {
        assertNull(pickVoice(listOf(itNetwork, itMissing, enUs), italy, preferred = null))
    }

    @Test
    fun fallback_prefersEngineDefaultLanguage_thenEnglish() {
        val deDe = voice("de-de", Locale.GERMANY)
        assertEquals(deDe, fallbackOfflineVoice(listOf(enUs, deDe), Locale.GERMANY))
        assertEquals(enUs, fallbackOfflineVoice(listOf(enUs, deDe), Locale.FRANCE))
    }

    @Test
    fun fallback_onlyNetworkVoices_isNull() {
        assertNull(fallbackOfflineVoice(listOf(itNetwork, itMissing), italy))
    }
}
