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
            avatarRes = R.drawable.ic_person,
            lottieAttack = R.raw.knight_attack,
            sfxAttack = R.raw.knight_sound
        ),
        Character(
            id = "shadow_assassin",
            nameRes = R.string.character_assassin,
            avatarRes = R.drawable.ic_person,
            lottieAttack = R.raw.assassin_attack,
            sfxAttack = R.raw.assassin_sound
        ),
        Character(
            id = "crystal_mage",
            nameRes = R.string.character_mage,
            avatarRes = R.drawable.ic_person,
            lottieAttack = R.raw.mage_attack,
            sfxAttack = R.raw.mage_sound
        ),
        Character(
            id = "thunder_warrior",
            nameRes = R.string.character_warrior,
            avatarRes = R.drawable.ic_person,
            lottieAttack = R.raw.warrior_attack,
            sfxAttack = R.raw.warrior_sound
        ),
        Character(
            id = "naruto",
            nameRes = R.string.character_naruto,
            avatarRes = R.drawable.naruto_avatar,
            lottieAttack = R.raw.naruto_rasengan,
            sfxAttack = R.raw.naruto_rasengan_sound
        ),
        Character(
            id = "sasuke",
            nameRes = R.string.character_sasuke,
            avatarRes = R.drawable.sasuke_avatar,
            lottieAttack = R.raw.sasuke_chidori,
            sfxAttack = R.raw.sasuke_chidori_sound
        ),
        Character(
            id = "goku",
            nameRes = R.string.character_goku,
            avatarRes = R.drawable.goku_avatar,
            lottieAttack = R.raw.goku_kamehameha,
            sfxAttack = R.raw.goku_kamehameha_sound
        ),
        Character(
            id = "luffy",
            nameRes = R.string.character_luffy,
            avatarRes = R.drawable.luffy_avatar,
            lottieAttack = R.raw.luffy_gomunomuno,
            sfxAttack = R.raw.luffy_gomunomuno_sound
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
