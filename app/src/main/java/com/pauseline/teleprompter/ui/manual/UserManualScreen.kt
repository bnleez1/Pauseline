package com.pauseline.teleprompter.ui.manual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class ManualSection(
    val title: String,
    val icon: ImageVector,
    val bullets: List<String>
)

private val MANUAL_SECTIONS = listOf(
    ManualSection(
        title = "1. Quick Start",
        icon = Icons.Default.PlayArrow,
        bullets = listOf(
            "Open any script from the Library (or try the built-in Welcome Test Script) and tap Prompt.",
            "On first launch, Pauseline unpacks its offline English voice model (~2 seconds). No internet connection is required.",
            "Tap the green Microphone button at the bottom and grant Microphone permission when prompted.",
            "Begin reading aloud at your natural pace — the script scrolls automatically to keep your active line on the eye-line guide."
        )
    ),
    ManualSection(
        title = "2. VoiceTrack: Pausing & Going Off-Script",
        icon = Icons.Default.Mic,
        bullets = listOf(
            "Tracking voice (Green): Your spoken words match the script and scrolling follows your cadence.",
            "Paused — waiting… (Yellow): When you stop speaking for more than 1.2 seconds, scrolling freezes immediately until you resume.",
            "Off-script — holding (Orange): If you improvise or ad-lib (3+ non-matching words), Pauseline holds your place and ignores filler/stopwords so it won't drift ahead.",
            "Returning to script: Simply read any 2–3 consecutive words from the script (even if you skipped a sentence or repeated a line) and VoiceTrack locks back on automatically."
        )
    ),
    ManualSection(
        title = "3. Stage Cues & Script Formatting",
        icon = Icons.Default.AutoStories,
        bullets = listOf(
            "Wrap non-spoken directions in square brackets, such as [PAUSE], [SMILE], or [LOOK AT CAMERA].",
            "Stage cues appear highlighted in amber on screen, and VoiceTrack automatically skips over them so you never get stuck.",
            "Use the + [PAUSE] and + [SMILE] chips in the Script Editor to insert cues quickly.",
            "Numbers from 0 to 99 (e.g., \"3\" or \"25\") are automatically matched against their spoken English words."
        )
    ),
    ManualSection(
        title = "4. Tap-to-Jump & Manual Controls",
        icon = Icons.Default.TouchApp,
        bullets = listOf(
            "Tap any word on the teleprompter screen to immediately jump there and re-sync VoiceTrack — even mid-recording.",
            "Scroll manually with your finger at any time to preview ahead or reposition.",
            "Tap the Restart icon (bottom right) to jump back to the top of the script."
        )
    ),
    ManualSection(
        title = "5. Importing Scripts",
        icon = Icons.Default.FileOpen,
        bullets = listOf(
            "Tap Import in the Library top bar to open Android's system file picker (works with local storage, Downloads, and Google Drive).",
            "Supported formats: Plain Text (.txt), Markdown (.md), Microsoft Word (.docx), and PDF (.pdf).",
            "Imported files are converted to editable scripts and stored locally on your device."
        )
    ),
    ManualSection(
        title = "6. Display, Mirroring & Timer Fallback",
        icon = Icons.Default.Flip,
        bullets = listOf(
            "Mirror button (top right): Instantly flips text left-to-right for physical beam-splitter glass teleprompter rigs. Vertical flip is also available in Settings.",
            "Settings (gear icon): Customize font size, line spacing, side margins, eye-line guide height, spoken-word dimming, and 4 studio color themes (Classic Dark, Warm Amber, High Contrast, Daylight).",
            "Timer mode (bottom left): Switch from Voice to Timer for traditional fixed-speed scrolling with an adjustable 60–260 WPM slider."
        )
    ),
    ManualSection(
        title = "7. Privacy & Offline Guarantee",
        icon = Icons.Default.Lock,
        bullets = listOf(
            "100% Offline: All speech recognition runs locally on your Android device using Vosk.",
            "Zero Recording or Upload: Microphone audio is processed transiently in memory and is never saved to disk or sent over the network.",
            "Zero Telemetry: Pauseline collects no analytics, crash reports, ads, or personal data. Your scripts stay exclusively on your device."
        )
    ),
    ManualSection(
        title = "8. Installing & Updating on Android",
        icon = Icons.Default.InstallMobile,
        bullets = listOf(
            "Direct APK Install: Download the Pauseline APK on your phone, open it from your Files/Downloads app, allow 'Install unknown apps' when prompted, and tap Install.",
            "Samsung Galaxy (One UI 6+): Temporarily turn off Settings → Security and privacy → Auto Blocker before installing or enabling USB debugging, then turn it back on afterward.",
            "Updating: Installing a newer Pauseline APK over an existing one preserves all your saved scripts and display settings."
        )
    ),
    ManualSection(
        title = "9. Open-Source Licenses & Legal Notice",
        icon = Icons.Default.Gavel,
        bullets = listOf(
            "License: Pauseline is open-source software released under the MIT License, provided \"AS IS\" without warranty of any kind.",
            "Third-Party Components: Uses Vosk & vosk-model-small-en-us-0.15 (Apache-2.0), JNA (Apache-2.0 / LGPL-2.1), PDFBox-Android (Apache-2.0), AndroidX / Jetpack Compose (Apache-2.0), and Kotlin (Apache-2.0).",
            "Trademark Notice: Pauseline is an independent open-source project and is not affiliated with, endorsed by, or sponsored by Belleau Technologies LLC or PromptSmart+."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManualScreen(
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "User Manual",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pauseline v1.0 • Offline Guide",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(MANUAL_SECTIONS) { section ->
                ManualSectionCard(section)
            }
            item {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ManualSectionCard(section: ManualSection) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            section.bullets.forEach { bullet ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
