"""Blue Creeper: Swing für kleine Besetzung in c-Moll. Trompete schleicht, Posaune antwortet, Vibraphon improvisiert."""
META = dict(titel='Blue Creeper', stimmung='schleichender Swing mit Augenzwinkern', genre='Jazz', icon='CREEPER_HEAD',
            song=dict(bpm=144, swing=.64, seed=11, reverb=.9))

# Akkorde -> (Töne für die Begleitung, zwei Lagen; Bass spielt den Grundton)
VOICING = {
    'Cm6': ('G3 C4 Eb4 A4', 'A3 D4 G4'), 'Cm9': ('Bb3 Eb4 G4 D5', 'Bb3 D4 G4'), 'C7b9': ('Bb3 E4 G4 Db5', 'Bb3 Db4 E4 G4'),
    'Ab13': ('Gb3 C4 F4 Bb4', 'Gb3 C4 F4'), 'G7alt': ('Ab3 B3 Eb4', 'B3 F4 Ab4 Eb5'), 'F13': ('A3 Eb4 G4 D5', 'A3 D4 G4'),
    'Dm7b5': ('Ab3 C4 F4', 'C4 F4 Ab4 D5'), 'Am7b5': ('G3 C4 Eb4 A4', 'A3 C4 G4'), 'Fm9': ('Ab3 C4 Eb4 G4', 'Ab3 Eb4 G4 C5'),
    'Bb13': ('Ab3 C4 D4 G4', 'Ab3 D4 G4 C5'), 'Ebmaj9': ('G3 D4 F4 Bb4', 'G3 Bb3 D4 F4'), 'Db9': ('B3 Eb4 F4 Ab4', 'B3 F4 Ab4 Eb5'),
}
A = 'Cm6 | Cm6 | Ab13 | G7alt | Cm9 | F13 | Dm7b5 G7alt | '
B = 'Fm9 | Bb13 | Ebmaj9 | C7b9 | Fm9 | Db9 | Dm7b5 | G7alt'

# Gehaltene Bläsertöne: der Clip bricht im Spiel nach 0,2 s ab. Danach wird er in kurzen, weich überblendeten Stücken
# weitergespielt, versetzt um ganze Wellenzüge, damit der Ton steht statt zu flattern.
# Name: (Clip, Grundton, Lautstärke, Versatz in s, Länge in Versätzen, Panorama)
HALTEN = {'trumpet': ('trumpet', 66, .44 / 1.22, .03068, 3, -.2), 'horn': ('trumpet_exposed', 66, .36 / 1.7, .02533, 3, .3),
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


def tokens(text, beat):
    """'C5:1 Eb5:t | -:4' -> (Schlag, Töne, Dauer, Akzent); t = Achteltriole. Jeder Takt muss 4 Schläge haben."""
    pos = 0
    for tok in text.replace('|', ' | ').split():
        if tok == '|':
            assert abs(pos / 4 - round(pos / 4)) < .01, 'Takt vor Schlag %.2f: %s' % (beat + pos, text)
            continue
        acc = 1.0
        while tok[-1] in '!?': acc *= 1.15 if tok[-1] == '!' else .7; tok = tok[:-1]
        n, d = tok.split(':'); d = 1 / 3 if d == 't' else float(d)
        if n != '-': yield beat + pos, n.strip('()').split(','), d, acc
        pos += d
    assert abs(pos / 4 - round(pos / 4)) < .01, 'Ende: ' + text


def sing(s, inst, beat, text, vel, halt=1.5, unisono=None, lead=False):
    """Melodielinie; Töne ab `halt` Schlägen klingen aus, `unisono` = (Instrument, Anteil, Halbtöne) färbt sie."""
    for b, tone, d, acc in tokens(text, beat):
        off = abs(b % 1 - .5) < .01; v = vel * acc * (.94 if off else 1)
        for n in tone:
            s.note(inst, b, n, v, swing=off)
            if unisono: s.note(unisono[0], b, note(n) + unisono[2], v * unisono[1], .5 if d <= .5 else None, swing=off)
            if d >= halt and inst in HALTEN: hold(s, inst, b, d, note(n), v, .55)
            s.stimmen.append((b, d, note(n), inst))
            if lead: s.leads.append((b, d, note(n)))


def note(n):
    return {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]] + n.count('#') - n[1:].count('b') + 12 * int(n[-1]) + 12


