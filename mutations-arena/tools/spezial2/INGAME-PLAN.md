# Fünf neue Special-Arenen ins Spiel (Release 1.5.0) – Auftrag des Nutzers
"genauso ins Spiel einbauen, 1:1 wie deine Vorstellung, Sounds und Aussehen, wirklich perfekt, richtig viel Mühe."
Entwurf = $S/spezial2/site (Artifact 2uUjz1DY55Pqun54p1if26). NICHT verändern, ist die Vorlage.

## Feste Vorgaben des Nutzers
- 1:1 Optik + Ton; Intros ruckelfrei; nichts überlappt; kein Flackern; scharf und flüssig.
- Special-Regeln unverändert: 8 % je Runde, sicher bei Matchball, nicht wählbar, keine Wiederholung bis alle zehn dran waren; Admin-Tool: Linksklick spielen, Rechtsklick Intro.
- Event-Meldung nur klein oben (vorhandenes present()). Gegner-Namensschilder bleiben aus. Vanilla-Sounds nicht verändern, eigene nur aus echten Minecraft-Clips.
- Sodium-tauglich: keine Core-Shader. Deutsch. Köpfe sparsam.
- Am Ende: Testlauf, PATCHNOTES, Version 1.5.0, commit+push auf claude/dreamy-allen-b336ar (kein PR), 3 Dateien schicken (Server-Zip, Lokaltest-Zip, resourcepack.zip).
- Subagents erlaubt.

## Technik
1. film.js nimmt die Original-Szene auf (tick(t,it,ev)): Weltmatrix + Sichtbarkeit jedes Netzes/Würfels für Intro, beide Events und Dauerschleife -> Schlüsselbilder.
2. Licht: Original-Shader in den Texturatlas rendern (UV-Raum), nicht nachrechnen. MC-Seitenabdunklung herausrechnen (FACT in tools/spezial/bake.js).
3. Begehbares = echte Blöcke; darüber dünne Hülle (0,01 größer) mit eingebackenem Licht, damit es wie im Entwurf aussieht.
4. Intro spielt auf der Nebenbühne (STAGE_Z=320) nur aus Modellen; Kamera-Rollen = Welt um die Blickachse drehen (Kippstadt, Jahrmarkt).
5. Budget je Karte: 4 Mio. Texturpixel, ~5 MB im Pack, <=250 bewegte Teile, <=800 Updates/s. Gesamt-Zip < 95 MB (GitHub-Grenze 100 MB je Datei).
6. Schwerkraft-Event Kippstadt: zweite Bühne, gleiche Kulisse um 180° gedreht.

## Helligkeits-Trick (Seitenflächen voll hell, ohne Shader) – erst im Client beweisen
Item-Licht in MC: oben 1, z .74, x .5, unten .4 (nach der *gespeicherten* Normale = nächste Blockrichtung der Fläche).
Fläche als "up"-Element um θ=22,5° gekippt -> gespeicherte Normale bleibt (0,1,0). Display-Matrix L (Scherung) stellt sie senkrecht:
  Ebene (z,y): L·e_z = (1,0), L·e_y = (-cosθ/sinθ, 1/sinθ)  => L·(cosθ,sinθ) = (0,1); Normalenmatrix L^-T·e_y ∝ e_y = oben = volle Helligkeit; Tiefe bleibt erhalten.
L per SVD in leftRotation/scale/rightRotation zerlegen. Je Teil bis zu 3 Displays: oben/unten, z-Seiten, x-Seiten.
Licht einbacken: Original-Shader in den Atlas rendern (gl_Position = Atlaslage), Nebel uFog=0 oder Blickpunkt Arenamitte, dann exp0/aces/Sättigung/Gamma wie Post.fin.
BEWIESEN (23.12.): Trick ergibt 200 statt 100 (Ostseite) bzw. 147 (Südseite). Test: bots/lt.js, Clientpack resourcepacks/lt (am Ende options.txt resourcePacks:[] zurücksetzen).
Werkzeug entsteht in tools/spezial2/film.js + seite.js (Seitencode), je Karte karten/<id>.js. Danach Java-Abspieler. Start von Server/Client immer mit >/dev/null 2>&1 & (sonst hängt die Ausgabe).
Teilfamilien je Modell: y (oben+unten), s, n, o, w (Seiten mit Trick). Atlas der Blocktexturen heute 8192x4096; Summe aller Karten neu <= 20 Mio. px.
