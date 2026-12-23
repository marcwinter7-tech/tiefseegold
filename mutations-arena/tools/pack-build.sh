#!/usr/bin/env bash
# Baut das MutationsArena-Resource-Pack (Minecraft 26.3).
#   tools/pack-build.sh              -> Grafiken/Schrift neu erzeugen, prüfen, zippen
#   tools/pack-build.sh --sounds     -> zusätzlich Sounds aus den Prototypen neu rendern (Chromium/Playwright + ffmpeg)
#   tools/pack-build.sh --preview    -> zusätzlich Vorschaubilder nach docs/pack-preview/
# Ergebnis: src/main/resources/resourcepack.zip + src/main/resources/pack-glyphs.json
set -euo pipefail
export PYTHONDONTWRITEBYTECODE=1
cd "$(dirname "$0")/.."
ROOT="$(pwd)"
MC_VERSION=26.3
CACHE="${PACK_CACHE:-$HOME/.cache/mutationsarena-pack}/$MC_VERSION"
SOUNDS=0; PREVIEW=0
for a in "$@"; do
  case "$a" in
    --sounds) SOUNDS=1 ;;
    --preview) PREVIEW=1 ;;
    *) echo "unbekannte Option: $a"; exit 2 ;;
  esac
done

# 1) Client-Assets (nur gelesen: Schriftbitmaps, Itemtexturen) – einmalig laden und cachen
if [ ! -f "$CACHE/assets/minecraft/font/include/default.json" ]; then
  mkdir -p "$CACHE/dl" "$CACHE/assets"
  echo "Lade Minecraft $MC_VERSION Client (nur für Schrift-/Itemtexturen) ..."
  curl -sfL https://piston-meta.mojang.com/mc/game/version_manifest_v2.json -o "$CACHE/dl/manifest.json"
  VURL=$(python3 -I -c "import json,sys;m=json.load(open(sys.argv[1]));print([v['url'] for v in m['versions'] if v['id']==sys.argv[2]][0])" "$CACHE/dl/manifest.json" "$MC_VERSION")
  curl -sfL "$VURL" -o "$CACHE/dl/version.json"
  read -r CURL CSHA < <(python3 -I -c "import json,sys;d=json.load(open(sys.argv[1]))['downloads']['client'];print(d['url'],d['sha1'])" "$CACHE/dl/version.json")
  curl -sfL "$CURL" -o "$CACHE/dl/client.jar"
  echo "$CSHA  $CACHE/dl/client.jar" | sha1sum -c - >/dev/null
  (cd "$CACHE" && unzip -q -o dl/client.jar 'assets/minecraft/*' version.json)
fi
python3 -I -c "import json,sys;v=json.load(open(sys.argv[1]));p=v['pack_version'];print('Client', v['id'], 'resource format', p['resource_major'], p['resource_minor'])" "$CACHE/version.json"
ASSETS="$CACHE/assets/minecraft"

# 2) Sounds (optional neu rendern)
if [ "$SOUNDS" = 1 ]; then
  WAV="$(mktemp -d)"
  NODE_PATH="${NODE_PATH:-$(npm root -g 2>/dev/null)}:/opt/node-tools/node_modules" node tools/pack-src/render-sounds.js "$WAV"
  python3 -I tools/pack-src/build_sounds.py "$WAV" resourcepack
  rm -rf "$WAV"
  # Ablauf-Sounds aus echten Minecraft-Klängen gemischt (überschreibt die synthetischen Fassungen)
  python3 -I tools/pack-src/mc_sounds.py "$CACHE/version.json" "$CACHE/sounds" resourcepack
  # Lobby-Lieder aus Notenblock-Klängen
  MUSIK_CACHE="$CACHE/sounds" MC_VERSION_JSON="$CACHE/dl/version.json" python3 -I tools/musik/build.py
fi

