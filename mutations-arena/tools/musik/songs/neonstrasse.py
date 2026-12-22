"""Neonstraße: fis-Moll/A-Dur, letzter Refrain einen Ganzton höher. Raster: 16tel, 16 je Takt, gerade."""
META = dict(titel='Neonstraße', stimmung='Nachtfahrt unter bunten Lichtern', genre='Chill', icon='SEA_LANTERN',
            song=dict(bpm=102, swing=.5, seed=84, reverb=1.0, human=.004))

NOTEN = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}
FRUEH = {'vibes': .04, 'flute': .03}                              # weiche Ansätze etwas vorziehen (in Schlägen)

# Arpeggio-Töne (tief -> hoch) | Bass | Gitarrengriff | Bass-Quinte | erlaubte Leittöne
AKKORDE = {
    'F#m9': ('F#3 A3 C#4 E4 G#4 C#5', 'F#1', 'F#2 C#3 A3 E4', 'C#2', 'F# G# A B C# E'),
    'F#m7': ('F#3 A3 C#4 E4 A4 C#5', 'F#1', 'F#2 C#3 A3 E4', 'C#2', 'F# G# A B C# E'),
    'Dmaj9': ('F#3 A3 C#4 E4 A4 C#5', 'D2', 'D3 A3 C#4 F#4', 'A1', 'D E F# A B C#'),
    'A': ('A3 B3 C#4 E4 A4 C#5', 'A1', 'A2 E3 B3 C#4', 'E2', 'A B C# E F#'),
    'A/C#': ('A3 B3 C#4 E4 A4 C#5', 'C#2', 'C#3 E3 A3 E4', 'E2', 'A B C# E F#'),
    'E/G#': ('G#3 B3 E4 F#4 B4 E5', 'G#1', 'G#2 E3 B3 E4', 'B1', 'E F# G# B C# D'),
    'E': ('G#3 B3 E4 F#4 G#4 B4', 'E2', 'E3 B3 E4', 'B1', 'E F# G# B C#'),
    'Bm7': ('F#3 A3 B3 D4 F#4 B4', 'B1', 'B2 F#3 A3 D4', 'F#2', 'B C# D E F# A'),
    'E7sus': ('A3 B3 D4 E4 A4 B4', 'E2', 'E3 A3 D4', 'B1', 'E F# A B D'),
    'C#m7': ('G#3 B3 C#4 E4 G#4 B4', 'C#2', 'C#3 G#3 B3 E4', 'G#1', 'C# D# E F# G# B'),
    'B7sus': ('F#3 A3 B3 E4 F#4 B4', 'B1', 'B2 F#3 A3 E4', 'F#2', 'B C# E F# A'),
    'B7': ('F#3 A3 B3 D#4 F#4 B4', 'B1', 'B2 F#3 A3 D#4', 'F#2', 'B C# D# F# A'),
}
# Arpeggio-Verläufe: Ziffer = Akkordton, Punkt = Pause
ARP = {'still': ['0.2.3.5.....3...', '0.3.4.5...4.3...', '0.1.3.5.....4.3.', '0.2.4.5.3.......'],
       'fahrt': ['0.2.3.4.5.4.3.2.', '0.3.2.4.3.5.4.3.', '1.2.4.3.5.3.4.2.', '0.2.3.5.4.3.2.1.'],
       'tanz': ['0.23.4.35.4.3.2.', '1.3.24.35..43.2.', '0.32.4.3.45.3.4.', '2.34.5.4.3.42.13'],
       'voll': ['0234543214352431', '0324354253423142', '0243523454321324', '1342435324543210'],
       'weit': ['0...2...4...3...', '0..3..5...4.....', '..2...3...5...3.', '0...3...4.5.....']}


def tonhoehe(n, tr=0): return NOTEN[n[0]] + n.count('#') + 12 * (int(n[-1]) + 1) + tr


def zeit(takt, slot): return takt * 4 + slot / 4


def spiel(s, inst, takt, slot, ton, vel, dur=None, **k):
    s.note(inst, max(0, zeit(takt, slot) - FRUEH.get(inst, 0)), ton, vel, dur, **k)


