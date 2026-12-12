package io.github.alarmanac.app

import android.app.Application
import io.github.alarmanac.app.data.AlarmRepository
import io.github.alarmanac.app.data.AppDatabase
import io.github.alarmanac.app.data.RoomAlarmRepository

/** Holds the app-wide singletons (simple manual dependency injection). */
class AlarmanacApplication : Application() {

    val alarmRepository: AlarmRepository by lazy {
        RoomAlarmRepository(AppDatabase.create(this).alarmDao())
    }
}
