# MutationsArena – Resource Pack (Minecraft 26.3)

Quellen des Packs. Das fertige Pack (`src/main/resources/resourcepack.zip`) und die Glyphen-Tabelle
(`src/main/resources/pack-glyphs.json`) werden **erzeugt**, nicht von Hand bearbeitet. Schnittstelle zum
Plugin: `docs/PACK-CONTRACT.md`.

## Neu bauen

```bash
tools/pack-build.sh              # Grafiken + Schrift + Tooltips neu erzeugen, prüfen, zippen
tools/pack-build.sh --sounds     # zusätzlich Sounds aus den Prototypen neu rendern (Chromium/Playwright + ffmpeg)
tools/pack-build.sh --preview    # zusätzlich Vorschaubilder nach docs/pack-preview/
```

Der Build lädt einmalig den 26.3-Client von Mojang (nur gelesen: Schriftbitmaps, Item-/Blocktexturen,
`version.json`) nach `${PACK_CACHE:-~/.cache/mutationsarena-pack}/26.3/` (SHA-1 geprüft). Danach:
`gen_pack.py` (alle Bilder, `assets/minecraft/font/default.json`, Tooltips, Item-Modell, `pack-glyphs.json`)
→ `validate.py` (JSON gültig, Texturpfade vorhanden, Zellen ≤ 256 px, Höhe ≤ 256, ascent ≤ height, keine
doppelten Zeichen, alle Vertrags-Glyphen/-Zeilen/-Sounds/-Symbole vorhanden, keine fremden Vanilla-Dateien)
→ `zip_pack.py` (deterministisch: sortiert, Zeitstempel 1980-01-01, feste Rechte). Gleiche Quellen ergeben
die gleiche SHA-1.

Skripte unter `tools/pack-src/`: `px.py` (Pixel-Grafik), `style.py` (Farben/Rahmen der Prototypen),
`gen_draft.py`, `gen_shop.py`, `gen_hud.py`, `icons.py` (Item-Symbole), `mcfont.py` (Vanilla-Schrift,
Breiten wie Minecraft), `fontreg.py` (PUA-Vergabe, Provider, Tabelle), `render-sounds.js` +
`build_sounds.py`, `preview.py` (Vorschau + Referenz-Logik `TitleBuilder` fürs Plugin).

## Formatnummer

`pack.mcmeta`: `min_format = max_format = [97, 1]` – aus `version.json` des 26.3-Clients
(`pack_version.resource_major/minor` = 97/1). Der Build prüft das bei jedem Lauf.

## Was im Pack ist

| Pfad | Inhalt |
|---|---|
| `assets/minecraft/font/default.json` | **nur eigene Provider** (Bitmap-Glyphen, Leerzeichen, versetzte Alphabete, Item-Symbole). In 26.3 werden die `default.json` aller Packs zusammengeführt (`FontManager` sammelt den Resource-Stack, höhere Packs haben Vorrang) – Vanilla-Zeichen bleiben unverändert. Alle eigenen Zeichen liegen in U+E000–U+F8FF. |
| `assets/mutationsarena/textures/font/*.png` | Glyph-Bilder (eigene Grafik), `icons_derived.png` (abgeleitete Item-Symbole), `accented_small.png` (6 Umlaute für die halbe Schrift) |
| `assets/minecraft/textures/gui/sprites/hud/food_*.png` | transparent (Hungerleiste aus) |
| `assets/minecraft/textures/gui/sprites/boss_bar/red_*.png(.mcmeta)` | Feuerring-Leiste in Flammenoptik, 4 Animationsbilder (frametime 2) |
| `assets/mutationsarena/textures/gui/sprites/tooltip/rarity_0..5_*`, `shop_*` | Tooltip-Stile (nine-slice wie Vanilla: Hintergrund Rand 9, Rahmen Rand 10 `stretch_inner`). Legendär/Mythisch/Shop mit Leuchten im Außenrand und Eck-Rauten |
| `assets/mutationsarena/items/leer.json` | Item-Modell `mutationsarena:leer` = `minecraft:empty` (zeigt nichts) |
| `assets/mutationsarena/sounds.json` + `sounds/**.ogg` | 25 Sounds (Vorbis, mono, 44,1 kHz) |

Keine Vanilla-Sounds werden ersetzt; außer den oben genannten Sprites und der Schrift wird keine Vanilla-Datei
überschrieben (prüft `validate.py`).

## Positionsmodell (für das Plugin)

