package io.github.alarmanac.app.speech

import android.content.Context
import android.media.AudioManager
import android.util.Log

/** A volume stream (in practice the alarm stream) that can be read and changed. */
interface VolumeStream {
    val current: Int

    /** Sets the volume to [index]. Returns true if the stream now has that volume. */
    fun set(index: Int): Boolean
}

/**
 * The volume keys change the alarm volume while the briefing is spoken (the ring
 * screen stays open and sends them to the alarm stream). [finish] puts back the
 * volume that was set when the briefing started, so the next alarm is never made
 * silent (or louder) by mistake.
 */
class BriefingVolume(private val stream: VolumeStream) {

    private var original: Int? = null

    /** Remembers the current volume. Call once when the briefing starts. */
    fun start() {
        if (original == null) original = stream.current
    }

    /**
     * Restores the volume saved by [start]. Safe to call more than once. Returns false
     * only if a restore was needed and did not take effect.
     */
    fun finish(): Boolean {
        val saved = original ?: return true
        original = null
        return stream.current == saved || stream.set(saved)
    }
}

/** The alarm stream of the system [AudioManager]. */
class AlarmVolumeStream(context: Context) : VolumeStream {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    override val current: Int get() = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

    override fun set(index: Int): Boolean {
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, index, 0)
        } catch (e: SecurityException) {
            // For example when Do Not Disturb does not allow the change.
            Log.w(TAG, "Alarm volume not restored", e)
            return false
        }
        // Android may ignore the change without an error (for example from the
        // background on Android 17), so read it back.
        val now = current
        if (now == index) {
            Log.i(TAG, "Alarm volume restored to $index")
        } else {
            Log.w(TAG, "Alarm volume restore to $index ignored (still $now)")
        }
        return now == index
    }

    private companion object {
        const val TAG = "BriefingVolume"
    }
}
