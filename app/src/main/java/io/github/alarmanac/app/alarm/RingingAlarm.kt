package io.github.alarmanac.app.alarm

import io.github.alarmanac.app.data.Alarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The alarm that is ringing right now, or null. Written by [AlarmService],
 * observed by the ring screen (same process).
 */
object RingingAlarm {
    private val _current = MutableStateFlow<Alarm?>(null)
    val current: StateFlow<Alarm?> = _current.asStateFlow()

    internal fun set(alarm: Alarm?) {
        _current.value = alarm
    }
}
