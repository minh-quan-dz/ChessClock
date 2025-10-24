package com.example.chessclock.ui.game.anime

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes

/**
 * Represents an anime character for the Anime Chess Clock mode.
 * Avatar is shown in idle state. When a player taps their side, their character plays attack animation with sound.
 */
data class Character(
    val id: String,
    @StringRes val nameRes: Int,
    @DrawableRes val avatarRes: Int,
    @RawRes val lottieAttack: Int,
    @RawRes val sfxAttack: Int
)
