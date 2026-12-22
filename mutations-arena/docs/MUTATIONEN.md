# Mutationen – Katalog

Automatisch erzeugt aus `MutationCatalog.registerAll` (`tools/mutation-catalog/generate.sh`). Nicht von Hand bearbeiten.

| Seltenheit | Gesamt | Aktiv | Passiv | nur 2v2 |
|---|---:|---:|---:|---:|
| ★ Gewöhnlich | 78 | 6 | 72 | 1 |
| ★★ Ungewöhnlich | 73 | 20 | 53 | 7 |
| ★★★ Selten | 55 | 22 | 33 | 6 |
| ★★★★ Episch | 26 | 12 | 14 | 1 |
| ★★★★★ Legendär | 20 | 10 | 10 | 2 |
| ★★★★★★ Mythisch | 15 | 7 | 8 | 1 |
| ★★★★★★★ Verflucht | 6 | 1 | 5 | 0 |
| ★★★★★★★★ Secret | 4 | 2 | 2 | 0 |
| ★★★★★★★★★ Göttlich | 4 | 1 | 3 | 0 |
| ★★★★★★★★★★ Glitch | 4 | 1 | 3 | 0 |
| ★★★★★★★★★★★ Evolution | 4 | 0 | 4 | 0 |
| **Summe** | **289** | **82** | **207** | |

Tags: `beschwoerung` 10 · `beschwörung` 2 · `bewegung` 39 · `chaos` 15 · `fernkampf` 34 · `fluch` 6 · `gold` 15 · `heilung` 26 · `kampf` 112 · `kontrolle` 41 · `secret` 4 · `team` 18 · `verteidigung` 69