def changes(s, beat, text):
    for i, bar in enumerate(text.split('|')):
        c = bar.split()
        for j, x in enumerate(c): s.akkorde.append((beat + i * 4 + j * 4 / len(c), x))


def at(s, beat): return [c for b, c in sorted(s.akkorde) if b <= beat + .01][-1]


def comp(s, inst, beat, rhythm, vel, lage=0):
    """Begleitschläge je Takt, z. B. '0 1.5 | 2.5'. Die letzte Achtel zieht den nächsten Akkord vor."""
    for i, bar in enumerate(rhythm.split('|')):
        for j, x in enumerate(bar.split()):
            b = beat + i * 4 + float(x); c = at(s, b + (.5 if x == '3.5' else 0))
            tone = VOICING[c][(i + j + lage) % 2].split()
            busy = [m for q, d, m, _ in s.stimmen if q < b + .3 and q + d > b + .05]
            for n in tone:  # was sich an der Melodie reiben würde, lässt die Harfe weg
                if not any(abs(note(n) - m) in (1, 13) for m in busy): s.note(inst, b, n, vel * (.88 if j % 2 else 1), .45 if j % 2 == 0 else None)


def bass(s, beat, text, vel=.72, octave=.3):
    """Bass, dazu leise Gitarre eine Oktave höher (kleine Lautsprecher)."""
    for b, tone, d, acc in tokens(text, beat):
        off = abs(b % 1 - .5) < .01
        for n in tone:
            s.note('bass', b, n, vel * acc, swing=off)
            if octave: s.note('guitar', b, note(n) + 12, octave * acc, min(d, 1) * .8, swing=off)


RIDE = ['x.Xo x.Xx', 'x.Xx x.X.', 'x.X. x.Xx', 'x.Xx x.Xx']


