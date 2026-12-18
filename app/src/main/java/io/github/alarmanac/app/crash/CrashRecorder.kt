package io.github.alarmanac.app.crash

import android.content.Context
import android.util.Log
import io.github.alarmanac.app.ui.info.currentBugReportInfo
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlin.system.exitProcess

/**
 * The one saved crash report, in the app's private no-backup folder (it is not copied to
 * a new phone). A new crash replaces the previous report.
 */
class CrashReportStore(private val file: File) {

    /** Saves [report], replacing any earlier one. Called while the app is crashing: keep it simple. */
    fun write(report: CrashReport) {
        file.writeText(report.toText())
    }

    /** The saved report if it is readable and recent; an old or damaged one is deleted. */
    fun readFresh(now: Instant = Instant.now()): CrashReport? {
        if (!file.exists()) return null
        val report = try {
            parseCrashReport(file.readText())
        } catch (e: IOException) {
            Log.w(TAG, "Could not read the crash report", e)
            null
        }
        if (report == null || !report.isFresh(now)) {
            delete()
            return null
        }
        return report
    }

    fun delete() {
        file.delete()
    }

    companion object {
        private const val TAG = "Alarmanac"
        private const val FILE_NAME = "crash_report.txt"

        fun forApp(context: Context) = CrashReportStore(File(context.noBackupFilesDir, FILE_NAME))
    }
}

/**
 * Saves a report when the app is about to close because of an error nobody caught, then
 * hands the error on to Android's own handler. Android still closes the app and, for
 * users who share diagnostics, sends the crash to Play Console as before.
 */
object CrashRecorder {
    private const val TAG = "Alarmanac"

    /** Call once, first thing in Application.onCreate. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val store = CrashReportStore.forApp(appContext)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        // A "default uncaught exception handler" is called by the JVM for an exception
        // that no code caught, on any thread, just before the process ends.
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                store.write(
                    CrashReport(
                        time = Instant.now(),
                        info = currentBugReportInfo(appContext),
                        thread = thread.name,
                        stackTrace = error.stackTraceToString(), // Includes the "Caused by" chain.
                    ),
                )
            } catch (t: Throwable) {
                // Saving must never hide the real crash.
                Log.w(TAG, "Could not save the crash report", t)
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                // No handler to end the process: end it here, as Android would.
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(10)
            }
        }
    }
}
