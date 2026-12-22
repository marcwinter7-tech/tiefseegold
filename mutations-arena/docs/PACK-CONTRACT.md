# Resource Pack ↔ Plugin – Vertrag (verbindlich für Pack- und Plugin-Agent)

Ziel: Die abgenommenen Designs (`docs/design/DRAFT-DESIGN.md`, `SHOP-DESIGN.md`, `HUD-DESIGN.md` + die
abspielbaren Prototypen `*.dc.html` daneben) so nah wie in Minecraft 26.3 möglich umsetzen.
Minecraft/Paper **26.3**, Java 25. Sprache im Spiel: Deutsch.

## 1. Dateien und Build
- Pack-Quellen: `resourcepack/` (eigene Dateien des Packs, inkl. `pack.mcmeta`, `pack.png`).
- `tools/pack-build.sh` (Pack-Agent) erzeugt:
  - `src/main/resources/resourcepack.zip` – das fertige Pack (deterministisch gezippt),
  - `src/main/resources/pack-glyphs.json` – die Glyphen-Tabelle (siehe 3), die das Plugin zur Laufzeit liest.
- Das Plugin liefert das Pack aus seiner Jar aus (siehe 5). Keine weiteren Laufzeit-Abhängigkeiten.

## 2. Grundtechnik
- **Alle Bild-Glyphen liegen in der Standardschrift** `assets/minecraft/font/default.json` (Provider werden mit
  Vanilla zusammengeführt) im Privatbereich U+E000–U+F8FF. Grund: Paper 26.3 kann Menütitel ohne Neuöffnen nur
  über `InventoryView#setTitle(String)` (Legacy-String, keine Schriftwahl) ändern – so funktionieren Animationen.
- **Titel immer mit `§f` beginnen** (sonst werden Glyphen grau eingefärbt). Danach Glyphen + Leerzeichen-Glyphen.
- **Horizontale Position** über Leerzeichen-Glyphen (Provider `space`), **vertikale Position** ist in der
  `ascent` jedes Glyphs eingebacken. Vorschub eines Bitmap-Glyphs = Bildbreite + 1 (steht in der Tabelle).
- Bezugspunkt: Menütitel-Ursprung = GUI-Pixel (8, 6) einer 6-Reihen-Kiste (176×222 px), Grundlinie y = 13.
  Ein Glyph mit `ascent = 13 − y` beginnt an GUI-Zeile y. Das Plugin verschiebt zuerst um −8, dann ist x = 0 der
  linke GUI-Rand. Glyphen dürfen über den GUI-Rand hinausragen (größere, schönere Karten als die Kiste).
- **Text an festen Zeilen** (z. B. Kartenname): „versetzte Alphabete“ – Kopien der Vanilla-Schriftbitmaps
  (`minecraft:font/ascii.png` usw.) mit anderer `ascent`, auf eigene PUA-Zeichen gemappt. Das Plugin übersetzt
  jeden Buchstaben über die Tabelle (`lines.<name>.map`) und zentriert über `lines.<name>.width`.
- Sounds: eigener Namensraum `mutationsarena`, `assets/mutationsarena/sounds.json` + `.ogg`.
- Tooltip-Stile: `assets/mutationsarena/textures/gui/sprites/tooltip/<stil>_background.png` / `_frame.png`
  (+ `.mcmeta` mit nine-slice), im Plugin per `ItemMeta#setTooltipStyle(NamespacedKey)`.
- Unsichtbares Klick-Item: Item-Modell `mutationsarena:leer` (`ItemMeta#setItemModel`), zeigt nichts.

## 3. `pack-glyphs.json` (Pack-Agent schreibt, Plugin liest)
```json
{
  "space":  { "-128": "", ..., "-1": "\uF8..", "1": "...", ..., "128": "..." },
  "glyphs": { "<name>": { "char": "", "advance": 177 } },
  "lines":  { "<name>": { "map": { "A": "", ... }, "width": { "A": 6, ... }, "default_width": 6 } },
  "icons":  { "FEATHER": "", ... },
  "layout": { "<schlüssel>": <zahl oder liste> }
}
```
Das Plugin setzt Abstände beliebiger Breite aus den Zweierpotenzen in `space` zusammen.
Fehlt ein Name, muss das Plugin ohne Absturz weiterlaufen (Element weglassen).

