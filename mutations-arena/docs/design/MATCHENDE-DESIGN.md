# Matchende – Siegerehrung (Entwurf)

Spielbarer Entwurf: `matchende.dc.html` (Artifact-Seite „Matchende“). Kulisse: `matchende-podest.jpg`
(Ruhmeshalle in der Lobby, Kamera bei −13.5 / 0.5, Blick nach Westen, Pitch 10).

## Ablauf (ca. 30 s)
1. **0,0 s – MATCH VORBEI**: Schwarzbild, großer Schriftzug, darunter der letzte Kill / wer ausgeschieden ist. Tiefer Schlag und ansteigendes Rauschen.
2. **1,9 s – Enthüllung**: Weißblitz, die Spieler stehen auf dem Podest in der Ruhmeshalle (Gold = 1., Eisen = 2., Kupfer = 3.). Siegerhymne (eigener Sound) und Dauerfeuerwerk mit **Vanilla-Feuerwerkssounds**.
3. **2,6 s – Titel**: „TEAM ROT GEWINNT!“ bzw. „TESTER GEWINNT!“ plus Endstand (Leben, Runden, Dauer).
4. **5,2 s – Namensschilder** von Platz 3 bis 1, jeweils mit Paukenschlag; Platz 1 mit Glühen und Vanilla-Level-up.
   - 2 gegen 2: Gold = MVP des Siegerteams, Eisen = Mitspieler, Kupfer = bester Gegner.
   - Jeder gegen jeden: Platz 1 bis 3, Platz 4 steht nur in der Statistik.
5. **7,9 s – Auszeichnungen** (4 Karten): MVP, Meiste Kills, Goldesel/Unzerstörbar, Mythen-Glück. Nur Namen, keine Köpfe.
6. **12,0 s – Match-Statistik**: Platz, Spieler, Kills, Tode, Assists, Schaden, Gold, gezogene Mutationen (Rahmen in Seltenheitsfarbe). Die eigene Zeile ist hervorgehoben.
7. **13,8 s – Abschluss**: „Zurück in die Lobby in 15 s“ und Revanche-Abstimmung (Rechtsklick auf Smaragd), danach Abblende in die Lobby.

## Umsetzung im Spiel
- Spieler werden auf die Podestblöcke teleportiert (Blick zur Kamera); Zuschauerkamera über die Zuschauer-/Kamera-Entity.
- Titel und Banner über Titel-Glyphen, Namensschilder als TextDisplay über den Spielern, Karten und Statistik als Glyphen-Overlay (wie im Kampf-HUD).
- Feuerwerk ist echtes Vanilla-Feuerwerk mit Vanilla-Sound. Eigene Sounds gibt es nur für Hymne, Paukenschläge und Auszeichnungen.
