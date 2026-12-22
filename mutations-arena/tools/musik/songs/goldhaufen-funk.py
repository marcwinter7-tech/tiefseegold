"""Goldhaufen-Funk: a-Moll (dorisch), letzter Refrain in h-Moll. Raster: 16tel, 16 je Takt."""
META = dict(titel='Goldhaufen-Funk', stimmung='Slap-Bass, Bläser und Kopfnicken', genre='Party', icon='GOLD_BLOCK',
            song=dict(bpm=108, swing=.5, seed=17, reverb=.55))

NOTEN = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}
SCHUB = .035                                                     # ungerade 16tel kommen etwas später: leichter Funk-Swing
FRUEH = {'trumpet': .045, 'horn': .04, 'trombone': .05, 'vibes': .03}   # weiche Ansätze etwas vorziehen (in Schlägen)

# Gitarre | Bläsersatz (Trompete, Horn, Posaune) | erlaubte Leittöne (Akkord + gute Tensions)
AKKORDE = {
    'Am7': ('G3 C4 E4', 'E4 G4', 'C4', 'A3', 'A B C D E F# G'),
    'D9': ('F#3 C4 E4', 'E4 A4', 'C4', 'F#3', 'D E F# A B C'),
    'Fmaj7': ('A3 C4 E4', 'E4 A4', 'C4', 'A3', 'F G A B C D E'),
    'G6': ('G3 B3 E4', 'D4 G4', 'B3', 'E3', 'G A B D E'),
    'Em7': ('G3 B3 D4', 'D4 G4', 'B3', 'E3', 'E F# G A B D'),
    'Dm7': ('F3 A3 C4', 'F4 A4', 'C4', 'D3', 'D E F G A C'),
    'G13': ('F3 B3 D4', 'D4 B4', 'B3', 'F3', 'G A B D E F'),
    'C69': ('E3 G3 D4', 'E4 G4', 'D4', 'G3', 'C D E G A B'),
    'E7': ('G#3 D4', 'E4 G4', 'D4', 'G#3', 'E G G# B D'),
    'F#7s': ('E3 B3 F#4', 'F#4 B4', 'E4', 'B3', 'F# B C# E'),
    'F#7': ('E3 A#3 F#4', 'F#4 A#4', 'E4', 'A#3', 'F# A# C# E A'),
}

SATZ = {'G13': 'G4 B4 D4 F4'}                                   # Töne für die Bläserstimmen, wenn anders als oben


def tonhoehe(n, tr=0): return NOTEN[n[0]] + n.count('#') + 12 * (int(n[-1]) + 1) + tr


def zeit(takt, slot): return takt * 4 + slot / 4 + (SCHUB if slot % 2 else 0)


def spiel(s, inst, takt, slot, ton, vel, dur=None, **k):
    s.note(inst, max(0, zeit(takt, slot) - FRUEH.get(inst, 0)), ton, vel, dur, **k)


def lesen(text, tr=0):
    """'A4:2 -:1 C5:1!' -> [(slot, ton, dauer, akzent)]; Dauern in 16teln, muss ganze Takte ergeben."""
    slot, aus = 0, []
    for tok in text.split():
        akz = 1.18 if tok[-1] == '!' else .6 if tok[-1] == '?' else 1
        n, d = tok.rstrip('!?').split(':')
        if n != '-': aus.append((slot, tonhoehe(n, tr), int(d), akz))
        slot += int(d)
    assert slot % 16 == 0, (slot, text)
    return aus


def stimme(s, inst, takt, text, vel, tr=0, kurz=None, **k):
    for slot, m, d, a in lesen(text, tr): spiel(s, inst, takt, slot, m, vel * a, d / 4 * kurz if kurz else None, **k)


def bass(s, takt, text, vel=.8, tr=0):
    """Slap-Bass, darunter der runde Bass für Wärme auf den längeren Tönen."""
    for slot, m, d, a in lesen(text, tr):
        akz = a * (1.1 if slot in (0, 3) else .92 if slot % 2 else 1)
        spiel(s, 'bassattack', takt, slot, m, vel * akz, d / 4 * .85)
        if d > 1: spiel(s, 'bass', takt, slot, m, vel * akz * .6, d / 4 * .9)


