package com.voiceprompt.teleprompter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.voiceprompt.teleprompter.ui.theme.VoicePromptTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startRoute = intent?.getStringExtra("start_route")
        setContent {
            VoicePromptTheme {
                VoicePromptApp(initialRoute = startRoute)
            }
        }
    }
}
