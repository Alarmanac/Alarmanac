package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.calendar.Briefing
import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissBriefingTest {

    private val withBriefing = Alarm(id = 1, hour = 7, minute = 0, readBriefing = true)
    private val withoutBriefing = Alarm(id = 2, hour = 7, minute = 0, readBriefing = false)

    /** Records what it was asked to speak and answers with [result]. */
    private class FakeSpeaker(private val result: SpeechResult = SpeechResult.SPOKEN) : BriefingSpeaker {
        val spoken = mutableListOf<String>()
        override suspend fun speak(text: String): SpeechResult {
            spoken += text
            return result
        }
    }

    private var sourceCalls = 0
    private fun source(text: String?) = BriefingSource {
        sourceCalls++
        text?.let { Briefing(listOf(it)) }
    }

    private var hints = 0

    @Test
    fun briefingOff_readsNothing() = runTest {
        val speaker = FakeSpeaker()
        val result = DismissBriefing(source("Good morning."), speaker) { hints++ }.run(withoutBriefing)
        assertNull(result)
        assertEquals(0, sourceCalls) // The calendar is not even read.
        assertTrue(speaker.spoken.isEmpty())
    }

    @Test
    fun briefingOn_speaksTodaysBriefing() = runTest {
        val speaker = FakeSpeaker()
        val result = DismissBriefing(source("Good morning. You have no events today."), speaker) { hints++ }
            .run(withBriefing)
        assertEquals(SpeechResult.SPOKEN, result)
        assertEquals(listOf("Good morning. You have no events today."), speaker.spoken)
        assertEquals(0, hints)
    }

    @Test
    fun noCalendarAccess_speaksNothing() = runTest {
        val speaker = FakeSpeaker()
        val result = DismissBriefing(source(null), speaker) { hints++ }.run(withBriefing)
        assertNull(result)
        assertTrue(speaker.spoken.isEmpty())
    }

    @Test
    fun missingVoice_showsHint() = runTest {
        val speaker = FakeSpeaker(SpeechResult.SPOKEN_WITH_DEFAULT_LANGUAGE)
        DismissBriefing(source("Good morning."), speaker) { hints++ }.run(withBriefing)
        assertEquals(1, hints)
    }

    @Test
    fun speechFailure_showsNoHint() = runTest {
        val speaker = FakeSpeaker(SpeechResult.FAILED)
        val result = DismissBriefing(source("Good morning."), speaker) { hints++ }.run(withBriefing)
        assertEquals(SpeechResult.FAILED, result)
        assertEquals(0, hints)
    }

    @Test
    fun stop_cancelsSpeech() = runTest {
        val started = CompletableDeferred<Unit>()
        var stopped = false
        val endless = BriefingSpeaker {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                stopped = true
            }
        }
        var finished = false
        val job = launch {
            DismissBriefing(source("Good morning."), endless) { hints++ }.run(withBriefing)
            finished = true
        }
        runCurrent()
        assertTrue(started.isCompleted)
        job.cancel() // What the Stop button does.
        runCurrent()
        assertTrue(stopped)
        assertFalse(finished)
        assertEquals(0, hints)
    }
}