def leit(s, takt, akk, text, vel, tr=0, satz=0, glanz='vibes'):
    """Trompetenmelodie; satz 1/2 = Horn/Posaune darunter in Akkordtönen, 3 = zusätzlich Posaune oktaviert."""
    pcs = {(tonhoehe(n) + tr) % 12 for n in SATZ.get(akk, ' '.join(AKKORDE[akk][:4])).split()}
    for slot, m, d, a in lesen(text, tr):
        s.leit.append((takt, slot, m, d, akk, tr))
        v = vel * a * (1.06 if slot % 4 == 0 else .97)
        spiel(s, 'trumpet', takt, slot, m, v)
        spiel(s, glanz, takt, slot, m, v * .55)
        for i in range(2, d, 2) if d >= 4 else (): spiel(s, 'vibes', takt, slot + i, m, v * (.5 - .05 * i))   # langer Ton klingt weich nach
        unter = [x for x in range(m - 3, m - 15, -1) if x % 12 in pcs]
        if satz >= 1 and unter and unter[0] >= 54: spiel(s, 'horn', takt, slot, unter[0], v * .8)
        if satz >= 2:
            tief = [x for x in unter[1:] if x <= 66]
            if tief: spiel(s, 'trombone', takt, slot, tief[0], v * .72)
        if satz >= 3 and m - 12 <= 66 and m % 12 in pcs: spiel(s, 'trombone', takt, slot, m - 12, v * .6, pan=-.3)


def chops(s, takt, akk, muster, vel=.5, tr=0):
    """Gitarren-16tel: X betont, x kurz, o abgedämpfter Geisterschlag."""
    toene = [tonhoehe(n, tr) for n in AKKORDE[akk][0].split()]
    for slot, c in enumerate(muster.replace(' ', '')):
        if c == '.': continue
        v, d = {'X': (1, .3), 'x': (.8, .16), 'o': (.42, .07)}[c]
        for i, m in enumerate(toene if slot % 4 < 2 else toene[::-1]):
            s.note('guitar', zeit(takt, slot) + i * .012, m, vel * v, d)


def bleche(s, takt, slots, akk, vel=.6, tr=0):
    """Kurze Bläserschläge im Satz."""
    _, tp, ho, po, _ = AKKORDE[akk]
    for i, slot in enumerate(slots):
        v = vel * (1 if i % 2 == 0 else .88)
        for inst, noten in (('trumpet', tp), ('horn', ho), ('trombone', po)):
            for n in noten.split(): spiel(s, inst, takt, slot, tonhoehe(n, tr), v)


def takt_drums(s, takt, kick='', snare='', hat='', vel=.75):
    for inst, m in (('kick', kick), ('snare', snare), ('hat', hat)):
        for slot, c in enumerate(m.replace(' ', '')):
            if c != '.': s.note(inst, zeit(takt, slot), None, vel * {'X': 1, 'x': .78, 'o': .36}[c])


def tupfer(s, takt, akk, slots, vel=.3, tr=0):
    """Vibraphon-Zweiklang aus den oberen Gitarrentönen, als Disco-Offbeat."""
    for slot in slots:
        for n in AKKORDE[akk][0].split()[-2:]: spiel(s, 'vibes', takt, slot, tonhoehe(n, tr), vel)


HAT_A, HAT_B = 'X.xoX.x.X.xoX.xo', 'X.x.X.xoX.xxX.x.'
KICK = ['X..x..X...x..x..', 'X.....X..xX.....', 'X..x..X...x....x', 'X.....X.x.x..x..']
SNARE = ['....X..o.o..X..o', '....X..o....X.o.', '....X....o.oX...', '....X..o.o..X.oo']
CHOP_A = ['..x.o.Xo..x.o.x.', '..xo..X...xo.xo.', '..x.o.Xo.ox...x.', '.ox...Xo..x.....']
CHOP_B = ['..X.o.xo..X.o.xo', 'o.X..ox.o.X..ox.', '..X.o.xo.oX.o.x.', 'o.X..ox...X.xoxo']

BASS_AM = ['A1:2! -:1 A2:1 -:2 G2:1 A2:1 -:2 C2:2 D2:1 -:1 D#2:1 E2:1',
           'A1:2! -:1 A2:1 -:1 E2:1 G2:1 A2:1 -:3 A1:1 C2:2 C#2:2',
           'A1:1! A1:1? -:1 A2:1 -:2 G2:1 A2:1 -:1 E2:1 G2:2 E2:1 D2:1 C#2:2',
           'A1:2! -:1 G2:1 A2:1 -:2 E2:1 -:2 G1:1 A1:1 -:1 C2:1 C#2:2']
