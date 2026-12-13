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

    /** True while the briefing is read after a Dismiss; the ring screen stays open. */
    private val _briefing = MutableStateFlow(false)
    val briefing: StateFlow<Boolean> = _briefing.asStateFlow()

    internal fun set(alarm: Alarm?) {
        _current.value = alarm
    }

    internal fun setBriefing(reading: Boolean) {
        _briefing.value = reading
    }
}
