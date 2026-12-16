package io.github.alarmanac.app.alarm

import android.util.Log
import java.io.File
import java.io.IOException

/** Where the app remembers the version that last rescheduled the alarms. */
interface LastVersionStore {
    /** The stored version code, or null if none was stored (or it cannot be read). */
    fun read(): Long?

    fun write(versionCode: Long)
}

/**
 * Runs [reschedule] once per app version: when the stored version differs from
 * [currentVersion] (an update, or the first start), and then stores [currentVersion].
 * If [reschedule] fails, nothing is stored, so the next start tries again.
 *
 * Why: an update removes the app's notifications, and on some phones (seen on a Samsung
 * with Android 17) the system kills the app while it delivers MY_PACKAGE_REPLACED, so
 * [RescheduleReceiver] never runs. Checking at the first start after the update brings
 * the upcoming-alarm notifications back. Rescheduling twice is harmless.
 *
 * @return true if [reschedule] ran.
 */
suspend fun rescheduleAfterUpdate(
    currentVersion: Long,
    store: LastVersionStore,
    reschedule: suspend () -> Unit,
): Boolean {
    if (store.read() == currentVersion) return false
    reschedule()
    store.write(currentVersion)
    return true
}

/**
 * [LastVersionStore] in a small text file. Keep it in `noBackupFilesDir`: a restored
 * backup must not claim that this installation has already rescheduled its alarms.
 */
class FileLastVersionStore(private val file: File) : LastVersionStore {

    override fun read(): Long? = try {
        if (file.exists()) file.readText().trim().toLongOrNull() else null
    } catch (e: IOException) {
        Log.w(TAG, "Cannot read ${file.name}", e)
        null
    }

    override fun write(versionCode: Long) {
        try {
            file.writeText(versionCode.toString())
        } catch (e: IOException) {
            Log.w(TAG, "Cannot write ${file.name}", e)
        }
    }

    private companion object {
        const val TAG = "Alarmanac"
    }
}