BASS_D = ['D2:2! -:1 D3:1 -:2 C3:1 D3:1 -:2 F#2:2 A2:1 -:1 B1:1 G#1:1',
          'D2:2! -:1 D3:1 -:1 A2:1 C3:1 D3:1 -:3 D2:1 F#2:1 E2:1 B1:1 G#1:1',
          'D2:1! D2:1? -:1 D3:1 -:2 C3:1 A2:1 -:2 F#2:2 D2:2 C2:1 B1:1']


def refrainbass(s, takt, tief, ziel, form, vel=.8, tr=0):
    """Oktavbass mit Pausen; letzte 16tel führt chromatisch zum nächsten Grundton."""
    r, z = tonhoehe(tief, tr), tonhoehe(ziel, tr)
    if r > 42: r -= 12
    vor = z - 1 if z - 1 >= 30 else z + 1
    muster = [((0, 0, 2), (2, 12, 1), (4, 0, 1), (6, 12, 2), (8, 0, 2), (11, 12, 1), (12, 7, 1), (14, 12, 1)),
              ((0, 0, 2), (3, 12, 1), (6, 12, 1), (7, 0, 1), (8, 0, 2), (10, 12, 2), (13, 7, 1), (14, 12, 1)),
              ((0, 0, 2), (2, 12, 1), (5, 12, 1), (6, 7, 2), (8, 0, 1), (10, 12, 1), (11, 12, 1), (12, 0, 2))][form]
    for slot, iv, d in muster + ((15, vor - r, 1),):
        spiel(s, 'bassattack', takt, slot, r + iv, vel * (1.08 if slot in (0, 8) else .88), d / 4 * .8)
        if iv == 0: spiel(s, 'bass', takt, slot, r, vel * .62, d / 4 * .9)


REFRAIN = [('Fmaj7', 'F2', 'C5:3! A4:1 -:2 C5:2 D5:2 E5:4! -:2'),
           ('G6', 'G1', 'D5:3! B4:1 -:2 D5:2 B4:2 G4:4 -:2'),
           ('Em7', 'E2', 'B4:3! G4:1 -:2 B4:2 D5:2 E5:2! D5:2 B4:2'),
           ('Am7', 'A1', 'C5:2 B4:1 A4:5! -:8'),
           ('Dm7', 'D2', '-:2 A4:2 C5:3 A4:1 -:2 D5:2 E5:2 F5:2!'),
           ('G13', 'G1', 'E5:3! D5:1 -:2 D5:2 B4:2 D5:4 -:2'),
           ('C69', 'C2', 'E5:3! D5:1 -:2 C5:2 B4:2 G4:4 -:2'),
           ('E7', 'E2', '-:2 G#4:2 B4:2 D5:2 E5:2! -:6')]
# letzter Refrain (klingt einen Ganzton höher): dieselbe Melodie, verziert und ohne die zu hohe Spitze
FINALE = ['C5:3! A4:1 -:1 B4:1 C5:2 D5:2 E5:4! D5:1 C5:1', 'D5:3! B4:1 -:2 D5:2 B4:1 A4:1 G4:4 -:2',
          'B4:3! G4:1 -:1 A4:1 B4:2 D5:2 E5:2! D5:1 E5:1 D5:1 B4:1', 'C5:2 B4:1 A4:5! -:2 E4:1 G4:1 A4:1 C5:1 D5:2',
          '-:2 A4:2 C5:3 A4:1 -:2 D5:2 E5:4!', 'E5:3! D5:1 -:2 D5:2 B4:1 D5:1 E5:4! -:2',
          'E5:3! D5:1 -:2 C5:2 D5:1 B4:1 G4:4 A4:2', '-:2 G#4:2 B4:2 D5:2 E5:4! -:4']
OBEN = ['-:10 F#5:2 A5:2 B5:2', 'C#6:6 -:2 B5:2 A5:2 E5:4', '-:4 A5:4 C#6:4 B5:2 A5:2', 'F#5:4 -:4 D5:1 E5:1 F#5:1 A5:1 B5:4',
        '-:4 G5:4 F#5:4 D5:4', 'C#6:6 B5:2 -:2 A5:2 F#5:4', 'A5:4 F#5:2 E5:2 -:4 F#5:2 A5:2', 'A#5:4 -:12']

