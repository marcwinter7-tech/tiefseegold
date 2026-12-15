# Draft-Design (beschlossen) – Resource Pack + Plugin

Status: **vom Nutzer abgenommen** („perfekt“). Noch NICHT im Plugin umgesetzt – wird nach den
weiteren Design-Änderungen implementiert.

- Abspielbarer Prototyp (Claude-Artefakt): https://claude.ai/artifact/MUgsFNvJgBUX5geUQJyc12#play-Main
- Quelltext des Prototyps (Referenz für Animation, Farben, Klänge): `draft-variante-a.dc.html`
- Gewählt: **Variante A – Kartentisch** (eigenes Draft-Menü mit drei großen Karten).
  Variante B (schwebende Karten) und C (nur Tooltips) wurden verworfen.

## Aufbau des Menüs
- Eigener Menü-Hintergrund über das Kisten-Inventar (Bild-Glyphe einer Pack-Schrift im Menütitel,
  mit negativem Abstand), Kopfzeile „DRAFT n / 6 · Wähle eine Mutation“, Timer-Leiste (orange,
  ab 10 s rot, Ticken), drei große Karten nebeneinander, unten „Neu würfeln · 1 frei“ /
  „Token (400 Gold)“ und Statuszeile. Klickflächen = unsichtbare Items auf den Kartenfeldern.
- Karte (von oben): Seltenheits-Band „★★★ SELTEN“ zwischen zwei Linien · Bildfeld mit Symbol und
  radialem Leuchten · Name groß (Pixel-Schrift) · Aktiv/Passiv-Plakette · Beschreibung mit
  hervorgehobenen Zahlen (weiß, fett) · Knopf „WÄHLEN“/„GEWÄHLT“ in Seltenheitsfarbe.
- Rückseite: dunkel, Doppelrahmen, Rauten-Emblem.

## Seltenheiten (Farben bleiben)
| Stufe | Farbe | Rahmen |
|---|---|---|
| Gewöhnlich ★ | #C9CED6 | schlichter Metallrahmen (5 px) |
| Ungewöhnlich ★★ | #5BD16B | geschliffener grüner Verlauf (6 px) |
| Selten ★★★ | #4F8DFF | Stahlblau-Verlauf (7 px), Name mit Leuchtschatten |
| Episch ★★★★ | #B067FF | Amethyst-Verlauf (8 px), pulsierendes Bildfeld |
| Legendär ★★★★★ | #FFB13B | **umlaufender** Goldrand (drehender Kegelverlauf, 9 px), Lichtschimmer über dem Bild, Name in Gold-Verlauf |
| Mythisch ★★★★★★ | #FF3B6B | **umlaufender** Rot-Gold-Rand (10 px), Lichtschimmer, Name in Rot-Gold-Verlauf |

## Aktiv / Passiv – eindeutig erkennbar
- **Aktiv:** helle, gefüllte Plakette mit Blitz-Symbol „AKTIV“ + Plakette mit Uhr und Abklingzeit („22 s“).
- **Passiv:** gestrichelte Plakette mit Unendlich-Zeichen „PASSIV · wirkt immer“.

## Ablauf / Animation
1. Karten liegen verdeckt, decken sich nacheinander auf, **seltenste zuletzt**.
2. Ab **Episch** lädt die Rückseite vorher auf: Zittern, drehender Runenkreis, Leuchten in Stufenfarbe
   (Episch 0,7 s, Legendär 1,1 s, Mythisch 2,1 s). Beim Umdrehen ab Selten ein Lichtring (Burst).
3. **Mythisch:** ganzes Menü bebt, rote Vignette flackert, Blitze, „MYTHISCH“ knallt quer über den
   Bildschirm, dann Aufdecken.
4. Liegt Legendär/Mythisch offen: **drehende Lichtstrahlen füllen das ganze Menü**, weich zum Rand
   auslaufend, **hinter allen Karten**, mit Farbglühen (kein sichtbares Viereck!).
5. Wahl von Legendär/Mythisch: Vollbild-Einblendung (Strahlen, Lichtring, aufsteigende Funken,
   Name groß in Gold bzw. Rot-Gold, „Tester hat eine mythische Mutation gezogen!“), ca. 3,4 s,
   sichtbar für alle Spieler.
6. Nicht gewählte Karten werden abgedunkelt.

## Sounds (eigene Sounds im Pack, .ogg + sounds.json, Namespace z. B. `mutationsarena:draft.*`)
Im Prototyp per Web Audio erzeugt – für das Pack als .ogg rendern:
- `draft.flip` – kurzes Wusch beim Umdrehen.
- `draft.reveal.common` … `draft.reveal.mythic` – steigernd: Einzelton → Zweiklang → Arpeggio →
  schimmernder Lauf + Anschwellen → Pauke + Fanfare + Glocken → tiefer Einschlag + Krachen +
  dunkler Moll-Chor + Glocken (mit Hall).
- `draft.charge` (Episch/Legendär), `draft.charge.mythic` – aufsteigender Riser, bei Mythisch mit Herzschlag-Bässen.
- `draft.thunder` – Donner beim Mythisch-Intro.
- `draft.pick`, `draft.pick.epic` (Legendär/Mythisch: großer Klang erneut), `draft.tick` (letzte 10 s).

## Umsetzung (später)
- Pack: Schrift mit Menü-Hintergrund-Glyphen, Kartenrahmen je Seltenheit, Symbole, Sounds;
  Auslieferung beim Betreten wie bei ChallengeMC (Self-Host oder URL, SHA-1).
- Plugin: Draft-Menü auf das neue Layout umbauen, Aufdeck-Ablauf zeitlich steuern, Sounds und
  Vollbild-Einblendung (Titel/Bossbar-Glyphen) auslösen. Ohne Pack bleibt der Draft benutzbar.
