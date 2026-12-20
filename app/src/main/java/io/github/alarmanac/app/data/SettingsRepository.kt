package io.github.alarmanac.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.alarmanac.app.alarm.DEFAULT_UPCOMING_NOTICE_MINUTES
import io.github.alarmanac.app.alarm.UPCOMING_NOTICE_CHOICES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Reads and changes the app options. An interface so that tests can use a fake. */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setTimeFormat(format: TimeFormat)
    suspend fun setThemeMode(mode: ThemeMode)

    /** Replaces the set of calendars the briefing does not read. */
    suspend fun setExcludedCalendars(ids: Set<Long>)
    suspend fun setUpcomingNoticeMinutes(minutes: Int)

    /** Chooses the text-to-speech engine (null = system default) and resets the voice. */
    suspend fun setTtsEngine(engine: String?)

    /** Chooses a voice of the current engine (null = automatic). */
    suspend fun setTtsVoice(voice: String?)
    suspend fun setSpeechRate(rate: SpeechRate)
}

/** [SettingsRepository] stored with Preferences DataStore (a small key-value file). */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data.map { it.toAppSettings() }

    override suspend fun setTimeFormat(format: TimeFormat) {
        dataStore.edit { it[TIME_FORMAT] = format.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setExcludedCalendars(ids: Set<Long>) {
        dataStore.edit { it[EXCLUDED_CALENDARS] = ids.mapTo(mutableSetOf()) { id -> id.toString() } }
    }

    override suspend fun setUpcomingNoticeMinutes(minutes: Int) {
        dataStore.edit { it[UPCOMING_NOTICE] = minutes }
    }

    override suspend fun setTtsEngine(engine: String?) {
        dataStore.edit {
            if (engine == null) it.remove(TTS_ENGINE) else it[TTS_ENGINE] = engine
            // Voice names belong to one engine.
            it.remove(TTS_VOICE)
        }
    }

    override suspend fun setTtsVoice(voice: String?) {
        dataStore.edit { if (voice == null) it.remove(TTS_VOICE) else it[TTS_VOICE] = voice }
    }

    override suspend fun setSpeechRate(rate: SpeechRate) {
        dataStore.edit { it[SPEECH_RATE] = rate.name }
    }

    companion object {
        /** Name of the DataStore file. */
        const val FILE_NAME = "settings"

        // Values are stored by enum name; unknown or missing values mean "Same as system".
        private val TIME_FORMAT = stringPreferencesKey("time_format")
        private val THEME_MODE = stringPreferencesKey("theme_mode")

        // A set of strings, because Preferences DataStore has no set-of-numbers type.
        private val EXCLUDED_CALENDARS = stringSetPreferencesKey("excluded_calendars")

        // Minutes; a value that is not one of the choices (none today) means the default.
        private val UPCOMING_NOTICE = intPreferencesKey("upcoming_notice_minutes")

        // Package and voice names as the engine gives them; missing means default / automatic.
        private val TTS_ENGINE = stringPreferencesKey("tts_engine")
        private val TTS_VOICE = stringPreferencesKey("tts_voice")
        private val SPEECH_RATE = stringPreferencesKey("speech_rate")

        fun Preferences.toAppSettings() = AppSettings(
            timeFormat = enumOrDefault(this[TIME_FORMAT], TimeFormat.SYSTEM),
            themeMode = enumOrDefault(this[THEME_MODE], ThemeMode.SYSTEM),
            excludedCalendarIds = this[EXCLUDED_CALENDARS].orEmpty().mapNotNullTo(mutableSetOf()) { it.toLongOrNull() },
            upcomingNoticeMinutes = this[UPCOMING_NOTICE]
                ?.takeIf { it in UPCOMING_NOTICE_CHOICES } ?: DEFAULT_UPCOMING_NOTICE_MINUTES,
            ttsEngine = this[TTS_ENGINE],
            ttsVoice = this[TTS_VOICE],
            speechRate = enumOrDefault(this[SPEECH_RATE], SpeechRate.NORMAL),
        )

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
