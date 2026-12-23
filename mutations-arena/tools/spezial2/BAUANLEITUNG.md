# Eine Special-Arena aus dem Entwurf ins Spiel bringen

Vorlage: Krakensturm (`karten/krakensturm.js`, `KrakenEvent.java`, `KrakenRule.java`, Zeilen in `SpecialDesign`, `ArenaEffects`, `ArenaEvent.META`, `MapRule`, `tools/pack-src/eventart.py`). Erst `STAND.md` und diese Dateien lesen, dann `seite.js`/`karte.js`/`bloecke.js` (Werkzeug) überfliegen.

## Was der Nutzer will
- Genau der abgenommene Entwurf (`arena-<id>.js`): gleiche Kulisse, gleiches Intro, gleiche Ereignisse, gleicher Ton. „Es soll einfach geil aussehen.“
- **Alles, worauf man kämpft oder was nah am Spielfeld steht, sind echte Minecraft-Blöcke mit normalen Texturen.** Deren Modell gibt es nur im Intro (`nur:['intro']`), gebacken mit `den:16, natur:1.05`. Nichts Gebackenes über echten Blöcken. Ferne Kulisse und Wesen dürfen ihr Entwurfslicht behalten.
- Kritik am Kraken, gilt überall: nichts darf „in der Luft schweben“ (Stützen, Masten, Lampen brauchen Halt), keine sinnlosen Stufen darunter, Treppen enden oben und unten bündig, die Kampffläche darf nicht leer wirken (stimmige Ausstattung, aber Platz zum Kämpfen und freie Spawns), Bewegtes (Wasser, Lava …) steht nie still.
- Intros ruckeln nicht, nichts überlappt oder flackert, Bewegungen scharf und flüssig. Ereignis-Meldung nur klein oben (`present`, gibt es schon). Vanilla-Klänge nicht verändern. Köpfe sparsam. Deutsch, einfache Wörter.
- Regeln unverändert: 8 % je Runde, sicher bei Matchball, sonst nur im Admin-Tool.

## Ablauf
1. `node film.js <id>` (oder `liste_<id>.txt`) zeigt die Netze. Backen zum Probieren: `NODE_PATH="$(npm root -g):/opt/node-tools/node_modules" SPZ_OUT=<tmp>/out SPZ_RES=<tmp>/res node tools/spezial2/karte.js <id> [nur=modell,modell]`. `DISPLAY` darf dabei NICHT gesetzt sein (sonst kein WebGL).
2. `karten/<id>.js` schreiben: Modelle, Teile, Himmel, Blöcke. Ausgabe nennt sichtbare Teile und Ziele je Sekunde.
3. Java: Zeile in `SpecialDesign.all()` (samt Lichtblöcken wie `shipLight`), Ereignisse als `FilmEvent`, Dauerregel als `MapRule`, `META`, `ArenaEffects` (beide Stellen), `eventart.py` (Symbol, Kurztext). Ereignis-Ids und Tonnamen sind schon festgelegt (`resourcepack/.../sounds/spezial/<id_mit_unterstrich>_<ereignis>.ogg`, prüfen, ob sie in `sounds.json` stehen).
4. Testlauf im echten Client (unten), Bilder wirklich ansehen, nachbessern, bis es gut ist. Entwurf zum Vergleich: `/tmp/claude-0/s/882507340786/scratchpad/spezial2/dev/s_<id>_<zeit>.jpg` (Intro) und `s_<id>_<ereignis>-<zeit>.jpg`; neue Entwurfsbilder mit `dev/shot.js`.

## Budget (sonst ruckelt es)
Je Karte höchstens rund 4 Mio. Texturpixel und **3 MB im Pack** (das ganze Zip muss unter 95 MB bleiben, jetzt 78 MB, fünf Karten kommen dazu), Ruhe ≤ 350 sichtbare Teile und ≤ 900 Ziele/s, Ereignisse und Intro ≤ 900 Teile und ≤ 2000 Ziele/s. Viele Instanzen (Federn, Funken, Blätter): bündeln (`buendel`), nur jede n-te, `tol` erhöhen.

## Gelernt
- Wände und Fernes nie nach Augenmaß: im Client prüfen. Himmelskugel hat Radius 124; das Intro läuft um 0,45 verkleinert.
- Dauerschleife: Drehungen müssen in `schleife` passen (n · 2π / Länge). Teile, die das Ereignis nicht betrifft, mit `nur` weglassen, sonst springen sie. Mit der Welt Drehendes: `auf: 1`.
- Durchsichtige Flächen verdecken andere durchsichtige: Löcher vermeiden, Flächen aufteilen.
- Nicht gleichmäßig skalierte oder schräge Teile: `seiten: false`. Fester Glanz: mit `tausch` aus dem Schattierer nehmen.
- Kämpfer-Figuren des Entwurfs nicht mitnehmen. Kein Minecraft-Regen.
- `bloecke.eigen` bildet Entwurfsblöcke auf echte Zustände ab, `bloecke.extra` ergänzt echte Blöcke (fehlen dann im Intro-Modell). Blöcke im Spiel kontrollieren: falsche Form fällt sonst nicht auf.
- Neue Zusatzformen für den Entwurf: `Object.assign(SHAPE, …)` in der Szene (siehe Krakensturm: Klapptüren, Knöpfe).

