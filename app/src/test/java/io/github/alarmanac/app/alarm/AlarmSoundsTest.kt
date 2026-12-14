package io.github.alarmanac.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmSoundsTest {

    private val defaults = listOf("alarm", "ringtone", "notification")
    private val bundled = "bundled"

    @Test
    fun noChosenSound_triesSystemDefaultsInOrder_thenTheBundledSound() {
        assertEquals(defaults + bundled, soundCandidates(null, defaults, bundled))
    }

    @Test
    fun chosenSound_isTriedFirst() {
        assertEquals(listOf("mine") + defaults + bundled, soundCandidates("mine", defaults, bundled))
    }

    @Test
    fun missingDefaults_areSkipped() {
        assertEquals(
            listOf("mine", "notification", bundled),
            soundCandidates("mine", listOf(null, null, "notification"), bundled),
        )
    }

    @Test
    fun noSystemSoundAtAll_stillHasTheBundledSound() {
        assertEquals(listOf(bundled), soundCandidates(null, listOf(null, null, null), bundled))
    }

    @Test
    fun bundledSound_isAlwaysLast() {
        assertEquals(bundled, soundCandidates("mine", defaults, bundled).last())
    }

    @Test
    fun soundEqualToADefault_isTriedOnlyOnce() {
        assertEquals(defaults + bundled, soundCandidates("alarm", defaults, bundled))
    }
}
