package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Returns the next time [alarm] should ring after [now], in the time zone of [now],
 * or null if the alarm is disabled.
 *
 * Rules:
 * - A snooze ([Alarm.snoozedUntil]) that is still in the future wins.
 * - One-shot alarm: today at hour:minute if strictly after [now], otherwise tomorrow.
 * - Repeating alarm: the earliest day, today included, whose day of week is in
 *   [Alarm.repeatDays] and whose time is strictly after [now].
 * - A skipped ring ([Alarm.skippedUntil]) still in the future: the search starts
 *   from that ring instead of [now], so the ring itself is left out.
 *
 * Daylight saving time:
 * - Gap (spring forward): a local time that does not exist is shifted forward by the
 *   length of the gap, e.g. 02:30 on the change day in Europe/Rome rings at 03:30.
 * - Overlap (fall back): a local time that occurs twice rings once, at the first
 *   occurrence (the earlier offset).
 */
fun nextTrigger(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
    if (!alarm.enabled) return null

    alarm.snoozedUntil?.let { millis ->
        val snooze = Instant.ofEpochMilli(millis).atZone(now.zone)
        if (snooze.isAfter(now)) return snooze
    }

    // "after" is the instant the next ring must come after: now, or the skipped ring.
    val skipped = alarm.skippedUntil?.let { Instant.ofEpochMilli(it).atZone(now.zone) }
    val after = if (skipped != null && skipped.isAfter(now)) skipped else now

    val time = LocalTime.of(alarm.hour, alarm.minute)
    val today = after.toLocalDate()

    if (!alarm.isRepeating) {
        val candidate = atLocal(today, time, now)
        return if (candidate.isAfter(after)) candidate else atLocal(today.plusDays(1), time, now)
    }

    // 0..7: if today is the only repeat day and its time has passed, the answer is in 7 days.
    for (offset in 0L..7L) {
        val date = today.plusDays(offset)
        if (date.dayOfWeek !in alarm.repeatDays) continue
        val candidate = atLocal(date, time, now)
        if (candidate.isAfter(after)) return candidate
    }
    return null // Unreachable: a non-empty repeat set always matches within 8 days.
}

private fun atLocal(date: LocalDate, time: LocalTime, now: ZonedDateTime): ZonedDateTime =
    ZonedDateTime.of(date, time, now.zone).withEarlierOffsetAtOverlap()
