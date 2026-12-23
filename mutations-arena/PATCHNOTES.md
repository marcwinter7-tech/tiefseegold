# MutationsArena – Patch Notes 1.5.0

**Sechs neue Special-Arenen**
Jede mit eigenem Intro, eigener Musik und Klängen aus echten Minecraft-Sounds. Gekämpft wird auf echten Blöcken mit den normalen Texturen. Sie kommen wie bisher zufällig (8 % je Runde) und sicher bei Matchball. Im Admin-Tool: Linksklick = nächste Arena, Rechtsklick = Intro ansehen.

**Krakensturm** – ein Riesenkrake hält ein zerbrochenes Kriegsschiff über einem Strudel fest
- *Krakengriff*: Der Schatten auf dem Deck zeigt, wo der Arm einschlägt. Danach kann man auf dem Arm hochlaufen, Treffer darauf bringen je 5 Gold (höchstens fünfmal).
- *Monsterwelle*: Eine Wand aus Wasser rollt über das Schiff. Sicher ist man an einem der Masten oder unter Deck.
- Vier kleine Wrackteile reißt der Strudel immer wieder weg.

**Phönixhorst** – ein Nest mitten im Lavakrater, darüber der Phönix
- *Feuersturz*: Ein Streifen in der Mitte glüht auf, dann rast der Phönix hindurch. Die heiße Luft daneben trägt euch nach oben.
- *Wiedergeburt*: Wer als Erster fällt, steht einmal je Runde brennend wieder aus der Asche auf.
- Die Lava hebt und senkt sich und verschluckt dabei Nestrand und Brücken.

**Kippstadt** – über euch hängt eine zweite Stadt kopfüber
- *Kippen*: Die Schwerkraft dreht sich um, alle fallen auf den Platz der oberen Stadt und später wieder zurück.
- *Letzte Bahn*: Eine Straßenbahn rast über den Platz. Weg vom Gleis oder im richtigen Moment aufspringen.
- Am Ende klappen statt des Feuerrings die Straßen am Rand hoch.

**Albtraum-Jahrmarkt** – Karussell, Achterbahn, Buden und ein riesiges Clownsgesicht
- *Das Glücksrad*: Ein Feld gilt für alle. Herz heilt, Gold gibt 40 Gold, Schuh macht schnell, Feder gibt einen Doppelsprung, Kürbis setzt Kürbisse auf, Totenkopf verdoppelt den Schaden.
- *Entgleist*: Der Achterbahnzug rast über den Platz. Ausweichen oder oben aufspringen.
- Die Buden gehen reihum aus. Wer im Dunkeln stehen bleibt, nimmt Schaden. Das Pferdekarussell nimmt euch mit.

**Weltenbaum** – ihr kämpft auf einer Baumscheibe hoch in der Krone
- *Jahreszeitenwechsel*: Frühling heilt, Sommer macht schnell, Herbstwind schiebt, im Winter wird der Boden glatt.
- *Wurzelgriff*: Wurzeln brechen aus dem Boden, werfen hoch und bleiben als Bögen zum Klettern stehen.
- Der Rand verdorrt Stück für Stück und bricht ab, die Fläche wird immer kleiner.

**Neonfall** – eine Landeplattform mitten in der Neon-Megacity, bewacht vom Samurai-Titan ONI-9
- *Klingenschnitt*: Erst eine rote Linie, dann zerteilt der Titan die Plattform. Der Spalt bleibt einige Sekunden offen.
- *Systemabsturz*: Die ganze Stadt wird zur blau-pinken Gitterwelt, ihr springt viel höher und alle sind sichtbar. Raus aus den roten Feldern!
- *Verfolgungsjagd*: Ein Geldtransporter verliert sechs Goldkisten zu je 40 Gold, ein Hubschrauber schießt in seinen Scheinwerferkreis.
- Die Lichtstege links und rechts schalten sich Feld für Feld ab. Rot heißt: gleich weg.

**Technik**
- Das Resource Pack wird verlustfrei kleiner gepackt.

# MutationsArena – Patch Notes 1.4.1

