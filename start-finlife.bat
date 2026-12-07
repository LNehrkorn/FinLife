@echo off
setlocal
rem SickLIfe lokal starten: baut das Spiel aus diesem Ordner, startet es und oeffnet den Browser.
rem Braucht Java ab 17 (Java 21 und Node laedt der Build selbst).

set "URL=http://localhost:8765"
title SickLIfe

if not defined JAVA_HOME (
    where java >nul 2>nul || for /d %%J in ("%USERPROFILE%\.jdks\*") do set "JAVA_HOME=%%J"
)

echo Starte SickLIfe. Der erste Start dauert ein paar Minuten. Dieses Fenster schliessen beendet das Spiel.
start "" /b powershell -NoProfile -Command "for ($i = 0; $i -lt 600; $i++) { try { Invoke-WebRequest -UseBasicParsing '%URL%' | Out-Null; Start-Process '%URL%'; break } catch { Start-Sleep 1 } }"
cd /d "%~dp0backend" && call gradlew.bat desktop --quiet || goto :fail
exit /b 0

:fail
echo.
echo Da ist etwas schiefgelaufen. Die Meldung steht oben.
pause
exit /b 1
