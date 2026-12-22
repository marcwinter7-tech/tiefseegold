"""Redstone-Rag: Stummfilm-Klavier. Linke Hand springt zwischen Bass und Akkord, rechte Hand stolpert in Sechzehnteln
dazwischen. Form: Vorspiel, A A' B A, Trio C in der Unterdominante, Slapstick-Bruch, C' mit Xylophon, Schluss."""

META = dict(titel='Redstone-Rag', stimmung='Stummfilm-Klavier mit Augenzwinkern', genre='Jazz', icon='REDSTONE',
            song=dict(bpm=97, swing=.5, seed=23, reverb=.7, human=.006, room=1.3))

KLASSEN = {'C': 0, 'C#': 1, 'Db': 1, 'D': 2, 'Eb': 3, 'E': 4, 'F': 5, 'F#': 6, 'G': 7, 'Ab': 8, 'A': 9, 'Bb': 10, 'B': 11}
ARTEN = {'': (0, 4, 7), 'm': (0, 3, 7), '7': (0, 4, 7, 10), 'o': (0, 3, 6, 9), 'm6': (0, 3, 7, 9), 'm7': (0, 3, 7, 10), '6': (0, 4, 7, 9)}

# Akkorde: ein Symbol je Halbtakt oder je Schlag, Bass nach dem Schrägstrich. ! betont, ? leise
A_AKK = ['F D7', 'G7 C7', 'F F7/A Bb Bo', 'F/C C7', 'F D7/F#', 'Gm Bbm6', 'F/C D7', 'G7 C7 F F']
A1 = ['C5:.25 F5:.5! D5:.25 C5:.25 A4:.5 C5:.25 -:.25 D5:.5! C5:.25 A4:.5 F#4:.5',
      'G4:.25 B4:.5 D5:.25 F5:.25! D5:.5 B4:.25 C5:.5 E5:.25 C5:.5! Bb4:.25 G4:.5',
      'A4:.25 C5:.5 A4:.25 Eb5:.25! C5:.5 A4:.25 D5:.25 F5:.5! D5:.25 B4:.25 D5:.5 Ab4:.25',
      'C5:.75! A4:.25 C5:.5 F5:.5 E5:.25 D5:.5 Bb4:.25 G4:.5 -:.5',
      'C5:.25 F5:.5! D5:.25 C5:.25 A4:.5 C5:.25 -:.25 D5:.5! C5:.25 A4:.5 F#4:.5',
      'G4:.25 Bb4:.5 D5:.25 C5:.25 Bb4:.5 G4:.25 Bb4:.25 Db5:.5! F5:.25 Db5:.5 Bb4:.5',
      'C5:.25 F5:.5! C5:.25 A4:.25 C5:.5 A4:.25 F#4:.25 A4:.5 C5:.25 D5:.5! C5:.5',
      'B4:.25 D5:.5 F5:.25! E5:.25 D5:.25 C5:.25 Bb4:.25 A4:.25 F5:.5! C5:.25 A4:.25 F4:.25 -:.5']
A2 = ['C5:.25 F5:.5! D5:.25 C5:.25 G4:.25 A4:.25 C5:.25 -:.25 D5:.5! C5:.25 A4:.25 G4:.25 F#4:.25 A4:.25',
      'B4:.5! D5:.25 B4:.25 F5:.25 D5:.25 B4:.25 D5:.25 C5:.25 E5:.5! C5:.25 Bb4:.25 G4:.5 E4:.25',
      'F4:.25 A4:.25 C5:.25 A4:.25 Eb5:.5! C5:.25 A4:.25 Bb4:.25 D5:.5! F5:.25 D5:.25 B4:.25 Ab4:.25 B4:.25',
      'C5:.5! -:3.5',
      'C5:.25 F5:.5! D5:.25 C5:.25 A4:.5 C5:.25 F#5:.5! D5:.25 C5:.25 A4:.25 C5:.5 D5:.25',
      'Bb4:.25 D5:.25 G4:.25 Bb4:.25 D5:.5! Bb4:.25 G4:.25 Db5:.25 Bb4:.25 G4:.25 Bb4:.25 F5:.5! Db5:.25 Bb4:.25',
      'C5:.25 F5:.5! C5:.25 A4:.25 F4:.25 A4:.25 C5:.25 D5:.25 C5:.25 A4:.25 F#4:.25 A4:.5! D5:.5',
      'F5:.25 D5:.5 B4:.25! C5:.25 E5:.25 D5:.25 E5:.25 F5:.75! C5:.25 F4:.5 -:.5']

