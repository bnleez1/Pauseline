package com.voiceprompt.teleprompter.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scripts")
data class ScriptEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastWordIndex: Int = 0
) {
    val wordCount: Int
        get() = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    fun estimatedMinutes(wpm: Int = 140): Int {
        if (wordCount == 0) return 0
        return ((wordCount + wpm - 1) / wpm).coerceAtLeast(1)
    }
}
