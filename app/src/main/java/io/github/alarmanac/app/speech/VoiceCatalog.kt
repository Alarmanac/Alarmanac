package io.github.alarmanac.app.speech

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * What the Options screen shows about the system default text-to-speech engine.
 *
 * @property defaultEngine package of the default engine, if known.
 * @property voices all voices of the default engine.
 */
data class VoiceCatalogData(
    val defaultEngine: String?,
    val voices: List<VoiceInfo>,
)

/** Lists the voices of the default engine. An interface so that tests can use a fake. */
fun interface VoiceCatalog {
    /** Null when no engine can be reached (none installed, or it does not start). */
    suspend fun load(): VoiceCatalogData?
}

/** [VoiceCatalog] that asks the engine through a short-lived [android.speech.tts.TextToSpeech]. */
class TtsVoiceCatalog(context: Context) : VoiceCatalog {

    private val context = context.applicationContext

    override suspend fun load(): VoiceCatalogData? = withContext(Dispatchers.Main) {
        val tts = openTextToSpeech(context) ?: return@withContext null
        try {
            VoiceCatalogData(defaultEngine = tts.defaultEngine, voices = tts.voiceInfos())
        } finally {
            tts.shutdown()
        }
    }
}