RIFF = 'A4:1! -:1 C5:1 D5:1 -:1 D#5:1! D5:1 C5:1 -:1 A4:2 G4:1 -:1 A4:2! -:1'
RIFF_ENDE = 'A4:1! -:1 C5:1 D5:1 -:1 D#5:1 E5:3! -:1 D5:1 C5:1 A4:1 G4:1 A4:2!'


def riff(s, takt, text, vel, tr=0):
    """Ganze Band einstimmig in Oktaven."""
    for slot, m, d, a in lesen(text, tr):
        spiel(s, 'trumpet', takt, slot, m, vel * a); spiel(s, 'trombone', takt, slot, m - 12, vel * a * .9)
        spiel(s, 'pling', takt, slot, m, vel * a * .5, d / 4)
        spiel(s, 'bassattack', takt, slot, m - 24, vel * a, d / 4 * .85); spiel(s, 'guitar', takt, slot, m - 12, vel * a * .55, d / 4 * .8)


def refrain(s, t0, tr, melodie, satz, vel, vier, oben=None):
    for i, (akk, grund, _) in enumerate(REFRAIN):
        t = t0 + i; ziel = REFRAIN[(i + 1) % 8][1]
        if tr and akk == 'E7': grund = 'E2'
        leit(s, t, akk, melodie[i], vel, tr, satz, 'pling')
        refrainbass(s, t, grund, ziel, i % 3, .86 if tr else .78, tr)
        chops(s, t, akk, CHOP_B[(i + (1 if tr else 0)) % 4], .5, tr)
        tupfer(s, t, akk, (2, 6, 10, 14) if i % 2 else (2, 6, 10), .3, tr)
        fuell = i in (3, 7)
        takt_drums(s, t, 'X...X...X...X...' if vier else KICK[i % 4], '....X.....' + ('ooXoxX' if fuell else 'o.X..o' if i % 2 else '..X...'),
                   'x.X.x.X.x.X.x.X.' if i % 2 else 'x.Xox.X.x.Xox.X.', .84 if tr else .76)
        for slot in ((0, 3, 6, 10, 12) if i % 2 else (0, 4, 7, 10)): s.note('cowbell', zeit(t, slot), tonhoehe('E5', tr), .2 if slot else .3)
        if oben: stimme(s, 'flute', t, oben[i], .5)


