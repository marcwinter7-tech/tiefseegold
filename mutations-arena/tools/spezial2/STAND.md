# Special-Arenen als Film – Stand und wie es weitergeht

Quelle ist der Entwurf (`arena-<id>.js` + `engine.js`). `node karte.js <id>` liest `karten/<id>.js` und schreibt Modelle, Himmel,
Bewegungsspuren (`<id>.film`) und begehbare Blöcke (`<id>.bin`). `tools/pack-build.sh` macht das für alle Dateien in `karten/`.

| Karte | Stand |
|---|---|
| krakensturm | fertig (Vorlage für die anderen) |
| kippstadt, phoenixhorst, albtraum-jahrmarkt, weltenbaum | Klänge fertig im Pack; es fehlen `karten/<id>.js`, Zeile in `SpecialDesign`, Ereignisse (`FilmEvent`), Dauerregel (`MapRule`), Symbole in `eventart.py`, `ArenaEvent.META`, `ArenaEffects` |

Pausiert auf Wunsch; Reihenfolge danach frei.

Gelernt beim Krakensturm
- Das Intro läuft samt Kamera auf `mass` (0,45) verkleinert: gleiches Bild, aber Fernes bleibt innerhalb der Himmelskugel (124 Blöcke).
- Was sich im Entwurf mit der Welt dreht (Meer), bekommt `auf: 1`: Ereignis-Bewegung wird auf die Ruhe-Bewegung gesetzt. Drehungen müssen in die Schleife passen (n · 2π / Schleifenlänge).
- Teile, die ein Ereignis nicht betrifft, mit `nur` auslassen, dann laufen sie ohne Sprung weiter.
- Kein Minecraft-Regen (`downfall` verdunkelt alles), Regen ist ein eigenes Modell (`quader`).
- Fester Glanz und Schaum in Wasser: Shader mit `tausch` anpassen.
- Nicht gleichmäßig skalierte Teile brauchen `seiten: false`.
- Besonderheiten: Kippstadt Kamerarolle und Ereignis mit gedrehter zweiter Bühne; Jahrmarkt Schleife 29 s; Weltenbaum Wachstum über uCut und Jahreszeiten-Texturen; Phönix viele Federn als Instanzen.
