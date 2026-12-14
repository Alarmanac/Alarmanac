package io.github.alarmanac.app.ui.edit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.IntentCompat
import androidx.core.net.toUri

/** What the user picked: [uri] is the sound, or null for the device's default alarm sound. */
data class RingtonePick(val uri: String?)

/**
 * Opens the system's sound picker for alarm sounds (RingtoneManager.ACTION_RINGTONE_PICKER).
 * Input: the alarm's current sound (null = default). Output: null if the user cancelled.
 * "Silent" is not offered, because an alarm must make a sound.
 */
class PickAlarmRingtone : ActivityResultContract<String?, RingtonePick?>() {

    override fun createIntent(context: Context, input: String?): Intent =
        Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
            .putExtra(
                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                input?.toUri() ?: Settings.System.DEFAULT_ALARM_ALERT_URI,
            )

    override fun parseResult(resultCode: Int, intent: Intent?): RingtonePick? {
        if (resultCode != Activity.RESULT_OK || intent == null) return null
        val picked = IntentCompat.getParcelableExtra(intent, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        return RingtonePick(pickedRingtone(picked?.toString(), Settings.System.DEFAULT_ALARM_ALERT_URI.toString()))
    }
}

/**
 * Turns the picker's answer into the value stored for the alarm: null (the default alarm
 * sound) when the user picked "Default", or "Silent" despite it being hidden; otherwise [picked].
 */
fun pickedRingtone(picked: String?, defaultAlarmUri: String): String? =
    picked?.takeUnless { it == defaultAlarmUri }
