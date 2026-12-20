package com.voiceprompt.teleprompter.engine

enum class TrackerState {
    IDLE,
    LISTENING,
    TRACKING,
    PAUSED_SILENCE,
    PAUSED_OFF_SCRIPT,
    FINISHED
}

data class TrackerSnapshot(
    val currentWordIndex: Int,
    val state: TrackerState,
    val lastSpokenWord: String = ""
)

/**
 * Pure-Kotlin VoiceTrack speech-following alignment engine.
 *
 * Design principles:
 * - Advances smoothly word-by-word when speech matches the script.
 * - Immediately pauses when speech stops (> SILENCE_PAUSE_MS).
 * - Holds position when the speaker goes off-script / ad-libs (>= OFF_SCRIPT_MISS_THRESHOLD
 *   consecutive non-matching spoken words) and refuses to jump on stray stopwords.
 * - Automatically locks back on when the speaker returns to the script via a 2-word anchor
 *   within the recovery window (forward lookahead or short lookback).
 */
class ScriptTracker(
    private val script: TokenizedScript,
    initialWordIndex: Int = -1
) {
    companion object {
        const val SILENCE_PAUSE_MS = 1200L
        const val OFF_SCRIPT_MISS_THRESHOLD = 3
        private const val RECENT_BUFFER_SIZE = 10
        private const val SMALL_SKIP_MAX = 4
        private const val RECOVERY_LOOKAHEAD = 32
        private const val RECOVERY_LOOKBACK = 10
    }

    private val words = script.words
    private var currentWordIndex: Int = initialWordIndex.coerceIn(-1, words.lastIndex)
    private var state: TrackerState = TrackerState.IDLE
    private var consecutiveMisses: Int = 0
    private var lastSpeechTimestampMs: Long = 0L
    private var lastSpokenWord: String = ""
    private val recentSpoken = ArrayDeque<String>(RECENT_BUFFER_SIZE)

    fun snapshot(): TrackerSnapshot = TrackerSnapshot(
        currentWordIndex = currentWordIndex,
        state = state,
        lastSpokenWord = lastSpokenWord
    )

    fun startListening(nowMs: Long = System.currentTimeMillis()): TrackerSnapshot {
        if (words.isEmpty()) {
            state = TrackerState.FINISHED
            return snapshot()
        }
        state = if (currentWordIndex >= words.lastIndex) TrackerState.FINISHED else TrackerState.LISTENING
        consecutiveMisses = 0
        lastSpeechTimestampMs = nowMs
        recentSpoken.clear()
        return snapshot()
    }

    fun stop(): TrackerSnapshot {
        state = TrackerState.IDLE
        consecutiveMisses = 0
        recentSpoken.clear()
        return snapshot()
    }

    fun reset(): TrackerSnapshot {
        currentWordIndex = -1
        consecutiveMisses = 0
        recentSpoken.clear()
        lastSpokenWord = ""
        state = if (state == TrackerState.IDLE) TrackerState.IDLE else TrackerState.LISTENING
        return snapshot()
    }

    /**
     * Manually re-syncs the tracker to a user-selected word (e.g., tap-to-jump or drag).
     * Sets the anchor just before [wordIndex] so speaking [wordIndex] immediately tracks forward.
     */
    fun jumpToWord(wordIndex: Int, keepListening: Boolean = state != TrackerState.IDLE): TrackerSnapshot {
        if (words.isEmpty()) return snapshot()
        val clamped = wordIndex.coerceIn(0, words.lastIndex)
        currentWordIndex = clamped - 1
        consecutiveMisses = 0
        recentSpoken.clear()
        state = if (keepListening) TrackerState.LISTENING else TrackerState.IDLE
        return snapshot()
    }

    fun onSilenceTick(nowMs: Long): TrackerSnapshot {
        if (state == TrackerState.TRACKING &&
            lastSpeechTimestampMs > 0L &&
            nowMs - lastSpeechTimestampMs >= SILENCE_PAUSE_MS
        ) {
            state = TrackerState.PAUSED_SILENCE
        }
        return snapshot()
    }

    fun onRecognizedWords(rawWords: List<String>, timestampMs: Long): TrackerSnapshot {
        if (words.isEmpty() || state == TrackerState.IDLE || state == TrackerState.FINISHED) {
            return snapshot()
        }

        for (raw in rawWords) {
            val spoken = FuzzyMatcher.normalize(raw)
            if (spoken.isEmpty()) continue

            lastSpokenWord = spoken
            lastSpeechTimestampMs = timestampMs
            pushRecent(spoken)

            processWord(spoken)
            if (currentWordIndex >= words.lastIndex) {
                state = TrackerState.FINISHED
                break
            }
        }

        return snapshot()
    }

    private fun processWord(spoken: String) {
        val nextIdx = (currentWordIndex + 1).coerceAtLeast(0)

        // When off-script, require a strong 2-word consecutive anchor to lock back in.
        if (state == TrackerState.PAUSED_OFF_SCRIPT) {
            val anchorEnd = findTwoWordAnchor(
                windowStart = (currentWordIndex - RECOVERY_LOOKBACK).coerceAtLeast(0),
                windowEnd = (currentWordIndex + RECOVERY_LOOKAHEAD).coerceAtMost(words.lastIndex)
            )
            if (anchorEnd != null) {
                currentWordIndex = anchorEnd
                consecutiveMisses = 0
                state = TrackerState.TRACKING
            }
            return
        }

        // 1. Immediate next word (highest priority, lowest latency)
        if (nextIdx <= words.lastIndex && FuzzyMatcher.wordsMatch(spoken, words[nextIdx].normalized)) {
            currentWordIndex = nextIdx
            consecutiveMisses = 0
            state = TrackerState.TRACKING
            return
        }

        // 2. Small forward skip (1..4 words ahead) when ASR drops a word or speaker skips a filler:
        //    - If nextIdx + 1 is a distinctive non-stopword, allow immediate single-word advance.
        //    - For nextIdx + 2 .. nextIdx + 4, allow if distinctive long word (>=6 chars, non-stopword)
        //      OR if the last 2 spoken words form a 2-word anchor there.
        val smallWindowEnd = (nextIdx + SMALL_SKIP_MAX).coerceAtMost(words.lastIndex)
        if (nextIdx + 1 <= smallWindowEnd) {
            val oneAhead = words[nextIdx + 1]
            if (!oneAhead.isStopWord && FuzzyMatcher.wordsMatch(spoken, oneAhead.normalized)) {
                currentWordIndex = nextIdx + 1
                consecutiveMisses = 0
                state = TrackerState.TRACKING
                return
            }
        }

        // Check 2-word anchor in small/medium forward window first (handles skipped words cleanly)
        val forwardAnchor = findTwoWordAnchor(
            windowStart = nextIdx,
            windowEnd = (nextIdx + RECOVERY_LOOKAHEAD).coerceAtMost(words.lastIndex)
        )
        if (forwardAnchor != null) {
            currentWordIndex = forwardAnchor
            consecutiveMisses = 0
            state = TrackerState.TRACKING
            return
        }

        // Allow distinctive long-word (>= 6 chars, non-stopword) match within 2..4 words ahead
        for (i in (nextIdx + 2)..smallWindowEnd) {
            val candidate = words[i]
            if (!candidate.isStopWord &&
                candidate.normalized.length >= 6 &&
                FuzzyMatcher.wordsMatch(spoken, candidate.normalized)
            ) {
                currentWordIndex = i
                consecutiveMisses = 0
                state = TrackerState.TRACKING
                return
            }
        }

        // 3. Short lookback recovery (if speaker restarts the current sentence) via 2-word anchor
        if (currentWordIndex >= 2) {
            val backAnchor = findTwoWordAnchor(
                windowStart = (currentWordIndex - RECOVERY_LOOKBACK).coerceAtLeast(0),
                windowEnd = (currentWordIndex - 1).coerceAtLeast(0)
            )
            if (backAnchor != null) {
                currentWordIndex = backAnchor
                consecutiveMisses = 0
                state = TrackerState.TRACKING
                return
            }
        }

        // 4. No match — count toward off-script detection
        consecutiveMisses++
        if (consecutiveMisses >= OFF_SCRIPT_MISS_THRESHOLD) {
            state = TrackerState.PAUSED_OFF_SCRIPT
        }
    }

    /**
     * Checks if the last 2 (or 3, when both are stopwords) spoken words match consecutive script words
     * in `windowStart..windowEnd`. Returns the index of the final matched word, or null.
     */
    private fun findTwoWordAnchor(windowStart: Int, windowEnd: Int): Int? {
        if (recentSpoken.size < 2 || windowStart >= windowEnd) return null

        val prevSpoken = recentSpoken[recentSpoken.size - 2]
        val currSpoken = recentSpoken[recentSpoken.size - 1]
        val hasDistinctiveWord = !FuzzyMatcher.isStopWord(prevSpoken) || !FuzzyMatcher.isStopWord(currSpoken)

        for (i in windowStart until windowEnd) {
            val w1 = words[i]
            val w2 = words[i + 1]
            if (FuzzyMatcher.wordsMatch(prevSpoken, w1.normalized) &&
                FuzzyMatcher.wordsMatch(currSpoken, w2.normalized)
            ) {
                if (hasDistinctiveWord) {
                    return i + 1
                }
                // If both matched words are stopwords (e.g., "in the"), require a 3-word match
                if (recentSpoken.size >= 3 && i > windowStart) {
                    val prevPrevSpoken = recentSpoken[recentSpoken.size - 3]
                    if (FuzzyMatcher.wordsMatch(prevPrevSpoken, words[i - 1].normalized)) {
                        return i + 1
                    }
                }
            }
        }
        return null
    }

    private fun pushRecent(word: String) {
        if (recentSpoken.size >= RECENT_BUFFER_SIZE) {
            recentSpoken.removeFirst()
        }
        recentSpoken.addLast(word)
    }
}
