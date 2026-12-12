package io.github.alarmanac.app.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import java.time.Instant
import java.time.LocalDate

/** Reads calendar events from the device. An interface so that tests can use a fake. */
interface CalendarReader {
    /** Returns the instances around [date], or null if calendar access is not allowed. */
    suspend fun instancesAround(date: LocalDate): List<CalendarInstance>?
}

/**
 * Reads the on-device Calendar Provider (READ_CALENDAR). Nothing is stored or sent:
 * the result only lives in memory while the briefing is built.
 */
class ContentResolverCalendarReader(context: Context) : CalendarReader {

    private val context = context.applicationContext

    override suspend fun instancesAround(date: LocalDate): List<CalendarInstance>? {
        if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        // Query by Julian day, one day either side: all-day events are stored in UTC, and
        // the precise per-day selection is done by eventsOn(), which is unit-tested.
        val today = date.toEpochDay() + JULIAN_DAY_OF_EPOCH
        val uri = CalendarContract.Instances.CONTENT_BY_DAY_URI.buildUpon().let {
            ContentUris.appendId(it, today - 1)
            ContentUris.appendId(it, today + 1)
            it.build()
        }
        return try {
            context.contentResolver.query(
                uri,
                PROJECTION,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            CalendarInstance(
                                title = cursor.getString(0).orEmpty().trim(),
                                begin = Instant.ofEpochMilli(cursor.getLong(1)),
                                end = Instant.ofEpochMilli(cursor.getLong(2)),
                                allDay = cursor.getInt(3) == 1,
                                skipped = cursor.getInt(4) == CalendarContract.Events.STATUS_CANCELED ||
                                    cursor.getInt(5) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED,
                            ),
                        )
                    }
                }
            } ?: emptyList()
        } catch (e: SecurityException) {
            // Permission revoked between the check and the query.
            Log.w(TAG, "Calendar access denied", e)
            null
        }
    }

    private companion object {
        const val TAG = "CalendarReader"

        /** Julian day number of 1970-01-01. */
        const val JULIAN_DAY_OF_EPOCH = 2_440_588L

        val PROJECTION = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
        )
    }
}