def lesen(text, tr=0):
    """'A4:2 -:1 C5:1!' -> [(slot, ton, dauer, akzent)]; Dauern in 16teln, muss ganze Takte ergeben."""
    slot, aus = 0, []
    for tok in text.split():
        akz = 1.12 if tok[-1] == '!' else .65 if tok[-1] == '?' else 1
        n, d = tok.rstrip('!?').split(':')
        if n != '-': aus.append((slot, tonhoehe(n, tr), int(d), akz))
        slot += int(d)
    assert slot % 16 == 0, (slot, text)
    return aus


def leit(s, takt, akk, text, vel, tr=0, pling=1, floete=.7, okt=0, echo=.34):
    """Hauptmelodie: Pling mit punktiertem Echo, Flöte als Atem darüber (okt=12: Oktave höher)."""
    for slot, m, d, a in lesen(text, tr):
        s.leit.append((takt, slot, m, d, akk, tr))
        v = vel * a * (1.05 if slot % 8 == 0 else .96)
        if pling:
            spiel(s, 'pling', takt, slot, m, v * pling, echo=echo if d >= 4 else 0)
            spiel(s, 'harp', takt, slot, m, v * pling * .6)
        if floete and m + okt >= 66:
            spiel(s, 'flute', takt, slot, m + okt, v * floete, echo=0 if pling or d < 4 else .4)
            if d >= 6: spiel(s, 'flute', takt, slot + 3, m + okt, v * floete * .55)   # Ton weich weitertragen


def gegen(s, takt, text, vel=.5, tr=0, inst='vibes'):
    """Gegenstimme; lange Töne pulsieren leise weiter."""
    for slot, m, d, a in lesen(text, tr):
        spiel(s, inst, takt, slot, m, vel * a)
        for i in range(2, d, 2) if d >= 4 else (): spiel(s, inst, takt, slot + i, m, vel * a * max(.25, .7 - .07 * i))


def arp(s, takt, akk, art, form, vel, tr=0, echo=0, instr=('pling', 'harp'), von=0, bis=16):
    """Breites Arpeggio: zwei Instrumente links/rechts im Wechsel, Betonung wandert mit der Form."""
    toene = [tonhoehe(n, tr) for n in AKKORDE[akk][0].split()]
    k = 0
    for slot, c in enumerate(ARP[art][form % 4]):
        if c == '.' or not von <= slot < bis: continue
        inst = instr[k % len(instr)]; k += 1
        akz = 1.15 if slot in (0, 6, 12) else .85 if slot % 2 else 1
        spiel(s, inst, takt, slot, toene[int(c)], vel * akz * (1.15 if inst == 'harp' else 1), echo=echo, pan=(-.55, .55)[k % 2])


def puls(s, takt, akk, form, vel=.72, tr=0, ziel=None, voll=True, bis=16):
    """Achtelpuls im Bass mit Oktave, Quinte und Übergangston; Gitarre gedämpft eine Oktave höher (kleine Lautsprecher)."""
    r = tonhoehe(AKKORDE[akk][1], tr); q = tonhoehe(AKKORDE[akk][3], tr)
    if r > 40: r -= 12
    okt = r + 12
    reihe = [[r, r, r, r, r, r, okt, r], [r, r, okt, r, r, r, q, r], [r, r, r, okt, r, r, r, q], [r, r, r, r, okt, r, q, q]][form % 4]
    if ziel:
        z = tonhoehe(AKKORDE[ziel][1], tr); z -= 12 if z > 40 else 0
        reihe[7] = z + (2 if r > z else -2) if z != r and z + (2 if r > z else -2) >= 30 and (z + (2 if r > z else -2) - tr) % 12 in (1, 2, 4, 6, 8, 9, 11) else q
    for i, m in enumerate(reihe):
        if i * 2 >= bis: break
        v = vel * (1.08 if i == 0 else .95 if i % 2 == 0 else .78)
        spiel(s, 'bass', takt, i * 2, m, v, .42)
        if voll:
            spiel(s, 'bassattack', takt, i * 2, m, v * .5, .3); spiel(s, 'guitar', takt, i * 2, r + 12 if m == okt else m + 12, v * .5, .22)


