package com.example.chessclock.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Side { TOP, BOTTOM }

data class ClockState(
    val topMillis: Long = 3 * 60_000L,
    val bottomMillis: Long = 3 * 60_000L,
    val running: Side? = null,
    val movesTop: Int = 0,
    val movesBottom: Int = 0,
    val incrementMillis: Long = 0L, // active side current stage increment (Fischer/Bronstein treated same here)
    val isSoundOn: Boolean = true,
    val presetName: String = "",
    // New exposure fields
    val advanced: Boolean = false,
    val sameAsPlayerOne: Boolean = true,
    val stagesCountA: Int = 0,
    val stageIndexA: Int = 0,
    val stagesCountB: Int = 0,
    val stageIndexB: Int = 0,
    // Back-compat aliases for tests
    val topStageIndex: Int = stageIndexA,
    val bottomStageIndex: Int = stageIndexB,
    val topDelayLeftMillis: Long = 0L,
    val bottomDelayLeftMillis: Long = 0L
)

class GameViewModel : ViewModel() {
    private val _state = MutableStateFlow(ClockState())
    val state: StateFlow<ClockState> = _state
    private var job: Job? = null

    // Per-side stage lists
    private var stagesTop: List<TimeStage> = emptyList()
    private var stagesBottom: List<TimeStage> = emptyList()

    // Initial total base (first stage)
    private var initialTopMillis: Long = 3 * 60_000L
    private var initialBottomMillis: Long = 3 * 60_000L

    private var initialized: Boolean = false
    fun isInitialized(): Boolean = initialized

    /** Public API to apply a full TimePreset (multi-stage aware). */
    fun setFromTimePreset(preset: TimePreset) {
        if (!preset.advanced) {
            val shared = preset.sharedStages ?: emptyList()
            setStagesPreset(
                advanced = false,
                sameAsPlayerOne = true,
                sharedStages = shared,
                stagesA = null,
                stagesB = null,
                presetName = preset.name
            )
        } else {
            val a = preset.stagesA ?: emptyList()
            val bResolved = if (preset.sameAsPlayerOne) a else (preset.stagesB ?: emptyList())
            setStagesPreset(
                advanced = true,
                sameAsPlayerOne = preset.sameAsPlayerOne,
                sharedStages = null,
                stagesA = a,
                stagesB = bResolved,
                presetName = preset.name
            )
        }
    }

    /** Legacy simple preset mapping to a single final stage. */
    fun setPreset(minutes: Int, incrementSeconds: Int, presetName: String? = null) {
        val stage = TimeStage(
            moves = null,
            baseMinutes = minutes,
            baseSeconds = 0,
            incrementType = if (incrementSeconds > 0) IncrementType.FISCHER else IncrementType.NONE,
            incrementSeconds = incrementSeconds
        )
        setStagesPreset(
            advanced = false,
            sameAsPlayerOne = true,
            sharedStages = listOf(stage),
            stagesA = null,
            stagesB = null,
            presetName = presetName
        )
    }

    /** Advanced/shared multi-stage preset initialization. */
    fun setStagesPreset(
        advanced: Boolean,
        sameAsPlayerOne: Boolean = true,
        sharedStages: List<TimeStage>?,
        stagesA: List<TimeStage>?,
        stagesB: List<TimeStage>?,
        presetName: String? = null
    ) {
        stagesTop = if (advanced) (stagesA ?: emptyList()) else (sharedStages ?: emptyList())
        stagesBottom = if (advanced) {
            if (sameAsPlayerOne) (stagesA ?: emptyList()) else (stagesB ?: emptyList())
        } else (sharedStages ?: emptyList())
        if (stagesTop.isEmpty()) stagesTop = listOf(
            TimeStage(
                moves = null,
                baseMinutes = 1,
                baseSeconds = 0,
                incrementType = IncrementType.NONE,
                incrementSeconds = 0
            )
        )
        if (stagesBottom.isEmpty()) stagesBottom = if (sameAsPlayerOne) stagesTop else listOf(
            TimeStage(
                moves = null,
                baseMinutes = 1,
                baseSeconds = 0,
                incrementType = IncrementType.NONE,
                incrementSeconds = 0
            )
        )
        initialTopMillis = firstStageBaseMillis(stagesTop)
        initialBottomMillis = firstStageBaseMillis(stagesBottom)
        val name = presetName ?: ""
        val delayA = currentDelay(Side.TOP, stagesTop, 0)
        val delayB = currentDelay(Side.BOTTOM, stagesBottom, 0)
        _state.update {
            it.copy(
                topMillis = initialTopMillis,
                bottomMillis = initialBottomMillis,
                running = null,
                movesTop = 0,
                movesBottom = 0,
                incrementMillis = currentIncrement(stagesTop.firstOrNull()),
                presetName = name,
                advanced = advanced,
                sameAsPlayerOne = sameAsPlayerOne,
                stagesCountA = stagesTop.size,
                stageIndexA = 0,
                stagesCountB = stagesBottom.size,
                stageIndexB = 0,
                topStageIndex = 0,
                bottomStageIndex = 0,
                topDelayLeftMillis = delayA,
                bottomDelayLeftMillis = delayB
            )
        }
        initialized = true
        stop()
    }

