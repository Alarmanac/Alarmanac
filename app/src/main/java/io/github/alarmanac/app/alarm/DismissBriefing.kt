package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult

/**
 * What happens after an alarm is dismissed by the user: if the alarm has the briefing
 * on, today's events are read from the calendar and spoken. Without calendar access
 * nothing is spoken (the alarm itself already worked).
 *
 * @param showVoiceDataHint called when the app language had no voice and the default
 * voice was used, so the user can install the missing voice data.
 */
class DismissBriefing(
    private val source: BriefingSource,
    private val speaker: BriefingSpeaker,
    private val showVoiceDataHint: () -> Unit,
) {
    /** Returns how speaking ended, or null if nothing was to be spoken. */
    suspend fun run(alarm: Alarm): SpeechResult? {
        if (!alarm.readBriefing) return null
        val text = source.todaysBriefing()?.spoken ?: return null
        val result = speaker.speak(text)
        if (result == SpeechResult.SPOKEN_WITH_DEFAULT_LANGUAGE) showVoiceDataHint()
        return result
    }
}