## ★ Gewöhnlich (78)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Wetzstein** | `wetzstein` | Passiv | Jeder 3. Nahkampftreffer verursacht +2 Schaden. | kampf |
| **Federfall** | `federfall` | Passiv | +8 % Tempo. Du erleidest 50 % weniger Fallschaden. | bewegung |
| **Adrenalin** | `adrenalin` | Passiv | Unter 40 % Leben: +15 % Tempo und +10 % Schaden. | bewegung, kampf |
| **Erstschlag** | `erstschlag` | Passiv | Dein erster Treffer gegen jeden Gegner pro Runde verursacht +3 Schaden. | kampf |
| **Sturzflug** | `sturzflug` | Passiv | Nahkampftreffer, während du fällst, verursachen +1,5 Schaden. | bewegung, kampf |
| **Dicke Haut** | `dicke-haut` | Passiv | +2 Max. Leben und +4 % Schadensreduktion. | verteidigung |
| **Hasenpfote** | `hasenpfote` | Passiv | +6 % Tempo. Nach einem Kill oder Assist 4 s Tempo II. | bewegung |
| **Adlerauge** | `adlerauge` | Passiv | +8 % Fernkampfschaden. Treffer aus über 15 Blöcken verursachen +1,5 Schaden. | fernkampf |
| **Igel** | `igel` | Passiv | 8 % Dornen. Während du schleichst: 25 % Dornen. | verteidigung |
| **Blutegel** | `blutegel` | Passiv | Nahkampftreffer heilen dich um 0,75 Leben, wenn das Ziel mehr Leben hat als du. | heilung, kampf |
| **Kampfrausch** | `kampfrausch` | Passiv | Jeder Treffer gibt +2 % Schaden (bis 5×). Verfällt nach 4 s ohne Treffer. | kampf |
| **Zweiter Atem** | `zweiter-atem` | Passiv | Einmal pro Runde unter 30 % Leben: heile 5 Leben über 5 s. | heilung |
| **Goldader** | `goldader` | Passiv | +10 % Goldbonus und +20 Gold für jeden Rundensieg. | gold |
| **Sparschwein** | `sparschwein` | Passiv | Am Rundenende erhältst du 5 % deines Golds als Zinsen (max. 40). | gold |
| **Kopfgeldjäger** | `kopfgeldjaeger` | Passiv | Kills geben +40 Gold, Assists +15 Gold. | gold |
| **Holzfäller** | `holzfaeller` | Passiv | Treffer mit einer Axt verursachen +1,5 Schaden. | kampf |
| **Fechtmeister** | `fechtmeister` | Passiv | Schwerttreffer haben 15 % Chance auf +3 Schaden. | kampf |
| **Windhauch** | `windhauch` | Passiv | +5 % Ausweichen und +5 % Tempo. | bewegung, verteidigung |
| **Verwurzelt** | `verwurzelt` | Passiv | Während du schleichst: +15 % Schadensreduktion und +50 % Standfestigkeit. | verteidigung |
| **Feuerfest** | `feuerfest` | Passiv | Schaden durch Feuer, Lava und den Feuerring ist um 35 % verringert. | verteidigung |
| **Rammbock** | `rammbock` | Passiv | +20 % Rückstoß. Treffer im Sprint verursachen +1 Schaden. | kampf, kontrolle |
| **Glückspilz** | `gluecks-pilz` | Passiv | +6 % Krit-Chance und +4 % Ausweichen. | kampf, verteidigung |
| **Heilkräuter** | `heil-kraeuter` | Passiv | +15 % Heilkraft und 0,1 Leben pro Sekunde Regeneration. | heilung |
| **Vorratsköcher** | `vorratskoecher` | Passiv | Zu Beginn jeder Runde erhältst du 8 Pfeile. +5 % Fernkampfschaden. | fernkampf |
| **Sanitätstasche** | `sanitaetstasche` | Passiv | Zu Beginn jeder Runde erhältst du einen Wurftrank der Heilung. | heilung |
| **Rachsucht** | `rachsucht` | Passiv | Trifft dich ein Gegner, verursacht dein nächster Treffer gegen ihn innerhalb von 3 s +1,5 Schaden. | kampf |
| **Fliegenklatsche** | `fliegenklatsche` | Passiv | Treffer gegen Gegner in der Luft verursachen +15 % Schaden. | kampf, kontrolle |
| **Kaltblütig** | `kaltbluetig` | Passiv | +15 % Schaden gegen Gegner mit über 80 % Leben. | kampf |
| **Gnadenstoß** | `gnadenstoss` | Passiv | +15 % Schaden gegen Gegner unter 35 % Leben. | kampf |
| **Wachsam** | `wachsam` | Passiv | Der erste Treffer gegen dich in jeder Runde wird um 60 % verringert. | verteidigung |
| **Panzerplatte** | `panzerplatte` | Passiv | Kritische Treffer gegen dich verursachen 35 % weniger Schaden. +1 Max. Leben. | verteidigung |
| **Bestienschreck** | `bestienschreck` | Passiv | +50 % Schaden gegen Beschwörungen. Beschwörungen fügen dir 30 % weniger Schaden zu. | kampf, verteidigung |
| **Ansturm** | `ansturm` | Aktiv · 12 s | Sprinte ruckartig ca. 6 Blöcke nach vorn. | bewegung |
| **Verschnaufpause** | `verschnaufpause` | Aktiv · 25 s | Heile 5 Leben über 2,5 s. Dabei bist du 30 % langsamer. | heilung |
| **Rauchbombe** | `rauchbombe` | Aktiv · 20 s | Gegner im Umkreis von 4 Blöcken erblinden für 2,5 s. | kontrolle |
| **Kampfschrei** | `kampfschrei` | Aktiv · 25 s · nur 2v2 | 5 s lang +12 % Schaden für dich und Verbündete in 8 Blöcken. | kampf, team |
| **Windstoß** | `windstoss` | Aktiv · 14 s | Ein Windstoß schleudert Gegner in einem Kegel vor dir (6 Blöcke) kräftig zurück. | kontrolle |
| **Schneegestöber** | `schneegestoeber` | Aktiv · 10 s | Wirf 5 Schneebälle im Fächer. Jeder trifft für 1 Schaden und stößt leicht zurück. | fernkampf, kontrolle |
| **Kraftpaket** | `kraftpaket` | Passiv | +5 % Schaden und +1 Max. Leben. | kampf |
| **Leichtfuß** | `leichtfuss` | Passiv | +5 % Tempo und etwas höhere Sprünge. | bewegung |
| **Standfest** | `standfest` | Passiv | 40 % weniger Rückstoß und +1 Max. Leben. | verteidigung |
| **Zwergenwuchs** | `zwergenwuchs` | Passiv | Du bist 12 % kleiner und weichst 4 % der Treffer aus. | verteidigung |
| **Breitschultrig** | `breitschultrig` | Passiv | +4 Max. Leben, aber du bist 10 % größer. | verteidigung |
| **Krallen** | `krallen` | Passiv | Jeder volle Treffer macht 0,6 Schaden mehr. | kampf |
| **Zielwasser** | `zielwasser` | Passiv | +7 % Fernkampfschaden und +3 % Krit-Chance. | fernkampf |
| **Vorschlaghammer** | `vorschlaghammer` | Passiv | +3 % Schaden und deutlich mehr Rückstoß. | kampf |
| **Sprungfeder** | `sprungfeder` | Passiv | Du springst 20 % höher und nimmst 10 % weniger Rückstoß. | bewegung |
| **Schnelle Finger** | `schnelle-finger` | Passiv | Deine Fähigkeiten laden 8 % schneller. | kampf |
| **Frühaufsteher** | `fruehaufsteher` | Passiv | In den ersten 12 s jeder Runde bist du 18 % schneller. | bewegung |
| **Spätzünder** | `spaetzuender` | Passiv | Ab 35 s Kampfdauer verursachst du 12 % mehr Schaden. | kampf |
| **Einzelgänger** | `einzelgaenger` | Passiv | Ohne Verbündeten in 10 Blöcken: +5 % Schaden und 4 % weniger Schaden an dir. | kampf |
| **Frühstück** | `fruehstueck` | Passiv | Du startest jede Runde mit 2 goldenen Herzen (30 s). | verteidigung |
| **Apfelkern** | `apfelkern` | Passiv | Alle 15 s heilst du 2 Leben. | heilung |
| **Stolperdraht** | `stolperdraht` | Passiv | Wer dich von hinten schlägt, wird 1,5 s verlangsamt. | kontrolle, verteidigung |
| **Rückendeckung** | `rueckendeckung` | Passiv | Treffer von hinten machen 25 % weniger Schaden. | verteidigung |
| **Frontalangriff** | `frontalangriff` | Passiv | Schaut dich dein Gegner an, machst du im Nahkampf 7 % mehr Schaden. | kampf |
| **Höhenluft** | `hoehenluft` | Passiv | Stehst du mindestens 1 Block höher als dein Ziel: +12 % Schaden. | kampf |
| **Underdog** | `underdog` | Passiv | Hat dein Gegner mehr Leben als du: +8 % Schaden. | kampf |
| **Übermut** | `uebermut` | Passiv | Über 85 % Leben machst du 12 % mehr Schaden. | kampf |
| **Anlauf** | `anlauf` | Passiv | Schläge aus dem Sprint machen 8 % mehr Schaden. | bewegung, kampf |
| **Ducker** | `ducker` | Passiv | Beim Schleichen nimmst du 14 % weniger Schaden. | verteidigung |
| **Pfeilpanzer** | `pfeilpanzer` | Passiv | Projektile machen 15 % weniger Schaden an dir. | verteidigung |
| **Klingenpanzer** | `klingenpanzer` | Passiv | Nahkampftreffer machen 7 % weniger Schaden an dir. | verteidigung |
| **Zauberhaut** | `zauberhaut` | Passiv | Fähigkeiten machen 16 % weniger Schaden an dir. | verteidigung |
| **Doppelter Boden** | `doppelter-boden` | Passiv | Der erste Treffer gegen dich in jeder Runde macht nur halben Schaden. | verteidigung |
| **Eisspitze** | `eisspitze` | Passiv | Deine Projektile verlangsamen das Ziel 1 s. | fernkampf, kontrolle |
| **Leuchtspur** | `leuchtspur` | Passiv | Projektiltreffer lassen das Ziel 5 s leuchten. +4 % Fernkampfschaden. | fernkampf |
| **Kurzstrecke** | `kurzstrecke` | Passiv | Projektile machen auf unter 8 Blöcken 14 % mehr Schaden. | fernkampf |
| **Fernsicht** | `fernsicht` | Passiv | Projektile machen ab 16 Blöcken 16 % mehr Schaden. | fernkampf |
| **Kettenhund** | `kettenhund` | Passiv | Gegen verlangsamte Gegner: +10 % Schaden. | kampf |
| **Taschengeld** | `taschengeld` | Passiv | Nach jeder Runde bekommst du 30 Gold. | gold |
| **Trostpreis** | `trostpreis` | Passiv | Verlierst du eine Runde, bekommst du 65 Gold. | gold |
| **Trophäenjäger** | `trophaeenjaeger` | Passiv | Jeder Kill bringt 25 Gold und heilt 2 Leben. | gold, heilung |
| **Dreiklang** | `dreiklang` | Passiv | Jeder 3. Nahkampftreffer in Folge auf denselben Gegner macht +1,5 Schaden. | kampf |
| **Siegeslaune** | `siegeslaune` | Passiv | Nach einem Kill: 6 s lang 20 % schneller und 2 Leben zurück. | bewegung |
| **Assistent** | `assistent` | Passiv | Nach einem Assist oder Kill machst du 8 s lang 12 % mehr Schaden. | kampf |
| **Abroller** | `abroller` | Passiv | Halber Sturzschaden, und nach einem Sturz bist du 3 s lang 25 % schneller. | bewegung |
| **Letzte Reserve** | `letzte-reserve` | Passiv | Unter 30 % Leben: 12 % schneller und 8 % Ausweichen. | bewegung, verteidigung |

