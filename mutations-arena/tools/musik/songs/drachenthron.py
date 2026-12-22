"""Drachenthron – episches Orchester in c-Moll, Finale einen Ganzton höher in d-Moll, Schluss in D-Dur."""
META = dict(titel='Drachenthron', stimmung='Majestätisch, düster, siegreich', genre='Episch', icon='DRAGON_HEAD',
            song=dict(bpm=100, seed=41, reverb=1.15, human=.005))

TON = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def pc(n): return (TON[n[0]] + n.count('#') - n[1:].count('b')) % 12


def hoehe(n): return TON[n[0]] + n.count('#') - n[1:].count('b') + 12 * (int(n[-1]) + 1)


def ab(klasse, unten): return unten + (klasse - unten) % 12  # tiefster Ton dieser Tonklasse ab "unten"


def toene(text):
    """'C4:1.5 -:.5 Eb4:1!' -> (Schlag, Tonhöhe, Dauer, Akzent)"""
    b = 0
    for tok in text.replace('|', ' ').split():
        akz = 1.0
        while tok[-1] in '!?': akz *= 1.15 if tok[-1] == '!' else .75; tok = tok[:-1]
        n, d = tok.split(':'); d = float(d)
        if n != '-': yield b, hoehe(n), d, akz
        b += d


MITTE = dict(guitar=54, trombone=54, flute=78, bell=90, chime=90, bassattack=42, bass=42, didgeridoo=42)


def passt(inst, h): return abs(h - MITTE.get(inst, 66)) <= 12


def singe(s, beat, text, stimmen, vel, halt=(), tr=0):
    """Melodie in mehreren Klangfarben (Doppelungen außerhalb ihres Umfangs entfallen); lange Töne leben weiter, indem andere Farben sie leiser neu anschlagen.
    stimmen: (Instrument, Oktavversatz, Anteil), halt: dasselbe für die Nachschläge im Achtelraster."""
    for b, h, d, akz in toene(text):
        for j, (inst, okt, f) in enumerate(stimmen):
            if j == 0 or passt(inst, h + tr + 12 * okt): s.note(inst, beat + b, h + tr + 12 * okt, vel * akz * f)
        if d >= 1.5 and halt:
            for k in range(1, int(d * 2)):
                inst, okt, f = halt[(k - 1) % len(halt)]
                if passt(inst, h + tr + 12 * okt): s.note(inst, beat + b + k * .5, h + tr + 12 * okt, vel * f * max(.35, 1 - .13 * (k - 1)))


# ---- Harmonie (alles in c-Moll notiert, tr verschiebt)
AKKORD = {'Cm': 'C Eb G', 'Bb': 'Bb D F', 'Ab': 'Ab C Eb', 'Eb': 'Eb G Bb', 'Fm': 'F Ab C', 'G': 'G B D', 'Db': 'Db F Ab',
          'C': 'C E G', 'Gm': 'G Bb D'}


def harmonie(name):
    """'Eb/G' -> (Bass-Tonklasse, Akkord-Tonklassen)"""
    a, _, b = name.partition('/')
    k = [pc(n) for n in AKKORD[a].split()]
    return (pc(b) if b else k[0]), k


def stufen(name, unten, tr=0):
    """Bass, die nächsten beiden Akkordtöne darüber und die Oktave."""
    b, k = harmonie(name); g = ab((b + tr) % 12, unten)
    oben = sorted((x + tr - g) % 12 for x in k if (x + tr - g) % 12)
    return [g, g + oben[0], g + oben[1], g + 12]


def satz(namen, unten, tr=0):
    """Dreistimmige Akkordlagen mit kleinsten Bewegungen, Umfang eine Oktave ab "unten"."""
    aus, vor = [], None
    for n in namen:
        k = harmonie(n)[1]
        lagen = [sorted(ab((x + tr) % 12, unten + v) for x in k) for v in range(0, 6)]
        vor = min(lagen, key=lambda l: sum(abs(a - b) for a, b in zip(l, vor))) if vor else lagen[0]
        aus.append(vor)
    return aus


