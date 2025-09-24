package com.example.chessclock.data.prefs

import android.content.Context
import android.content.SharedPreferences

class AppPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeColor: String
        get() = prefs.getString(KEY_THEME_COLOR, DEFAULT_THEME_COLOR) ?: DEFAULT_THEME_COLOR
        set(value) {
            prefs.edit().putString(KEY_THEME_COLOR, value).apply()
        }

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()
        }

    var fullscreen: Boolean
        get() = prefs.getBoolean(KEY_FULLSCREEN, DEFAULT_FULLSCREEN)
        set(value) {
            prefs.edit().putBoolean(KEY_FULLSCREEN, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "chess_prefs"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_FULLSCREEN = "fullscreen"

        private const val DEFAULT_THEME_COLOR = "green"
        private const val DEFAULT_SOUND_ENABLED = true
        private const val DEFAULT_FULLSCREEN = false
    }
}

