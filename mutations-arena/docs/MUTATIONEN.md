# Mutationen – Katalog

Automatisch erzeugt aus `MutationCatalog.registerAll` (`tools/mutation-catalog/generate.sh`). Nicht von Hand bearbeiten.

| Seltenheit | Gesamt | Aktiv | Passiv | nur 2v2 |
|---|---:|---:|---:|---:|
| ★ Gewöhnlich | 38 | 6 | 32 | 0 |
| ★★ Ungewöhnlich | 0 | 0 | 0 | 0 |
| ★★★ Selten | 0 | 0 | 0 | 0 |
| ★★★★ Episch | 0 | 0 | 0 | 0 |
| ★★★★★ Legendär | 0 | 0 | 0 | 0 |
| ★★★★★★ Mythisch | 0 | 0 | 0 | 0 |
| **Summe** | **38** | **6** | **32** | |

Tags: `bewegung` 6 · `fernkampf` 3 · `gold` 3 · `heilung` 5 · `kampf` 16 · `kontrolle` 5 · `team` 1 · `verteidigung` 9

## ★ Gewöhnlich (38)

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
| **Kampfschrei** | `kampfschrei` | Aktiv · 25 s | 5 s lang +12 % Schaden für dich und Verbündete in 8 Blöcken. | kampf, team |
| **Windstoß** | `windstoss` | Aktiv · 14 s | Ein Windstoß schleudert Gegner in einem Kegel vor dir (6 Blöcke) kräftig zurück. | kontrolle |
| **Schneegestöber** | `schneegestoeber` | Aktiv · 10 s | Wirf 5 Schneebälle im Fächer. Jeder trifft für 1 Schaden und stößt leicht zurück. | fernkampf, kontrolle |

## ★★ Ungewöhnlich (0)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|

## ★★★ Selten (0)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|

## ★★★★ Episch (0)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|

## ★★★★★ Legendär (0)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|

## ★★★★★★ Mythisch (0)

| Name | ID | Art | Beschreibung | Tags |
|---|---|---|---|---|

