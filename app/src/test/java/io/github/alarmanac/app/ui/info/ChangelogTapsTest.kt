package io.github.alarmanac.app.ui.info

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogTapsTest {

    @Test
    fun countsDownFrom19ToZero() {
        val taps = ChangelogTaps()
        assertEquals((19 downTo 0).toList(), List(20) { taps.tap() })
    }

    @Test
    fun firstThreeTapsAreSilent() {
        val taps = ChangelogTaps()
        val shown = List(20) { taps.tap() }.filter { taps.showsCount(it) }
        assertEquals((16 downTo 1).toList(), shown)
    }

    @Test
    fun startsOverAfterCompleting() {
        val taps = ChangelogTaps()
        repeat(20) { taps.tap() }
        assertEquals(19, taps.tap())
    }
}

class SlidePositionTest {

    @Test
    fun eachPictureFadesInHoldsAndFadesOut() {
        assertEquals(SlidePosition(0, 0f), slidePosition(0, count = 4))
        assertEquals(0.5f, slidePosition(50, count = 4)!!.alpha, 0.001f)
        assertEquals(SlidePosition(0, 1f), slidePosition(500, count = 4))
        assertEquals(0.25f, slidePosition(980, count = 4)!!.alpha, 0.001f)
        assertEquals(1f, slidePosition(919, count = 4)!!.alpha, 0.001f)
    }

    @Test
    fun picturesFollowInOrder() {
        assertEquals(listOf(0, 1, 2, 3), listOf(500L, 1_500L, 2_500L, 3_500L).map { slidePosition(it, count = 4)!!.index })
    }

    @Test
    fun endsAfterTheLastPicture() {
        assertEquals(null, slidePosition(4_000, count = 4))
        assertEquals(null, slidePosition(10_000, count = 4))
    }
}
