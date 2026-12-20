package io.github.alarmanac.app.speech

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An installed text-to-speech engine: package name and the name shown to the user. */
data class TtsEngine(val packageName: String, val label: String)

/**
 * What the Options screen shows about the engines.
 *
 * @property engines the installed engines.
 * @property defaultEngine package of the system default engine, if known.
 * @property voices all voices of the engine that was asked for (or of the default one,
 *   if that engine is not installed).
 */
data class VoiceCatalogData(
    val engines: List<TtsEngine>,
    val defaultEngine: String?,
    val voices: List<VoiceInfo>,
)

/** Lists engines and voices. An interface so that tests can use a fake. */
fun interface VoiceCatalog {
    /** Null when no engine can be reached (none installed, or it does not start). */
    suspend fun load(engine: String?): VoiceCatalogData?
}

/** [VoiceCatalog] that asks the engine through a short-lived [android.speech.tts.TextToSpeech]. */
class TtsVoiceCatalog(context: Context) : VoiceCatalog {

    private val context = context.applicationContext

    override suspend fun load(engine: String?): VoiceCatalogData? = withContext(Dispatchers.Main) {
        val tts = openTextToSpeech(context, engine) ?: return@withContext null
        try {
            VoiceCatalogData(
                engines = tts.engines.map { TtsEngine(it.name, it.label) },
                defaultEngine = tts.defaultEngine,
                voices = tts.voiceInfos(),
            )
        } finally {
            tts.shutdown()
        }
    }
}