## ★★ Ungewöhnlich (73)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Blutdurst** | `blutdurst` | Passiv | Kills heilen dich um 6 Leben, Assists um 3. | heilung |
| **Konter** | `konter` | Passiv | Wirst du im Nahkampf getroffen, ist dein nächster Treffer innerhalb von 2 s kritisch (alle 4 s). | kampf |
| **Giftklinge** | `giftklinge` | Passiv | Jeder 4. Nahkampftreffer vergiftet das Ziel für 3 s. | kampf |
| **Frostbiss** | `frostbiss` | Passiv | Nahkampftreffer haben 25 % Chance, das Ziel 1,5 s stark zu verlangsamen. | kampf, kontrolle |
| **Glutpfeile** | `glutpfeile` | Passiv | Deine Projektile setzen Ziele 3 s in Brand. +5 % Fernkampfschaden. | fernkampf |
| **Kopfschuss** | `kopfschuss` | Passiv | Projektiltreffer am Kopf verursachen +40 % Schaden. | fernkampf |
| **Jagdinstinkt** | `jagdinstinkt` | Passiv | Gegner unter 40 % Leben leuchten. Gegen leuchtende Gegner +10 % Schaden. | kampf |
| **Ochsenkraft** | `ochsenkraft` | Passiv | +5 Max. Leben, aber −5 % Tempo. | verteidigung |
| **Wagemut** | `wagemut` | Passiv | +14 % Schaden, aber −2 Max. Leben. | kampf |
| **Lauerjäger** | `lauerjaeger` | Passiv | Schleichst du 1,5 s, verursacht dein nächster Treffer +3 Schaden. | kampf |
| **Luftsprung** | `luftsprung` | Passiv | Schleiche in der Luft, um ein zweites Mal zu springen (alle 3 s). | bewegung |
| **Pfeilsammler** | `pfeilsammler` | Passiv | Pfeile, die einen Gegner treffen, landen wieder in deinem Köcher. +8 % Fernkampfschaden. | fernkampf |
| **Plünderer** | `pluenderer` | Passiv | Bei einem Kill stiehlst du dem Opfer bis zu 60 Gold. | gold |
| **Dornenranke** | `dornenranke` | Passiv | 12 % Dornen. Wer dich im Nahkampf trifft, wird 1 s verlangsamt. | kontrolle, verteidigung |
| **Aderlass** | `aderlass` | Passiv | +6 % Krit-Chance. Kritische Treffer heilen dich um 1,5 Leben. | heilung, kampf |
| **Schutzengel** | `schutzengel` | Passiv · nur 2v2 | Fällt dein Verbündeter unter 30 % Leben, erhält er einmal pro Runde 4 Absorptionsherzen für 8 s. | team, verteidigung |
| **Seite an Seite** | `seite-an-seite` | Passiv · nur 2v2 | Bist du höchstens 6 Blöcke von deinem Verbündeten entfernt: +8 % Schaden und +8 % Schadensreduktion. | team |
| **Racheschwur** | `racheschwur` | Passiv · nur 2v2 | Fällt dein Verbündeter, erhältst du 8 s lang +25 % Schaden, +20 % Tempo und heilst 4 Leben. | kampf, team |
| **Sturmläufer** | `sturmlaeufer` | Passiv | Zu Rundenbeginn 6 s Tempo II und Sprungkraft. +4 % Tempo. | bewegung |
| **Segelflieger** | `segelflieger` | Passiv | Schleiche in der Luft, um zu gleiten. Beim Gleiten +10 % Fernkampfschaden. | bewegung, fernkampf |
| **Echoschlag** | `echoschlag` | Passiv | Nahkampftreffer haben 20 % Chance, 0,5 s später 40 % ihres Schadens erneut zu verursachen. | kampf |
| **Wundbrand** | `wundbrand` | Passiv | Deine Treffer verhindern 2 s lang jede Heilung des Ziels. | kampf, kontrolle |
| **Antimagie** | `antimagie` | Passiv | Schaden durch gegnerische Fähigkeiten ist um 30 % verringert. | verteidigung |
| **Meuchler** | `meuchler` | Passiv | Treffer in den Rücken verursachen +25 % Schaden. | kampf |
| **Bollwerk** | `bollwerk` | Passiv | Treffer von vorne verursachen 15 % weniger Schaden. | verteidigung |
| **Gezeitenbrecher** | `gezeitenbrecher` | Passiv | Dreizack-Treffer +20 % Schaden. Geworfene Dreizacke lösen eine Flutwelle aus: 2 Schaden im Umkreis von 2,5 Blöcken. | fernkampf, kampf |
| **Goldene Klinge** | `goldene-klinge` | Passiv | Jeder 8. Treffer gegen Spieler bringt 15 Gold. | gold |
| **Enterhaken** | `enterhaken` | Aktiv · 14 s | Wirf einen Haken auf einen Block (bis 25 Blöcke) und zieh dich hin. | bewegung |
| **Schildwall** | `schildwall` | Aktiv · 20 s | 3 s lang 40 % Schadensreduktion und kein Rückstoß. | verteidigung |
| **Giftwolke** | `giftwolke` | Aktiv · 22 s | Hinterlässt 5 s eine Giftwolke (Radius 4): Gegner darin erleiden 1 Schaden pro Sekunde und werden verlangsamt. | kontrolle |
| **Flammenstoß** | `flammenstoss` | Aktiv · 14 s | Speit Flammen in einem Kegel (5 Blöcke): 3 Schaden und 3 s Brand. | kampf |
| **Rückzug** | `rueckzug` | Aktiv · 12 s | Springe weit nach hinten und erhalte 2 s Tempo III. | bewegung |
| **Bienenschwarm** | `bienenschwarm` | Aktiv · 30 s | Beschwört 3 wütende Bienen für 10 s (je 6 Leben, 2 Schaden). | beschwoerung |
| **Frostkugel** | `frostkugel` | Aktiv · 10 s | Schleudert eine Frostkugel: 3 Schaden und 2 s starke Verlangsamung. | fernkampf, kontrolle |
| **Netzwurf** | `netzwurf` | Aktiv · 18 s | Wirf ein Netz: Ein getroffener Gegner hängt 2 s in Spinnweben fest. | kontrolle |
| **Sanfter Regen** | `sanfter-regen` | Aktiv · 30 s · nur 2v2 | Heilt dich und Verbündete in 6 Blöcken um 5 Leben über 3 s. | heilung, team |
| **Treuer Wolf** | `treuer-wolf` | Aktiv · 40 s | Ruft einen Kampfwolf für 20 s (12 Leben, 3 Schaden). | beschwoerung |
| **Lebensfunke** | `lebensfunke` | Aktiv · 25 s · nur 2v2 | Schicke deinem Verbündeten (bis 25 Blöcke) einen Lebensfunken: Er heilt sofort 5 Leben. | heilung, team |
| **Blutsauger** | `blutsauger` | Passiv | Du heilst dich um 7 % deines Schadens. | heilung |
| **Tänzer** | `taenzer` | Passiv | 8 % Ausweichen und +4 % Tempo. | bewegung, verteidigung |
| **Doppelschlag** | `doppelschlag` | Passiv | 15 % Chance, dass ein Nahkampftreffer mit 40 % Schaden nachschlägt. | kampf |
| **Eisklinge** | `eisklinge` | Passiv | Jeder 6. Nahkampftreffer friert das Ziel 0,8 s ein. | kampf, kontrolle |
| **Brandbeschleuniger** | `brandbeschleuniger` | Passiv | Brennende Gegner erleiden von dir 16 % mehr Schaden. | kampf |
| **Blitzableiter** | `blitzableiter` | Passiv | Trifft dich eine Fähigkeit, laden deine eigenen 2 s schneller. 10 % weniger Fähigkeitsschaden. | verteidigung |
| **Kettenreaktion** | `kettenreaktion` | Passiv | Besiegte Gegner explodieren: 4 Schaden im Umkreis von 4 Blöcken. | kampf |
| **Magnetfeld** | `magnetfeld` | Passiv | 18 % der Projektile prallen wirkungslos an dir ab. | verteidigung |
| **Fluchtreflex** | `fluchtreflex` | Passiv | Bringt dich ein Treffer unter 40 % Leben, rennst du 3 s lang 40 % schneller (alle 12 s). | bewegung |
| **Revanche** | `revanche` | Passiv | Nach einem harten Treffer gegen dich (ab 5 Schaden) macht dein nächster Treffer in 4 s +22 %. | kampf |
| **Blutung** | `blutung` | Passiv | 22 % Chance: Das Ziel blutet 3 s und verliert 3 Leben (nicht stapelbar). | kampf |
| **Störsender** | `stoersender` | Passiv | 12 % Chance: Dein Treffer verhindert 3 s lang jede Heilung des Gegners. | kampf |
| **Steinhaut** | `steinhaut` | Passiv | Jeder Treffer gegen dich härtet dich ab: 3 % weniger Schaden, bis zu 5-mal, hält 4 s. | verteidigung |
| **Wuchtpfeile** | `wuchtpfeile` | Passiv | Projektiltreffer stoßen Gegner kräftig zurück. +5 % Fernkampfschaden. | fernkampf |
| **Giftpfeile** | `giftpfeile` | Passiv | 35 % Chance: Dein Projektil vergiftet das Ziel 3 s. | fernkampf |
| **Fesselpfeil** | `fesselpfeil` | Passiv | Jeder 4. Projektiltreffer hält das Ziel 1 s fest. | fernkampf, kontrolle |
| **Sperrfeuer** | `sperrfeuer` | Passiv | Jeder Projektiltreffer in Folge macht 6 % mehr Schaden (max. 30 %, Pause höchstens 6 s). | fernkampf |
| **Goldrüstung** | `goldruestung` | Passiv | Pro 400 Gold auf dem Konto nimmst du 2 % weniger Schaden (max. 10 %). | gold, verteidigung |
| **Schatzkarte** | `schatzkarte` | Passiv | Nach jeder Runde 30 % Chance auf einen Schatz von 160 Gold. | gold |
| **Silberfischnest** | `silberfischnest` | Passiv | Fällst du unter die Hälfte deines Lebens, kriechen einmal pro Runde 3 Silberfische für dich hervor (10 s). | beschwörung |
| **Geteiltes Leid** | `geteiltes-leid` | Passiv · nur 2v2 | Steht dein Verbündeter in 12 Blöcken, nimmst du 12 % weniger Schaden, und er heilt 1 Leben, wenn du hart getroffen wirst. | team, verteidigung |
| **Lagerfeuer** | `lagerfeuer` | Passiv · nur 2v2 | Steht dein Verbündeter in 6 Blöcken, heilt ihr beide 0,5 Leben alle 2 s. | heilung, team |
| **Letzter Gruß** | `letzter-gruss` | Passiv | Scheidest du aus, bekommt dein Bezwinger 6 wahren Schaden (tötet nicht). | chaos |
| **Wutausbruch** | `wutausbruch` | Passiv | Pro 6 erlittenem Schaden machst du in dieser Runde 4 % mehr Schaden (max. 20 %). | kampf |
| **Eisbrecher** | `eisbrecher` | Passiv | Verlangsamte oder frierende Gegner erleiden von dir 18 % mehr Schaden. | kampf |
| **Panzerknacker** | `panzerknacker` | Passiv | Jeder 4. Nahkampftreffer macht zusätzlich 1,5 wahren Schaden. | kampf |
| **Rammstoß** | `rammstoss` | Aktiv · 14 s | Du stürmst los und rammst den ersten Gegner: 4 Schaden und Rückstoß. | bewegung, kampf |
| **Steinwurf** | `steinwurf` | Aktiv · 12 s | Schleudert einen Felsbrocken im Bogen: 5 Schaden und 1,5 s Verlangsamung. | fernkampf |
| **Kältewelle** | `kaeltewelle` | Aktiv · 15 s | Eine Kältewelle nach vorne (6 Blöcke): 3 Schaden und 2 s Verlangsamung. | kontrolle |
| **Heiltrunk** | `heiltrunk` | Aktiv · 24 s | Heilt dich über 3 s um 6 Leben. | heilung |
| **Sprungstoß** | `sprungstoss` | Aktiv · 13 s | Du springst weit nach vorne. Bei der Landung: 3 Schaden in 3 Blöcken. Kein Sturzschaden. | bewegung |
| **Adrenalinstoß** | `adrenalinstoss` | Aktiv · 25 s | 5 s lang: +18 % Schaden und +15 % Tempo. | kampf |
| **Blendgranate** | `blendgranate` | Aktiv · 22 s | Wirf eine Granate: Gegner in 4 Blöcken sind 2 s geblendet. | kontrolle |
| **Strohpuppe** | `strohpuppe` | Aktiv · 24 s | Lässt einen Doppelgänger zurück, der 6 s zuschlägt. Du bist dabei 2 s unsichtbar. | beschwörung |
| **Magnet** | `magnet` | Aktiv · 16 s | Zieht alle Gegner in 9 Blöcken ein Stück zu dir und macht 2 Schaden. | kontrolle |

