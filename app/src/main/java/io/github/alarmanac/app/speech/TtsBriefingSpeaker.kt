package io.github.alarmanac.app.speech

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [BriefingSpeaker] backed by the system [TextToSpeech] engine. A new engine connection
 * is opened for each text and closed afterwards, so nothing is kept between alarms.
 *
 * The language is the app language (the locale of the app's resources, which follows
 * the per-app language). If the engine has no voice data for it, the engine's default
 * voice reads the text and the result says so.
 */
class TtsBriefingSpeaker(context: Context) : BriefingSpeaker {

    private val context = context.applicationContext

    override suspend fun speak(text: String): SpeechResult = withContext(Dispatchers.Main) {
        val initStatus = CompletableDeferred<Int>()
        // The listener may run before the constructor returns, so it only records the status.
        val tts = TextToSpeech(context) { status -> initStatus.complete(status) }
        try {
            val status = withTimeoutOrNull(INIT_TIMEOUT_MS) { initStatus.await() }
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "Text-to-speech engine not available (status $status)")
                return@withContext SpeechResult.FAILED
            }

            val locale = context.resources.configuration.locales[0]
            val availability = tts.isLanguageAvailable(locale)
            val inAppLanguage = availability >= TextToSpeech.LANG_AVAILABLE &&
                tts.setLanguage(locale) >= TextToSpeech.LANG_AVAILABLE
            if (!inAppLanguage) Log.w(TAG, "No voice for $locale ($availability); using the default voice")

            tts.setAudioAttributes(AUDIO_ATTRIBUTES)
            val finished = CompletableDeferred<Boolean>()
            tts.setOnUtteranceProgressListener(CompletionListener(finished))
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID) != TextToSpeech.SUCCESS) {
                Log.w(TAG, "Text-to-speech refused the text")
                return@withContext SpeechResult.FAILED
            }
            val spoken = withTimeoutOrNull(SPEAK_TIMEOUT_MS) { finished.await() } ?: false
            when {
                !spoken -> SpeechResult.FAILED
                inAppLanguage -> SpeechResult.SPOKEN
                else -> SpeechResult.SPOKEN_WITH_DEFAULT_LANGUAGE
            }
        } finally {
            // Also runs when the caller is cancelled (Stop button, new alarm).
            tts.stop()
            tts.shutdown()
        }
    }

    /** Completes [finished] with true when the text was read to the end, false otherwise. */
    private class CompletionListener(private val finished: CompletableDeferred<Boolean>) : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit
        override fun onDone(utteranceId: String?) {
            finished.complete(true)
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            finished.complete(false)
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            Log.w(TAG, "Text-to-speech error $errorCode")
            finished.complete(false)
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            finished.complete(false)
        }
    }

    private companion object {
        const val TAG = "TtsBriefingSpeaker"
        const val UTTERANCE_ID = "briefing"
        const val INIT_TIMEOUT_MS = 10_000L

        /** Upper bound for one briefing; it normally takes well under a minute. */
        const val SPEAK_TIMEOUT_MS = 5 * 60_000L

        /** Alarm stream: same volume the user just heard, and heard in Do Not Disturb. */
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}