**Mutationen**
- **Vampirfürst** abgeschwächt: Nahkampftreffer heilen nur noch 10 % des Schadens (vorher 20 %), Absorption höchstens 4 (vorher 6).
- **Eisengolems greifen jetzt Gegner an** – bei *Eisenwächter*, *Ruf der Wildnis* und *Chaoswürfel*. Außerdem laufen sie schneller, damit sie auch jemanden einholen.
- **Riese**: Für alle anderen bist du weiterhin doppelt so groß und auch am ganzen Körper treffbar. Du selbst behältst die normale Sicht und Reichweite und triffst Gegner wieder ganz normal. Das gilt für alle Karten, die dich größer machen.

**Special-Arenen**
- Bei **Matchball** (eine kämpfende Seite kann in der Runde ausscheiden) kommt jetzt immer eine Special-Arena mit Intro. In allen anderen Runden bleibt es bei 8 %.
- Abschaltbar in der config.yml: `special-arenen.matchball: false`.

# MutationsArena – Patch Notes 1.4.0

**Lobby-Radio**
- 10 neue Notenblock-Lieder, je rund 2 Minuten mit Strophe, Refrain, Solo und richtigem Ende:
  - Chill: *Regen auf Kupfer* (Lo-Fi), *Lagune bei Sonnenuntergang* (Bossa Nova), *Neonstraße* (Synthwave)
  - Jazz: *Mitternachtsbar* (Bar-Jazz), *Blue Creeper* (Swing), *Redstone-Rag* (Ragtime)
  - Episch: *Drachenthron*, *Letzte Herzen*
  - Party: *Goldhaufen-Funk*, *Taverne zum Enderauge*
- Alle Klänge stammen aus Minecraft, auch die neuen Trompeten-Notenblöcke.
- Das Radio spielt alle Lieder gemischt, ohne Wiederholung, bis jedes einmal lief.
- Neues Menü mit `/musik` oder über „Haustier & Musik“: Linksklick spielt ein Lied, Rechtsklick setzt es in Dauerschleife. Dazu Radio, nächstes Lied und Musik aus.
- Die fünf bisherigen Lieder bleiben als Klassiker. Sie laufen auch ohne Resource Pack.

# MutationsArena – Patch Notes 1.3.1

**Intros der Special-Arenen**
- Alle fünf Intros laufen deutlich flüssiger: ruhigere Kamera, weniger Datenverkehr, keine Ruckler mehr durch gerundete Drehungen.
- Das Intro startet erst, wenn die Umgebung geladen ist (höchstens 5 Sekunden länger schwarz).
- Schriftzüge fliegen sauber ein.
- Wer während eines Intros oder Kampfes neu verbindet, sieht die Kulisse wieder.

**Mitternachtsexpress**
- Die Gebirge ziehen gleichmäßig vorbei und überlappen sich nicht mehr.
- Der Kameraschwenk über den Zug ist ruhiger.

**Himmelswal**
- Die Flossen bleiben im Kampf am Wal.

# MutationsArena – Patch Notes 1.3.0

**Fünf Special-Arenen**
- **Ereignishorizont** – Sternen-Ruine vor einem Schwarzen Loch. Event *Sog*: zieht zum Loch, hohe Sprünge. Statt Feuerring bricht der Rand weg.
- **Himmelswal** – Kampf auf dem Rücken eines fliegenden Wals. Event *Blasloch*: Fontäne schleudert dich hoch.
- **Mitternachtsexpress** – zwei Züge rasen nebeneinander durch die Winternacht. Event *Tunnel*: schleichen, sonst trifft dich der Balken.
- **Blutmond-Kathedrale** – Event *Glockenschlag*: Wer im Mondlicht steht, macht mehr Schaden.
- **Hände des Titanen** – Event *Zorn des Titanen*: raus aus den Kreisen.
- Jede hat ein eigenes Intro mit Kamerafahrt, Titel, Himmel, Hintergrund und Sounds. VS und Countdown starten erst danach.
- 8 % Chance pro Runde, rein zufällig, nie zwei hintereinander und jede höchstens einmal pro Match. Verlierer können sie nicht auswählen. Einstellbar in der config.yml unter `special-arenen.chance`.

**Admin-Tool**
- Alle Arenen lassen sich als nächste Arena auswählen. Bei den Special-Arenen: Linksklick = nächste Arena, Rechtsklick = Intro sofort ansehen (auch `/arena intro <name>`).

# MutationsArena – Patch Notes 1.2.2

