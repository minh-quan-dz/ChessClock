package com.example.chessclock.ui.time

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import android.util.Log

class TimeControlsViewModel(app: Application) : AndroidViewModel(app) {

    private val store: TimePresetStore

    init {
        Log.d("TimeControlsViewModel", "Initializing ViewModel...")
        try {
            store = TimePresetStore(app)
            Log.d("TimeControlsViewModel", "TimePresetStore initialized successfully")
        } catch (e: Exception) {
            Log.e("TimeControlsViewModel", "FATAL: Failed to initialize TimePresetStore", e)
            throw e
        }
    }

    private val _presets = MutableStateFlow<List<TimePreset>>(emptyList())
    val presets: StateFlow<List<TimePreset>> = _presets

    private val _selectedIndex = MutableStateFlow(-1)
    val selectedIndex: StateFlow<Int> = _selectedIndex

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode

    private val _checked = MutableStateFlow<Set<Int>>(emptySet())
    val checked: StateFlow<Set<Int>> = _checked

    fun reload() {
        viewModelScope.launch {
            try {
                Log.d("TimeControlsViewModel", "Starting to load presets...")
                _presets.value = store.loadPresets()
                Log.d("TimeControlsViewModel", "Loaded ${_presets.value.size} presets successfully")
            } catch (e: Exception) {
                Log.e("TimeControlsViewModel", "Error loading presets", e)
                _presets.value = emptyList()
            }
        }
    }

    fun select(index: Int) { _selectedIndex.value = index }

    private fun autoName(totalMinutes: Int, incrementSeconds: Int): String {
        val hours = totalMinutes / 60
        val remMin = totalMinutes % 60
        return if (hours > 0) {
            if (remMin > 0) "${hours}h | ${remMin}m" else "${hours}h"
        } else {
            if (incrementSeconds > 0) "${totalMinutes}m | ${incrementSeconds}s" else "${totalMinutes}m"
        }
    }

    // Added advanced param (default false for backward calls)
    fun upsertAndSelect(
        minutes: Int,
        incrementSeconds: Int,
        name: String? = null,
        advanced: Boolean = false,
        sameAsPlayerOne: Boolean = true,
        sharedStages: List<TimeStage>? = null,
        stagesA: List<TimeStage>? = null,
        stagesB: List<TimeStage>? = null
    ) {
        val label = name?.takeIf { it.isNotBlank() } ?: autoName(minutes, incrementSeconds)
        Log.d("PRESET", "upsert: name=$label adv=$advanced sameAs=$sameAsPlayerOne shared=${sharedStages?.size} A=${stagesA?.size} B=${stagesB?.size}")
        val newPreset = TimePreset(
            name = label,
            minutes = minutes,
            incrementSeconds = incrementSeconds,
            advanced = advanced,
            sameAsPlayerOne = sameAsPlayerOne,
            sharedStages = if (!advanced) sharedStages else null,
            stagesA = if (advanced) stagesA else null,
            stagesB = if (advanced && !sameAsPlayerOne) stagesB else if (advanced && sameAsPlayerOne) null else null
        )
        _presets.value = store.upsertPreset(newPreset)
        _selectedIndex.value = 0
    }

    fun current(): TimePreset? = _selectedIndex.value.let { idx ->
        if (idx in _presets.value.indices) _presets.value[idx] else null
    }

    fun setChecked(index: Int, checked: Boolean) {
        val set = _checked.value.toMutableSet()
        if (checked) set.add(index) else set.remove(index)
        _checked.value = set
    }

    fun toggleChecked(id: Int) { // kept for convenience in other places
        val set = _checked.value.toMutableSet()
        if (!set.add(id)) set.remove(id)
        _checked.value = set
    }

    fun toggleEditMode() { _editMode.value = !_editMode.value }

    fun move(from: Int, to: Int) {
        val list = _presets.value.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        _presets.value = list
    }

    fun deleteChecked() {
        val indices = _checked.value
        if (indices.isEmpty()) return
        store.deleteIndices(indices)
        _checked.value = emptySet()
        reload()
        // Fix selected index if out of range
        val list = _presets.value
        if (_selectedIndex.value >= list.size) {
            _selectedIndex.value = if (list.isNotEmpty()) 0 else -1
        }
    }

    fun load() = reload()

    // Added advanced param with default to preserve existing callers.
    fun updatePreset(
        index: Int,
        minutes: Int,
        incrementSeconds: Int,
        name: String,
        advanced: Boolean = false,
        sameAsPlayerOne: Boolean = true,
        sharedStages: List<TimeStage>? = null,
        stagesA: List<TimeStage>? = null,
        stagesB: List<TimeStage>? = null
    ) {
        Log.d("PRESET", "updatePreset: index=$index name=$name adv=$advanced sameAs=$sameAsPlayerOne shared=${sharedStages?.size} A=${stagesA?.size} B=${stagesB?.size}")
        val list = _presets.value.toMutableList()
        if (index !in list.indices) {
            Log.w("PRESET", "updatePreset: invalid index=$index, fallback to upsert")
            upsertAndSelect(
                minutes = minutes,
                incrementSeconds = incrementSeconds,
                name = name,
                advanced = advanced,
                sameAsPlayerOne = sameAsPlayerOne,
                sharedStages = sharedStages,
                stagesA = stagesA,
                stagesB = stagesB
            )
            return
        }
        val old = list[index]
        val updated = old.copy(
            name = name,
            minutes = minutes,
            incrementSeconds = incrementSeconds,
            advanced = advanced,
            sameAsPlayerOne = sameAsPlayerOne,
            sharedStages = if (!advanced) sharedStages else null,
            stagesA = if (advanced) stagesA else null,
            stagesB = if (advanced && !sameAsPlayerOne) stagesB else if (advanced && sameAsPlayerOne) null else null
        )
        list[index] = updated
        Log.d("PRESET", "updatePreset: updated id=${old.id} at index=$index")
        store.savePresets(list)
        _presets.value = list
        reload()
    }
}
