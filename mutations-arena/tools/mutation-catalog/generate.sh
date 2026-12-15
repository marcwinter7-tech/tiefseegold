#!/usr/bin/env bash
# Erzeugt docs/MUTATIONEN.md aus dem Code. Nutzung: tools/mutation-catalog/generate.sh
set -euo pipefail
cd "$(dirname "$0")/../.."
CP="$(cat tools/classpath.txt)"
OUT="$(mktemp -d)"
SRC=src/main/java/de/marc/arena
javac -J-Xmx1g -nowarn -encoding UTF-8 --release 21 -cp "$CP" -d "$OUT" \
  $(find $SRC/api $SRC/mutation -name '*.java') tools/mutation-catalog/CatalogMain.java 2>&1 | grep -v '^Picked up' || true
java -cp "$OUT:$CP" CatalogMain docs/MUTATIONEN.md 2>&1 | grep -v '^Picked up'
rm -rf "$OUT"