**Namensschilder**
- Im Kampf sieht man nur noch den Namen vom Teammate. Gegner und ihre Klone und Helfer haben kein Namensschild mehr.
- In der Vorbereitung, am Rundenende und beim Zuschauen sind alle Namen wie gewohnt da.

**Event-Meldung**
- Das Pop-up in der Bildmitte ist weg. Events stehen jetzt klein oben unter der Feuerring-Leiste: Symbol, Name mit Countdown und ein kurzer Satz, was zu tun ist.
- Läuft das Event, schrumpft die Meldung auf Name und Restzeit.

# MutationsArena – Patch Notes 1.2.1

**Draft-Fenster neu**
- Alle drei Kartentexte stehen jetzt gleichzeitig in einem breiten Feld unter den Karten, in normaler Schriftgröße und mit hervorgehobenen Zahlen. Über die Karten fahren muss man dafür nicht mehr.
- Man wählt wie gewohnt mit einem Klick auf die Karte.
- Größere Kartenbilder, weiße Namen und eine schmale Zeitleiste über die ganze Breite.
- Die beste Karte (ab Legendär) leuchtet sanft. Der Kreis beim Aufdecken und die Strahlen quer durchs Fenster sind weg.
- Lange Texte sind im Draft kürzer formuliert. An den Karten selbst hat sich nichts geändert, der volle Text steht weiter im Museum und am Fähigkeits-Item.

**Gute Karten nur noch im Chat**
- Zieht jemand eine Karte ab Legendär, steht das für alle im Chat. Auf dem Bildschirm der anderen erscheint nichts mehr, auch kein Feuerwerk und kein Blitz.

# MutationsArena – Patch Notes 1.2.0

**Karten-Animationen**
- Göttlich, Glitch und Evolution sind schärfer und laufen flüssiger.
- **Mythisch** und **Verflucht** sind nach dem gleichen Prinzip neu gemacht: Sonnenfinsternis mit Meteor, Runenkreis mit Ketten und Riesenauge.
- **Secret** hat eine komplett neue Szene: Die Karte wird zum Lichtpunkt, fünf Ringe rasten ein und drehen immer schneller, alles stürzt zusammen – und im Urknall entsteht eine Galaxie um deine Karte.
- Beim Drüberfahren über eine Karte sieht man keine Inventar-Kästchen mehr.
- Behoben: Wer den Draft mitten in einer Animation mit Escape geschlossen hat, konnte ein eingefrorenes Menü vor sich haben.

**Kampf und Shop**
- **Schild** (neu, 550 Gold): Fängt Treffer von vorn ab, bis seine Haltbarkeit leer ist, dann ist er einige Sekunden zerbrochen. Äxte schlagen ihn sofort weg, der Streitkolben trifft ihn doppelt. Drei Ausbaustufen für 350, 500 und 700 Gold: Haltbarkeit 16 → 24 → 34 → 46, und er ist schneller wieder da.
  - **Schildstoß:** stößt geblockte Angreifer zurück.
  - **Schilddornen:** wirft 10 % je Stufe des geblockten Schadens zurück.
- **Streitkolben:** 850 statt 1200 Gold, Dichte günstiger, Windkugeln 150 statt 180.
  - **Windstoß** (neu): Ein Schlag aus dem Fall wirft dich wieder hoch, rund 11 Blöcke auf Stufe I und 18 auf Stufe II. Dann kannst du gleich noch einmal zuschlagen.
- **Neue Rüstungs-Verzauberungen:** Schusssicher (Pfeile), Explosionsschutz, Feuerschutz und Stacheln.
- **Unsichtbarkeit** versteckt jetzt auch Rüstung, Waffe und Spuren.
- **Gläserne Kanone** abgeschwächt: +60 % Schaden (vorher +120 %) und −12 maximales Leben (vorher −10).
- **Blöcke** gibt es nicht mehr zu kaufen.

**Zu dritt**
- Es kämpfen immer nur 2 Spieler, der dritte schaut zu. Wer aussetzt, wechselt reihum.

**20 neue Cosmetics** (je 5 Kill-Effekte, Siegeseffekte, Spuren und Titel)
- Kill: Eisgrab (100 Kills), Meteoreinschlag (300 Kills), Schwarzes Loch (30 Siege), Drachenzorn (60 Siege), Himmelsgericht (750 Kills).
- Sieg, Spur und Titel: vom leichten Einstieg bis „Der Unsterbliche“ für 150 Siege. Einige gibt es nur, wenn du eine Göttlich- oder Glitch-Karte gezogen hast.

