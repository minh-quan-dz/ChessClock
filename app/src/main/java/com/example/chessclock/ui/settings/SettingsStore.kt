package com.example.chessclock.ui.settings

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeIndex(): Int = prefs.getInt(KEY_THEME_INDEX, 2) // default Orange (index 2)
    fun setThemeIndex(index: Int) { prefs.edit().putInt(KEY_THEME_INDEX, index).apply() }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)
    fun setSoundEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_SOUND, enabled).apply() }

    fun isFullscreenEnabled(): Boolean = prefs.getBoolean(KEY_FULLSCREEN, true)
    fun setFullscreenEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_FULLSCREEN, enabled).apply() }

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_THEME_INDEX = "theme_index"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_FULLSCREEN = "fullscreen_enabled"
    }
}

