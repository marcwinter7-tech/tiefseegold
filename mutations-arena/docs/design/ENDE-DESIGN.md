# Rundenende (beschlossen) – Resource Pack + Plugin

Status: **vom Nutzer abgenommen** („erstmal so festhalten“). Prototyp: https://claude.ai/artifact/MUgsFNvJgBUX5geUQJyc12#play-Ende
(Seite „Rundenende“), Quelltext `ende.dc.html`. Vollbild 1920×1080. **Keine Spielerköpfe** hier.

## Ablauf (~9 s)
1. **Letzter Treffer (0 s):** weißer Blitz, Bild grau + leichter Zoom, Sound „Zeitlupe“ (abfallender Ton + tiefer Schlag).
2. **Ergebnis (0,9 s):** „— RUNDE n · ARENA —“, groß **GEWONNEN** (Gold #FFD15C, Konfetti in Teamfarben, Pauke + Fanfare)
   bzw. **VERLOREN** (#B9B2CC, dunkler Rand, absteigende Moll-Melodie); „Team X besiegt Team Y“.
3. **Leben (2,3 s):** beide Teams mit Herzleiste (Vanilla-Herzen); beim Verlierer zerbrechen die Herzen einzeln
   (Knack-Sound + Bildschirm-Wackeln), „−N ❤“ schwebt hoch.
   - **Matchball:** „MATCHBALL! Team Y hat nur noch N ❤“ pulsiert rot, ansteigender Ton + Herzschlag.
   - **Ausgeschieden:** „TEAM Y IST AUSGESCHIEDEN“, tiefer Gong + dunkler Chor → weiter zur Siegerehrung (Matchende).
4. **Gold-Abrechnung:** Zeilen einzeln mit Münz-Sound (Grundeinkommen, Rundensieg, Kills, Assists, Aufholbonus,
   Goldhaufen), dann zählt „Dein Gold“ hoch + Gold-Sound.
5. **Statistik:** Schaden · Kills · Tode · Rundenzeit; „Zurück in die Lobby · Nächste Runde: DRAFT n/6!“ → Wusch, Schwarz.

## Sounds (eigene, `mutationsarena:end.*`)
`end.freeze`, `end.win`, `end.lose`, `end.crack`, `end.coin` (= shop.coin), `hud.gold`, `end.matchball`,
`end.eliminated`, `end.whoosh`. Vanilla-Sounds unverändert.
