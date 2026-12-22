"""Taverne zum Enderauge: dorischer Tavernentanz. Flöte führt, Banjo und Gitarre schrammeln, in der Mitte wird es
still (Harfe am Kamin), dann eine letzte Runde einen Ton höher, die immer etwas schneller wird."""

META = dict(titel='Taverne zum Enderauge', stimmung='Fröhlicher Tanz am Kaminfeuer', genre='Party', icon='ENDER_EYE',
            song=dict(bpm=122, swing=.53, seed=11, reverb=.8, human=.007))

STUFEN = {'C': 0, 'C#': 1, 'D': 2, 'E': 4, 'F': 5, 'F#': 6, 'G': 7, 'A': 9, 'Bb': 10, 'B': 11}
ARTEN = {'': (0, 4, 7), 'm': (0, 3, 7), '7': (0, 4, 7, 10), 'sus': (0, 5, 7), 'm7': (0, 3, 7, 10), 'maj7': (0, 4, 7, 11)}

# Je Takt: Akkord (oder zwei halbe) – alles in D notiert. Zeichen an den Tönen: ! betont, ? leise, ~ Vorschlag von oben
A_AKK = ['Dm', 'G', 'Dm', 'C', 'F', 'G', 'Dm Am', 'Dm']
A1 = ['A4:.5 D5:1! E5:.5 F5:.5 E5:.5 D5:1',
      'B5:1! A5:.5 G5:.5 D5:1 -:1',
      'A4:.5 D5:1! E5:.5 F5:.5 G5:.5 A5:1',
      'G5:1~ E5:.5 C5:.5 E5:1 -:1',
      'F5:.5 A5:1! C6:.5 A5:.5 G5:.5 F5:1',
      'G5:.5 B5:1! A5:.5 G5:.5 D5:.5 B4:1',
      'D5:.5 F5:.5 A5:.5! F5:.5 E5:.5 C5:.5 E5:.5 G5:.5',
      'D5:1.5~ A4:.5 D5:1 -:1']
A2 = ['A4:.5 D5:1~ E5:.5 F5:.25 G5:.25 F5:.25 E5:.25 D5:1',
      'B5:1! A5:.25 B5:.25 A5:.25 G5:.25 D5:1 G5:.5 B5:.5',
      'A5:1~ F5:.5 D5:.5 E5:.5 F5:.5 G5:.5 A5:.5',
      'C6:1! G5:.5 E5:.5 G5:1~ -:1',
      'F5:.5 A5:1! C6:.5 A5:.25 C6:.25 A5:.25 G5:.25 F5:1',
      'G5:.5 B5:1! D6:.5 B5:.5 G5:.5 D5:1~',
      'D5:.25 E5:.25 F5:.5 A5:.5! F5:.5 E5:.5 C5:.25 D5:.25 E5:.5 G5:.5',
      'D5:1.5~ E5:.25 C5:.25 D5:1 -:1']
A3 = ['A4:.5 D5:1! E5:.5 F5:.25 G5:.25 F5:.25 E5:.25 D5:1~',
      'B5:.5! G5:.25 A5:.25 B5:.5 D6:.5 B5:.5 G5:.5 D5:1',
      'A4:.5 D5:1! E5:.5 F5:.5 G5:.5 A5:.5 D6:.5',
      'C6:1! G5:.25 A5:.25 G5:.25 E5:.25 G5:1~ -:1',
      'F5:.5 A5:1! C6:.5 A5:.25 C6:.25 A5:.25 G5:.25 F5:.5 A5:.5',
      'B5:.5 D6:1! B5:.5 A5:.25 B5:.25 A5:.25 G5:.25 D5:1',
      'F5:.5 A5:.5 D6:.5! A5:.5 C6:.5 A5:.5 E5:.5 G5:.5',
      'D5:1.5~ A4:.5 D5:1 -:1']

