package io.github.alarmanac.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Reads and changes the app options. An interface so that tests can use a fake. */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setTimeFormat(format: TimeFormat)
    suspend fun setThemeMode(mode: ThemeMode)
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

    companion object {
        /** Name of the DataStore file. */
        const val FILE_NAME = "settings"

        // Values are stored by enum name; unknown or missing values mean "Same as system".
        private val TIME_FORMAT = stringPreferencesKey("time_format")
        private val THEME_MODE = stringPreferencesKey("theme_mode")

        fun Preferences.toAppSettings() = AppSettings(
            timeFormat = enumOrDefault(this[TIME_FORMAT], TimeFormat.SYSTEM),
            themeMode = enumOrDefault(this[THEME_MODE], ThemeMode.SYSTEM),
        )

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
