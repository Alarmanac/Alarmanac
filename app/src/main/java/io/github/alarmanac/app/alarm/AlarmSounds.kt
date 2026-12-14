package io.github.alarmanac.app.alarm

/**
 * Order in which the ringing alarm tries its sounds: the one chosen for the alarm
 * (if any), then the [systemDefaults] in their order. Missing entries and repeats are
 * skipped, so a sound that fails is not tried twice.
 */
fun <T : Any> soundCandidates(chosen: T?, systemDefaults: List<T?>): List<T> =
    (listOf(chosen) + systemDefaults).filterNotNull().distinct()
