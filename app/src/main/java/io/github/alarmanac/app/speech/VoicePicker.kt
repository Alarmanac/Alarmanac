package io.github.alarmanac.app.speech

import java.util.Locale

/**
 * What the app needs to know about one voice of a text-to-speech engine
 * ([android.speech.tts.Voice]), kept as plain data so that the choice can be unit-tested.
 *
 * @property needsNetwork the engine synthesizes this voice on a server.
 * @property notInstalled the voice is listed but its data is not on the phone yet.
 */
data class VoiceInfo(
    val name: String,
    val locale: Locale,
    val quality: Int,
    val needsNetwork: Boolean,
    val notInstalled: Boolean,
) {
    /** Usable without internet: the briefing text never leaves the phone. */
    val isOffline: Boolean get() = !needsNetwork && !notInstalled
}

/**
 * The offline voices for [language] (same language, any country), in the order the
 * Options screen lists them: the app's own country first, then the best quality, then by
 * name so that the order (and so "Voice 1, 2…") stays the same between visits.
 */
fun offlineVoicesFor(voices: Collection<VoiceInfo>, language: Locale): List<VoiceInfo> =
    voices
        .filter { it.isOffline && it.locale.language == language.language }
        .sortedWith(
            compareBy<VoiceInfo> { it.locale.country != language.country }
                .thenByDescending { it.quality }
                .thenBy { it.name },
        )

/**
 * The voice to read the briefing in [language]: the [preferred] one if it is still an
 * offline voice for that language, otherwise the first of [offlineVoicesFor]. Null when
 * the engine has no offline voice for the language.
 */
fun pickVoice(voices: Collection<VoiceInfo>, language: Locale, preferred: String?): VoiceInfo? {
    val offline = offlineVoicesFor(voices, language)
    return offline.firstOrNull { it.name == preferred } ?: offline.firstOrNull()
}

/**
 * An offline voice in another language, used when there is none for the app language:
 * the engine's [defaultLanguage] if possible, then English, then any. Null when the
 * engine has no offline voice at all; then nothing is read, rather than sending the text
 * to a server.
 */
fun fallbackOfflineVoice(voices: Collection<VoiceInfo>, defaultLanguage: Locale?): VoiceInfo? =
    (defaultLanguage?.let { offlineVoicesFor(voices, it).firstOrNull() })
        ?: offlineVoicesFor(voices, Locale.ENGLISH).firstOrNull()
        ?: voices.filter { it.isOffline }.sortedWith(compareByDescending<VoiceInfo> { it.quality }.thenBy { it.name }).firstOrNull()