B_AKK = ['F', 'C', 'Dm', 'Am', 'Bb', 'C', 'Dm G', 'A7']
B1 = ['C6:1.5! A5:.5 F5:1 A5:1', 'G5:1.5~ E5:.5 C5:1 -:1', 'A5:1.5! F5:.5 D5:1 F5:1', 'E5:2~ -:1 C5:.5 E5:.5',
      'F5:1 D5:.5 F5:.5 Bb5:1! A5:.5 F5:.5', 'G5:1 E5:.5 G5:.5 C6:1! -:1',
      'A5:.5 F5:.5 D5:.5 F5:.5 G5:.5 A5:.5 B5:1', 'A5:1! E5:.5 C#5:.5 E5:1 -:1']
B2 = ['C6:1! A5:.25 C6:.25 A5:.5 F5:1 A5:.5 C6:.5', 'G5:1~ E5:.25 G5:.25 E5:.5 C5:1 -:1',
      'A5:1! F5:.25 A5:.25 F5:.5 D5:1 F5:.5 A5:.5', 'C6:1.5! A5:.5 E5:1~ C5:.5 E5:.5',
      'F5:.5 D5:.5 F5:.5 Bb5:.5 D6:1! Bb5:.5 F5:.5', 'G5:.5 E5:.5 G5:.5 C6:.5 E6:1! C6:.5 G5:.5',
      'A5:.5 F5:.5 D5:.5 F5:.5 B5:.5! G5:.5 A5:.5 B5:.5', 'A5:.5! C#6:.5 A5:.5 E5:.5 C#5:.5 E5:.5 A5:1~']

BANJO = ['D4:.25 F4:.25 A4:.5 D5:.5! A4:.5 F4:.25 G4:.25 A4:.5 D4:1',
         'B4:.5! D5:.25 B4:.25 A4:.5 G4:.5 D4:.5 G4:.5 B4:1',
         'A4:.5! F4:.25 A4:.25 D5:.5 C5:.25 A4:.25 F4:.5 E4:.5 D4:1',
         'G4:.5 E4:.25 G4:.25 C5:.5! E5:.5 D5:.5 C5:.25 D5:.25 E5:1',
         'F5:.5! C5:.5 A4:.5 C5:.25 A4:.25 F4:.5 G4:.25 A4:.25 C5:1',
         'B4:.25 C5:.25 D5:.5! B4:.5 G4:.5 A4:.25 B4:.25 A4:.5 G4:1',
         'D4:.25 E4:.25 F4:.5 A4:.5! D5:.5 C5:.5 A4:.25 B4:.25 C5:.5 E5:.5',
         'D5:.5! A4:.25 F4:.25 E4:.25 F4:.25 E4:.25 C4:.25 D4:1 -:1']

C_AKK = ['Dm', 'C', 'Bbmaj7', 'F', 'Gm7', 'Dm', 'Bb C', 'Asus A7']
C1 = ['A4:.5 D5:1! E5:.5 F5:2', 'E5:1 G5:.5 E5:.5 C5:2', 'D5:.5 F5:1! G5:.5 A5:2', 'C6:1! A5:.5 G5:.5 F5:2',
      'Bb4:.5 D5:1 F5:.5 G5:2!', 'A5:1! F5:.5 E5:.5 D5:2', 'F5:1 D5:.5 F5:.5 G5:1 E5:1', 'D5:2! C#5:2']

THEMEN = {'A1': (A_AKK, A1), 'A2': (A_AKK, A2), 'A3': (A_AKK, A3), 'B1': (B_AKK, B1), 'B2': (B_AKK, B2),
          'Banjo': (A_AKK, BANJO), 'C': (C_AKK, C1)}


def tonhoehe(n):
    k = 2 if n[1] in '#b' else 1
    return {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]] + {'#': 1, 'b': -1}.get(n[1], 0) + 12 * (int(n[k:]) + 1)


def akkord(sym, tr=0):
    """Symbol -> (Grundton 0..11, Tonklassen)"""
    g = sym[:2] if sym[1:2] in ('#', 'b') and sym[:2] in STUFEN else sym[:1]
    r = STUFEN[g] + tr
    return r % 12, [(r + i) % 12 for i in ARTEN[sym[len(g):]]]


