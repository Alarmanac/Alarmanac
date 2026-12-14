package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.ZonedDateTime

/**
 * Thin wrapper over the system alarm service, so that [AlarmScheduler] can be unit-tested.
 * The Android implementation is [SystemExactAlarmClock].
 */
interface ExactAlarmClock {
    /** Registers (or replaces) the alarm with this id to fire at [triggerAtMillis] (epoch millis). */
    fun set(alarmId: Long, triggerAtMillis: Long)

    /** Removes the alarm with this id; does nothing if none is registered. */
    fun cancel(alarmId: Long)
}

/**
 * Keeps the system alarm for one [Alarm] in sync with its settings.
 *
 * Only the next occurrence is registered with the system. When the alarm is dismissed,
 * snoozed or stops by itself, the ringing service saves it again, which schedules the
 * next one. Time-zone and clock changes, reboots and app updates are handled by
 * [RescheduleReceiver], which calls this again for every alarm.
 *
 * @param now current time in the device's time zone; a parameter for tests.
 */
class AlarmScheduler(
    private val clock: ExactAlarmClock,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    /** Schedules the next occurrence of [alarm], or cancels it if the alarm is disabled. */
    fun schedule(alarm: Alarm) {
        val next = nextTrigger(alarm, now())
        if (next == null) {
            clock.cancel(alarm.id)
        } else {
            clock.set(alarm.id, next.toInstant().toEpochMilli())
        }
    }

    fun cancel(alarmId: Long) = clock.cancel(alarmId)
}