    private fun firstStageBaseMillis(stages: List<TimeStage>): Long =
        stages.firstOrNull()?.let { it.baseMinutes * 60_000L + it.baseSeconds * 1000L } ?: 60_000L

    private fun currentIncrement(stage: TimeStage?): Long =
        if (stage == null) 0L else when (stage.incrementType) {
            IncrementType.NONE, IncrementType.DELAY -> 0L // delay handled separately
            IncrementType.FISCHER, IncrementType.BRONSTEIN -> stage.incrementSeconds * 1000L
        }

    private fun currentDelay(side: Side, stages: List<TimeStage>, index: Int): Long {
        val stg = stages.getOrNull(index) ?: return 0L
        return if (stg.incrementType == IncrementType.DELAY) stg.incrementSeconds * 1000L else 0L
    }

    fun togglePlayPause() {
        val currentState = _state.value
        if (currentState.running == null) {
            // If clock is paused, decide which side should start/resume.
            // If no moves yet -> start with TOP. If TOP has moved more -> resume with BOTTOM else TOP.
            val lastSide = when {
                currentState.movesTop == 0 && currentState.movesBottom == 0 -> Side.TOP
                currentState.movesTop > currentState.movesBottom -> Side.BOTTOM
                else -> Side.TOP
            }
            start(lastSide)
        } else {
            pause()
        }
    }

    fun pause() {
        _state.update { it.copy(running = null) }
        stop()
    }

    fun reset() {
        // Reset to initial times and stop the clock.
        _state.update {
            it.copy(
                topMillis = initialTopMillis,
                bottomMillis = initialBottomMillis,
                running = null,
                movesTop = 0,
                movesBottom = 0,
                incrementMillis = currentIncrement(stagesTop.firstOrNull()),
                stageIndexA = 0,
                stageIndexB = 0,
                topStageIndex = 0,
                bottomStageIndex = 0,
                stagesCountA = stagesTop.size,
                stagesCountB = stagesBottom.size,
                topDelayLeftMillis = currentDelay(Side.TOP, stagesTop, 0),
                bottomDelayLeftMillis = currentDelay(Side.BOTTOM, stagesBottom, 0)
            )
        }
        stop()
    }

    fun tapTop() {
        val s = _state.value

        // Allow tap only if TOP is running or game not started yet.
        if (s.running == Side.TOP) {
            // Finish TOP move: award increment and increment move count, check promotion, then switch
            finishMove(Side.TOP)
            start(Side.BOTTOM)
        } else if (s.running == null && s.movesTop == 0 && s.movesBottom == 0) {
            // First tap on TOP starts BOTTOM clock (counts as TOP move)
            _state.update { it.copy(movesTop = it.movesTop + 1) }
            maybePromote(Side.TOP)
            start(Side.BOTTOM)
        }
    }

    fun tapBottom() {
        val s = _state.value

        // Allow tap only if BOTTOM is running or game not started yet.
        if (s.running == Side.BOTTOM) {
            finishMove(Side.BOTTOM)
            start(Side.TOP)
        } else if (s.running == null && s.movesTop == 0 && s.movesBottom == 0) {
            _state.update { it.copy(movesBottom = it.movesBottom + 1) }
            maybePromote(Side.BOTTOM)
            start(Side.TOP)
        }
    }

    private fun finishMove(side: Side) {
        _state.update { st ->
            val inc = if (side == Side.TOP) currentIncrement(stagesTop.getOrNull(st.stageIndexA)) else currentIncrement(stagesBottom.getOrNull(st.stageIndexB))
            when (side) {
                Side.TOP -> st.copy(topMillis = st.topMillis + inc, movesTop = st.movesTop + 1)
                Side.BOTTOM -> st.copy(bottomMillis = st.bottomMillis + inc, movesBottom = st.movesBottom + 1)
            }
        }
        maybePromote(side)
    }

    private fun maybePromote(side: Side) {
        val snap = _state.value
        if (side == Side.TOP) {
            val idx = snap.stageIndexA
            val moves = snap.movesTop
            val current = stagesTop.getOrNull(idx) ?: return
            val trigger = current.moves
            if (trigger != null && moves >= trigger && idx < stagesTop.lastIndex) {
                val next = stagesTop[idx + 1]
                val add = next.baseMinutes * 60_000L + next.baseSeconds * 1000L
                _state.update {
                    it.copy(
                        topMillis = it.topMillis + add,
                        stageIndexA = idx + 1,
                        topStageIndex = idx + 1,
                        topDelayLeftMillis = currentDelay(Side.TOP, stagesTop, idx + 1),
                        incrementMillis = if (it.running == Side.TOP) currentIncrement(next) else it.incrementMillis
                    )
                }
            }
        } else {
            val idx = snap.stageIndexB
            val moves = snap.movesBottom
            val current = stagesBottom.getOrNull(idx) ?: return
            val trigger = current.moves
            if (trigger != null && moves >= trigger && idx < stagesBottom.lastIndex) {
                val next = stagesBottom[idx + 1]
                val add = next.baseMinutes * 60_000L + next.baseSeconds * 1000L
                _state.update {
                    it.copy(
                        bottomMillis = it.bottomMillis + add,
                        stageIndexB = idx + 1,
                        bottomStageIndex = idx + 1,
                        bottomDelayLeftMillis = currentDelay(Side.BOTTOM, stagesBottom, idx + 1),
                        incrementMillis = if (it.running == Side.BOTTOM) currentIncrement(next) else it.incrementMillis
                    )
                }
            }
        }
    }

