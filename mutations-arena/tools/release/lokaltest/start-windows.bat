@echo off
chcp 65001 >nul
title MutationsArena - Lokaler Testserver
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
  echo [!] Java wurde nicht gefunden. Bitte Java 25 installieren: https://adoptium.net/de/temurin/releases/?version=25
  pause
  exit /b 1
)

if not exist paper.jar (
  echo Lade Paper 26.3 herunter ^(einmalig, ca. 55 MB^) ...
  curl -L -o paper.jar "https://fill-data.papermc.io/v1/objects/7b1ede07ecd07adea3b6fa1f6438a4e05c9ad7884306f9f91529e702be66c425/paper-26.3-277.jar"
  if errorlevel 1 (
    echo [!] Download fehlgeschlagen. Lade paper-26.3 selbst von https://papermc.io/downloads/paper und speichere sie hier als paper.jar
    pause
    exit /b 1
  )
)

findstr /c:"eula=true" eula.txt >nul 2>nul
if not errorlevel 1 goto eulaok
echo.
echo Minecraft-Server brauchen dein Einverstaendnis mit der Minecraft-EULA:
echo https://aka.ms/MinecraftEULA
set /p OK=Akzeptierst du die EULA? [j/n]: 
if /i not "%OK%"=="j" goto abbruch
echo eula=true> eula.txt
goto eulaok
:abbruch
echo Abgebrochen.
pause
exit /b 1
:eulaok

echo.
echo Server startet ... In Minecraft 26.3: Mehrspieler - Direktverbindung - localhost
echo Beim ersten Mal hier unten eintippen:  op DEIN_NAME
echo Stoppen mit:  stop
echo.
java -Xms2G -Xmx4G -jar paper.jar --nogui
pause
