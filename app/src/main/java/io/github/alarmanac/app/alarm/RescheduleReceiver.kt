package io.github.alarmanac.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.alarmanac.app.AlarmanacApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules all alarms after events that delete or shift system alarms: reboot,
 * clock or time-zone change, app update, and (API 31-32) the exact-alarm permission
 * being granted again.
 *
 * After a reboot this runs only once the user has unlocked the phone the first time:
 * alarms are stored in credential-encrypted storage, which is not readable before.
 */
class RescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val app = context.applicationContext as AlarmanacApplication
        // goAsync() keeps the receiver alive while the database is read on another thread.
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                rescheduleAll(app.alarmRepository, app.alarmScheduler)
                Log.i(TAG, "Alarms rescheduled after ${intent.action}")
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "Alarmanac"

        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
