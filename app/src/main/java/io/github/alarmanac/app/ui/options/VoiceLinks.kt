package io.github.alarmanac.app.ui.options

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.info.openInBrowser

/** Store pages of the free engines suggested in "Other voice engines". */
object VoiceEngineLinks {
    /** Speech Services by Google, on Google Play. */
    const val GOOGLE_TTS = "https://play.google.com/store/apps/details?id=com.google.android.tts"

    /** eSpeak NG (open source, GPL-3.0), on F-Droid. */
    const val ESPEAK_NG = "https://f-droid.org/packages/com.reecedunn.espeak/"
}

/**
 * Opens the screen where [engine] (package name; null = default engine) downloads its
 * voices. Android documents this action for "the platform engine"; the engine package is
 * tried first and, if it does not answer, any engine that does.
 */
fun openVoiceDownload(context: Context, engine: String?) {
    val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val attempts = listOfNotNull(engine?.let { Intent(intent).setPackage(it) }, intent)
    for (attempt in attempts) {
        try {
            context.startActivity(attempt)
            return
        } catch (_: ActivityNotFoundException) {
            // Try the next one.
        }
    }
    Toast.makeText(context, R.string.voice_download_unavailable, Toast.LENGTH_LONG).show()
}

/** Opens an engine's store page in the store app or the browser. */
fun openEnginePage(context: Context, url: String) = openInBrowser(context, url)
