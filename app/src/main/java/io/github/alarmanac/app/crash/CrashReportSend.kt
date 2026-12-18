package io.github.alarmanac.app.crash

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.info.openInBrowser

/**
 * Opens the mail app on a new message to the project with [report] as its text. The
 * user sends it from the mail app (the app has no INTERNET permission). Returns false
 * if there is no mail app; a short message then shows the address.
 */
fun sendCrashReportByEmail(context: Context, report: CrashReport): Boolean {
    // ACTION_SEND carries a long text reliably; the "mailto:" selector limits the
    // choice to mail apps (the pattern the Android documentation recommends).
    val intent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(crashReportAddress))
        putExtra(Intent.EXTRA_SUBJECT, report.emailSubject())
        putExtra(Intent.EXTRA_TEXT, report.toText())
        selector = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.no_mail_app, crashReportAddress), Toast.LENGTH_LONG).show()
        false
    }
}

/** Opens the GitHub issue form filled in with [report]; [openInBrowser] handles a missing browser. */
fun sendCrashReportOnGitHub(context: Context, report: CrashReport) {
    openInBrowser(context, report.githubUrl())
}
