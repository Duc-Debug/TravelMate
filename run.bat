@echo off
setlocal

where java.exe >nul 2>&1 || goto :missing_tools
where mvn.cmd >nul 2>&1 || goto :missing_tools
where node.exe >nul 2>&1 || goto :missing_tools
where npm.cmd >nul 2>&1 || goto :missing_tools

if not exist "%~dp0frontend\node_modules\.bin\vite.cmd" (
    pushd "%~dp0frontend" || goto :failed
    call npm ci
    if errorlevel 1 (
        popd
        goto :failed
    )
    popd
)

if not defined TRAVELMATE_DEMO_ENABLED set "TRAVELMATE_DEMO_ENABLED=true"
if defined PORT if not defined TRAVELMATE_API_PROXY set "TRAVELMATE_API_PROXY=http://127.0.0.1:%PORT%"

start "TravelMate Backend" /D "%~dp0backend" powershell.exe -NoLogo -NoProfile -NoExit -Command ^
    "function Read-Password($prompt) { (New-Object Net.NetworkCredential('', (Read-Host $prompt -AsSecureString))).Password }; if ($env:TRAVELMATE_DEMO_ENABLED -eq 'true') { if (!$env:TRAVELMATE_DEMO_TRAVELER_PASSWORD) { $env:TRAVELMATE_DEMO_TRAVELER_PASSWORD = Read-Password 'Password for traveler@example.test' }; if (!$env:TRAVELMATE_DEMO_ADMIN_PASSWORD) { $env:TRAVELMATE_DEMO_ADMIN_PASSWORD = Read-Password 'Different password for admin@example.test' } }; & mvn.cmd spring-boot:run"
if errorlevel 1 goto :failed

start "TravelMate Frontend" /D "%~dp0frontend" "%ComSpec%" /d /k "npm run dev -- --strictPort"
if errorlevel 1 goto :failed

echo Open http://localhost:5173 when both services are ready.
echo Close the TravelMate Backend and Frontend windows to stop them.
exit /b 0

:missing_tools
echo Install JDK 21, Maven, and a supported Node.js version, then add them to PATH.
:failed
echo TravelMate could not start. Check the output above.
pause
exit /b 1