## Testserver (nur EINER, deshalb Sperre)
S=/tmp/claude-0/s/882507340786/scratchpad
- `bash $S/mcscripts/karte_test.sh <repo-ordner> <befehl…>` nimmt die Sperre, spielt den Stand aus diesem Ordner auf den Testserver, startet den Client und führt dann den Befehl aus; danach ist die Sperre frei. Das Pack muss vorher gebaut sein: `env -u DISPLAY PACK_CACHE=$S/packcache bash tools/pack-build.sh > <log> 2>&1` (im Hintergrund, 2–3 min).
- Lange Läufe im Hintergrund starten und in Stücken unter 110 s abwarten. Alles, was man sehen will, in EINEN Testlauf packen (ein Skript als Befehl), die Sperre nicht länger als etwa 6 min halten.
- Im Befehl nutzbar: `bash $S/mcscripts/intro.sh <id> 24` (Bild `$S/shots/intro/<id>/m.jpg`), `bash $S/mcscripts/rund.sh <id> "x y z gier neigung" …` (springt nach dem Intro an Orte relativ zur Arenamitte, Bild `$S/shots/rund/<id>.jpg`), `bash $S/mcscripts/spez.sh <id> <ereignis> 2v2|ffa` (ganzes Match mit Bots, Bild `$S/shots/spez/<id>/m.jpg`, Ausgabe nennt Ausnahmen), `node $S/bots/rcon.js "<befehl>"` (auch `tps`).
- Fremde Programme nicht beenden, nichts löschen, was man nicht selbst angelegt hat.

## Zeiten der Entwürfe
- **Phönixhorst** Intro 14 s (Funke 2,1; Herzschläge 2,5–5,5; Ausbruch 6,0; Flügel 8,2; Titel 8,7). `sturzflug` 11,6 s (Streifen 1,5, Überflug 5,4, Landung 8,5). `wiedergeburt` 11,8 s (Treffer 1,15, Feder 2,5–4,9, Auferstehung 6,05, Herzen 6,6). Rand: Lava steigt übers äußere Nest.
- **Kippstadt** Intro 13,5 s (Uhr steht 3,0; Straßen klappen 3,9/4,4/4,9/5,4; Schlag 8,5; Titel 8,95; volle Kamerarolle). `kippen` 12,5 s (Abheben 1,7, Landung oben 4,5–5,3, zurück 11,2–11,7; zweite Bühne = Kulisse um 180° gedreht). `strassenbahn` 11,5 s (Glocke 0,15, Platz 3,0, Mitfahrer 3,1–4,0, Absprung 8,6, Landung 10,6). Rand: Straßen am Rand klappen hoch.
- **Albtraum-Jahrmarkt** Intro 14,6 s (Kette bis 3,1; Birne 3,7; Lichterwellen 4,3/4,7/5,1/5,5; Absturz 5,9; Looping 7,5–9,05; Maul 9,15; Schlag 10,7; Titel 10,85). `glueckrad` 12,4 s (dreht 2,7–7,4, Feder 7,4/8,35, sinkt 10,4). `geisterbahn` 11,6 s (entgleist 2,55, Aufprall 3,2, Reiter 4,7, Rampe 5,9, Maul 7,55, Konfetti 8,2). Runde 29 s = Schleife; Buden werden alle 7 s dunkel und tun dann weh.
- **Weltenbaum** Intro 13 s (Samen 2,15; Wachsen 3,0–6,75; Krone 6,92; Titel 7,3). `jahreszeiten` 12 s (0,95/3,5/6,0/8,5, zurück 10,9). `wurzeln` 11 s (Risse 0,3, Durchbruch 2,0, Bogen 3,9, Rückzug 8,7). Rand: äußere Äste brechen.
Was Ereignisse genau tun, steht im Entwurf (`desc`/Texte in `arena-<id>.js` und `events`).

## Neonfall (eigener Motor)

Neonfall hat einen eigenen Entwurf unter `tools/spezial2/neonfall/` (engine, stadt, schilder, titles). `film.js` lädt diesen Ordner,
sobald `<id>/engine.js` existiert, und danach `neon.js`: Häuser mit Sichtprüfung, Schilder (`f` 3/4 werden gespiegelt gebacken),
Gitterwelt für den Systemabsturz. `kopf.wechsel.<ereignis> = [ab, bis, Himmelsname, Teile die bleiben]` tauscht im Plugin
(`SpecialScene.swapped`) Himmel und Umgebung. `stufen` am Modell/Himmel rundet Farben (kleinere PNGs).
`zip_pack.py` rechnet PNGs verlustfrei klein (pyoxipng, rund 8 % des Pakets).