**Drachenzitadelle**
- Der Drache ist komplett neu gebaut, schlägt mit den Flügeln und speit Feuer.
- Vier riesige Vulkane mit Lava, Glut und Aschewolken stehen am Horizont.

**Lobby**
- **Jump'n'Run:** Du kannst jederzeit abbrechen (Item in der Hotbar), dann sind die Kontrollpunkte weg. Ohne neuen Kontrollpunkt verfallen sie nach 90 Sekunden von selbst.
- Das **Statistik-Buch** zeigt keine Mutationen mehr. Die Karten deines Partners siehst du nur in „Meine Mutationen“ und nur im 2 gegen 2.

**Für Admins**
- `/arena effekt <id>` zeigt ein Cosmetic an, ohne es freizuschalten. `/arena item <spieler> <id> [stufe]` gibt einen Shop-Gegenstand ohne Gold.

**Gut zu wissen**
- Das Resource Pack ist durch die schärferen Animationen größer geworden (rund 43 statt 22 MB).
- Für die Vulkane sollte die Sichtweite am Server auf mindestens 10 stehen.

---

# MutationsArena – Patch Notes 1.1.0

**3 neue Seltenheiten, je 4 Karten – mit eigener Vollbild-Animation**
- **Göttlich** (jede Karte nur einmal pro Match):
  - **Zorn des Himmels:** Jeder 5. volle Treffer ruft einen Blitz: 4 wahrer Schaden an allen Gegnern im Umkreis von 3 Blöcken.
  - **Aegis:** Alle 8 s fängt ein goldener Schild den nächsten Treffer komplett ab und wirft ihn auf den Angreifer zurück.
  - **Waage der Götter:** Hast du weniger Leben als dein Gegner, machst du 25 % mehr Schaden. Hast du mehr, nimmst du 25 % weniger.
  - **Jüngster Tag:** Einmal pro Runde: 6 s lang wird es taghell. Alle Gegner leuchten durch Wände und können sich nicht heilen, du bist 20 % schneller.
- **Glitch:**
  - **Fehler 404:** Du bekommst jede Runde eine andere zufällige epische Mutation. Welche, steht erst beim Rundenstart da.
  - **Lag:** 30 % des Schadens gegen dich kommen erst 3 s später an. Besiegst du vorher jemanden, wird dieser Schaden gelöscht.
  - **Copy & Paste:** Zu jedem Rundenstart kopierst du eine zufällige passive Mutation deines Gegners, nur für diese Runde.
  - **Bluescreen:** Der anvisierte Gegner sieht 2 s lang nur Bildfehler, und seine Hotbar wird 6 s durcheinandergewürfelt.
- **Evolution** (kommt nur in den ersten Drafts und wächst in 3 Stufen mit):
  - **Drachenei:** Ei: +2 Leben. 3 Kills: Babydrache, beißt alle 3 s für 1. 6 Kills: Feuerdrache, speit alle 4 s Feuer für 3.
  - **Rostige Klinge:** Rostig: +3 % Schaden. 2 Rundensiege: geschärft, +10 %. 5 Rundensiege: lodernd, +18 % und setzt in Brand.
  - **Kokon:** Kokon: 8 % weniger Schaden, 5 % langsamer. 4 Runden: Falter, 10 % schneller. 8 Runden: Königsfalter, dazu ein Doppelsprung (Schleichen in der Luft).
  - **Saatkorn:** Heilt 1 Leben alle 8 s. 30 geheilt: Spross, alle 5 s. 90 geheilt: Weltenbaum, alle 3 s, auch deinen Partner.
- Entwickelt sich eine Evolution-Karte mitten im Match, gibt es eine eigene Verwandlungs-Animation.
- Neue Klänge für alle drei, nur aus echten Minecraft-Aufnahmen gemischt.

**100 neue Mutationen**
- 40 gewöhnliche, 35 ungewöhnliche und 25 seltene. Insgesamt gibt es jetzt 289 Mutationen (vollständige Liste: docs/MUTATIONEN.md).

**Mehr Abwechslung beim Ziehen**
- Karten, die du zuletzt gesehen hast, kommen deutlich seltener – auch über mehrere Matches hinweg.