B_AKK = ['C7 F', 'C7 F', 'A7 Dm', 'G7 C7', 'Bb Bo', 'F/C D7', 'G7 C7', 'F F']
B1 = ['-:.25 G4:.25 Bb4:.25 E5:.75! D5:.25 C5:.25 -:.25 F4:.25 A4:.25 D5:.75! C5:.25 A4:.25',
      '-:.25 G4:.25 Bb4:.25 E5:.5! C5:.25 Bb4:.5 A4:.75 C5:.25 F4:.5 -:.5',
      '-:.25 A4:.25 C#5:.25 E5:.75! C#5:.25 G4:.25 -:.25 F4:.25 A4:.25 F5:.75! D5:.25 A4:.25',
      'B4:.5 D5:.25 F5:.5! D5:.25 B4:.5 C5:.25 Bb4:.25 A4:.25 Ab4:.25 G4:.5 -:.5',
      '-:.25 F4:.25 Bb4:.25 D5:.75! C5:.25 Bb4:.25 -:.25 F4:.25 B4:.25 D5:.75! B4:.25 Ab4:.25',
      'A4:.5 C5:.25 F5:.5! C5:.25 A4:.5 F#4:.25 A4:.25 C5:.25 D5:.75! C5:.25 A4:.25',
      'G4:.25 B4:.5 F5:.25! D5:.25 B4:.5 D5:.25 C5:.25 E5:.5! C5:.25 D5:.25 C5:.25 Bb4:.25 G4:.25',
      'F4:.5! A4:.25 C5:.5 A4:.25 F5:.5! -:2']

C_AKK = ['Bb Bb/D', 'Bb G7', 'Cm F7', 'F7 Bb', 'Bb D7', 'Gm Bb7/F', 'Eb Eo', 'Bb/F F7 Bb Bb']
C1 = ['D5:1.5! F5:.25 D5:.25 Bb4:.25 D5:.5 Bb4:.25 F4:1',
      'D5:.75 C5:.25 Bb4:.5 A4:.5? B4:.75! D5:.25 F5:1',
      'Eb5:1.5! D5:.25 C5:.25 A4:.25 C5:.5 A4:.25 F4:1',
      'Eb5:.25 D5:.5 C5:.25 A4:.5 C5:.5 D5:1! -:1',
      'D5:1.5! F5:.25 D5:.25 F#5:.25? D5:.5 C5:.25 A4:1',
      'Bb4:.25 D5:.5 Bb4:.25 G4:.5 Bb4:.5 Ab4:.25 D5:.5! F5:.25 D5:1',
      'Eb5:1! Bb4:.5 G4:.5 Bb4:.25 Db5:.5 E5:.25! Db5:.5 Bb4:.5',
      'D5:.25 F5:.5! D5:.25 C5:.25 Eb5:.5 A4:.25 Bb4:1! -:1']
C2 = ['D5:.75! Eb5:.25 D5:.25 C5:.25 F5:.25 D5:.25 Bb4:.25 D5:.5 Bb4:.25 F4:.5 Bb4:.5',
      'D5:.25 F5:.5! C5:.25 Bb4:.25 A4:.25 Bb4:.5 B4:.25 D5:.5 G4:.25 F5:1!',
      'Eb5:.75! F5:.25 Eb5:.25 D5:.25 C5:.25 G4:.25 A4:.25 C5:.5 A4:.25 F4:.25 A4:.25 C5:.5',
      'Eb5:.25 D5:.25 C5:.25 A4:.25 F5:.5! Eb5:.25 C5:.25 D5:1! -:1',
      'D5:.75! Eb5:.25 D5:.25 C5:.25 F5:.25 D5:.25 F#5:.25! D5:.5 C5:.25 A4:.25 C5:.25 D5:.5',
      'Bb4:.25 D5:.5! Bb4:.25 G4:.25 Bb4:.25 D5:.5 F5:.25! D5:.5 Ab4:.25 Bb4:.25 D5:.75',
      'Eb5:.5! G4:.25 Bb4:.25 Eb5:.25 D5:.25 Eb5:.5 E5:.5! Db5:.25 Bb4:.25 G4:.25 Bb4:.25 Db5:.5',
      'D5:.25 F5:.5! D5:.25 C5:.25 Eb5:.5 C5:.25 Bb4:.25 D5:.25 F5:.5! -:1']

