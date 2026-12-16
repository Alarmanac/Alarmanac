package io.github.alarmanac.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek

/**
 * Database row for an [Alarm].
 *
 * [repeatDays] is a bitmask: bit 0 is Monday, bit 6 is Sunday (see [toDayMask]).
 */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val repeatDays: Int,
    val enabled: Boolean,
    val label: String,
    val readBriefing: Boolean,
    val snoozedUntil: Long?,
    // Added in database version 2; the default fills existing rows during the migration.
    val ringtoneUri: String? = null,
    @ColumnInfo(defaultValue = "0") val volumeRampSeconds: Int = 0,
    // Added in database version 3.
    val skippedUntil: Long? = null,
    // Added in database version 4; existing alarms keep vibrating.
    @ColumnInfo(defaultValue = "1") val vibrate: Boolean = true,
    // Added in database version 5: an AlarmColor key; null (existing alarms) for no color.
    val color: String? = null,
)

fun AlarmEntity.toAlarm(): Alarm = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    repeatDays = repeatDays.toDaySet(),
    enabled = enabled,
    label = label,
    readBriefing = readBriefing,
    snoozedUntil = snoozedUntil,
    ringtoneUri = ringtoneUri,
    // Never negative in practice; coerced so that a bad row cannot crash the app.
    volumeRampSeconds = volumeRampSeconds.coerceAtLeast(0),
    skippedUntil = skippedUntil,
    vibrate = vibrate,
    // An unknown key (for example, written by a newer version) reads as no color.
    color = AlarmColor.fromKey(color),
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    repeatDays = repeatDays.toDayMask(),
    enabled = enabled,
    label = label,
    readBriefing = readBriefing,
    snoozedUntil = snoozedUntil,
    ringtoneUri = ringtoneUri,
    volumeRampSeconds = volumeRampSeconds,
    skippedUntil = skippedUntil,
    vibrate = vibrate,
    color = color?.key,
)

/** Encodes days as a bitmask; [DayOfWeek.getValue] is 1 (Monday) to 7 (Sunday). */
fun Set<DayOfWeek>.toDayMask(): Int = fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

/** Decodes a bitmask written by [toDayMask]; unknown high bits are ignored. */
fun Int.toDaySet(): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) { this and (1 shl (it.value - 1)) != 0 }
