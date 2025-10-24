package com.example.chessclock.ui.viewmodels

import androidx.lifecycle.ViewModel
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

// Player selection for advanced mode
enum class Player { A, B }

data class CustomTimeState(
    val name: String = "",
    val timeMin: Int = 0,
    val timeSec: Int = 0,
    val incMin: Int = 0,
    val incSec: Int = 0,
    val advanced: Boolean = false,
    val sharedStages: List<TimeStage> = listOf(
        // Default stage 1: 40 moves in 2 hours
        TimeStage(
            moves = 40,
            baseMinutes = 120,
            baseSeconds = 0,
            incrementType = IncrementType.NONE,
            incrementSeconds = 0
        ),
        // Default final stage: Game in 1 hour
        TimeStage(
            moves = null,
            baseMinutes = 60,
            baseSeconds = 0,
            incrementType = IncrementType.NONE,
            incrementSeconds = 0
        )
    ),
    val stagesA: List<TimeStage> = emptyList(),
    val stagesB: List<TimeStage> = emptyList(),
    val currentAdvancedPlayer: Player = Player.A,
    val sameAsPlayerOne: Boolean = true
) {
    val totalTimeSeconds get() = timeMin * 60 + timeSec
    val incrementSeconds get() = incMin * 60 + incSec
    val isValid get() = if (advanced) stagesA.isNotEmpty() else totalTimeSeconds > 0
}

class CustomTimeViewModel : ViewModel() {
    private val _state = MutableStateFlow(CustomTimeState())
    val state: StateFlow<CustomTimeState> = _state

    fun setName(s: String) = _state.update { it.copy(name = s) }
    fun setTime(min: Int, sec: Int) = _state.update { it.copy(timeMin = min, timeSec = sec) }
    fun setInc(min: Int, sec: Int) = _state.update { it.copy(incMin = min, incSec = sec) }
    fun setAdvancedPlayer(p: Player) = _state.update { it.copy(currentAdvancedPlayer = p) }

    /** Toggle advanced; deep-copy shared -> A & B if first enable and both empty. */
    fun setAdvanced(on: Boolean) {
        _state.update { current ->
            if (on && current.stagesA.isEmpty() && current.stagesB.isEmpty()) {
                val shared = current.sharedStages
                val baseStageList = if (shared.isNotEmpty()) shared else {
                    // Create 2 default stages: 40 moves in 2h and game in 1h
                    listOf(
                        TimeStage(
                            moves = 40,
                            baseMinutes = 120,
                            baseSeconds = 0,
                            incrementType = IncrementType.NONE,
                            incrementSeconds = 0
                        ),
                        TimeStage(
                            moves = null,
                            baseMinutes = 60,
                            baseSeconds = 0,
                            incrementType = IncrementType.NONE,
                            incrementSeconds = 0
                        )
                    )
                }
                val copyA = deepCopyStages(baseStageList)
                val copyB = deepCopyStages(baseStageList)
                current.copy(advanced = true, stagesA = copyA, stagesB = copyB)
            } else current.copy(advanced = on)
        }
    }

    /** Add stage in simple mode (shared list). */
    fun addStageShared(stage: TimeStage) = _state.update { st ->
        val newList = insertStageKeepingFinalLast(st.sharedStages, stage)
        st.copy(sharedStages = newList)
    }

    /** Add stage to selected player list in advanced mode. */
    fun addStagePlayer(player: Player, stage: TimeStage) = _state.update { st ->
        when (player) {
            Player.A -> st.copy(stagesA = insertStageKeepingFinalLast(st.stagesA, stage))
            Player.B -> st.copy(stagesB = insertStageKeepingFinalLast(st.stagesB, stage))
        }
    }

    fun updateStageShared(updated: TimeStage) = _state.update { st ->
        val without = st.sharedStages.filterNot { it.id == updated.id }
        val newList = insertStageKeepingFinalLast(without, updated)
        st.copy(sharedStages = newList)
    }

    fun updateStagePlayer(player: Player, updated: TimeStage) = _state.update { st ->
        when (player) {
            Player.A -> {
                val without = st.stagesA.filterNot { it.id == updated.id }
                st.copy(stagesA = insertStageKeepingFinalLast(without, updated))
            }
            Player.B -> {
                val without = st.stagesB.filterNot { it.id == updated.id }
                st.copy(stagesB = insertStageKeepingFinalLast(without, updated))
            }
        }
    }

