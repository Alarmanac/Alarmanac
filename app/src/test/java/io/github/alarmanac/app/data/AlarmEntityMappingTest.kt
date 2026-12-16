package io.github.alarmanac.app.data

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmEntityMappingTest {

    @Test
    fun dayMask_emptySet_isZero() {
        assertEquals(0, emptySet<DayOfWeek>().toDayMask())
        assertEquals(emptySet<DayOfWeek>(), 0.toDaySet())
    }

    @Test
    fun dayMask_mondayIsBit0_sundayIsBit6() {
        assertEquals(0b0000001, setOf(MONDAY).toDayMask())
        assertEquals(0b1000000, setOf(SUNDAY).toDayMask())
        assertEquals(0b1111111, DayOfWeek.entries.toSet().toDayMask())
    }

    @Test
    fun dayMask_roundTripsEverySubset() {
        for (mask in 0..0b1111111) {
            assertEquals(mask, mask.toDaySet().toDayMask())
        }
    }

    @Test
    fun dayMask_ignoresUnknownHighBits() {
        assertEquals(setOf(MONDAY), (0b1_0000001).toDaySet())
    }

    @Test
    fun alarm_roundTripsThroughEntity() {
        val alarm = Alarm(
            id = 42,
            hour = 6,
            minute = 45,
            repeatDays = setOf(MONDAY, FRIDAY),
            enabled = false,
            label = "Gym",
            readBriefing = true,
            snoozedUntil = 1_700_000_000_000,
            ringtoneUri = "content://media/internal/audio/media/9",
            volumeRampSeconds = 120,
        )
        assertEquals(alarm, alarm.toEntity().toAlarm())
        assertEquals(0b0010001, alarm.toEntity().repeatDays)
    }

    @Test
    fun color_isStoredByKey_andUnknownKeysReadAsNoColor() {
        val alarm = Alarm(id = 1, hour = 7, minute = 0, color = AlarmColor.TEAL)
        assertEquals("teal", alarm.toEntity().color)
        assertEquals(alarm, alarm.toEntity().toAlarm())
        assertEquals(null, Alarm(id = 1, hour = 7, minute = 0).toEntity().color)
        assertEquals(null, alarm.toEntity().copy(color = "magenta").toAlarm().color)
    }
}
