#!/usr/bin/env bash
# MutationsArena – Lokaler Testserver (macOS / Linux)
cd "$(dirname "$0")"

if ! command -v java >/dev/null 2>&1; then
  echo "[!] Java wurde nicht gefunden. Bitte Java 25 installieren: https://adoptium.net/de/temurin/releases/?version=25"
  exit 1
fi

if [ ! -f paper.jar ]; then
  echo "Lade Paper 26.3 herunter (einmalig, ca. 55 MB) ..."
  curl -L -o paper.jar "https://fill-data.papermc.io/v1/objects/7b1ede07ecd07adea3b6fa1f6438a4e05c9ad7884306f9f91529e702be66c425/paper-26.3-277.jar" || {
    echo "[!] Download fehlgeschlagen. Lade paper-26.3 selbst von https://papermc.io/downloads/paper und speichere sie hier als paper.jar"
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
echo "Server startet ... In Minecraft 26.3: Mehrspieler → Direktverbindung → localhost"
echo "Beim ersten Mal hier unten eintippen:  op DEIN_NAME"
echo "Stoppen mit:  stop"
echo
java -Xms2G -Xmx4G -jar paper.jar --nogui
