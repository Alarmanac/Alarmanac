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
 * Plans and removes the upcoming-alarm notification of each alarm; a wrapper so that
 * [AlarmScheduler] can be unit-tested. The Android implementation is [SystemUpcomingNotices].
 */
interface UpcomingNotices {
    /**
     * Shows the notification for [alarmId] at [showAtMillis] (at once if that is not in the
     * future). Removes the one already shown for this alarm, which may be out of date.
     */
    fun set(alarmId: Long, showAtMillis: Long)

    /** Cancels the planned notification and removes the shown one, if any. */
    fun cancel(alarmId: Long)

    /** For tests and for code that has no notifications. */
    object None : UpcomingNotices {
        override fun set(alarmId: Long, showAtMillis: Long) = Unit
        override fun cancel(alarmId: Long) = Unit
    }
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
    private val notices: UpcomingNotices = UpcomingNotices.None,
    /** Lead time of the upcoming-alarm notification, read from the options when needed. */
    private val noticeMinutes: suspend () -> Int = { 0 },
    /** Called after every change, e.g. to redraw the clock widget with the next alarm. */
    private val afterChange: () -> Unit = {},
    // Last, so that tests can pass the clock as a trailing lambda.
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    /**
     * Schedules the next occurrence of [alarm], or cancels it if the alarm is disabled,
     * and plans (or cancels) its upcoming-alarm notification.
     */
    suspend fun schedule(alarm: Alarm) {
        val time = now()
        val next = nextTrigger(alarm, time)
        if (next == null) {
            clock.cancel(alarm.id)
        } else {
            clock.set(alarm.id, next.toInstant().toEpochMilli())
        }
        val notice = upcomingNotice(alarm, time, noticeMinutes())
        if (notice == null) {
            notices.cancel(alarm.id)
        } else {
            notices.set(alarm.id, notice.showAt.toInstant().toEpochMilli())
        }
        afterChange()
    }

    fun cancel(alarmId: Long) {
        clock.cancel(alarmId)
        notices.cancel(alarmId)
        afterChange()
    }
}
