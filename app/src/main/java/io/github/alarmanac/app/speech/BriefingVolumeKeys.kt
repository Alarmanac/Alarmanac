package io.github.alarmanac.app.speech

import android.content.Context
import android.media.AudioManager
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.util.Log

/**
 * Lets the volume keys change the briefing voice while it is spoken.
 *
 * With the phone locked, Android sends the volume keys only to the music stream or to
 * an active media session; the briefing plays on the alarm stream, so without a
 * session the keys do nothing. This class opens a media session for the length of
 * the briefing that handles the volume itself ("remote" playback) and moves the
 * alarm stream instead. The session offers no play/pause actions. When it closes,
 * the alarm volume goes back to what it was (see [BriefingVolume]).
 *
 * Use on the main thread: [start] when the briefing starts, [stop] when it ends for
 * any reason. [stop] is safe to call more than once.
 */
class BriefingVolumeKeys(context: Context) {

    private val context = context.applicationContext
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val volume = BriefingVolume(AlarmStream(audioManager))
    private var session: MediaSession? = null

    fun start() {
        if (session != null) return
        volume.start()
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val provider = object : VolumeProvider(
                VOLUME_CONTROL_ABSOLUTE,
                max,
                audioManager.getStreamVolume(AudioManager.STREAM_ALARM),
            ) {
                override fun onAdjustVolume(direction: Int) {
                    currentVolume = volume.adjust(direction)
                }

                override fun onSetVolumeTo(target: Int) {
                    val now = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
                    if (target != now) currentVolume = volume.adjust(target - now)
                }
            }
            session = MediaSession(context, TAG).apply {
                setPlaybackToRemote(provider)
                // "Playing" so the system routes the keys here; no actions, so there
                // is nothing to play, pause or skip.
                setPlaybackState(
                    PlaybackState.Builder()
                        .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                        .setActions(0)
                        .build(),
                )
                isActive = true
            }
        } catch (e: RuntimeException) {
            // The briefing still works without the keys.
            Log.w(TAG, "Volume keys not available during the briefing", e)
            stop()
        }
    }

    fun stop() {
        try {
            session?.run {
                isActive = false
                release()
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not close the media session", e)
        } finally {
            session = null
            volume.finish()
        }
    }

    private class AlarmStream(private val audioManager: AudioManager) : VolumeStream {
        override val min: Int get() = audioManager.getStreamMinVolume(AudioManager.STREAM_ALARM)
        override val max: Int get() = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        override val current: Int get() = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

        override fun set(index: Int) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, index, AudioManager.FLAG_SHOW_UI)
            } catch (e: SecurityException) {
                // For example when Do Not Disturb does not allow the change.
                Log.w(TAG, "Alarm volume not changed", e)
            }
        }
    }

    private companion object {
        const val TAG = "BriefingVolumeKeys"
    }
}
