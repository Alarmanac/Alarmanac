package io.github.alarmanac.app.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class BriefingVolumeTest {

    private class FakeStream(override var current: Int, override val min: Int = 1, override val max: Int = 15) :
        VolumeStream {
        val changes = mutableListOf<Int>()
        override fun set(index: Int) {
            changes += index
            current = index
        }
    }

    @Test
    fun keys_changeVolumeOneStepAtATime() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream).apply { start() }
        assertEquals(7, volume.adjust(1))
        assertEquals(8, volume.adjust(+5))
        assertEquals(7, volume.adjust(-1))
        assertEquals(listOf(7, 8, 7), stream.changes)
    }

    @Test
    fun keys_stayWithinMinAndMax() {
        val stream = FakeStream(current = 1, min = 1, max = 2)
        val volume = BriefingVolume(stream).apply { start() }
        assertEquals(1, volume.adjust(-1))
        assertEquals(2, volume.adjust(1))
        assertEquals(2, volume.adjust(1))
        assertEquals(listOf(2), stream.changes)
    }

    @Test
    fun finish_restoresVolumeFromStart() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream).apply { start() }
        volume.adjust(-1)
        volume.adjust(-1)
        volume.finish()
        assertEquals(6, stream.current)
    }

    @Test
    fun finish_withoutChanges_touchesNothing() {
        val stream = FakeStream(current = 6)
        BriefingVolume(stream).apply { start(); finish() }
        assertEquals(emptyList<Int>(), stream.changes)
    }

    @Test
    fun finish_twiceOrWithoutStart_isSafe() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream)
        volume.finish()
        volume.start()
        volume.adjust(1)
        volume.finish()
        stream.set(3) // The user changes the volume later, outside the briefing.
        volume.finish()
        assertEquals(3, stream.current)
    }

    @Test
    fun start_twice_keepsFirstVolume() {
        val stream = FakeStream(current = 6)
        val volume = BriefingVolume(stream)
        volume.start()
        volume.adjust(1)
        volume.start()
        volume.finish()
        assertEquals(6, stream.current)
    }
}