# ---- Orchester
def ostinato(s, beat, name, muster, vel, tr=0, harfe=0.0):
    """Tiefe "Streicher": Sechzehntelfigur über den Akkordstufen 0–3, Bass auf den Hauptzeiten."""
    g, b = stufen(name, 42, tr), stufen(name, 30, tr)
    for i, c in enumerate(muster):
        if c == '.': continue
        akz = 1.0 if i % 8 == 0 else .82 if i % 4 == 0 else .62
        s.note('guitar', beat + i * .25, g[int(c)], vel * akz)
        if harfe and i % 2 == 0: s.note('harp', beat + i * .25, g[int(c)] + 12, vel * akz * harfe)
        if i in (0, 6, 8, 14): s.note('bass', beat + i * .25, b[0] if i != 14 else b[2], vel * akz * .95)


def tremolo(s, beat, dauer, lage, v0, v1, inst='harp'):
    """Streichertremolo: Akkordtöne wechseln sich in Sechzehnteln ab (nie derselbe Ton zweimal)."""
    n = int(dauer * 4); folge = [0, 2, 1, 2]
    for i in range(n): s.note(inst, beat + i * .25, lage[folge[i % 4]], (v0 + (v1 - v0) * i / n) * (1 if i % 4 == 0 else .8))


def pauke(s, beat, vel, semis=0, dauer=None):
    """Große Trommel aus dem echten Herzschlag-Klang des Wächters, mit Notenblock-Kick als Anschlag."""
    s.clip('mob/warden/heartbeat_1', max(0, beat - .05), vel * .50, semis, dur=dauer, hall=.3)
    s.note('kick', beat, None, vel * .60)


def pauken(s, takt, muster, vel):
    """X tief+laut, x mittel, o leise und höher; 16 Felder je Takt."""
    for i, c in enumerate(muster):
        if c == '.': continue
        v, st = {'X': (1, 0), 'x': (.72, 3), 'o': (.5, 7)}[c]
        pauke(s, takt + i * .25, vel * v, st, 1.2 if c == 'X' else .5)


def wirbel(s, beat, dauer, v0, v1):
    """Trommelwirbel: kleine Trommel in Zweiunddreißigsteln, darunter anschwellende Pauken."""
    s.roll('snare', beat, dauer, v0=v0, v1=v1, step=.125)
    n = int(dauer * 2)
    for i in range(n): pauke(s, beat + i * .5, (v0 + (v1 - v0) * i / n) * 1.1, 3 if i % 2 else 0, .45)


def glocke(s, beat, vel, semis=-6.4): s.clip('block/bell/bell_use01', beat, vel, semis, pan=.1, hall=.5)


# ---- Themen
THEMA_A = ['G3:1 C4:1.5! D4:.5 Eb4:1', 'D4:1.5! C4:.5 Bb3:2', 'C4:1 Eb4:1.5! D4:.5 C4:1', 'Bb3:3 -:1',
           'Ab3:1 C4:1.5! D4:.5 Eb4:1', 'Eb4:1.5! D4:.5 C4:2', 'C4:1 Eb4:1.5! C4:.5 Ab3:1', 'D4:1.5! C4:.5 B3:2']
THEMA_A2 = ['G3:1 C4:1.5! D4:.5 Eb4:1', 'D4:1.5! Eb4:.25 C4:.25 Bb3:2', 'C4:.5 D4:.5 Eb4:1.5! D4:.5 C4:1', 'Bb3:2.5 Ab3:.5 G3:1',
            'Ab3:1 C4:1.5! D4:.5 Eb4:1', 'Eb4:1! F4:.25 Eb4:.25 D4:.5 C4:2', 'C4:.5 D4:.5 Eb4:1.5! C4:.5 Ab3:1', 'D4:1.5! C4:.5 B3:2']
THEMA_F = ['G3:1 C4:1.5! D4:.5 Eb4:1', 'D4:1.5! C4:.5 Bb3:1 D4:1', 'C4:.5 D4:.5 Eb4:1.5! D4:.5 C4:1', 'Bb3:2.5 Ab3:.5 G3:1',
           'Ab3:.5 Bb3:.5 C4:1.5! D4:.5 Eb4:1', 'Eb4:1.5! D4:.25 Eb4:.25 C4:2', 'C4:.5 D4:.5 Eb4:1.5! C4:.5 Ab3:1', 'D4:1.5! Eb4:.25 D4:.25 B3:2']