**Siegerehrung**
- Platz 1, 2 und 3 stehen immer auf ihrem Podestplatz, Platz 4 immer in der Mülltonne. In der Sternwarte wurden Platz 2 und 3 bisher vor und hinter das Podest gestellt, das ist behoben. Die Reihenfolge richtet sich danach, wer am längsten überlebt hat.

**Admin-Tool**
- Neu: „Karte ziehen (mit Animation)“ (auch `/arena karten`). Jede Karte anklicken und sofort mit ihrer Animation ziehen. Danach öffnet sich im Testmodus die Liste wieder.

**Sonstiges**
- Das Mutationsmuseum ist in beiden Lobbys größer und zeigt alle Karten.
- Das Resource Pack ist durch die Animationen größer geworden (rund 22 statt 8 MB).

---

# MutationsArena – Patch Notes 1.0.5

**Drachenzitadelle repariert**
- **Siegerehrung:** Felsen, Hügel und Lava, die in den Thronsaal ragten, sind weg.
- **Ketten** (Kronleuchter, Drachenherz, Brücke) sind jetzt echte Ketten statt grauer Blöcke.
- **Feuertor:** hat jetzt den Portal-Wirbel, ist offen und macht dich beim Durchlaufen bereit. Die Kettenbrücke dorthin ist ohne Springen begehbar.
- **Museum:** Die Treppe ist frei, das Gewölbe hell, alle Mutationen sind da.
- **Parkour „Drachenspirale“:** komplett neu gebaut mit 60 kurzen Sprüngen, Ruheplattformen und 2 Kontrollpunkten – von einem Bot komplett durchgesprungen. Eigene Bestzeiten auf der Tafel der Zitadelle. Aufhören: beim Fallen schleichen.
- **Beide Lobbys sind immer komplett** (Museum, Trophäen, Rangliste, Parkour, Portal), egal welche gerade aktiv ist.

---

# MutationsArena – Patch Notes 1.0.4

- **Drachenzitadelle komplett:** jetzt auch mit
  - **Trophäen** in den Wandregalen des Thronsaals (großer Pokal am Eingang),
  - **Ranglistentafel** im Burghof,
  - **Museum** im Gewölbe unter dem Burghof (Treppe westlich vom Südweg),
  - **Sternenpfad-Parkour** als Spirale um das Drachenherz hinauf.
- Beim Lobby-Wechsel ziehen Trophäen, Tafel, Museum und Parkour automatisch mit um.
- Neuer Admin-Befehl `/arena lobbywechsel` wechselt die Lobby sofort.

---

# MutationsArena – Patch Notes 1.0.3

- **🐉 Zweite Lobby: Drachenzitadelle** – schwarze Burg auf einem schwebenden Berg mit Drachenherz, kreisendem Drachen mit Feueratem, Thronsaal (Siegerehrung), Schmiede (Händler), Altarturm, Kettenbrücke zum Feuertor, Lava-Fällen und Abendrot.
- **Lobby wechselt alle 3 Matches** zwischen Sternwarte und Drachenzitadelle (`lobby.wechsel-alle-matches` in der Config). Nach jedem Match steht im Chat, wie viele Matches es noch bis zum Wechsel sind.
- In der Zitadelle: bereit werden durchs Feuertor, Siegerpodest und Mülltonne im Thronsaal.
- Sternenpfad, Trophäenraum, Ranglistentafel und Museum bleiben in der Sternwarte.

---

# MutationsArena – Patch Notes 1.0.2

- **👑 Drei Boss-Haustiere:**
  - **Mini-Wither** (30 Siege): schwebt neben dir
  - **Mini-Enderdrache** (50 Siege): fliegt dir hinterher und schlägt mit den Flügeln
  - **Mini-Warden** (100 Siege): stapft neben dir her
  - Alle drei sind harmlos: kein Boss-Balken, keine Explosionen, keine Dunkelheit.

---

# MutationsArena – Patch Notes 1.0.1

- **🐾 Lobby-Haustiere:** Ein Begleiter folgt dir in der Lobby. Auswahl über die Leine in der Hotbar oder mit `/haustier`.
  - Sofort verfügbar: Baby-Fuchs und Kätzchen
  - Axolotl: 1 Sieg · Frosch: 3 · Biene: 5 · Allay: 8 · Baby-Panda: 12 · Papagei: 15 · Baby-Sniffer: 20 Siege
  - Rechtsklick auf dein Haustier = Herzchen
