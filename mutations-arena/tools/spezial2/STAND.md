# Special-Arenen als Film – Stand und wie es weitergeht

Quelle ist der Entwurf (`arena-<id>.js` + `engine.js`). `node karte.js <id>` liest `karten/<id>.js` und schreibt Modelle, Himmel,
Bewegungsspuren (`<id>.film`) und begehbare Blöcke (`<id>.bin`). `tools/pack-build.sh` macht das für alle Dateien in `karten/`.

| Karte | Stand |
|---|---|
| krakensturm | fertig (Vorlage für die anderen) |
| phoenixhorst | fertig. Nest bis Radius 62 = echte Blöcke, Vogel = 63 starre Federgruppen (`verbund`), Lavasee = Vanilla-Lava mit treibender Kruste; Pegel in `karten/phoenixhorst.js` und `PhoenixRule` gleich halten. Intro kalt/warm = zwei Modellsätze (`licht: 'kachel'`). Wiedergeburt läuft über `MapRule.rescue`. |
| albtraum-jahrmarkt | fertig: Glücksrad (sechs Felder), entgleister Zug, dunkle Buden, Karussell nimmt mit |
| kippstadt | fertig: Kippen auf die zweite Bühne und zurück, letzte Straßenbahn, Randstraßen klappen hoch |
| weltenbaum | in Arbeit |
| kippstadt | in Arbeit |
| weltenbaum | fertig. Baumscheibe, Seitenäste und Stamm von y -10 bis 44 = echte Blöcke, Rest Modelle. Im Intro wächst der Stamm in 18 Scheiben, dunkle Deckel (`deckel`) verdecken den hohlen Kern. Die Wurzeln des Wurzelgriffs stehen als echte Blöcke in `weltenbaum_wurzeln.bin` (`K.danach`). Jahreszeiten tauschen den Himmel (`himmelwechsel`). `TreeRule` lässt den Rand ab 25 s in vier Ringen abbrechen. |

## Auftrag für die Nacht (23.12.)

Reihenfolge und Wünsche des Nutzers; Erledigtes hier abhaken, nach jeder Karte committen und pushen:
- [x] **Krakensturm**: Meer im Intro vor dem Strudel sichtbar in Bewegung (Strudel selbst unverändert), Schiff schaukelt mit; Deck voller (richtige Kanonen, Kisten, Fässer, Seile …), Kampffläche frei lassen; gebrochener Mast steht fest auf dem Deck statt auf Slabs; Treppen enden oben und unten sauber. Sonst nichts ändern.
- [x] **Phönixhorst**, [x] **Kippstadt**, [x] **Albtraum-Jahrmarkt**, [x] **Weltenbaum** ins Spiel (Entwurf = `arena-<id>.js`, Zeiten in `INGAME-PLAN.md`).
- [x] **Neonfall** ins Spiel (Entwurf = `neonfall/`, eigene erweiterte Engine). Gleiches Prinzip, aber das Ereignis Systemabsturz (`hack`) behält den blau-roten Gitter-Look des Entwurfs.
- [x] 3 Dateien schicken: Lokaltest-Zip, Server-Zip, resourcepack.zip.

Für alle: begehbare Teile echte Blöcke mit normalen Texturen, im echten Client testen (Intro, beide/alle Ereignisse, Admin-Tool), soll richtig stark aussehen.

Gelernt beim Krakensturm
- **Wunsch: normale Minecraft-Texturen für alles, worauf man kämpft** (gilt auch für die vier pausierten Karten). Begehbare Teile im Kampf nur als echte Blöcke, keine gebackene Hülle darüber; ihr Modell bekommt `nur: ['intro']`. Modelle mit `natur: 1.05` und `den: 16` backen (Blocktextur ohne Szenenlicht), dazu unsichtbare Lichtblöcke in `SpecialDesign`.
- Das Intro läuft samt Kamera auf `mass` (0,45) verkleinert: gleiches Bild, aber Fernes bleibt innerhalb der Himmelskugel (124 Blöcke).
- Was sich im Entwurf mit der Welt dreht (Meer), bekommt `auf: 1`: Ereignis-Bewegung wird auf die Ruhe-Bewegung gesetzt. Drehungen müssen in die Schleife passen (n · 2π / Schleifenlänge).
- Teile, die ein Ereignis nicht betrifft, mit `nur` auslassen, dann laufen sie ohne Sprung weiter.
- Kein Minecraft-Regen (`downfall` verdunkelt alles), Regen ist ein eigenes Modell (`quader`).
- Fester Glanz und Schaum in Wasser: Shader mit `tausch` anpassen.
- Nicht gleichmäßig skalierte Teile brauchen `seiten: false`.
- Besonderheiten: Kippstadt Kamerarolle und Ereignis mit gedrehter zweiter Bühne; Jahrmarkt Schleife 29 s; Weltenbaum Wachstum über uCut und Jahreszeiten-Texturen; Phönix viele Federn als Instanzen.

Albtraum-Jahrmarkt
- Schleife 58 s (zwei Runden des Zugs), alle Drehungen sind Vielfache davon. `varianten` in `karten/*.js` = Spielarten eines Ereignisses (Feld des Glücksrads; 28 Startstellen des Zugs, damit er ohne Sprung aus seiner laufenden Runde entgleist), gespeichert werden nur abweichende Teile.
- Türklappe und Kisten sind echte Blöcke und werden nur im Ereignis gegen das Modell getauscht (`FairEvent.Swap`, setzt am Ende niemanden in einen Block). Wagen-Orte liest der Server aus dem Film (`SpecialScene.spot`).
- Dunkle Bude: gleiche Formel in Entwurf (`mod(t/7.25 - i, 8)`) und `FairRule`; Reihenfolge und Orte der Buden stehen in beiden.

Kippstadt
- Die obere Stadt steht als echte Blöcke noch einmal aufrecht bei y=115 (`HOCH`); beim Kippen wechseln Modelle, Himmel und Spieler im Lichtblitz dorthin (`SpecialScene.flip`/`over`, Kopffelder `buehne`, `hoch`, `hgt`). Modelle für die gedrehte Bühne werden extra gebacken (`kopfueber: 1`), weil Item-Licht Flächen nach unten abdunkelt.
- Normale Arenen stehen bei y=100 im selben Slot: Reste davon (Absturz beim Bauen) räumt `ArenaManager.leftovers` vor dem ersten Bau weg.
- `abend` in der Karte = zweiter Himmel nur fürs Intro bis zur genannten Sekunde.
- `frei: [Höhe, Rest, Welthöhe]` an einem Teil: auf der Kampffläche unter dieser Höhe nur Rest-Größe (0 = weg), damit Teilchen niemandem vor dem Gesicht schweben. Gilt nicht im Intro.
- `evlicht: 13` an losen Dingen: gleiche Helligkeit wie der echte Block, gegen den im Ereignis getauscht wird.
- Wer auf Zug oder Bahn mitfährt (sitzt auf einem ItemDisplay), bekommt keinen Randschaden und keine Randwarnung.
