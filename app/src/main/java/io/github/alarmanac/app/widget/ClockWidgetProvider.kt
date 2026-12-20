package io.github.alarmanac.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.SpannableString
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.MainActivity
import io.github.alarmanac.app.R
import io.github.alarmanac.app.calendar.clockHourOf
import io.github.alarmanac.app.calendar.timeFormatter
import io.github.alarmanac.app.data.TimeFormat
import io.github.alarmanac.app.data.use24Hour
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home screen clock widget: the time, the date and the next Alarmanac alarm
 * ("Tomorrow at 18:30"). The time is a [android.widget.TextClock], which the launcher
 * keeps current by itself, so the app only updates the widget when the rest can change:
 * alarm changes (see [requestUpdate]), midnight (new date; "Tomorrow" becomes "Today"),
 * the language and the time format. A tap opens the app.
 */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        // Clock, time zone and system language changes and midnight change the texts.
        if (intent.action in REFRESH_ACTIONS) {
            requestUpdate(context)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // goAsync() keeps the receiver alive while the database is read on another thread.
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                updateWidgets(context, manager, ids)
            } catch (e: Exception) {
                Log.w(TAG, "Widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        // The last widget was removed: no more midnight updates.
        context.getSystemService(AlarmManager::class.java).cancel(midnightIntent(context))
    }

    companion object {
        private const val TAG = "ClockWidget"

        /** Sent by the app itself at midnight. */
        private const val ACTION_REFRESH = "io.github.alarmanac.app.widget.REFRESH"

        private val REFRESH_ACTIONS = setOf(
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
        )

        /** Redraws every clock widget, if there is any. Cheap when there is none. */
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            if (ids.isEmpty()) return
            context.sendBroadcast(updateIntent(context, ids))
        }

        private fun updateIntent(context: Context, ids: IntArray) =
            Intent(context, ClockWidgetProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)

        private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            // The widget ids are read when it fires: widgets may be added or removed meanwhile.
            Intent(context, ClockWidgetProvider::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as AlarmanacApplication
            val settings = app.settingsRepository.settings.first()
            val now = ZonedDateTime.now()
            val ring = nextRing(app.alarmRepository.alarms.first(), now)
            val nextAlarm = ring?.let { nextAlarmText(context, settings.timeFormat, now.toLocalDate(), it) }

            val views = RemoteViews(
                mapOf(
                    SizeF(110f, 50f) to remoteViews(context, R.layout.widget_clock_small, settings.timeFormat, nextAlarm),
                    SizeF(200f, 110f) to remoteViews(context, R.layout.widget_clock_large, settings.timeFormat, nextAlarm),
                ),
            )
            ids.forEach { manager.updateAppWidget(it, views) }
            scheduleMidnightUpdate(context, now)
        }

        private fun remoteViews(context: Context, layout: Int, timeFormat: TimeFormat, nextAlarm: String?): RemoteViews {
            val locale = context.resources.configuration.locales[0]
            val views = RemoteViews(context.packageName, layout)

            // TextClock picks format12Hour or format24Hour by itself, in the launcher's language,
            // which may differ from the app's. Giving both the same pattern makes the widget
            // follow the app, like the "next alarm" line. A change of the phone setting sends
            // ACTION_TIME_CHANGED, which redraws the widget.
            val use24 = timeFormat.use24Hour(DateFormat.is24HourFormat(context))
            val pattern = smallMarker(DateFormat.getBestDateTimePattern(locale, if (use24) "Hm" else "hm"))
            views.setCharSequence(R.id.widget_time, "setFormat12Hour", pattern)
            views.setCharSequence(R.id.widget_time, "setFormat24Hour", pattern)
            if (layout == R.layout.widget_clock_large) {
                val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
                val date = LocalDate.now().format(DateTimeFormatter.ofPattern(datePattern, locale))
                views.setTextViewText(R.id.widget_date, date.replaceFirstChar { it.titlecase(locale) })
            }

            if (nextAlarm == null) {
                views.setViewVisibility(R.id.widget_next_alarm, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_next_alarm, View.VISIBLE)
                views.setTextViewText(R.id.widget_next_alarm, nextAlarm)
                views.setContentDescription(R.id.widget_next_alarm, context.getString(R.string.widget_next_alarm_description, nextAlarm))
            }

            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            return views
        }

        /**
         * The pattern with its AM/PM marker ("a") at 40 % size, like the stock clock:
         * TextClock keeps the span on the text that replaces the letter.
         */
        private fun smallMarker(pattern: String): CharSequence {
            val start = pattern.indexOf('a')
            if (start < 0) return pattern
            return SpannableString(pattern).apply {
                setSpan(RelativeSizeSpan(0.4f), start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        /** "Tomorrow at 18:30", "Wednesday at 13:10", "Wed, Jan 7 at 7:00". */
        fun nextAlarmText(context: Context, timeFormat: TimeFormat, today: LocalDate, ring: ZonedDateTime): String {
            val locale = context.resources.configuration.locales[0]
            val day = when (val d = nextAlarmDay(today, ring.toLocalDate())) {
                NextAlarmDay.Today -> context.getString(R.string.day_today)
                NextAlarmDay.Tomorrow -> context.getString(R.string.day_tomorrow)
                // Capitalized: Italian and others write weekday names in lower case.
                is NextAlarmDay.Weekday -> d.day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    .replaceFirstChar { it.titlecase(locale) }
                is NextAlarmDay.Date -> d.date.format(
                    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale),
                )
            }
            val time = ring.toLocalTime()
            val use24 = timeFormat.use24Hour(DateFormat.is24HourFormat(context))
            return context.resources.getQuantityString(
                R.plurals.widget_next_alarm,
                // The quantity is the hour, as in the briefing: Italian "all'1", Spanish "a la 1".
                clockHourOf(use24)(time),
                day,
                timeFormatter(context, timeFormat)(time),
            )
        }

        /** Redraws the widgets just after midnight, when "Tomorrow" becomes "Today". */
        private fun scheduleMidnightUpdate(context: Context, now: ZonedDateTime) {
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusSeconds(5)
            // Inexact and not waking the phone: the widget is only seen with the screen on,
            // and then the update runs. Needs no permission.
            context.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.RTC, midnight.toInstant().toEpochMilli(), midnightIntent(context))
        }
    }
}
