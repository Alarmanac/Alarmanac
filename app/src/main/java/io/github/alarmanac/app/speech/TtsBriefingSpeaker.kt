package io.github.alarmanac.app.speech

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import io.github.alarmanac.app.data.SpeechRate
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** The voice options of the briefing (from the Options screen). */
data class VoiceSettings(
    val voice: String? = null,
    val rate: SpeechRate = SpeechRate.NORMAL,
)

/**
 * [BriefingSpeaker] backed by a [TextToSpeech] engine. A new engine connection is opened
 * for each text and closed afterwards, so nothing is kept between alarms.
 *
 * The language is the app language (the locale of the app's resources, which follows
 * the per-app language). The engine is chosen by [openEngineFor]. Only offline voices
 * are used, so the text never leaves the phone: if no engine has an offline voice for
 * the app language, an offline voice in
 * another language reads it and the result says so; with no offline voice at all,
 * nothing is read.
 *
 * @param settings read at each [speak], so a change in Options applies to the next text.
 */
class TtsBriefingSpeaker(
    context: Context,
    private val settings: suspend () -> VoiceSettings = { VoiceSettings() },
) : BriefingSpeaker {

    private val context = context.applicationContext

    override suspend fun speak(text: String): SpeechResult = withContext(Dispatchers.Main) {
        val chosen = settings()
        val locale = context.resources.configuration.locales[0]
        val tts = openEngineFor(context, locale)?.tts ?: return@withContext SpeechResult.FAILED
        try {
            val inAppLanguage = when (chooseVoice(tts, locale, chosen.voice)) {
                VoiceOutcome.APP_LANGUAGE -> true
                VoiceOutcome.OTHER_LANGUAGE -> false
                VoiceOutcome.NONE -> return@withContext SpeechResult.FAILED
            }

            tts.setSpeechRate(chosen.rate.factor)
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

    private enum class VoiceOutcome { APP_LANGUAGE, OTHER_LANGUAGE, NONE }

    /** Sets an offline voice on [tts]: the [preferred] one or the best for [locale]. */
    private fun chooseVoice(tts: TextToSpeech, locale: Locale, preferred: String?): VoiceOutcome {
        val voices = tts.voiceInfos()
        if (voices.isEmpty()) {
            // Engines that do not list voices: choose by language, as before Android 5.
            // Such engines cannot say whether they use the network.
            val available = tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE &&
                tts.setLanguage(locale) >= TextToSpeech.LANG_AVAILABLE
            if (!available) Log.w(TAG, "No voice for $locale; using the default voice")
            return if (available) VoiceOutcome.APP_LANGUAGE else VoiceOutcome.OTHER_LANGUAGE
        }
        pickVoice(voices, locale, preferred)?.let { voice ->
            tts.voiceNamed(voice.name)?.let { tts.setVoice(it) }
            return VoiceOutcome.APP_LANGUAGE
        }
        Log.w(TAG, "No offline voice for $locale")
        val defaultLanguage = runCatching { tts.defaultVoice?.locale }.getOrNull()
        val fallback = fallbackOfflineVoice(voices, defaultLanguage) ?: run {
            Log.w(TAG, "The engine has no offline voice: nothing is read")
            return VoiceOutcome.NONE
        }
        tts.voiceNamed(fallback.name)?.let { tts.setVoice(it) }
        return VoiceOutcome.OTHER_LANGUAGE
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

        /** Upper bound for one briefing; it normally takes well under a minute. */
        const val SPEAK_TIMEOUT_MS = 5 * 60_000L

        /** Alarm stream: same volume the user just heard, and heard in Do Not Disturb. */
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}