HARM_A = ['Cm', 'Bb', 'Ab', 'Eb/G', 'Fm', 'Cm/Eb', 'Ab', 'G']
HARM_A2 = ['Cm', 'Bb/D', 'Ab', 'Eb/G', 'Fm', 'Cm/Eb', 'Fm/Ab', 'G']
ANTWORT = {1: '-:2 F4:.5 G4:.5 Bb4:1', 3: '-:1 Eb4:.5 F4:.5 G4:.5 Bb4:1.5', 5: '-:2 G4:.5 C5:.5 Eb5:1!', 7: '-:2 G4:.5 B4:.5 D5:1!'}
GEGEN_A = ['C3:2 Eb3:1 G3:1', 'F3:2 D3:1 F3:1', 'Eb3:2 Ab3:1 C4:1', 'Bb3:1 G3:.5 Ab3:.5 Bb3:1 G3:1',
           'C4:2 Ab3:1 F3:1', 'G3:2 C4:1 G3:1', 'Ab3:1.5 Bb3:.5 C4:1 Ab3:1', 'G3:1 A3:.5 B3:.5 D4:2']
THEMA_B = ['Bb4:1 G4:.5 Bb4:.5 Eb5:2!', 'F5:1.5! D5:.5 Bb4:2', 'Eb5:1! D5:.5 Eb5:.5 C5:2', 'C5:1 Bb4:.5 C5:.5 Ab4:1.5 -:.5',
           'Bb4:1 G4:.5 Bb4:.5 Eb5:2!', 'Eb5:.5 F5:1.5! Eb5:.5 C5:1.5', 'Ab4:.5 C5:.5 Eb5:1 D5:1.5! C5:.5', 'C5:1 B4:2.5 -:.5']
GEGEN_B = ['G3:2 Bb3:2', 'F3:2 Bb3:1 D4:1', 'G3:2 Eb4:1 C4:1', 'Ab3:1 C4:1 Eb4:2', 'G3:2 Bb3:2', 'C4:2 Ab3:1 C4:1', 'Ab3:2 F3:1 Ab3:1', 'G3:2 F3:1 D3:1']
HARM_B = ['Eb', 'Bb/D', 'Cm', 'Ab', 'Eb/G', 'Ab', 'Fm', 'G']

OSTI = ['0.203.2.0.201.2.', '0.203.210.203.2.', '0.021.230.021.2.', '0.203.2.0.231.23']


def intro(s):
    s.section('Intro', 0)
    s.clip('mob/enderdragon/wings1', 0, .16, -5, pan=-.4, hall=.6)
    figur = ['C4:1 G4:.5 D5:.5 Eb5:1.5 D5:.5', 'C4:1 Ab4:.5 C5:.5 Eb5:1.5 C5:.5', 'F4:1 C5:.5 Ab4:.5 F5:1.5 Eb5:.5', 'G4:1 C5:.5 D5:.5 B4:2']
    for t, f in enumerate(figur):
        for b, h, d, _ in toene(f): s.note('harp', t * 4 + b, h, .5 + .04 * t, echo=.32)
        g = [36, 32, 41, 31][t]
        for b, v in ((0, .5), (.5, .3), (1.5, .36), (2, .42), (2.75, .3), (3.25, .34)): s.note('didgeridoo', t * 4 + b, g, v)
        s.note('guitar', t * 4, g + 12, .42); s.note('guitar', t * 4 + 2, g + 19, .3)
    glocke(s, 0, .55); glocke(s, 8, .42)
    s.note('bell', 6.5, 'Eb6', .3); s.note('bell', 7, 'C6', .26); s.note('bell', 14.5, 'D6', .3); s.note('chime', 15, 'G6', .24)
    for b, v in ((12, .35), (14, .42), (15, .5), (15.5, .4)): pauke(s, b, v, 0, .8)


