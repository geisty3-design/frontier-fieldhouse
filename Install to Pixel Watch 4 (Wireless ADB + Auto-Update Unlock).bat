@echo off
title Frontier Fieldhouse — Pixel Watch 4 First-Time Install + Auto-Update Unlock
echo ============================================================================
echo  Frontier Fieldhouse — Pixel Watch 4 First-Time Install ^& Auto-Update Unlock
echo ============================================================================
echo  1. On Pixel Watch 4: Settings ^> Developer options ^> Wireless debugging = ON
echo  2. Tap "Pair new device" on your watch if not paired yet.
echo ============================================================================
echo.

set /p PAIR_ADDR="Optional - Enter Watch Pair IP:PORT (or press Enter if already paired): "
if not "%PAIR_ADDR%"=="" (
    set /p PAIR_CODE="Enter 6-digit Watch Pairing Code: "
    adb pair %PAIR_ADDR% %PAIR_CODE%
)

echo.
set /p CONN_ADDR="Enter Watch Wireless Debugging IP:PORT (shown on Wireless debugging screen): "
adb connect %CONN_ADDR%

if exist "%~dp0FrontierFieldhouse-pixelwatch4.apk" (
    set APK_PATH=%~dp0FrontierFieldhouse-pixelwatch4.apk
) else (
    set APK_PATH=%~dp0android\wear\build\outputs\apk\release\wear-release.apk
)

echo.
echo [1/2] Installing Frontier Fieldhouse to Pixel Watch 4...
adb -s %CONN_ADDR% install -r "%APK_PATH%"

echo.
echo [2/2] Unlocking On-Watch OTA Auto-Updater (1-time permission)...
adb -s %CONN_ADDR% shell appops set com.chadgeist.frontierfieldhouse REQUEST_INSTALL_PACKAGES allow

echo.
echo ============================================================================
echo  Done! Future updates will install directly on your Pixel Watch 4 over
echo  Wi-Fi or Bluetooth Beam from your Pixel 10 Pro XL without needing ADB.
echo ============================================================================
pause
