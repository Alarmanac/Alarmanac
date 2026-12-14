package io.github.alarmanac.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.util.Log

/**
 * [UpcomingNotices] backed by [AlarmManager.setExactAndAllowWhileIdle]: at the planned
 * time [UpcomingNoticeReceiver] shows the notification. Exact, so that it is not delayed
 * by Doze; this uses the same exact-alarm permission as the alarms themselves.
 */
class SystemUpcomingNotices(context: Context) : UpcomingNotices {

    private val context = context.applicationContext
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun set(alarmId: Long, showAtMillis: Long) {
        removeShown(context, alarmId)
        if (!alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Exact alarm permission missing; no upcoming notice for alarm $alarmId")
            return
        }
        try {
            // A time in the past fires at once: that is the "ring closer than the lead
            // time" case.
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, showAtMillis, showIntent(alarmId))
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission revoked; no upcoming notice for alarm $alarmId", e)
        }
    }

    override fun cancel(alarmId: Long) {
        alarmManager.cancel(showIntent(alarmId))
        removeShown(context, alarmId)
    }

    private fun showIntent(alarmId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        alarmId.toInt(),
        UpcomingNoticeReceiver.showIntent(context, alarmId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val TAG = "Alarmanac"

        /** Removes the upcoming-alarm notification of [alarmId] if it is shown. */
        fun removeShown(context: Context, alarmId: Long) {
            context.getSystemService(NotificationManager::class.java)
                .cancel(AlarmNotifications.UPCOMING_TAG, alarmId.toInt())
        }
    }
}
