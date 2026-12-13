package io.github.alarmanac.app.ui.info

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import io.github.alarmanac.app.BuildConfig
import io.github.alarmanac.app.R
import java.net.URLEncoder

/** Web pages the app links to. They open in the browser: the app has no INTERNET permission. */
object Links {
    const val REPOSITORY = "https://github.com/Alarmanac/Alarmanac"
}

/**
 * Technical facts added to a bug report so that the user does not have to look them
 * up. Nothing personal and nothing from the calendar.
 */
data class BugReportInfo(
    val appVersion: String,
    val androidVersion: String,
    val device: String,
    val appLanguage: String,
)

/** [BugReportInfo] for this app and phone. */
fun currentBugReportInfo(context: Context) = BugReportInfo(
    appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    device = "${Build.MANUFACTURER} ${Build.MODEL}",
    appLanguage = context.resources.configuration.locales[0].toLanguageTag(),
)

/**
 * The GitHub "new issue" page with the bug report form (.github/ISSUE_TEMPLATE/bug_report.yml)
 * and its technical fields filled in. GitHub fills a form field from the query
 * parameter named after the field's `id`.
 */
fun bugReportUrl(info: BugReportInfo): String {
    val params = listOf(
        "template" to "bug_report.yml",
        "app-version" to info.appVersion,
        "android-version" to info.androidVersion,
        "device" to info.device,
        "app-language" to info.appLanguage,
    )
    return "${Links.REPOSITORY}/issues/new?" +
        params.joinToString("&") { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" } // Charset overload needs API 33.
}

/** Opens [url] in the browser, or shows a short message if no browser is installed. */
fun openInBrowser(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_browser, Toast.LENGTH_LONG).show()
    }
}
