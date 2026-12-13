package io.github.alarmanac.app.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BriefingVolumeTest {

    /** [accepts] false simulates Android ignoring the change. */
    private class FakeStream(override var current: Int, var accepts: Boolean = true) : VolumeStream {
        val changes = mutableListOf<Int>()
        override fun set(index: Int): Boolean {
            changes += index
            if (accepts) current = index
            return accepts
        }
    }

    @Test
    fun finish_restoresVolumeFromStart() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream).apply { start() }
        stream.current = 4 // Volume keys during the briefing.
        assertTrue(volume.finish())
        assertEquals(6, stream.current)
    }

    @Test
    fun finish_withoutChanges_touchesNothing() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream).apply { start() }
        assertTrue(volume.finish())
        assertEquals(emptyList<Int>(), stream.changes)
    }

    @Test
    fun finish_reportsIgnoredRestore() {
        val stream = FakeStream(current = 6, accepts = false)
        val volume = BriefingVolume(stream).apply { start() }
        stream.current = 8
        assertFalse(volume.finish())
    }

    @Test
    fun finish_twiceOrWithoutStart_isSafe() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream)
        assertTrue(volume.finish())
        volume.start()
        stream.current = 7
        volume.finish()
        stream.current = 3 // The user changes the volume later, outside the briefing.
        volume.finish()
        assertEquals(3, stream.current)
        assertEquals(listOf(6), stream.changes)
    }

    @Test
    fun start_twice_keepsFirstVolume() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream)
        volume.start()
        stream.current = 7
        volume.start()
        volume.finish()
        assertEquals(6, stream.current)
    }
}