Vorschub eines Bitmap-Glyphs = `(int)(0.5 + rechteste deckende Spalte * height/Zellhöhe) + 1` – steht als
`advance` in der Tabelle (immer diesen Wert benutzen, nicht die Bildbreite). Vertikale Lage ist in `ascent`
eingebacken: Oberkante = Zeilenoberkante + 7 − ascent.

Jeder Eintrag in `glyphs` hat zusätzlich (nur ergänzt, Vertragsformat bleibt):
- `x` – linke Kante relativ zum **Anker**: bei `draft_bg`, `shop_bg`, Timer, Knöpfen, Detail-Glyphen = absolute
  GUI-x (Kiste, nach dem −8-Versatz); bei Karten-Glyphen (`card_*`, `pips_*`, `badge_*`, `rays_*`) relativ zu
  `layout.card_x[i]`; bei `shop_tab_*` relativ zu `layout.shop_tab_x[i]`; bei `shop_select_*`/`shop_mark_*`
  relativ zu `layout.shop_grid_x[c]`; HUD relativ zur Karten-x (`hud_mut_x0 + i*hud_mut_step`).
- `top` (Oberkante im Bezugssystem `ctx`), `ctx` (`menu` | `actionbar` | `title` | `bossbar`), `width`.
- `char` kann **mehrere Zeichen** enthalten (Glyph + Leerzeichen + Glyph …) – z. B. `rays_*` (4 Viertel à 256 px)
  und `title_rays_*`; einfach komplett anhängen, `advance` ist der Netto-Vorschub.

Bezugssysteme: `menu` = 6-Reihen-Kiste, Titel-Ursprung (8, 6), Grundlinie 13. `actionbar` = Zeilenoberkante
guiHeight−72, Glyphen relativ zur Bildschirmmitte (Zeile = Vorlauf R + Text + Glyphen, R = Breite hinter dem
Text, dann bleibt der Text mittig – siehe `preview.py`). `title` = Title (×4), Einheiten relativ zur Mitte.
`bossbar` = Name der Bossbar.

Referenz-Implementierung: `TitleBuilder` in `tools/pack-src/preview.py` (`glyph(name, anker)`,
`text(zeile, text, x, align)`, `icon(MATERIAL, x)`, Abstände aus Zweierpotenzen).

### Wichtige Hinweise
- **Schatten**: Actionbar und Title zeichnen Text mit Schatten → für Glyph-Komponenten `shadow_color` = 0
  setzen (Adventure `ShadowColor.none()`), sonst erscheint eine dunkle, um 1 Pixel (Title: 4 Pixel) versetzte
  Kopie. Menütitel haben keinen Schatten.
- **Items liegen über dem Titel**: `card_dim` dunkelt nur die Karte, nicht das echte Item im Slot – bei nicht
  gewählten Karten das Item entfernen oder durch `leer` ersetzen.
- Zeilen mit Oberkante < 5 im Menü sind unmöglich (ascent > height) – deshalb Goldzahl bei y 5.

## Glyphen und Lage

**Draft** (Karte i: `card_x` = 9 / 63 / 117, 50×94 ab y 14; Klick-Slots Spalten 3i..3i+2, Reihen 0..4 liegen
darauf; echtes Item: Slot 10 / 13 / 16 = Reihe 1, mittlere Spalte, im Bildfeld):
`draft_bg` (196×238 ab −10/−8, inkl. dunklem Spielerinventar), `card_back`, `card_back_charge_3/4/5`,
`card_frame_0..5`, `card_frame_4_a..d`, `card_frame_5_a..d` (Ring dreht + Schimmer wandert; 4 Bilder = 1 Periode),
`card_burst_2..5` (Ring 100×100 um die Kartenmitte), `card_selected` (inkl. Knopf „GEWÄHLT“), `card_dim`,
`badge_active`/`badge_passive` (y 82), `pips_1..6` (Sterne im Seltenheitsband, y 19), `rays_4/5` + `_a..d`
(512×512 um die Kartenmitte, weich auslaufend, füllt den Bildschirm, hinter die Karten setzen), `myth_flash`,
`myth_banner`, `timer_0..20` (x 120, ab Stufe ≤ 4 rot; Sekunden rechtsbündig bis x 117 mit Zeile `title`),
`reroll_on/off` (x 7, Reihe 5, Slots 45–48).
Zeilen: `card_name`/`card_name_2` (normal, y 63/72), `card_name_small`/`card_name_small_2` (halbe Größe,
y 64/70), `draft_status` (y 113, ab x 84), `title` (Vanilla-Breiten zum Messen).

