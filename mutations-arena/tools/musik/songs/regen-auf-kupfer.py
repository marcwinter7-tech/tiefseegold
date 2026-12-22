"""Regen auf Kupfer: Lo-fi in D-Dur, Mittelteil in F. Flöte singt, Gitarre antwortet, Regen aus den echten Wetterklängen."""
META = dict(titel='Regen auf Kupfer', stimmung='Lo-fi, Kissen und Regen am Fenster', genre='Chill', icon='LIGHTNING_ROD',
            song=dict(bpm=82, swing=.58, seed=11, reverb=.9, human=.008))

# Akkord: (Harfengriff, erlaubte Töne für Melodie und Gegenstimmen)
AKKORDE = {
    'Gmaj9': ('B3 D4 F#4 A4', 'G A B D E F#'), 'F#m11': ('A3 C#4 E4 B4', 'F# A B C# E'), 'Em9': ('G3 B3 D4 F#4', 'E F# G A B D'),
    'A13sus': ('G3 D4 F#4 B4', 'A B D E F# G'), 'A7b9': ('G3 C#4 E4 Bb4', 'A Bb C# E G'), 'A13': ('G3 C#4 F#4 B4', 'A B C# E F# G'),
    'Dmaj9': ('F#3 C#4 E4 A4', 'D E F# A B C#'), 'C#m7b5': ('G3 C#4 E4 B4', 'C# E F# G B'), 'F#7#5': ('A#3 D4 E4 A4', 'F# A# D E A'),
    'Bm9': ('A3 D4 F#4 C#5', 'B C# D E F# A'), 'E9': ('G#3 D4 F#4 B4', 'E F# G# B C# D'), 'Em11': ('G3 D4 F#4 A4', 'E F# G A B D'),
    'F13': ('A3 Eb4 G4 D5', 'F G A C D Eb'), 'Bbmaj9': ('A3 D4 F4 C5', 'Bb C D F G A'), 'Am9': ('G3 C4 E4 B4', 'A B C D E G'),
    'Gm9': ('D4 F4 Bb4', 'G A Bb C D F'), 'C13': ('C4 E4 Bb4 D5', 'C D E G A Bb'), 'Fmaj9': ('A3 C4 E4 G4', 'F G A C D E'),
    'Dm9': ('A3 C4 F4', 'D E F G A C'), 'Gm69': ('Bb3 D4 E4 A4', 'G A Bb C D E'), 'D69': ('F#3 B3 E4 A4', 'D E F# A B'),
}
INTRO, A1, A2, B, SOLO, FINALE, ENDE = 0, 16, 48, 80, 112, 128, 160
THEMA_H = 'Gmaj9 F#m11 Em9 A13sus/A7b9 Dmaj9 C#m7b5/F#7#5 Bm9/E9 Em9/A13'
ABLAUF = [(INTRO, 'Gmaj9 F#m11 Em9 A13sus/A7b9'), (A1, THEMA_H), (A2, THEMA_H.replace('Em9/A13', 'Em11/F13')),
          (B, 'Bbmaj9 Am9 Gm9 C13 Fmaj9 Dm9 Em9 A13sus/A7b9'), (SOLO, 'Em9 F#m11 Gmaj9 A13sus/A7b9'), (FINALE, THEMA_H),
          (ENDE, 'Gmaj9 Gm69 D69')]


def harmonie():
    """[(Schlag, Dauer, Akkord)] für das ganze Lied."""
    out = []
    for start, text in ABLAUF:
        for i, takt in enumerate(text.split()):
            teile = takt.split('/')
            for j, c in enumerate(teile): out.append((start + 4 * i + 4 / len(teile) * j, 4 / len(teile), c))
    return out


# Flöte: Thema A – Motiv „Pause, zwei Stufen hoch, lange Note, zurück“
MEL_A = '''-:.5 D5:.5 E5:.5 F#5:1.5! D5:1 | C#5:1 B4:.5 A4:1.5 -:1 | -:.5 B4:.5 D5:.5 E5:1.5! B4:1 | A4:1.5 B4:.5 C#5:1 -:1
           -:.5 D5:.5 E5:.5 A5:1.5! F#5:1 | E5:1 D5:.5? E5:.5? D5:1.5 -:.5 | C#5:1 B4:.5 F#5:1.5! E5:1 | D5:.5 B4:.5 A4:2 -:1'''
