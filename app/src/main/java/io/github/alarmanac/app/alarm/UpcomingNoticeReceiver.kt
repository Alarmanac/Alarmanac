package io.github.alarmanac.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import io.github.alarmanac.app.AlarmanacApplication
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Shows the upcoming-alarm notification when [SystemUpcomingNotices] planned it, and
 * handles its Skip button.
 *
 * Both actions read the alarm again, because it may have changed since the notification
 * was planned or shown.
 */
class UpcomingNoticeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        val app = context.applicationContext as AlarmanacApplication
        // goAsync() keeps the receiver alive while the database is read on another thread.
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ACTION_SHOW -> show(app, alarmId)
                    ACTION_SKIP -> skip(app, alarmId, intent.getLongExtra(EXTRA_RING_AT, -1L))
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun show(app: AlarmanacApplication, alarmId: Long) {
        val alarm = app.alarmRepository.get(alarmId) ?: return
        val settings = app.settingsRepository.settings.first()
        val now = ZonedDateTime.now()
        val notice = upcomingNotice(alarm, now, settings.upcomingNoticeMinutes) ?: return
        if (notice.showAt.isAfter(now.plusMinutes(1))) {
            // Too early, for example after a clock change: plan it again.
            app.alarmScheduler.schedule(alarm)
            return
        }
        AlarmNotifications.showUpcoming(app, alarm, notice.ring, settings.timeFormat)
    }

    private suspend fun skip(app: AlarmanacApplication, alarmId: Long, ringAt: Long) {
        SystemUpcomingNotices.removeShown(app, alarmId)
        val alarm = app.alarmRepository.get(alarmId) ?: return
        val next = nextTrigger(alarm, ZonedDateTime.now())?.toInstant()?.toEpochMilli()
        if (next == null || next != ringAt) {
            // The notification was out of date: the alarm changed or already rang.
            Log.i(TAG, "Skip ignored for alarm $alarmId: the next ring is no longer $ringAt")
            return
        }
        // Saving reschedules the alarm and plans the notification of the following ring.
        if (alarm.isRepeating) {
            app.alarmRepository.save(alarm.copy(skippedUntil = ringAt))
        } else {
            app.alarmRepository.setEnabled(alarmId, false)
        }
        Log.i(TAG, "Alarm $alarmId: ring at $ringAt skipped")
    }

    companion object {
        private const val TAG = "Alarmanac"
        private const val ACTION_SHOW = "io.github.alarmanac.app.action.SHOW_UPCOMING"
        private const val ACTION_SKIP = "io.github.alarmanac.app.action.SKIP_RING"
        private const val EXTRA_ALARM_ID = "alarm_id"
        private const val EXTRA_RING_AT = "ring_at"

        fun showIntent(context: Context, alarmId: Long): Intent =
            Intent(context, UpcomingNoticeReceiver::class.java)
                .setAction(ACTION_SHOW)
                // Distinct data URIs keep the PendingIntents of different alarms apart.
                .setData("alarmanac://upcoming/$alarmId".toUri())
                .putExtra(EXTRA_ALARM_ID, alarmId)

        fun skipIntent(context: Context, alarmId: Long, ringAtMillis: Long): Intent =
            Intent(context, UpcomingNoticeReceiver::class.java)
                .setAction(ACTION_SKIP)
                .setData("alarmanac://skip/$alarmId".toUri())
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .putExtra(EXTRA_RING_AT, ringAtMillis)
    }
}
