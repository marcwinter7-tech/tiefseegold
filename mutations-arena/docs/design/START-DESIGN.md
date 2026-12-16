# Runden-Start (beschlossen) – Resource Pack + Plugin

Status: **vom Nutzer abgenommen** („perfekt“). Prototyp: https://claude.ai/artifact/MUgsFNvJgBUX5geUQJyc12#play-Start
(Seite „Runden-Start“), Quelltext `start.dc.html`. Vollbild 1920×1080.

## Ablauf (~7 s, Spieler eingefroren bis „KAMPF!“)
1. **0,0 s Teleport:** Einblendung aus Schwarz in die Arena (langsamer Zoom), Sound „Wusch“ + tiefer Nachhall.
2. **0,6 s Ankündigung:** „— RUNDE n —“ fällt von oben ein; **Arena-Emblem** in leuchtender Raute mit drehenden
   Strahlen (eigenes Symbol + Farbe je Arena); **Arena-Name** riesig (Pixelschrift, Leuchten in Arenafarbe),
   Beschreibung darunter. Sound: tiefer Einschlag + Akkord in arenaspezifischer Tonart.
   Farben/Symbole: Säulenhalle #F2E3B3 Tempel · Schwebende Inseln #8FE3FF Insel · Lavagrube #FF7A2A Vulkan ·
   Labyrinth #7BEA88 Irrgarten · Eisfeld #B9E6FF Schneeflocke · Unterwasser-Dom #5EE8C8 Kuppel ·
   Pilzwald #FF6B8A Pilz · Amethyst-Höhle #C58BFF Kristall.
3. **1,9 s VS-Balken:** Team Rot (links) / Team Blau (rechts) fliegen herein, **echte Spielerköpfe** (Minecraft
   Text-Objekt `playerHead`, echter Skin – kein Pack nötig), Teamname, Spieler, Leben; goldenes „VS“; zwei Schläge.
   FFA: „Spieler VS Spieler“ (eigenes Duell). Darunter **Besonderheit der Arena** (Arena-Ereignis) in Arenafarbe.
4. **3,6 s Countdown 3–2–1:** große Zahlen mit Lichtring (gelb → orange → rot), je Trommelschlag + steigender Ton
   (440/554/659 Hz). „Mach dich bereit …“, „Eingefroren bis zum Start“.
5. **6,6 s „KAMPF!“:** weißer Blitz, Lichtring, großes rotes „KAMPF!“, Einschlag + Bläser-Akkord + Becken;
   danach HUD einblenden, Bewegung frei.

## Köpfe
Nur sparsam einsetzen (Nutzerwunsch): im Runden-Start-VS-Balken ja – nicht überall.

## Sounds (eigene, `mutationsarena:start.*`)
`start.whoosh`, `start.title.<arena>` (Akkord je Arena), `start.vs`, `start.count.3/2/1`, `start.fight`.
Vanilla-Sounds bleiben unverändert.