MEL_A2 = '''-:.5 D5:.5 E5:.5 F#5:1! A5:.5 F#5:.5 D5:.5? | C#5:1 B4:.25? C#5:.25? B4:.5 A4:1 -:1 | -:.5 B4:.5 D5:.5 E5:1! F#5:.5 E5:.5 D5:.5? | B4:1 A4:.5? B4:.5 C#5:1 E5:.5 -:.5
           -:.5 F#5:.5 A5:.5 B5:1! A5:.5 F#5:1 | E5:1 G5:.5 E5:.5 D5:1 -:1 | -:.5 C#5:.5 D5:.5 F#5:1.5! G#5:1 | A5:1! G5:.5 E5:.5 D5:1.5 -:.5'''
# Gitarre: Mittelteil, erst breite Noten auf der Eins, ab Takt 5 wieder das Motiv
MEL_B = '''D4:1.5! C4:.5 F4:1.5 D4:.5? | E4:1 C4:.5 B3:.5? C4:1 -:1 | Bb3:1.5! A3:.5 D4:1.5 Bb3:.5? | A3:1 G3:.5? A3:.5 E4:1 -:1
           -:.5 A3:.5 C4:.5 E4:1.5! C4:1 | F4:1 E4:.5 C4:.5 A3:1 -:1 | -:.5 B3:.5 D4:.5 F#4:1.5! E4:1 | D4:1 B3:.5 D4:.5 C#4:1.5 -:.5'''
MEL_F = '''-:.5 D5:.5 E5:.5 F#5:1! A5:.5 B5:1 | A5:1 F#5:.5 E5:1 C#5:.5? -:1 | -:.5 B4:.5 D5:.5 E5:1! F#5:.5 B5:1 | A5:1.5 B5:.5 C#6:1! A5:.5 -:.5
           -:.5 A5:.5 B5:.5 C#6:1.5! A5:1 | B5:1 G5:.5 E5:.5 D5:1 F#5:.5 -:.5 | -:.5 D5:.5 F#5:.5 C#6:1! B5:.5 G#5:1 | F#5:1 E5:.5 D5:.5 E5:1.5 -:.5'''

BASS = {
    INTRO: '-:4 | -:4 | E2:2.5 B1:.5? D2:1? | A1:2 A1:1.5 A1:.5?',
    A1: '''G2:1.5 D2:.5? -:.5 G2:.5 F#2:.5? G2:.5? | F#2:1.5 C#2:.5? -:.5 F#2:.5 A2:.5? F#2:.5? | E2:1.5 B1:.5? -:.5 E2:.5 G2:.5? B1:.5? | A1:1.5 E2:.5? A1:1 E2:.5? C#2:.5?
           D2:1.5 A1:.5? -:.5 D2:.5 A2:.5? D2:.5? | C#2:1.5 G2:.5? F#1:1 F#2:.5? A#1:.5? | B1:1.5 F#2:.5? E2:1 B1:.5? D2:.5? | E2:1.5 B1:.5? A1:1 A2:.5? A1:.5?''',
    A2: '''G2:1.5 G2:.5? D2:.5 -:.5 A2:.5? G2:.5? | F#2:1.5 C#2:.5? E2:.5 F#2:.5 -:.5 F#2:.5? | E2:1 E3:.5? D3:.5? B2:.5 G2:.5 -:.5 E2:.5? | A1:1.5 E2:.5? A1:1 B1:.5? C#2:.5?
           D2:1.5 D2:.5? A2:.5 -:.5 F#2:.5? D2:.5? | C#2:1.5 G2:.5? F#2:1 E2:.5? C#2:.5? | B1:1.5 F#2:.5? E2:1 F#2:.5? G#2:.5? | E2:1.5 B1:.5? F2:1 C2:.5? A1:.5?''',
    B: '''Bb1:1.5 F2:.5? -:.5 Bb1:.5 D2:.5? Bb1:.5? | A1:1.5 E2:.5? -:.5 A1:.5 C2:.5? A1:.5? | G2:1.5 D2:.5? -:.5 G2:.5 F2:.5? D2:.5? | C2:1.5 G2:.5? C2:1 E2:.5? G2:.5?
          F2:1.5 C2:.5? -:.5 F2:.5 E2:.5? C2:.5? | D2:1.5 A2:.5? C3:.5 A2:.5 F2:.5? D2:.5? | E2:1.5 B1:.5? -:.5 E2:.5 G2:.5? B1:.5? | A1:1.5 E2:.5? A1:1 A2:.5? G2:.5?''',
    SOLO: 'E2:3 B1:1? | F#2:3 C#2:1? | G2:1.5 D2:.5? G2:1 A2:.5? G2:.5? | A1:1.5 E2:.5? A1:.5 C#2:.5 E2:.5 A2:.5',
    FINALE: '''G2:1.5 D2:.5? G2:.5 -:.5 B2:.5? G2:.5? | F#2:1.5 C#2:.5? -:.5 F#2:.5 A2:.5? F#2:.5? | E2:1 E2:.5? B2:.5? D3:.5 B2:.5 G2:.5? E2:.5? | A1:1.5 E2:.5? A1:1 B1:.5? C#2:.5?
               D2:1.5 A2:.5? D3:.5 A2:.5 -:.5 D2:.5? | C#2:1.5 G2:.5? F#2:1 E2:.5? C#2:.5? | B1:1.5 F#2:.5? E2:1 G#2:.5? B2:.5? | E2:1.5 B1:.5? A1:1 E2:.5? A2:.5?''',
    ENDE: 'G2:2.5 D2:.5? G2:1? | G2:2.5 D2:.5? Bb1:1? | D2:4',
}