## ★★★ Selten (55)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Statische Ladung** | `statische-ladung` | Passiv | Jeder 5. Treffer entlädt einen Funken: 3 wahrer Schaden am Ziel, springt mit 2 Schaden auf einen weiteren Gegner (6 Blöcke). | kampf |
| **Nebelgestalt** | `nebelgestalt` | Passiv | +12 % Ausweichen. Während du schleichst, bist du unsichtbar (Rüstung bleibt sichtbar). −2 Max. Leben. | verteidigung |
| **Berserker** | `berserker` | Passiv | Pro fehlenden 10 % Leben erhältst du +4 % Schaden (bis +36 %). | kampf |
| **Titanenblut** | `titanenblut` | Passiv | +6 Max. Leben, +10 % Größe und +20 % Standfestigkeit, aber −5 % Tempo. | verteidigung |
| **Pfeilfänger** | `pfeilfaenger` | Passiv | Projektile verursachen 30 % weniger Schaden an dir. 25 % Chance, einen Pfeil zu fangen (+1 Pfeil). | verteidigung |
| **Sprengpfeile** | `sprengpfeile` | Passiv | Jeder 3. Pfeil explodiert beim Aufprall: 3 Schaden im Umkreis von 3 Blöcken (keine Blockschäden). | fernkampf |
| **Fächerschuss** | `faecherschuss` | Passiv | Deine Pfeile werden von 2 weiteren im Fächer begleitet (je 50 % Schaden). | fernkampf |
| **Lebensband** | `lebensband` | Passiv · nur 2v2 | 25 % des Schadens, den du verursachst, heilt deinen Verbündeten (bis 20 Blöcke). | heilung, team |
| **Blutsbande** | `blutsbande` | Passiv · nur 2v2 | Hat dein Verbündeter mehr Leben als du, trägt er 30 % des Schadens, den du erleidest (nie tödlich für ihn). | team, verteidigung |
| **Henker** | `henker` | Passiv | Nahkampftreffer richten Gegner mit höchstens 3 Leben sofort hin. | kampf |
| **Unaufhaltsam** | `unaufhaltsam` | Passiv | Kein Rückstoß und immun gegen Verlangsamung und Blindheit. −5 % Tempo. | bewegung, verteidigung |
| **Zinseszins** | `zinseszins` | Passiv | Am Rundenende erhältst du 10 % deines Golds als Zinsen (max. 100). | gold |
| **Vergeltung** | `vergeltung` | Passiv | Fällst du einmal pro Runde unter 50 % Leben, stößt eine Schockwelle Gegner in 5 Blöcken weg: 3 Schaden. | kontrolle, verteidigung |
| **Leitwolf** | `leitwolf` | Passiv | Zu jedem Rundenbeginn kämpft ein Wolf an deiner Seite (16 Leben, 3 Schaden). | beschwoerung |
| **Präzision** | `praezision` | Passiv | +12 % Krit-Chance und +25 % Krit-Schaden. | fernkampf, kampf |
| **Seelensammler** | `seelensammler` | Passiv | Jeder Kill gibt dir dauerhaft +1 Max. Leben (bis +8, bleibt das ganze Match). | kampf, verteidigung |
| **Riesentöter** | `riesentoeter` | Passiv | +3 % Schaden für jeden Max.-Lebenspunkt, den das Ziel mehr hat als du (bis +30 %). | kampf |
| **Blinzeln** | `blinzeln` | Aktiv · 12 s | Teleportiere dich bis zu 8 Blöcke in Blickrichtung. | bewegung |
| **Fleischerhaken** | `fleischerhaken` | Aktiv · 16 s | Wirf einen Haken (20 Blöcke): Der getroffene Gegner wird zu dir gerissen und erleidet 2 Schaden. | kontrolle |
| **Erdstoß** | `erdstoss` | Aktiv · 18 s | Stampfe auf: Gegner in 5 Blöcken werden hochgeschleudert und erleiden 3 Schaden. | kontrolle |
| **Arkanschild** | `arkanschild` | Aktiv · 22 s | Ein Schild absorbiert 6 s lang bis zu 6 Schaden. | verteidigung |
| **Klingenwirbel** | `klingenwirbel` | Aktiv · 12 s | Wirble herum: 4 Schaden an allen Gegnern in 3,5 Blöcken. | kampf |
| **Frostnova** | `frostnova` | Aktiv · 22 s | Friert alle Gegner in 5 Blöcken für 1,5 s ein und verursacht 2 Schaden. | kontrolle |
| **Sprengfalle** | `sprengfalle` | Aktiv · 20 s | Lege eine Mine (max. 1, hält 30 s). Betritt sie ein Gegner: 5 Schaden und er fliegt hoch. | kontrolle |
| **Eisenwächter** | `eisenwaechter` | Aktiv · 50 s | Ruft einen Eisengolem für 15 s (40 Leben, 5 Schaden). | beschwoerung |
| **Platztausch** | `platztausch` | Aktiv · 25 s | Tausche den Platz mit dem anvisierten Gegner (bis 20 Blöcke). | bewegung, chaos |
| **Windmauer** | `windmauer` | Aktiv · 22 s | Errichte für 4 s eine Wand aus Wind vor dir (5 Blöcke breit), die gegnerische Projektile verschluckt. | fernkampf, verteidigung |
| **Heilquelle** | `heilquelle` | Aktiv · 30 s · nur 2v2 | Erschafft für 8 s eine Quelle (Radius 3), die dich und Verbündete darin um 1 Leben pro Sekunde heilt. | heilung, team |
| **Pfeilhagel** | `pfeilhagel` | Aktiv · 22 s | Markiere einen Ort (30 Blöcke): Nach 1 s regnen 12 Pfeile herab (Radius 3, je 2 Schaden). | fernkampf |
| **Partnertausch** | `partnertausch` | Aktiv · 20 s · nur 2v2 | Tausche den Platz mit deinem Verbündeten (bis 30 Blöcke). Ihr beide erhaltet 2 s lang 25 % Schadensreduktion. | bewegung, team |
| **Funkenschlag** | `funkenschlag` | Passiv | +8 % Krit-Chance. Kritische Treffer schlagen Funken: 2 Schaden extra, auch an einem zweiten Gegner in 6 Blöcken. | kampf |
| **Vampirzähne** | `vampirzaehne` | Passiv | 5 % Lebensraub. Unter der Hälfte deines Lebens sind es 16 %. | heilung |
| **Zeitdieb** | `zeitdieb` | Passiv | Jeder volle Treffer verkürzt deine Abklingzeiten um 0,6 s. Kills um 5 s. | kampf |
| **Kristallpanzer** | `kristallpanzer` | Passiv | Alle 12 s fängt ein Kristall 60 % des nächsten Treffers ab und splittert: 2 Schaden an Gegnern in 3 Blöcken. | verteidigung |
| **Rasende Klingen** | `rasende-klingen` | Passiv | Jeder Nahkampftreffer innerhalb von 3 s macht 5 % mehr Schaden als der davor (max. 30 %). | kampf |
| **Perfekte Parade** | `perfekte-parade` | Passiv | Schleichst du höchstens 0,6 s vor einem Treffer los, blockst du 80 % und stößt den Angreifer weg (alle 4 s). | verteidigung |
| **Flammenspur** | `flammenspur` | Passiv | Beim Sprinten hinterlässt du 3 s lang Flammen. Gegner darin erleiden 1,2 Schaden pro halber Sekunde. | bewegung, kampf |
| **Eiserner Wille** | `eiserner-wille` | Passiv | Unter 40 % Leben schüttelst du alle schlechten Effekte ab und nimmst 4 s lang 30 % weniger Schaden (alle 25 s). | verteidigung |
| **Jagdfieber** | `jagdfieber` | Passiv | Jeder Kill und jeder Assist gibt dir dauerhaft +2 % Schaden (max. +20 %). | kampf |
| **Kartensammler** | `kartensammler` | Passiv | Für jede deiner Mutationen: +2 % Schaden und +0,5 Max. Leben. | kampf, verteidigung |
| **Goldzahn** | `goldzahn` | Passiv | Pro 300 Gold auf dem Konto machst du 2 % mehr Schaden (max. 16 %). | gold, kampf |
| **Scharfschütze** | `scharfschuetze` | Passiv | Projektile machen pro Block Entfernung 1,2 % mehr Schaden (max. 36 %). | fernkampf |
| **Splitterpfeile** | `splitterpfeile` | Passiv | Projektiltreffer zersplittern: 1,5 Schaden am Ziel und an allen Gegnern in 4 Blöcken. | fernkampf |
| **Doppelköcher** | `doppelkoecher` | Passiv | 40 % Chance, dass kurz nach deinem Pfeil ein zweiter mit 60 % Schaden folgt. | fernkampf |
| **Dornenkrone** | `dornenkrone` | Passiv | Harte Treffer (ab 4 Schaden) werfen 30 % ihres Schadens auf den Angreifer zurück. | verteidigung |
| **Spiegelhaut** | `spiegelhaut` | Passiv | 12 % Chance, einen Treffer komplett abzuwehren und zur Hälfte zurückzuwerfen. | verteidigung |
| **Eissturm** | `eissturm` | Aktiv · 26 s | 4 s lang tobt ein Eissturm um dich (Radius 5): 1 Schaden pro halber Sekunde und Verlangsamung. | kampf, kontrolle |
| **Blitzwurf** | `blitzwurf` | Aktiv · 15 s | Schleudert einen Blitz, der dem Gegner nachfliegt: 6 Schaden. | fernkampf |
| **Säureregen** | `saeureregen` | Aktiv · 24 s | 4 s lang regnet Säure auf den anvisierten Ort (Radius 4): 1,2 Schaden pro halber Sekunde, keine Heilung darin. | kontrolle |
| **Kugelblitz** | `kugelblitz` | Aktiv · 24 s | Ein langsamer Kugelblitz schwebt 5 s auf den nächsten Gegner zu und macht in 3 Blöcken 1,5 Schaden pro halber Sekunde. | fernkampf |
| **Phasensprung** | `phasensprung` | Aktiv · 16 s | Teleportiert dich 6 Blöcke in Blickrichtung. An deinem alten Platz explodiert es: 4 Schaden in 3 Blöcken. | bewegung |
| **Blutopfer** | `blutopfer` | Aktiv · 20 s | Opfere 4 Leben und mach 6 s lang 28 % mehr Schaden. | kampf |
| **Herbeiruf** | `herbeiruf` | Aktiv · 26 s · nur 2v2 | Holt deinen Verbündeten zu dir und heilt ihn um 5 Leben. | heilung, team |
| **Kampfhymne** | `kampfhymne` | Aktiv · 28 s · nur 2v2 | 7 s lang machen du und dein Verbündeter +14 % Schaden und seid 10 % schneller. | kampf, team |
| **Hexenkessel** | `hexenkessel` | Aktiv · 16 s | Trinke einen zufälligen Trank: 6 Leben, 25 % Schaden, 35 % Tempo, 30 % Schutz oder 3 s Unsichtbarkeit (Werte 6 s). | chaos |

