package io.github.alarmanac.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.alarmanac.app.ui.AlarmanacApp
import io.github.alarmanac.app.ui.theme.AlarmanacTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlarmanacTheme {
                AlarmanacApp()
            }
        }
    }
}
