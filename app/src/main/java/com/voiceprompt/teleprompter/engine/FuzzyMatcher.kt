package com.voiceprompt.teleprompter.engine

import kotlin.math.abs
import kotlin.math.min

object FuzzyMatcher {

    val STOP_WORDS: Set<String> = setOf(
        "a", "an", "the", "and", "or", "but", "to", "of", "in", "on", "at", "for",
        "with", "by", "from", "is", "are", "was", "were", "be", "been", "being",
        "it", "its", "this", "that", "these", "those", "i", "im", "you", "youre",
        "we", "were", "they", "he", "she", "so", "if", "as", "do", "does", "did",
        "have", "has", "had", "not", "no", "yes", "um", "uh", "like", "just",
        "well", "now", "here", "there", "my", "your", "our", "their", "his", "her",
        "all", "can", "will", "would", "could", "should", "about", "into", "out",
        "up", "down", "then", "than", "very", "too", "also", "oh", "okay", "ok"
    )

    private val SMALL_NUMBERS = arrayOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen"
    )

    private val TENS = arrayOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    )

    fun normalize(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch.isLetterOrDigit() -> sb.append(ch.lowercaseChar())
                // Drop apostrophes/smart quotes so "don't" -> "dont", "it's" -> "its"
                ch == '\'' || ch == '\u2019' -> Unit
            }
        }
        return sb.toString()
    }

    fun isStopWord(normalized: String): Boolean = normalized in STOP_WORDS

    /**
     * Converts simple integers (0..99) into spoken English word(s) so script numbers like "3" or "25"
     * match Vosk's spoken output ("three", "twenty", "five").
     */
    fun numberToSpokenWords(normalized: String): List<String>? {
        val n = normalized.toIntOrNull() ?: return null
        if (n < 0 || n > 99) return null
        return when {
            n < 20 -> listOf(SMALL_NUMBERS[n])
            n % 10 == 0 -> listOf(TENS[n / 10])
            else -> listOf(TENS[n / 10], SMALL_NUMBERS[n % 10])
        }
    }

    /**
     * Returns true if a spoken ASR token matches a script token with appropriate fuzzy tolerance.
     */
    fun wordsMatch(spokenNormalized: String, scriptNormalized: String): Boolean {
        if (spokenNormalized.isEmpty() || scriptNormalized.isEmpty()) return false
        if (spokenNormalized == scriptNormalized) return true

        val maxLen = maxOf(spokenNormalized.length, scriptNormalized.length)
        val minLen = min(spokenNormalized.length, scriptNormalized.length)

        // Short words (< 4 chars) require exact match to prevent "in"/"on" or "is"/"it" false positives
        if (maxLen < 4) return false

        // Quick length-difference short-circuit
        val maxAllowedDist = if (maxLen >= 7) 2 else 1
        if (abs(spokenNormalized.length - scriptNormalized.length) > maxAllowedDist) return false

        // Handle minor ASR suffix clipping on longer words (e.g., "track" vs "tracks", "pause" vs "paused")
        if (minLen >= 5 && (spokenNormalized.startsWith(scriptNormalized) || scriptNormalized.startsWith(spokenNormalized))) {
            return true
        }

        return levenshtein(spokenNormalized, scriptNormalized) <= maxAllowedDist
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
