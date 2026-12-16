package io.github.alarmanac.app.data

import java.time.DayOfWeek

/**
 * An alarm as the user configured it.
 *
 * @property hour hour of day, 0-23, in the device's current time zone.
 * @property minute minute, 0-59.
 * @property repeatDays days on which the alarm repeats; empty means a one-shot alarm.
 * @property readBriefing whether today's calendar events are read aloud after dismissal.
 * @property snoozedUntil epoch millis of a pending snooze, or null if not snoozed.
 * @property ringtoneUri sound chosen in the ringtone picker, or null for the device's
 *   default alarm sound. It may stop being playable (for example, a deleted file).
 * @property volumeRampSeconds seconds over which the sound grows to full volume; 0 = off.
 * @property skippedUntil epoch millis of a ring the user chose to skip ("Skip" in the
 *   upcoming-alarm notification), or null. Only that ring is skipped: [nextTrigger] looks
 *   for the first ring after it.
 * @property vibrate whether the phone vibrates while the alarm rings. Without any
 *   playable sound it vibrates anyway, so that the alarm is never silent.
 * @property color color shown in the list and on the ring screen, or null for none.
 */
data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val enabled: Boolean = true,
    val label: String = "",
    val readBriefing: Boolean = false,
    val snoozedUntil: Long? = null,
    val ringtoneUri: String? = null,
    val volumeRampSeconds: Int = 0,
    val skippedUntil: Long? = null,
    val vibrate: Boolean = true,
    val color: AlarmColor? = null,
) {
    init {
        require(hour in 0..23) { "hour must be in 0..23, was $hour" }
        require(minute in 0..59) { "minute must be in 0..59, was $minute" }
        require(volumeRampSeconds >= 0) { "volumeRampSeconds must be >= 0, was $volumeRampSeconds" }
    }

    val isRepeating: Boolean
        get() = repeatDays.isNotEmpty()
}
