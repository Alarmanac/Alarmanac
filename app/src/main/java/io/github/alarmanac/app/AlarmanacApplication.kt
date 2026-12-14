package io.github.alarmanac.app

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import io.github.alarmanac.app.alarm.AlarmNotifications
import io.github.alarmanac.app.alarm.AlarmScheduler
import io.github.alarmanac.app.alarm.SystemExactAlarmClock
import io.github.alarmanac.app.alarm.SystemUpcomingNotices
import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.calendar.CalendarBriefingSource
import io.github.alarmanac.app.calendar.CalendarReader
import io.github.alarmanac.app.calendar.ContentResolverCalendarReader
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.AppDatabase
import io.github.alarmanac.app.data.DataStoreSettingsRepository
import io.github.alarmanac.app.data.RoomAlarmRepository
import io.github.alarmanac.app.data.SettingsRepository
import kotlinx.coroutines.flow.first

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

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create {
                preferencesDataStoreFile(DataStoreSettingsRepository.FILE_NAME)
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        AlarmNotifications.createChannels(this)
    }
}
