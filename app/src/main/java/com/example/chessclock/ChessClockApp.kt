package com.example.chessclock

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.util.Log
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.utils.LocaleHelper
import java.util.Locale

class ChessClockApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Log.d("ChessClockApp", "onCreate() called")

        // Force English as default language on first launch
        val store = SettingsStore(this)

        // Check if this is the first time launching the app
        if (!isLanguageInitialized()) {
            Log.d("ChessClockApp", "First launch detected - setting English as default")
            // First launch - force English
            store.setLanguage("en")
            markLanguageInitialized()
        }

        // Apply the saved language immediately
        val currentLang = store.getLanguage()
        Log.d("ChessClockApp", "Applying language: $currentLang")
        applyLanguage(currentLang)
    }

    override fun attachBaseContext(base: Context) {
        Log.d("ChessClockApp", "attachBaseContext() called")
        val store = SettingsStore(base)
        val languageCode = store.getLanguage()
        Log.d("ChessClockApp", "attachBaseContext - languageCode: $languageCode")
        val context = updateBaseContextLocale(base, languageCode)
        super.attachBaseContext(context)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Log.d("ChessClockApp", "onConfigurationChanged() called")
        // Prevent Android from changing language automatically
        val store = SettingsStore(this)
        val savedLang = store.getLanguage()
        Log.d("ChessClockApp", "onConfigurationChanged - forcing language: $savedLang")
        applyLanguage(savedLang)
    }

    private fun updateBaseContextLocale(context: Context, languageCode: String): Context {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)
        Log.d("ChessClockApp", "updateBaseContextLocale - locale set to: ${locale.language}")

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)

        return context.createConfigurationContext(config)
    }

    private fun applyLanguage(languageCode: String) {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)
        Log.d("ChessClockApp", "applyLanguage - Locale.setDefault: ${locale.language}")

        val config = Configuration(resources.configuration)
        config.setLocale(locale)

        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
        Log.d("ChessClockApp", "applyLanguage - Configuration updated")
    }

    private fun isLanguageInitialized(): Boolean {
        val prefs = getSharedPreferences("app_settings", MODE_PRIVATE)
        val initialized = prefs.getBoolean("language_initialized", false)
        Log.d("ChessClockApp", "isLanguageInitialized: $initialized")
        return initialized
    }

    private fun markLanguageInitialized() {
        val prefs = getSharedPreferences("app_settings", MODE_PRIVATE)
        prefs.edit().putBoolean("language_initialized", true).apply()
        Log.d("ChessClockApp", "Language marked as initialized")
    }
}
