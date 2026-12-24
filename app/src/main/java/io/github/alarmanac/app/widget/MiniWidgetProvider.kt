package io.github.alarmanac.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.MainActivity
import io.github.alarmanac.app.R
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
 * Mini home screen widget (one cell): the time of the next Alarmanac alarm on an
 * alarm clock drawing, on its face ("--:--" when no alarm is on). Widgets cannot draw outlined text,
 * so the app draws the clock and the time into one bitmap (white text, black outline). It is
 * redrawn on the same events as [ClockWidgetProvider]. A tap opens the app.
 */
class MiniWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in REFRESH_ACTIONS) {
            requestUpdate(context)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                updateWidgets(context, manager, ids)
            } catch (e: Exception) {
                Log.w(TAG, "Mini widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(midnightIntent(context))
    }

    companion object {
        private const val TAG = "MiniWidget"

        /** Sent by the app itself at midnight ("Wed 07:00" becomes "07:00" the day before). */
        private const val ACTION_REFRESH = "io.github.alarmanac.app.widget.MINI_REFRESH"

        private val REFRESH_ACTIONS = setOf(
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
        )

        /** Side of the widget bitmap; the launcher scales it to the widget. */
        private const val BITMAP_SIDE_DP = 160f

        /** Outline width, as a share of the text size. */
        private const val STROKE = 0.16f

        /** Redraws every mini widget, if there is any. Cheap when there is none. */
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, MiniWidgetProvider::class.java))
            if (ids.isEmpty()) return
            context.sendBroadcast(
                Intent(context, MiniWidgetProvider::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            )
        }

        private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, MiniWidgetProvider::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as AlarmanacApplication
            val timeFormat = app.settingsRepository.settings.first().timeFormat
            val now = ZonedDateTime.now()
            val today = now.toLocalDate()
            val ring = nextRing(app.alarmRepository.alarms.first(), now)
            val locale = context.resources.configuration.locales[0]

            // "7:00" without the leading zero; in 12-hour format "7:00" and, on its own
            // line, the AM/PM marker, so the face stays readable at one cell.
            val use24 = timeFormat.use24Hour(DateFormat.is24HourFormat(context))
            val timePattern = if (use24) {
                withoutLeadingZero(DateFormat.getBestDateTimePattern(locale, "Hm"))
            } else {
                DateFormat.getBestDateTimePattern(locale, "hm").replace("a", "").trim { it.isWhitespace() || Character.isSpaceChar(it) }
            }
            val timeFormatter = DateTimeFormatter.ofPattern(timePattern, locale)
            val shortDate = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)

            val text = miniWidgetText(
                today = today,
                ring = ring,
                none = context.getString(R.string.widget_mini_none),
                time = { it.format(timeFormatter) },
                // Capitalized: Italian and others write weekday names in lower case.
                weekday = { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale).replaceFirstChar { c -> c.titlecase(locale) } },
                date = { it.format(shortDate) },
            )
            val marker = if (ring != null && !use24) ring.format(DateTimeFormatter.ofPattern("a", locale)) else null
            val description = if (ring == null) {
                context.getString(R.string.widget_mini_no_alarm)
            } else {
                context.getString(
                    R.string.widget_next_alarm_description,
                    ClockWidgetProvider.nextAlarmText(context, timeFormat, today, ring),
                )
            }

            val views = RemoteViews(context.packageName, R.layout.widget_mini).apply {
                setImageViewBitmap(R.id.widget_mini_image, clockWithText(context, text, marker))
                setContentDescription(R.id.widget_mini_root, description)
                setOnClickPendingIntent(
                    R.id.widget_mini_root,
                    PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
            scheduleMidnightUpdate(context, now)
        }

        /**
         * The alarm clock drawing with [text] (and the AM/PM [marker]) centered on its face,
         * in bold white with a black outline. The lines shrink together to fit the face.
         */
        private fun clockWithText(context: Context, text: MiniWidgetText, marker: String?): Bitmap {
            val side = (BITMAP_SIDE_DP * context.resources.displayMetrics.density).toInt()
            val bitmap = createBitmap(side, side)
            val canvas = Canvas(bitmap)
            ContextCompat.getDrawable(context, R.drawable.widget_mini_clock)?.apply {
                setBounds(0, 0, side, side)
                draw(canvas)
            }

            // The face in the 48 x 48 drawing: center (24, 26), radius 15.
            val unit = side / 48f
            val centerX = 24 * unit
            val centerY = 26 * unit
            val boxWidth = 2 * 15 * unit * 0.86f
            val boxHeight = 2 * 15 * unit * 0.78f

            // Each line with its size relative to the time line.
            val lines = listOfNotNull(
                text.day?.let { it to 0.55f },
                text.time to 1f,
                marker?.let { it to 0.5f },
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.DEFAULT_BOLD
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                textAlign = Paint.Align.CENTER
            }
            // Measure at size 100, then scale everything to fit the box.
            val base = 100f
            fun lineHeight(scale: Float): Float {
                paint.textSize = base * scale
                return paint.fontMetrics.let { it.descent - it.ascent }
            }
            val widest = lines.maxOf { (line, scale) ->
                paint.textSize = base * scale
                paint.measureText(line) + STROKE * base * scale
            }
            val totalHeight = lines.sumOf { (_, scale) -> lineHeight(scale).toDouble() }.toFloat()
            val fit = minOf(boxWidth / widest, boxHeight / totalHeight)

            var top = centerY - totalHeight * fit / 2
            for ((line, scale) in lines) {
                val size = base * scale * fit
                paint.textSize = size
                val metrics = paint.fontMetrics
                val baseline = top - metrics.ascent
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * STROKE
                paint.color = Color.BLACK
                canvas.drawText(line, centerX, baseline, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                canvas.drawText(line, centerX, baseline, paint)
                top += metrics.descent - metrics.ascent
            }
            return bitmap
        }

        private fun scheduleMidnightUpdate(context: Context, now: ZonedDateTime) {
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusSeconds(5)
            context.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.RTC, midnight.toInstant().toEpochMilli(), midnightIntent(context))
        }
    }
}
