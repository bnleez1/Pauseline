package com.voiceprompt.teleprompter.ui.prompter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voiceprompt.teleprompter.data.AppDatabase
import com.voiceprompt.teleprompter.data.PrompterPreferences
import com.voiceprompt.teleprompter.data.PrompterSettings
import com.voiceprompt.teleprompter.data.ScriptEntity
import com.voiceprompt.teleprompter.engine.EngineStatus
import com.voiceprompt.teleprompter.engine.ScriptTokenizer
import com.voiceprompt.teleprompter.engine.ScriptTracker
import com.voiceprompt.teleprompter.engine.TokenizedScript
import com.voiceprompt.teleprompter.engine.TrackerSnapshot
import com.voiceprompt.teleprompter.engine.TrackerState
import com.voiceprompt.teleprompter.engine.VoskSpeechEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PromptMode {
    VOICE_TRACK,
    AUTO_SCROLL
}

data class PrompterUiState(
    val script: ScriptEntity? = null,
    val tokenized: TokenizedScript = TokenizedScript("", emptyList(), emptyList()),
    val tracker: TrackerSnapshot = TrackerSnapshot(-1, TrackerState.IDLE),
    val mode: PromptMode = PromptMode.VOICE_TRACK,
    val isAutoScrolling: Boolean = false,
    val scrollTriggerToken: Long = 0L
)

class PrompterViewModel(application: Application) : AndroidViewModel(application) {

    private val scriptDao = AppDatabase.getInstance(application).scriptDao()
    private val preferences = PrompterPreferences(application)
    private val speechEngine = VoskSpeechEngine(application)

    val settings: StateFlow<PrompterSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PrompterSettings())

    val engineStatus: StateFlow<EngineStatus> = speechEngine.status
    val audioLevel: StateFlow<Float> = speechEngine.audioLevel

    private val _uiState = MutableStateFlow(PrompterUiState())
    val uiState: StateFlow<PrompterUiState> = _uiState.asStateFlow()

    private var tracker: ScriptTracker? = null
    private var loadedScriptId: Long = -1L

    init {
        viewModelScope.launch {
            speechEngine.ensureModelLoaded()
        }
    }

    fun loadScript(scriptId: Long) {
        if (loadedScriptId == scriptId && _uiState.value.script != null) return
        loadedScriptId = scriptId
        stopAll()

        viewModelScope.launch {
            val entity = scriptDao.getById(scriptId) ?: return@launch
            val tokenized = ScriptTokenizer.tokenize(entity.content)
            val initialIdx = if (entity.lastWordIndex > 0 && entity.lastWordIndex < tokenized.words.size) {
                entity.lastWordIndex - 1
            } else {
                -1
            }
            val newTracker = ScriptTracker(tokenized, initialIdx)
            tracker = newTracker
            _uiState.value = PrompterUiState(
                script = entity,
                tokenized = tokenized,
                tracker = newTracker.snapshot(),
                mode = PromptMode.VOICE_TRACK,
                isAutoScrolling = false,
                scrollTriggerToken = System.nanoTime()
            )
        }
    }

    fun setMode(mode: PromptMode) {
        if (_uiState.value.mode == mode) return
        stopAll()
        _uiState.value = _uiState.value.copy(mode = mode)
    }

    fun toggleVoiceTrack() {
        val currentState = _uiState.value.tracker.state
        if (currentState != TrackerState.IDLE && currentState != TrackerState.FINISHED) {
            stopVoiceTrack()
            return
        }
        startVoiceTrack()
    }

    fun startVoiceTrack() {
        val activeTracker = tracker ?: return
        _uiState.value = _uiState.value.copy(mode = PromptMode.VOICE_TRACK, isAutoScrolling = false)

        viewModelScope.launch {
            val loadResult = speechEngine.ensureModelLoaded()
            if (loadResult.isFailure) return@launch

            if (activeTracker.snapshot().state == TrackerState.FINISHED) {
                activeTracker.reset()
            }
            val snap = activeTracker.startListening(System.currentTimeMillis())
            _uiState.value = _uiState.value.copy(
                tracker = snap,
                scrollTriggerToken = System.nanoTime()
            )

            speechEngine.startListening(
                scope = viewModelScope,
                onNewWords = { words ->
                    val updated = activeTracker.onRecognizedWords(words, System.currentTimeMillis())
                    _uiState.value = _uiState.value.copy(tracker = updated)
                    persistPosition(updated.currentWordIndex)
                },
                onSilenceTick = {
                    val updated = activeTracker.onSilenceTick(System.currentTimeMillis())
                    if (updated != _uiState.value.tracker) {
                        _uiState.value = _uiState.value.copy(tracker = updated)
                    }
                }
            )
        }
    }

    fun stopVoiceTrack() {
        speechEngine.stopListening()
        val snap = tracker?.stop() ?: return
        _uiState.value = _uiState.value.copy(tracker = snap)
        persistPosition(snap.currentWordIndex)
    }

    fun toggleAutoScroll() {
        stopVoiceTrack()
        _uiState.value = _uiState.value.copy(
            mode = PromptMode.AUTO_SCROLL,
            isAutoScrolling = !_uiState.value.isAutoScrolling
        )
    }

    fun stopAutoScroll() {
        if (_uiState.value.isAutoScrolling) {
            _uiState.value = _uiState.value.copy(isAutoScrolling = false)
        }
    }

    fun stopAll() {
        speechEngine.stopListening()
        val snap = tracker?.stop()
        _uiState.value = _uiState.value.copy(
            isAutoScrolling = false,
            tracker = snap ?: _uiState.value.tracker
        )
    }

    fun resetToTop() {
        val wasListening = _uiState.value.tracker.state != TrackerState.IDLE &&
            _uiState.value.tracker.state != TrackerState.FINISHED
        val snap = tracker?.reset() ?: return
        _uiState.value = _uiState.value.copy(
            tracker = snap,
            isAutoScrolling = false,
            scrollTriggerToken = System.nanoTime()
        )
        persistPosition(0)
        if (wasListening && _uiState.value.mode == PromptMode.VOICE_TRACK) {
            // Keep listening seamlessly from word 0
            val resumed = tracker?.startListening(System.currentTimeMillis()) ?: return
            _uiState.value = _uiState.value.copy(tracker = resumed)
        }
    }

    fun jumpToCharOffset(charOffset: Int) {
        val tokenized = _uiState.value.tokenized
        if (tokenized.words.isEmpty()) return
        val wordIndex = tokenized.findWordIndexAtCharOffset(charOffset)
        jumpToWord(wordIndex)
    }

    fun jumpToWord(wordIndex: Int) {
        val activeTracker = tracker ?: return
        val keepListening = _uiState.value.tracker.state != TrackerState.IDLE &&
            _uiState.value.mode == PromptMode.VOICE_TRACK
        val snap = activeTracker.jumpToWord(wordIndex, keepListening = keepListening)
        _uiState.value = _uiState.value.copy(
            tracker = snap,
            scrollTriggerToken = System.nanoTime()
        )
        persistPosition(wordIndex)
    }

    fun updateSettings(transform: (PrompterSettings) -> PrompterSettings) {
        viewModelScope.launch {
            preferences.update(transform)
        }
    }

    private fun persistPosition(wordIndex: Int) {
        val id = _uiState.value.script?.id ?: return
        val clamped = wordIndex.coerceAtLeast(0)
        viewModelScope.launch {
            scriptDao.updateLastWordIndex(id, clamped)
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechEngine.release()
    }
}