THEMEN = {'A1': (A_AKK, A1), 'A2': (A_AKK, A2), 'B': (B_AKK, B1), 'C1': (C_AKK, C1), 'C2': (C_AKK, C2)}


def tonhoehe(n):
    k = 2 if n[1] in '#b' else 1
    return {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]] + {'#': 1, 'b': -1}.get(n[1], 0) + 12 * (int(n[k:]) + 1)


def akkord(sym):
    """Symbol -> (Grundton, Tonklassen, Basston)"""
    kopf, _, bass = sym.partition('/')
    g = kopf[:2] if kopf[1:2] in ('#', 'b') and len(kopf) > 1 else kopf[:1]
    r = KLASSEN[g]
    return r, [(r + i) % 12 for i in ARTEN[kopf[len(g):]]], KLASSEN[bass] if bass else r


def symbol(akk, takt, schlag):
    t = akk[takt].split()
    return t[int(schlag * len(t) // 4)]


def halbe(akk, takt, schlag): return akkord(symbol(akk, takt, schlag))[:2]


def lies(takte):
    """Melodietext -> Liste (Schlag, Ton, Dauer, Betonung, -)"""
    aus = []
    for t, text in enumerate(takte):
        b = t * 4
        for tok in text.split():
            bet = 1.0
            while tok[-1] in '!?': bet = 1.14 if tok[-1] == '!' else .72; tok = tok[:-1]
            n, d = tok.split(':')
            if n != '-': aus.append((b, tonhoehe(n), float(d), bet, False))
            b += float(d)
        assert abs(b - t * 4 - 4) < 1e-6, (t, text, b)
    return aus


def rechts(s, b0, takte, akk, vel=.8, oktave=0, griffe=True):
    """Rechte Hand: Harfe und Pling zusammen klingen wie ein leicht verstimmtes Klavier. Betontes bekommt einen Griff."""
    for b, m, d, bet, _ in lies(takte):
        v = vel * bet * (.94 + .08 * min(b % 8, 8 - b % 8) / 4) * (1 if d >= .5 else .9) * (.94 if m >= 77 else 1)
        s.note('harp', b0 + b, m, v); s.note('pling', b0 + b + .012, m, v * .74)
        _, pcs = halbe(akk, int(b // 4), b % 4)
        if oktave and m - 12 >= 54 and m % 12 in pcs: s.note('harp', b0 + b, m - 12, v * oktave)
        if griffe and bet > 1 and d >= .5 and m % 12 in pcs:
            u = [x for x in range(m - 9, m - 2) if x % 12 in pcs][-2:]
            for x in u: s.note('harp', b0 + b, x, v * .5)
        if d >= 1: s.note('pling', b0 + b + .5, m, v * .34); s.note('harp', b0 + b + 1, m, v * .36) if d > 1 else None


def griff(pcs, vorher):
    if len(pcs) == 4: pcs = [pcs[0], pcs[1], pcs[3]] if (pcs[3] - pcs[0]) % 12 == 10 else pcs[1:]
    wahl = [(a, b, c) for a in range(54, 67) for b in range(a + 2, 67) for c in range(b + 2, 67) if {a % 12, b % 12, c % 12} == set(pcs)]
    return min(wahl, key=lambda w: sum(abs(x - y) for x, y in zip(w, vorher)))


def links(s, b0, akk, vel=.7, pausen=(), okt=True):
    """Stride: Bass auf den Schlag (Oktave), Akkord auf die Und. Zweimal derselbe Akkord -> Wechselbass zur Quinte."""
    g = (57, 60, 65)
    for t in range(len(akk)):
        vor = None
        for h in range(4):
            if (t, h) in pausen: vor = None; continue
            sym = symbol(akk, t, h); r, pcs, bs = akkord(sym); b = b0 + t * 4 + h
            tief = min((x for x in range(30, 44) if x % 12 == bs), key=lambda x: abs(x - 36))
            if sym == vor:  # Wechselbass, bei verminderten die Terz
                q = (r + (7 if 'o' not in sym else 3)) % 12 if bs == r else r
                tief = min((x for x in range(30, 46) if x % 12 == q), key=lambda x: abs(x - tief + 3))
            vor = sym
            s.note('bass', b, tief, vel * (1 if h % 2 == 0 else .88), .6)
            if okt: s.note('guitar', b, tief + 12, vel * .72)
            g = griff(pcs, g)
            for x in g: s.note('harp', b + .5, x, vel * (.56 if h % 2 else .5)); s.note('guitar', b + .5, x, vel * .4)


def holz(s, b0, takte, vel=.4, bauch=0):
    """Hat und Rand der Trommel als Holzblock, dazu wenn gewünscht eine kleine Bauchtrommel."""
    muster = ('..x...x...x..xx.', '..x..ox...x.o.x.', '..x...x..ox...x.', '..x..xx..x..x.x.')
    for t in range(takte):
        s.drums(b0 + t * 4, 1, vel, hat=muster[t % 4])
        if bauch:
            s.drums(b0 + t * 4, 1, bauch, kick='X.......x.......')
            s.drums(b0 + t * 4, 1, bauch * 1.1, snare='....x..o....x.oo' if t % 4 == 3 else '....x..o....x...')


def rutscher(s, b, ziel, vel=.6, von=3):
    """Posaune rutscht in Halbtönen von unten auf den Zielton."""
    z = tonhoehe(ziel)
    for i in range(von): s.note('trombone', b - (von - i) * .085, z - von + i, vel * (.42 + .1 * i), .1, swing=False)
    s.note('trombone', b, z, vel); s.note('trombone', b + .25, z, vel * .5)


def tock(s, b, vel=.5, tief=True):
    s.note('xylophone', b, 'F#5' if tief else 'C6', vel); s.note('hat', b, None, vel)


def build(s):
    T = lambda takt: takt * 4
    s.gain('harp', 1.15); s.gain('hat', 1.9); s.gain('snare', 1.4); s.gain('bass', .85); s.gain('trombone', 1.1)

    # ---- Vorspiel: beide Hände laufen unisono los und stolpern auf die Dominante
    s.section('Vorspiel', 0)
    for ins, o, v in (('harp', 0, .8), ('pling', 0, .55), ('harp', -12, .55)):
        for b, m, d, bet, _ in lies(['F5:.25! C5:.25 D5:.25 A4:.25 C5:.25 G4:.25 A4:.25 F4:.25 G4:.5! Ab4:.25 A4:.5 Bb4:.25 B4:.5']):
            if m + o >= 54: s.note(ins, b, m + o, v * bet)
    s.line('guitar', 0, 'F3:1 -:1 D3:.5! -:.25 D3:.5 -:.25 G3:.5', .6)
    s.chord('harp', 4, 'E4 Bb4 C5', .8); s.chord('pling', 4, 'E4 C5', .5); s.note('bass', 4, 'C2', .75); s.note('guitar', 4, 'C3', .6)
    tock(s, 5, .5); tock(s, 5.5, .42, False)
    s.chord('harp', 6, 'E4 Bb4', .55); s.note('bass', 6, 'G2', .6); s.line('harp', 6.5, 'G4:.25 A4:.25 Bb4:.25 B4:.25 -:.5', .6)

    # ---- A: Klavier allein mit Holzblock
    s.section('A Klavier', T(2)); b = T(2)
    rechts(s, b, A1, A_AKK, .8); links(s, b, A_AKK, .66)
    holz(s, b + 16, 4, .36)
    s.line('harp', b + 14.5, '-:1 E4:.25? F#4:.25?', .5)

    # ---- A': Verzierungen, Stopptakt mit Tock-Tock, Posaune schaut herein
    s.section("A' Stopptakt", T(10)); b = T(10)
    rechts(s, b, A2, A_AKK, .84, oktave=.4)
    links(s, b, A_AKK, .7, pausen={(3, 1), (3, 2), (3, 3)})
    holz(s, b, 3, .42, .3); holz(s, b + 16, 4, .44, .32)
    tock(s, b + 12.75, .55); tock(s, b + 13, .5); tock(s, b + 13.5, .55, False)
    rutscher(s, b + 14, 'Bb3', .66, 4); rutscher(s, b + 15, 'C3', .7)
    s.chord('harp', b + 15.5, 'E4 G4 Bb4', .5)
    for x, n in ((4.75, 'G3'), (6.75, 'C3'), (22.75, 'Bb3'), (30.0, 'F3')): rutscher(s, b + x, n, .5, 2)

    # ---- B: heimlicher, leiser, Schleichschritt; das Xylophon kichert in die Pausen
    s.section('B Schleicher', T(18)); b = T(18)
    rechts(s, b, B1, B_AKK, .7, griffe=False); links(s, b, B_AKK, .54, pausen={(7, 2), (7, 3)})
    s.line('vibes', b, 'E4:2 F4:2 | E4:2 F4:2 | G4:2 F4:2 | F4:2 E4:2 | D4:2 D4:2 | C4:2 C4:2 | B3:2 Bb3:2 | A3:2', .5)
    holz(s, b + 8, 5, .3)
    s.line('xylophone', b + 7, '-:.5 C6:.25 A5:.25', .42)
    s.line('xylophone', b + 15, '-:.25 E6:.25 D6:.25 C6:.25', .42)
    s.line('trombone', b + 16, 'Bb3:.5! -:1 F3:.5 B3:.5! -:1 G#3:.5 | C4:.5! -:1.5 A3:.5! -:1.5 | G3:1 B3:1 Bb3:1 G3:1 | F3:.5!', .5)
    # große Geste zurück: Lauf in Oktaven
    s.line('harp', b + 30, 'C4:.25 D4:.25 E4:.25 F4:.25 G4:.25 A4:.25 Bb4:.25 B4:.25', .72); s.line('pling', b + 30, 'C5:.25 D5:.25 E5:.25 F5:.25 E5:.25 D5:.25 C#5:.25 D5:.25', .45)
    s.note('bass', b + 30, 'C2', .7); s.note('guitar', b + 31, 'G2', .6)

    # ---- A kurz: zweite Hälfte, voll
    s.section('A kurz', T(26)); b = T(26)
    rechts(s, b, A1[4:7] + A2[7:], A_AKK[4:], .86, oktave=.45); links(s, b, A_AKK[4:], .72)
    holz(s, b, 4, .44, .34)
    rutscher(s, b + 3, 'F#3', .5, 2); rutscher(s, b + 6, 'Bb3', .55); rutscher(s, b + 11, 'D3', .55)
    s.chord('harp', b + 15.5, 'Eb4 A4 C5', .6); s.note('bass', b + 15.5, 'F2', .6)  # F7 öffnet das Trio

    # ---- C: Trio in B-Dur, gesanglich und zart
    s.section('C Trio', T(30)); b = T(30)
    rechts(s, b, C1, C_AKK, .76, griffe=False); links(s, b, C_AKK, .54)
    s.line('vibes', b, 'F4:1 Bb4:1 D4:1 F4:1 | F4:2 G4:1 B4:1 | G4:1 C5:1 F4:1 Eb4:1 | C4:2 F4:2 |'
                       'F4:1 Bb4:1 F#4:1 C4:1 | D4:1 G4:1 F4:1 Ab4:1 | G4:2 G4:1 E4:1 | F4:1 Eb4:1 D4:1', .48)
    s.line('trombone', b + 14, '-:.5 D3:.25 F3:.25 Bb3:.5!', .5)
    s.line('trombone', b + 24, 'Eb3:1 Bb3:1 E3:1 Bb3:1 F3:1 F3:1 Bb3:1', .42)
    s.line('bell', b + 15, 'F6:.25 D6:.25 Bb5:.5', .34); s.line('bell', b + 30, '-:.5 Bb5:.25 D6:.25 F6:.5', .34)
    holz(s, b + 16, 4, .3)

    # ---- Slapstick: Posaune gegen Klavier, jeder will das letzte Wort
    s.section('Slapstick', T(38)); b = T(38)
    s.line('trombone', b, 'G3:.5! D3:.25 G3:.25 Bb3:.5! A3:.25 G3:.25 F#3:1!', .78)
    s.line('bass', b, 'G2:.5! D2:.25 G2:.25 Bb2:.5! A2:.25 G2:.25 F#2:1!', .75)
    s.line('harp', b + 3, '(C5,F#4):.25! (D5,A4):.25 (C5,F#4):.5', .8); s.line('pling', b + 3, 'C5:.25! D5:.25 C5:.5', .6)
    s.line('trombone', b + 4, 'C4:.5! G3:.25 C4:.25 Eb4:.5! D4:.25 C4:.25 B3:1!', .8)
    s.line('bass', b + 4, 'C3:.5! G2:.25 C3:.25 Eb3:.5! D3:.25 C3:.25 B2:1!', .75)
    s.line('harp', b + 7, '(F5,B4):.25! (G4,D5):.25 (F5,B4):.5', .84); s.line('pling', b + 7, 'F5:.25! D5:.25 F5:.5', .62)
    for i, n in enumerate(('Eb3', 'E3', 'F3')):  # Verfolgungsjagd in Halbtönen, immer dichter
        s.note('trombone', b + 8 + i, n, .72); s.note('bass', b + 8 + i, tonhoehe(n) - 12, .7)
        s.chord('harp', b + 8.5 + i, [('G4', 'Bb4', 'Eb5'), ('G4', 'Bb4', 'Db5', 'E5'), ('A4', 'C5', 'Eb5', 'F5')][i], .66 + .05 * i)
        tock(s, b + 8.75 + i, .42, i == 1)
    s.line('harp', b + 11, 'Eb5:.25 C5:.25 A4:.25 F4:.25', .72); s.line('pling', b + 11, 'Eb5:.25 C5:.25 A4:.25 F4:.25', .5)
    tock(s, b + 12.5, .55); tock(s, b + 13, .5); tock(s, b + 13.25, .5); tock(s, b + 13.75, .58, False)  # Stille, nur das Holz tickt
    rutscher(s, b + 14.5, 'F3', .75, 5); s.note('bass', b + 14.5, 'F2', .7)
    s.line('harp', b + 15, 'F4:.25 A4:.25 C5:.25 Eb5:.25', .74); s.line('pling', b + 15, 'F4:.25 A4:.25 C5:.25 Eb5:.25', .5)
    s.drums(b, 2, .4, kick='X...x...X.......', hat='............x.x.'); s.drums(b + 8, 1, .42, kick='X...X...X...X.X.', snare='..x...x...x.oxxx')

    # ---- C': alles zusammen, Xylophon verdoppelt, Posaune singt die Gegenstimme
    s.section("C' Finale", T(42)); b = T(42)
    rechts(s, b, C2, C_AKK, .9, oktave=.5); links(s, b, C_AKK, .76)
    for x, m, d, bet, _ in lies(C2):
        if m >= 66 and (x % .5 == 0 or bet > 1): s.note('xylophone', b + x, m + 12, .44 * bet)
    s.line('trombone', b, 'Bb3:1.5! F3:.5 D3:1 F3:1 | Bb3:1 F3:.5 G3:.5 B3:1! G3:1 | C4:1.5! G3:.5 F3:1 A3:1 | C4:.5 A3:.5 F3:1 Bb3:1! -:1 |'
                          'Bb3:1.5! F3:.5 F#3:1! A3:1 | G3:1 Bb3:1 Ab3:1! F3:1 | G3:1 Bb3:1 G3:1! E3:1 | F3:.5 Bb3:.5 A3:.5 C4:.5 D4:1! -:1', .6)
    for x, n in ((0, 'Bb3'), (6, 'B3'), (8, 'C4'), (16, 'Bb3'), (24, 'G3')):
        for i in (3, 2, 1): s.note('trombone', b + x - i * .085, tonhoehe(n) - i, .3, .1, swing=False)
    s.line('trumpet', b + 15, 'D5:.25! Bb4:.25 F4:.5', .56); s.line('xylophone', b + 15, 'D6:.25 Bb5:.25 F6:.5', .42)
    s.line('trumpet', b + 16, 'F4:1 -:1 F#4:1 -:1 | G4:1 -:1 Ab4:1 -:1 | G4:1 -:1 G4:1 -:1 | F4:1 Eb4:1 D4:1', .5)
    holz(s, b, 8, .48, .4)

    # ---- Schluss: Anlauf, Trugschluss, Ruhe ... und das kleine Anhängsel
    s.section('Schluss', T(50)); b = T(50)
    akk = ['Bb Bb7/D Eb Eo', 'Bb/F G7', 'C7 F7']
    ende = ['F5:.25! D5:.5 Bb4:.25 F5:.25! D5:.5 Ab4:.25 Eb5:.25! Bb4:.5 G4:.25 E5:.25! Db5:.5 Bb4:.25',
            'D5:.25 F5:.5! D5:.25 Bb4:.5 F4:.5 G4:.25 B4:.5 D5:.25 F5:1!',
            'E5:.25 C5:.5 Bb4:.25 G4:.5 Bb4:.5 A4:.25 C5:.5 Eb5:.25 F5:.5! Eb5:.5']
    rechts(s, b, ende, akk, .92, oktave=.5); links(s, b, akk, .78); holz(s, b, 2, .48, .4)
    s.line('trombone', b, 'Bb3:1 Ab3:1 G3:1 G3:1 | F3:1 Bb3:1 B3:1! G3:1 | C4:1! Bb3:1 A3:1 C4:1', .62)
    for x, m, d, bet, _ in lies(ende[:2]):
        if bet > 1 and m >= 66: s.note('xylophone', b + x, m + 12, .46)
    s.tempo_at(b + 8, 88); s.tempo_at(b + 10, 74)
    s.roll('snare', b + 10, 2, v0=.1, v1=.42, step=.125)
    b += 12; s.tempo_at(b, 92)
    for ins, n, v in (('harp', 'Bb3 D4 F4 Bb4 D5 F5', .85), ('pling', 'Bb4 D5 F5', .55), ('guitar', 'Bb2 F3 Bb3', .7), ('trombone', 'Bb2 D4', .6), ('trumpet', 'F4 Bb4', .45)):
        s.chord(ins, b, n, v)
    s.note('bass', b, 'Bb1', .9); s.note('kick', b, None, .5); s.note('snare', b, None, .5); s.note('xylophone', b, 'Bb5', .4)
    # Anhängsel: auf Zehenspitzen davon, die Posaune seufzt, ein letzter Tock
    s.tempo_at(b + 1.5, 80)
    s.line('harp', b + 1.5, 'F5:.25 D5:.25 C#5:.25 D5:.25 Bb4:.25 G4:.25 F4:.5', .52); s.line('pling', b + 1.5, 'F5:.25 D5:.25 C#5:.25 D5:.25 Bb4:.25 G4:.25 F4:.5', .34)
    s.tempo_at(b + 4, 68); rutscher(s, b + 4, 'A3', .42, 2); s.chord('harp', b + 4, 'Eb4 A4 C5', .42); s.note('bass', b + 4, 'F2', .5)
    s.chord('harp', b + 5, 'D4 F4 Bb4', .62, strum=.03); s.chord('pling', b + 5, 'D4 Bb4', .36); s.note('bass', b + 5, 'Bb1', .72); s.note('guitar', b + 5, 'Bb2', .6)
    s.note('bell', b + 5.5, 'Bb6', .26); tock(s, b + 6.5, .34)