def halbe(akk, takt, schlag, tr=0):
    teile = akk[takt].split()
    return akkord(teile[int(schlag >= 2) if len(teile) == 2 else 0], tr)


def lies(takte):
    """Melodietext -> Liste (Schlag, Ton, Dauer, Betonung, Vorschlag)"""
    aus = []
    for t, text in enumerate(takte):
        b = t * 4
        for tok in text.split():
            bet, vor = 1.0, False
            while tok[-1] in '!?~':
                if tok[-1] == '~': vor = True
                else: bet = 1.15 if tok[-1] == '!' else .7
                tok = tok[:-1]
            n, d = tok.split(':')
            if n != '-': aus.append((b, tonhoehe(n), float(d), bet, vor))
            b += float(d)
        assert abs(b - t * 4 - 4) < 1e-6, (t, text)
    return aus


LEITER = {0, 2, 4, 5, 7, 9, 11}  # D-dorisch


def melodie(s, ins, b0, takte, tr=0, vel=.8, lage=0, halten=True):
    noten = lies(takte)
    for k, (b, m, d, bet, vor) in enumerate(noten):
        # kleiner Bogen: Phrasen aus zwei Takten wachsen zur Mitte an
        v = vel * bet * (.93 + .10 * min(b % 8, 8 - b % 8) / 4) * (.92 if b % 1 else 1)
        if vor:
            oben = next(m + i for i in (1, 2, 3) if (m + i) % 12 in LEITER)
            s.note(ins, b0 + b - .11, oben + tr + lage, v * .55, .12, swing=False)
        s.note(ins, b0 + b, m + tr + lage, v)
        if halten and d >= 1.5: s.note(ins, b0 + b + 1, m + tr + lage, v * .5)  # Atem nachlegen