def swing_drums(s, beat, bars, vel, comping, start=0, feather=.3):
    """Ride auf der Hi-Hat, Besen-Snare als leise Einwürfe, gefederte Bassdrum."""
    snare = ['...o ....', '.... ...x', '.o.. .o..', '...x ...o', '.... .o.o', '.o.x ....']
    kick = ['.... ...x', '...x ....', '.... .x..', '.... ....']
    for i in range(bars):
        b = beat + i * 4; n = i + start
        s.drums(b, 1, vel, .5, hat=RIDE[n % 4])
        for x in (1, 3): s.note('snare', b + x, None, vel * .3)
        s.drums(b, 1, vel * comping, .5, snare=snare[(n * 5 + n // 4) % 6], kick=kick[(n * 3) % 4])
        if feather:
            for x in range(4): s.note('kick', b + x, None, feather * (1.1 if x == 0 else .9))


def tutti(s, beat, text, vel):
    """Bläsersatz: (Trompete,Horn,Posaune):Dauer."""
    for b, (t, h, p), d, acc in tokens(text, beat):
        for inst, n, k in (('trumpet', t, 1), ('horn', h, .85), ('trombone', p, .9)):
            off = abs(b % 1 - .5) < .01
            s.note(inst, b, n, vel * k * acc, swing=off); s.stimmen.append((b, d, note(n), inst))
        s.note('vibes', b, t, vel * .5 * acc)
        s.leads.append((b, d, note(t)))


THEMA = ('C4:.5 -:.5 Eb4:.5 -:.5 G4:.5 A4:1.5! | -:4 | C4:.5 -:.5 Eb4:.5 -:.5 Gb4:.5 F4:1.5! | -:4 |'
         '-:.5 G4:.5 Bb4:.5 C5:.5 D5:1! C5:.5 Bb4:.5 | A4:.5 -:.5 G4:.5 Eb4:.5 -:.5 C4:.5 D4:.5 Eb4:.5 |'
         'F4:1 Ab4:.5 F4:.5 -:.5 Eb4:.5 D4:.5 B3:.5 | C4:1! -:3')


def build(s):
    s.akkorde, s.leads, s.stimmen = [], [], []
    for inst, g in dict(bass=.62, kick=.6, guitar=1.15, trumpet=1.25, trombone=1.25, horn=1.15, harp=1.1, hat=1.7, snare=1.5).items(): s.gain(inst, g)
    intro, a1, a2, b1, solo, brk, shout, a3, tag = (4 * x for x in (0, 8, 16, 24, 32, 48, 56, 64, 72))

    # ---- Intro: Bass auf Zehenspitzen, Harfe lugt um die Ecke
    s.section('Intro', intro)
    changes(s, intro, 'Cm6 | Cm6 | Cm6 | Cm6 | Ab13 | Ab13 | G7alt | G7alt')
    bass(s, intro, 'C2:1 -:1 Eb2:1 -:.5 G2:.5 | A2:1 G2:.5 -:.5 Eb2:1 D2:1 | C2:1 -:1 Eb2:1 -:.5 G2:.5 | A2:.5 G2:.5 -:1 Gb2:1 G2:1 |'
         'Ab2:1 -:1 Gb2:1 -:.5 Eb2:.5 | C2:1 Eb2:.5 -:.5 Ab1:1 Bb1:1 | G1:1 -:1 B1:1 -:.5 D2:.5 | F2:1 D2:.5 -:.5 B1:1 G1:1', .78, .42)
    for i in range(8):  # erst nur Hi-Hat auf 2 und 4, dann wächst das Ride
        if i < 4: s.drums(i * 4, 1, .62, .5, hat='..X. ..X.' if i < 2 else '..Xx ..Xx')
        else: swing_drums(s, i * 4, 1, .62 + .02 * i, .5, i, 0)
    sing(s, 'vibes', 16, '-:2.5 F4:.5 Gb4:.5 Bb4:.5 | C5:1 -:3 | -:2.5 F4:.5 Ab4:.5 B4:.5 | D5:.5 Eb5:.5 -:3', .55, lead=True)
    comp(s, 'harp', 8, ' | 2.5 | 1.5 | 0.5 2.5 | 1.5 | 0 1.5', .5)
    s.drums(28, 1, .7, .5, snare='.... .oxX')

    # ---- Thema A: Two-Feel, Trompete schleicht, Posaune antwortet
    s.section('Thema A', a1)
    changes(s, a1, A + 'Cm6')
    sing(s, 'trumpet', a1, THEMA, .74, 1.5, ('vibes', .42, 0), True)
    sing(s, 'trombone', a1, '-:4 | -:.5 Eb4:.5 D4:.5 C4:.5 A3:.5 C4:1 -:.5 | -:4 | -:.5 F4:.5 D4:.5 B3:.5 Ab3:.5 G3:1 -:.5 | -:12 | -:1.5 G3:.5 A3:.5 C4:.5! -:1', .66, lead=True)
    bass(s, a1, 'C2:2 G2:1.5 G2:.5? | A2:2 G2:1 Eb2:1 | Ab1:2 Eb2:1.5 Eb2:.5? | G1:2 B1:1 D2:1 | C2:2 Bb1:1.5 G1:.5? | F2:2 C2:1 Eb2:1 | D2:1.5 D2:.5? G1:1 B1:1 | C2:1.5 G1:.5 A1:1 B1:1', .76, .36)
    swing_drums(s, a1, 8, .7, .55, 1, 0)
    comp(s, 'harp', a1, '1.5 | 0 | 1.5 | 0 3.5 | 2.5 | 1.5 | 0 2.5 | 1.5', .5)

    # ---- A': Walking Bass, Horn in Terzen/Sexten, Gitarre auf den Vierteln
    s.section("Thema A'", a2)
    changes(s, a2, A + 'Cm9 C7b9')
    sing(s, 'trumpet', a2, 'C4:.5 -:.5 Eb4:.5 -:.5 G4:.5 A4:1! G4:.5 | Eb4:.5 -:3.5 | C4:.5 -:.5 Eb4:.5 -:.5 Gb4:.5 F4:.5 Ab4:.5 Bb4:.5! | -:4 |'
         'G4:.5 Bb4:.5 D5:1! Eb5:.5 D5:.5 C5:.5 Bb4:.5 | A4:1 -:.5 G4:.5 A4:.5 C5:1 -:.5 | Ab4:.5 C5:.5 Ab4:.5 F4:.5 Eb4:1 D4:.5 B3:.5 | C4:.5 D4:.5 Eb4:.5 G4:.5 Bb4:1! -:1',
         .78, 1.5, ('vibes', .42, 0), True)
    sing(s, 'horn', a2, '-:4 | -:1 Eb4:.5 G4:.5 A4:.5 G4:.5 Eb4:.5 C4:.5 | -:4 | -:.5 Ab4:.5 G4:.5 F4:.5 D4:.5 B3:1 -:.5 |'
         'Eb4:.5 G4:.5 Bb4:1 C5:.5 Bb4:.5 G4:.5 G4:.5 | Eb4:1 -:.5 Eb4:.5 G4:.5 A4:1 -:.5 | F4:.5 Ab4:.5 F4:.5 D4:.5 B3:1 B3:.5 Ab3:.5 | Bb3:.5 Bb3:.5 C4:.5 Eb4:.5 E4:1 -:1', .55)
    bass(s, a2, 'C2:1 Eb2:1 G2:1 A2:1 | C3:1 A2:1 G2:1 A2:1 | Ab2:1 Gb2:1 Eb2:1 C2:1 | G1:1 B1:1 D2:1 Db2:1 | C2:1 D2:1 Eb2:1 E2:1 | F2:1 Eb2:1 C2:1 Eb2:1 | D2:1 Ab2:1 G2:1 B1:1 | C2:1 G2:1 C3:1 Gb2:1', .74, .28)
    swing_drums(s, a2, 8, .76, .72, 3)
    comp(s, 'harp', a2, '0 1.5 | 2.5 | 1.5 3.5 | 1.5 | 0 | 0.5 2.5 | 1.5 3.5 | 1.5 2.5', .5)
    s.drums(b1 - 2, 1, .72, .5, snare='.oxX', kick='x...')

    # ---- B: Es-Dur, Posaune singt weich, Trompete kommentiert
    s.section('Thema B', b1)
    changes(s, b1, B)
    sing(s, 'trombone', b1, 'Eb4:1.5 C4:.5 Ab3:.5 G3:1.5 | -:.5 F3:.5 Ab3:.5 C4:.5 D4:1.5 C4:.5 | Bb3:1.5 G3:.5 F3:1 -:1 | -:.5 G3:.5 Bb3:.5 Db4:.5 E4:1 Db4:.5 Bb3:.5 |'
         'Ab3:1.5 C4:.5 Eb4:1.5 C4:.5 | F4:1.5 Eb4:.5 Cb4:.5 Ab3:1.5 | -:.5 C4:.5 Ab3:.5 F3:.5 D4:1.5 C4:.5 | B3:1! -:3', .78, 1.5, ('guitar', .6, 0), True)
    sing(s, 'trumpet', b1, '-:8 | -:2.5 Bb4:.5 D5:.5 F5:.5? | E5:.5 -:3.5 | -:4 | -:2.5 Ab4:.5 Cb5:.5 Eb5:.5 | D5:1 -:3 | -:1 D5:.5 -:.5 B4:.5! -:1.5', .58)
    sing(s, 'vibes', b1, '-:2 G4:.5 C5:1 -:.5 | -:4 | -:4 | -:8 | -:4 | -:2 F4:.5 Ab4:.5 C5:.5 D5:.5 | Eb5:1 -:3', .5)
    bass(s, b1, 'F2:1 G2:1 Ab2:1 A2:1 | Bb2:1 Ab2:1 F2:1 E2:1 | Eb2:1 G2:1 Bb2:1 B2:1 | C3:1 Bb2:1 G2:1 E2:1 | F2:1 Ab2:1 C3:1 Eb3:1 | Db3:1 Cb3:1 Ab2:1 Eb2:1 | D2:1 F2:1 Ab2:1 A2:1 | G2:1 F2:1 D2:1 B1:1', .7, .26)
    swing_drums(s, b1, 7, .62, .6, 6, .24)
    comp(s, 'harp', b1, '2.5 | 1.5 | 0 2.5 | 1.5 | 2.5 | 1.5 3.5 | 1.5 | 0', .42)
    s.drums(solo - 4, 1, .74, .5, kick='x... .x..', snare='..x. xoxX', hat='x.x. ..x.')

    # ---- Vibraphon-Solo über A und B
    s.section('Vibes-Solo', solo)
    changes(s, solo, A + 'Cm9 C7b9 | ' + B)
    sing(s, 'vibes', solo, '-:.5 G4:.5 A4:.5 C5:.5 Eb5:.5! D5:.5 C5:.5 A4:.5 | B4:.5? C5:.5 G4:1 -:2 | -:.5 Eb5:.5! C5:.5 Gb4:.5 Bb4:.5 Ab4:.5 F4:.5 Eb4:.5 | D4:.5 F4:.5 Ab4:.5 B4:.5 D5:1! -:1 |'
         'Eb5:.5! -:.5 D5:.5 C5:.5 Bb4:.5 G4:.5 Eb4:1 | -:1 G4:t A4:t C5:t D5:.5 A4:1 -:.5 | Ab4:.5 C5:.5 D5:.5 F5:.5! Eb5:.5 B4:.5 Ab4:.5 F4:.5 | Eb4:.5 G4:.5 C5:1 Bb4:.5 Db5:.5 E5:1 |'
         + 'F5:1! Eb5:.5 C5:.5 Ab4:.5 C5:.5 Eb5:.5 C5:.5 | D5:.5 Bb4:.5 Ab4:.5 F4:.5 G4:1 -:1 | -:.5 F4:.5 G4:.5 Bb4:.5 D5:t Eb5:t D5:t Bb4:1 | -:1 E4:.5 G4:.5 Bb4:.5 Db5:.5 E5:.5! Db5:.5 |'
         '(Ab4,C5):.5! -:1 (Ab4,C5):.5 -:1 (G4,C5):1! | (F4,B4):.5! -:1 (Ab4,B4):.5 -:1 (F4,Bb4):1 | -:.5 D4:.5 F4:.5 Ab4:.5 C5:.5 D5:.5 F5:.5! D5:.5 | Eb5:.5 B4:.5 Ab4:.5 F4:.5 D4:1 -:1', .82, lead=True)
    bass(s, solo, 'C2:1 D2:1 Eb2:1 G2:1 | A2:1 G2:1 Eb2:1 A2:1 | Ab2:1 Eb2:1 C2:1 Ab1:1 | G1:1 D2:1 F2:1 B1:1 | C2:1 Eb2:1 G2:1 Gb2:1 | F2:1 A2:1 C3:1 Eb3:1 | D3:1 Ab2:1 G2:1 Db2:1 | C2:1 Eb2:1 E2:1 G2:1 |'
         'F2:1 C2:1 Ab1:1 A1:1 | Bb1:1 D2:1 F2:1 D2:1 | Eb2:1 F2:1 G2:1 B2:1 | C3:1 G2:1 E2:1 Gb2:1 | F2:1 Ab2:1 C3:1 C2:1 | Db2:1 F2:1 Ab2:1 Eb2:1 | D2:1 Eb2:1 F2:1 Ab2:1 | G2:1 D2:1 B1:1 G1:1', .72, .26)
    swing_drums(s, solo, 8, .7, .7, 2); swing_drums(s, solo + 32, 7, .78, .85, 4)
    comp(s, 'harp', solo, '3.5 | 1.5 2.5 | 2.5 | 3.5 | 1.5 | 0 | 2.5 | 1.5 | 1.5 | 2.5 3.5 | 0 | 0 | 0 1.5 3 | 0 1.5 3 | 1.5 | 0 2.5', .44)
    sing(s, 'horn', solo + 40, 'D4:3 -:1 | E4:3 -:1 | -:8 | C4:3 -:1 | B3:2 -:2', .42)  # Bläserteppich in der zweiten Hälfte
    sing(s, 'trombone', solo + 40, 'G3:3 -:1 | Bb3:3 -:1 | -:8 | F3:3 -:1 | F3:2 -:2', .42)
    s.drums(brk - 4, 1, .8, .5, kick='x..x ..x.', snare='.o.X .oxX', hat='x.x. x...')

    # ---- Breakdown: Stop-Time, Trompete allein gegen die Pausen
    s.section('Stop-Time', brk)
    changes(s, brk, A + 'Cm6 G7alt')
    sing(s, 'trumpet', brk, '-:.5 C5:.5 Eb5:1! C5:.5 A4:.5 G4:1 | -:1 Eb4:.5 F4:.5 G4:1 -:1 | -:.5 Bb4:.5 C5:1! Ab4:.5 Gb4:.5 F4:.5 Eb4:.5 | D4:.5 F4:.5 Ab4:.5 B4:.5 D5:t Eb5:t D5:t B4:1 |'
         'Eb5:1.5! D5:.5 C5:.5 Bb4:.5 G4:1 | -:.5 G4:.5 A4:.5 C5:.5 Eb5:.5! D5:.5 C5:.5 A4:.5 | Ab4:1 C5:.5 D5:.5 F5:1! D5:.5 B4:.5 | C5:1 -:3', .76, 1.5, ('vibes', .3, 0), True)
    bass(s, brk, 'C2:1! -:3 | C2:.5 -:2.5 Bb1:1 | Ab1:1! -:3 | G1:.5 -:1.5 B1:1 D2:1 | C2:1 Eb2:1 G2:1 E2:1 | F2:1 G2:1 A2:1 Eb2:1 | D2:1 F2:1 G2:1 B2:1 | C3:1 G2:1 Ab2:1 G2:1', .78, .4)
    comp(s, 'harp', brk, '0 | 0 | 0 | 0 | 1.5 | 2.5 | 1.5 | 0 1.5', .55)
    sing(s, 'trombone', brk, '-:4 | -:2 A3:.5 G3:.5 Eb3:1 | -:4 | -:4 | -:4 | -:4 | -:4 | -:1.5 G3:.5 Ab3:.5 B3:.5 D4:.5! F4:.5!', .66)
    for i in range(4):
        s.drums(brk + i * 4, 1, .68, .5, hat='..X. ..X.', kick='X... ....', snare=['.... ....', '.... .o.o', '.... ....', '.... ..ox'][i])
    swing_drums(s, brk + 16, 3, .72, .8, 1, .26)
    s.drums(shout - 4, 1, .84, .5, kick='x..x ...x', snare='..x. xXox', hat='x.x. x.x.')

    # ---- Shout-Chorus: ganzer Bläsersatz, Schlagzeug antwortet
    s.section('Shout', shout)
    changes(s, shout, A + 'Cm6 G7alt')
    tutti(s, shout, '(Eb5,A4,C4):1! -:.5 (D5,A4,Eb4):.5! -:.5 (C5,G4,Eb4):.5 (A4,Eb4,C4):1 | -:4 | (F5,C5,Gb4):1! -:.5 (Eb5,Bb4,Gb4):.5! -:.5 (C5,Gb4,Eb4):.5 (Bb4,Gb4,C4):1 | -:1 (B4,F4,D4):.5 (D5,Ab4,F4):.5 (F5,B4,Ab3):1! (Eb5,B4,F4):1 |'
          '(Eb5,Bb4,G3):.5 -:.5 (Eb5,Bb4,G3):.5 (D5,Bb4,Eb4):1 (C5,G4,Eb4):.5 (Bb4,G4,D4):1 | (C5,G4,Eb4):.5 -:.5 (D5,A4,Eb4):1.5! (A4,Eb4,C4):.5 (G4,D4,A3):1 |'
          '(Ab4,F4,C4):.5 (C5,Ab4,F4):.5 (D5,Ab4,F4):.5 (F5,B4,F4):1! (Eb5,B4,F4):.5 (D5,Ab4,F4):.5 (B4,F4,D4):.5 | (C5,A4,Eb4):1! -:3', .8)
    sing(s, 'vibes', shout, '-:4 | -:.5 G4:.5 A4:.5 C5:.5 D5:.5 Eb5:.5 -:1 | -:4 | -:16 | -:1 G4:.5 A4:.5 C5:t D5:t Eb5:t -:1', .62, lead=True)
    bass(s, shout, 'C2:1 G2:1 A2:1 G2:1 | C3:1 A2:1 G2:1 A2:1 | Ab2:1 C3:1 Eb2:1 Gb2:1 | G2:1 F2:1 D2:1 B1:1 | C2:1 G2:1 Bb2:1 G2:1 | F2:1 C3:1 A2:1 Eb2:1 | D2:1 Ab2:1 G2:1 B1:1 | C2:1 A1:1 G1:1 B1:1', .8, .34)
    for i in range(8):
        b = shout + i * 4
        if i in (1, 7): s.drums(b, 1, .84, .5, kick='x... ..x.' if i == 1 else 'x..x ....', snare='..ox .oxX' if i == 1 else '.... x.oX', hat='x.x. x.x.')
        else:
            swing_drums(s, b, 1, .84, 0, i, .34)
            s.drums(b, 1, .8, .5, kick=['x..x ....', '', 'x..x ....', 'x... x...', 'x..x ....', 'x.x. ....', '...x ....'][i] , snare=['...x .x..', '', '...x .x..', '.... x...', '..x. ....', '..x. ...o', '...x ..xx'][i])
    comp(s, 'harp', shout, '0 1.5 | | 0 1.5 | 2 | 0 1.5 | 1 | 1.5 | 0', .5)

    # ---- Thema zum Schluss: Trompete mit Vibraphon, Posaune singt eine Gegenstimme
    s.section('Thema Finale', a3)
    changes(s, a3, A + 'Am7b5')
    sing(s, 'trumpet', a3, 'C4:.5 -:.5 Eb4:.5 -:.5 G4:.5 A4:1! C5:.5 | A4:.5 G4:.5 -:3 | C4:.5 -:.5 Eb4:.5 -:.5 Gb4:.5 F4:1! Ab4:.5 | F4:.5 Eb4:.5 -:3 |'
         '-:.5 G4:.5 Bb4:.5 D5:.5 Eb5:1! D5:.5 Bb4:.5 | C5:.5 A4:.5 G4:.5 Eb4:.5 -:.5 C4:.5 D4:.5 Eb4:.5 | F4:.5 Ab4:.5 C5:.5 D5:.5 Eb5:.5! D5:.5 B4:.5 G4:.5 | A4:1.5! -:2.5', .8, 1.5, ('vibes', .5, 0), True)
    sing(s, 'trombone', a3, '-:2 A3:1 G3:1 | -:1 Eb4:.5 D4:.5 C4:.5 A3:.5 G3:.5 A3:.5 | Gb3:2 C4:2 | -:1 F4:.5 D4:.5 B3:.5 Ab3:.5 G3:1 | Eb3:2 G3:2 | A3:2 C4:2 | Ab3:2 F3:2 | G3:1.5 Eb4:.5 C4:.5 A3:.5 G3:1', .6)
    sing(s, 'horn', a3, '-:4 | -:4 | -:4 | -:2 F4:.5 Ab4:.5 D5:1 | -:2 G4:1 Eb4:1 | Eb4:2 -:2 | C4:1.5 D4:.5 B3:2 | Eb4:1.5 -:2.5', .48)
    bass(s, a3, 'C2:1 Eb2:1 G2:1 Eb2:1 | A2:1 C3:1 G2:1 A2:1 | Ab2:1 Eb2:1 Gb2:1 Eb2:1 | G2:1 D2:1 B1:1 Db2:1 | C2:1 G2:1 Eb2:1 E2:1 | F2:1 C2:1 A1:1 Eb2:1 | D2:1 F2:1 G2:1 Ab2:1 | A2:1 G2:1 Eb2:1 C2:1', .78, .32)
    swing_drums(s, a3, 8, .8, .85, 5, .32)
    comp(s, 'harp', a3, '1.5 | 0 2.5 | 1.5 | 0 3.5 | 2.5 | 1.5 3.5 | 1.5 | 0 2.5', .48)

    # ---- Tag: dreimal dieselbe Frage, immer leiser, dann der Schlusspunkt
    s.section('Tag', tag)
    changes(s, tag, 'Dm7b5 G7alt | Cm6 Am7b5 | Dm7b5 G7alt | Ab13 | G7alt | Cm6 | Cm6')
    sing(s, 'trumpet', tag, 'F4:.5 Ab4:.5 C5:.5 D5:.5 Eb5:.5! D5:.5 B4:.5 G4:.5 | A4:1! -:3 | F4:.5 Ab4:.5 C5:.5 D5:.5 Eb5:1 B4:1', .7, 1.5, ('vibes', .5, 0), True)
    sing(s, 'trombone', tag, '-:4 | -:1 Eb4:.5 D4:.5 C4:.5 A3:.5 G3:1 | Ab3:2 F3:2', .56)
    sing(s, 'vibes', tag + 12, 'C4:.5 -:.5 Eb4:.5 -:.5 Gb4:.5 F4:1.5 | -:4', .6, lead=True)
    sing(s, 'horn', tag + 12, '-:4 | -:1 F4:.5 D4:.5 B3:2', .44)
    bass(s, tag, 'D2:1 Ab2:1 G2:1 B1:1 | C2:1 G2:1 A2:1 Eb2:1 | D2:1 Ab2:1 G2:1 Gb2:1 | Ab2:1 -:1 Eb2:1 -:1 | G2:1 -:1 B1:1 -:1 |', .74, .36)
    swing_drums(s, tag, 3, .68, .6, 1, .22)
    s.drums(tag + 12, 1, .56, .5, hat='..X. ..X.'); s.drums(tag + 16, 1, .5, .5, hat='..X. ....')
    comp(s, 'harp', tag, '1.5 | 1.5 | 1.5 | 1.5 | 0', .44)
    s.tempo_at(tag + 14, 128); s.tempo_at(tag + 17, 104)
    s.clip('random/fuse', tag + 16.5, .75, -3, .5, 2.4, 1.2, .4)  # ganz leise zischt es ... und statt Knall: ein Akkord
    end = tag + 20
    s.leads.append((end, 4, note('D5')))
    for inst, n, v in (('trumpet', 'D5', .66), ('horn', 'A4', .56), ('trombone', 'Eb4', .6), ('bass', 'C2', .85), ('guitar', 'G2', .6), ('kick', None, .55), ('snare', None, .35)):
        s.note(inst, end, n, v)
        if inst in HALTEN: hold(s, inst, end, 5, note(n), v, .6)
    s.chord('harp', end, 'G3 C4 Eb4 A4 D5', .62, strum=.06)
    s.chord('vibes', end + 1, 'A4 D5 G4', .42, strum=.1)
    s.chord('harp', end + 2.5, 'G4 A4 D5', .36, strum=.3)
    s.note('bell', end + 3.5, 'G5', .28); s.note('bass', end + 4, 'C2', .5)
