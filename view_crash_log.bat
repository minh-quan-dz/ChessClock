@echo off
echo ====================================
echo Chess Clock - Crash Log Viewer
echo ====================================
echo.
echo Clearing old logs...
adb logcat -c
echo.
echo Watching for crashes... Press Ctrl+C to stop
echo Now open the app and click Time Controls
echo.
adb logcat -s AndroidRuntime:E ActivityManager:W chessclock:D AndroidRuntime:W | findstr /i "fatal exception chessclock crash"
pause

