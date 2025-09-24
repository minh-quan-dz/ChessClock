package com.example.chessclock.data.model

import java.util.UUID

/**
 * Represents a time control preset for the chess clock.
 * Backward compatibility: older JSON lacked advanced + stage lists + sameAsPlayerOne flag.
 */
data class TimePreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val minutes: Int,
    val incrementSeconds: Int = 0,
    val advanced: Boolean = false,
    // Player Two uses Player One's stages when true (default legacy behavior)
    val sameAsPlayerOne: Boolean = true,
    // When advanced = false we use sharedStages (single list). Null => legacy needs synthesis.
    val sharedStages: List<TimeStage>? = null,
    // When advanced = true we may have per-player lists; if null on load, they will be synthesized.
    val stagesA: List<TimeStage>? = null,
    val stagesB: List<TimeStage>? = null,
)
