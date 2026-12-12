package io.github.alarmanac.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Receives the system alarm when an alarm fires.
 *
 * Hands over to [AlarmService] at once: starting a foreground service from the
 * background is allowed here because the broadcast comes from an exact alarm.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        context.startForegroundService(AlarmService.ringIntent(context, alarmId))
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
