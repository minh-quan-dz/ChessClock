package com.example.chessclock.ui.game.anime

import androidx.annotation.RawRes
import androidx.annotation.StringRes

/**
 * Represents an anime character for the Anime Chess Clock mode.
 * Each character has animations (idle/attack) and sound effects.
 */
data class Character(
    val id: String,
    @StringRes val nameRes: Int,
    @RawRes val lottieIdle: Int,
    @RawRes val lottieAttack: Int,
    @RawRes val sfxAttack: Int
)

