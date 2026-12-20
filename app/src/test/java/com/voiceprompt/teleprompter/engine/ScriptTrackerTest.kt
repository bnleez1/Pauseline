package com.voiceprompt.teleprompter.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptTrackerTest {

    private val sampleScript = """
        Welcome to VoicePrompt today.
        [PAUSE]
        As you read these words aloud, the prompt follows your natural speaking pace.
        When you stop talking, the scroll pauses immediately.
        When you return to the script, tracking resumes automatically.
    """.trimIndent()

    @Test
    fun `tracks normal speech word by word and pauses on silence`() {
        val tokenized = ScriptTokenizer.tokenize(sampleScript)
        val tracker = ScriptTracker(tokenized)
        tracker.startListening(nowMs = 1000L)

        var snap = tracker.onRecognizedWords(listOf("welcome", "to", "voiceprompt", "today"), 1500L)
        assertEquals(TrackerState.TRACKING, snap.state)
        assertEquals("today", tokenized.words[snap.currentWordIndex].normalized)

        // Speaker pauses for 1.5 seconds -> must immediately pause
        snap = tracker.onSilenceTick(3000L)
        assertEquals(TrackerState.PAUSED_SILENCE, snap.state)
        assertEquals("today", tokenized.words[snap.currentWordIndex].normalized)

        // Speaker resumes after pause
        snap = tracker.onRecognizedWords(listOf("as", "you", "read"), 3500L)
        assertEquals(TrackerState.TRACKING, snap.state)
        assertEquals("read", tokenized.words[snap.currentWordIndex].normalized)
    }

    @Test
    fun `holds position when going off script even with common stopwords and recovers cleanly`() {
        val tokenized = ScriptTokenizer.tokenize(sampleScript)
        val tracker = ScriptTracker(tokenized)
        tracker.startListening(nowMs = 1000L)

        var snap = tracker.onRecognizedWords(listOf("welcome", "to", "voiceprompt", "today"), 1500L)
        val anchorIndex = snap.currentWordIndex

        // Go completely off-script with realistic ad-lib containing stopwords ("the", "you", "to", "is")
        snap = tracker.onRecognizedWords(
            listOf("oh", "by", "the", "way", "thanks", "for", "coming", "out", "tonight", "everyone"),
            2500L
        )
        assertEquals(TrackerState.PAUSED_OFF_SCRIPT, snap.state)
        assertEquals("Cursor must not drift while off-script", anchorIndex, snap.currentWordIndex)

        // Continue ad-libbing with more stray stopwords
        snap = tracker.onRecognizedWords(listOf("and", "the", "weather", "is", "great", "here"), 3500L)
        assertEquals(TrackerState.PAUSED_OFF_SCRIPT, snap.state)
        assertEquals(anchorIndex, snap.currentWordIndex)

        // Return to the script (even skipping a sentence to "When you stop talking")
        snap = tracker.onRecognizedWords(listOf("when", "you", "stop", "talking"), 4500L)
        assertEquals(TrackerState.TRACKING, snap.state)
        assertEquals("talking", tokenized.words[snap.currentWordIndex].normalized)
    }

    @Test
    fun `tolerates minor ASR transcription errors and skipped filler words`() {
        val tokenized = ScriptTokenizer.tokenize(sampleScript)
        val tracker = ScriptTracker(tokenized)
        tracker.startListening(nowMs = 1000L)

        // ASR drops "to" and slightly misspells "voiceprompt" as "voicepromp"
        val snap = tracker.onRecognizedWords(listOf("welcome", "voicepromp", "today"), 1600L)
        assertEquals(TrackerState.TRACKING, snap.state)
        assertEquals("today", tokenized.words[snap.currentWordIndex].normalized)
    }

    @Test
    fun `manual jump re-syncs tracker to selected word`() {
        val tokenized = ScriptTokenizer.tokenize(sampleScript)
        val tracker = ScriptTracker(tokenized)
        tracker.startListening(nowMs = 1000L)

        val targetIndex = tokenized.words.indexOfFirst { it.normalized == "when" }
        assertTrue(targetIndex > 5)

        var snap = tracker.jumpToWord(targetIndex, keepListening = true)
        assertEquals(TrackerState.LISTENING, snap.state)
        assertEquals(targetIndex - 1, snap.currentWordIndex)

        snap = tracker.onRecognizedWords(listOf("when", "you", "stop"), 2000L)
        assertEquals(TrackerState.TRACKING, snap.state)
        assertEquals("stop", tokenized.words[snap.currentWordIndex].normalized)
    }
}
