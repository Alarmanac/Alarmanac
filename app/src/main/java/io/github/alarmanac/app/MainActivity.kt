package io.github.alarmanac.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.alarmanac.app.alarm.RingingAlarm
import io.github.alarmanac.app.ui.ring.RingActivity
import io.github.alarmanac.app.ui.AlarmanacApp
import io.github.alarmanac.app.ui.setAlarmanacContent
import io.github.alarmanac.app.widget.ClockWidgetProvider
import io.github.alarmanac.app.widget.MiniWidgetProvider
import kotlinx.coroutines.launch

/**
 * The app's only regular screen: the alarm list, the alarm detail, the options and the
 * info screen are composables switched by [AlarmanacApp]. The ring screen is a
 * separate activity ([RingActivity]) because it must show over the lock screen.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        crashForTestIfAsked()
        enableEdgeToEdge()
        setAlarmanacContent {
            AlarmanacApp()
        }
        showRingScreenWhileRinging()
    }

    override fun onStop() {
        super.onStop()
        // The app language or time format may have changed: redraw the widgets.
        ClockWidgetProvider.requestUpdate(this)
        MiniWidgetProvider.requestUpdate(this)
    }

    /**
     * Debug builds only: `adb shell am start -n io.github.alarmanac.app.debug/io.github.alarmanac.app.MainActivity --ez crash_test true`
     * makes the app crash on purpose, to check the crash report. BuildConfig.DEBUG is a
     * constant false in release builds, so R8 removes this code there.
     */
    private fun crashForTestIfAsked() {
        if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_CRASH_TEST, false)) {
            throw IllegalStateException("Test crash asked through adb (debug build)")
        }
    }

    /**
     * If an alarm is ringing while the app is in front, show the ring screen. This is the
     * only way to reach Dismiss when the app's notifications are blocked: then the
     * full-screen notification never appears, and Android does not let the app open the
     * ring screen from the background (verified: the start is reported as BAL_BLOCK).
     */
    private fun showRingScreenWhileRinging() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RingingAlarm.current.collect { alarm ->
                    if (alarm != null) startActivity(RingActivity.intent(this@MainActivity))
                }
            }
        }
    }

    private companion object {
        const val EXTRA_CRASH_TEST = "crash_test"
    }
}
