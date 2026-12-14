package io.github.alarmanac.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmSoundsTest {

    private val defaults = listOf("alarm", "ringtone", "notification")

    @Test
    fun noChosenSound_triesSystemDefaultsInOrder() {
        assertEquals(defaults, soundCandidates(null, defaults))
    }

    @Test
    fun chosenSound_isTriedFirst_thenTheDefaults() {
        assertEquals(listOf("mine") + defaults, soundCandidates("mine", defaults))
    }

    @Test
    fun missingDefaults_areSkipped() {
        assertEquals(listOf("mine", "notification"), soundCandidates("mine", listOf(null, null, "notification")))
    }

    @Test
    fun soundEqualToADefault_isTriedOnlyOnce() {
        assertEquals(defaults, soundCandidates("alarm", defaults))
    }
}
