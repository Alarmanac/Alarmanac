package io.github.alarmanac.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.text.format.DateFormat
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.net.toUri
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.speech.AlarmVolumeStream
import io.github.alarmanac.app.speech.BriefingVolume
import io.github.alarmanac.app.speech.TtsBriefingSpeaker
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service that rings one alarm: sound on the alarm stream, vibration and
 * the ongoing notification that opens the ring screen. Ends on Dismiss, Snooze or
 * after [RING_TIMEOUT_MINUTES] (treated as Dismiss, but without briefing). After a
 * Dismiss of an alarm with the briefing on, it stays in the foreground while
 * [DismissBriefing] reads today's events aloud; Stop in its notification ends it.
 *
 * If another alarm fires while one is ringing, the ringing one is finished as if it
 * had been dismissed and the new one takes over (simplest behaviour that never leaves
 * two sounds playing or an alarm stuck).
 */
class AlarmService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app by lazy { application as AlarmanacApplication }
    private val repository by lazy { app.alarmRepository }
    private val dismissBriefing by lazy {
        DismissBriefing(app.briefingSource, TtsBriefingSpeaker(this)) {
            AlarmNotifications.showVoiceDataHint(this)
        }
    }

    private var ringing: Alarm? = null
    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var timeoutJob: Job? = null
    private var rampJob: Job? = null
    private var briefingJob: Job? = null
    private val audioFocus by lazy { AlarmAudioFocus(this) }
    private val briefingVolume by lazy { BriefingVolume(AlarmVolumeStream(this)) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_RING -> {
                // Must go to the foreground right away, before any slow work.
                goForeground(AlarmNotifications.ringing(this, getString(R.string.notification_alarm_title), ""))
                ring(intent.getLongExtra(EXTRA_ALARM_ID, -1L))
            }
            ACTION_DISMISS -> finish(readBriefing = true) { it.afterDismiss() }
            ACTION_SNOOZE -> finish(readBriefing = false) { it.afterSnooze(System.currentTimeMillis()) }
            ACTION_STOP_BRIEFING -> stopBriefing()
            else -> stopIfIdle()
        }
        return START_NOT_STICKY
    }

    private fun ring(alarmId: Long) {
        acquireWakeLock()
        // A new alarm interrupts a briefing that is still being read.
        briefingJob?.cancel()
        briefingJob = null
        scope.launch {
            val previous = ringing
            if (previous != null) {
                stopOutput()
                repository.save(previous.afterDismiss())
            }
            val alarm = repository.get(alarmId)
            if (alarm == null || !alarm.enabled) {
                // Deleted or switched off after it was scheduled.
                ringing = null
                RingingAlarm.set(null)
                stopService()
                return@launch
            }
            ringing = alarm
            RingingAlarm.set(alarm)
            SystemUpcomingNotices.removeShown(this@AlarmService, alarm.id)
            goForeground(AlarmNotifications.ringing(this@AlarmService, timeText(alarm), alarm.label))
            startOutput(alarm)
            timeoutJob?.cancel()
            timeoutJob = launch {
                delay(RING_TIMEOUT_MINUTES * 60_000)
                // Nobody turned it off, so nobody is listening: no briefing.
                finish(readBriefing = false) { it.afterDismiss() }
            }
        }
    }

    /**
     * Stops ringing and stores the alarm's new state (which reschedules it). Then reads
     * the briefing if asked and the alarm has it on, otherwise ends the service.
     */
    private fun finish(readBriefing: Boolean, update: (Alarm) -> Alarm) {
        scope.launch {
            val alarm = ringing ?: return@launch stopIfIdle()
            ringing = null
            timeoutJob?.cancel()
            stopOutput()
            val withBriefing = readBriefing && alarm.readBriefing
            if (withBriefing) {
                // Before the ring screen sees that ringing ended, so it stays open.
                briefingVolume.start()
                RingingAlarm.setBriefing(true)
            }
            RingingAlarm.set(null)
            repository.save(update(alarm))
            if (withBriefing) {
                startBriefing(alarm)
            } else {
                stopService()
            }
        }
    }

    /**
     * Speaks the briefing while staying in the foreground, then ends the service. The
     * ring screen stays open meanwhile; its volume keys change the alarm stream.
     */
    private fun startBriefing(alarm: Alarm) {
        goForeground(AlarmNotifications.briefing(this))
        briefingJob = scope.launch {
            try {
                val result = dismissBriefing.run(alarm)
                Log.i(TAG, "Briefing finished: $result")
            } finally {
                // Also when stopped or interrupted. Done while the ring screen is still
                // open, because Android 17 may ignore volume changes from the background.
                endBriefing()
            }
            briefingJob = null
            stopIfIdle()
        }
    }

    /** Puts the alarm volume back and lets the ring screen close. Safe to call twice. */
    private fun endBriefing() {
        briefingVolume.finish()
        RingingAlarm.setBriefing(false)
    }

    private fun stopBriefing() {
        briefingJob?.cancel()
        briefingJob = null
        stopIfIdle()
    }

    private fun stopIfIdle() {
        if (ringing == null && briefingJob == null) stopService()
    }

    private fun goForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            type,
        )
    }

    private fun startOutput(alarm: Alarm) {
        audioFocus.acquire()
        val rampMs = alarm.volumeRampSeconds * 1_000L
        player = createPlayer(alarm.ringtoneUri?.toUri(), initialVolume = rampVolume(0, rampMs))
        if (player == null) Log.w(TAG, "No alarm sound available; vibrating only")
        if (player != null && rampMs > 0) startVolumeRamp(rampMs)
        // Vibration off is honoured only while a sound plays: an alarm must never be silent.
        if (!alarm.vibrate && player != null) return
        val vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
        val effect = VibrationEffect.createWaveform(VIBRATION_PATTERN, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, alarmAudioAttributes())
        }
    }

    /**
     * Tries the alarm's own sound ([chosen], for example a file that was deleted since),
     * then the default alarm sound, the ringtone, the notification sound and last the
     * beeps bundled with the app (res/raw/fallback_alarm.wav, see tools/MakeFallbackAlarm.java).
     */
    private fun createPlayer(chosen: Uri?, initialVolume: Float): MediaPlayer? {
        val candidates = soundCandidates(
            chosen,
            listOf(
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            ),
            bundled = "android.resource://$packageName/${R.raw.fallback_alarm}".toUri(),
        )
        for (uri in candidates) {
            val mediaPlayer = MediaPlayer()
            try {
                mediaPlayer.setAudioAttributes(alarmAudioAttributes())
                mediaPlayer.setDataSource(this, uri)
                mediaPlayer.isLooping = true
                mediaPlayer.prepare()
                // Before start(), so that a ramp does not begin with a burst at full volume.
                mediaPlayer.setVolume(initialVolume, initialVolume)
                mediaPlayer.start()
                return mediaPlayer
            } catch (e: Exception) {
                Log.w(TAG, "Cannot play $uri", e)
                mediaPlayer.release()
            }
        }
        return null
    }

    /**
     * Raises the player's own volume (not the system alarm volume, which the user set and
     * which Android 17 may not let a background app change) along [rampVolume].
     */
    private fun startVolumeRamp(rampMs: Long) {
        rampJob?.cancel()
        rampJob = scope.launch {
            val start = SystemClock.elapsedRealtime()
            while (true) {
                val volume = rampVolume(SystemClock.elapsedRealtime() - start, rampMs)
                player?.setVolume(volume, volume)
                if (volume >= 1f) break
                delay(RAMP_STEP_MS)
            }
        }
    }

    private fun stopOutput() {
        rampJob?.cancel()
        rampJob = null
        player?.run {
            stop()
            release()
        }
        player = null
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Alarmanac:ringing")
            .apply { acquire((RING_TIMEOUT_MINUTES + 1) * 60_000) }
    }

    private fun stopService() {
        audioFocus.release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopOutput()
        audioFocus.release()
        timeoutJob?.cancel()
        // Right away: the briefing's own cleanup would only run after the service is gone.
        endBriefing()
        scope.cancel()
        RingingAlarm.set(null)
        wakeLock?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    private fun timeText(alarm: Alarm): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
        }
        // Follows the user's 12/24-hour setting.
        return DateFormat.getTimeFormat(this).format(calendar.time)
    }

    private fun alarmAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    companion object {
        private const val TAG = "AlarmService"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_RING = "io.github.alarmanac.app.action.RING"
        const val ACTION_DISMISS = "io.github.alarmanac.app.action.DISMISS"
        const val ACTION_SNOOZE = "io.github.alarmanac.app.action.SNOOZE"
        const val ACTION_STOP_BRIEFING = "io.github.alarmanac.app.action.STOP_BRIEFING"
        private const val EXTRA_ALARM_ID = "alarm_id"

        /** Off/on durations in milliseconds, repeated. */
        private val VIBRATION_PATTERN = longArrayOf(0, 800, 600)

        /** How often the volume ramp raises the volume; small steps are not heard. */
        private const val RAMP_STEP_MS = 250L

        fun ringIntent(context: Context, alarmId: Long): Intent =
            Intent(context, AlarmService::class.java)
                .setAction(ACTION_RING)
                .putExtra(EXTRA_ALARM_ID, alarmId)

        /** PendingIntent for the notification's Dismiss and Snooze buttons. */
        fun actionIntent(context: Context, action: String): PendingIntent = PendingIntent.getService(
            context,
            action.hashCode(),
            Intent(context, AlarmService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
