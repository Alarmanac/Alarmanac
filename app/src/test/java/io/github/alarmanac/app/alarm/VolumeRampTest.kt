package io.github.alarmanac.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeRampTest {

    private val ramp = 60_000L

    @Test
    fun off_isAlwaysFullVolume() {
        assertEquals(1f, rampVolume(0, 0), 0f)
        assertEquals(1f, rampVolume(5_000, 0), 0f)
    }

    @Test
    fun start_isQuietButNotSilent() {
        assertEquals(VOLUME_RAMP_START, rampVolume(0, ramp), 1e-6f)
        assertTrue(rampVolume(0, ramp) > 0f)
    }

    @Test
    fun end_andAfter_isFullVolume() {
        assertEquals(1f, rampVolume(ramp, ramp), 0f)
        assertEquals(1f, rampVolume(ramp * 10, ramp), 0f)
    }

    @Test
    fun middle_isTheGeometricMean() {
        // Exponential growth: halfway in time is halfway in decibels.
        assertEquals(kotlin.math.sqrt(VOLUME_RAMP_START), rampVolume(ramp / 2, ramp), 1e-4f)
    }

    @Test
    fun volume_neverDecreasesAndStaysInRange() {
        var previous = 0f
        for (elapsed in 0..ramp step 250) {
            val volume = rampVolume(elapsed, ramp)
            assertTrue(volume >= previous)
            assertTrue(volume in 0f..1f)
            previous = volume
        }
    }

    @Test
    fun negativeElapsed_isTreatedAsStart() {
        assertEquals(VOLUME_RAMP_START, rampVolume(-1_000, ramp), 1e-6f)
    }

    @Test
    fun choices_startWithOff() {
        assertEquals(listOf(0, 30, 60, 120), VOLUME_RAMP_CHOICES)
    }
}