def thema_a(s, t0):
    s.section('Thema A', t0 * 4)
    lagen = satz(HARM_A, 55)
    for i in range(8):
        b = (t0 + i) * 4; v = [.60, .60, .64, .58, .66, .70, .72, .68][i]
        singe(s, b, THEMA_A[i], [('trombone', 0, 1), ('horn', 0, .62), ('guitar', 0, .7)], v, [('horn', 0, .42), ('trombone', 0, .42)])
        st = stufen(HARM_A[i], 30)
        for x, w in ((0, .55), (1.5, .36), (2, .46), (3.25, .34)): s.note('didgeridoo', b + x, st[0], w)
        s.note('bass', b, st[0], .55); s.note('bass', b + 2.5, st[2] if st[2] <= 54 else st[0], .4)
        # Harfe: ruhige, gebrochene Akkorde, dichter in der zweiten Hälfte
        l = lagen[i]; wege = [0, 1, 2, 1] if i < 4 else [0, 1, 2, 1, 2, 1]
        for k, w in enumerate(wege):
            x = (k + .5) if i < 4 else [.5, 1, 1.5, 2.5, 3, 3.5][k]
            if (i, x) in ((0, 2.5), (2, 2.5), (5, 1.5)): continue  # Platz für den Durchgangston D der Melodie
            s.note('harp', b + x, l[w] + 12 if l[w] + 12 <= 78 else l[w], .34 + .012 * i)
        pauken(s, b, ['X.......o.......', 'X.......o...o...', 'X.....o.x.......', 'X.......x.o.o.o.'][i % 4], .42 + .025 * i)
    # Flöte beantwortet die Pausen
    singe(s, (t0 + 3) * 4, '-:1.5 G4:.5 Bb4:.5 Eb5:1.5', [('flute', 0, 1)], .42)
    singe(s, (t0 + 5) * 4, '-:2.5 G4:.5 C5:.5 Eb5:.5', [('flute', 0, 1)], .42)
    b = (t0 + 7) * 4; s.roll('snare', b + 2, 2, v0=.1, v1=.42, step=.125)
    singe(s, b, '-:2 G4:.25 A4:.25 B4:.25 D5:.25 F5:.25 D5:.25 B4:.25 G4:.25', [('harp', 0, 1)], .45)
    glocke(s, t0 * 4, .4)


def thema_a2(s, t0):
    s.section('Thema A2', t0 * 4)
    for i in range(8):
        b = (t0 + i) * 4; v = [.76, .76, .80, .76, .82, .85, .86, .84][i]
        singe(s, b, THEMA_A2[i], [('trombone', 0, 1), ('horn', 0, .5), ('guitar', 0, .6), ('harp', 1, .78)], v, [('horn', 0, .5), ('harp', 1, .42)])
        if i in ANTWORT: singe(s, b, ANTWORT[i], [('trumpet', 0, 1), ('flute', 0, .5)], .52 + .03 * i, [('horn', 0, .5)])
        ostinato(s, b, HARM_A2[i], OSTI[[0, 1, 0, 3, 2, 1, 2, 3][i]], .62 + .012 * i)
        s.note('didgeridoo', b, stufen(HARM_A2[i], 30)[0], .5); s.note('didgeridoo', b + 2.5, stufen(HARM_A2[i], 30)[0], .38)
        pauken(s, b, ['X.....x.X...o...', 'X.....x.X.o.x...', 'X...o.x.X...o...', 'X.....x.x.o.x.oo'][i % 4], .62)
        if i >= 4: s.drums(b, 1, .34 + .02 * i, snare='....x..o....x.oo')
    wirbel(s, (t0 + 7) * 4 + 2, 2, .2, .62)


