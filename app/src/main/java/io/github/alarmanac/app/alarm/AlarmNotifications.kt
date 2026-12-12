package io.github.alarmanac.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.ring.RingActivity

/** Notification channel and the notification of a ringing alarm. */
object AlarmNotifications {

    private const val CHANNEL_RINGING = "ringing"
    private const val CHANNEL_HINTS = "hints"
    private const val HINT_NOTIFICATION_ID = 2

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
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_HINTS,
                context.getString(R.string.notification_channel_hints),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    /** Ongoing notification while the briefing is spoken, with a Stop action. */
    fun briefing(context: Context): Notification =
        NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(context.getString(R.string.notification_briefing_title))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .addAction(
                0,
                context.getString(R.string.notification_briefing_stop),
                AlarmService.actionIntent(context, AlarmService.ACTION_STOP_BRIEFING),
            )
            .build()

    /** Tells the user that the app language has no text-to-speech voice installed. */
    fun showVoiceDataHint(context: Context) {
        val locale = context.resources.configuration.locales[0]
        val text = context.getString(R.string.notification_voice_data_text, locale.getDisplayName(locale))
        val notification = NotificationCompat.Builder(context, CHANNEL_HINTS)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(context.getString(R.string.notification_voice_data_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        // Silently skipped if notifications are not allowed.
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            context.getSystemService(NotificationManager::class.java).notify(HINT_NOTIFICATION_ID, notification)
        }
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
