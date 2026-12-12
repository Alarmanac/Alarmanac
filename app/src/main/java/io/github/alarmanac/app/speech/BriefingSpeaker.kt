package io.github.alarmanac.app.speech

/** How speaking a text ended. */
enum class SpeechResult {
    /** Spoken in the app language. */
    SPOKEN,

    /** Spoken, but with the engine's default voice: no voice data for the app language. */
    SPOKEN_WITH_DEFAULT_LANGUAGE,

    /** Not spoken (no engine, engine error or time-out). */
    FAILED,
}

/** Reads a text aloud. An interface so that tests can use a fake. */
fun interface BriefingSpeaker {
    /**
     * Speaks [text] and returns when it has been read. Cancelling the calling coroutine
     * stops the speech at once.
     */
    suspend fun speak(text: String): SpeechResult
}