def thema_b(s, t0):
    s.section('Thema B', t0 * 4)
    lagen = satz(HARM_B, 54)
    for i in range(8):
        b = (t0 + i) * 4; v = [.80, .82, .80, .76, .82, .88, .86, .84][i]
        singe(s, b, THEMA_B[i], [('trumpet', 0, 1), ('harp', 0, .78), ('flute', 0, .55)], v, [('horn', 0, .5), ('harp', 0, .5), ('flute', 0, .32)])
        singe(s, b, GEGEN_B[i], [('trombone', 0, 1), ('guitar', 0, .7)], .60, [('trombone', 0, .4)])
        st = stufen(HARM_B[i], 30); g = stufen(HARM_B[i], 42)
        # gehender Bass statt Ostinato: der Teil atmet weiter
        for x, k, w in ((0, 0, .78), (1.5, 0, .5), (2, 2, .66), (3, 1, .55), (3.5, 0, .5)): s.note('bass', b + x, st[k], w)
        for x, k, w in ((.5, 2, .42), (1, 3, .46), (1.5, 2, .4), (2.5, 3, .46), (3, 2, .42), (3.5, 1, .4)): s.note('guitar', b + x, g[k], w)
        for x in ((.5, 1.5, 2.5, 3.5) if i % 2 else (.5, 1.5, 2.5)):
            for h in lagen[i]: s.note('vibes', b + x, h, .32)
        pauken(s, b, ['X.....x.x.......', 'X...x...X.....o.', 'X.....x.x...o...', 'X...x...x.o.x.o.'][i % 4], .66)
        s.drums(b, 1, .42, snare=['....x.......x..o', '....x..o....x...', '....x.....o.x...', '....x..o..oox.xx'][i % 4])
    for i in (0, 4): s.note('bell', (t0 + i) * 4, 'Bb5', .36); s.note('bell', (t0 + i) * 4 + 2, 'Eb6', .34)
    singe(s, (t0 + 3) * 4, '-:2.5 Ab4:.25 Bb4:.25 C5:.25 D5:.25 Eb5:.25 F5:.25', [('harp', 0, 1), ('flute', 1, .5)], .5)
    s.roll('snare', (t0 + 7) * 4 + 2, 2, v0=.12, v1=.55, step=.125)


def ritt(s, t0):
    """Dunkles Zwischenspiel: Unisono-Riff mit Trompetenstößen, neapolitanische Wendung nach Des."""
    s.section('Drachenritt', t0 * 4)
    riff = ['C3:.5! G3:.25 C3:.25 D3:.5 Eb3:.5 C3:.5! G3:.5 F#3:.5 G3:.5', 'Db3:.5! Ab3:.25 Db3:.25 Eb3:.5 F3:.5 Db3:.5! Ab3:.5 F3:.5 Ab3:.5',
            'C3:.5! G3:.25 C3:.25 Eb3:.5 G3:.5 C4:.5! Bb3:.5 G3:.5 Eb3:.5', 'F3:.5! C4:.25 F3:.25 Ab3:.5 C4:.5 B3:1! G3:.5 D3:.5']
    stoss = [('-:1.5 C5:.5! -:1 Eb5:.5 D5:.5', 'Eb4 G4'), ('-:1.5 Db5:.5! -:1 F5:.5 Eb5:.5', 'F4 Ab4'),
             ('-:1.5 C5:.5! Eb5:.5 -:.5 G4:.5 C5:.5', 'Eb4 G4'), ('Ab4:.5 C5:.5 F5:1! D5:1.5! -:.5', '')]
    for i in range(4):
        b = (t0 + i) * 4
        singe(s, b, riff[i], [('guitar', 0, 1), ('trombone', 0, .85), ('bassattack', -1, .62), ('harp', 1, .5)], .70 + .02 * i)
        singe(s, b, stoss[i][0], [('trumpet', 0, 1), ('horn', 0, .7), ('harp', 0, .6)], .74 + .03 * i, [('horn', 0, .5)])
        for n in stoss[i][1].split(): s.note('horn', b + 1.5, hoehe(n), .55); s.note('trumpet', b + 1.5, hoehe(n), .42)
        pauken(s, b, ['X..xX.x.X.x.x.x.', 'X..xX.x.X..xx.oo', 'X..xX.x.X.x.x.x.', 'X..xX.x.X.......'][i], .60)
        s.drums(b, 1, .40, snare=['....x..o....x...', '....x..o..o.x.oo', '....x..o....x..o', '....x..ox.......'][i])


