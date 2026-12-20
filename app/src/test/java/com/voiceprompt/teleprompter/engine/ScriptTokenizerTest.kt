package com.voiceprompt.teleprompter.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptTokenizerTest {

    @Test
    fun `skips bracketed stage cues while preserving character offsets`() {
        val raw = "Hello world.\n[PAUSE]\nWelcome back!"
        val tokenized = ScriptTokenizer.tokenize(raw)

        assertEquals(listOf("hello", "world", "welcome", "back"), tokenized.words.map { it.normalized })
        assertEquals(1, tokenized.cues.size)
        val cue = tokenized.cues.first()
        assertEquals("[PAUSE]", raw.substring(cue.charStart, cue.charEnd))

        val welcomeWord = tokenized.words[2]
        assertEquals("Welcome", raw.substring(welcomeWord.charStart, welcomeWord.charEnd))
    }

    @Test
    fun `handles contractions hyphenated words and numbers`() {
        val raw = "Don't rush voice-tracking for 3 seconds."
        val tokenized = ScriptTokenizer.tokenize(raw)

        assertEquals(
            listOf("dont", "rush", "voice", "tracking", "for", "three", "seconds"),
            tokenized.words.map { it.normalized }
        )
    }

    @Test
    fun `maps character offsets back to word indices`() {
        val raw = "Alpha beta gamma"
        val tokenized = ScriptTokenizer.tokenize(raw)

        assertEquals(0, tokenized.findWordIndexAtCharOffset(2)) // inside Alpha
        assertEquals(1, tokenized.findWordIndexAtCharOffset(7)) // inside beta
        assertEquals(2, tokenized.findWordIndexAtCharOffset(12)) // inside gamma
        assertTrue(tokenized.words.size == 3)
    }
}
