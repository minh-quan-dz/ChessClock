package com.example.chessclock.ui.time.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclock.data.TimePresetStore
import com.example.chessclock.data.model.TimePreset
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CustomTimeEditorViewModel(app: Application) : AndroidViewModel(app) {

    private val store = TimePresetStore(app)

    private val _id = MutableStateFlow<String?>(null)
    val id: StateFlow<String?> = _id.asStateFlow()

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _minutes = MutableStateFlow(5)
    val minutes: StateFlow<Int> = _minutes.asStateFlow()

    private val _increment = MutableStateFlow(0)
    val increment: StateFlow<Int> = _increment.asStateFlow()

    // One-shot event for successful save
    val saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun load(id: String?) {
        viewModelScope.launch {
            _id.value = id
            if (id.isNullOrBlank()) return@launch
            val preset = store.getPresets().firstOrNull { it.id == id }
            if (preset != null) {
                _name.value = preset.name
                _minutes.value = preset.minutes
                _increment.value = preset.incrementSeconds
            }
        }
    }

    fun setName(value: String) { _name.value = value }
    fun setMinutes(value: Int) { _minutes.value = value }
    fun setIncrement(value: Int) { _increment.value = value }

    fun save() {
        viewModelScope.launch {
            val m = _minutes.value
            val i = _increment.value
            val n = _name.value.trim().ifEmpty { buildDefaultLabel(m, i) }
            if (m <= 0) return@launch // invalid; ignore
            val preset = TimePreset(
                id = _id.value ?: java.util.UUID.randomUUID().toString(),
                name = n,
                minutes = m,
                incrementSeconds = i.coerceAtLeast(0)
            )
            store.upsert(preset)
            saved.tryEmit(Unit)
        }
    }

    private fun buildDefaultLabel(m: Int, inc: Int): String = if (inc > 0) "$m|$inc" else "$m|0"
}
