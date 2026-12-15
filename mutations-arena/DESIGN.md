# MutationsArena – Design-Dokument (verbindlich für alle Mitwirkenden)

Paper-Plugin für Minecraft **1.21.x** (kompiliert gegen paper-api 1.21.11, Java 21), läuft als
eigenständiges Plugin neben "ChallengeMC". Sprache aller Texte im Spiel: **Deutsch**.
Texte im Spiel nutzen Adventure/MiniMessage (`net.kyori.adventure`), nie `ChatColor`/`§`.

Kurz: 4 Spieler, rundenbasiertes **reines PvP** in wechselnden, detailreich gebauten Arenen.
Zwischen den Runden stehen alle in einer gemeinsamen **Lobby** (kein Schaden möglich), kaufen im
**Shop** mit **Gold** ein und ziehen in Draft-Runden **Mutationen** (Fähigkeits-Karten) aus
**6 Seltenheitsstufen**. Kampf wie **altes PvP** (kein Schlag-Cooldown). Modi: **2v2** und **1v1v1v1**.

---

## 1. Projektstruktur und Zuständigkeiten

```
src/main/java/de/marc/arena/
  api/       Verträge (Rarity, StatType, PlayerStats, DamageInfo, Mutation, MutationRegistry,
             GameContext, ArenaService, ArenaInstance, ArenaInfo, ArenaMode, MutationKind)
             -> NICHT ändern ohne Absprache. Fehlt etwas: im Abschlussbericht melden und
                lokal umgehen (z. B. eigene Hilfsklasse im eigenen Paket).
  arena/     Welt, Lobby, Arenen, Rotation, Feuerring/Border, Arena-Ereignisse   (Arena-Agent)
             Einstieg: de.marc.arena.arena.ArenaManager implements ArenaService,
                       Konstruktor ArenaManager(JavaPlugin plugin)
  mutation/  Alle Mutationen                                                     (Mutations-Agent)
             Einstieg: de.marc.arena.mutation.MutationCatalog.registerAll(MutationRegistry)
  game/      Plugin-Hauptklasse, Match-Ablauf, Teams, Leben, Gold, Shop, Draft,
             Schadens-Pipeline, Altes PvP, Scoreboard, Befehle, Statistiken    (Kern-Agent)
             Hauptklasse: de.marc.arena.game.MutationsArenaPlugin
src/main/resources/plugin.yml, config.yml                                         (Kern-Agent)
tools/check.sh <paket>   isolierter Compile-Check (arena | mutation | game | all)
tools/stubs/             Platzhalter, damit game ohne die anderen Pakete kompiliert
```

Jeder Agent schreibt **nur in sein eigenes Paket** (plus eigene Werkzeuge unter `tools/<paket>-*`).
Kompilieren immer mit `tools/check.sh <paket>` (nicht `mvn` – mehrere Agenten arbeiten parallel).

---

## 2. Welt-Layout

* Eine eigene, leere Void-Welt `mutationsarena` (eigener ChunkGenerator ohne Terrain, Biom PLAINS
  oder passend), vom Arena-Paket erstellt.
* Gamerules der Welt (setzt das Arena-Paket): doMobSpawning=false, doDaylightCycle=false,
  doWeatherCycle=false, doFireTick=false, mobGriefing=false, keepInventory=true,
  doImmediateRespawn=true, announceAdvancements=false, naturalRegeneration=false,
  showDeathMessages=false, spawnRadius=0, doTileDrops=false, doEntityDrops=false.
* **Lobby** um (0, 100, 0). **Arena-Slot i** (i = 0..3) mit Mittelpunkt bei (1000·(i+1), 100, 0).
  Slot 3 ist zum Anschauen/Testen gedacht (`/arena build`).
* Bauvolumen einer Arena: horizontal Radius ≤ 40 um den Mittelpunkt, vertikal y 60..170.
* Unter `voidY()` (meist center.y − 25) gilt ein Spieler als rausgefallen und scheidet aus.

