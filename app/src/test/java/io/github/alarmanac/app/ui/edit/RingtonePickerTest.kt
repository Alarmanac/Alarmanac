package io.github.alarmanac.app.ui.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RingtonePickerTest {

    private val default = "content://settings/system/alarm_alert"

    @Test
    fun pickedSound_isStored() {
        val sound = "content://media/internal/audio/media/7"
        assertEquals(sound, pickedRingtone(sound, default))
    }

    @Test
    fun pickedDefault_isStoredAsNull() {
        assertNull(pickedRingtone(default, default))
    }

    @Test
    fun pickedSilent_fallsBackToDefault() {
        assertNull(pickedRingtone(null, default))
    }
}