def stille(s, t0):
    """Flöte und Glocke allein über dem leeren Thronsaal; Takte 7–8 führen über B-Dur und A nach d-Moll."""
    s.section('Stille', t0 * 4)
    mel = ['C5:1.5 Eb5:.5 G5:2', 'F5:1 Eb5:.5 D5:.5 Bb4:2', 'Ab4:1 C5:1.5 D5:.5 Eb5:1', 'Eb5:1 D5:.5 C5:.5 G4:2', 'C5:1.5 Eb5:.5 Ab5:2', 'G5:1 F5:.5 Eb5:.5 F5:2']
    harm = ['Ab', 'Gm', 'Fm', 'Cm/Eb', 'Ab', 'Bb']; lagen = satz(harm, 55)
    s.clip('mob/enderdragon/wings1', t0 * 4, .18, -5, pan=.4, hall=.6)
    for i in range(6):
        b = (t0 + i) * 4; v = .58 + .02 * i
        for x, h, d, a in toene(mel[i]):
            s.note('flute', b + x, h, v * a, echo=.3 if d >= 1.5 else 0)
            s.note('vibes', b + x, h if h <= 78 else h - 12, v * .62)
            if d >= 1.5: s.note('harp', b + x + .5, h - 12, .3); s.note('flute', b + x + 1, h, v * .5)
        l = lagen[i]
        for x, k, w in ((0, 0, .42), (.5, 1, .32), (1, 2, .36), (2, 1, .36), (2.5, 2, .32), (3, 1, .3)) if i % 2 == 0 else ((0, 0, .42), (1, 1, .34), (1.5, 2, .32), (2.5, 1, .34), (3.5, 2, .3)):
            s.note('harp', b + x, l[k], w)
        g = stufen(harm[i], 30); s.note('bass', b, g[0], .5); s.note('guitar', b, g[0] + 12, .42); s.note('guitar', b + 2, g[2] if g[2] >= 42 else g[2] + 12, .32)
        s.note('didgeridoo', b + 2, g[0], .3)
    for b, n in ((2.5, 'G6'), (7, 'Bb6'), (10.5, 'C6'), (14.5, 'G6'), (18.5, 'Eb6'), (23, 'F6')): s.note('bell', t0 * 4 + b, hoehe(n), .3); s.note('chime', t0 * 4 + b + .5, hoehe(n), .22)
    glocke(s, t0 * 4, .4); pauke(s, (t0 + 3) * 4, .34); pauke(s, (t0 + 5) * 4, .4); pauke(s, (t0 + 5) * 4 + 2, .44)
    b = (t0 + 6) * 4; s.section('Aufbruch', b)
    # ab hier in klingender Tonart: g-Moll/B, dann A-Dur
    singe(s, b, 'G4:1 Bb4:.5 D5:.5 F5:1 E5:.5 D5:.5 | C#5:1! E4:.5 A4:.5 C#5:.5 E5:1 -:.5', [('trumpet', 0, 1), ('horn', 0, .7), ('harp', 0, .7)], .68, [('horn', 0, .5)])
    singe(s, b, 'D4:2 G3:2 | A3:1 C#4:1 E4:1.5', [('trombone', 0, 1), ('horn', 0, .6)], .62, [('trombone', 0, .5)])
    tremolo(s, b, 4, [55, 58, 62], .28, .48); tremolo(s, b + 4, 3.5, [57, 61, 64], .46, .72)
    for k in range(7): s.note('bass', b + k * .5, 34, .4 + .03 * k); s.note('guitar', b + k * .5, [46, 50, 53][k % 3] if k % 2 else 46, .36 + .03 * k)
    s.note('bass', b + 3.5, 32 + 1, .6)
    for k in range(7): s.note('bass', b + 4 + k * .5, 33 if k % 2 == 0 else 45, .62 + .03 * k); s.note('guitar', b + 4 + k * .5, [45, 52, 49, 52][k % 4], .55 + .03 * k)
    wirbel(s, b + 2, 5.5, .12, .72)