def build(s):
    s.leit = []
    s.gain('kick', .54); s.gain('snare', 2.6); s.gain('hat', 1.25); s.gain('bassattack', .72); s.gain('bass', .7)
    s.gain('trumpet', 1.35); s.gain('guitar', .75); s.gain('cowbell', .7); s.gain('pling', 1.3); s.pan('trumpet', -.1)

    # ---- Intro: Gitarre allein, dann Schlagzeug, dann Bass
    s.section('Intro', 0)
    for t in range(4):
        chops(s, t, ('Am7', 'D9')[t % 2], CHOP_A[t], .62 if t else .5)
        if t: takt_drums(s, t, KICK[t] if t > 1 else 'X.......X.......', SNARE[t] if t > 1 else '....X.......X...', HAT_A, .62 + .04 * t)
    s.note('hat', zeit(0, 8), None, .5); s.note('hat', zeit(0, 12), None, .55)
    s.roll('snare', 3.5, .5, v0=.25, v1=.6)
    bass(s, 2, BASS_AM[3], .74); bass(s, 3, BASS_D[1], .78)
    bleche(s, 3, (10, 13, 14), 'D9', .55)

    # ---- Thema A: Trompete fragt, Pling antwortet
    s.section('Thema A', 16)
    folge = ['Am7', 'D9', 'Am7', 'D9', 'Am7', 'D9', 'Fmaj7', 'E7']
    bass_f = 'F2:2! -:1 F3:1 -:2 E3:1 C3:1 -:2 A2:2 F2:1 -:1 D#2:2'
    bass_e = 'E2:2! -:1 E3:1 -:1 D3:1 B2:1 G#2:1 -:2 E2:2 F#2:1 -:1 G#2:1 B2:1'
    lied = ['-:2 E4:1 G4:1 A4:2! -:1 C5:2 A4:1 -:2 G4:1 A4:2 -:1', 'F#4:3 E4:1 D4:3 -:9',
            '-:2 E4:1 G4:1 A4:2! -:1 C5:2 D5:1 -:2 E5:2! D5:1 C5:1', 'A4:3 C5:1 A4:3 -:9',
            '-:2 G4:1 A4:1 C5:2! -:1 D5:2 C5:1 -:2 A4:1 C5:2 -:1', 'D5:3! C5:1 A4:2 F#4:2 -:8',
            '-:2 A4:1 C5:1 E5:3! C5:1 -:1 A4:1 C5:2 A4:2 G4:2', 'G#4:3 B4:1 D5:3! B4:1 -:8']
    antwort = {1: '-:8 A4:1 -:1 C5:1 D5:1! -:1 C5:1 A4:1 F#4:1', 3: '-:8 E5:1! D5:1 -:1 C5:1 D5:1 C5:1 A4:2',
               5: '-:9 D4:1 F#4:1 A4:1 C5:2 E5:2!', 7: '-:8 B4:1 -:1 G4:1 G#4:1 B4:1 D5:1 E5:2!'}
    for i, akk in enumerate(folge):
        t = 4 + i
        leit(s, t, akk, lied[i], .64)
        bass(s, t, {'Am7': BASS_AM[i // 2 % 4], 'D9': BASS_D[i // 2 % 3], 'Fmaj7': bass_f, 'E7': bass_e}[akk], .7)
        chops(s, t, akk, CHOP_A[(i + i // 4) % 4], .5)
        takt_drums(s, t, KICK[i % 4], SNARE[i % 4] if i < 7 else '....X..o.oxoX.xX', HAT_A if i % 2 else HAT_B, .64)
        if i in antwort:
            stimme(s, 'pling', t, antwort[i], .72, kurz=.8); stimme(s, 'harp', t, antwort[i], .35)

    # ---- Thema A': verziert, Horn darunter, Bläserschläge in die Lücken
    s.section("Thema A'", 48)
    lied = ['-:2 E4:1 G4:1 A4:2! C5:1 D5:1 C5:2 A4:1 G4:1 A4:2 -:2', 'F#4:3 A4:1 C5:2! A4:2 -:8',
            '-:2 E5:3! D5:1 C5:1 D5:2 C5:1 A4:2 G4:1 A4:2 -:1', 'D5:1! -:1 C5:1 A4:3 F#4:2 -:8',
            '-:2 G4:1 A4:1 C5:1 D5:1 E5:3! D5:1 C5:1 -:1 D5:2 C5:2', 'A4:2 C5:1 D5:3! -:2 E5:1 D5:1 C5:1 A4:1 F#4:2 A4:2',
            'C5:3! A4:1 -:2 C5:1 E5:3! D5:1 C5:1 A4:2 G4:2', 'G#4:2 B4:2 D5:2 E5:2! -:8']
    antwort = {1: '-:8 D5:1! C5:1 A4:1 C5:1 -:1 D5:1 E5:2', 3: '-:8 F#4:1 A4:1 -:1 C5:1 A4:1 C5:1 D5:1 E5:1!'}
    schlag = {0: (14,), 1: (10, 13), 2: (0,), 3: (9, 12), 4: (0,), 6: (4,), 7: (10, 12, 14)}
    for i, akk in enumerate(folge):
        t = 12 + i
        leit(s, t, akk, lied[i], .69, satz=1 if i < 4 else 2)
        bass(s, t, {'Am7': BASS_AM[(i // 2 + 2) % 4], 'D9': BASS_D[(i // 2 + 1) % 3], 'Fmaj7': bass_f, 'E7': bass_e}[akk], .76)
        chops(s, t, akk, CHOP_B[i % 4], .5)
        takt_drums(s, t, KICK[(i + 2) % 4], SNARE[(i + 1) % 4] if i < 7 else '....X..oo.X.X.Xo', HAT_B if i % 2 else HAT_A, .7)
        if i in schlag: bleche(s, t, schlag[i], akk, .5)
        if i in antwort: stimme(s, 'pling', t, antwort[i], .72, kurz=.8); stimme(s, 'harp', t, antwort[i], .35)
        if i >= 4: s.note('cowbell', zeit(t, 4), 'E5', .28); s.note('cowbell', zeit(t, 10), 'E5', .22)

    # ---- Refrain: Disco-Schlag, Quintfall-Harmonien
    s.section('Refrain', 80)
    refrain(s, 20, 0, [m for _, _, m in REFRAIN], 2, .8, True)
    echo = '-:8 C5:1 -:1 D5:1 E5:1! -:1 D5:1 C5:1 A4:1'
    stimme(s, 'pling', 23, echo, .75, kurz=.8); stimme(s, 'horn', 23, echo, .5)
    bleche(s, 27, (10, 12, 14), 'E7', .62)

    # ---- Riff: alle einstimmig, Pling antwortet
    s.section('Riff', 112)
    riff(s, 28, RIFF, .74); takt_drums(s, 28, 'X..x..X..X...X..', '....X.......X...', 'x.x.x.x.x.x.x.x.', .75)
    stimme(s, 'pling', 29, '-:2 E5:1! D5:1 C5:1 -:1 A4:1 C5:1 -:1 D5:2! C5:1 A4:1 G4:1 E4:2', .78, kurz=.85)
    stimme(s, 'vibes', 29, '-:2 C5:1 A4:1 G4:1 -:1 E4:1 A4:1 -:1 A4:2 G4:1 E4:1 D4:1 C4:2', .5)
    bass(s, 29, BASS_AM[1]); chops(s, 29, 'Am7', CHOP_A[1], .5); takt_drums(s, 29, KICK[1], SNARE[1], HAT_A, .74)
    riff(s, 30, RIFF, .78); takt_drums(s, 30, 'X..x..X..X...X..', '....X..o....X.oo', 'x.x.x.xox.x.x.xo', .77)
    riff(s, 31, RIFF_ENDE, .82); takt_drums(s, 31, 'X..x..X.........', '....X...........', 'x.x.x.x.........', .78)

    # ---- Bass-Solo: Band macht Platz, baut langsam wieder auf
    s.section('Bass-Solo', 128)
    solo = ['A1:2! -:1 A2:1 C3:1 A2:1 G2:1 A2:1 -:2 E2:1 G2:1 A2:2! -:2', '-:2 D3:1 C3:1 A2:2 F#2:1 A2:1 -:1 C3:1 D3:3! C3:1 A2:2',
            'C3:1! -:1 A2:1 G2:1 E2:2 D#2:1 D2:1 C2:2 A1:2 -:1 G1:1 A1:2!', 'D2:1 F#2:1 A2:1 C3:1 E3:3! D3:1 -:1 C3:1 A2:1 F#2:1 D2:2 -:2',
            'A2:1! A2:1 -:1 E3:2! D3:1 C3:1 A2:1 -:1 A2:1 -:1 E3:2! D#3:1 D3:1 C3:1', 'D3:2! C3:1 A2:1 -:1 F#2:1 A2:1 C3:1 F#3:3! E3:1 D3:1 C3:1 A2:2',
            'F2:2! -:1 F2:1 A2:1 C3:1 E3:2 -:1 F3:1! E3:1 C3:1 A2:2 F2:2', 'E2:2! -:1 E3:1 D3:1 B2:1 G#2:1 E2:1 -:2 E2:2! E2:1 G#2:1 B2:2!']
    for i, text in enumerate(solo):
        t = 32 + i; akk = folge[i]
        for slot, m, d, a in lesen(text):
            spiel(s, 'bassattack', t, slot, m, .95 * a, d / 4 * .95); spiel(s, 'guitar', t, slot, m + 12, .5 * a, d / 4)
            if d > 1: spiel(s, 'bass', t, slot, m, .5 * a, d / 4)
        takt_drums(s, t, ('X.......X.......', 'X.........x.....')[i % 2] if i < 4 else KICK[i % 4],
                   '............X...' if i < 2 else '....X.......X..o' if i < 7 else '....X.....x.X.xX', 'x.x.x.x.x.x.x.x.' if i < 4 else HAT_A, .55 + .025 * i)
        if i % 2: tupfer(s, t, akk, (0, 3) if i < 4 else (0, 3, 14), .42)
        elif i: tupfer(s, t, akk, (6,), .36)
        if i in (4, 5, 6): chops(s, t, akk, '....o.x.....o.x.', .42)
    stimme(s, 'pling', 35, '-:12 E5:1 D5:1 C5:1 A4:1', .5); bleche(s, 37, (4,), 'D9', .42); bleche(s, 39, (10, 12, 14), 'E7', .58)

    # ---- Steigerung nach h-Moll
    s.section('Steigerung', 160)
    bass(s, 40, 'E2:2 E2:1? E3:1 E2:2 E2:1? E3:1 E2:2 E2:1? E3:1 E2:1 D3:1 E2:1 F2:1', .76)
    bass(s, 41, 'F#2:2 F#2:1? F#3:1 F#2:2 F#2:1? F#3:1 F#2:1 F#3:1 E3:1 C#3:1 A#2:1 F#2:1 A1:1 G#1:1', .82)
    chops(s, 40, 'Em7', CHOP_B[0], .5); chops(s, 41, 'F#7s', 'x.xox.xo........', .5)
    for t, slots, akk, v in ((40, (0, 3, 6), 'Em7', .42), (40, (8, 11, 14), 'Em7', .5), (41, (0, 3, 6), 'F#7s', .56), (41, (8, 10, 12, 14), 'F#7', .66)): bleche(s, t, slots, akk, v)
    takt_drums(s, 40, 'X...X...X...X...', '....X..o....X.oo', 'x.X.x.X.x.X.x.X.', .72)
    takt_drums(s, 41, 'X...X...X.X.X.X.', 'x.xox.xoxxxxXXXX', 'x.X.x.X.........', .76)

    # ---- Finale: Refrain einen Ganzton höher, voller Bläsersatz, Flöte darüber
    s.section('Finale', 168)
    refrain(s, 42, 2, FINALE, 3, .92, True, OBEN)
    bleche(s, 49, (12, 14), 'E7', .66, 2)

    # ---- Ausklang: Riff in h-Moll, gestapelt, Schlusspointe
    s.section('Ausklang', 200)
    for k, t in enumerate((50, 52)):
        riff(s, t, RIFF, .82, 2); takt_drums(s, t, 'X..x..X..X...X..', '....X..o....X.oo', 'x.x.x.xox.x.x.xo', .8)
        for slot, m, d, a in lesen(RIFF, 2):
            if k and a > 1 and m <= 74: spiel(s, 'horn', t, slot, m - 5, .6)
    leit(s, 51, 'Am7', '-:2 E5:3! D5:1 C5:1 -:1 A4:1 C5:1 D5:2 C5:1 A4:1 G4:2', .78, 2, 2, 'pling')
    bass(s, 51, BASS_AM[0], .82, 2); chops(s, 51, 'Am7', CHOP_B[1], .5, 2); takt_drums(s, 51, KICK[0], SNARE[3], HAT_A, .78)
    leit(s, 53, 'Fmaj7', 'E5:3! C5:1 -:2 A4:2 -:8', .78, 2, 2, 'pling'); leit(s, 53, 'G13', '-:8 D5:3! B4:1 -:2 D5:2', .8, 2, 2, 'pling')
    bass(s, 53, 'F2:2! -:1 C3:1 E3:1 C3:1 A2:1 F2:1 G1:2! -:1 G2:1 A2:1 B2:1 D3:1 G2:1', .82, 2)
    chops(s, 53, 'Fmaj7', 'X.xo.ox.........', .5, 2); chops(s, 53, 'G13', '........X.xo.ox.', .5, 2)
    takt_drums(s, 53, 'X...X...X...X...', '....X..o..x.X.xX', 'x.X.x.X.x.X.x.X.', .78)
    s.tempo_at(217, 100); s.tempo_at(218, 88); s.tempo_at(219, 76)
    riff(s, 54, 'A4:1! -:1 C5:1 D5:1 -:1 D#5:1 E5:2! -:8', .84, 2); takt_drums(s, 54, 'X..x..X.........', '....X...........', 'x.x.x.x.........', .78)
    stimme(s, 'pling', 54, '-:8 E5:1 D5:1 C5:1 A4:1 G4:1 E4:1 G4:2', .62, 2); stimme(s, 'harp', 54, '-:8 E5:1 D5:1 C5:1 A4:1 G4:1 E4:1 G4:2', .45, 2)
    # letzter Akkord Hm9, weich nachklingend
    bleche(s, 55, (0,), 'Am7', .72, 2); s.note('kick', 220, None, .8); s.note('snare', 220, None, .6)
    s.note('bassattack', 220, 'B1', .9); s.note('bass', 220, 'B1', .7); s.note('guitar', 220, 'B2', .7)
    s.chord('harp', 220, 'F#3 A3 D4 F#4 C#5 F#5', .6, strum=.06); s.chord('vibes', 220.5, 'D4 A4 C#5', .4)
    s.chord('vibes', 221, 'D4 A4', .28); s.chord('harp', 221.5, 'F#4 C#5', .26); s.note('bell', 221.75, 'F#6', .22); s.note('bass', 222.5, 'B1', .45); s.note('harp', 222.5, 'B4', .3)