    fun deleteStageShared(id: String) = _state.update { st ->
        if (st.sharedStages.size <= 1) st else st.copy(sharedStages = st.sharedStages.filterNot { it.id == id })
    }

    fun deleteStagePlayer(player: Player, id: String) = _state.update { st ->
        when (player) {
            Player.A -> if (st.stagesA.size <= 1) st else st.copy(stagesA = st.stagesA.filterNot { it.id == id })
            Player.B -> if (st.stagesB.size <= 1) st else st.copy(stagesB = st.stagesB.filterNot { it.id == id })
        }
    }

    fun clearStages() = _state.update { st ->
        st.copy(stagesA = emptyList(), stagesB = emptyList())
    }

    fun setSameAsPlayerOne(on: Boolean) {
        _state.update { st ->
            if (on) {
                // clone A into B shadow to keep a reference (even if not persisted when true)
                val cloned = deepCopyStages(st.stagesA)
                st.copy(sameAsPlayerOne = true, stagesB = cloned)
            } else {
                // turning off: if B empty, seed from A
                val bList = if (st.stagesB.isEmpty()) deepCopyStages(st.stagesA) else ensureFinalStageLast(st.stagesB.toMutableList())
                st.copy(sameAsPlayerOne = false, stagesB = bList)
            }
        }
    }

    /** Preload full state from an existing preset for editing. */
    fun loadFromPreset(preset: TimePreset) {
        val isAdv = preset.advanced
        if (!isAdv) {
            val shared = preset.sharedStages ?: emptyList()
            val first = shared.firstOrNull()
            val baseMin = first?.baseMinutes ?: 0
            val baseSec = first?.baseSeconds ?: 0
            val incSec = first?.incrementSeconds ?: preset.incrementSeconds
            _state.update {
                it.copy(
                    name = preset.name,
                    timeMin = baseMin,
                    timeSec = baseSec,
                    incMin = incSec / 60,
                    incSec = incSec % 60,
                    advanced = false,
                    sameAsPlayerOne = true,
                    sharedStages = ensureFinalStageLast(shared.toMutableList()),
                    stagesA = emptyList(),
                    stagesB = emptyList(),
                    currentAdvancedPlayer = Player.A
                )
            }
        } else {
            val a = preset.stagesA ?: emptyList()
            val b = if (preset.sameAsPlayerOne) a else (preset.stagesB ?: emptyList())
            val first = a.firstOrNull()
            val baseMin = first?.baseMinutes ?: 0
            val baseSec = first?.baseSeconds ?: 0
            val incSec = first?.incrementSeconds ?: preset.incrementSeconds
            val bList = if (preset.sameAsPlayerOne) deepCopyStages(a) else ensureFinalStageLast(b.toMutableList())
            _state.update {
                it.copy(
                    name = preset.name,
                    timeMin = baseMin,
                    timeSec = baseSec,
                    incMin = incSec / 60,
                    incSec = incSec % 60,
                    advanced = true,
                    sameAsPlayerOne = preset.sameAsPlayerOne,
                    sharedStages = emptyList(),
                    stagesA = ensureFinalStageLast(a.toMutableList()),
                    stagesB = bList,
                    currentAdvancedPlayer = Player.A
                )
            }
        }
    }

    fun deepCopyStages(list: List<TimeStage>): MutableList<TimeStage> {
        val copy = list.map { it.copy(id = UUID.randomUUID().toString()) }.toMutableList()
        return ensureFinalStageLast(copy)
    }

    private fun ensureFinalStageLast(list: MutableList<TimeStage>): MutableList<TimeStage> {
        if (list.isEmpty()) return list
        val finals = list.filter { it.moves == null }
        val nonFinals = list.filter { it.moves != null }
        val finalStage = finals.firstOrNull()
        return if (finalStage == null) list else (nonFinals + finalStage).toMutableList()
    }
}

/**
 * Insert newStage ensuring any final stage (moves == null) remains last.
 * If newStage is final (moves == null) it replaces existing final stages and is appended at end.
 */
fun insertStageKeepingFinalLast(list: List<TimeStage>, newStage: TimeStage): List<TimeStage> {
    val finals = list.filter { it.moves == null }
    val nonFinals = list.filter { it.moves != null }
    val existingFinal = finals.firstOrNull() // if multiple, ignore extras
    return if (newStage.moves == null) {
        // Replace existing final (or just append) ensuring it is last
        nonFinals + newStage
    } else {
        val updatedNonFinals = nonFinals + newStage
        if (existingFinal != null) updatedNonFinals + existingFinal else updatedNonFinals
    }
}