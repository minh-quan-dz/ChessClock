@echo off
echo ====================================
echo Rebuilding Chess Clock Project
echo ====================================
echo.
cd /d C:\Users\HP\AndroidStudioProjects\ChessClock
echo Cleaning project...
call gradlew clean
echo.
echo Building debug APK...
call gradlew assembleDebug
echo.
echo Done! Check if build succeeded.
pause

