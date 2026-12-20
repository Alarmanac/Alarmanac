package io.github.alarmanac.app.speech

import java.util.Locale

/** A problem with the voice that reads the briefing; shown as a banner above the alarms. */
enum class VoiceIssue {
    /** No text-to-speech engine can be reached: the briefing cannot be read. */
    NO_ENGINE,

    /** The engine chosen in Options was uninstalled: the default engine reads instead. */
    ENGINE_REMOVED,

    /** The engine has no offline voice in the app language: another language, or nothing. */
    NO_VOICE,

    /** The voice chosen in Options is gone (or now needs internet): another voice reads. */
    VOICE_REMOVED,
}

/**
 * The most serious [VoiceIssue] of the stored choices, or null if the briefing can be read
 * as chosen.
 *
 * @param data the engines and voices, as [VoiceCatalog.load] returned them for [engine].
 * @param engine the engine chosen in Options; null = system default.
 * @param voice the voice chosen in Options; null = automatic.
 * @param language the app language.
 */
fun voiceIssue(data: VoiceCatalogData?, engine: String?, voice: String?, language: Locale): VoiceIssue? {
    if (data == null) return VoiceIssue.NO_ENGINE
    if (engine != null && data.engines.none { it.packageName == engine }) return VoiceIssue.ENGINE_REMOVED
    val voices = offlineVoicesFor(data.voices, language)
    if (voices.isEmpty()) return VoiceIssue.NO_VOICE
    if (voice != null && voices.none { it.name == voice }) return VoiceIssue.VOICE_REMOVED
    return null
}