## ★★★★ Episch (26)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Kettenblitz** | `kettenblitz` | Passiv | Kritische Treffer entfesseln einen Kettenblitz: 3 wahrer Schaden, springt auf jeden Gegner in 8 Blöcken (alle 2 s). | kampf |
| **Unbeugsam** | `unbeugsam` | Passiv | Einmal pro Runde überlebst du tödlichen Schaden mit 1 Leben, bist 1,5 s unverwundbar und erhältst Tempo II. | verteidigung |
| **Spiegelschild** | `spiegelschild` | Passiv | 30 % Chance, ein Projektil abprallen zu lassen: Es fliegt mit vollem Schaden zum Schützen zurück. | fernkampf, verteidigung |
| **Blutrausch** | `blutrausch` | Passiv | Kills heilen dich vollständig und geben 6 s lang +20 % Schaden und +20 % Tempo. | heilung, kampf |
| **Zeitfeld** | `zeitfeld` | Passiv | Gegner im Umkreis von 6 Blöcken um dich sind ständig verlangsamt. | kontrolle |
| **Nekromant** | `nekromant` | Passiv | Alle 20 s erhebt sich ein Zombie-Diener (12 Leben, 3 Schaden, max. 2). Getötete Gegner kehren als starker Diener zurück. | beschwoerung |
| **Glaskanone** | `glaskanone` | Passiv | +35 % Schaden, aber −6 Max. Leben. | kampf |
| **Stachelpanzer** | `stachelpanzer` | Passiv | 30 % Dornen, +10 % Schadensreduktion und +2 Max. Leben. | verteidigung |
| **Sturmherz** | `sturmherz` | Passiv | Alle 8 s wird dein nächster Treffer zum Blitzschlag: +4 wahrer Schaden. | kampf |
| **Schattenflucht** | `schattenflucht` | Passiv | Fällst du einmal pro Runde unter 30 %: 3 s unsichtbar mit Tempo II, und ein Schattenklon kämpft 6 s für dich. | beschwoerung, verteidigung |
| **Vampirfürst** | `vampirfuerst` | Passiv | Nahkampftreffer heilen 20 % des Schadens. Heilung über volles Leben hinaus wird zu Absorption (max. 6). | heilung, kampf |
| **Aufwärtshaken** | `aufwaertshaken` | Passiv | Jeder 4. Nahkampftreffer schleudert das Ziel ca. 4 Blöcke in die Luft und verursacht +2 Schaden. | kampf, kontrolle |
| **Midas' Berührung** | `midas-beruehrung` | Passiv | +25 % Goldbonus. Jeder Treffer gegen Spieler bringt 3 Gold, jeder Kill 50 Gold. | gold |
| **Akrobat** | `akrobat` | Passiv | Schleiche in der Luft für bis zu 2 Zusatzsprünge. Kein Fallschaden, +10 % Tempo. | bewegung |
| **Zeitblase** | `zeitblase` | Aktiv · 35 s | Erzeugt 4 s eine Zeitblase (Radius 7): Gegner darin sind stark verlangsamt, gegnerische Projektile kriechen. | kontrolle |
| **Spiegelbilder** | `spiegelbilder` | Aktiv · 40 s | Erschaffe 2 Spiegelbilder (8 s, je 10 Leben, 3 Schaden) und werde 2 s unsichtbar. | beschwoerung, chaos |
| **Feuerball** | `feuerball` | Aktiv · 18 s | Schleudert einen Feuerball: Explosion mit bis zu 6 Schaden (Radius 3), Rückstoß und 3 s Brand. Keine Blockschäden. | fernkampf, kampf |
| **Schattensprung** | `schattensprung` | Aktiv · 16 s | Springe hinter den anvisierten Gegner (15 Blöcke). Dein nächster Treffer gegen ihn innerhalb 3 s verursacht +50 % Schaden. | bewegung, kampf |
| **Wirbelsturm** | `wirbelsturm` | Aktiv · 28 s | Ein Tornado zieht 4 s langsam vorwärts, wirbelt Gegner hoch und verursacht 1 Schaden pro 0,5 s. | kontrolle |
| **Gravitationsbrunnen** | `gravitationsbrunnen` | Aktiv · 30 s | Öffnet am Zielort (25 Blöcke) für 3 s einen Sog (Radius 6). Am Ende 4 Schaden im Kern. | kontrolle |
| **Eisgefängnis** | `eisgefaengnis` | Aktiv · 30 s | Sperrt den anvisierten Gegner (20 Blöcke) 2,5 s in einen Eisblock. Er kann weder raus noch angreifen. | kontrolle |
| **Sonnenlanze** | `sonnenlanze` | Aktiv · 22 s | Lade 1 s auf (du bist verlangsamt), dann feuert ein Strahl (25 Blöcke): 7 Schaden an allen Gegnern auf der Linie. | fernkampf |
| **Plagegeister** | `plagegeister` | Aktiv · 40 s | Beschwört 3 Plagegeister (Vexe) für 10 s (je 8 Leben, 3 Schaden). Sie fliegen durch Wände. | beschwoerung |
| **Stieransturm** | `stieransturm` | Aktiv · 16 s | Stürme ca. 10 Blöcke nach vorn: Gegner auf dem Weg erleiden 4 Schaden und werden weggeschleudert. | bewegung, kontrolle |
| **Bastion** | `bastion` | Aktiv · 30 s | 5 s lang erleidest du 60 % weniger Schaden, bist aber 50 % langsamer. Danach entlädt sich 50 % des abgefangenen Schadens (mind. 2) an Gegnern in 5 Blöcken. | verteidigung |
| **Seelenband** | `seelenband` | Aktiv · 35 s · nur 2v2 | 6 s lang erhalten du und dein Verbündeter 30 % Schadensreduktion und heilen 1 Leben pro Sekunde, solange ihr höchstens 12 Blöcke entfernt seid. | heilung, team |

