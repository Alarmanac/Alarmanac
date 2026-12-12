package io.github.alarmanac.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** In-memory [AlarmRepository] for unit tests. */
class FakeAlarmRepository(initial: List<Alarm> = emptyList()) : AlarmRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override val alarms: StateFlow<List<Alarm>> = state

    override suspend fun get(id: Long): Alarm? = state.value.find { it.id == id }

    override suspend fun save(alarm: Alarm): Long {
        val id = if (alarm.id == NEW_ALARM_ID) nextId++ else alarm.id
        state.update { list -> list.filterNot { it.id == id } + alarm.copy(id = id) }
        return id
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        state.update { list -> list.map { if (it.id == id) it.copy(enabled = enabled) else it } }
    }

    override suspend fun delete(id: Long) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
