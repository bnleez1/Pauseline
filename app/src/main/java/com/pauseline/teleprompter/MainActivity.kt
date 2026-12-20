package com.pauseline.teleprompter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pauseline.teleprompter.ui.theme.PauselineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startRoute = intent?.getStringExtra("start_route")
        setContent {
            PauselineTheme {
                PauselineApp(initialRoute = startRoute)
            }
        }
    }
}
