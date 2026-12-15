# Kampf-HUD (beschlossen) – Resource Pack + Plugin

Status: **vom Nutzer abgenommen** („perfekt“). Prototyp: https://claude.ai/artifact/MUgsFNvJgBUX5geUQJyc12#play-Hud
(Seite „Kampf-HUD“), Quelltext `hud.dc.html`. Vollbild 1920×1080, GUI-Maßstab 3.

## Grundregel Sounds
**Minecraft-Sounds werden NICHT verändert.** Schlag, Krit, Schaden, Essen/Rülpser, Bogen, Pfeil-„Ding“,
Brennen (auch im Feuerring = normaler Verbrennungsschaden), Explosion bleiben original. Fähigkeiten nutzen
Vanilla-Sounds (Feuerball = Ghast-Feuerball + Explosion, Frostnova = Glas + Pulverschnee).
Eigene Sounds NUR wo Minecraft keinen hat: **Gold** (glitzernde Münz-Kaskade + Schimmer + Akkord, dazu
Vanilla-Orb-Pling mit Pitch 1,25) und **Feuerring-Warnung** (3 kurze Pieptöne).

## Elemente
- Vanilla bleiben: Herzen, Rüstung, Hotbar, Fadenkreuz, Erfahrungsleiste.
- **Feuerring-Leiste** statt Bossbar (oben Mitte): Flammen-Textur, Titel „Feuerring schließt sich in 34 s“ /
  „FEUERRING SCHRUMPFT · 23 s“ / „FEUERRING AM MINIMUM“; Bildschirmrand glüht beim Schrumpfen zunehmend rot.
- **Team-Panel** (Runde + Kampfzeit, Leben Rot/Blau als Balken, Partner-Leben, K/D, Schaden).
- **Kill-Feed** oben rechts („Tester [Waffe] Bot_Ben“, Teamfarben) und groß in der Mitte
  „AUSGESCHALTET · Name · +150 Gold“.
- Gegner: Name + Lebensbalken (grün → gelb → rot). Schadenszahlen fliegen hoch, Krit größer in Gold mit ✦.
- **Gold** an der Stelle der Erfahrungsstufe (grün mit Münze), Erfahrungsleiste = Rundenfortschritt;
  Gold-Gewinn: „+150 Gold“ + goldene Funken + Gold-Sound.
- **Hungerleiste ausgeblendet** (Hunger ist aus) → stattdessen **6 Mutations-Mini-Karten** rechts neben der
  Hotbar: Rahmen in Seltenheitsfarbe (wie Draft, Legendär/Mythisch mit umlaufendem Rand + Schimmer),
  echtes Minecraft-Item als Symbol, Stufen-Punkte, aktive mit Tasten-Schild und herunterlaufender
  Abklingzeit, Aufblitzen wenn wieder bereit.
- Fähigkeiten in der Hotbar (Slot 8/9): Vanilla-Abklingzeit-Overlay + Sekunden, Leuchtrahmen wenn bereit;
  Actionbar „Frostnova 12 s · Feuerball bereit“.
- Schaden: Bildschirm wackelt, roter Rand blitzt; wenig Leben: roter Rand pulsiert. Im Feuerring: orange-roter
  Rand + „DU STEHST IM FEUERRING!“.
