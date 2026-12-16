package io.github.alarmanac.app.ui.edit

import io.github.alarmanac.app.alarm.RingtoneTitles
import io.github.alarmanac.app.calendar.Briefing
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.data.FakeAlarmRepository
import io.github.alarmanac.app.data.NEW_ALARM_ID
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.SpeechResult
import io.github.alarmanac.app.ui.MainDispatcherRule
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.TUESDAY
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AlarmEditViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val existing = Alarm(
        id = 3,
        hour = 6,
        minute = 15,
        repeatDays = setOf(MONDAY),
        enabled = false,
        label = "Run",
        readBriefing = true,
        snoozedUntil = 123L,
    )

    @Test
    fun newAlarm_startsWithDefaults() {
        val state = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID).uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isNew)
        assertEquals(DEFAULT_HOUR, state.hour)
        assertEquals(0, state.minute)
    }

    @Test
    fun existingAlarm_isLoaded() {
        val state = AlarmEditViewModel(FakeAlarmRepository(listOf(existing)), existing.id).uiState.value
        assertFalse(state.isNew)
        assertEquals(6, state.hour)
        assertEquals(15, state.minute)
        assertEquals(setOf(MONDAY), state.repeatDays)
        assertEquals("Run", state.label)
        assertTrue(state.readBriefing)
    }

    @Test
    fun missingAlarm_finishesImmediately() {
        val state = AlarmEditViewModel(FakeAlarmRepository(), 99).uiState.value
        assertTrue(state.isFinished)
    }

    @Test
    fun toggleDay_addsAndRemoves() {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID)
        viewModel.toggleDay(MONDAY)
        viewModel.toggleDay(TUESDAY)
        viewModel.toggleDay(MONDAY)
        assertEquals(setOf(TUESDAY), viewModel.uiState.value.repeatDays)
    }

    @Test
    fun save_newAlarm_insertsEnabledAlarmAndFinishes() = runTest {
        val repository = FakeAlarmRepository()
        val viewModel = AlarmEditViewModel(repository, NEW_ALARM_ID)
        viewModel.setTime(21, 45)
        viewModel.setLabel("  Bed  ")
        viewModel.setReadBriefing(true)

        viewModel.save()

        val saved = repository.alarms.value.single()
        assertEquals(Alarm(id = saved.id, hour = 21, minute = 45, label = "Bed", readBriefing = true), saved)
        assertTrue(viewModel.uiState.value.isFinished)
    }

    @Test
    fun save_reportsTheNextRing() = runTest {
        val rome = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, rome)
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, now = { now })
        viewModel.setTime(7, 30)

        viewModel.save()

        assertEquals(ZonedDateTime.of(2026, 12, 16, 7, 30, 0, 0, rome), viewModel.uiState.value.savedNextRing)
    }

    @Test
    fun save_existingAlarm_updatesItEnablesItAndClearsSnooze() = runTest {
        val repository = FakeAlarmRepository(listOf(existing))
        val viewModel = AlarmEditViewModel(repository, existing.id)
        viewModel.setTime(7, 0)

        viewModel.save()

        val saved = repository.get(existing.id)!!
        assertEquals(existing.copy(hour = 7, minute = 0, enabled = true, snoozedUntil = null), saved)
        assertEquals(1, repository.alarms.value.size)
    }

    @Test
    fun existingAlarm_withRingtone_loadsItsTitle() {
        val alarm = existing.copy(ringtoneUri = SOUND)
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(listOf(alarm)), alarm.id, ringtoneTitles = titles)

        val state = viewModel.uiState.value
        assertEquals(SOUND, state.ringtoneUri)
        assertEquals("Bells", state.ringtoneTitle)
        assertTrue(state.ringtoneChecked)
    }

    @Test
    fun setRingtone_unavailableSound_hasNoTitleOnceChecked() {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, ringtoneTitles = titles)

        viewModel.setRingtone(GONE)

        val state = viewModel.uiState.value
        assertEquals(GONE, state.ringtoneUri)
        assertNull(state.ringtoneTitle)
        assertTrue(state.ringtoneChecked)
    }

    @Test
    fun setRingtone_backToDefault_clearsIt() {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, ringtoneTitles = titles)
        viewModel.setRingtone(SOUND)

        viewModel.setRingtone(null)

        val state = viewModel.uiState.value
        assertNull(state.ringtoneUri)
        assertNull(state.ringtoneTitle)
    }

    @Test
    fun save_storesRingtoneAndKeepsVolumeRamp() = runTest {
        val alarm = existing.copy(volumeRampSeconds = 60)
        val repository = FakeAlarmRepository(listOf(alarm))
        val viewModel = AlarmEditViewModel(repository, alarm.id, ringtoneTitles = titles)
        viewModel.setRingtone(SOUND)

        viewModel.save()

        val saved = repository.get(alarm.id)!!
        assertEquals(SOUND, saved.ringtoneUri)
        assertEquals(60, saved.volumeRampSeconds)
    }

    @Test
    fun vibrate_isOnByDefault_loadedAndSaved() = runTest {
        assertTrue(AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID).uiState.value.vibrate)

        val repository = FakeAlarmRepository(listOf(existing.copy(vibrate = false)))
        val viewModel = AlarmEditViewModel(repository, existing.id)
        assertFalse(viewModel.uiState.value.vibrate)

        viewModel.setVibrate(true)
        viewModel.save()
        assertTrue(repository.get(existing.id)!!.vibrate)
    }

    @Test
    fun color_isNoneByDefault_loadedChangedAndCleared() = runTest {
        assertNull(AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID).uiState.value.color)

        val repository = FakeAlarmRepository(listOf(existing.copy(color = AlarmColor.TEAL)))
        val viewModel = AlarmEditViewModel(repository, existing.id)
        assertEquals(AlarmColor.TEAL, viewModel.uiState.value.color)

        viewModel.setColor(AlarmColor.ORANGE)
        viewModel.save()
        assertEquals(AlarmColor.ORANGE, repository.get(existing.id)!!.color)

        val again = AlarmEditViewModel(repository, existing.id)
        again.setColor(null)
        again.save()
        assertNull(repository.get(existing.id)!!.color)
    }

    @Test
    fun setVolumeRamp_isSaved() = runTest {
        val repository = FakeAlarmRepository(listOf(existing))
        val viewModel = AlarmEditViewModel(repository, existing.id)

        viewModel.setVolumeRamp(120)
        assertEquals(120, viewModel.uiState.value.volumeRampSeconds)
        viewModel.save()

        assertEquals(120, repository.get(existing.id)!!.volumeRampSeconds)
    }

    @Test
    fun setVolumeRamp_negative_isOff() {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID)
        viewModel.setVolumeRamp(-5)
        assertEquals(0, viewModel.uiState.value.volumeRampSeconds)
    }

    @Test
    fun delete_removesAlarmAndFinishes() = runTest {
        val repository = FakeAlarmRepository(listOf(existing))
        val viewModel = AlarmEditViewModel(repository, existing.id)

        viewModel.delete()

        assertNull(repository.get(existing.id))
        assertTrue(viewModel.uiState.value.isFinished)
    }

    @Test
    fun previewBriefing_showsTextThenCloses() = runTest {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID) { Briefing(listOf("Good morning.")) }

        viewModel.previewBriefing()
        assertTrue(viewModel.uiState.value.showBriefingPreview)
        assertEquals("Good morning.", viewModel.uiState.value.briefingPreview)

        viewModel.closeBriefingPreview()
        assertFalse(viewModel.uiState.value.showBriefingPreview)
    }

    @Test
    fun previewBriefing_showsOneEventPerLine_butSpeaksSentences() = runTest {
        val briefing = Briefing(header = listOf("Hi.", "2 events."), events = listOf("At 9, A.", "At 10, B."))
        val spoken = mutableListOf<String>()
        val speaker = BriefingSpeaker { text ->
            spoken += text
            SpeechResult.SPOKEN
        }
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, speaker) { briefing }

        viewModel.previewBriefing()
        assertEquals("Hi. 2 events.\n\nAt 9, A.\nAt 10, B.", viewModel.uiState.value.briefingPreview)
        assertEquals(listOf("Hi. 2 events. At 9, A. At 10, B."), spoken)
    }

    @Test
    fun previewBriefing_withoutCalendarAccess_hasNoText() = runTest {
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID) { null }

        viewModel.previewBriefing()
        assertTrue(viewModel.uiState.value.showBriefingPreview)
        assertNull(viewModel.uiState.value.briefingPreview)
    }

    @Test
    fun previewBriefing_readsTextAloud_untilClosed() = runTest {
        val spoken = mutableListOf<String>()
        var stopped = false
        val speaker = BriefingSpeaker { text ->
            spoken += text
            try {
                awaitCancellation()
            } finally {
                stopped = true
            }
        }
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, speaker) {
            Briefing(listOf("Good morning."))
        }

        viewModel.previewBriefing()
        assertEquals(listOf("Good morning."), spoken)
        assertFalse(stopped)

        viewModel.closeBriefingPreview()
        assertTrue(stopped)
    }

    @Test
    fun previewBriefing_withoutCalendarAccess_readsNothing() = runTest {
        val spoken = mutableListOf<String>()
        val speaker = BriefingSpeaker { text ->
            spoken += text
            SpeechResult.SPOKEN
        }
        val viewModel = AlarmEditViewModel(FakeAlarmRepository(), NEW_ALARM_ID, speaker) { null }

        viewModel.previewBriefing()
        assertTrue(spoken.isEmpty())
    }

    private companion object {
        const val SOUND = "content://media/internal/audio/media/1"
        const val GONE = "content://media/external/audio/media/2"
        val titles = RingtoneTitles { uri -> if (uri == SOUND) "Bells" else null }
    }
}
