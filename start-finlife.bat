@echo off
setlocal
rem SickLIfe lokal starten: baut das Spiel aus diesem Ordner, startet es und oeffnet den Browser.
rem Braucht Java ab 17 (Java 21 und Node laedt der Build selbst).

set "URL=http://localhost:8765"
title SickLIfe

if not defined JAVA_HOME (
    where java >nul 2>nul || for /d %%J in ("%USERPROFILE%\.jdks\*") do set "JAVA_HOME=%%J"
)

rem Laeuft das Spiel schon, nur den Browser oeffnen: ein zweiter Start scheitert am belegten Port und an der Datenbank.
powershell -NoProfile -Command "try { Invoke-WebRequest -UseBasicParsing '%URL%' -TimeoutSec 2 | Out-Null; exit 0 } catch { exit 1 }" && (start "" "%URL%" & exit /b 0)

echo Starte SickLIfe. Der erste Start dauert ein paar Minuten. Dieses Fenster schliessen beendet das Spiel.
start "" /b powershell -NoProfile -Command "for ($i = 0; $i -lt 600; $i++) { try { Invoke-WebRequest -UseBasicParsing '%URL%' | Out-Null; Start-Process '%URL%'; break } catch { Start-Sleep 1 } }"
cd /d "%~dp0backend" && call "%~dp0backend\gradlew.bat" desktop --quiet || goto :fail
exit /b 0

:fail
echo.
echo Da ist etwas schiefgelaufen. Die Meldung steht oben.
pause
exit /b 1
