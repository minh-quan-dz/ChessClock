package com.example.chessclock.ui.settings

import android.content.Context
import android.content.SharedPreferences
import com.example.chessclock.ui.game.anime.CharacterSet

enum class ClockStyle {
    DEFAULT, ANIME
}

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeIndex(): Int = prefs.getInt(KEY_THEME_INDEX, 2) // default Orange (index 2)
    fun setThemeIndex(index: Int) { prefs.edit().putInt(KEY_THEME_INDEX, index).apply() }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)
    fun setSoundEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_SOUND, enabled).apply() }

    fun isFullscreenEnabled(): Boolean = prefs.getBoolean(KEY_FULLSCREEN, true)
    fun setFullscreenEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_FULLSCREEN, enabled).apply() }

    fun getClockStyle(): ClockStyle? {
        val saved = prefs.getString(KEY_CLOCK_STYLE, null) ?: return null
        return try {
            ClockStyle.valueOf(saved)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    fun setClockStyle(style: ClockStyle) {
        prefs.edit().putString(KEY_CLOCK_STYLE, style.name).apply()
    }

    fun getCharacterSet(): CharacterSet {
        val top = prefs.getString(KEY_CHARACTER_TOP, "default_knight") ?: "default_knight"
        val bottom = prefs.getString(KEY_CHARACTER_BOTTOM, "default_knight") ?: "default_knight"
        return CharacterSet(top, bottom)
    }

    fun setCharacterSet(cs: CharacterSet) {
        prefs.edit()
            .putString(KEY_CHARACTER_TOP, cs.top)
            .putString(KEY_CHARACTER_BOTTOM, cs.bottom)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_THEME_INDEX = "theme_index"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_FULLSCREEN = "fullscreen_enabled"
        private const val KEY_CLOCK_STYLE = "clock_style"
        private const val KEY_CHARACTER_TOP = "character_top"
        private const val KEY_CHARACTER_BOTTOM = "character_bottom"
    }
}
