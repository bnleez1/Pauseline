package com.voiceprompt.teleprompter.engine

data class ScriptWord(
    val index: Int,
    val raw: String,
    val normalized: String,
    val charStart: Int,
    val charEnd: Int,
    val isStopWord: Boolean
)

data class CueSpan(
    val charStart: Int,
    val charEnd: Int
)

data class TokenizedScript(
    val rawText: String,
    val words: List<ScriptWord>,
    val cues: List<CueSpan>
) {
    /**
     * Maps a character offset (e.g., from tapping on Compose Text) to the nearest ScriptWord index.
     */
    fun findWordIndexAtCharOffset(charOffset: Int): Int {
        if (words.isEmpty()) return 0
        // Direct hit
        val direct = words.indexOfFirst { charOffset in it.charStart..it.charEnd }
        if (direct >= 0) return direct
        // Nearest word after or before offset
        val next = words.indexOfFirst { it.charStart >= charOffset }
        return if (next >= 0) next else words.lastIndex
    }
}

object ScriptTokenizer {

    private val CUE_REGEX = Regex("\\[[^\\]\\n]{1,40}\\]")
    private val WORD_REGEX = Regex("[\\p{L}\\p{N}]+(?:['\u2019][\\p{L}\\p{N}]+)*")

    fun tokenize(text: String): TokenizedScript {
        val cues = CUE_REGEX.findAll(text)
            .map { CueSpan(it.range.first, it.range.last + 1) }
            .toList()

        val words = mutableListOf<ScriptWord>()
        var wordIdx = 0

        for (match in WORD_REGEX.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1

            // Skip words inside [STAGE CUES] so the speaker doesn't have to say "[PAUSE]" aloud
            if (cues.any { start >= it.charStart && end <= it.charEnd }) {
                continue
            }

            val raw = match.value
            val norm = FuzzyMatcher.normalize(raw)
            if (norm.isEmpty()) continue

            val spokenNumbers = FuzzyMatcher.numberToSpokenWords(norm)
            if (spokenNumbers != null) {
                for (numWord in spokenNumbers) {
                    words.add(
                        ScriptWord(
                            index = wordIdx++,
                            raw = raw,
                            normalized = numWord,
                            charStart = start,
                            charEnd = end,
                            isStopWord = FuzzyMatcher.isStopWord(numWord)
                        )
                    )
                }
            } else {
                words.add(
                    ScriptWord(
                        index = wordIdx++,
                        raw = raw,
                        normalized = norm,
                        charStart = start,
                        charEnd = end,
                        isStopWord = FuzzyMatcher.isStopWord(norm)
                    )
                )
            }
        }

        return TokenizedScript(
            rawText = text,
            words = words,
            cues = cues
        )
    }
}
