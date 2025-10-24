@echo off
echo ========================================
echo Cleaning Gradle Cache to fix corruption
echo ========================================
echo.

echo Step 1: Stopping Gradle Daemon...
call gradlew --stop
echo.

echo Step 2: Cleaning project...
call gradlew clean
echo.

echo Step 3: Deleting corrupted cache folder...
if exist "%USERPROFILE%\.gradle\caches\8.13\transforms\be3b1a1bb33d55c586a2a5188fe96027" (
    rmdir /s /q "%USERPROFILE%\.gradle\caches\8.13\transforms\be3b1a1bb33d55c586a2a5188fe96027"
    echo Corrupted cache folder deleted.
) else (
    echo Cache folder not found (already deleted or different path).
)
echo.

echo Step 4: Clearing all transform caches...
if exist "%USERPROFILE%\.gradle\caches\8.13\transforms" (
    rmdir /s /q "%USERPROFILE%\.gradle\caches\8.13\transforms"
    echo All transform caches cleared.
)
echo.

echo Step 5: Rebuilding project...
call gradlew build --refresh-dependencies
echo.

echo ========================================
echo Cache cleaning completed!
echo ========================================
echo.
echo Now you can:
echo 1. Sync project in Android Studio (File > Sync Project with Gradle Files)
echo 2. Or rebuild: gradlew assembleDebug
echo.
pause