- **🎵 Lobby-Musik zum Wechseln:** 5 eigene Notenblock-Lieder (Sternenwalzer, Kupferglocken, Nachtwind, Arena-Groove, Pixelparty) oder aus. Auswahl im selben Menü oder mit `/musik`. Die Lautstärke stellst du unter „Musikblöcke“ ein.
- **Längere Matches:**
  - 2 gegen 2: 36 Leben pro Team, eine Niederlage kostet alle 4 Runden 1 Leben mehr. Das sind im Schnitt etwa doppelt so viele Runden (≈ 16 statt 8).
  - Jeder gegen jeden: 22 Leben, alle 3 Runden 1 mehr. Das sind etwa 25 % mehr Runden (≈ 12 statt 10).
- **Jumpscare** erst nach 30 statt 15 Sekunden.

---

# MutationsArena – Patch Notes 1.0.0

Alles, was seit unserer letzten gemeinsamen Runde neu ist.

---

## ⚔️ Kampf – längere, taktischere Runden

- **Normales Kampfsystem statt 1.8-PvP:** Es gibt wieder den Schlag-Cooldown. Das Schwert schlägt 1,6-mal pro Sekunde, wie in Vanilla.
- **Spammen lohnt sich nicht mehr:** Halb aufgeladene Schläge machen weniger Schaden.
  - Kritische Treffer gibt es erst ab 90 % Aufladung.
  - Treffer-Effekte von Mutationen (z. B. „jeder 3. Treffer“ oder „setzt in Brand“) lösen erst ab 85 % aus.
- **15 Herzen statt 10** für jeden Spieler im Match. Mutationen mit Extra-Leben kommen obendrauf.
- **35 % weniger Schaden** gegen Spieler, egal ob von Waffen, Bögen oder Fähigkeiten. Nur der Feuerring macht weiter vollen Schaden.

## 💰 Balancing

**Mehr Gold:**

| | Vorher | Jetzt |
|---|---|---|
| Startgold | 500 | 650 |
| Grundeinkommen pro Runde | 300 | 400 |
| Zusätzlich je Runde | +25 | +35 |
| Rundensieg | 200 | 250 |

**Bogen-Verzauberungen doppelt so teuer** (der Bogen war zu stark):

| | Vorher | Jetzt |
|---|---|---|
| Stärke I–V | 150 / 220 / 300 / 400 / 550 | 300 / 440 / 600 / 800 / 1100 |
| Schlag I–II | 200 / 350 | 400 / 700 |
| Flamme | 300 | 600 |

**Heilung teurer:**

| | Vorher | Jetzt |
|---|---|---|
| Goldener Apfel | 150 | 225 |
| Wurftrank der Heilung | 120 | 180 |
| Trank der Regeneration | 160 | 230 |
| Heilkristall (Talisman) | 280 | 380 |

**Team-Mutationen** kommen im Modus „Jeder gegen jeden“ nicht mehr in der Ziehung vor.

## 🃏 Karten und Mutationen

- **Mythisch, verflucht oder Secret bleibt geheim:** Alle anderen sehen nur noch „Name hat eine mythische / verfluchte / Secret-Karte gezogen!“. Welche Karte es ist, sieht nur, wer sie gezogen hat.
- **Buch „Meine Mutationen“ im Teammodus:** Unten stehen jetzt auch die Mutationen deines Partners.

## ✅ Vorbereitung und Bereit

- **Durch das Sternentor laufen = bereit.** Der Knopf in der Hotbar funktioniert weiterhin.
- **Jumpscare für Nachzügler 👻:** Sind alle anderen bereit und eine Person trödelt länger als 15 Sekunden, bekommt nur diese Person einen Jumpscare. Das ist ein gruseliges Gesicht über den ganzen Bildschirm mit einem lauten Schrei. Danach kommt er alle 20 Sekunden wieder, bis sie bereit ist.
- **Arena-Wahl:** Wer die letzte Runde verloren hat, darf zwischen zwei Arenen wählen.
  - Im Modus „Jeder gegen jeden“ wählt der Spieler mit den wenigsten Leben.
  - Das Menü öffnet sich automatisch, sonst mit `/arenawahl`. Es gibt auch einen Zufalls-Knopf.
  - Wer nicht wählt, bekommt nach 20 Sekunden oder sobald alle bereit sind eine zufällige der beiden.

