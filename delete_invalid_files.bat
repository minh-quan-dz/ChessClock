@echo off
echo Xoa cac file khong hop le trong res/raw/...
echo.

cd /d "%~dp0app\src\main\res\raw"

if exist README_ASSETS.md (
    del README_ASSETS.md
    echo Da xoa: README_ASSETS.md
)

if exist SOUND_PLACEHOLDERS_NEEDED.txt (
    del SOUND_PLACEHOLDERS_NEEDED.txt
    echo Da xoa: SOUND_PLACEHOLDERS_NEEDED.txt
)

if exist sounds_needed.txt (
    del sounds_needed.txt
    echo Da xoa: sounds_needed.txt
)

echo.
echo Xong! Bay gio rebuild project la duoc.
echo Build ^> Rebuild Project
pause

