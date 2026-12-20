package com.voiceprompt.teleprompter.engine

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.sqrt

sealed interface EngineStatus {
    data object Unloaded : EngineStatus
    data object LoadingModel : EngineStatus
    data object Ready : EngineStatus
    data object Listening : EngineStatus
    data class Error(val message: String) : EngineStatus
}

/**
 * Offline continuous streaming speech recognizer backed by Vosk (vosk-model-small-en-us-0.15).
 * Streams 16 kHz mono PCM from AudioRecord directly into Vosk with zero network calls,
 * zero system beeps, and ~100–150 ms partial-result latency.
 */
class VoskSpeechEngine(private val context: Context) {

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val ASSET_MODEL_DIR = "model-en-us"
        private const val TARGET_MODEL_DIR = "vosk-model-en-us"
    }

    private var model: Model? = null
    private var audioJob: Job? = null

    private val _status = MutableStateFlow<EngineStatus>(EngineStatus.Unloaded)
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    suspend fun ensureModelLoaded(): Result<Unit> {
        if (model != null) {
            if (_status.value is EngineStatus.Unloaded || _status.value is EngineStatus.Error) {
                _status.value = EngineStatus.Ready
            }
            return Result.success(Unit)
        }

        _status.value = EngineStatus.LoadingModel
        return runCatching {
            val loaded = suspendCancellableCoroutine<Model> { cont ->
                StorageService.unpack(
                    context.applicationContext,
                    ASSET_MODEL_DIR,
                    TARGET_MODEL_DIR,
                    { unpackedModel ->
                        if (cont.isActive) cont.resume(unpackedModel)
                    },
                    { exception ->
                        if (cont.isActive) cont.resumeWithException(exception)
                    }
                )
            }
            model = loaded
            _status.value = EngineStatus.Ready
        }.onFailure { err ->
            _status.value = EngineStatus.Error(err.message ?: "Failed to load offline speech model")
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening(
        scope: CoroutineScope,
        onNewWords: (List<String>) -> Unit,
        onSilenceTick: () -> Unit
    ) {
        stopListening()
        val loadedModel = model ?: return

        audioJob = scope.launch(Dispatchers.IO) {
            val minBufferBytes = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(SAMPLE_RATE / 5 * 2) // at least ~200 ms

            val bufferSamples = (SAMPLE_RATE / 10).coerceAtLeast(minBufferBytes / 2) // ~100 ms chunks
            val audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSamples * 4
            )

            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                audioRecord.release()
                _status.value = EngineStatus.Error("Microphone could not be initialized")
                return@launch
            }

            val recognizer = Recognizer(loadedModel, SAMPLE_RATE.toFloat())
            val pcmBuffer = ShortArray(bufferSamples)
            var emittedWords = emptyList<String>()

            try {
                audioRecord.startRecording()
                _status.value = EngineStatus.Listening

                while (currentCoroutineContext().isActive) {
                    val read = audioRecord.read(pcmBuffer, 0, pcmBuffer.size)
                    if (read <= 0) {
                        delay(20)
                        continue
                    }

                    // Update normalized RMS mic level for UI indicator
                    _audioLevel.value = computeNormalizedRms(pcmBuffer, read)

                    val isFinal = recognizer.acceptWaveForm(pcmBuffer, read)
                    if (isFinal) {
                        val text = parseJsonField(recognizer.result, "text")
                        val words = splitWords(text)
                        val delta = extractDelta(emittedWords, words)
                        if (delta.isNotEmpty()) {
                            onNewWords(delta)
                        }
                        emittedWords = emptyList()
                    } else {
                        val partial = parseJsonField(recognizer.partialResult, "partial")
                        val words = splitWords(partial)
                        val delta = extractDelta(emittedWords, words)
                        if (delta.isNotEmpty()) {
                            onNewWords(delta)
                            emittedWords = words
                        } else if (words.size < emittedWords.size) {
                            // Hypothesis contracted; keep prefix synced
                            emittedWords = words
                        }
                    }

                    onSilenceTick()
                }
            } catch (e: Exception) {
                if (currentCoroutineContext().isActive) {
                    _status.value = EngineStatus.Error(e.message ?: "Audio capture error")
                }
            } finally {
                _audioLevel.value = 0f
                runCatching { audioRecord.stop() }
                runCatching { audioRecord.release() }
                runCatching { recognizer.close() }
                if (_status.value == EngineStatus.Listening) {
                    _status.value = EngineStatus.Ready
                }
            }
        }
    }

    fun stopListening() {
        audioJob?.cancel()
        audioJob = null
        _audioLevel.value = 0f
        if (_status.value == EngineStatus.Listening) {
            _status.value = EngineStatus.Ready
        }
    }

    fun release() {
        stopListening()
        runCatching { model?.close() }
        model = null
        _status.value = EngineStatus.Unloaded
    }

    private fun extractDelta(previous: List<String>, current: List<String>): List<String> {
        if (current.isEmpty()) return emptyList()
        var common = 0
        val limit = minOf(previous.size, current.size)
        while (common < limit && previous[common] == current[common]) {
            common++
        }
        return if (common < current.size) current.subList(common, current.size) else emptyList()
    }

    private fun parseJsonField(json: String, field: String): String {
        return runCatching { JSONObject(json).optString(field, "") }.getOrDefault("")
    }

    private fun splitWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }

    private fun computeNormalizedRms(samples: ShortArray, count: Int): Float {
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        val rms = sqrt(sumSq / count)
        // Map typical voice RMS (~200..6000) into 0f..1f
        return ((rms - 120.0) / 4500.0).toFloat().coerceIn(0f, 1f)
    }
}
