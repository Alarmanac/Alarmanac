package io.github.alarmanac.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.alarmanac.app.ui.list.AlarmListScreen
import io.github.alarmanac.app.ui.theme.AlarmanacTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlarmanacTheme {
                // The "add alarm" action is wired up in step 3 of docs/MVP_PLAN.md.
                AlarmListScreen(onAddAlarm = {})
            }
        }
    }
}
