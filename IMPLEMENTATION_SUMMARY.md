# Clock Style Chooser Implementation

## Summary of Changes

This implementation adds a start menu that allows users to choose between "Default Clock" and "Anime Clock" modes on app launch.

## Files Created

### 1. StartChooserFragment
**Path:** `app/src/main/java/com/example/chessclock/ui/start/StartChooserFragment.kt`
- Shows two card options: Default Clock and Anime Clock
- "Remember my choice" checkbox (checked by default)
- Auto-navigates if user has previously saved a preference
- Logs selection for debugging

### 2. AnimeGameFragment (Placeholder)
**Path:** `app/src/main/java/com/example/chessclock/ui/game/AnimeGameFragment.kt`
- Placeholder for anime-themed chess clock
- Currently reuses GameFragment layout
- Ready for future enhancement with character selection, animations, and sounds

### 3. Fragment Layout
**Path:** `app/src/main/res/layout/fragment_start_chooser.xml`
- Material Design cards with elevation and ripple effects
- Icon + title + description for each option
- Checkbox for remembering user choice
- Responsive layout using ConstraintLayout

### 4. Vector Drawables (Icons)
- `app/src/main/res/drawable/ic_style_default.xml` - Clock icon
- `app/src/main/res/drawable/ic_style_anime.xml` - Sparkle/star icon

## Files Modified

### 1. SettingsStore.kt
**Added:**
- `enum class ClockStyle { DEFAULT, ANIME }`
- `fun getClockStyle(): ClockStyle?` - Returns null if not set
- `fun setClockStyle(style: ClockStyle)` - Persists user choice

### 2. Navigation Graph (app_nav.xml)
**Changed:**
- `startDestination` changed from `gameFragment` to `startChooserFragment`
- Added `startChooserFragment` with two actions:
  - `action_start_to_default` → navigates to GameFragment
  - `action_start_to_anime` → navigates to AnimeGameFragment
- Added `animeGameFragment` destination with time control actions

### 3. Strings Resources

**values/strings.xml (English):**
```xml
<string name="choose_style_title">Choose clock style</string>
<string name="clock_style_default">Default Clock</string>
<string name="clock_style_default_desc">Classic minimal, stable UI</string>
<string name="clock_style_anime">Anime Clock</string>
<string name="clock_style_anime_desc">Anime characters, animations &amp; sounds</string>
<string name="remember_choice">Remember my choice</string>
```

**values-vi/strings.xml (Vietnamese):**
```xml
<string name="choose_style_title">Chọn kiểu đồng hồ</string>
<string name="clock_style_default">Default Clock</string>
<string name="clock_style_default_desc">Giao diện mặc định, tối giản, ổn định</string>
<string name="clock_style_anime">Anime Clock</string>
<string name="clock_style_anime_desc">Nhân vật anime, animation &amp; âm thanh</string>
<string name="remember_choice">Nhớ lựa chọn của tôi</string>
```

## Behavior

### First Launch (No Saved Preference)
1. App starts → StartChooserFragment appears
2. User sees two card options with descriptions
3. "Remember my choice" checkbox is checked by default
4. User taps a card:
   - If "Remember" ON → saves preference and navigates (back button exits app)
   - If "Remember" OFF → navigates without saving (back button returns to chooser)

### Subsequent Launches (With Saved Preference)
1. App starts → StartChooserFragment checks SettingsStore
2. Finds saved preference → auto-navigates to the saved mode
3. Chooser screen is bypassed entirely
4. Back button exits app (no way back to chooser since user remembered choice)

### Navigation Flow

```
StartChooserFragment (startDestination)
    ├─→ GameFragment (Default Clock)
    │   └─→ TimeControlsFragment, CustomTimeEditorFragment
    │
    └─→ AnimeGameFragment (Anime Clock)
        └─→ TimeControlsFragment, CustomTimeEditorFragment
```

## Key Features

✅ Clean separation between Default and Anime modes
✅ Persistent user preference (SharedPreferences)
✅ Smart back navigation (exits app when preference saved)
✅ Bilingual support (English + Vietnamese)
✅ Material Design UI with cards and ripple effects
✅ Logging for debugging ("CHOOSER" tag)
✅ Existing GameFragment and GameViewModel remain untouched

## Testing Checklist

- [ ] First launch shows chooser with both options
- [ ] Tapping "Default Clock" with Remember ON navigates to GameFragment
- [ ] Tapping "Anime Clock" with Remember ON navigates to AnimeGameFragment
- [ ] After remembering choice, app reopens directly to chosen mode
- [ ] Back button exits app when preference is saved
- [ ] Unchecking "Remember" allows back navigation to chooser
- [ ] Strings display correctly in English and Vietnamese
- [ ] Icons render properly with theme tint
- [ ] All cards have ripple effect on tap

## Build Instructions

1. Sync Gradle to generate ViewBinding classes
2. Build the project: `./gradlew assembleDebug`
3. Run on device or emulator
4. Clear app data to test first-launch experience

## Future Enhancements for Anime Mode

The AnimeGameFragment is ready for:
- Character selection dialog before game starts
- Character sprites with attack/defense animations (Lottie or AnimatedVectorDrawable)
- Sound effects for moves (MediaPlayer/SoundPool)
- Background music selection based on game mode
- Custom themes per character

## Notes

- MainActivity.kt requires no changes (already uses NavHostFragment)
- GameViewModel is shared and reused by both fragments
- The implementation follows Material Design 3 guidelines
- All resources are properly namespaced and localized

