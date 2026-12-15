#!/usr/bin/env bash
# Baut das Plugin und erzeugt die beiden Pakete unter release/:
#   MutationsArena-<version>.zip            – für den Server (Zip mit Jar, wie ChallengeMC)
#   MutationsArena-<version>-Lokaltest.zip  – Testserver zum Doppelklicken (lädt Paper selbst)
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
VER=$(python3 -c "import re;print(re.search(r'<artifactId>MutationsArena</artifactId>\s*<version>([^<]+)</version>',open('$ROOT/pom.xml').read()).group(1))")
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cp -r "$ROOT/pom.xml" "$ROOT/src" "$WORK/"
(cd "$WORK" && mvn -q -B package 2>&1 | grep -v '^Picked up' || true)
JAR="$WORK/target/MutationsArena-$VER.jar"
[ -f "$JAR" ] || { echo "Build fehlgeschlagen"; exit 1; }
OUT="$ROOT/release"; mkdir -p "$OUT"
rm -f "$OUT"/MutationsArena-*.zip

# 1) Server-Paket
mkdir -p "$WORK/server"; cp "$JAR" "$WORK/server/"
(cd "$WORK/server" && zip -q -X "$OUT/MutationsArena-$VER.zip" "MutationsArena-$VER.jar")

# 2) Lokaltest-Paket
L="$WORK/MutationsArena-Lokaltest"
mkdir -p "$L/plugins/MutationsArena"
cp "$ROOT/tools/release/lokaltest/"* "$L/"
cp "$JAR" "$L/plugins/"
# Standard-Config des Plugins mit aktivierter Lokaltest-Komfortfunktion
unzip -p "$JAR" config.yml > "$L/plugins/MutationsArena/config.yml"
python3 - "$L/plugins/MutationsArena/config.yml" <<'PY'
import re, sys
p = sys.argv[1]; s = open(p, encoding='utf-8').read()
s2 = re.sub(r'(lobby-beim-join:\s*)false', r'\1true', s)
open(p, 'w', encoding='utf-8').write(s2)
print('lobby-beim-join gesetzt' if s2 != s else 'Hinweis: lobby-beim-join nicht in config.yml gefunden')
PY
chmod +x "$L/start-mac-linux.sh"
(cd "$WORK" && zip -q -r -X "$OUT/MutationsArena-$VER-Lokaltest.zip" "MutationsArena-Lokaltest")
ls -la "$OUT"