## ★★★★★ Legendär (20)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Phönixasche** | `phoenixasche` | Passiv | Einmal pro Runde: Bei tödlichem Schaden explodierst du in Flammen (5 Schaden, Radius 5, Brand) und stehst mit 50 % Leben wieder auf. | heilung, verteidigung |
| **Letztes Gefecht** | `letztes-gefecht` | Passiv | Einmal pro Runde: Statt zu fallen bist du 4 s unverwundbar mit +50 % Schaden. Gelingt dir ein Kill, überlebst du mit 8 Leben – sonst fällst du. | kampf |
| **Seelenernte** | `seelenernte` | Passiv | Kills setzen alle Abklingzeiten zurück und geben dauerhaft +5 % Schaden (bis +25 %, ganzes Match). Assists verkürzen sie um 5 s. | kampf |
| **Drachenblut** | `drachenblut` | Passiv | +8 Max. Leben. Immun gegen Feuer und Lava (nicht gegen den Feuerring). Nahkampftreffer setzen Ziele 2 s in Brand. | kampf, verteidigung |
| **Sturmkrone** | `sturmkrone` | Passiv | Alle 3 s trifft ein Blitz einen zufälligen Gegner in 10 Blöcken: 2,5 wahrer Schaden. | kampf |
| **Schutzpatron** | `schutzpatron` | Passiv · nur 2v2 | Fällt dein Verbündeter einmal pro Runde unter 20 %, wird er 2 s unverwundbar und um 6 Leben geheilt. | heilung, team, verteidigung |
| **Erdenkoloss** | `erdenkoloss` | Passiv | +40 % Größe, +10 Max. Leben, kein Rückstoß und +15 % Nahkampfschaden, aber −10 % Tempo. | kampf, verteidigung |
| **Zeitschleife** | `zeitschleife` | Passiv | Einmal pro Runde: Bei tödlichem Schaden springst du an deinen Ort von vor 4 s zurück – mit dem Leben von damals (mind. 6). | bewegung, verteidigung |
| **Klingentänzer** | `klingentaenzer` | Passiv | +15 % Abklingzeit-Verkürzung. Jeder Nahkampftreffer verkürzt die Abklingzeit aller Fähigkeiten um 1 s. | kampf |
| **Goldrausch** | `goldrausch` | Passiv | +5 % Schaden je 400 Gold, das du besitzt (bis +30 %). Kills bringen +75 Gold. | gold, kampf |
| **Meteor** | `meteor` | Aktiv · 40 s | Rufe einen Meteor auf einen Ort (40 Blöcke). Nach 1,5 s schlägt er ein: bis zu 10 Schaden (Radius 4), schleudert hoch und setzt in Brand. | kampf, kontrolle |
| **Seelentausch** | `seelentausch` | Aktiv · 60 s | Tausche deinen Lebens-Anteil mit dem anvisierten Gegner (20 Blöcke). Nur, wenn er mehr Leben hat als du. | chaos, heilung |
| **Drachenatem** | `drachenatem` | Aktiv · 35 s | Speie 3 s lang Drachenfeuer (Kegel, 7 Blöcke): 0,75 wahrer Schaden alle 0,25 s an Gegnern darin. | kampf |
| **Avatar** | `avatar` | Aktiv · 60 s | 8 s lang: +50 % Größe, +30 % Schaden, kein Rückstoß und Regeneration II. | kampf, verteidigung |
| **Schwertkranz** | `schwertkranz` | Aktiv · 35 s | 6 Schwerter kreisen 8 s um dich. Alle 1,2 s schießt eines auf den nächsten Gegner (15 Blöcke): 3 Schaden. | fernkampf, kampf |
| **Sternenschritt** | `sternenschritt` | Aktiv · 30 s | Bis zu 3 Teleports (je 10 Blöcke) innerhalb von 6 s. Jeder hinterlässt eine Sternexplosion: 3 Schaden (Radius 2,5). | bewegung, kampf |
| **Erdbeben** | `erdbeben` | Aktiv · 40 s | 3 Bebenwellen über 3 s (Radius 8): Gegner am Boden erleiden je 3 Schaden und werden hochgeschleudert. | kampf, kontrolle |
| **Schutzflügel** | `schutzfluegel` | Aktiv · 45 s · nur 2v2 | Fliege sofort zu deinem Verbündeten (bis 40 Blöcke). Ihr beide seid 3 s unverwundbar. | bewegung, team, verteidigung |
| **Todesurteil** | `todesurteil` | Aktiv · 30 s | Markiere den anvisierten Gegner (20 Blöcke) für 5 s. Danach erleidet er 50 % des Schadens, den du ihm in der Zeit zugefügt hast, erneut als wahren Schaden. | kampf |
| **Ruf der Wildnis** | `ruf-der-wildnis` | Aktiv · 60 s | Ruft 3 Wölfe (12 Leben, 3 Schaden) und einen Eisengolem (40 Leben, 5 Schaden) für 15 s. | beschwoerung |

