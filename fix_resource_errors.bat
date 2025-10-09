@echo off
echo Fixing Android resource naming violations...
echo.

cd /d "%~dp0app\src\main\res\raw"

echo Deleting invalid resource files...
if exist README_ASSETS.md del README_ASSETS.md
if exist SOUND_PLACEHOLDERS_NEEDED.txt del SOUND_PLACEHOLDERS_NEEDED.txt
echo Invalid files removed!
echo.

echo Creating placeholder sound files...
echo This may take a moment if FFmpeg is installed...
echo.

REM Check if FFmpeg is available
where ffmpeg >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    echo FFmpeg found! Creating silent MP3 files...
    ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame knight_sound.mp3 -y 2>nul
    ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame assassin_sound.mp3 -y 2>nul
    ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame mage_sound.mp3 -y 2>nul
    ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame warrior_sound.mp3 -y 2>nul
    echo Sound files created successfully!
) else (
    echo FFmpeg not found. Copying existing sound as placeholder...
    if exist clock_switch.mp3 (
        copy /Y clock_switch.mp3 knight_sound.mp3 >nul
        copy /Y clock_switch.mp3 assassin_sound.mp3 >nul
        copy /Y clock_switch.mp3 mage_sound.mp3 >nul
        copy /Y clock_switch.mp3 warrior_sound.mp3 >nul
        echo Placeholder sound files created from existing sound!
    ) else (
        echo ERROR: Cannot create sound files. Please add them manually.
    )
)

echo.
echo Done! Files in res/raw/:
dir /B *.mp3 *.json *.ogg
echo.
echo Now rebuild your project: Build ^> Rebuild Project
pause