def toene(text):
    """'C5:1!' -> (Versatz, Ton, Dauer, Betonung)"""
    t = 0
    for tok in text.replace('|', ' ').split():
        k = 1.15 if '!' in tok else .68 if '?' in tok else 1
        n, d = tok.rstrip('!?').split(':')
        if n != '-': yield t, n, float(d), k
        t += float(d)


def lied(s, beat, text, vel, inst='flute', stuetze='vibes', oktave=0):
    """Melodie mit Bandecho; lange Töne klingen in einer leisen zweiten Stimme (gleicher Ton oder Oktave) weiter."""
    for t, n, d, k in toene(text):
        s.note(inst, beat + t, n, vel * k, echo=.26 if d >= 1 else .14)
        m = MIDI(n) + oktave
        while m > 78: m -= 12
        while m < 54: m += 12
        s.note(stuetze, beat + t, m, vel * k * .5)
        if d >= 1.5:
            s.note(stuetze, beat + t + .5, m, vel * k * .34); s.note(stuetze, beat + t + 1, m, vel * k * .28)


def MIDI(n):
    stufe = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]]
    return stufe + n.count('#') - n[1:].count('b') + 12 * (int(n[-1]) + 1)


def bass(s, beat, text, vel):
    for t, n, d, k in toene(text):
        s.note('bass', beat + t, n, vel * k, dur=min(d, 1.5))
        if k >= 1 and d >= 1: s.note('guitar', beat + t, MIDI(n) + 12, vel * .5)  # trägt den Bass auf kleinen Boxen


def griffe(s, von, bis, vel, art):
    """Harfe legt die Akkorde, Vibraphon haucht die oberen Töne nach. art wechselt den Rhythmus."""
    for i, (b, d, c) in enumerate(h for h in harmonie() if von <= h[0] < bis):
        g = AKKORDE[c][0].split()
        s.chord('harp', b, g, vel, strum=.035)
        if art == 'ruhig':
            s.chord('vibes', b + .04, g[1:], vel * .7)
            if d == 4: s.chord('harp', b + 2, g[1:3], vel * .6, strum=.04); s.note('harp', b + 3, g[-1], vel * .55)
        elif art == 'wiege':
            s.chord('harp', b + 1.5, g[-2:], vel * .62)
            if d == 4:
                s.chord('harp', b + 2.5, g[:3], vel * .8, strum=.03)
                s.chord('vibes', b + (3.5 if i % 2 else 3), g[-2:], vel * .62)
        elif art == 'dicht':
            s.chord('vibes', b, g[1:], vel * .55)
            s.chord('harp', b + .75, g[-2:], vel * .5); s.chord('harp', b + 1.5, g[:3], vel * .75, strum=.03)
            if d == 4: s.chord('harp', b + 2.5, g, vel * .8, strum=.03); s.chord('vibes', b + 3.25, g[-2:], vel * .55)


def beat_(s, beat, kick, snare, hat, vel):
    """Ein Takt Schlagzeug; die Snare kommt absichtlich etwas zu spät."""
    s.drums(beat, 1, vel, kick=kick); s.drums(beat + .035, 1, vel * 1.15, snare=snare); s.drums(beat + .01, 1, vel * .72, hat=hat)


HAT, HAT2 = 'x.o.x.o.x.o.x.oo', 'x.o.xoo.x.o.x.o.'
GRUND = [('x.....o...x.....', '....X.......X..o', HAT), ('x.....x...o...o.', '....X..o....X...', HAT2),
         ('x.....o...x..o..', '....X.......X...', HAT), ('x..o..x...x.....', '....X..o.o..X..o', HAT2)]
