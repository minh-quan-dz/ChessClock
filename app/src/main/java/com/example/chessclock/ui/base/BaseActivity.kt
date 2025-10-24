package com.example.chessclock.ui.base

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.utils.LocaleHelper
import java.util.Locale

open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val store = SettingsStore(newBase)
        val languageCode = store.getLanguage()
        val context = updateBaseContextLocale(newBase, languageCode)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensure locale is applied and prevent system from overriding
        val store = SettingsStore(this)
        val languageCode = store.getLanguage()
        applyLocale(languageCode)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Prevent Android from auto-switching language based on system locale
        val store = SettingsStore(this)
        val savedLang = store.getLanguage()
        applyLocale(savedLang)
    }

    private fun updateBaseContextLocale(context: Context, languageCode: String): Context {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)

        return context.createConfigurationContext(config)
    }

    private fun applyLocale(languageCode: String) {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(resources.configuration)
        config.setLocale(locale)

        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
