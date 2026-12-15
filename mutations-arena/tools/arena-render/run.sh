#!/usr/bin/env bash
# Exportiert alle Arenen offline und rendert Vorschaubilder nach docs/renders/.
# Nutzung: tools/arena-render/run.sh [id ...]      (ASSETS=<entpacktes Client-Jar> setzen)
set -euo pipefail
cd "$(dirname "$0")/../.."
SCRATCH="${SCRATCH:-/tmp/claude-0/s/882507340786/scratchpad/arena}"
ASSETS="${ASSETS:-$SCRATCH/assets}"
OUT="$SCRATCH/export"
CLS="$SCRATCH/classes"
rm -rf "$CLS"; mkdir -p "$CLS" "$OUT" docs/renders
# Nur das reine Bau-Paket + Exporter – ohne Bukkit im Klassenpfad (beweist, dass der Bau-Code serverfrei ist)
javac -nowarn -encoding UTF-8 --release 21 -d "$CLS" $(find src/main/java/de/marc/arena/arena/build -name '*.java') tools/arena-render/RenderExport.java 2>&1 | grep -v '^Picked up' || true
java -cp "$CLS" RenderExport "$OUT" "$@" 2>&1 | grep -v '^Picked up'
python3 -I tools/arena-render/validate.py "$ASSETS" "$OUT/states.txt" || true
for f in "$OUT"/*.txt; do
  id=$(basename "$f" .txt)
  [ "$id" = "states" ] && continue
  if [ $# -gt 0 ] && [[ ! " $* " =~ " $id " ]]; then continue; fi
  python3 -I tools/arena-render/render.py "$ASSETS" "$f" "docs/renders/$id.png" &
  python3 -I tools/arena-render/render.py "$ASSETS" "$f" "$SCRATCH/debug_$id.png" --debug --views=top &
done
wait
