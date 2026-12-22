"""Mitternachtsbar: langsame Jazz-Ballade in d-Moll. Harfe als Klavier, gedämpfte Trompete, Gitarre, Besen."""
META = dict(titel='Mitternachtsbar', stimmung='rauchige Jazz-Ballade kurz vor Schluss', genre='Jazz', icon='LANTERN',
            song=dict(bpm=80, swing=.6, seed=24, reverb=1.15, room=2.2))

VOICING = {
    'Dm9': ('A3 C4 F4 E5', 'C4 F4 A4', 'A3 E4 F4 C5'), 'Bb13': ('Ab3 D4 G4 C5', 'Ab3 C4 D4 G4', 'D4 G4 Ab4 C5'),
    'A7alt': ('G3 C#4 F4 Bb4', 'G3 C#4 F4', 'C#4 G4 Bb4 F5'), 'G13': ('B3 F4 A4 E5', 'B3 E4 A4', 'F4 A4 B4 E5'),
    'Gm9': ('Bb3 F4 A4 D5', 'Bb3 D4 F4 A4', 'A3 D4 F4 Bb4'), 'C13b9': ('Bb3 E4 A4 Db5', 'Bb3 E4 G4', 'Bb3 Db4 E4 A4'),
    'Fmaj9': ('A3 E4 G4 C5', 'A3 C4 E4 G4', 'C4 G4 A4 E5'), 'Em7b5': ('G3 Bb3 D4 E4', 'Bb3 D4 G4', 'G3 D4 Bb4'),
    'Cm9': ('Bb3 Eb4 G4 D5', 'Bb3 D4 G4'), 'F13': ('A3 Eb4 G4 D5', 'A3 Eb4 G4'), 'Bbmaj9': ('A3 D4 F4 C5', 'A3 C4 D4 F4'),
    'Bbm9': ('Ab3 Db4 F4 C5', 'Ab3 C4 F4'), 'Eb13': ('G3 Db4 F4 C5', 'G3 C4 F4'), 'Am9': ('G3 C4 E4 B4', 'G3 B3 E4'),
    'D7alt': ('F#3 C4 Eb4 Bb4', 'F#3 C4 F#4'),
}
A = 'Dm9 | Bb13 A7alt | Dm9 | G13 | Gm9 | C13b9 | Fmaj9 | '
B = 'Bbmaj9 | Bbm9 Eb13 | Am9 | D7alt | Gm9 | C13b9 | Em7b5 | A7alt'

# Gehaltene Bläsertöne: der Clip bricht im Spiel nach 0,2 s ab. Danach wird er in kurzen, weich überblendeten Stücken
# weitergespielt, versetzt um ganze Wellenzüge, damit der Ton steht statt zu flattern.
# Name: (Clip, Grundton, Lautstärke, Versatz in s, Länge in Versätzen, Panorama)
HALTEN = {'trumpet': ('trumpet', 66, .44 / 1.22, .03068, 3, -.1), 'horn': ('trumpet_exposed', 66, .36 / 1.7, .02533, 3, .3),
          'trombone': ('trumpet_weathered', 54, .44 / 1.48, .02379, 4, .15)}


def hold(s, inst, beat, dur, m, vel, anteil):
    """Leiser werdendes Ausklingen eines Bläsertons (anteil = Lautstärke gegenüber dem Anstoß)."""
    f, root, g, hop, n, pan = HALTEN[inst]; hop /= 2 ** ((m - root) / 12); bpm = [q for b, q in s.tempo if b <= beat][-1]
    step = hop * bpm / 60; pos = .1 / 2 ** ((m - root) / 12) * bpm / 60
    start = beat + (s.swing - .5 if abs(beat % 1 - .5) < .01 else 0)
    while pos < dur * .92 - step * n:
        amp = g * s.gains.get(inst, 1) * anteil * (1 - .7 * pos / dur)
        s.clip('note/' + f, start + pos, vel * amp ** (1 / 1.4), m - root, pan, step * n, hop * s.bpm / 60, .3)
        pos += step


def note(n):
    return {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]] + n.count('#') - n[1:].count('b') + 12 * int(n[-1]) + 12


