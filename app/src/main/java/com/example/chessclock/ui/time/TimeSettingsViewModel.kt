package com.example.chessclock.ui.time

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclock.data.TimePresetStore
import com.example.chessclock.data.model.TimePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimeSettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val store = TimePresetStore(app)

    private val _presets = MutableStateFlow<List<TimePreset>>(emptyList())
    val presets: StateFlow<List<TimePreset>> = _presets.asStateFlow()

    // Keep selection optionally for future extensions; not strictly required
    private val _selectedId = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selectedId.asStateFlow()

    // Always edit mode
    val editMode: StateFlow<Boolean> = MutableStateFlow(true)

    private val _checked = MutableStateFlow<Set<String>>(emptySet())
    val checked: StateFlow<Set<String>> = _checked.asStateFlow()

    private val _selectedIndex = MutableStateFlow(-1)
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    fun load() {
        viewModelScope.launch {
            store.ensureDefaults(reset = false)
            _presets.value = store.getPresets()
        }
    }

    fun toggleChecked(id: String) {
        val set = _checked.value.toMutableSet()
        if (!set.add(id)) set.remove(id)
        _checked.value = set
    }

    fun deleteChecked() {
        val ids = _checked.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            store.delete(ids)
            _checked.value = emptySet()
            reload()
        }
    }

    fun move(from: Int, to: Int) {
        viewModelScope.launch {
            store.move(from, to)
            reload()
        }
    }

    private fun reload() {
        _presets.value = store.getPresets()
    }

    fun selectIndex(index: Int) {
        _selectedIndex.value = index
    }
}
