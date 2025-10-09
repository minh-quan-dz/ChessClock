# Anime Character System

## Overview

This character system is **ONLY** used by `AnimeGameFragment`. The Default `GameFragment` is completely unaffected.

## Architecture

### Data Models

#### Character
```kotlin
data class Character(
    val id: String,
    @StringRes val nameRes: Int,
    @RawRes val lottieIdle: Int,
    @RawRes val lottieAttack: Int,
    @RawRes val sfxAttack: Int
)
```

#### CharacterSet
```kotlin
data class CharacterSet(
    val top: String,    // Character ID for top player
    val bottom: String  // Character ID for bottom player
)
```

### Character Registry

**File:** `app/src/main/java/com/example/chessclock/ui/game/anime/CharacterRegistry.kt`

```kotlin
object CharacterRegistry {
    fun all(): List<Character>      // Returns all available characters
    fun get(id: String): Character  // Gets character by ID (fallback to default)
    fun getDefault(): Character     // Returns default character (knight)
}
```

### Available Characters

1. **Default Knight** (`default_knight`)
   - Name: "Knight" / "Hiệp Sĩ"
   - Default character for new users

2. **Shadow Assassin** (`shadow_assassin`)
   - Name: "Shadow Assassin" / "Sát Thủ Bóng Tối"
   - Fast, stealthy character

3. **Crystal Mage** (`crystal_mage`)
   - Name: "Crystal Mage" / "Pháp Sư Pha Lê"
   - Magical character with spell effects

4. **Thunder Warrior** (`thunder_warrior`)
   - Name: "Thunder Warrior" / "Chiến Binh Sấm Sét"
   - Powerful warrior with lightning effects

## SettingsStore Integration

### New Methods Added

```kotlin
fun getCharacterSet(): CharacterSet
// Returns saved character selection
// Default: CharacterSet(top="default_knight", bottom="default_knight")

fun setCharacterSet(cs: CharacterSet)
// Persists character selection for both players
```

### Storage Keys
- `character_top` - Stores top player's character ID
- `character_bottom` - Stores bottom player's character ID

## Required Assets

You need to provide these assets in `app/src/main/res/raw/`:

### Knight (Default)
- `knight_idle.json` - Lottie animation for idle state
- `knight_attack.json` - Lottie animation for attack state
- `knight_sound.mp3` - Sound effect for attack

### Shadow Assassin
- `assassin_idle.json`
- `assassin_attack.json`
- `assassin_sound.mp3`

### Crystal Mage
- `mage_idle.json`
- `mage_attack.json`
- `mage_sound.mp3`

### Thunder Warrior
- `warrior_idle.json`
- `warrior_attack.json`
- `warrior_sound.mp3`

## Usage Example

### In AnimeGameFragment

```kotlin
class AnimeGameFragment : Fragment() {
    private lateinit var settingsStore: SettingsStore
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        settingsStore = SettingsStore(requireContext())
        
        // Get saved character selection
        val characterSet = settingsStore.getCharacterSet()
        
        // Load characters
        val topChar = CharacterRegistry.get(characterSet.top)
        val bottomChar = CharacterRegistry.get(characterSet.bottom)
        
        // Setup animations
        setupCharacterAnimation(topPlayer, topChar)
        setupCharacterAnimation(bottomPlayer, bottomChar)
    }
    
    private fun setupCharacterAnimation(view: LottieAnimationView, character: Character) {
        // Load idle animation
        view.setAnimation(character.lottieIdle)
        view.playAnimation()
    }
    
    private fun onPlayerMove(character: Character) {
        // Play attack animation and sound
        view.setAnimation(character.lottieAttack)
        view.playAnimation()
        
        // Play attack sound
        val mediaPlayer = MediaPlayer.create(context, character.sfxAttack)
        mediaPlayer.start()
    }
}
```

### Character Selection Dialog

```kotlin
fun showCharacterSelector(forTopPlayer: Boolean) {
    val allCharacters = CharacterRegistry.all()
    
    // Show dialog with character list
    // User selects a character
    
    val currentSet = settingsStore.getCharacterSet()
    val newSet = if (forTopPlayer) {
        currentSet.copy(top = selectedCharId)
    } else {
        currentSet.copy(bottom = selectedCharId)
    }
    
    settingsStore.setCharacterSet(newSet)
}
```

## Files Created

1. **Character.kt** - Data model for character
2. **CharacterSet.kt** - Data model for player character selection
3. **CharacterRegistry.kt** - Central registry with 4 sample characters
4. **SettingsStore.kt** (modified) - Added character set persistence

## String Resources

All character names are localized in English and Vietnamese:
- `values/strings.xml` - English character names
- `values-vi/strings.xml` - Vietnamese character names

## Notes

- Default GameFragment is **NOT modified** and has no knowledge of this system
- Character system is isolated in `ui.game.anime` package
- All character data is immutable (data classes)
- Character IDs are stored as strings for flexibility
- Fallback to "default_knight" if invalid ID is requested
- Assets are referenced via @RawRes annotations for type safety

## Next Steps

1. **Add Lottie dependency** to `app/build.gradle.kts`:
   ```kotlin
   implementation("com.airbnb.android:lottie:6.1.0")
   ```

2. **Create/Download Lottie animations** (.json files)
   - Free animations: https://lottiefiles.com/
   - Place in `app/src/main/res/raw/`

3. **Add sound effects** (.mp3 files)
   - Free sounds: https://freesound.org/
   - Place in `app/src/main/res/raw/`

4. **Implement character selection UI** in AnimeGameFragment
   - Character selection dialog
   - Preview animations
   - Save to SettingsStore

5. **Integrate with game clock**
   - Show idle animation when waiting
   - Show attack animation when player moves
   - Play sound effect on move