def tokens(text, beat):
    """'C5:1 Eb5:t | -:4' -> (Schlag, Töne, Dauer, Akzent); t = Achteltriole. Jeder Takt muss 4 Schläge haben."""
    pos = 0
    for tok in text.replace('|', ' | ').split():
        if tok == '|':
            assert abs(pos / 4 - round(pos / 4)) < .01, 'Takt vor Schlag %.2f: %s' % (beat + pos, text)
            continue
        acc = 1.0
        while tok[-1] in '!?': acc *= 1.13 if tok[-1] == '!' else .72; tok = tok[:-1]
        n, d = tok.split(':'); d = 1 / 3 if d == 't' else float(d)
        if n != '-': yield beat + pos, n.strip('()').split(','), d, acc
        pos += d
    assert abs(pos / 4 - round(pos / 4)) < .01, 'Ende: ' + text


def sing(s, inst, beat, text, vel, tr=0, unisono=None, lead=False, hauch=.55):
    """Melodielinie, um `tr` Halbtöne versetzt. Bläsertöne ab einem Schlag werden ausgehalten, `unisono` = (Instrument, Anteil)."""
    for b, tone, d, acc in tokens(text, beat):
        off = abs(b % 1 - .5) < .01; v = vel * acc * (.93 if off else 1)
        for n in tone:
            m = note(n) + tr
            s.note(inst, b, m, v, swing=off)
            if unisono: s.note(unisono[0], b, m, v * unisono[1], swing=off)
            if d >= 1 and inst in HALTEN: hold(s, inst, b, d, m, v, hauch)
            s.stimmen.append((b, d, m, inst))
            if lead: s.leads.append((b, d, m))


def changes(s, beat, text, tr=0):
    for i, bar in enumerate(text.split('|')):
        c = bar.split()
        for j, x in enumerate(c): s.akkorde.append((beat + i * 4 + j * 4 / len(c), x, tr))


def piano(s, beat, rhythm, vel, lage=0, strum=.07, oben=12):
    """Harfe als Klavier: Schläge je Takt, '0r' = langsam gebrochen, '1.5?' = nur angetippt.
    Töne, die sich an der Melodie reiben würden oder über ihr lägen, bleiben weg."""
    for i, bar in enumerate(rhythm.split('|')):
        for j, x in enumerate(bar.split()):
            soft = x.endswith('?'); roll = x.endswith('r'); q = float(x.rstrip('?r')); b = beat + i * 4 + q
            _, c, tr = [a for a in sorted(s.akkorde) if a[0] <= b + (.5 if q % 4 == 3.5 else 0) + .01][-1]
            busy = [m for w, d, m in s.leads if w < b + .4 and w + d > b + .05]
            reib = [m for w, d, m, _ in s.stimmen if w < b + .4 and w + d > b + .05]
            v = VOICING[c]; tone = [note(n) + tr for n in v[(i + j + lage) % len(v)].split()]
            tone = [m for m in tone if m <= 78 and not any(abs(m - k) in (1, 13) for k in reib) and not any(m > k + oben for k in busy)]
            for k, m in enumerate(tone):
                top = 1.1 if m == tone[-1] else .92 if k else 1
                s.note('harp', b + k * (.16 if roll else strum), m, vel * top * (.68 if soft else 1), swing=q % 1 == .5 and k == 0)


def low(s, beat, text, vel=.62, tr=0, octave=.34):
    """Ruhiger Bass, Gitarre leise eine Oktave höher (kleine Lautsprecher)."""
    for b, tone, d, acc in tokens(text, beat):
        off = abs(b % 1 - .5) < .01; m = note(tone[0]) + tr
        s.note('bass', b, m, vel * acc, swing=off); s.note('guitar', b, m + 12, octave * acc, swing=off)


