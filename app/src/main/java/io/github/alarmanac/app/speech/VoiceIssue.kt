package io.github.alarmanac.app.speech

import java.util.Locale

/** A problem with the voice that reads the briefing; shown as a banner above the alarms. */
enum class VoiceIssue {
    /** No text-to-speech engine can be reached: the briefing cannot be read. */
    NO_ENGINE,

    /** The engine has no offline voice in the app language: another language, or nothing. */
    NO_VOICE,

    /** The voice chosen in Options is gone (or now needs internet): another voice reads. */
    VOICE_REMOVED,
}

/**
 * The most serious [VoiceIssue] of the stored choices, or null if the briefing can be read
 * as chosen.
 *
 * @param data the voices of the default engine, as [VoiceCatalog.load] returned them.
 * @param voice the voice chosen in Options; null = automatic.
 * @param language the app language.
 */
fun voiceIssue(data: VoiceCatalogData?, voice: String?, language: Locale): VoiceIssue? {
    if (data == null) return VoiceIssue.NO_ENGINE
    val voices = offlineVoicesFor(data.voices, language)
    if (voices.isEmpty()) return VoiceIssue.NO_VOICE
    if (voice != null && voices.none { it.name == voice }) return VoiceIssue.VOICE_REMOVED
    return null
}
