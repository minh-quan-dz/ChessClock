package com.example.chessclock.ui.viewmodels

import androidx.lifecycle.ViewModel
import com.example.chessclock.data.model.TimePreset
import kotlinx.coroutines.flow.MutableStateFlow

class SessionViewModel : ViewModel() {
    val currentPreset: MutableStateFlow<TimePreset?> = MutableStateFlow(null)

    fun setPreset(p: TimePreset?) {
        currentPreset.value = p
    }
}