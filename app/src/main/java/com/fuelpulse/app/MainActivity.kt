package com.fuelpulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fuelpulse.app.notifications.RefuelReminderScheduler
import com.fuelpulse.app.ui.FuelPulseApp
import com.fuelpulse.app.ui.theme.FuelPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RefuelReminderScheduler.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            FuelPulseTheme {
                FuelPulseApp()
            }
        }
    }
}
