package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm

/** Snooze length in the MVP (fixed). */
const val SNOOZE_MINUTES = 10L

/** How long an alarm rings before it stops by itself (treated as dismissed). */
const val RING_TIMEOUT_MINUTES = 10L

/**
 * State of an alarm after it was dismissed (or stopped by itself): a one-shot
 * alarm is switched off, a repeating one stays on for its next day. Any snooze
 * is cleared. Scheduling the result gives the next ring time.
 */
fun Alarm.afterDismiss(): Alarm = copy(
    enabled = enabled && isRepeating,
    snoozedUntil = null,
)

/** State of an alarm after Snooze was pressed at [nowMillis] (epoch millis). */
fun Alarm.afterSnooze(nowMillis: Long): Alarm = copy(
    snoozedUntil = nowMillis + SNOOZE_MINUTES * 60_000,
)
