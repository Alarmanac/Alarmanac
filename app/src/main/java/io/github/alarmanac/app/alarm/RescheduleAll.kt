package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.AlarmRepository
import kotlinx.coroutines.flow.first

/**
 * Registers the next occurrence of every enabled alarm again (and cancels disabled ones).
 *
 * Needed because the system forgets or misplaces alarms in some situations: all alarms
 * are deleted on reboot and on app update or force-stop, and a change of clock or time
 * zone moves the local time an alarm should ring at.
 */
suspend fun rescheduleAll(repository: AlarmRepository, scheduler: AlarmScheduler) {
    repository.alarms.first().forEach { scheduler.schedule(it) }
}