def grosse_snare(s, takt, slot, vel=.8):
    """Breite Snare mit 'Gate': links/rechts leicht versetzt, dumpfer Körper, kurzer Nachschlag."""
    b = zeit(takt, slot)
    s.note('snare', b, None, vel); s.note('snare', b + .012, None, vel * .75, pan=-.7); s.note('snare', b + .024, None, vel * .75, pan=.7)
    s.note('kick', b, None, vel * .4)
    for i, v in ((1, .4), (2, .26), (3, .17)): s.note('snare', b + i * .125, None, vel * v, pan=(-.6, .6)[i % 2])


def takt_drums(s, takt, kick='', gross=(), snare='', hat='', vel=.75):
    for inst, m in (('kick', kick), ('snare', snare), ('hat', hat)):
        for slot, c in enumerate(m.replace(' ', '')):
            if c != '.': s.note(inst, zeit(takt, slot), None, vel * {'X': 1, 'x': .75, 'o': .4}[c])
    for slot in gross: grosse_snare(s, takt, slot, vel)


def flaeche(s, takt, akk, vel=.15, tr=0, slots=(2, 6, 10, 14)):
    """Ganz leises Bit-Glimmen auf den Offbeats."""
    for slot in slots:
        for n in AKKORDE[akk][0].split()[2:4]: spiel(s, 'bit', takt, slot, tonhoehe(n, tr), vel)


KICK = ['X.......X.x.....', 'X.....x.X.......', 'X.......X.x...x.', 'X..x....X.....x.']
HAT = ['x.o.X.o.x.o.X.oo', 'x.o.X.oox.o.X.o.', 'x.ooX.o.x.o.X.o.', 'x.o.X.o.x.ooX.xo']

STROPHE = ['F#m7', 'Dmaj9', 'A', 'E/G#', 'F#m7', 'Dmaj9', 'Bm7', 'E7sus']
REFRAIN = ['Dmaj9', 'E', 'C#m7', 'F#m7', 'Bm7', 'E', 'A', 'E/G#']
GEGEN_REFRAIN = ['F#3:4 A3:4 F#4:8', 'G#3:4 B3:4 E4:8', 'E4:4 C#4:4 G#3:8', 'A3:4 C#4:4 E4:4 F#4:4', 'D4:4 F#4:4 D4:8',
                 'E4:4 D4:4 B3:8', 'C#4:4 E4:4 C#4:4 B3:4', 'B3:4 E4:4 G#4:8']