---

## 3. Match-Ablauf

```
/arena start 2v2|ffa
  -> Alle in die Lobby, Teams festlegen (Team-Menü oder zufällig), Startgold 500
  -> Runde 1..n:
       VORBEREITUNG (Lobby, 25 s; in Draft-Runden 45 s)   Shop offen; Draft falls fällig
           Währenddessen baut ArenaService die nächste Arena der Rotation (prepare)
       ANKÜNDIGUNG (3 s) Titel: Arena-Name + Beschreibung, Teleport, Countdown 3-2-1 (eingefroren)
       KAMPF (bis eine Seite übrig ist)   Feuerring schließt sich, Goldhaufen erscheint
       RUNDENENDE (4 s)  Sieger-Titel, Gold, Leben abziehen, zurück in die Lobby
  -> Matchende: letzte Seite mit Leben > 0. Siegerfeier (Titel, Feuerwerk), Statistik im Chat,
     Hall of Fame (stats.yml), alle zurück in die Lobby.
```

* **Leben:** Jede Seite (2v2: Team; FFA: Spieler) startet mit **20 Leben**. Verlierer einer Runde
  verlieren `2 + runde / 2` (ganzzahlig) Leben. 0 Leben = ausgeschieden.
* **Kampf-Ende:** Runde endet, wenn in einer Arena-Instanz nur noch eine Seite lebt.
  Sicherheitslimit 150 s: dann gewinnt die Seite mit dem meisten Rest-Leben (HP-Summe in %).
* **Tod in der Runde:** kein echter Tod, kein Drop. Der Spieler wird Zuschauer (Spectator-Modus,
  folgt einem lebenden Teamkameraden bzw. schaut über die Arena) bis zum Rundenende.
* **2v2:** eine Arena (Slot 0), Seite 0 = Team Rot, Seite 1 = Team Blau.
* **FFA (1v1v1v1):** Farben Rot, Blau, Grün, Gelb.
  * 4 Lebende: **zwei Duelle gleichzeitig** in Slot 0 und Slot 1 (beide mit derselben Arena).
    Paarungen rotieren (Round-Robin), dieselbe Paarung möglichst nicht zweimal hintereinander.
  * 3 Lebende: ein Dreier-Kampf (sides = 3) in Slot 0.
  * 2 Lebende: Duell.
  * Verlierer jedes Kampfes verlieren Leben, wie oben.
* Zu Testzwecken darf ein Match auch mit weniger Spielern gestartet werden (`/arena start ffa`
  mit 2 Spielern, `/arena start 2v2` mit 2 Spielern = 1v1 als Teams).

---

## 4. Gold

| Ereignis | Gold |
|---|---|
| Startgold | 500 |
| Grundeinkommen jede Runde (alle) | 300 |
| Runde gewonnen | +200 |
| Kill | +150 |
| Assist (Schaden am Opfer in den letzten 8 s) | +75 |
| Verliererbonus | +100 pro Niederlage in Folge (max. +400) |
| Goldhaufen (erscheint 30 s nach Kampfbeginn an `randomPointInRing()`) | +100 für den Aufsammler |

`GOLD_BONUS` (Stat) erhöht alle Einnahmen außer Startgold.

---

## 5. Shop (Kern-Agent)

Geöffnet in der Lobby über ein Smaragd-Item in der Hotbar oder `/shop`. Gekaufte **Ausrüstung bleibt**
für das ganze Match (wird beim Rundenstart wieder angelegt). **Verbrauchsgüter** sind weg, wenn sie
benutzt wurden; Reste bleiben. In der Lobby hat der Spieler nur die Lobby-Hotbar
(Shop, Draft, Statistik), die Kampfausrüstung wird zum Rundenstart wiederhergestellt.

