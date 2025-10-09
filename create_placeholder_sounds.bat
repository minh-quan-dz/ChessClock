@echo off
REM Script to create silent placeholder MP3 files for character sounds
REM Requires FFmpeg to be installed and in PATH

echo Creating silent placeholder sound files...

ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame app\src\main\res\raw\knight_sound.mp3 -y
ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame app\src\main\res\raw\assassin_sound.mp3 -y
ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame app\src\main\res\raw\mage_sound.mp3 -y
ffmpeg -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -q:a 9 -acodec libmp3lame app\src\main\res\raw\warrior_sound.mp3 -y

echo Done! Placeholder sound files created.
echo Replace these with actual sound effects later.
pause

