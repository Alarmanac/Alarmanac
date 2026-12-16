package io.github.alarmanac.app.ui.ring

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alarmanac.app.R
import io.github.alarmanac.app.alarm.AlarmService
import io.github.alarmanac.app.alarm.RingingAlarm
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.formatTime
import io.github.alarmanac.app.ui.setAlarmanacContent
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import io.github.alarmanac.app.ui.theme.tint
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * Full-screen ring screen, shown over the lock screen. It only displays the ringing
 * alarm and forwards Dismiss/Snooze to [AlarmService]. After a Dismiss with the
 * briefing on, it stays open with a Stop button while the events are read; it closes
 * when ringing (and the briefing) ends.
 */
class RingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        // Without this the lock screen turns the display off again after a few seconds.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // The volume keys change the alarm stream: the ringing sound and the briefing voice.
        volumeControlStream = AudioManager.STREAM_ALARM
        enableEdgeToEdge()
        setAlarmanacContent { RingContent() }
    }

    @Composable
    private fun RingContent() {
        val alarm by RingingAlarm.current.collectAsStateWithLifecycle()
        val briefing by RingingAlarm.briefing.collectAsStateWithLifecycle()
        // The service publishes the alarm a moment after the screen may open.
        var seenAlarm by remember { mutableStateOf(false) }
        LaunchedEffect(alarm, briefing) {
            when {
                alarm != null || briefing -> seenAlarm = true
                seenAlarm -> finish() // Dismissed, snoozed, timed out or briefing over.
                else -> {
                    delay(STALE_SCREEN_TIMEOUT_MS)
                    finish() // Opened without a ringing alarm.
                }
            }
        }
        // Back must not hide a ringing alarm by accident.
        BackHandler {}
        val ringing = alarm
        when {
            ringing != null -> RingScreen(
                alarm = ringing,
                onSnooze = { sendToService(AlarmService.ACTION_SNOOZE) },
                onDismiss = { sendToService(AlarmService.ACTION_DISMISS) },
            )
            briefing -> BriefingScreen(onStop = { sendToService(AlarmService.ACTION_STOP_BRIEFING) })
        }
    }

    private fun sendToService(action: String) {
        startService(Intent(this, AlarmService::class.java).setAction(action))
    }

    companion object {
        private const val STALE_SCREEN_TIMEOUT_MS = 5_000L

        fun intent(context: Context): Intent =
            Intent(context, RingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

@Composable
private fun RingScreen(alarm: Alarm, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    // An alarm with a color fills the screen with it; Dismiss takes the color's accent.
    val tint = alarm.color?.tint()
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = tint?.container ?: colors.surface,
        contentColor = tint?.onContainer ?: colors.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // The current time, like the stock clock: after a snooze or a long ring it
            // differs from the alarm's set time.
            val now = rememberCurrentMinute()
            Text(text = formatTime(now.hour, now.minute), style = MaterialTheme.typography.displayLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = alarm.label.ifEmpty { stringResource(R.string.notification_alarm_title) },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(64.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilledTonalButton(
                    onClick = onSnooze,
                    modifier = Modifier.weight(1f).height(64.dp),
                    colors = if (tint != null) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surface,
                            contentColor = tint.onContainer,
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                ) {
                    Text(stringResource(R.string.ring_snooze), style = MaterialTheme.typography.titleMedium)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(64.dp),
                    colors = if (tint != null) {
                        ButtonDefaults.buttonColors(containerColor = tint.accent, contentColor = tint.onAccent)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) {
                    Text(stringResource(R.string.ring_dismiss), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Shown while today's events are read aloud after Dismiss. */
@Composable
private fun BriefingScreen(onStop: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val now = rememberCurrentMinute()
            Text(text = formatTime(now.hour, now.minute), style = MaterialTheme.typography.displayLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.notification_briefing_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(64.dp))
            FilledTonalButton(onClick = onStop, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.notification_briefing_stop), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** The local time, updated at the start of every minute (time-zone changes included). */
@Composable
private fun rememberCurrentMinute(): LocalTime {
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            val current = LocalTime.now()
            value = current
            // Sleep until just after the next minute starts.
            delay(60_000L - current.second * 1_000L - current.nano / 1_000_000L + 50L)
        }
    }
    return now
}

@Preview(showBackground = true)
@Composable
private fun RingScreenPreview() {
    AlarmanacTheme {
        RingScreen(
            alarm = Alarm(id = 1, hour = 7, minute = 30, label = "Work", color = AlarmColor.TEAL),
            onSnooze = {},
            onDismiss = {},
        )
    }
}
