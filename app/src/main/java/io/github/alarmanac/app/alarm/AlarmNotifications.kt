package io.github.alarmanac.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.ring.RingActivity

/** Notification channel and the notification of a ringing alarm. */
object AlarmNotifications {

    private const val CHANNEL_RINGING = "ringing"

    /** Channel of MVP step 4 (a plain notification with sound); replaced by [CHANNEL_RINGING]. */
    private const val OBSOLETE_CHANNEL_ALARMS = "alarms"

    /** Safe to call repeatedly; call at app start. */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OBSOLETE_CHANNEL_ALARMS)
        val channel = NotificationChannel(
            CHANNEL_RINGING,
            context.getString(R.string.notification_channel_ringing),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            // AlarmService plays the sound and vibrates itself, on the alarm stream.
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Ongoing notification shown while an alarm rings. Its full-screen intent opens
     * [RingActivity]; if the app may not use full-screen intents, Android shows it as a
     * heads-up notification instead, and the actions still work.
     */
    fun ringing(context: Context, title: String, text: String): Notification {
        val ringScreen = PendingIntent.getActivity(
            context,
            0,
            RingActivity.intent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(ringScreen)
            .setFullScreenIntent(ringScreen, true)
            .addAction(0, context.getString(R.string.ring_snooze), AlarmService.actionIntent(context, AlarmService.ACTION_SNOOZE))
            .addAction(0, context.getString(R.string.ring_dismiss), AlarmService.actionIntent(context, AlarmService.ACTION_DISMISS))
            .build()
    }
}
