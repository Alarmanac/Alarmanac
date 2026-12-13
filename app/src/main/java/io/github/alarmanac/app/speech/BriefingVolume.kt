package io.github.alarmanac.app.speech

/** A volume stream (in practice the alarm stream) that can be read and changed. */
interface VolumeStream {
    val min: Int
    val max: Int
    val current: Int

    /** Sets the volume to [index], already within [min]..[max]. */
    fun set(index: Int)
}

/**
 * Volume changes made with the volume keys while the briefing is spoken. The voice
 * follows every step at once; [finish] puts back the volume that was set when the
 * briefing started, so the next alarm is never made silent (or louder) by mistake.
 */
class BriefingVolume(private val stream: VolumeStream) {

    private var original: Int? = null

    /** Remembers the current volume. Call once when the briefing starts. */
    fun start() {
        if (original == null) original = stream.current
    }

    /**
     * Moves the volume one step up (positive [direction]) or down (negative), never
     * below the stream's minimum or above its maximum. Returns the new volume.
     */
    fun adjust(direction: Int): Int {
        val step = direction.coerceIn(-1, 1)
        val target = (stream.current + step).coerceIn(stream.min, stream.max)
        if (target != stream.current) stream.set(target)
        return target
    }

    /** Restores the volume saved by [start]. Safe to call more than once. */
    fun finish() {
        val saved = original ?: return
        original = null
        if (stream.current != saved) stream.set(saved)
    }
}