# 3a) Szenenbilder für Göttlich/Glitch/Evolution (nur neu, wenn sich die Szene geändert hat)
CINE="$CACHE/cine-$(cat tools/pack-src/cine/*.js tools/pack-src/cine/cards.json tools/pack-src/cine/frame_*.png | sha1sum | cut -c1-12)"
if [ ! -f "$CINE/meta.json" ]; then
  NODE_PATH="${NODE_PATH:-$(npm root -g 2>/dev/null)}:/opt/node-tools/node_modules" node tools/pack-src/cine/render.js "$CINE"
fi

# 3b) Special-Arenen: Blöcke, Modelle, Himmel aus dem Entwurf (nur neu, wenn sich dort etwas geändert hat)
SPZ="$CACHE/spezial-$(cat tools/spezial/*.js tools/spezial/tex.png | sha1sum | cut -c1-12)"
if [ ! -f "$SPZ/fertig" ]; then
  export NODE_PATH="${NODE_PATH:-$(npm root -g 2>/dev/null)}:/opt/node-tools/node_modules"
  mkdir -p "$SPZ"
  SPZ_OUT="$SPZ" node tools/spezial/bake.js
  P=(); for a in ereignishorizont himmelswal mitternachtsexpress blutmond-kathedrale haende-des-titanen; do SPZ_OUT="$SPZ" node tools/spezial/sky.js $a & P+=($!); done
  for p in "${P[@]}"; do wait "$p"; done
  touch "$SPZ/fertig"
fi

# 3c) Special-Arenen als Film (tools/spezial2): je Karte Modelle, Himmel, Bewegungsspuren und Blöcke
SPZ2=()
export NODE_PATH="${NODE_PATH:-$(npm root -g 2>/dev/null)}:/opt/node-tools/node_modules"
for k in tools/spezial2/karten/*.js; do
  a=$(basename "$k" .js); [ -f "tools/spezial2/arena-$a.js" ] || [ -f "tools/spezial2/$a/arena-$a.js" ] || continue
  C="$CACHE/film-$a-$(cat tools/spezial2/{engine,base,tex,titles,film,seite,karte,bloecke}.js tools/spezial2/tex.png $(ls "tools/spezial2/arena-$a.js" tools/spezial2/$a/*.js tools/spezial2/$a/*.png 2>/dev/null) "$k" | sha1sum | cut -c1-12)"
  if [ ! -f "$C/fertig" ]; then mkdir -p "$C"; SPZ_OUT="$C/out" SPZ_RES="$C/res" node tools/spezial2/karte.js "$a"; touch "$C/fertig"; fi
  cp "$C/res/$a.film" "$C/res/$a"*.bin src/main/resources/spezial/
  SPZ2+=("$C/out")
done

node tools/spezial2/spalten.js src/main/resources/spezial

# 3) Grafiken, Schrift, Tooltips, Modelle, Glyphen-Tabelle
python3 -I tools/pack-src/gen_pack.py "$ASSETS" resourcepack src/main/resources/pack-glyphs.json "$CINE" "$SPZ" "${SPZ2[@]}"

# 4) Prüfen
python3 -I tools/pack-src/validate.py "$ASSETS" resourcepack src/main/resources/pack-glyphs.json
python3 -I tools/pack-src/draft_texts.py docs/MUTATIONEN.md src/main/resources/draft-texts.txt src/main/resources/pack-glyphs.json

# 5) Deterministisch zippen
OXI="$CACHE/../oxipng"; python3 -I -c "import oxipng" 2>/dev/null || [ -d "$OXI" ] || pip install -q --target "$OXI" pyoxipng >/dev/null 2>&1 || true
OXIPNG="$OXI" OXI_CACHE="$CACHE/oxi" python3 -I tools/pack-src/zip_pack.py resourcepack src/main/resources/resourcepack.zip

# 6) Vorschau
if [ "$PREVIEW" = 1 ]; then
  python3 -I tools/pack-src/preview.py "$ASSETS" resourcepack src/main/resources/pack-glyphs.json docs/pack-preview
fi
