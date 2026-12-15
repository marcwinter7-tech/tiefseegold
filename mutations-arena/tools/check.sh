#!/usr/bin/env bash
# Kompiliert ein Paket isoliert gegen die API (und Stubs), ohne von halbfertiger Arbeit anderer abzuhängen.
# Nutzung: tools/check.sh arena|mutation|game|all     (Exit-Code 0 = fehlerfrei)
set -uo pipefail
cd "$(dirname "$0")/.."
PKG="${1:?arena|mutation|game|all}"
CP="$(cat tools/classpath.txt)"
OUT="$(mktemp -d)"
SRC=src/main/java/de/marc/arena
case "$PKG" in
  arena|mutation) FILES=$(find $SRC/api $SRC/$PKG -name '*.java') ;;
  game) FILES="$(find $SRC/api $SRC/game -name '*.java') $(find tools/stubs -name '*.java')" ;;
  all) FILES=$(find $SRC -name '*.java') ;;
  *) echo "unbekannt: $PKG"; exit 2 ;;
esac
JAVAC="${JAVAC:-$(ls -d /tmp/claude-0/s/882507340786/scratchpad/jdk25/jdk-*/bin/javac 2>/dev/null | head -1)}"; JAVAC="${JAVAC:-javac}"
"$JAVAC" -J-Xmx1g -Xmaxerrs 200 -nowarn -encoding UTF-8 --release 25 -cp "$CP" -d "$OUT" $FILES 2>&1 | grep -v '^Picked up'
STATUS=${PIPESTATUS[0]}
rm -rf "$OUT"
[ "$STATUS" -eq 0 ] && echo "OK ($PKG)" || echo "FEHLER ($PKG)"
exit "$STATUS"
