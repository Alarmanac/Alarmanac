package io.github.alarmanac.app

import android.app.Application
import io.github.alarmanac.app.alarm.AlarmNotifications
import io.github.alarmanac.app.alarm.AlarmScheduler
import io.github.alarmanac.app.alarm.SystemExactAlarmClock
import io.github.alarmanac.app.calendar.BriefingSource
import io.github.alarmanac.app.calendar.CalendarBriefingSource
import io.github.alarmanac.app.calendar.ContentResolverCalendarReader
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.AppDatabase
import io.github.alarmanac.app.data.RoomAlarmRepository

/** Holds the app-wide singletons (simple manual dependency injection). */
class AlarmanacApplication : Application() {

    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(SystemExactAlarmClock(this)) }

    val briefingSource: BriefingSource by lazy {
        CalendarBriefingSource(this, ContentResolverCalendarReader(this))
    }

    val alarmRepository: AlarmRepository by lazy {
        RoomAlarmRepository(AppDatabase.create(this).alarmDao(), alarmScheduler)
    }

    override fun onCreate() {
        super.onCreate()
        AlarmNotifications.createChannels(this)
    }
}