Kategorien (Preise balanciert, ungefähr):
* **Waffen** (Stufen, jede ersetzt die vorige): Schwert Holz→Stein→Eisen→Diamant→Netherit; Axt;
  Dreizack; Streitkolben (Mace).
* **Fernkampf:** Bogen, Armbrust, Pfeile (normal, Gift, Langsamkeit, Spektral), Bogen-Upgrades.
* **Rüstung:** jedes Teil einzeln, Stufen Leder→Kette→Eisen→Diamant→Netherit.
* **Verzauberungen** als Upgrades: Schärfe, Schutz, Stärke (Bogen), Rückstoß, Flamme, Federfall …
* **Verbrauchsgut:** Goldapfel, Heiltrank (Wurf), Stärke-/Tempotrank, Enderperle, Spinnennetz,
  Schneebälle, Windkugeln, Wolle (Baublöcke), TNT (kein Blockschaden).
* **Talismane** (max. 3 gleichzeitig, dauerhaft): reine Stat-Items über `PlayerStats`, z. B.
  "Vampirzahn" +8 % Lebensraub, "Eisenherz" +4 Max-Leben, "Windfeder" +10 % Tempo …
* **Reroll-Token** für den Draft (teuer, z. B. 400).

---

## 6. Draft und Mutationen

* **Draft-Runden:** vor den Runden **1, 3, 5, 8, 11, 14** (also max. 6 Mutationen pro Spieler).
* Jeder Spieler bekommt **3 Karten** (keine Dubletten, keine schon besessenen, nur im Modus erlaubte),
  wählt **eine**. **1 freier Reroll** pro Draft (alle 3 neu), weitere über Reroll-Token.
  Wer bis zum Ende der Vorbereitung nicht wählt, bekommt eine zufällige der 3.
* Im 2v2 sieht man die Karten des Teamkameraden (Absprache für Kombos).
* **Seltenheit pro Karte** (jede Karte einzeln gewürfelt), nach Draft-Nummer:

| Draft | Gewöhnlich | Ungewöhnlich | Selten | Episch | Legendär | Mythisch |
|---|---|---|---|---|---|---|
| 1 (R1)  | 55 | 35 | 10 |  0 |  0 |  0 |
| 2 (R3)  | 30 | 40 | 25 |  5 |  0 |  0 |
| 3 (R5)  | 10 | 30 | 35 | 20 |  5 |  0 |
| 4 (R8)  |  0 | 15 | 35 | 32 | 15 |  3 |
| 5 (R11) |  0 |  5 | 25 | 35 | 27 |  8 |
| 6 (R14) |  0 |  0 | 10 | 35 | 40 | 15 |

* Ziehen von Legendär/Mythisch: großer Effekt (Sound, Titel, Partikel, Chat-Meldung an alle).
* **Aktive Mutationen** geben ein Fähigkeits-Item (Icon = `icon()`, Name, Beschreibung, PDC-Tag),
  das der Kern beim Rundenstart in die Hotbar legt (Slots von rechts: 8, 7, 6 …). Rechtsklick =
  `onActivate()`. Abklingzeit = `cooldownSeconds() · (1 − min(0.6, COOLDOWN_REDUCTION))`,
  angezeigt über `player.setCooldown(material, ticks)` und Actionbar.
* Mutations-Instanzen sind pro Spieler; Hooks siehe `api/Mutation.java`.

### Seltenheiten – Leitlinie für die Stärke
1. **Gewöhnlich** – kleine, solide Werte (+6–10 %), einfache Trigger.
2. **Ungewöhnlich** – spürbare Werte, kleine Trigger-Effekte, erste einfache Aktive.
3. **Selten** – klare Spielstil-Prägung, gute Aktive (Dash, Haken, Schild).
4. **Episch** – starke Mechaniken, verändern Kämpfe (Klone, Zeitlupe, Kettenblitze).
5. **Legendär** – Build-definierend, spektakulär (Wiederauferstehen, Meteor, Seelentausch).
6. **Mythisch** – absurd und kampfentscheidend, mit Nachteil oder Bedingung, sehr selten
   (Arena umgestalten, Gottmodus für 5 s, Riese werden …).

