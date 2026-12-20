package com.voiceprompt.teleprompter.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [ScriptEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scriptDao(): ScriptDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "voiceprompt.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { db ->
                        INSTANCE = db
                        CoroutineScope(Dispatchers.IO).launch {
                            if (db.scriptDao().count() == 0) {
                                db.scriptDao().insert(
                                    ScriptEntity(
                                        title = "Welcome to VoicePrompt (Test Script)",
                                        content = SAMPLE_SCRIPT
                                    )
                                )
                            }
                        }
                    }
            }
        }

        private val SAMPLE_SCRIPT = """
Welcome to VoicePrompt, your offline voice-tracking teleprompter.

[PAUSE]

As you read these words aloud, the prompt smoothly follows your natural speaking pace. There is no fixed timer forcing you to rush or slow down.

Try pausing right now for three full seconds.

[PAUSE]

Notice how the text stopped immediately and waited patiently for you to continue.

Now try going completely off script. Say anything you want about your day, the weather, or your next presentation. While you improvise, VoicePrompt detects that you are off script and holds your place without drifting ahead.

When you are ready to come back, simply read the next sentence right here and watch the prompter lock back onto your voice automatically.

You can also tap any word on screen to jump straight to that line, flip the display horizontally for a physical glass teleprompter rig, or switch to timed auto-scroll whenever you prefer.

[SMILE]

Tap the New Script button or import a document from your device or Google Drive to start recording your own material.
        """.trimIndent()
    }
}