def zweite(s, ins, b0, akk, takte, tr=0, vel=.5, lage=0):
    """Zweite Stimme in Terzen/Sexten unter der Melodie, auf Akkordtönen."""
    unten, oben = (66, 90) if ins == 'flute' else (54, 78)
    for b, m, d, bet, _ in lies(takte):
        if d < .5: continue
        _, pcs = halbe(akk, int(b // 4), b % 4)
        z = next(m - i for i in (3, 4, 5, 8, 9, 6, 7) if (m - i) % 12 in pcs) + tr + lage
        if unten <= z <= oben: s.note(ins, b0 + b, z, vel * bet)


def griff(pcs, vorher, tief=54, hoch=66):
    """Dreiklang in Gitarrenlage, möglichst wenig Bewegung zum vorigen Griff."""
    pcs = pcs if len(pcs) == 3 else [pcs[0], pcs[1], pcs[3]]
    wahl = []
    for a in range(tief, hoch + 1):
        for b in range(a + 2, hoch + 1):
            for c in range(b + 2, hoch + 1):
                if {a % 12, b % 12, c % 12} == set(pcs): wahl.append((a, b, c))
    return min(wahl, key=lambda w: sum(abs(x - y) for x, y in zip(w, vorher)))


def basslage(pc, um=38):
    return min((m for m in range(31, 50) if m % 12 == pc), key=lambda m: abs(m - um))


def begleitung(s, b0, akk, tr=0, vel=.6, art='tanz', banjo=0, bass=.75, lauf=True):
    """Gitarre auf die Nachschläge, Bass Grundton/Quinte mit Übergangstönen, Banjo als Rollfigur."""
    g = (57, 62, 65)
    for t in range(len(akk)):
        b = b0 + t * 4
        for h in (0, 2):
            r, pcs = halbe(akk, t, h, tr)
            g = griff(pcs, g)
            wurzel = basslage(r); zwei = len(akk[t].split()) == 2
            quinte = wurzel + 7 if wurzel + 7 <= 47 else wurzel - 5
            ton = wurzel if h == 0 or zwei else quinte
            s.note('bass', b + h, ton, bass * (1 if h == 0 else .88))
            s.note('guitar', b + h, ton + 12 if ton + 12 >= 42 else ton + 24, vel * .72)
            s.chord('guitar', b + h + 1, g, vel * (.78 if h == 0 else .86), strum=.035)
            if art == 'tanz':
                s.chord('guitar', b + h + 1.5, g[::-1][:2], vel * .5, strum=.03)
                if t % 2 and h == 2: s.chord('guitar', b + h + .5, g[1:], vel * .45, strum=.03)
            if banjo:
                hoch = sorted(m for m in range(60, 77) if m % 12 in pcs)
                figur = [(0, 0), (.5, 2), (1, 1), (1.25, 2), (1.5, 3)] if (t + h // 2) % 2 == 0 else [(.5, 3), (1, 2), (1.5, 1)]
                for o, i in figur: s.note('banjo', b + h + o, hoch[i % len(hoch)], banjo * (1 if o % 1 else .8))
        if lauf and t + 1 < len(akk):  # Bass läuft in den nächsten Takt
            ziel = basslage(halbe(akk, t + 1, 0, tr)[0]); letzter = ton
            if t % 2 and abs(ziel - letzter) > 2:
                leiter = [(x + tr) % 12 for x in LEITER]; x = ziel + (1 if letzter > ziel else -1)
                while x % 12 not in leiter: x += 1 if letzter > ziel else -1
                s.note('bass', b + 3.5, x, bass * .7); s.note('guitar', b + 3.5, x + 12, vel * .5)


def trommel(s, b0, takte, stufe, vel=1.0):
    """Handtrommel und Stampfen: 1 = nur Füße, 2 = Handtrommel, 3 = Tanzboden mit Schellen."""
    for t in range(takte):
        b = b0 + t * 4; fuell = t % 8 == 7
        s.drums(b, 1, .46 * vel, kick='X.......x.......' if stufe == 1 else 'X.....o.x..o..o.' if t % 2 == 0 else 'X.....o.x.o...x.')
        if stufe >= 2: s.drums(b, 1, .5 * vel, snare='....x..o....x.oo' if t % 2 == 0 else '..o.x..o..o.x...')
        if stufe >= 3: s.drums(b, 1, .55 * vel, hat='..x...x...x...xo' if t % 4 != 3 else '..x...x...x.xxxx')
        if fuell and stufe >= 2:
            for i, v in enumerate((.25, .3, .38, .46, .55)): s.note('snare', b + 2.75 + i * .25, None, v * vel)


def halteton(s, ins, b0, akk, tr=0, vel=.4, start=62):
    """Ruhige Mittelstimme: je Akkord der nächstliegende Akkordton, kurz nachgeschlagen."""
    m = start
    for t in range(len(akk)):
        for h in (0, 2):
            r, pcs = halbe(akk, t, h, tr)
            if h == 0 or len(akk[t].split()) == 2:
                kand = [x for x in range(55, 67) if x % 12 in pcs and x % 12 != r]
                m = min(kand, key=lambda x: abs(x - m) + (.6 if x == m else 0))
            s.note(ins, b0 + t * 4 + h, m + 0, vel * (1 if h == 0 else .7))
            s.note(ins, b0 + t * 4 + h + .5, m, vel * .6)


def feuer(s, von, bis, vel):
    b, i = von, 0
    while b < bis:
        s.clip('block/campfire/crackle%d' % (1 + i % 4), b, vel, pan=-.35 if i % 2 else .3, fade=.6, hall=.08)
        b += 6; i += 1


def build(s):
    T = lambda takt: takt * 4
    s.gain('flute', 1.28); s.gain('snare', 1.3); s.gain('hat', 1.4); s.gain('guitar', 1.25); s.gain('kick', .82); s.gain('bass', .88); s.gain('trumpet', 1.15)

    # ---- Vorspiel: Kamin knistert, Gitarre und Füße, das Banjo stimmt den Tanz an
    s.section('Vorspiel', 0)
    feuer(s, 0, T(5), .62)
    begleitung(s, 0, ['Dm', 'G', 'Dm', 'C'], vel=.5, art='ruhig', bass=.6)
    trommel(s, T(1), 3, 1, .8)
    s.line('banjo', T(1), '-:2 D4:.5 G4:.5 B4:1!', .55)
    s.line('banjo', T(2), 'A4:.5! F4:.25 A4:.25 D5:.5 A4:.5 F4:.5 E4:.5 D4:1', .62)
    s.line('banjo', T(3), 'G4:.5 E4:.25 G4:.25 C5:1! E4:.5 G4:.5 E4:1', .66)
    s.line('flute', T(3), '-:2 E5:.25 F5:.25 G5:.5 E5:.5 C5:.5', .55)

    # ---- A: Flöte allein mit Gitarre, Füße stampfen
    s.section('A Flöte', T(4)); b = T(4)
    melodie(s, 'flute', b, A1, vel=.76)
    begleitung(s, b, A_AKK, vel=.55)
    trommel(s, b, 4, 1); trommel(s, b + 16, 4, 2, .8)
    s.line('banjo', b + 4, '-:3 B4:.5? D5:.5?', .6); s.line('banjo', b + 12, '-:2.5 C5:.5 G4:.5 E4:.5', .55)
    s.line('banjo', b + 28, '-:2 A4:.25 C5:.25 D5:.5! E5:.5 C5:.5', .6)

    # ---- A': zweite Stimme, Banjo rollt, Tanzboden
    s.section("A' zu zweit", T(12)); b = T(12)
    melodie(s, 'flute', b, A2, vel=.82)
    zweite(s, 'flute', b, A_AKK, A2, vel=.4); zweite(s, 'harp', b, A_AKK, A2, vel=.58)
    begleitung(s, b, A_AKK, vel=.6, banjo=.42)
    trommel(s, b, 8, 2); s.drums(b + 16, 4, .4, hat='..x...x.')
    s.line('harp', b + 12, '-:3 C5:.25 D5:.25 E5:.25 G4:.25', .55)
    s.line('harp', b + 28, '-:3 A4:.25 B4:.25 C5:.25 E5:.25', .6)

    # ---- B: in die Paralleltonart, weiter Bogen, Banjo antwortet in den Pausen
    s.section('B Refrain', T(20)); b = T(20)
    melodie(s, 'flute', b, B1, vel=.9)
    melodie(s, 'harp', b, B1, vel=.58, lage=-12, halten=False)
    begleitung(s, b, B_AKK, vel=.62, bass=.8)
    halteton(s, 'horn', b, B_AKK, vel=.4)
    trommel(s, b, 8, 3)
    s.line('banjo', b + 4, '-:2.5 E4:.25 G4:.25 C5:.5! G4:.5', .72)
    s.line('banjo', b + 12, '-:1.5 E4:.25 A4:.25 C5:.5! B4:.25 A4:.25 E4:.5 -:.5', .72)
    s.line('banjo', b + 20, '-:3 E5:.25! C5:.25 G4:.25 E4:.25', .72)
    s.line('banjo', b + 28, '-:2.5 A4:.25 C#5:.25 E5:.5! C#5:.25 A4:.25', .75)

    # ---- Banjo-Runde: nur Füße und Bass, dann klatscht der ganze Tisch mit
    s.section('Banjo-Runde', T(28)); b = T(28)
    melodie(s, 'banjo', b, BANJO, vel=.95, halten=False)
    begleitung(s, b, A_AKK[:4], vel=.36, art='ruhig', bass=.72, lauf=False)
    begleitung(s, b + 16, A_AKK[4:], vel=.46, art='ruhig', bass=.75)
    trommel(s, b, 4, 1, 1.05); trommel(s, b + 16, 4, 2)
    s.drums(b, 4, .5, snare='....x.......x...', hat='............x.x.')
    s.line('flute', b + 4, '-:3 D5:.25 E5:.25 G5:.5!', .55); s.line('flute', b + 12, '-:3 G5:.5! E5:.5', .55)
    s.line('flute', b + 16, '-:3 C6:.5! A5:.5 | -:3 B5:.5! G5:.5', .6)
    s.line('trombone', b + 16, 'F3:1 C3:.5 F3:.5 A3:1 -:1 G3:1 D3:.5 G3:.5 B3:1 -:1 D3:1 A3:1 A3:1 E3:1', .46)
    s.line('trombone', b + 28, 'D3:1! -:1 A3:.5 G3:.5 F3:.5 E3:.5', .45)

    # ---- Stille Strophe: halbes Tempo, Harfe am Kamin
    s.section('Stille Strophe', T(36)); b = T(36); s.tempo_at(b - 2, 108); s.tempo_at(b, 90)
    feuer(s, b - 2, b + 32, .62)
    melodie(s, 'flute', b, C1, vel=.62)
    for t in range(8):
        for h in (0, 2):
            r, pcs = halbe(C_AKK, t, h); c = b + t * 4 + h
            lage = [m for m in range(55, 75) if m % 12 in pcs]
            lage = lage[:5] if t < 4 else lage[1:6]
            for i, k in enumerate((0, 2, 1, 3) if h == 0 else (1, 3, 2, 4)):
                s.note('harp', c + i * .5, lage[min(k, len(lage) - 1)], .56 if i == 0 else .44)
            w = basslage(r)
            if h == 0 or len(C_AKK[t].split()) == 2: s.note('bass', c, w, .6); s.note('guitar', c, w + 12, .5)
            elif t >= 2: s.note('guitar', c, basslage((r + 7) % 12) + 12, .4)
    # zweite Hälfte: Gegenstimme wie ein Gast, der leise mitsingt
    s.line('vibes', b + 16, 'G4:2 Bb4:2 | A4:1.5 G4:.5 F4:2 | D4:1 F4:1 E4:1 G4:1 | A4:2 G4:2', .5)
    s.line('horn', b + 16, 'D4:1 -:1 F4:1 -:1 | F4:1 -:1 D4:1 -:1 | Bb3:1 -:1 C4:1 -:1 | D4:1 -:1 C#4:1 -:1', .36)
    s.line('bell', b + 8, '-:2 F6:.5? D6:.5? A5:1?', .5); s.line('bell', b + 24, '-:2 C6:.5? E6:.5? G6:1?', .5)
    s.drums(b + 16, 4, .3, kick='X.......o.......')

    # ---- Anlauf: ein Fuß nach dem anderen, H-Dur führt nach E
    s.section('Anlauf', T(44)); b = T(44); s.tempo_at(b, 104); s.tempo_at(b + 4, 116)
    s.line('banjo', b, 'B3:.5 D#4:.5 F#4:.5 A4:.5! F#4:.5 A4:.5 B4:1! | B4:.25 A4:.25 F#4:.25 A4:.25 B4:.5 D#5:.5! F#5:.5 D#5:.5 B4:.5 A4:.5', .72)
    s.line('flute', b + 4, '-:2 B4:.25 C#5:.25 D#5:.25 E5:.25 F#5:.5! A5:.5', .7)
    begleitung(s, b, ['Bsus', 'B7'], vel=.5, bass=.72, lauf=False)
    s.drums(b, 1, .5, kick='X...x...x...x...'); s.drums(b + 4, 1, .55, kick='X...x...x.x.x.x.')
    s.roll('snare', b + 4, 4, v0=.12, v1=.5, step=.25)

    # ---- Letzte Runde: einen Ton höher, wird Schritt für Schritt schneller
    s.section('Letzte Runde A', T(46)); b = T(46)
    for i, q in enumerate((124, 126, 128, 131, 133, 135)): s.tempo_at(b + i * 8, q)
    melodie(s, 'flute', b, A3, 2, vel=.88)
    zweite(s, 'flute', b, A_AKK, A3, 2, vel=.42); zweite(s, 'harp', b, A_AKK, A3, 2, vel=.5)
    begleitung(s, b, A_AKK, 2, vel=.64, banjo=.48, bass=.84)
    trommel(s, b, 8, 3, 1.05)
    halteton(s, 'trombone', b, A_AKK, 2, vel=.34)
    s.line('banjo', b + 12, '-:3 D5:.25! E5:.25 D5:.25 B4:.25', .7)
    s.line('banjo', b + 28, '-:3 B4:.25 C#5:.25 D5:.25 F#5:.25', .75)

    s.section('Letzte Runde B', T(54)); b = T(54)
    melodie(s, 'flute', b, B2, 2, vel=.95)
    tief = B1[:4] + ['F5:1 D5:.5 F5:.5 Bb5:1! Bb5:.5 F5:.5'] + B1[5:]
    melodie(s, 'trumpet', b, tief, 2, vel=.56, lage=-12, halten=False)
    zweite(s, 'flute', b, B_AKK, B2, 2, vel=.42)
    begleitung(s, b, B_AKK, 2, vel=.68, banjo=.52, bass=.9)
    halteton(s, 'horn', b, B_AKK, 2, vel=.46, start=64)
    trommel(s, b, 8, 3, 1.15)
    for t in (0, 2, 4, 6): s.note('xylophone', b + t * 4, {0: 'D6', 2: 'B5', 4: 'G6', 6: 'B5'}[t], .4)

    # ---- Ausklang: letzte Zeile, noch einmal leise, dann heben alle den Krug
    s.section('Ausklang', T(62)); b = T(62); s.tempo_at(b, 130)
    schluss = ['Dm Am', 'Dm', 'Dm Am']
    melodie(s, 'flute', b, A3[6:8], 2, vel=.9); zweite(s, 'harp', b, schluss, A3[6:8], 2, vel=.6)
    begleitung(s, b, schluss[:2], 2, vel=.64, banjo=.45, bass=.85, lauf=False); trommel(s, b, 1, 3, 1.1); s.drums(b + 4, 1, .5, kick='X.......x.......')
    s.line('banjo', b + 4, '-:2 E5:.25! D5:.25 B4:.5 G4:.5 F#4:.5', .7)
    b += 8
    for i, q in enumerate((112, 98, 82, 66)): s.tempo_at(b + i, q)
    melodie(s, 'flute', b, [A1[6]], 2, vel=.66, halten=False)
    begleitung(s, b, schluss[2:], 2, vel=.45, art='ruhig', bass=.6, lauf=False)
    s.line('harp', b, 'B4:1 G4:1 F#4:1 D4:1', .5)
    b += 4; s.tempo_at(b, 84)
    s.chord('guitar', b, 'E3 B3 E4', .8, strum=.05); s.chord('harp', b, 'B3 E4 G#4 B4', .72, strum=.05)
    s.chord('banjo', b + .1, 'E4 G#4 B4 E5', .6, strum=.07); s.chord('trombone', b, 'E3 B3', .5); s.note('horn', b, 'G#4', .4)
    s.note('bass', b, 'E2', .9); s.note('kick', b, None, .5); s.note('snare', b, None, .35)
    s.line('flute', b, 'E5:.25! F#5:.25 G#5:.25 B5:.25 E6:1! E6:1? -:1', .8)
    s.chord('harp', b + 1, 'E4 G#4 B4 E5', .5, strum=.08); s.chord('guitar', b + 2, 'B3 E4', .4, strum=.06)
    s.note('bass', b + 2, 'E2', .55); s.note('bell', b + 2, 'B6', .28); s.note('bell', b + 2.5, 'E7', .22)
    s.chord('harp', b + 3, 'E4 B4', .34, strum=.1); s.note('kick', b + 3, None, .3)
    feuer(s, b - 4, b + 5, .62)
