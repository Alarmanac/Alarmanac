package io.github.alarmanac.app.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.util.Log

/**
 * Audio focus for the alarm stream, held while an alarm rings and while the briefing
 * is spoken. Other apps pause or go quiet while we hold it.
 *
 * On Android 17 a focus request from an app that the system treats as "in background"
 * fails with [AudioManager.AUDIOFOCUS_REQUEST_FAILED]
 * (https://developer.android.com/about/versions/17/changes/bg-audio): the result is
 * logged so that such a case shows up in logcat. The alarm keeps playing either way.
 */
class AlarmAudioFocus(context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var request: AudioFocusRequest? = null

    /** Requests transient focus for alarm audio; does nothing if it is already held. */
    fun acquire() {
        if (request != null) return
        val newRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { change -> Log.i(TAG, "Audio focus change: $change") }
            .build()
        val result = audioManager.requestAudioFocus(newRequest)
        Log.i(TAG, "Audio focus request result: $result")
        // Kept even if refused, so that release() is always safe to call.
        request = newRequest
    }

    fun release() {
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        request = null
    }

    private companion object {
        const val TAG = "AlarmAudioFocus"
        val attributes: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