---

## 7. Kampf – "altes PvP" (Kern-Agent)

* Kein Schlag-Cooldown: Attribut ATTACK_SPEED sehr hoch (z. B. Basis 1024) während des Matches.
* Kein Schwung-Angriff (Sweep) – Sweep-Schaden abbrechen, Sweep-Partikel unterdrücken soweit möglich.
* maximumNoDamageTicks = 20 (klassischer Treffer-Takt). Keine Schilde im Shop.
* Hunger aus: Nahrung bleibt 20 (FoodLevelChangeEvent abbrechen), Sättigung 5.
* Natürliche Regeneration aus; zu Beginn jeder Runde volles Leben, Effekte entfernt.
* Feuer/Lava/Fall/Void/Feuerring verursachen normalen Schaden und laufen durch die Pipeline (ohne Angreifer;
  Kill wird dem letzten Angreifer der letzten 10 s zugeschrieben).
* Teamschaden aus. Eigene/verbündete Beschwörungen greifen nicht an und können nicht getroffen werden
  vom eigenen Team.
* In der Lobby: Adventure-Modus, kein Schaden, kein Hunger, keine Blöcke ändern.
* In Arenen: Blöcke abbauen nur, wenn ein Spieler sie in dieser Runde gesetzt hat. Explosionen
  zerstören keine Blöcke. Spieler-Blöcke werden am Rundenende entfernt (Kern verfolgt sie).

### Schadens-Pipeline (Kern implementiert, Mutationen verlassen sich darauf)

Für jeden Schaden an einem kämpfenden Spieler (und an Beschwörungen):
1. Lobby / keine Kampfphase / Teamschaden → abbrechen.
2. `DamageInfo` aus dem Event bauen (Angreifer = direkter Spieler, Schütze des Projektils oder Besitzer
   der Beschwörung).
3. Ausweichen: `DODGE_CHANCE` des Opfers (max. 0,5) → abbrechen, Anzeige "Ausgewichen!".
4. Angreifer-Werte: `× (1 + DAMAGE + MELEE_DAMAGE | PROJECTILE_DAMAGE)`, `+ FLAT_DAMAGE`,
   Krit-Wurf `CRIT_CHANCE` → `× (1,5 + CRIT_DAMAGE)` und `critical = true`.
5. `onAttack(info)` aller Mutationen des Angreifers (nicht bei Fähigkeitsschaden).
6. `onDamaged(info)` aller Mutationen des Opfers.
7. Wenn nicht `trueDamage`: `× (1 − min(0,75, DAMAGE_REDUCTION des Opfers))`.
8. Abgebrochen → Event abbrechen. Sonst Schaden setzen (Rüstung wirkt danach normal).
9. Tödlich? → `onLethalDamage` des Opfers; true → überlebt mit ≥ 1 HP. Sonst ausscheiden
   (Kill, Assists, `onKill`/`onAssist`/`onDeath`/`onAllyDeath`).
10. Danach: Lebensraub (`LIFESTEAL` × Endschaden, über `heal`), Dornen (`THORNS` × Endschaden als
    wahrer Fähigkeitsschaden an den Nahkampf-Angreifer).

---

## 8. Arenen (Arena-Agent)

Mindestens diese **6 Arenen**, jede **detailreich und wunderschön** (Paletten aus mehreren
Blocksorten, Treppen/Stufen/Mauern für Formen, Beleuchtung, Pflanzen, Ketten, Laternen, Banner,
Statuen, Ruinen, Hintergrund-Kulisse außerhalb des Kampfbereichs):

