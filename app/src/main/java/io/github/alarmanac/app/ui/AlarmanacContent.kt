package io.github.alarmanac.app.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alarmanac.app.AlarmanacApplication
import io.github.alarmanac.app.data.AppSettings
import io.github.alarmanac.app.data.useDark
import io.github.alarmanac.app.ui.theme.AlarmanacTheme

/**
 * Sets an activity's Compose content with the app options applied: the chosen theme
 * (also for the system bar icons) and the chosen time format ([LocalTimeFormat]).
 * Nothing is drawn until the options are loaded (a few milliseconds), so the screen
 * does not flash in the wrong theme.
 */
fun ComponentActivity.setAlarmanacContent(content: @Composable () -> Unit) {
    val repository = (application as AlarmanacApplication).settingsRepository
    setContent {
        val settings by repository.settings.collectAsStateWithLifecycle(initialValue = null)
        settings?.let { AlarmanacContent(it, onDarkThemeChange = ::applySystemBarStyle, content = content) }
    }
}

/** Provides the app options to [content]; usable without an activity (previews, tests). */
@Composable
fun AlarmanacContent(
    settings: AppSettings,
    onDarkThemeChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val dark = settings.themeMode.useDark(isSystemInDarkTheme())
    LaunchedEffect(dark) { onDarkThemeChange(dark) }
    CompositionLocalProvider(LocalTimeFormat provides settings.timeFormat) {
        AlarmanacTheme(darkTheme = dark, content = content)
    }
}

/** Light or dark system bar icons to match the app theme rather than the phone's. */
private fun ComponentActivity.applySystemBarStyle(dark: Boolean) {
    val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}
