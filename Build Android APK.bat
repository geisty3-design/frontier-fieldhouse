@echo off
echo Building Frontier Fieldhouse Native Android APK (Kotlin + Jetpack Compose)...
cd /d "%~dp0android"
call gradle assembleRelease --no-daemon
echo.
echo Built APK at: android\app\build\outputs\apk\release\app-release.apk
pause
