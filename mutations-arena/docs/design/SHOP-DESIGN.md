# Shop-Design (beschlossen) – Resource Pack + Plugin

Status: **vom Nutzer abgenommen** („sieht richtig geil aus“). Noch NICHT im Plugin umgesetzt.

- Abspielbarer Prototyp: https://claude.ai/artifact/MUgsFNvJgBUX5geUQJyc12#play-Shop (Seite „Shop“)
- Quelltext des Prototyps: `shop.dc.html`
- Gleiches Prinzip und gleicher Stil wie der Draft (`DRAFT-DESIGN.md`): eigener Menü-Hintergrund im
  Pixel-Stil, Pixelify-Schrift, dunkle Paneele mit Pixel-Fase.

## Aufbau
- Kopfzeile: „HÄNDLER“ + Runde/Phase, rechts großer **Goldzähler** mit Münze (zählt animiert).
- Links 7 Kategorie-Reiter mit Farbe und Original-Item: Waffen (#FF6B6B, Eisenschwert), Fernkampf
  (#5BD16B, Bogen), Rüstung (#4FD4FF, Eisenbrustpanzer), Verzauberung (#C58BFF, Buch), Verbrauch
  (#FFB13B, Goldapfel), Talismane (#FF7AD9, Herz des Meeres), Draft (#FFE14D, Netherstern).
- Mitte: Waren-Kacheln (2 Spalten): Original-Minecraft-Item, Name, Status („Stufe 2/5 · nächste: Eisen“,
  „Benötigt einen Bogen“, „Im Inventar: 3/6“), Preis mit Münze – gold = leistbar, rot = zu teuer,
  grün „MAX“/„AKTIV“. Gesperrte Waren abgedunkelt + Item grau.
- Rechts Details: Kategorie, großes Item (**das, was man als Nächstes bekommt**, z. B. Netherit-Schwert
  beim letzten Upgrade), Name inkl. Stufe, **Stufenleiter** mit Mini-Items (gekauft farbig, nächste
  pulsiert, Rest grau), Beschreibung, Warnung bei Voraussetzung, großer Knopf
  („KAUFEN · 250“, „UPGRADE → Eisen · 350“, „ZU WENIG GOLD“, „MAXIMAL“, „PLÄTZE VOLL“), „Verkaufen · +X“ (50 %).
- Unten „Deine Ausrüstung“: Waffen/Rüstung als echte Items (fehlend = grau), 3 Talisman-Plätze
  (leer gestrichelt), Liste der Verbrauchsgüter.

## Items
**Immer die Original-Minecraft-Items** (im Spiel sowieso; im Prototyp aus den Client-Texturen,
erzeugt mit `tools/design/item-sprite.py`): Material-Stufen bei Schwert/Axt/Rüstung, eingefärbte
Lederrüstung, Tränke/Giftpfeile in echter Effektfarbe, Blöcke (TNT, Eisenblock, Wolle) als 3D-Würfel,
Verzauberungen als verzaubertes Buch. Talismane: Ghast-Träne, Eisenblock, Feder, Quarz,
Schildkrötenschuppe, Seerose, Uhr, Sonnenblume.

## Bedienung (wie im Spiel möglich – Server kennt nur Klicks)
Klick auf Ware = auswählen (Details rechts), Kauf-Feld = kaufen, Shift-Klick auf Ware = sofort kaufen,
Verkaufen-Feld = verkaufen.

## Animation + Sounds (im Pack als .ogg, Namespace `mutationsarena:shop.*`)
- Kaufen: Münzen fliegen zum Goldzähler, Zähler läuft herunter, „−350“ schwebt hoch → `shop.coin` (Münzklimpern).
- Upgrade: neue Stufe in der Leiter leuchtet auf → `shop.upgrade` (Amboss-Klang + aufsteigend); letzte Stufe → `shop.max` (kleine Fanfare).
- Talisman: Platz füllt sich mit Pop → `shop.talisman` (magisches Glockenspiel).
- Zu wenig Gold / gesperrt: Detail-Panel wackelt, roter Rahmen → `shop.error` (Brummen).
- Verkaufen: `shop.sell` (absteigende Münzen) · Reiter: `shop.tab` · Auswahl: `shop.select`.
