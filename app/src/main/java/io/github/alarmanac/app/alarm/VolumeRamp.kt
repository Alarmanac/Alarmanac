package io.github.alarmanac.app.alarm

import kotlin.math.pow

/** Durations offered for the gradually increasing volume, in seconds; 0 = off. */
val VOLUME_RAMP_CHOICES: List<Int> = listOf(0, 30, 60, 120)

/** Player volume at the start of a ramp: about -30 dB, quiet but audible. */
const val VOLUME_RAMP_START = 0.03f

/**
 * Player volume (0..1, applied on top of the alarm volume set by the user) after
 * [elapsedMs] of a ramp lasting [rampMs]. The volume grows exponentially, from
 * [VOLUME_RAMP_START] to 1, because loudness is perceived on a logarithmic scale: a
 * straight line would sound loud after a few seconds and then barely change.
 * Without a ramp ([rampMs] <= 0) it is always 1.
 */
fun rampVolume(elapsedMs: Long, rampMs: Long): Float {
    if (rampMs <= 0 || elapsedMs >= rampMs) return 1f
    val progress = elapsedMs.coerceAtLeast(0).toFloat() / rampMs
    return VOLUME_RAMP_START * (1f / VOLUME_RAMP_START).pow(progress)
}
