package io.github.alarmanac.app.speech

import android.content.Context
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * What the Options screen shows about the engine that reads the briefing.
 *
 * @property engine package of that engine (see [openEngineFor]), if known.
 * @property voices all voices of that engine.
 */
data class VoiceCatalogData(
    val engine: String?,
    val voices: List<VoiceInfo>,
)

/** Lists the voices of the engine that reads [language]. An interface so that tests can use a fake. */
fun interface VoiceCatalog {
    /** Null when no engine can be reached (none installed, or it does not start). */
    suspend fun load(language: Locale): VoiceCatalogData?
}

/** [VoiceCatalog] that asks the engines through short-lived [android.speech.tts.TextToSpeech]s. */
class TtsVoiceCatalog(context: Context) : VoiceCatalog {

    private val context = context.applicationContext

    override suspend fun load(language: Locale): VoiceCatalogData? = withContext(Dispatchers.Main) {
        val opened = openEngineFor(context, language) ?: return@withContext null
        try {
            VoiceCatalogData(engine = opened.engine, voices = opened.tts.voiceInfos())
        } finally {
            opened.tts.shutdown()
        }
    }
}
