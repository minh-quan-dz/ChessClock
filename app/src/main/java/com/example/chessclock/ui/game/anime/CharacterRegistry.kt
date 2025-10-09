package com.example.chessclock.ui.game.anime

import com.example.chessclock.R

/**
 * Central registry for all available anime characters.
 * Provides access to character data and metadata.
 */
object CharacterRegistry {

    private val characters = listOf(
        Character(
            id = "default_knight",
            nameRes = R.string.character_knight,
            lottieIdle = R.raw.knight_idle,
            lottieAttack = R.raw.knight_attack,
            sfxAttack = R.raw.knight_sound
        ),
        Character(
            id = "shadow_assassin",
            nameRes = R.string.character_assassin,
            lottieIdle = R.raw.assassin_idle,
            lottieAttack = R.raw.assassin_attack,
            sfxAttack = R.raw.assassin_sound
        ),
        Character(
            id = "crystal_mage",
            nameRes = R.string.character_mage,
            lottieIdle = R.raw.mage_idle,
            lottieAttack = R.raw.mage_attack,
            sfxAttack = R.raw.mage_sound
        ),
        Character(
            id = "thunder_warrior",
            nameRes = R.string.character_warrior,
            lottieIdle = R.raw.warrior_idle,
            lottieAttack = R.raw.warrior_attack,
            sfxAttack = R.raw.warrior_sound
        )
    )

    /**
     * Returns all available characters.
     */
    fun all(): List<Character> = characters

    /**
     * Gets a character by ID.
     * @param id The character ID
     * @return The character, or the default knight if not found
     */
    fun get(id: String): Character {
        return characters.find { it.id == id } ?: characters.first()
    }

    /**
     * Gets the default character (used as fallback).
     */
    fun getDefault(): Character = characters.first()
}

