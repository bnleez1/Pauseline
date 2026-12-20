package com.voiceprompt.teleprompter.ui.prompter

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voiceprompt.teleprompter.data.PrompterSettings
import com.voiceprompt.teleprompter.engine.EngineStatus
import com.voiceprompt.teleprompter.engine.TokenizedScript
import com.voiceprompt.teleprompter.engine.TrackerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
fun PrompterScreen(
    scriptId: Long,
    viewModel: PrompterViewModel,
    onNavigateBack: () -> Unit,
    onOpenManual: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val engineStatus by viewModel.engineStatus.collectAsState()
    val audioLevel by viewModel.audioLevel.collectAsState()

    var showSettings by remember { mutableStateOf(false) }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            viewModel.startVoiceTrack()
        } else {
            permissionDeniedMsg = "Microphone permission is required for VoiceTrack."
        }
    }

    LaunchedEffect(scriptId) {
        viewModel.loadScript(scriptId)
    }

    // Keep screen awake while prompting and stop mic cleanly on exit
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            viewModel.stopAll()
        }
    }

    val scrollState = rememberScrollState()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // Smoothly scroll active spoken word to the eye-line reading guide
    LaunchedEffect(
        uiState.tracker.currentWordIndex,
        uiState.scrollTriggerToken,
        textLayoutResult,
        uiState.mode
    ) {
        if (uiState.mode != PromptMode.VOICE_TRACK) return@LaunchedEffect
        val layout = textLayoutResult ?: return@LaunchedEffect
        val words = uiState.tokenized.words
        if (words.isEmpty()) return@LaunchedEffect

        val targetWordIdx = (uiState.tracker.currentWordIndex + 1).coerceIn(0, words.lastIndex)
        val charStart = words[targetWordIdx].charStart.coerceIn(0, uiState.tokenized.rawText.length)
        val box = runCatching { layout.getBoundingBox(charStart) }.getOrNull() ?: return@LaunchedEffect

        val targetScrollY = box.top.roundToInt().coerceIn(0, scrollState.maxValue)
        if (kotlin.math.abs(scrollState.value - targetScrollY) > 6) {
            scrollState.animateScrollTo(
                value = targetScrollY,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
    }

    // Timed Auto-Scroll fallback loop (60 fps smooth scrolling calibrated to WPM)
    LaunchedEffect(uiState.mode, uiState.isAutoScrolling, settings.autoScrollWpm, textLayoutResult) {
        if (uiState.mode != PromptMode.AUTO_SCROLL || !uiState.isAutoScrolling) return@LaunchedEffect
        val totalWords = uiState.tokenized.words.size.coerceAtLeast(1)
        var fractionalAccumulator = 0f
        var lastFrameNs = System.nanoTime()

        while (isActive) {
            delay(16L)
            val nowNs = System.nanoTime()
            val dtSec = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNs = nowNs

            val maxScroll = scrollState.maxValue
            if (maxScroll <= 0 || scrollState.value >= maxScroll) {
                viewModel.stopAutoScroll()
                break
            }

            val totalDurationSec = (totalWords.toFloat() / settings.autoScrollWpm.toFloat()) * 60f
            val pixelsPerSec = maxScroll.toFloat() / totalDurationSec.coerceAtLeast(1f)
            fractionalAccumulator += pixelsPerSec * dtSec
            val deltaPx = fractionalAccumulator.toInt()
            if (deltaPx >= 1) {
                fractionalAccumulator -= deltaPx
                scrollState.scrollTo((scrollState.value + deltaPx).coerceAtMost(maxScroll))
            }
        }
    }

    val bgColor = Color(settings.theme.backgroundArgb)
    val textColor = Color(settings.theme.textArgb)
    val spokenColor = Color(settings.theme.spokenTextArgb)
    val highlightColor = Color(settings.theme.highlightArgb)
    val cueColor = Color(settings.theme.cueArgb)

    val annotatedScript = remember(
        uiState.tokenized,
        uiState.tracker.currentWordIndex,
        settings.theme,
        settings.highlightSpokenWords
    ) {
        buildStyledScript(
            tokenized = uiState.tokenized,
            currentWordIndex = uiState.tracker.currentWordIndex,
            baseColor = textColor,
            spokenColor = spokenColor,
            highlightColor = highlightColor,
            cueColor = cueColor,
            dimSpoken = settings.highlightSpokenWords
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val topSpacerDp = with(density) { (viewportHeightPx * settings.guidePositionFraction).toDp() }
            val bottomSpacerDp = with(density) { (viewportHeightPx * (1f - settings.guidePositionFraction)).toDp() }
            val horizontalPadDp = maxWidth * settings.horizontalMarginFraction

            // Main scrollable teleprompter script canvas (with optional horizontal/vertical mirroring)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (settings.mirrorHorizontal) -1f else 1f
                        scaleY = if (settings.mirrorVertical) -1f else 1f
                    }
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalPadDp)
            ) {
                Spacer(Modifier.height(topSpacerDp))

                Text(
                    text = annotatedScript,
                    fontSize = settings.fontSizeSp.sp,
                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                    fontWeight = FontWeight.Medium,
                    onTextLayout = { textLayoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(uiState.tokenized) {
                            detectTapGestures { offset ->
                                val layout = textLayoutResult ?: return@detectTapGestures
                                val charOffset = layout.getOffsetForPosition(offset)
                                viewModel.jumpToCharOffset(charOffset)
                            }
                        }
                )

                Spacer(Modifier.height(bottomSpacerDp))
            }

            // Eye-line reading guide overlay
            if (settings.showReadingGuide) {
                val guideOffsetY = (viewportHeightPx * settings.guidePositionFraction).roundToInt()
                val bandHeightDp = with(density) { (settings.fontSizeSp * settings.lineHeightMultiplier * 1.15f).sp.toDp() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, guideOffsetY - 8) }
                        .height(bandHeightDp)
                        .background(highlightColor.copy(alpha = 0.08f))
                ) {
                    // Left & right eye-line pointer ticks
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(12.dp)
                            .height(4.dp)
                            .background(highlightColor, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(12.dp)
                            .height(4.dp)
                            .background(highlightColor, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                    )
                }
            }
        }

        // Top HUD bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.65f))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            StatusPill(
                mode = uiState.mode,
                trackerState = uiState.tracker.state,
                isAutoScrolling = uiState.isAutoScrolling,
                engineStatus = engineStatus,
                audioLevel = audioLevel,
                permissionError = permissionDeniedMsg
            )

            Row {
                IconButton(
                    onClick = { viewModel.updateSettings { it.copy(mirrorHorizontal = !it.mirrorHorizontal) } }
                ) {
                    Icon(
                        imageVector = Icons.Default.Flip,
                        contentDescription = "Toggle Mirror",
                        tint = if (settings.mirrorHorizontal) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Prompter Settings",
                        tint = Color.White
                    )
                }
            }
        }

        // Bottom control dock
        Surface(
            color = Color(0xE60F172A),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                if (uiState.mode == PromptMode.AUTO_SCROLL) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${settings.autoScrollWpm} WPM",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.width(74.dp)
                        )
                        Slider(
                            value = settings.autoScrollWpm.toFloat(),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(autoScrollWpm = v.roundToInt()) }
                            },
                            valueRange = 60f..260f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Mode switcher
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = uiState.mode == PromptMode.VOICE_TRACK,
                            onClick = { viewModel.setMode(PromptMode.VOICE_TRACK) },
                            label = { Text("Voice", maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        FilterChip(
                            selected = uiState.mode == PromptMode.AUTO_SCROLL,
                            onClick = { viewModel.setMode(PromptMode.AUTO_SCROLL) },
                            label = { Text("Timer", maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    // Primary Start / Pause action
                    val isVoiceActive = uiState.mode == PromptMode.VOICE_TRACK &&
                        uiState.tracker.state != TrackerState.IDLE &&
                        uiState.tracker.state != TrackerState.FINISHED
                    val isActive = if (uiState.mode == PromptMode.VOICE_TRACK) isVoiceActive else uiState.isAutoScrolling

                    FilledIconButton(
                        onClick = {
                            if (uiState.mode == PromptMode.VOICE_TRACK) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.toggleVoiceTrack()
                                }
                            } else {
                                viewModel.toggleAutoScroll()
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isActive) Color(0xFFEF4444) else Color(0xFF22C55E),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        val icon = when {
                            uiState.mode == PromptMode.VOICE_TRACK && isVoiceActive -> Icons.Default.MicOff
                            uiState.mode == PromptMode.VOICE_TRACK -> Icons.Default.Mic
                            uiState.isAutoScrolling -> Icons.Default.Pause
                            else -> Icons.Default.PlayArrow
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = if (isActive) "Stop" else "Start",
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Reset to top
                    IconButton(onClick = { viewModel.resetToTop() }) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Restart from top",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        PrompterSettingsSheet(
            settings = settings,
            onUpdate = viewModel::updateSettings,
            onOpenManual = onOpenManual,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun StatusPill(
    mode: PromptMode,
    trackerState: TrackerState,
    isAutoScrolling: Boolean,
    engineStatus: EngineStatus,
    audioLevel: Float,
    permissionError: String?
) {
    val (label, dotColor) = when {
        permissionError != null -> permissionError to Color(0xFFEF4444)
        engineStatus is EngineStatus.LoadingModel -> "Loading offline voice model…" to Color(0xFF38BDF8)
        engineStatus is EngineStatus.Error -> engineStatus.message to Color(0xFFEF4444)
        mode == PromptMode.AUTO_SCROLL && isAutoScrolling -> "Auto-scrolling" to Color(0xFF22C55E)
        mode == PromptMode.AUTO_SCROLL -> "Timer paused" to Color(0xFF94A3B8)
        trackerState == TrackerState.TRACKING -> "Tracking voice" to Color(0xFF22C55E)
        trackerState == TrackerState.LISTENING -> "Listening — start speaking" to Color(0xFF38BDF8)
        trackerState == TrackerState.PAUSED_SILENCE -> "Paused — waiting…" to Color(0xFFFACC15)
        trackerState == TrackerState.PAUSED_OFF_SCRIPT -> "Off-script — holding" to Color(0xFFFB923C)
        trackerState == TrackerState.FINISHED -> "End of script" to Color(0xFF22C55E)
        else -> "Tap mic to start" to Color(0xFF94A3B8)
    }

    Surface(
        color = Color(0xCC1E293B),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            val dotSize = (8f + audioLevel * 5f).dp
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

private fun buildStyledScript(
    tokenized: TokenizedScript,
    currentWordIndex: Int,
    baseColor: Color,
    spokenColor: Color,
    highlightColor: Color,
    cueColor: Color,
    dimSpoken: Boolean
) = buildAnnotatedString {
    val raw = tokenized.rawText
    append(raw)

    // Base upcoming text color
    addStyle(SpanStyle(color = baseColor), 0, raw.length)

    // Dim already-spoken text
    if (dimSpoken && currentWordIndex >= 0 && tokenized.words.isNotEmpty()) {
        val safeIdx = currentWordIndex.coerceAtMost(tokenized.words.lastIndex)
        val spokenEnd = tokenized.words[safeIdx].charEnd.coerceIn(0, raw.length)
        if (spokenEnd > 0) {
            addStyle(SpanStyle(color = spokenColor), 0, spokenEnd)
        }
    }

    // Highlight the next expected word softly so the eye anchors instantly
    if (tokenized.words.isNotEmpty()) {
        val activeIdx = (currentWordIndex + 1).coerceIn(0, tokenized.words.lastIndex)
        val w = tokenized.words[activeIdx]
        if (w.charStart in 0..raw.length && w.charEnd in w.charStart..raw.length) {
            addStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Bold
                ),
                w.charStart,
                w.charEnd
            )
        }
    }

    // Accent [STAGE CUES] so they stand out visually
    for (cue in tokenized.cues) {
        if (cue.charStart in 0..raw.length && cue.charEnd in cue.charStart..raw.length) {
            addStyle(
                SpanStyle(
                    color = cueColor,
                    fontWeight = FontWeight.SemiBold
                ),
                cue.charStart,
                cue.charEnd
            )
        }
    }
}