**Shop**: `shop_bg`, `shop_tab_0..6` (Hervorhebung + Pfeil), `shop_glow_0..6` (Kategorie-Leuchten hinter dem
großen Item, Slot 16), `shop_select_0..3` (eine Variante je Warenreihe, da y nicht verschiebbar; `shop_select`
= Reihe 0), `shop_mark_poor_r` / `shop_mark_max_r` / `shop_mark_locked_r` (Zustandsmarken je Reihe),
`shop_buy`, `shop_buy_upgrade`, `shop_buy_locked`, `shop_buy_poor`, `shop_buy_max` (Slots 42–43),
`shop_sell_on/off` (Slot 44), `shop_flash_buy/error` (Detailfeld). Zeilen: `shop_gold` (rechtsbündig bis x 167,
y 5), `shop_title` / `shop_title_small` (Name im Detailfeld, y 56), `shop_sub`, `shop_sub_2` (klein), `shop_price`
(im Kaufen-Knopf, y 98).

**HUD** (Actionbar, rechts neben der Hotbar wie im Prototyp: x = Mitte + 94 + i·18, Oberkante guiHeight−54,
16×20): `mut_frame_0..5`, `mut_frame_4/5_a..d`, `mut_cd_0..8` (Abdunkelung von unten), `mut_ready`,
`mut_key_8/9`, Zeile `hud_cd` (Sekunden), `icons.<MATERIAL>` (147 Materialien = alle `icon()`-Materialien in
`src/main/java/de/marc/arena/mutation/`, per Skript ermittelt; 10 px hoch, x = Karte + 3). `boss_flame` für den
Bossbar-Namen. Title: `title_backdrop` (abdunkeln), `title_rays_4/5` + `_a..d` (Abdunkeln + Strahlen + Lichtring +
Funken + „★★★★★ LEGENDÄR ★★★★★“), `title_kill` (Totenkopf-Band „AUSGESCHALTET“; Name als Untertitel).

**Item-Symbole**: 97 Vanilla-Itemtexturen direkt referenziert (`minecraft:item/…png`, keine Kopie); 50 aus
Vanilla-Texturen abgeleitet (eingefärbte Ebenen, animierte Texturen → erstes Bild, Block-Items als
16×16-Würfel, Köpfe/Schild/Banner/Topf/Drachenei/Stäbe als Ersatzansicht). Quelle je Material:
`pack-glyphs.json` → `icon_source`.

## Sounds (`mutationsarena:<name>`)

Exakt aus den `Sfx`-Klassen der Prototypen gerendert (OfflineAudioContext in Chromium, fester Zufalls-Seed
für Hall/Rauschen → reproduzierbar), gemeinsame Normalisierung (lautester Sound −1 dBFS, Staffelung des
Prototyps bleibt), sehr leise Klicks auf mind. −10 dBFS angehoben, Stille am Ende abgeschnitten.
`draft.flip`, `draft.reveal.0..5`, `draft.charge.3/4/5` (0,7 / 1,1 / 2,1 s), `draft.thunder`, `draft.pick`,
`draft.tick`, `shop.coin`, `shop.upgrade`, `shop.max`, `shop.error`, `shop.sell`, `shop.talisman`, `shop.tab`,
`shop.select`, `hud.gold`, `hud.ring_alarm`. Zusätzlich `draft.pick.4` / `draft.pick.5` (Wahl Legendär/Mythisch
inkl. erneutem großen Klang, wie `pick(t, tier≥4)` im Prototyp).

## Abweichungen vom Vertrag
- `shop_select` kann vertikal nicht vom Plugin verschoben werden → `shop_select_0..3` (Reihe 1–4 der Waren).
- Kartennamen: Karten sind wegen des Slot-Rasters nur 50 px breit, fast alle Namen sind breiter als eine
  Zeile normaler Schrift → zusätzlich `card_name_2` und eine halbe Schrift (`card_name_small(_2)`, 2 Zeilen,
  ggf. mit Trennstrich). `card_name_big` entfällt.
- HUD-Karten sitzen wie im abgenommenen Prototyp rechts neben der Hotbar (über die Höhe der Hungerleiste).
- Zusätzlich (nur ergänzt): `shop_glow_*`, `shop_mark_*`, `title_backdrop`, `boss_flame`, Zeilen `shop_sub*`,
  `shop_price`, `draft_status`, `title`, `layout.icon_advance`.