## ★★★★★★ Mythisch (15)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Riese** | `riese` | Passiv | Du wirst doppelt so groß: +16 Max. Leben, +40 % Nahkampfschaden, kein Rückstoß. Nachteil: −15 % Tempo, kein Ausweichen, riesige Trefferfläche. | chaos, kampf, verteidigung |
| **Alles oder Nichts** | `alles-oder-nichts` | Passiv | Du verursachst doppelten Schaden. Nachteil: −10 Max. Leben. | kampf |
| **Mondgravitation** | `mondgravitation` | Passiv | In deinen Kämpfen haben alle Spieler 60 % weniger Schwerkraft. Du erhältst +60 % Rückstoß und keinen Fallschaden. Nachteil: Du schwebst genauso. | bewegung, chaos, kontrolle |
| **Blutmond** | `blutmond` | Passiv | +40 % Lebensraub und +15 % Schaden. Nachteil: Im Kampf verlierst du 0,5 Leben pro Sekunde (nie unter 1). | heilung, kampf |
| **Seuchenträger** | `seuchentraeger` | Passiv | Deine Treffer infizieren: Infizierte verlieren 1 Leben pro Sekunde, können nicht geheilt werden und stecken Gegner in 3 Blöcken an – bis sie dich treffen. Nachteil: −4 Max. Leben. | chaos, kampf, kontrolle |
| **Doppelgänger** | `doppelgaenger` | Passiv | Zu jedem Rundenbeginn kämpft ein Klon mit deiner Ausrüstung an deiner Seite (20 Leben, 5 Schaden). Nachteil: −4 Max. Leben (geteilte Seele). | beschwoerung, chaos |
| **Zeitherrscher** | `zeitherrscher` | Passiv | +60 % Abklingzeit-Verkürzung (Maximum) und alle Fähigkeiten sind zu Rundenbeginn bereit. Nachteil: −20 % Schaden mit Waffen und Projektilen. | kampf |
| **Märtyrer** | `maertyrer` | Passiv · nur 2v2 | Wenn du fällst, explodierst du gewaltig: 10 Schaden (Radius 6), und dein Verbündeter wird voll geheilt. Nachteil: −4 Max. Leben. | kampf, team |
| **Gottmodus** | `gottmodus` | Aktiv · 60 s | 5 s unverwundbar mit +30 % Schaden. Nachteil: Danach 5 s lang 30 % langsamer und keine Heilung. | kampf, verteidigung |
| **Käfigkampf** | `kaefigkampf` | Aktiv · 60 s | Reißt für 8 s eine Steinmauer (Radius 7, 4 hoch) um dich aus dem Boden. Im Käfig verursachst du +20 % Schaden. Bedingung: Gegner in 7 Blöcken. | chaos, kontrolle |
| **Zeitstillstand** | `zeitstillstand` | Aktiv · 60 s | Hält die Zeit an: Alle Gegner in 12 Blöcken sind 3 s eingefroren und richten keinen Schaden an. Bedingung: mind. ein Gegner in Reichweite. | kontrolle |
| **Apokalypse** | `apokalypse` | Aktiv · 60 s | 6 s lang stürzt jede Sekunde ein Meteor auf jeden Gegner in 25 Blöcken (Warnung 0,75 s): je 4 Schaden, Radius 2,5. Bedingung: Gegner in Reichweite. | chaos, kampf |
| **Chaoswürfel** | `chaoswuerfel` | Aktiv · 40 s | Würfle! Zufällig: Gegner fliegen 12 Blöcke hoch · volle Heilung · Gegner blind und benommen · +250 Gold · 2 Eisengolems · Pech: du schrumpfst und machst −30 % Schaden. | chaos |
| **Schwarzes Loch** | `schwarzes-loch` | Aktiv · 60 s | Öffnet am Zielort (25 Blöcke) 4 s eine Singularität, die alle Spieler im Radius 10 anzieht. Gegner im Kern erleiden 2 wahren Schaden pro 0,5 s, am Ende explodiert sie (6 Schaden, Radius 4). Nachteil: zieht auch dich und Verbündete an. | chaos, kontrolle |
| **Drachenschwingen** | `drachenschwingen` | Aktiv · 60 s | 8 s lang kannst du fliegen und spuckst jede Sekunde Feuer auf den nächsten Gegner (20 Blöcke): 3 Schaden + Brand. Danach gleitest du sanft zu Boden. | bewegung, fernkampf |