1. **Säulenhalle** – antiker Tempel, Säulenreihen als Deckung, Nahkampf-Arena.
2. **Schwebende Inseln** – Inseln über dem Nichts, schmale Brücken, Rückstoß ist tödlich.
3. **Lavagrube** – Mitte über Lava, schmale Brücken und Plattformen, Lava-Geysire als Ereignis.
4. **Labyrinth** – enge Gänge mit Hecken/Mauern, Sicht eingeschränkt, Türme an den Ecken.
5. **Eisfeld** – Packeis (rutschig), Eisschollen, Schnee, Eiszapfen.
6. **Unterwasser-Dom** – Glaskuppel am Meeresgrund, Korallen, Seegras, Prismarin; innen Luft,
   Wasserkanäle; außen Meer mit Fischen/Kulisse. Passt zum Dreizack.
* Bonus, wenn Zeit bleibt: weitere Arenen (z. B. Nether-Festung, Pilzwald, Amethyst-Höhle).

**Rotation:** zufällig, alle kommen einmal dran, bevor sich eine wiederholt, nie zweimal hintereinander.

**Feuerring + Border** (wie die Feuerwand im LoL-Arena-Modus):
* 0–35 s: Ring auf vollem Radius der Arena (Spielfeld-Radius, z. B. 24–30).
* 35–80 s: schrumpft gleichmäßig auf ~4 Blöcke Radius; bleibt dann dort.
* Sichtbar als **Feuerwand**: dichte Flammen-/Lava-Partikelsäulen am Ringrand und eine pro Spieler
  gesetzte WorldBorder (`player.setWorldBorder(...)`, Bukkit.createWorldBorder) als rote Wand.
* Außerhalb: Feuerschaden, steigend (1 → 2 → 4 HP pro Sekunde), Spieler brennt sichtbar.
* Ab und zu passt jede Arena ihre eigenen **Ereignisse** an (z. B. Lava-Geysir, Eiszapfen fallen,
  Brücke bricht kurz, Strömung) – dosiert, nicht zu häufig, fair angekündigt (Partikel/Sound vorher).

**Lobby:** groß, schön, atmosphärisch (z. B. schwebende Insel mit Hof, Brunnen, Bäumen, Bänken,
Laternen), Platz für 4 Spieler + Deko, Ausblick. Kein Schaden. Ein deutlich sichtbarer Bereich für
"Shop" (Deko-Stand) – der Kern öffnet den Shop über Item/Befehl.

---

## 9. Befehle und Rechte (Kern-Agent)

```
/arena start <2v2|ffa>     Match starten (alle Online-Spieler)       arena.admin
/arena stop                Match abbrechen                           arena.admin
/arena teams               Team-Menü (vor dem Start)                 arena.admin
/arena skip                Aktuelle Phase überspringen               arena.admin
/arena lobby               Alle in die Lobby holen                   arena.admin
/arena build <id>          Arena in Slot 3 bauen und hinteleportieren arena.admin
/arena tp <id|lobby>       Teleport                                  arena.admin
/arena list                Arenen und Rotation                       arena.admin
/arena give <spieler> <mutation-id>  Mutation geben (Test)          arena.admin
/arena mutations           Katalog aller Mutationen (Menü, nach Seltenheit)   alle
/shop                      Shop (nur Lobby)                          alle
/draft                     Draft-Menü öffnen (falls fällig)          alle
/stats                     Statistiken / Hall of Fame                alle
```

---

## 10. Anzeige

* **Scoreboard** (rechts): Runde, Phase + Restzeit, Leben aller Seiten (farbig), eigenes Gold, K/D.
* **Bossbar:** Phasen-Countdown, im Kampf Ring-Status ("Feuerring schließt sich …").
* **Titel:** Arena-Ankündigung, Countdown, Sieg/Niederlage, Draft fällig.
* Sounds an allen wichtigen Momenten.
* Am Matchende im Chat: Sieger, pro Spieler Kills/Tode/Schaden/Gold und gezogene Mutationen.
