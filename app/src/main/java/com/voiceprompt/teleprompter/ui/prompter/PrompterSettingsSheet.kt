package com.voiceprompt.teleprompter.ui.prompter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voiceprompt.teleprompter.data.PrompterSettings
import com.voiceprompt.teleprompter.data.PrompterTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrompterSettingsSheet(
    settings: PrompterSettings,
    onUpdate: ((PrompterSettings) -> PrompterSettings) -> Unit,
    onOpenManual: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Display & Prompter Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            // Color themes
            Text(
                text = "Color Theme",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrompterTheme.entries.forEach { theme ->
                    val selected = settings.theme == theme
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onUpdate { it.copy(theme = theme) } }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(theme.backgroundArgb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        ) {
                            Text(
                                text = "Aa",
                                color = Color(theme.textArgb),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider()
            Spacer(Modifier.height(14.dp))

            // Font size
            SliderRow(
                label = "Font Size",
                valueText = "${settings.fontSizeSp.roundToInt()} sp",
                value = settings.fontSizeSp,
                range = 24f..84f,
                onValueChange = { v -> onUpdate { it.copy(fontSizeSp = v) } }
            )

            // Line spacing
            SliderRow(
                label = "Line Spacing",
                valueText = String.format("%.2fx", settings.lineHeightMultiplier),
                value = settings.lineHeightMultiplier,
                range = 1.15f..1.90f,
                onValueChange = { v -> onUpdate { it.copy(lineHeightMultiplier = v) } }
            )

            // Side margins
            SliderRow(
                label = "Side Margins",
                valueText = "${(settings.horizontalMarginFraction * 100).roundToInt()}%",
                value = settings.horizontalMarginFraction,
                range = 0.02f..0.28f,
                onValueChange = { v -> onUpdate { it.copy(horizontalMarginFraction = v) } }
            )

            // Reading guide vertical position
            SliderRow(
                label = "Eye-Line Guide Position",
                valueText = "${(settings.guidePositionFraction * 100).roundToInt()}% from top",
                value = settings.guidePositionFraction,
                range = 0.16f..0.50f,
                onValueChange = { v -> onUpdate { it.copy(guidePositionFraction = v) } }
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            ToggleRow(
                title = "Mirror Horizontally",
                subtitle = "Flip left-to-right for beam-splitter teleprompter glass",
                checked = settings.mirrorHorizontal,
                onCheckedChange = { c -> onUpdate { it.copy(mirrorHorizontal = c) } }
            )

            ToggleRow(
                title = "Mirror Vertically",
                subtitle = "Flip upside-down for inverted rig mounts",
                checked = settings.mirrorVertical,
                onCheckedChange = { c -> onUpdate { it.copy(mirrorVertical = c) } }
            )

            ToggleRow(
                title = "Show Eye-Line Reading Guide",
                subtitle = "Display side arrows & active-line highlight band",
                checked = settings.showReadingGuide,
                onCheckedChange = { c -> onUpdate { it.copy(showReadingGuide = c) } }
            )

            ToggleRow(
                title = "Dim Spoken Words",
                subtitle = "Visually distinguish already-read text from upcoming lines",
                checked = settings.highlightSpokenWords,
                onCheckedChange = { c -> onUpdate { it.copy(highlightSpokenWords = c) } }
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenManual()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Open User Manual & Privacy Info")
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
