@echo off
echo Installing Frontier Fieldhouse APK to connected Pixel via USB ADB...
adb install -r "%~dp0android\app\build\outputs\apk\release\app-release.apk"
pause
