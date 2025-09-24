package com.example.chessclock.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclock.data.TimePresetStore
import com.example.chessclock.data.prefs.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppSettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = AppPrefs(app)
    private val store = TimePresetStore(app)

    private val _themeColor = MutableStateFlow(prefs.themeColor)
    val themeColor: StateFlow<String> = _themeColor.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.soundEnabled)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _fullscreen = MutableStateFlow(prefs.fullscreen)
    val fullscreen: StateFlow<Boolean> = _fullscreen.asStateFlow()

    fun setThemeColor(color: String) {
        prefs.themeColor = color
        _themeColor.value = color
    }

    fun toggleSound() {
        val newVal = !prefs.soundEnabled
        prefs.soundEnabled = newVal
        _soundEnabled.value = newVal
    }

    fun toggleFullscreen() {
        val newVal = !prefs.fullscreen
        prefs.fullscreen = newVal
        _fullscreen.value = newVal
    }

    fun restoreDefaultTimeControls(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            store.ensureDefaults(reset = true)
            onDone?.invoke()
        }
    }
}

