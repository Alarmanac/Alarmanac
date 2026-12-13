package io.github.alarmanac.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = scope) { folder.root.resolve("settings.preferences_pb") }
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun timeFormat_resolvesSystemAndOverrides() {
        assertTrue(TimeFormat.SYSTEM.use24Hour(system24Hour = true))
        assertFalse(TimeFormat.SYSTEM.use24Hour(system24Hour = false))
        assertFalse(TimeFormat.H12.use24Hour(system24Hour = true))
        assertTrue(TimeFormat.H24.use24Hour(system24Hour = false))
    }

    @Test
    fun themeMode_resolvesSystemAndOverrides() {
        assertTrue(ThemeMode.SYSTEM.useDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.useDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.useDark(systemDark = true))
        assertTrue(ThemeMode.DARK.useDark(systemDark = false))
    }

    @Test
    fun repository_defaultsToSystem() = runBlocking {
        val repository = DataStoreSettingsRepository(dataStore)
        assertEquals(AppSettings(TimeFormat.SYSTEM, ThemeMode.SYSTEM), repository.settings.first())
    }

    @Test
    fun repository_storesChoices() = runBlocking {
        val repository = DataStoreSettingsRepository(dataStore)
        repository.setTimeFormat(TimeFormat.H24)
        repository.setThemeMode(ThemeMode.DARK)
        assertEquals(AppSettings(TimeFormat.H24, ThemeMode.DARK), repository.settings.first())
    }

    @Test
    fun repository_unknownStoredValueMeansSystem() = runBlocking {
        dataStore.edit { it[stringPreferencesKey("time_format")] = "H36" }
        val repository = DataStoreSettingsRepository(dataStore)
        assertEquals(TimeFormat.SYSTEM, repository.settings.first().timeFormat)
    }
}
