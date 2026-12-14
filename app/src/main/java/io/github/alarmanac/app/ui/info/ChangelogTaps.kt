package io.github.alarmanac.app.ui.info

/** Counts taps on the "What's new" text. */
class ChangelogTaps(private val needed: Int = 20, private val quietTaps: Int = 3) {
    private var taps = 0

    /** True if the count should be shown after the tap that left [left] taps. */
    fun showsCount(left: Int): Boolean = left in 1..(needed - quietTaps - 1)

    /** Records a tap; returns the taps still needed, 0 when complete (then it starts over). */
    fun tap(): Int {
        taps++
        val left = needed - taps
        if (left <= 0) taps = 0
        return left.coerceAtLeast(0)
    }
}

/** One moment of a slide show: which picture, and how visible it is over black (0..1). */
data class SlidePosition(val index: Int, val alpha: Float)

/**
 * Slide show of [count] pictures, [slideMs] each: every picture fades in from black
 * during the first [fadeInMs], stays, and fades back to black during the last [fadeOutMs].
 * Returns null once the last picture has faded out.
 */
fun slidePosition(
    elapsedMs: Long,
    count: Int,
    slideMs: Long = 1_000,
    fadeInMs: Long = 100,
    fadeOutMs: Long = 80,
): SlidePosition? {
    if (elapsedMs < 0) return SlidePosition(0, 0f)
    val index = (elapsedMs / slideMs).toInt()
    if (index >= count) return null
    val inSlide = elapsedMs % slideMs
    val alpha = when {
        inSlide < fadeInMs -> inSlide.toFloat() / fadeInMs
        inSlide > slideMs - fadeOutMs -> (slideMs - inSlide).toFloat() / fadeOutMs
        else -> 1f
    }
    return SlidePosition(index, alpha)
}
