package io.github.alarmanac.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Access to stored alarms. An interface so that tests can use a fake. */
interface AlarmRepository {
    val alarms: Flow<List<Alarm>>
    suspend fun get(id: Long): Alarm?

    /** Inserts the alarm if its id is 0, otherwise updates it. Returns the alarm's id. */
    suspend fun save(alarm: Alarm): Long
    suspend fun setEnabled(id: Long, enabled: Boolean)
    suspend fun delete(id: Long)
}

class RoomAlarmRepository(private val dao: AlarmDao) : AlarmRepository {

    override val alarms: Flow<List<Alarm>> =
        dao.observeAll().map { rows -> rows.map { it.toAlarm() } }

    override suspend fun get(id: Long): Alarm? = dao.getById(id)?.toAlarm()

    override suspend fun save(alarm: Alarm): Long =
        if (alarm.id == NEW_ALARM_ID) {
            dao.insert(alarm.toEntity())
        } else {
            dao.update(alarm.toEntity())
            alarm.id
        }

    override suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

/** Id of an alarm that has not been saved yet. */
const val NEW_ALARM_ID = 0L
