package com.example.chessclock.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.viewModels
import com.example.chessclock.databinding.ActivityMainBinding
import com.example.chessclock.ui.base.BaseActivity
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.ui.settings.ThemeApplier
import com.example.chessclock.ui.viewmodels.SessionViewModel
import com.example.chessclock.utils.LocaleHelper

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding

    val sessionViewModel: SessionViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val store = SettingsStore(newBase)
        val languageCode = store.getLanguage()
        super.attachBaseContext(LocaleHelper.setLocale(newBase, languageCode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val store = SettingsStore(this)
        ThemeApplier.applyBaseTheme(this, store.getThemeIndex())
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
    }
}