def finale(s, t0):
    s.section('Finale', t0 * 4)
    tr = 2; lagen = satz(HARM_A2, 57, tr)
    zweite = ['Eb4:1 G4:1.5 G4:.5 C5:1', 'F4:1.5 F4:.5 F4:2', 'Ab4:1 C5:1.5 Ab4:.5 Ab4:1', 'G4:3 -:1',
              'F4:1 Ab4:1.5 Ab4:.5 C5:1', 'G4:1.5 G4:.5 G4:2', 'F4:1 C5:1.5 Ab4:.5 F4:1', 'B4:1.5 G4:.5 G4:2']
    s.clip('note/bd', t0 * 4 - .15, .32, -4, hall=.4)
    for i in range(8):
        b = (t0 + i) * 4; v = [.98, .97, 1.0, .95, 1.0, 1.04, 1.04, 1.02][i]
        singe(s, b, THEMA_F[i], [('trumpet', 1, 1), ('harp', 1, .85), ('flute', 1, .5), ('horn', 1, .5)], v, [('horn', 1, .55), ('harp', 1, .5), ('flute', 1, .4)], tr)
        singe(s, b, zweite[i], [('trumpet', 0, .55), ('horn', 0, .6)], v, tr=tr)
        singe(s, b, GEGEN_A[i], [('trombone', 0, 1), ('guitar', 0, .75)], .82, [('trombone', 0, .5)], tr)
        ostinato(s, b, HARM_A2[i], OSTI[[2, 1, 3, 0, 2, 3, 1, 3][i]], .78, tr, .6)
        # hohe Funken nur auf Phrasenschwerpunkten
        if i % 2 == 0: s.note('bell', b + 1, hoehe('C6') + tr, .36)
        pauken(s, b, ['X..xx.x.X.x.x...', 'X..xx.x.X..xx.o.', 'X..xx.x.X.x.x.x.', 'X..xx.x.x.xox.xx'][i % 4], .64)
        s.drums(b, 1, .50, snare=['....X..o..o.X...', '....X..o....X.oo', '..o.X..o..o.X..o', '....X.ooX.o.X.xx'][i % 4])
    singe(s, (t0 + 3) * 4, '-:2 G4:.25 Ab4:.25 Bb4:.25 C5:.25 D5:.25 Eb5:.25 F5:.25 G5:.25', [('flute', 0, 1), ('flute', 1, .5)], .55, tr=tr)
    singe(s, (t0 + 7) * 4, '-:2 G4:.25 A4:.25 B4:.25 D5:.25 F5:.25 D5:.25 B4:.25 D5:.25', [('flute', 0, 1), ('flute', 1, .5)], .55, tr=tr)
    s.roll('snare', (t0 + 7) * 4 + 2, 2, v0=.2, v1=.66, step=.125)


