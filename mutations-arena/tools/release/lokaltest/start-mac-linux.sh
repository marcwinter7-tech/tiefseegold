#!/usr/bin/env bash
# MutationsArena – Lokaler Testserver (macOS / Linux)
cd "$(dirname "$0")"

if ! command -v java >/dev/null 2>&1; then
  echo "[!] Java wurde nicht gefunden. Bitte Java 21 installieren: https://adoptium.net/de/temurin/releases/?version=21"
  exit 1
fi

if [ ! -f paper.jar ]; then
  echo "Lade Paper 1.21.11 herunter (einmalig, ca. 55 MB) ..."
  curl -L -o paper.jar "https://fill-data.papermc.io/v1/objects/2b1e11c038d4ea44d7932c3bbd00c41b120f7e5b7824dd008fdc4dd18e5e8db1/paper-1.21.11-133.jar" || {
    echo "[!] Download fehlgeschlagen. Lade paper-1.21.11 selbst von https://papermc.io/downloads/paper und speichere sie hier als paper.jar"
    exit 1
  }
fi

if ! grep -q "eula=true" eula.txt 2>/dev/null; then
  echo
  echo "Minecraft-Server brauchen dein Einverständnis mit der Minecraft-EULA:"
  echo "https://aka.ms/MinecraftEULA"
  read -r -p "Akzeptierst du die EULA? [j/n]: " OK
  if [ "$OK" != "j" ] && [ "$OK" != "J" ]; then echo "Abgebrochen."; exit 1; fi
  echo "eula=true" > eula.txt
fi

echo
echo "Server startet ... In Minecraft 1.21.11: Mehrspieler → Direktverbindung → localhost"
echo "Beim ersten Mal hier unten eintippen:  op DEIN_NAME"
echo "Stoppen mit:  stop"
echo
java -Xms2G -Xmx4G -jar paper.jar --nogui