## 👀 Zuschauen

- **Zuschauen im Modus „Jeder gegen jeden“:** Wer schon raus ist, kann den anderen Kampf live verfolgen.

## 🏆 Matchende

- **Die Top 3 stehen auf dem Podest.** Die Statuen, die vorher die Plätze blockiert haben, stehen jetzt auf eigenen Sockeln daneben.
- **Platz 4 landet in der Mülltonne 🗑️.** Dazu gibt es ein Schild „4. PLATZ – ab in die Tonne“, Rauch, summende Fliegen und ein enttäuschtes „Nö“ vom Dorfbewohner.

## 🕺 Emotes (neu)

Taste **F** öffnet außerhalb des Kampfes das Emote-Menü, alternativ `/emote <name>`.

| Emote | Befehl | Was passiert |
|---|---|---|
| **6-7** | `/emote 67` | Die Arme gehen abwechselnd hoch und runter, über den Händen springen eine 6 und eine 7, dazu ein Bassbeat. |
| **Twerk** | `/emote twerk` | Blitzschnelles Ducken zum Beat, am Ende Applaus. |
| **Toter Fisch** | `/emote fisch` | Flach auf dem Boden zappeln, mit „*flop*“. |
| **Auslachen** | `/emote lachen` | Mit dem Finger zeigen und kaputtlachen: „HAHA“. |
| **Hühnertanz** | `/emote huhn` | Mit Flügel-Armen hüpfen, „gack!“, und am Ende wird ein Ei gelegt. |

Bewegen oder Schaden bricht das Emote ab. Wer sich selbst sehen will, drückt F5.

## 🏛️ Lobby

- **Ranglistentafel** in der Ruhmeshalle:
  - Zeigt die Top 10 und wechselt alle 8 Sekunden die Kategorie: Siege, Kills, K/D, Schaden, Sternenpfad (Parkour-Bestzeit) und Glückskind (gezogene Sonderkarten).
  - Mit Rechtsklick blätterst du selbst weiter.
- **Trophäenraum** hinter der Ruhmeshalle, über eine kleine Brücke erreichbar:
  - Jeder Matchsieg bekommt einen eigenen Pokal mit Name, Modus und Datum, der sich in der Vitrine langsam dreht.
  - 🟨 Gold: normaler Sieg
  - 🟪 Amethyst: Sieg ohne eine einzige verlorene Runde
  - 🟦 Diamant: Sieg mit einer Secret-Karte
  - In der Mitte steht die Tafel „Meiste Pokale“.
- **Sternenpfad (Jump & Run):** Ein Parcours über die schwebenden Inseln mit Timer, Kontrollpunkten und Bestzeiten. Er startet am Balkon an der Ostkante.
  - Der unmögliche Sprung ist repariert. Alle Sprünge sind nachgemessen und machbar.
  - Der Parcours ist **doppelt so lang**, mit 6 Kontrollpunkten und drei neuen Abschnitten:
    - **Himmelsleiter:** eine hohe Säule zum Hochklettern.
    - **Planetenring:** leuchtende Steine im Bogen um den Kristallplaneten.
    - **Sternschnuppe:** ein Sturzflug in Sprüngen hinab zum Ziel auf der großen Ruineninsel.
  - Neue Rekorde werden für alle angesagt.
- **Geländer am Sonnensystem** ist jetzt symmetrisch.

## 🔧 Für den Server-Admin

- Die `config.yml` wird beim Start automatisch auf die neuen Werte für Gold, Kampf, Herzen und Schaden umgestellt. Alle anderen Einstellungen bleiben erhalten.
- Neue Einstellungen:
  - `kampf.herzen: 15`
  - `kampf.schaden-faktor: 0.65`
  - `kampf.angriffs-tempo: 4` (mit `1024` gibt es das alte 1.8-PvP zurück)
  - `zeiten.arena-wahl: true`
  - `zeiten.arena-wahl-sekunden: 20`
- Neue Befehle: `/emote`, `/arenawahl`
- Neue Dateien im Plugin-Ordner: `trophies.yml` (Pokale) und `parkour.yml` (Bestzeiten)
- **Beim Update:** Die alte `MutationsArena-1.1.x.jar` aus dem `plugins`-Ordner löschen, dann die neue `MutationsArena-1.0.0.jar` hochladen.
