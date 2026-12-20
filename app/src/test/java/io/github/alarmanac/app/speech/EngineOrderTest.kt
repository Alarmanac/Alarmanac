package io.github.alarmanac.app.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineOrderTest {

    private val samsung = "com.samsung.SMT"
    private val espeak = "com.reecedunn.espeak"

    @Test
    fun defaultFirst_thenGoogle_thenTheOthers() {
        assertEquals(
            listOf(samsung, GOOGLE_TTS_ENGINE, espeak),
            engineOrder(samsung, listOf(espeak, samsung, GOOGLE_TTS_ENGINE)),
        )
    }

    @Test
    fun googleAsDefault_isNotRepeated() {
        assertEquals(listOf(GOOGLE_TTS_ENGINE, espeak), engineOrder(GOOGLE_TTS_ENGINE, listOf(GOOGLE_TTS_ENGINE, espeak)))
    }

    @Test
    fun googleNotInstalled_isNotTried() {
        assertEquals(listOf(samsung, espeak), engineOrder(samsung, listOf(samsung, espeak)))
    }

    @Test
    fun unknownDefault_triesTheInstalledOnes() {
        assertEquals(listOf(GOOGLE_TTS_ENGINE, espeak), engineOrder(null, listOf(espeak, GOOGLE_TTS_ENGINE)))
    }
}
