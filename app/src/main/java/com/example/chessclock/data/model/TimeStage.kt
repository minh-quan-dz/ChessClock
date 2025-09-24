package com.example.chessclock.data.model

import java.util.UUID

/**
 * Represents an advanced multi-stage time configuration element.
 * moves: optional trigger (null means applies immediately or no move trigger threshold)
 * baseMinutes/baseSeconds: base remaining time to (re)set when this stage starts
 * incrementType: how increment is applied
 * incrementSeconds: increment/delay/bronstein total seconds (0 if none)
 */

enum class IncrementType { NONE, FISCHER, BRONSTEIN, DELAY }

data class TimeStage(
    val id: String = UUID.randomUUID().toString(),
    val moves: Int? = null,
    val baseMinutes: Int,
    val baseSeconds: Int,
    val incrementType: IncrementType = IncrementType.NONE,
    val incrementSeconds: Int = 0,
)

