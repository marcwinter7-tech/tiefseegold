@echo off
chcp 65001 >nul
title MutationsArena - Lokaler Testserver
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
  echo [!] Java wurde nicht gefunden. Bitte Java 21 installieren: https://adoptium.net/de/temurin/releases/?version=21
  pause
  exit /b 1
)

if not exist paper.jar (
  echo Lade Paper 1.21.11 herunter ^(einmalig, ca. 55 MB^) ...
  curl -L -o paper.jar "https://fill-data.papermc.io/v1/objects/2b1e11c038d4ea44d7932c3bbd00c41b120f7e5b7824dd008fdc4dd18e5e8db1/paper-1.21.11-133.jar"
  if errorlevel 1 (
    echo [!] Download fehlgeschlagen. Lade paper-1.21.11 selbst von https://papermc.io/downloads/paper und speichere sie hier als paper.jar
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
echo Server startet ... In Minecraft 1.21.11: Mehrspieler - Direktverbindung - localhost
echo Beim ersten Mal hier unten eintippen:  op DEIN_NAME
echo Stoppen mit:  stop
echo.
java -Xms2G -Xmx4G -jar paper.jar --nogui
pause