### Pflicht-Glyphen (Namen exakt so)
Draft (6-Reihen-Kiste, 54 Slots; Karte i belegt Spalten 3i..3i+2 in Reihen 0..4, Reihe 5 = Leiste):
- `draft_bg` – Kartenfenster und breites Textfeld (304 px) in einem Bild; `draft_bar_0..2` – Farbstreifen am Kartentext (weiß, wird eingefärbt).
- `card_back`, `card_back_charge_3`, `card_back_charge_4`, `card_back_charge_5` (Rückseite, aufgeladen je Farbe).
- `card_frame_0` … `card_frame_5` (Vorderseite je Seltenheit, inkl. Bildfeld, Seltenheitsband, Name-Feld).
- `card_frame_4_a`…`card_frame_4_d`, `card_frame_5_a`…`card_frame_5_d` – 4 Bilder des umlaufenden Randes (Animation).
- `card_glow_4` … `card_glow_10` (sanftes Leuchten hinter der besten Karte), `card_selected` (heller Auswahlrand), `card_dim` (Abdunkeln).
- `pips_1` … `pips_11` (Sterne/Zeichen je Seltenheit). Zeilen `card_name(_2)`, `card_name_mid`, `card_kind`, `draft_head`, `draft_n0..2` (Name), `draft_t0..2_0/1` (Beschreibung).
- `timer_0` … `timer_34` (Zeitleiste über die ganze Breite, letztes Fünftel rot), `reroll_on`, `reroll_off`.
Shop (6-Reihen-Kiste): Reihe 0 Spalten 0–6 = 7 Kategorien, Spalte 8 = Gold; Reihen 1–4 Spalten 0–5 = Waren
(24 Felder); Spalten 6–8 Reihen 1–3 = Detailfeld (Spalte 7 Reihe 1 = großes Item), Reihe 4 Spalten 6–7 = Kaufen,
Spalte 8 = Verkaufen; Reihe 5 = Ausrüstung (0 Waffe, 1 Fernkampf, 2–5 Rüstung, 6–8 Talismane).
- `shop_bg`, `shop_tab_0` … `shop_tab_6` (Hervorhebung des gewählten Reiters in Kategoriefarbe),
  `shop_select` (Rahmen um die gewählte Ware; Plugin positioniert ihn über `layout.shop_grid_x/y`),
  `shop_buy`, `shop_buy_upgrade`, `shop_buy_locked`, `shop_buy_poor`, `shop_buy_max`, `shop_sell_on`, `shop_sell_off`,
  `shop_flash_buy`, `shop_flash_error` (kurzes Aufblitzen des Detailfelds).
HUD:
- `mut_frame_0` … `mut_frame_5` (+ `mut_frame_4_a`…`_d`, `mut_frame_5_a`…`_d`), `mut_cd_0` … `mut_cd_8`
  (Abklingzeit-Abdunkelung in 9 Stufen), `mut_ready` (Aufblitzen), `mut_key_8`, `mut_key_9`.
  Diese Glyphen sitzen vertikal auf der Höhe der (ausgeblendeten) Hungerleiste, wenn sie in der **Actionbar**
  stehen; `layout.hud_mut_x0` = horizontaler Start relativ zur Bildschirmmitte.
- `icons.<MATERIAL>` – Item-Symbol (Vanilla-Itemtextur, 8–10 px hoch) für **jedes** `icon()`-Material, das in
  `src/main/java/de/marc/arena/mutation/` vorkommt, auf derselben HUD-Zeile.
- `title_rays_4`, `title_rays_5` (Strahlen für die Vollbild-Einblendung per Title), `title_kill` (Totenkopf-Banner).
Text-Zeilen (`lines`): `card_name` (Name auf der Karte), `card_name_big` (optional), `hud_cd` (Sekundenzahl auf
den Mutationskarten), `shop_gold` (Goldzahl oben rechts im Shop), `shop_title` (optional).
`layout`: `card_x` (Liste der 3 linken Kartenränder, GUI-x), `card_w`, `shop_tab_x` (Liste), `shop_grid_x`,
`shop_grid_y` (Listen), `shop_gold_x`, `hud_mut_x0`, `hud_mut_step` usw. – alles, was das Plugin zum Platzieren braucht.

## 4. Sounds (`mutationsarena:<name>`) – exakt aus den Prototypen gerendert
`draft.flip`, `draft.reveal.0` … `draft.reveal.5`, `draft.charge.3`, `draft.charge.4`, `draft.charge.5`,
`draft.thunder`, `draft.pick`, `draft.tick`, `shop.coin`, `shop.upgrade`, `shop.max`, `shop.error`, `shop.sell`,
`shop.talisman`, `shop.tab`, `shop.select`, `hud.gold`, `hud.ring_alarm`.
**Vanilla-Sounds werden nicht ersetzt.** Fähigkeiten/Kampf nutzen Vanilla-Sound-Keys (siehe HUD-DESIGN.md).

## 5. Auslieferung (Plugin)
- Das Pack wird **nur Spielern in MutationsArena** geschickt (beim Betreten der Arena-Welt/Lobby bzw. Matchstart)
  und beim Verlassen (`/arena verlassen`, Matchende-Rückkehr) wieder entfernt (`removeResourcePacks(UUID)`), damit
  ChallengeMC auf demselben Server unverändert bleibt (z. B. Hungerleiste!). Feste Pack-UUID.
- config: `resourcepack.enabled` (true), `resourcepack.mode` (`self-host` | `url`), `resourcepack.port` (8165),
  `resourcepack.host` (leer = automatisch / Server-IP), `resourcepack.url` (für Upload z. B. auf eigenen Webspace),
  `resourcepack.required` (false), Hinweistext. SHA-1 wird aus der eingebetteten Zip berechnet.
- Lehnt ein Spieler ab oder fehlt das Pack, funktioniert alles mit der bisherigen Optik weiter.

## 6. Pack-Format / Kompatibilität
`pack.mcmeta` für Minecraft 26.3 (Formatnummer aus `version.json` des Clients ablesen), Beschreibung
„MutationsArena“. Nur Dateien, die das Pack wirklich braucht. Food-Symbole der HUD (`gui/sprites/hud/food_*`)
werden transparent (Hunger ist im Match aus) – deshalb Pack nur in MutationsArena aktiv.
Die Bossbar-Texturen `boss_bar/red_background|red_progress` werden zur Feuerring-Leiste; das Plugin nutzt
`BarColor.RED` nur für den Feuerring. `blue_*` ist unsichtbar: `BarColor.BLUE` trägt nur die Event-Meldung
(`ev_big_<id>`, `ev_small_<id>`, `ev_fill_*`), die im Namen der Leiste gezeichnet wird.
