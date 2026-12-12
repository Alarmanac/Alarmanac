package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import java.time.DayOfWeek.MONDAY
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AfterRingTest {

    private val rome = ZoneId.of("Europe/Rome")

    /** Monday 2026-12-14 07:00, when the alarm rang. */
    private val ringTime = ZonedDateTime.of(2026, 12, 14, 7, 0, 0, 0, rome)
    private val ringMillis = ringTime.toInstant().toEpochMilli()

    private val oneShot = Alarm(id = 1, hour = 7, minute = 0)
    private val repeating = Alarm(id = 2, hour = 7, minute = 0, repeatDays = setOf(MONDAY))

    @Test
    fun dismiss_oneShot_isDisabled() {
        val after = oneShot.afterDismiss()
        assertFalse(after.enabled)
        assertNull(nextTrigger(after, ringTime.plusMinutes(1)))
    }

    @Test
    fun dismiss_repeating_staysEnabledForNextWeek() {
        val after = repeating.afterDismiss()
        assertTrue(after.enabled)
        assertEquals(ringTime.plusWeeks(1), nextTrigger(after, ringTime.plusMinutes(1)))
    }

    @Test
    fun snooze_ringsAgainTenMinutesLater() {
        val after = oneShot.afterSnooze(ringMillis)
        assertTrue(after.enabled)
        assertEquals(ringTime.plusMinutes(10), nextTrigger(after, ringTime.plusMinutes(1)))
    }

    @Test
    fun snooze_thenDismiss_clearsSnooze() {
        val snoozed = repeating.afterSnooze(ringMillis)
        val after = snoozed.afterDismiss()
        assertNull(after.snoozedUntil)
        assertEquals(ringTime.plusWeeks(1), nextTrigger(after, ringTime.plusMinutes(11)))
    }

    @Test
    fun snooze_thenDismiss_oneShotIsDisabled() {
        assertFalse(oneShot.afterSnooze(ringMillis).afterDismiss().enabled)
    }

    @Test
    fun snooze_isRelativeToPressTime() {
        val pressed = ringMillis + 90_000 // pressed 1.5 minutes after ringing started
        val after = repeating.afterSnooze(pressed)
        assertEquals(Instant.ofEpochMilli(pressed).plusSeconds(600).toEpochMilli(), after.snoozedUntil)
    }

    @Test
    fun dismiss_disabledAlarm_staysDisabled() {
        assertFalse(repeating.copy(enabled = false).afterDismiss().enabled)
    }
}
