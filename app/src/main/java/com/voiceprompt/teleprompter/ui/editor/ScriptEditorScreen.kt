package com.voiceprompt.teleprompter.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voiceprompt.teleprompter.data.ScriptEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptEditorScreen(
    existingScript: ScriptEntity?,
    onNavigateBack: () -> Unit,
    onSave: (title: String, content: String, andPrompt: Boolean) -> Unit
) {
    var title by remember(existingScript?.id) { mutableStateOf(existingScript?.title.orEmpty()) }
    var content by remember(existingScript?.id) { mutableStateOf(existingScript?.content.orEmpty()) }

    LaunchedEffect(existingScript) {
        if (existingScript != null && title.isEmpty() && content.isEmpty()) {
            title = existingScript.title
            content = existingScript.content
        }
    }

    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val estMinutes = remember(wordCount) {
        if (wordCount == 0) 0 else ((wordCount + 139) / 140).coerceAtLeast(1)
    }
    val canSave = content.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingScript == null) "New Script" else "Edit Script",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        enabled = canSave,
                        onClick = {
                            onSave(
                                title.ifBlank { "Untitled Script" },
                                content,
                                false
                            )
                        }
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Script Title") },
                placeholder = { Text("e.g., Keynote Opening") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$wordCount words • ~$estMinutes min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            val sep = if (content.isBlank() || content.endsWith("\n")) "" else "\n\n"
                            content = "$content$sep[PAUSE]\n\n"
                        },
                        label = { Text("+ [PAUSE]") }
                    )
                    AssistChip(
                        onClick = {
                            val sep = if (content.isBlank() || content.endsWith("\n")) "" else "\n\n"
                            content = "$content$sep[SMILE]\n\n"
                        },
                        label = { Text("+ [SMILE]") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = {
                    Text("Paste or type your script here.\n\nTip: Put stage cues like [PAUSE] or [LOOK AT CAMERA] in brackets—VoiceTrack will display them without waiting for you to say them.")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(Modifier.height(12.dp))

            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        title.ifBlank { "Untitled Script" },
                        content,
                        true
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save & Start Prompting")
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