FUELLE = ('x.....x...x.....', '....X..o.oo.XoxX', 'x.o.x.o.x...o...')


def regen(s, ende):
    """Leiser Regenteppich: alle 3/4 Schläge ein neuer, tief gestimmter Clip, jeweils vierfach überlappt."""
    b, i = 0, 0
    while b < ende + 3:
        v = .19 * min(1, (b + 1.5) / 7, max(.12, (ende + 4 - b) / 6))
        s.clip('ambient/weather/rain%d' % (i % 4 + 1), b, v, semis=-5 if (i // 4) % 2 else -6, pan=(-.7, .5, -.2, .75, .1)[i % 5], dur=2.2, fade=1.3, hall=.05)
        b += .75; i += 1


def funkeln(s, beat, text, vel=.3, inst='chime'):
    for t, n, d, k in toene(text): s.note(inst, beat + t, n, vel * k)


def build(s):
    s.gain('kick', .82); s.gain('snare', 1.6); s.gain('hat', 1.5)
    regen(s, ENDE + 9)

    s.section('Intro', INTRO)
    griffe(s, INTRO, A1, .50, 'ruhig')
    lied(s, INTRO + 2, 'A3:.5? D4:.5 E4:.5 F#4:.5!', .55, 'guitar', 'harp')
    lied(s, INTRO + 6, 'E4:.5 C#4:.5 B3:1', .5, 'guitar', 'harp')
    lied(s, INTRO + 9.5, 'B3:.5 D4:.5 E4:1.5!', .6, 'guitar', 'harp')
    funkeln(s, INTRO, '-:1.5 F#6:1 A6:3 -:.5 E6:1 C#6:3 B5:3 D6:1.5', .34)
    bass(s, INTRO, BASS[INTRO], .55)
    s.drums(INTRO + 8, 1, .5, hat='x...x...x...x.o.')
    beat_(s, INTRO + 12, 'x.........o.....', '............o.oX', HAT, .55)

    s.section('Thema A', A1)
    griffe(s, A1, A2, .42, 'wiege'); bass(s, A1, BASS[A1], .60)
    lied(s, A1, MEL_A, .84)
    lied(s, A1 + 6.5, '-:.5 E4:.5? C#4:.5', .62, 'guitar', 'harp')
    lied(s, A1 + 14.5, 'E4:.5 C#4:.5 Bb3:.5?', .66, 'guitar', 'harp')
    lied(s, A1 + 29.5, 'E4:.5 F#4:.5! C#4:.25? B3:.25? A3:.5 B3:.5?', .70, 'guitar', 'harp')
    for i in range(8): beat_(s, A1 + 4 * i, *(FUELLE if i == 7 else GRUND[i % 4]), .62)
    funkeln(s, A1, '-:3.5 A6:.5 -:7 F#6:1 -:7 E6:.5 A6:.5 -:7 F#6:.5', .28)

    s.section("Thema A'", A2)
    griffe(s, A2, B, .42, 'dicht'); bass(s, A2, BASS[A2], .62)
    lied(s, A2, MEL_A2, .86)
    # Gegenstimme der Gitarre: absteigende lange Noten unter der Flöte
    lied(s, A2, '''B3:2 A3:2? | -:3 A3:.5 C#4:.5 | G3:2 F#3:2? | -:3 E4:.5? C#4:.5 | F#3:2 A3:2? | -:3 E4:.5 D4:.5
                   | A3:2 G#3:2? | -:3.5 F4:.5''', .60, 'guitar', 'harp')
    for i in range(8): beat_(s, A2 + 4 * i, *(FUELLE if i == 7 else GRUND[(i + 1) % 4]), .66)
    funkeln(s, A2, '-:7 C#6:.5 E6:.5 -:7.5 A6:.5 -:7 F#6:.5 A6:.5 -:7 G6:.5 A6:.5', .30)

    s.section('Mittelteil', B)
    griffe(s, B, SOLO, .33, 'ruhig'); bass(s, B, BASS[B], .60)
    lied(s, B, MEL_B, .98, 'guitar', 'vibes', 12)
    lied(s, B + 7, 'E5:.25? G5:.25? B5:.5', .62)
    lied(s, B + 15, 'D5:.25? E5:.25? A5:.5', .62)
    lied(s, B + 23, 'C5:.25? E5:.25? G5:.5', .62)
    lied(s, B + 31, 'E5:.5 G5:.5?', .55)
    for i in range(8):  # Besen-Gefühl: Kreuzschlag statt voller Snare, ab Takt 5 dichter
        beat_(s, B + 4 * i, 'x.....o...o.....' if i < 4 else GRUND[i % 4][0], ('....x.......x...', '....x..o....x.o.')[i % 2] if i < 7 else '....x.....o.x.xo',
              'x...x.o.x...x.o.' if i < 4 else HAT, .56 if i < 4 else .62)
    funkeln(s, B, 'F6:4 E6:4 D6:4 E6:4 G6:4 F6:4 F#6:4 F#6:2 E6:2', .26)

    s.section('Solo', SOLO)
    griffe(s, SOLO, FINALE, .38, 'ruhig'); bass(s, SOLO, BASS[SOLO], .52)
    lied(s, SOLO, '''-:.5 E3:.25? G3:.25? B3:.5 D4:.5 E4:.5! D4:.25 B3:.25? D4:1 | C#4:.5 E4:.5! C#4:.25 B3:.25? A3:.5 B3:.5? C#4:.5 -:1''', .95, 'guitar', 'harp')
    lied(s, SOLO + 8, '-:.5 A5:.5! F#5:.25 E5:.25? D5:.5 E5:.5 F#5:.5 A5:1 | B5:1! A5:.5 F#5:.5? E5:1 -:1', .78)
    lied(s, SOLO + 8, 'D3:.5? G3:.5 B3:1 -:2 | -:2 G3:.5? Bb3:.5 C#4:.5 E4:.5', .62, 'guitar', 'harp')
    s.drums(SOLO, 2, .5, hat='....x.......x.o.')
    beat_(s, SOLO + 8, 'x.........o.....', '............o...', HAT, .52)
    beat_(s, SOLO + 12, 'x.....x...x...x.', '....o..o.oo.xoxX', HAT2, .62)
    funkeln(s, SOLO, '-:3 G6:.5 B6:.5 -:3 E6:.5 A6:.5 -:7 E6:.25 G6:.25 A6:.5', .30)

    s.section('Finale', FINALE)
    griffe(s, FINALE, ENDE, .46, 'dicht'); bass(s, FINALE, BASS[FINALE], .66)
    lied(s, FINALE, MEL_F, .92)
    # Unterstimme zur Flöte und Antworten der Gitarre
    lied(s, FINALE, '''-:1.5 D4:1 F#4:.5 D4:1 | -:3 E4:.5 C#4:.5 | -:1.5 B3:1 E4:.5 G3:1 | F#4:1.5 D4:.5 E4:1 C#4:.5 Bb3:.5?
                       | -:1.5 E4:1.5 F#4:1 | -:3 E4:.5 D4:.5? | -:1.5 F#4:1 D4:.5 B3:1 | -:1.5 B3:.5? C#4:.5 E4:.5 F#4:1''', .66, 'guitar', 'harp')
    for i in range(8): beat_(s, FINALE + 4 * i, *(FUELLE if i in (3, 7) else GRUND[i % 4]), .70)
    funkeln(s, FINALE, 'D6:.5? F#6:.5? A6:3 | -:3 E6:.5 A6:.5 | B6:4 | -:3 E6:.5 G6:.5 | A6:.5 F#6:3.5? | -:3 D6:.5 E6:.5 | F#6:4? | -:3 F#6:.5 A6:.5', .30)

    s.section('Ausklang', ENDE)
    s.tempo_at(ENDE + 4, 74); s.tempo_at(ENDE + 6, 66); s.tempo_at(ENDE + 7, 58)
    griffe(s, ENDE, ENDE + 8, .40, 'ruhig'); bass(s, ENDE, BASS[ENDE], .55)
    lied(s, ENDE, '-:.5 D5:.5 E5:.5 F#5:1.5! D5:1 | E5:1.5 D5:.5 Bb4:1 -:1', .74)
    beat_(s, ENDE, 'x.....o...o.....', '....x.......x...', 'x...x.o.x...x...', .54)
    s.drums(ENDE + 4, 1, .45, kick='x...............', hat='x...x...x.......')
    s.chord('harp', ENDE + 8, 'F#3 B3 E4 A4 D5 F#5'.split(), .50, strum=.14)
    s.chord('vibes', ENDE + 8, 'F#3 A3 E4'.split(), .34, strum=.05)
    lied(s, ENDE + 9, 'A4:2', .50)
    funkeln(s, ENDE + 9.25, 'E6:.5 F#6:.5? A6:1', .32)
