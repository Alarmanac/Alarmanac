package io.github.alarmanac.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.alarmanac.app.MainActivity

/**
 * [ExactAlarmClock] backed by [AlarmManager.setAlarmClock]: exact, allowed in Doze,
 * and shown by the system as the next alarm (status bar, lock screen).
 *
 * Needs USE_EXACT_ALARM (API 33+, granted at install) or SCHEDULE_EXACT_ALARM
 * (API 31-32, can be revoked by the user; handled in a later step).
 */
class SystemExactAlarmClock(context: Context) : ExactAlarmClock {

    private val context = context.applicationContext
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun set(alarmId: Long, triggerAtMillis: Long) {
        if (!alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Exact alarm permission missing; alarm $alarmId not scheduled")
            return
        }
        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent())
        try {
            alarmManager.setAlarmClock(info, fireIntent(alarmId))
        } catch (e: SecurityException) {
            // The permission can be revoked between the check and the call.
            Log.w(TAG, "Exact alarm permission revoked; alarm $alarmId not scheduled", e)
        }
    }

    override fun cancel(alarmId: Long) {
        alarmManager.cancel(fireIntent(alarmId))
    }

    /** One PendingIntent per alarm: the request code and the data URI both carry the id. */
    private fun fireIntent(alarmId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        alarmId.toInt(),
        AlarmReceiver.intent(context, alarmId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Opened when the user taps the next-alarm info in the system UI. */
    private fun showIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val TAG = "SystemExactAlarmClock"
    }
}
