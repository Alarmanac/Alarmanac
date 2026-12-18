package io.github.alarmanac.app.crash

import io.github.alarmanac.app.ui.info.BugReportInfo
import io.github.alarmanac.app.ui.info.Links
import io.github.alarmanac.app.ui.info.bugReportUrl
import java.time.Duration
import java.time.Instant

/**
 * What is saved when the app closes because of an unexpected error, and offered to the
 * user at the next start. Only technical facts: never calendar data or alarm labels.
 * The stack trace may hold an exception message; the user sees the whole text in the
 * mail app or on GitHub before sending it.
 */
data class CrashReport(
    val time: Instant,
    val info: BugReportInfo,
    val thread: String,
    val stackTrace: String,
)

/** Reports older than this are deleted without asking: they would no longer help. */
val CRASH_REPORT_MAX_AGE: Duration = Duration.ofDays(30)

/** Longest stack trace put in the GitHub link: browsers and GitHub limit the link length. */
const val GITHUB_STACK_TRACE_MAX = 4000

private const val KEY_TIME = "Time"
private const val KEY_APP = "App version"
private const val KEY_ANDROID = "Android version"
private const val KEY_DEVICE = "Device"
private const val KEY_LANGUAGE = "App language"
private const val KEY_THREAD = "Thread"

/**
 * The report as plain text: one "Key: value" line per fact, an empty line, then the
 * stack trace. The same text is saved in the file and sent by email, so it stays
 * readable for people. English, like the code and the issues on GitHub.
 */
fun CrashReport.toText(): String = buildString {
    appendLine("$KEY_TIME: $time")
    appendLine("$KEY_APP: ${info.appVersion}")
    appendLine("$KEY_ANDROID: ${info.androidVersion}")
    appendLine("$KEY_DEVICE: ${info.device}")
    appendLine("$KEY_LANGUAGE: ${info.appLanguage}")
    appendLine("$KEY_THREAD: $thread")
    appendLine()
    append(stackTrace)
}

/** Reads back what [toText] wrote, or null if the text is damaged. */
fun parseCrashReport(text: String): CrashReport? {
    val split = text.indexOf("\n\n")
    if (split < 0) return null
    val fields = text.substring(0, split).lines().mapNotNull { line ->
        val colon = line.indexOf(": ")
        if (colon < 0) null else line.substring(0, colon) to line.substring(colon + 2)
    }.toMap()
    val time = fields[KEY_TIME]?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    return CrashReport(
        time = time,
        info = BugReportInfo(
            appVersion = fields[KEY_APP] ?: return null,
            androidVersion = fields[KEY_ANDROID] ?: return null,
            device = fields[KEY_DEVICE] ?: return null,
            appLanguage = fields[KEY_LANGUAGE] ?: return null,
        ),
        thread = fields[KEY_THREAD].orEmpty(),
        stackTrace = text.substring(split + 2),
    )
}

/**
 * True if the report is recent enough to offer it. A report "from the future" by up to a
 * day still counts (the clock or time zone may have been changed); further is damaged.
 */
fun CrashReport.isFresh(now: Instant, maxAge: Duration = CRASH_REPORT_MAX_AGE): Boolean {
    val age = Duration.between(time, now)
    return age >= Duration.ofDays(-1) && age <= maxAge
}

/** [text] cut to [max] characters at a line break, with a note that it was shortened. */
fun shortenStackTrace(text: String, max: Int = GITHUB_STACK_TRACE_MAX): String {
    if (text.length <= max) return text
    val cut = text.lastIndexOf('\n', max).takeIf { it > 0 } ?: max
    return text.substring(0, cut) + "\n… (shortened)"
}

/** Subject of the email report. */
fun CrashReport.emailSubject(): String = "Alarmanac ${info.appVersion} crash report"

/** Email address the report goes to. */
val crashReportAddress: String get() = Links.EMAIL

/** The GitHub "new issue" form, filled in with the report (stack trace shortened). */
fun CrashReport.githubUrl(): String = bugReportUrl(
    info = info,
    whatHappened = "The app closed unexpectedly ($time).\n\n```\n${shortenStackTrace(stackTrace)}\n```",
    steps = "(What were you doing just before? For example: an alarm was ringing.)",
)
