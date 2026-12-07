@echo off
setlocal
rem SickLIfe lokal spielen: holt den neuesten Stand, startet das Spiel und oeffnet den Browser.
rem Einmal auf den Desktop kopieren, danach einfach doppelklicken. Braucht Git und Java (ab 17).

set "REPO=%USERPROFILE%\FinLife"
set "URL=http://localhost:8765"
title SickLIfe

if exist "%REPO%\.git" (
    echo Hole den neuesten Stand ...
    git -C "%REPO%" pull --ff-only || echo Aktualisieren hat nicht geklappt, starte den vorhandenen Stand.
) else (
    echo Lade das Spiel herunter nach %REPO% ...
    git clone -b main https://github.com/lnehrkorn/finlife.git "%REPO%" || goto :fail
)

if not defined JAVA_HOME (
    where java >nul 2>nul || for /d %%J in ("%USERPROFILE%\.jdks\*") do set "JAVA_HOME=%%J"
)

echo Starte SickLIfe. Der erste Start dauert ein paar Minuten. Dieses Fenster schliessen beendet das Spiel.
start "" /b powershell -NoProfile -Command "for ($i = 0; $i -lt 600; $i++) { try { Invoke-WebRequest -UseBasicParsing '%URL%' | Out-Null; Start-Process '%URL%'; break } catch { Start-Sleep 1 } }"
cd /d "%REPO%\backend" && call gradlew.bat desktop --quiet || goto :fail
exit /b 0

:fail
echo.
echo Da ist etwas schiefgelaufen. Die Meldung steht oben.
pause
exit /b 1
