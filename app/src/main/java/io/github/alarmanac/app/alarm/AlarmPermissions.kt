package io.github.alarmanac.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat

/** A setting that can stop alarms from ringing or from showing properly. */
enum class ReliabilityIssue {
    /** Notifications blocked: no ringing notification and no full-screen ring screen. */
    NOTIFICATIONS,

    /** Full-screen intents denied (API 34+): the ring screen appears only as a notification. */
    FULL_SCREEN,

    /** Exact alarms denied (API 31-32 only; later versions grant USE_EXACT_ALARM at install). */
    EXACT_ALARMS,
}

/** Reads the current [ReliabilityIssue]s. An interface so that tests can use a fake. */
fun interface ReliabilityChecker {
    fun currentIssues(): List<ReliabilityIssue>
}

class SystemReliabilityChecker(private val context: Context) : ReliabilityChecker {

    override fun currentIssues(): List<ReliabilityIssue> = buildList {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            add(ReliabilityIssue.NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        ) {
            add(ReliabilityIssue.FULL_SCREEN)
        }
        if (!context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            add(ReliabilityIssue.EXACT_ALARMS)
        }
    }
}
