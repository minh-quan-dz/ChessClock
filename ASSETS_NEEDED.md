# Placeholder Assets for Anime Characters

This document explains what assets are needed in `app/src/main/res/raw/` for the character system.

## Required Files

### Knight Character (Default)
- knight_idle.json - Lottie animation (idle/waiting state) ✅ CREATED
- knight_attack.json - Lottie animation (attacking state) ✅ CREATED
- knight_sound.mp3 - Attack sound effect ❌ NEEDED

### Shadow Assassin Character
- assassin_idle.json - Lottie animation (idle/waiting state) ✅ CREATED
- assassin_attack.json - Lottie animation (attacking state) ✅ CREATED
- assassin_sound.mp3 - Attack sound effect ❌ NEEDED

### Crystal Mage Character
- mage_idle.json - Lottie animation (idle/waiting state) ✅ CREATED
- mage_attack.json - Lottie animation (attacking state) ✅ CREATED
- mage_sound.mp3 - Attack sound effect ❌ NEEDED

### Thunder Warrior Character
- warrior_idle.json - Lottie animation (idle/waiting state) ✅ CREATED
- warrior_attack.json - Lottie animation (attacking state) ✅ CREATED
- warrior_sound.mp3 - Attack sound effect ❌ NEEDED

## Where to Get Assets

### Lottie Animations (.json)
- **LottieFiles:** https://lottiefiles.com/
- Search for: "knight", "assassin", "mage", "warrior", "attack", "idle"
- Download as JSON format
- Rename to match the filenames above

### Sound Effects (.mp3)
- **Freesound:** https://freesound.org/
- **Zapsplat:** https://www.zapsplat.com/
- Search for: "sword swing", "magic spell", "thunder", "combat"
- Download and convert to MP3 if needed
- Keep files small (< 100KB each)

## Creating Placeholder Sound Files

### Option 1 - Using FFmpeg (Recommended)
Run the provided batch script in project root:
```cmd
create_placeholder_sounds.bat
```

### Option 2 - Using Audacity
1. Open Audacity (free audio editor)
2. Generate > Silence... (0.5 seconds)
3. File > Export > Export as MP3
4. Save as: knight_sound.mp3
5. Create 3 more copies for assassin, mage, warrior

### Option 3 - Temporary Workaround
Comment out sound references in CharacterRegistry.kt temporarily:
```kotlin
// sfxAttack = R.raw.knight_sound  // TODO: Add sound file
sfxAttack = 0  // Placeholder
```

## Important Note

The placeholder Lottie JSON files already created are valid but empty - they won't crash but won't show anything. Replace them with real animations when ready!

