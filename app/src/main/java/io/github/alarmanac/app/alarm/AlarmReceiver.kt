package io.github.alarmanac.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Receives the system alarm when an alarm fires.
 *
 * For now (MVP step 4) it only posts a notification; ringing with sound and the
 * ring screen come in step 5.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        AlarmNotifications.showFired(context, alarmId)
    }

    companion object {
        private const val ACTION_FIRE = "io.github.alarmanac.app.action.FIRE_ALARM"
        private const val EXTRA_ALARM_ID = "alarm_id"

        fun intent(context: Context, alarmId: Long): Intent =
            Intent(context, AlarmReceiver::class.java)
                .setAction(ACTION_FIRE)
                // A distinct data URI keeps the PendingIntents of different alarms apart
                // even if their request codes collide.
                .setData("alarmanac://alarm/$alarmId".toUri())
                .putExtra(EXTRA_ALARM_ID, alarmId)
    }
}