def kroenung(s, t0):
    s.section('Krönung', t0 * 4)
    tr = 2
    mel = ['Bb4:1 G4:.5 Bb4:.5 Eb5:2!', 'D5:1.5! C5:.5 Bb4:1 D5:1', 'Eb5:1! D5:.5 Eb5:.5 C5:2', 'C5:1 Bb4:.5 C5:.5 Eb5:2!',
           'Eb5:.5 C5:.5 Ab4:1 C5:1 D5:1', 'D5:1.5! C5:.5 B4:2', 'C5:1! Eb5:1 D5:1.5! D5:.5']
    unter = ['G4:1 Eb4:.5 G4:.5 G4:2', 'F4:1.5 F4:.5 F4:1 F4:1', 'G4:1 G4:.5 G4:.5 Eb4:2', 'Ab4:1 F4:.5 Ab4:.5 Ab4:2', 'C5:.5 Ab4:.5 F4:1 Ab4:1 Ab4:1', 'G4:1.5 G4:.5 G4:2', 'Ab4:1 C5:1 Bb4:1.5 Bb4:.5']
    harm = ['Eb', 'Bb/D', 'Cm', 'Ab', 'Fm', 'G']
    gegen = GEGEN_B[:3] + ['Ab3:1 C4:1 Eb4:1 C4:1', 'Ab3:2 C4:1 Ab3:1', 'G3:1.5 F3:.5 D4:2', 'Eb3:1 Ab3:1 F3:1 Bb3:1']
    for i in range(7):
        b = (t0 + i) * 4; v = [1.0, 1.0, 1.02, 1.05, 1.03, 1.05, 1.08][i]
        singe(s, b, mel[i], [('trumpet', 0, 1), ('harp', 0, .85), ('flute', 1, .48), ('flute', 0, .5)], v, [('horn', 0, .55), ('harp', 0, .5), ('trumpet', 0, .4)], tr)
        singe(s, b, unter[i], [('trumpet', 0, .55), ('horn', 0, .62)], v, tr=tr)
        singe(s, b, gegen[i], [('trombone', 0, 1), ('guitar', 0, .75)], .86, [('trombone', 0, .5)], tr)
        s.drums(b, 1, .52, snare=['....X..o....X.oo', '....X..o..o.X...', '..o.X..o....X.oo', '....X..o..xxX.xx', '....X..o..o.X.oo', 'X...X...xxxxxxxx', 'X.......X.......'][i])
        pauken(s, b, ['X..xx.x.X.x.x...', 'X..xx.x.X..xx.o.', 'X..xx.x.X.x.x.x.', 'X..xx.x.X.x.xoxx', 'X..xx.x.X.x.x...', 'X...X...X.x.X.x.', 'X.....x.X...x.xx'][i], .67)
        if i < 6: ostinato(s, b, harm[i], OSTI[[1, 0, 2, 3, 0, 1][i]], .80, tr, .6)
        s.note('bell', b + (2 if i in (0, 3) else 0), hoehe('G6' if i == 0 else 'Eb6' if i in (2, 3) else 'D6' if i in (1, 5) else 'C6') + tr, .36)
    # B – C – D: die alte Königskadenz, breiter werdend
    b = (t0 + 6) * 4
    for x, n in ((0, 'Ab'), (2, 'Bb')):
        g = stufen(n, 42, tr); t = stufen(n, 30, tr)
        for k in range(4): s.note('guitar', b + x + k * .5, g[[0, 2, 3, 2][k]], .72); s.note('bass', b + x + k * .5, t[0 if k != 2 else 3], .78)
    e = (t0 + 7) * 4; s.section('Schluss', e)
    # D-Dur: großer Akkord, atmendes Nachbeben, Harfe steigt hinauf
    akk = [50, 57, 62, 66]
    s.clip('note/bd', e - .1, .36, -5, hall=.5)
    for x, v in ((0, 1.0), (2, .62)):
        for h in akk: s.note('trombone', e + x, h, v * .8); s.note('guitar', e + x, h, v * .7)
        for h in (66, 69, 74, 78): s.note('trumpet', e + x, h, v * .85); s.note('harp', e + x, h, v * .75)
        for h in (66, 69, 74): s.note('horn', e + x, h, v * .6)
        s.note('flute', e + x, 90, v * .4); s.note('flute', e + x, 86, v * .4)
        s.note('bass', e + x, 38, v * .85); s.note('didgeridoo', e + x, 38, v * .6); s.note('bassattack', e + x, 45, v * .45)
    tremolo(s, e + .25, 3.75, [66, 69, 74], .56, .22); tremolo(s, e + .25, 3.75, [50, 57, 62], .56, .24, 'guitar')
    for k, v in enumerate((.5, .44, .3)): s.note('trumpet', e + .75 + k * .5, [74, 69, 66][k], v); s.note('bass', e + 1 + k, 38, v)
    pauke(s, e, 1.0); pauke(s, e + 2, .6)
    s.roll('snare', e, 3, v0=.42, v1=.08, step=.125)
    for k, n in enumerate('D4 A4 D5 F#5'.split()): s.note('harp', e + 4 + k * .25, hoehe(n), .5 - .03 * k)
    for h in (38, 50, 57): s.note('guitar' if h > 40 else 'bass', e + 4, h, .55)
    s.note('bell', e + 5, 'A6', .34); s.note('chime', e + 5.5, 'D7', .24)
    pauke(s, e + 4, .3)
    s.tempo_at(e - 4, 92); s.tempo_at(e - 2, 80); s.tempo_at(e, 86); s.tempo_at(e + 4, 66)


def build(s):
    s.gain('snare', 1.6); s.gain('trumpet', 1.2); s.gain('trombone', 1.2); s.gain('bass', .85)
    intro(s); thema_a(s, 4); thema_a2(s, 12); thema_b(s, 20); ritt(s, 28); stille(s, 32); finale(s, 40); kroenung(s, 48)
