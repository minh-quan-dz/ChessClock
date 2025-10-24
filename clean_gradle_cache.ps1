# Clean Gradle cache and rebuild project
Write-Host "=== Cleaning Gradle cache ===" -ForegroundColor Cyan

# Stop all Gradle daemons
Write-Host "Stopping Gradle daemons..." -ForegroundColor Yellow
& .\gradlew.bat --stop

# Clean project
Write-Host "Cleaning project..." -ForegroundColor Yellow
& .\gradlew.bat clean

# Delete corrupted cache
Write-Host "Deleting corrupted cache..." -ForegroundColor Yellow
$cachePath = "$env:USERPROFILE\.gradle\caches\8.13\transforms\be3b1a1bb33d55c586a2a5188fe96027"
if (Test-Path $cachePath) {
    Remove-Item -Path $cachePath -Recurse -Force
    Write-Host "Deleted: $cachePath" -ForegroundColor Green
}

# Optional: Clear all transform caches (more aggressive)
$transformsPath = "$env:USERPROFILE\.gradle\caches\8.13\transforms"
Write-Host "Do you want to clear ALL transforms cache? (y/n)" -ForegroundColor Yellow
$response = Read-Host
if ($response -eq 'y') {
    if (Test-Path $transformsPath) {
        Remove-Item -Path $transformsPath -Recurse -Force
        Write-Host "Deleted all transforms cache" -ForegroundColor Green
    }
}

# Rebuild project
Write-Host "Rebuilding project..." -ForegroundColor Yellow
& .\gradlew.bat build --refresh-dependencies

Write-Host "=== Done ===" -ForegroundColor Green

