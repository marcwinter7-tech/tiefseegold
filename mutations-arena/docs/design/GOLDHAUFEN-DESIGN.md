# Goldhaufen (Entwurf, festgehalten)

Spielbarer Entwurf: `goldhaufen.dc.html`, 3D-Modell: `tools/design/goldhaufen-modell.py` (Quader-Set, wird Item-Modell im Pack), Drehsprite `goldhaufen-dreh-sprite.png`.

- **Modell:** 3 Lagen Goldbarren, Münzen ringsum, obendrauf eine eigene, sich drehende Münze (zweites ItemDisplay). Dreht und schwebt, goldener Glow-Rahmen.
- **Ankündigung (5 s vorher):** gelbe Bossbar mit Countdown, goldener Bodenring pulsiert schon.
- **Erscheinen:** Goldstrahl vom Himmel, Haufen kracht herunter, Lichtblitz, Schockwelle, wegfliegende Münzen, kurzes Wackeln.
- **Dauerhaft:** Lichtsäule mit aufsteigenden Funken, Glitzer-Partikel (vanilla glitter), Schild „GOLDHAUFEN · +100 Gold“.
- **Einsammeln:** Haufen zieht sich zusammen, Glitzer-Explosion, Münzen fliegen in den Goldzähler, „+100 GOLD“, Gold-Sound + vanilla Orb.
- **Mechanik – offen, Spieler entscheidet:** a) sofort drüberlaufen (heute) oder b) **einnehmen**: 2 s im Ring stehen, Gegner im Ring = „UMKÄMPFT!“, Fortschritt stoppt.
- **Sounds:** eigene für Ankündigung/Strahl/Aufprall/Glitzern/Einnehmen; vanilla für Orb und Treffer.
