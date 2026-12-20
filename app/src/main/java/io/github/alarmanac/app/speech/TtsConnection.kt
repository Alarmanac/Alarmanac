package io.github.alarmanac.app.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "TtsConnection"
private const val INIT_TIMEOUT_MS = 10_000L

/**
 * Connects to the text-to-speech [engine] (package name; null = system default) and
 * waits until it is ready. If that engine is not installed, Android connects to the
 * default one instead. Returns null if no engine could be reached; otherwise the caller
 * must call [TextToSpeech.shutdown]. Call on the main thread.
 */
suspend fun openTextToSpeech(context: Context, engine: String?): TextToSpeech? {
    val initStatus = CompletableDeferred<Int>()
    // The listener may run before the constructor returns, so it only records the status.
    val listener = TextToSpeech.OnInitListener { status -> initStatus.complete(status) }
    val tts = if (engine == null) TextToSpeech(context, listener) else TextToSpeech(context, listener, engine)
    val status = withTimeoutOrNull(INIT_TIMEOUT_MS) { initStatus.await() }
    if (status != TextToSpeech.SUCCESS) {
        Log.w(TAG, "Text-to-speech engine not available (status $status)")
        tts.shutdown()
        return null
    }
    return tts
}

/** The engine's voices as [VoiceInfo]; empty if the engine does not list voices. */
fun TextToSpeech.voiceInfos(): List<VoiceInfo> =
    // Some engines throw or return null instead of an empty set.
    runCatching { voices }.getOrNull().orEmpty().map { it.toInfo() }

/** The [Voice] called [name], to pass to [TextToSpeech.setVoice]. */
fun TextToSpeech.voiceNamed(name: String): Voice? =
    runCatching { voices }.getOrNull().orEmpty().firstOrNull { it.name == name }

private fun Voice.toInfo() = VoiceInfo(
    name = name,
    locale = locale,
    quality = quality,
    needsNetwork = isNetworkConnectionRequired,
    notInstalled = TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in features.orEmpty(),
)
