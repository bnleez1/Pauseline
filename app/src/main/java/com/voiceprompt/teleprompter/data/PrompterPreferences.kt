package com.voiceprompt.teleprompter.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prompter_prefs")

enum class PrompterTheme(
    val label: String,
    val backgroundArgb: Long,
    val textArgb: Long,
    val spokenTextArgb: Long,
    val highlightArgb: Long,
    val cueArgb: Long
) {
    DARK_WHITE(
        label = "Classic Dark",
        backgroundArgb = 0xFF000000,
        textArgb = 0xFFF8FAFC,
        spokenTextArgb = 0xFF475569,
        highlightArgb = 0xFF38BDF8,
        cueArgb = 0xFFF59E0B
    ),
    DARK_AMBER(
        label = "Warm Amber",
        backgroundArgb = 0xFF09090B,
        textArgb = 0xFFFDE68A,
        spokenTextArgb = 0xFF78572A,
        highlightArgb = 0xFFFB923C,
        cueArgb = 0xFF38BDF8
    ),
    DARK_YELLOW(
        label = "High Contrast",
        backgroundArgb = 0xFF000000,
        textArgb = 0xFFFEF08A,
        spokenTextArgb = 0xFF52525B,
        highlightArgb = 0xFF4ADE80,
        cueArgb = 0xFFF472B6
    ),
    LIGHT_BLACK(
        label = "Daylight",
        backgroundArgb = 0xFFF8FAFC,
        textArgb = 0xFF0F172A,
        spokenTextArgb = 0xFF94A3B8,
        highlightArgb = 0xFF0284C7,
        cueArgb = 0xFFD97706
    )
}

data class PrompterSettings(
    val fontSizeSp: Float = 42f,
    val lineHeightMultiplier: Float = 1.38f,
    val horizontalMarginFraction: Float = 0.07f,
    val theme: PrompterTheme = PrompterTheme.DARK_WHITE,
    val mirrorHorizontal: Boolean = false,
    val mirrorVertical: Boolean = false,
    val showReadingGuide: Boolean = true,
    val guidePositionFraction: Float = 0.28f,
    val autoScrollWpm: Int = 140,
    val highlightSpokenWords: Boolean = true
)

class PrompterPreferences(private val context: Context) {

    private object Keys {
        val FONT_SIZE = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT = floatPreferencesKey("line_height_mult")
        val MARGIN = floatPreferencesKey("horizontal_margin_frac")
        val THEME = stringPreferencesKey("theme")
        val MIRROR_H = booleanPreferencesKey("mirror_h")
        val MIRROR_V = booleanPreferencesKey("mirror_v")
        val SHOW_GUIDE = booleanPreferencesKey("show_guide")
        val GUIDE_POS = floatPreferencesKey("guide_pos_frac")
        val AUTO_WPM = intPreferencesKey("auto_scroll_wpm")
        val HIGHLIGHT_SPOKEN = booleanPreferencesKey("highlight_spoken")
    }

    val settingsFlow: Flow<PrompterSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME] ?: PrompterTheme.DARK_WHITE.name
        val theme = runCatching { PrompterTheme.valueOf(themeName) }.getOrDefault(PrompterTheme.DARK_WHITE)
        PrompterSettings(
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: 42f,
            lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.38f,
            horizontalMarginFraction = prefs[Keys.MARGIN] ?: 0.07f,
            theme = theme,
            mirrorHorizontal = prefs[Keys.MIRROR_H] ?: false,
            mirrorVertical = prefs[Keys.MIRROR_V] ?: false,
            showReadingGuide = prefs[Keys.SHOW_GUIDE] ?: true,
            guidePositionFraction = prefs[Keys.GUIDE_POS] ?: 0.28f,
            autoScrollWpm = prefs[Keys.AUTO_WPM] ?: 140,
            highlightSpokenWords = prefs[Keys.HIGHLIGHT_SPOKEN] ?: true
        )
    }

    suspend fun update(transform: (PrompterSettings) -> PrompterSettings) {
        context.dataStore.edit { prefs ->
            val current = PrompterSettings(
                fontSizeSp = prefs[Keys.FONT_SIZE] ?: 42f,
                lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.38f,
                horizontalMarginFraction = prefs[Keys.MARGIN] ?: 0.07f,
                theme = runCatching {
                    PrompterTheme.valueOf(prefs[Keys.THEME] ?: PrompterTheme.DARK_WHITE.name)
                }.getOrDefault(PrompterTheme.DARK_WHITE),
                mirrorHorizontal = prefs[Keys.MIRROR_H] ?: false,
                mirrorVertical = prefs[Keys.MIRROR_V] ?: false,
                showReadingGuide = prefs[Keys.SHOW_GUIDE] ?: true,
                guidePositionFraction = prefs[Keys.GUIDE_POS] ?: 0.28f,
                autoScrollWpm = prefs[Keys.AUTO_WPM] ?: 140,
                highlightSpokenWords = prefs[Keys.HIGHLIGHT_SPOKEN] ?: true
            )
            val updated = transform(current)
            prefs[Keys.FONT_SIZE] = updated.fontSizeSp.coerceIn(22f, 96f)
            prefs[Keys.LINE_HEIGHT] = updated.lineHeightMultiplier.coerceIn(1.1f, 2.0f)
            prefs[Keys.MARGIN] = updated.horizontalMarginFraction.coerceIn(0f, 0.30f)
            prefs[Keys.THEME] = updated.theme.name
            prefs[Keys.MIRROR_H] = updated.mirrorHorizontal
            prefs[Keys.MIRROR_V] = updated.mirrorVertical
            prefs[Keys.SHOW_GUIDE] = updated.showReadingGuide
            prefs[Keys.GUIDE_POS] = updated.guidePositionFraction.coerceIn(0.15f, 0.55f)
            prefs[Keys.AUTO_WPM] = updated.autoScrollWpm.coerceIn(60, 260)
            prefs[Keys.HIGHLIGHT_SPOKEN] = updated.highlightSpokenWords
        }
    }
}