    fun toggleSound() { _state.update { it.copy(isSoundOn = !it.isSoundOn) } }

    fun getSideMillis(side: Side): Long = if (side == Side.TOP) state.value.topMillis else state.value.bottomMillis

    fun setSideMillis(side: Side, millis: Long) {
        _state.update {
            it.copy(
                topMillis = if (side == Side.TOP) millis else it.topMillis,
                bottomMillis = if (side == Side.BOTTOM) millis else it.bottomMillis
            )
        }
    }

    fun setSideTime(side: Side, millis: Long) = setSideMillis(side, millis)

    private var tickerEnabled = true
    fun disableTickerForTests() { tickerEnabled = false }

    private fun start(side: Side) {
        val snap = _state.value
        val newInc = if (side == Side.TOP) currentIncrement(stagesTop.getOrNull(snap.stageIndexA)) else currentIncrement(stagesBottom.getOrNull(snap.stageIndexB))
        val newDelay = if (side == Side.TOP) currentDelay(Side.TOP, stagesTop, snap.stageIndexA) else currentDelay(Side.BOTTOM, stagesBottom, snap.stageIndexB)
        _state.update {
            it.copy(
                running = side,
                incrementMillis = newInc,
                topDelayLeftMillis = if (side == Side.TOP) newDelay else it.topDelayLeftMillis,
                bottomDelayLeftMillis = if (side == Side.BOTTOM) newDelay else it.bottomDelayLeftMillis
            )
        }
        if (!tickerEnabled) return
        job?.cancel()
        job = viewModelScope.launch {
            while (true) {
                delay(100)
                _state.update { st ->
                    val run = st.running ?: return@update st
                    when (run) {
                        Side.TOP -> if (st.topDelayLeftMillis > 0) st.copy(topDelayLeftMillis = (st.topDelayLeftMillis - 100).coerceAtLeast(0)) else {
                            val next = (st.topMillis - 100).coerceAtLeast(0)
                            if (next == 0L) st.copy(topMillis = 0, running = null) else st.copy(topMillis = next)
                        }
                        Side.BOTTOM -> if (st.bottomDelayLeftMillis > 0) st.copy(bottomDelayLeftMillis = (st.bottomDelayLeftMillis - 100).coerceAtLeast(0)) else {
                            val next = (st.bottomMillis - 100).coerceAtLeast(0)
                            if (next == 0L) st.copy(bottomMillis = 0, running = null) else st.copy(bottomMillis = next)
                        }
                    }
                }
                if (_state.value.running == null) break
            }
        }
    }

    private fun stop() { job?.cancel(); job = null }

    // Engine layer representations
    enum class IncTypeEngine { NONE, FISCHER, BRONSTEIN, DELAY }
    data class TimeStageEngine(val moves: Int?, val baseMs: Long, val incMs: Long, val type: IncTypeEngine)

    fun startEngine(a: List<TimeStageEngine>, b: List<TimeStageEngine>, presetName: String?, advanced: Boolean, sameAs: Boolean) {
        val sameList = a.size == b.size && a.zip(b).all { (x,y) -> x == y }
        val effectiveSame = if (!advanced) true else sameAs && sameList
        fun conv(list: List<TimeStageEngine>): List<TimeStage> = list.map { e ->
            val baseMinutes = (e.baseMs / 60_000L).toInt()
            val baseSeconds = ((e.baseMs % 60_000L) / 1000L).toInt()
            val incSeconds = (e.incMs / 1000L).toInt()
            val incType = when(e.type) {
                IncTypeEngine.NONE -> IncrementType.NONE
                IncTypeEngine.FISCHER -> IncrementType.FISCHER
                IncTypeEngine.BRONSTEIN -> IncrementType.BRONSTEIN
                IncTypeEngine.DELAY -> IncrementType.DELAY
            }
            TimeStage(
                moves = e.moves,
                baseMinutes = baseMinutes,
                baseSeconds = baseSeconds,
                incrementType = incType,
                incrementSeconds = incSeconds
            )
        }
        val listA = conv(a)
        val listB = if (!advanced) emptyList() else if (effectiveSame) listA else conv(b)
        setStagesPreset(
            advanced = advanced,
            sameAsPlayerOne = effectiveSame,
            sharedStages = if (!advanced) listA else null,
            stagesA = if (advanced) listA else null,
            stagesB = if (advanced && !effectiveSame) listB else null,
            presetName = presetName
        )
        val snap = state.value
        Log.d("START", "engine snapshot: A=${snap.topMillis} B=${snap.bottomMillis} stageA=${snap.stageIndexA} stageB=${snap.stageIndexB}")
    }
}