## ★★★★★★★ Verflucht (6)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Gläserne Kanone** | `glaeserne-kanone` | Passiv | +120 % Schaden. Fluch: Du hast nur noch die Hälfte deines Max. Lebens (−10). | fluch, kampf |
| **Blutpakt** | `blutpakt` | Passiv | +60 % Schaden und +25 % Krit-Chance. Fluch: Du kannst dich überhaupt nicht heilen – keine Tränke, kein Lebensraub, keine Regeneration. | fluch, kampf |
| **Midasfluch** | `midasfluch` | Passiv | Jeder Treffer bringt dir 4 Gold, jeder Kill +150 Gold, dazu +50 % Goldbonus. Fluch: Dein Körper wird zu Gold – +35 % erlittener Schaden und −15 % Tempo. | fluch, gold |
| **Besessenheit** | `besessenheit` | Passiv | Ein Dämon treibt dich an: +45 % Tempo, +30 % Sprungkraft, +20 % Schaden. Fluch: Stehst du länger als 1,5 s still, verlierst du 1 Leben pro Sekunde. | bewegung, fluch |
| **Untot** | `untot` | Passiv | Einmal pro Runde stehst du nach einem tödlichen Treffer mit 40 % Leben wieder auf und bist 2 s unverwundbar. Fluch: −6 Max. Leben und keine natürliche Regeneration. | fluch, verteidigung |
| **Seelenhandel** | `seelenhandel` | Aktiv · 22 s | Opfere die Hälfte deines aktuellen Lebens: 6 s lang doppelter Schaden und +30 % Tempo. Fluch: Das Opfer ist echt – es kann dich nicht töten, aber auf 1 Leben bringen. | fluch, kampf |

## ★★★★★★★★ Secret (4)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Phönixherz** | `phoenixherz` | Passiv | Einmal pro Runde: Ein tödlicher Treffer lässt dich in Flammen wiedergeboren werden – volle Heilung, 3 s unverwundbar, und die Wiedergeburt schleudert alle Gegner in 6 Blöcken weg (6 Schaden). Dazu dauerhaft +6 Max. Leben. | secret, verteidigung |
| **Seelenschnitter** | `seelenschnitter` | Passiv | Jeder Kill und jeder Assist erntet eine Seele: dauerhaft +8 % Schaden, +2 Max. Leben und +3 % Tempo – für den Rest des Matches, ohne Obergrenze. Beim Ernten heilst du 6 Leben. | kampf, secret |
| **Weltenbrecher** | `weltenbrecher` | Aktiv · 55 s | Du zerschmetterst die Arena: Nach 1 s Aufladen trifft eine Schockwelle alle Gegner in 30 Blöcken – sie verlieren 35 % ihres aktuellen Lebens (mind. 4), werden hochgeschleudert und 3 s verlangsamt. | kampf, kontrolle, secret |
| **Zeitumkehr** | `zeitumkehr` | Aktiv · 40 s | Dreh die Zeit zurück: Du springst an deine Position und dein Leben von vor 5 Sekunden zurück (nur nach oben), alle Abklingzeiten deiner anderen Fähigkeiten laufen sofort ab und du erhältst 4 s Tempo II. | bewegung, secret, verteidigung |

## ★★★★★★★★★ Göttlich (4)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Zorn des Himmels** | `zorn-des-himmels` | Passiv | Jeder 5. volle Treffer ruft einen Blitz: 4 wahrer Schaden an allen Gegnern im Umkreis von 3 Blöcken. | kampf |
| **Aegis** | `aegis` | Passiv | Alle 8 s fängt ein goldener Schild den nächsten Treffer komplett ab und wirft ihn auf den Angreifer zurück. | verteidigung |
| **Waage der Götter** | `waage-der-goetter` | Passiv | Hast du weniger Leben als dein Gegner, machst du 25 % mehr Schaden. Hast du mehr, nimmst du 25 % weniger. | kampf, verteidigung |
| **Jüngster Tag** | `juengster-tag` | Aktiv · 30 s | Einmal pro Runde: 6 s lang wird es taghell. Alle Gegner leuchten durch Wände und können sich nicht heilen, du bist 20 % schneller. | kampf |

## ★★★★★★★★★★ Glitch (4)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Fehler 404** | `fehler-404` | Passiv | Du bekommst jede Runde eine andere zufällige epische Mutation. Welche, steht erst beim Rundenstart da. | chaos |
| **Lag** | `lag` | Passiv | 30 % des Schadens gegen dich kommen erst 3 s später an. Besiegst du vorher jemanden, wird dieser Schaden gelöscht. | verteidigung |
| **Copy & Paste** | `copy-paste` | Passiv | Zu jedem Rundenstart kopierst du eine zufällige passive Mutation deines Gegners, nur für diese Runde. | chaos |
| **Bluescreen** | `bluescreen` | Aktiv · 35 s | Der anvisierte Gegner sieht 2 s lang nur Bildfehler, und seine Hotbar wird 6 s durcheinandergewürfelt. | kontrolle |

## ★★★★★★★★★★★ Evolution (4)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|
| **Drachenei** | `drachenei` | Passiv | Ei: +2 Leben. 3 Kills: Babydrache, beißt alle 3 s für 1. 6 Kills: Feuerdrache, speit alle 4 s Feuer für 3. | kampf |
| **Rostige Klinge** | `rostige-klinge` | Passiv | Rostig: +3 % Schaden. 2 Rundensiege: geschärft, +10 %. 5 Rundensiege: lodernd, +18 % und setzt in Brand. | kampf |
| **Kokon** | `kokon` | Passiv | Kokon: 8 % weniger Schaden, 5 % langsamer. 4 Runden: Falter, 10 % schneller. 8 Runden: Königsfalter, dazu ein Doppelsprung (Schleichen in der Luft). | bewegung, verteidigung |
| **Saatkorn** | `saatkorn` | Passiv | Heilt 1 Leben alle 8 s. 30 geheilt: Spross, alle 5 s. 90 geheilt: Weltenbaum, alle 3 s, auch deinen Partner. | heilung |

