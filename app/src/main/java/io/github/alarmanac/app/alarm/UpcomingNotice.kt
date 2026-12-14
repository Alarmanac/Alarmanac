package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** Lead times offered in the options for the upcoming-alarm notification; 0 = off. */
val UPCOMING_NOTICE_CHOICES = listOf(0, 30, 60, 120)

/** Default lead time in minutes. */
const val DEFAULT_UPCOMING_NOTICE_MINUTES = 60

/** When to show the upcoming-alarm notification for one ring. */
data class UpcomingNotice(val showAt: ZonedDateTime, val ring: ZonedDateTime)

/**
 * The upcoming-alarm notification for the next ring of [alarm], or null if there is
 * none: alarm off, lead time 0, or the next ring is a snooze (the snooze has its own
 * notification).
 *
 * The lead time is real elapsed time, so "1 hour before" stays 60 minutes across a
 * daylight-saving change. If the ring is closer than the lead time (an alarm set for
 * 20 minutes from now), the notification is shown at once ([now]).
 */
fun upcomingNotice(alarm: Alarm, now: ZonedDateTime, leadMinutes: Int): UpcomingNotice? {
    if (leadMinutes <= 0) return null
    val ring = nextTrigger(alarm, now) ?: return null
    val snooze = alarm.snoozedUntil?.let { Instant.ofEpochMilli(it) }
    if (snooze != null && ring.toInstant() == snooze) return null
    val showAt = ring.minus(Duration.ofMinutes(leadMinutes.toLong()))
    return UpcomingNotice(showAt = if (showAt.isAfter(now)) showAt else now, ring = ring)
}

/**
 * If the user skipped the next ring of [alarm] and that ring is still ahead, the ring
 * that comes after it (shown in the alarm list with "Undo"); otherwise null.
 */
fun nextRingAfterSkip(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
    val skipped = alarm.skippedUntil ?: return null
    if (!alarm.enabled || skipped <= now.toInstant().toEpochMilli()) return null
    return nextTrigger(alarm, now)
}