def build(s):
    s.leit = []
    s.gain('kick', .5); s.gain('snare', 2.0); s.gain('hat', 1.1); s.gain('bass', .62); s.gain('bassattack', .6); s.gain('guitar', .8)
    s.gain('pling', 1.25); s.gain('flute', .95)

    # ---- Intro: Lichter ziehen vorbei, der Puls setzt ein
    s.section('Intro', 0)
    for t, akk in enumerate(('F#m9', 'Dmaj9', 'A', 'E7sus')):
        arp(s, t, akk, 'still' if t < 2 else 'fahrt', t, .5 + .04 * t, echo=.35 if t < 2 else .2, instr=('harp', 'pling'))
        if t: puls(s, t, akk, 0, .46 + .07 * t, ziel=('Dmaj9', 'A', 'E7sus', 'F#m7')[t], voll=t > 1)
    s.note('bass', 0, 'F#1', .6); s.note('bell', 0, 'C#6', .22); s.note('chime', 8, 'E6', .25)
    takt_drums(s, 2, 'X.......X.......', vel=.5); takt_drums(s, 3, 'X.......X.....x.', snare='............xoxx', hat='x.o.x.o.x.o.....', vel=.6)
    leit(s, 3, 'E7sus', '-:8 B4:4 A4:4', .5, pling=0)

    # ---- Strophe: ruhige Melodie mit viel Luft, Harfe antwortet
    s.section('Strophe', 16)
    lied = ['-:4 C#5:6! B4:2 A4:4', 'B4:2 A4:2 F#4:8 -:4', '-:4 C#5:6 B4:2 E5:4!', 'B4:10 -:2 G#4:2 A4:2',
            'C#5:6! B4:2 A4:2 B4:2 A4:2 F#4:2', 'A4:6 F#4:2 E5:6! C#5:2', 'D5:6 C#5:2 B4:4 A4:4', 'B4:8 -:8']
    for i, akk in enumerate(STROPHE):
        t = 4 + i; ziel = (STROPHE + ['F#m7'])[i + 1]
        leit(s, t, akk, lied[i], .78)
        arp(s, t, akk, 'fahrt', i + i // 4, .36, echo=.12, instr=('harp',))
        puls(s, t, akk, i, .68, ziel=ziel)
        takt_drums(s, t, KICK[i % 2], (4, 12), hat=HAT[i % 4] if i > 1 else '', vel=.6)
    gegen(s, 7, '-:10 E4:2 F#4:2 E4:2', .42); gegen(s, 11, '-:6 A4:2 B4:2 D5:2 E5:2 D5:2', .5, inst='harp')
    s.note('snare', zeit(11, 14), None, .4); s.note('snare', zeit(11, 15), None, .5); s.note('bell', 16, 'C#6', .22)

    # ---- Strophe 2: Gegenstimme im Vibraphon, dichteres Arpeggio
    s.section('Strophe 2', 48)
    lied = ['-:2 A4:2 C#5:6! B4:2 A4:2 B4:2', 'A4:4 F#4:6 -:2 A4:2 B4:2', 'C#5:4 B4:2 C#5:2 E5:6! C#5:2', 'B4:6 C#5:2 B4:4 G#4:4',
            '-:2 A4:2 C#5:4 E5:4! C#5:2 B4:2', 'A4:6 F#4:2 E5:4! D5:2 C#5:2', 'D5:6 C#5:2 D5:4 F#5:4!', 'E5:8 -:2 E4:2 F#4:2 G#4:2']
    neben = ['-:4 F#4:4 E4:8', '-:8 C#4:4 E4:4', '-:4 C#4:4 B3:4 A3:4', 'G#3:8 B3:4 E4:4', 'E4:8 C#4:4 A3:4', '-:8 A3:4 F#3:4', 'B3:6 D4:2 F#4:4 A4:4', 'B3:8 D4:4 B3:4']
    for i, akk in enumerate(STROPHE):
        t = 12 + i; ziel = (STROPHE + ['Dmaj9'])[i + 1]
        if i == 7: akk = 'E7sus'
        leit(s, t, 'E' if i == 7 else akk, lied[i], .8)
        gegen(s, t, neben[i], .55)
        arp(s, t, akk, 'tanz', i + i // 4, .36, echo=.1, bis=16 if i < 7 else 8)
        puls(s, t, akk, i + 1, .7, ziel=ziel)
        if i > 3: flaeche(s, t, akk, .13, slots=(2, 6, 10, 14) if i < 7 else (2, 6))
        takt_drums(s, t, KICK[i % 4], (4, 12) if i < 7 else (4,), snare='' if i % 4 != 3 else '..............oo' if i == 3 else '........o.xoxxXX', hat=HAT[(i + 1) % 4], vel=.66)

    # ---- Refrain: Arpeggio in 16teln, Melodie im 3-3-2-Schwung
    s.section('Refrain', 80)
    lied = ['A4:3 C#5:3 E5:6! C#5:4', 'B4:3 G#4:3 B4:8 -:2', 'G#4:3 B4:3 E5:6! B4:4', 'A4:3 B4:3 C#5:8 -:2',
            'D5:3 C#5:3 B4:6 F#4:4', 'G#4:3 F#4:3 B4:6 E5:4!', 'C#5:3 B4:3 A4:8 -:2', '-:4 E4:4 G#4:4 B4:4']
    for i, akk in enumerate(REFRAIN):
        t = 20 + i; ziel = (REFRAIN + ['Dmaj9'])[i + 1]
        leit(s, t, akk, lied[i], .84, floete=.85)
        gegen(s, t, GEGEN_REFRAIN[i], .52)
        arp(s, t, akk, 'voll', i + i // 4, .34)
        puls(s, t, akk, i, .7, ziel=ziel); flaeche(s, t, akk, .14)
        takt_drums(s, t, ('X...X...X.x.X...', 'X...X...X...X.x.')[i % 2], (4, 12), snare='..............oo' if i == 3 else '.........oxoxxXX' if i == 7 else '', hat='x.X.x.X.x.X.x.Xo', vel=.67)
    s.note('bell', 80, 'E6', .28); s.note('chime', 96, 'C#6', .26); s.note('bell', zeit(23, 14), 'A5', .2)

    # ---- Ruhe: halbes Tempo, Flöte über Gitarre, Harfe tropft
    s.section('Halbtempo', 112)
    folge = ['Dmaj9', 'Dmaj9', 'F#m9', 'F#m7', 'Bm7', 'Bm7', 'A/C#', 'Dmaj9']
    lied = ['E5:8 C#5:4 A4:4', '-:4 F#5:6! E5:2 C#5:4', 'G#5:8! F#5:4 C#5:4', '-:8 A5:2 G#5:2 E5:4', 'F#5:8 D5:4 C#5:4', '-:4 D5:4 E5:4 F#5:4',
            'E5:10! C#5:2 E5:4', 'F#5:6! E5:2 C#5:8']
    tropf = {0: '-:10 E4:2 A4:2 C#5:2', 1: '-:12 A4:2 F#4:2', 3: 'C#5:2 A4:2 G#4:2 E4:2 -:8', 5: 'B4:2 A4:2 -:12', 6: '-:12 A4:2 B4:2', 7: '-:10 A4:2 C#5:2 E5:2'}
    for i, akk in enumerate(folge):
        t = 28 + i; griff = AKKORDE[akk][2]
        leit(s, t, akk, lied[i], .86, pling=0, floete=.9)
        s.chord('guitar', t * 4, griff, .56 + .02 * i, strum=.06)
        if i % 2: s.chord('guitar', t * 4 + 2.5, ' '.join(griff.split()[1:]), .36, strum=.04)
        arp(s, t, akk, 'weit', i, .4, echo=.4, instr=('pling', 'harp'))
        if i in tropf: gegen(s, t, tropf[i], .55, inst='harp')
        r = tonhoehe(AKKORDE[akk][1])
        spiel(s, 'bass', t, 0, r, .74); spiel(s, 'bass', t, 6, r, .5)
        spiel(s, 'bass', t, 10, r + 7 if r + 7 <= 54 else r, .5)
        if i > 1: takt_drums(s, t, 'X.....x.........', (8,), hat='....o...x...o...' if i % 2 else 'x...o.......o.o.', vel=.48 + .02 * i)
        if i > 3: gegen(s, t, ('D4:8 F#4:8', 'A3:8 D4:8', 'A3:8 C#4:8', 'A3:6 C#4:4 F#4:6')[i - 4], .42)
    s.note('chime', 112, 'F#6', .28); s.note('chime', 128, 'D6', .24)

    # ---- Anlauf: Dominante der neuen Tonart
    s.section('Anlauf', 144)
    leit(s, 36, 'E', 'E4:4 G#4:4 B4:4 E5:4!', .74, floete=.6)
    leit(s, 37, 'B7sus', 'F#5:6! E5:2 -:8', .84); leit(s, 37, 'B7', '-:8 D#5:4! B4:4', .84)
    arp(s, 36, 'E', 'tanz', 0, .36); arp(s, 37, 'B7sus', 'voll', 1, .36, bis=8); arp(s, 37, 'B7', 'voll', 1, .42, von=8)
    puls(s, 36, 'E', 0, .66, ziel='B7'); puls(s, 37, 'B7', 0, .74, bis=16)
    gegen(s, 36, 'B3:8 G#3:8', .45); gegen(s, 37, 'A3:8 F#3:8', .5)
    takt_drums(s, 36, 'X...X...X...X...', hat='x.o.x.o.x.o.x.o.', vel=.62)
    takt_drums(s, 37, 'X...X...X.X.....', snare='o...o...o.o.xxXX', hat='x.x.x.x.........', vel=.7)

    # ---- Finale: E-Dur/H-Dur, Flöte eine Oktave höher, zwölf Takte mit Trugschluss
    s.section('Finale', 152)
    folge = REFRAIN + ['Bm7', 'E', 'F#m9', 'Dmaj9']
    lied = ['A4:3 C#5:3 E5:6! C#5:2 D5:2', 'B4:3 G#4:3 B4:6 -:2 A4:1 G#4:1', 'G#4:3 B4:3 E5:6! B4:2 C#5:2', 'C#5:4 A4:2 B4:2 C#5:6 -:2',
            'D5:3 C#5:3 B4:4 F#4:2 A4:2 B4:2', 'G#4:3 F#4:3 B4:4 E5:6!', 'C#5:3 B4:3 A4:6 -:4', 'E4:4 G#4:4 B4:4 C#5:2 D5:2',
            'D5:3 C#5:3 D5:4 E5:6!', 'E5:3 B4:3 G#4:4 B4:6', 'A4:3 B4:3 C#5:10!', 'E5:6! C#5:4 A4:6']
    neben = GEGEN_REFRAIN[:6] + ['C#4:4 E4:4 F#4:2 E4:2 C#4:4', 'B3:4 E4:4 G#4:4 E4:4', 'F#4:6 A4:2 F#4:8', 'G#4:4 E4:4 B3:8', 'A3:4 C#4:4 E4:4 G#4:4', 'F#4:8 C#4:4 A3:4']
    for i, akk in enumerate(folge):
        t = 38 + i; ziel = (folge + ['Dmaj9'])[i + 1]
        leit(s, t, akk, lied[i], .97 if i < 11 else .86, 2, floete=.76, okt=12)
        gegen(s, t, neben[i], .6, 2)
        arp(s, t, akk, 'voll', i + 1 + i // 4, .37 if i < 11 else .32, 2)
        puls(s, t, akk, i + i // 4, .82, 2, ziel); flaeche(s, t, akk, .15, 2)
        takt_drums(s, t, ('X...X...X.x.X...', 'X...X..xX...X.x.')[i % 2], (4, 12) if i < 11 else (4,), snare='..............oo' if i == 3 else '.........oxoxxXX' if i == 7 else '........x.o.o...' if i == 11 else '......o.........' if i % 2 else '',
                   hat='x.X.x.Xox.X.x.X.' if i % 2 else 'x.X.x.X.x.X.xoXo', vel=.78)
    for b, inst, n in ((152, 'bell', 'F#6'), (168, 'chime', 'E6'), (184, 'bell', 'E6'), (zeit(41, 14), 'bell', 'B5'), (zeit(44, 13), 'chime', 'F#6')): s.note(inst, b, n, .28)

    # ---- Ausklang: die Lichter bleiben zurück
    s.section('Ausklang', 200)
    folge = ['Dmaj9', 'C#m7', 'Bm7', 'A']
    lied = ['-:4 C#5:6 B4:2 A4:4', 'B4:8 G#4:4 -:4', '-:4 D5:4 C#5:2 B4:6', 'A4:6 E4:4 C#5:6']
    for i, akk in enumerate(folge):
        t = 50 + i
        leit(s, t, akk, lied[i], .72 - .05 * i, 2, floete=.6)
        arp(s, t, akk, 'fahrt' if i < 2 else 'still', i, .44 - .03 * i, 2, echo=.25, instr=('harp', 'pling'))
        if i < 2: puls(s, t, akk, 0, .6 - .08 * i, 2, voll=i < 1); takt_drums(s, t, 'X.......X.......', (12,) if i == 0 else (), hat='x...o...x...o...', vel=.46 - .08 * i)
        else:
            r = tonhoehe(AKKORDE[akk][1], 2); spiel(s, 'bass', t, 0, r, .6); spiel(s, 'bass', t, 8, r, .42)
            s.chord('guitar', t * 4, [tonhoehe(n, 2) for n in AKKORDE[akk][2].split()], .44, strum=.07)
    s.tempo_at(208, 96); s.tempo_at(212, 86); s.tempo_at(214, 74); s.tempo_at(216, 66)
    s.note('bass', 216, 'B1', .62); s.chord('guitar', 216, 'B2 F#3 C#4 D#4', .5, strum=.08)
    s.chord('harp', 216.3, 'F#4 B4 D#5 F#5', .46, strum=.12); s.chord('vibes', 216.3, 'B3 D#4', .34)
    s.chord('pling', 217.5, 'C#4 F#4', .3, echo=.4); s.note('flute', 217, 'D#5', .34); s.note('bell', 218, 'F#6', .22); s.note('harp', 218.5, 'B3', .26); s.note('chime', 219, 'B5', .2)
