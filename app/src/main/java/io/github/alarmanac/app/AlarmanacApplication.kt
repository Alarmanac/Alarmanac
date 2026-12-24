package io.github.alarmanac.app

import android.app.Application
import android.util.Log
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import io.github.alarmanac.app.alarm.AlarmNotifications
import io.github.alarmanac.app.alarm.AlarmScheduler
import io.github.alarmanac.app.alarm.FileLastVersionStore
import io.github.alarmanac.app.alarm.SystemExactAlarmClock
import io.github.alarmanac.app.alarm.SystemUpcomingNotices
import io.github.alarmanac.app.alarm.rescheduleAfterUpdate
import io.github.alarmanac.app.alarm.rescheduleAll
import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.calendar.CalendarBriefingSource
import io.github.alarmanac.app.calendar.CalendarReader
import io.github.alarmanac.app.calendar.ContentResolverCalendarReader
import io.github.alarmanac.app.crash.CrashRecorder
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.AppDatabase
import io.github.alarmanac.app.data.DataStoreSettingsRepository
import io.github.alarmanac.app.data.RoomAlarmRepository
import io.github.alarmanac.app.data.SettingsRepository
import io.github.alarmanac.app.speech.BriefingSpeaker
import io.github.alarmanac.app.speech.TtsBriefingSpeaker
import io.github.alarmanac.app.speech.VoiceSettings
import io.github.alarmanac.app.speech.TtsVoiceCatalog
import io.github.alarmanac.app.speech.VoiceIssue
import io.github.alarmanac.app.speech.voiceIssue
import io.github.alarmanac.app.widget.ClockWidgetProvider
import io.github.alarmanac.app.widget.MiniWidgetProvider
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Holds the app-wide singletons (simple manual dependency injection): screens, the
 * ringing service and the broadcast receivers all reach them through
 * `application as AlarmanacApplication`. They are `lazy`, so each one is created on
 * first use, for example the database only when alarms are first read.
 */
class AlarmanacApplication : Application() {

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(
            clock = SystemExactAlarmClock(this),
            notices = SystemUpcomingNotices(this),
            noticeMinutes = { settingsRepository.settings.first().upcomingNoticeMinutes },
            afterChange = {
                ClockWidgetProvider.requestUpdate(this)
                MiniWidgetProvider.requestUpdate(this)
            },
        )
    }

    val calendarReader: CalendarReader by lazy { ContentResolverCalendarReader(this) }

    val briefingSource: BriefingSource by lazy {
        CalendarBriefingSource(
            context = this,
            reader = calendarReader,
            timeFormat = { settingsRepository.settings.first().timeFormat },
            excludedCalendars = { settingsRepository.settings.first().excludedCalendarIds },
        )
    }

    val alarmRepository: AlarmRepository by lazy {
        RoomAlarmRepository(AppDatabase.create(this).alarmDao(), alarmScheduler)
    }

    /** Reads the briefing with the voice chosen in Options. */
    val briefingSpeaker: BriefingSpeaker by lazy {
        TtsBriefingSpeaker(this) {
            settingsRepository.settings.first().let { VoiceSettings(it.ttsVoice, it.speechRate) }
        }
    }

    /**
     * Checks that the briefing can be read with the voice chosen in Options, in the app
     * language. Starts the speech engine for a moment.
     */
    suspend fun checkVoice(): VoiceIssue? {
        val settings = settingsRepository.settings.first()
        val data = TtsVoiceCatalog(this).load(resources.configuration.locales[0])
        // The app's resources follow the per-app language.
        return voiceIssue(data, settings.ttsVoice, resources.configuration.locales[0])
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create {
                preferencesDataStoreFile(DataStoreSettingsRepository.FILE_NAME)
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        // First, so that a crash anywhere later is saved for the report offered at the next start.
        CrashRecorder.install(this)
        AlarmNotifications.createChannels(this)
        // First start after an update: schedule everything again, which also brings back
        // the upcoming-alarm notifications the update removed (see rescheduleAfterUpdate).
        // Off the main thread: it reads the database.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ran = rescheduleAfterUpdate(
                    currentVersion = BuildConfig.VERSION_CODE.toLong(),
                    store = FileLastVersionStore(File(noBackupFilesDir, LAST_VERSION_FILE)),
                ) { rescheduleAll(alarmRepository, alarmScheduler) }
                if (ran) Log.i(TAG, "Alarms rescheduled for version ${BuildConfig.VERSION_CODE}")
            } catch (e: Exception) {
                // Not fatal: the next start tries again.
                Log.w(TAG, "Rescheduling after an update failed", e)
            }
        }
    }

    private companion object {
        const val TAG = "Alarmanac"
        const val LAST_VERSION_FILE = "last_rescheduled_version"
    }
}
