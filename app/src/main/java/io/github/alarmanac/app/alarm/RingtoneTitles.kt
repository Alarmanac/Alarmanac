package io.github.alarmanac.app.alarm

import android.content.Context
import android.media.RingtoneManager
import android.util.Log
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Names of chosen alarm sounds, for display. */
fun interface RingtoneTitles {
    /** The sound's name, or null if it cannot be played any more (for example, a deleted file). */
    suspend fun title(uri: String): String?
}

/** Reads names from the system's media database. */
class SystemRingtoneTitles(context: Context) : RingtoneTitles {

    private val context = context.applicationContext

    override suspend fun title(uri: String): String? = withContext(Dispatchers.IO) {
        try {
            val parsed = uri.toUri()
            // getTitle() alone may still return a name for a file that is gone, so first
            // check that the sound can be opened, as the player will do when ringing.
            context.contentResolver.openAssetFileDescriptor(parsed, "r")?.close() ?: return@withContext null
            RingtoneManager.getRingtone(context, parsed)?.getTitle(context)
        } catch (e: Exception) {
            Log.w(TAG, "Sound not available: $uri", e)
            null
        }
    }

    private companion object {
        const val TAG = "RingtoneTitles"
    }
}
