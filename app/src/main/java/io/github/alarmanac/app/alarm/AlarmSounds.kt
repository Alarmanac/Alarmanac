package io.github.alarmanac.app.alarm

/**
 * Order in which the ringing alarm tries its sounds: the one chosen for the alarm
 * (if any), then the [systemDefaults] in their order, and last the sound [bundled] with
 * the app, which is always there. Missing entries and repeats are skipped, so a sound
 * that fails is not tried twice. Only if all of them fail does the alarm just vibrate.
 */
fun <T : Any> soundCandidates(chosen: T?, systemDefaults: List<T?>, bundled: T): List<T> =
    (listOf(chosen) + systemDefaults + bundled).filterNotNull().distinct()