def besen(s, beat, bars, vel, start=0):
    """Besen: durchgehendes leises Wischen, Hi-Hat auf 2 und 4, selten ein Tupfer der Bassdrum."""
    wisch = ['o.oo x.oo', 'o.o. x.oo', 'o.oo x.o.', 'oooo x.oo']; tupf = ['x... ....', 'x..o ....', 'x... .o..', 'x... ...o']
    for i in range(bars):
        n = i + start; b = beat + i * 4
        s.drums(b, 1, vel * .62, .5, snare=wisch[n % 4]); s.drums(b, 1, vel * .5, .5, kick=tupf[(n * 3 + n // 4) % 4])
        s.drums(b, 1, vel * .9, .5, hat='..x. ..x.' if n % 4 != 3 else '..x. ..xo')


def build(s):
    s.akkorde, s.leads, s.stimmen = [], [], []
    for inst, g in dict(bass=.68, trumpet=1.2, horn=1.1, trombone=1.1, harp=1.05, guitar=1.0, snare=1.7, hat=1.9, kick=.6).items(): s.gain(inst, g)
    intro, a1, a2, b1, solo, fin = (4 * x for x in (0, 4, 12, 20, 28, 36))
    voll = ('vibes', .5)

    # ---- Intro: Harfe allein, der Gitarrist stimmt sich ein
    s.section('Intro', intro)
    changes(s, intro, 'Dm9 | G13 | Gm9 | Em7b5 A7alt')
    sing(s, 'harp', intro, '-:1.5 A4:.5? C5:.5 E5:1.5! | D5:.5 B4:.5 A4:1 -:2 | -:1.5 A4:.5? Bb4:.5 D5:1.5! | D5:.5? Bb4:.5 G4:1 C#5:1? -:1', .56, lead=True)
    piano(s, intro, '0r | 0r | 0r | 0r 2r', .46, 1)
    low(s, intro, 'D2:4 | G1:4 | G2:3 D2:1 | E2:2 A1:1.5 A1:.5?', .56)
    sing(s, 'guitar', intro, '-:4 | -:2.5 E3:.5 A3:.5 B3:.5 | -:4 | -:2.5 F3:.5 E3:.5 C#3:.5', .5)
    s.note('bell', 7, 'E6', .24); s.note('bell', 7.5, 'B5', .2)
    besen(s, 8, 2, .55, 0)

    # ---- Thema A: Trompete ganz sparsam, Gitarre füllt die Pausen
    s.section('Thema A', a1)
    changes(s, a1, A + 'Em7b5 A7alt')
    sing(s, 'trumpet', a1, '-:1 A4:.5 C5:.5 E5:1.5! D5:.5 | D5:1 G4:1 F4:1.5 E4:.5 | F4:1.5 E4:.5 -:2 | -:1.5 A4:.5 B4:1 E5:1! |'
         'D5:1.5 Bb4:.5 A4:1.5 -:.5 | -:.5 G4:.5 Bb4:.5 Db5:.5 A4:2 | G4:.5 A4:2 -:1.5 | -:2.5 C#4:.5 E4:.5 G4:.5', .6, 0, voll, True)
    sing(s, 'guitar', a1, '-:4 | -:4 | -:2 A3:t C4:t E4:t D4:.5 A3:.5? | -:4 | -:3 F3:.5 A3:.5 | -:4 | -:2.5 E3:.5 G3:.5 C4:.5 | D4:.5! Bb3:.5 G3:1 -:2', .54)
    low(s, a1, 'D2:2.5 A2:.5 D2:1 | Bb1:2 A1:2 | D2:2.5 F2:.5 A2:1 | G2:2.5 D2:.5 G1:1 | G1:2.5 D2:.5 G2:1 | C2:2.5 G2:.5 C2:1 | F2:2.5 C2:.5 F2:1 | E2:2 A1:1.5 C#2:.5?')
    besen(s, a1, 8, .6)
    piano(s, a1, '0r 2.5? | 0 2 | 0r 3.5? | 0 2.5? | 0r 2.5? | 0 2.5? | 0r 2.5? | 0 2', .46)

    # ---- A': mehr Verzierung, Horn führt leise die Leittöne
    s.section("Thema A'", a2)
    changes(s, a2, A + 'Cm9 F13')
    sing(s, 'trumpet', a2, 'A4:.5 -:.5 A4:.5 C5:.5 E5:1! F5:.5 E5:.5 | D5:.5 C5:.5 G4:1 F4:t G4:t F4:t C#4:1 | D4:2 -:2 | -:1 A4:.5 B4:.5 E5:1! D5:.5 B4:.5 |'
         'A4:.5 Bb4:.5 D5:1.5! -:.5 A4:.5 Bb4:.5 | Db5:1.5 Bb4:.5 A4:1 G4:.5 E4:.5 | A4:2.5 -:1.5 | -:4', .64, 0, voll, True)
    sing(s, 'horn', a2, 'C4:3 -:1 | D4:2 C#4:1.5 -:.5 | C4:3 -:1 | B3:3 -:1 | Bb3:3 -:1 | Bb3:3 -:1 | A3:3 -:1 | G3:2 A3:1.5 -:.5', .4)
    sing(s, 'guitar', a2, '-:4 | -:4 | -:1.5 F3:.5 A3:t C4:t E4:t F4:.5! E4:.5 | -:4 | -:4 | -:4 | -:2 G3:.5 A3:.5 C4:.5 E4:.5 | Eb4:1! D4:.5 Bb3:.5 G3:t A3:t C4:t D4:1', .56)
    low(s, a2, 'D2:1.5 A1:.5? D2:1 C2:1 | Bb1:2 A1:1.5 C#2:.5? | D2:2 F2:1 A2:1 | G2:1.5 D2:.5? B1:1 G1:1 | G1:2 Bb1:1 D2:1 | C2:2 E2:1 G2:1 | F2:2 A2:1 F2:1 | C2:2 F2:1 A1:1', .64)
    besen(s, a2, 8, .68, 1)
    piano(s, a2, '0r 2.5? | 0 2 | 0 1.5? 2.5? | 0r 2.5? | 0 3.5? | 0r 2? | 0 1.5? | 0r 2', .46, 1)
    s.note('chime', a2 + 26.5, 'C6', .24); s.note('chime', a2 + 27, 'G6', .2)

    # ---- B: Gitarre erzählt, dann steigt die Trompete zum Höhepunkt
    s.section('Thema B', b1)
    changes(s, b1, B)
    sing(s, 'guitar', b1, '-:.5 F3:.5 A3:.5 C4:.5 D4:2! | Db4:1.5 C4:.5 C4:.5 Bb3:.5 G3:1 | -:.5 E3:.5 G3:.5 B3:.5 C4:1 B3:1 | Bb3:1 A3:.5 F#3:.5 C4:1 Eb4:1!', .82, 0, None, True)
    sing(s, 'vibes', b1, '-:3 F4:.5 A4:.5 | C5:1.5 -:2.5 | -:3 E4:.5 G4:.5 | -:1.5 Eb4:.5 F#4:.5 Bb4:.5 C5:1', .42)
    sing(s, 'trumpet', b1 + 16, 'D5:1.5! Bb4:.5 A4:1 D5:1 | E5:1.5! Db5:.5 Bb4:.5 A4:1.5 | -:.5 E4:.5 G4:.5 Bb4:.5 D5:2! | C#5:1 Bb4:.5 G4:.5 F4:2?', .7, 0, voll, True)
    sing(s, 'trombone', b1 + 16, 'Bb3:2 A3:1 G3:1 | G3:2 E3:2 | G3:3 -:1 | E3:2 C#4:1.5 -:.5', .46)
    sing(s, 'horn', b1 + 16, 'F4:3 -:1 | E4:3 -:1 | -:2 Bb3:2 | G4:1.5 E4:.5 C#4:1.5 -:.5', .4)
    low(s, b1, 'Bb1:2.5 F2:.5 A2:1 | Bb2:2 Eb2:2 | A1:2.5 E2:.5 G2:1 | F#2:2 D2:1 F#2:1 | G2:1.5 D2:.5? F2:1 D2:1 | C2:2 Bb1:1 C2:1 | E2:2 D2:1 Bb1:1 | A1:2.5 E2:.5 A1:1', .64, 0, .3)
    besen(s, b1, 4, .6, 2); besen(s, b1 + 16, 3, .78, 2)
    s.drums(b1 + 28, 1, .55, .5, snare='o.oo x.xx', kick='x... ....', hat='..x. ..x.')
    piano(s, b1, '0r 2.5? | 0 2 | 0r 2.5? | 0 2.5 | 0r 1.5 3? | 0 1.5? 2.5 | 0r 2.5? | 0r 2.5?', .46, 0)

    # ---- Solo: vier Takte Harfe, vier Takte Gitarre
    s.section('Solo', solo)
    changes(s, solo, A + 'Em7b5'); s.akkorde.append((solo + 30, 'A7alt', 1))
    sing(s, 'harp', solo, '-:1 A4:.5 C5:.5 E5:t F5:t E5:t C5:1! | D5:.5 C5:.5 Ab4:.5 G4:.5 F4:t Bb4:t C#5:t E5:1! | F5:1.5! E5:.5 C5:.5 A4:.5 F4:1 | -:.5 (F4,B4):.5 (A4,D5):1 (B4,E5):1! -:1', .74, lead=True)
    sing(s, 'guitar', solo + 16, '-:.5 G3:.5 Bb3:.5 D4:.5 F4:1! D4:.5 Bb3:.5 | A3:.5 Bb3:.5 Db4:.5 E4:.5! Db4:t Bb3:t G3:t E3:1 | G3:1.5 A3:.5 C4:1 E4:1! | D4:1 Bb3:.5 G3:.5 Ab3:.5 B3:.5 D4:1!', .86, lead=True)
    sing(s, 'vibes', solo, '-:4 | -:4 | -:4 | -:3 A4:.5? G4:.5? | (D4,A4):2 -:2 | (E4,A4):2 -:2 | (E4,G4):2 -:2 | (D4,G4):2 (D4,Ab4):2', .36)
    low(s, solo, 'D2:1 E2:1 F2:1 A2:1 | Bb2:1 F2:1 A2:1 C#2:1 | D2:1 F2:1 A2:1 Ab2:1 | G2:1 F2:1 D2:1 B1:1 | G1:1 Bb1:1 D2:1 G2:1 | C2:1 E2:1 G2:1 E2:1 | F2:1 C2:1 A1:1 F2:1 | E2:1 Bb1:1 Bb1:1 D2:1', .6, 0, .28)
    besen(s, solo, 7, .72, 3)
    s.drums(solo + 28, 1, .7, .5, snare='o.oo xoxX', kick='x... ..x.', hat='..x. ..x.')
    piano(s, solo, '0 2.5? | 1.5? | 2.5? | 0? | 0 2.5? | 1.5 3.5? | 0 2.5? | 0 2', .42, 1, oben=0)

    # ---- Finale: einen Halbton höher, volle Besetzung, dann langsam das Licht aus
    s.section('Finale', fin); up = 1
    changes(s, fin, 'Dm9 | Bb13 A7alt | Dm9 | G13 | Gm9 | C13b9 | Bbm9 Eb13 | Fmaj9', up)
    sing(s, 'trumpet', fin, '-:1 A4:.5 C5:.5 E5:1! F5:.5 E5:.5 | D5:1 G4:1 F4:1.5 E4:.5 | F4:.5 A4:1.5 -:2 | -:.5 G4:.5 A4:.5 B4:.5 E5:1.5! D5:.5 |'
         'D5:.5 F5:1! D5:.5 Bb4:.5 A4:1.5 | -:.5 G4:.5 Bb4:.5 Db5:.5 A4:2 | -:.5 Ab4:.5 Db5:1 C5:1.5 G4:.5 | A4:4', .7, up, voll, True)
    sing(s, 'horn', fin, 'C4:3 -:1 | D4:2 C#4:1.5 -:.5 | C4:2 E4:1 F4:1 | F4:3 -:1 | F4:3 -:1 | E4:3 -:1 | F4:2 F4:1.5 -:.5 | E4:3 -:1', .44, up)
    sing(s, 'trombone', fin, 'F3:3 -:1 | Ab3:2 G3:1.5 -:.5 | F3:2 A3:1 C4:1 | B3:3 -:1 | Bb3:3 -:1 | Bb3:3 -:1 | Ab3:2 G3:1.5 -:.5 | G3:3 -:1', .46, up)
    sing(s, 'guitar', fin, '-:4 | -:4 | -:2 A3:t C4:t E4:t D4:1 | -:4 | -:4 | -:2.5 E3:.5 G3:.5 Bb3:.5 | -:4 | -:4', .56, up)
    low(s, fin, 'D2:1.5 A2:.5? D2:1 C2:1 | Bb1:2 A1:1.5 C#2:.5? | D2:2 F2:1 A2:1 | G2:1.5 D2:.5? B1:1 G1:1 | G1:2 Bb1:1 D2:1 | C2:2.5 G1:.5? C2:1 | Bb1:2 Eb2:2 | F2:4', .68, up)
    besen(s, fin, 5, .82, 1); besen(s, fin + 20, 2, .6, 2)
    piano(s, fin, '0r 2.5? | 0 2 | 0 1.5? 2.5? | 0r 2.5? | 0 1.5? 3? | 0r | 0r 2r', .48, 0)
    s.tempo_at(fin + 22, 74); s.tempo_at(fin + 24, 66); s.tempo_at(fin + 27, 56); s.tempo_at(fin + 28, 72)
    end = fin + 28
    for k, n in enumerate('A3 C4 E4 G4 A4 C5'.split()): s.note('harp', end + k * .14, note(n) + up, .5 - .02 * k)
    for k, n in enumerate('E5 G5 C6 E6'.split()): s.note('bell' if k else 'vibes', end + 1.5 + k * .4, note(n) + up, .36 - .05 * k)
    s.chord('harp', end + 3, [note(n) + up for n in 'C4 G4 A4 E5'.split()], .3, strum=.2)
    s.note('bass', end + 3, note('F1') + up, .45); s.note('guitar', end + 3, note('F2') + up, .32); s.note('hat', end, None, .5)
