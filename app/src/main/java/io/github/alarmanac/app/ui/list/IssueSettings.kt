package io.github.alarmanac.app.ui.list

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import io.github.alarmanac.app.alarm.ReliabilityIssue

/** Opens the system settings page where the user can fix [issue]. */
fun openSettingsFor(context: Context, issue: ReliabilityIssue) {
    val packageUri = Uri.fromParts("package", context.packageName, null)
    val intent = when (issue) {
        ReliabilityIssue.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        // Reported only on API 34+, where this settings page exists.
        ReliabilityIssue.FULL_SCREEN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        }
        ReliabilityIssue.EXACT_ALARMS -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Some devices lack the specific page: fall back to the app's details screen.
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
    }
}
