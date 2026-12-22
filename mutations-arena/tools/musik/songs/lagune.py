"""Lagune bei Sonnenuntergang: Bossa nova in A-Dur, der Mittelteil rückt ohne Vorwarnung nach F und dann nach As."""
META = dict(titel='Lagune bei Sonnenuntergang', stimmung='Bossa nova mit warmem Abendlicht', genre='Chill', icon='TROPICAL_FISH',
            song=dict(bpm=128, swing=.5, seed=23, reverb=.9, human=.006))

# Akkord: (Gitarrengriff, erlaubte Töne, Basston, Quinte)
AKKORDE = {
    'Amaj9': ('G#3 B3 C#4 E4', 'A B C# E F# G#', 'A1', 'E2'), 'A69': ('F#3 B3 C#4 E4', 'A B C# E F#', 'A1', 'E2'),
    'C#m7': ('G#3 B3 E4', 'C# E F# G# B', 'C#2', 'G#2'), 'Dmaj9': ('F#3 A3 C#4 E4', 'D E F# A B C#', 'D2', 'A2'),
    'G13': ('F3 A3 B3 D4', 'G A B C# D E F', 'G2', 'D2'), 'F#7b9': ('G3 A#3 C#4 E4', 'F# G A# C# D E', 'F#1', 'C#2'),
    'B13': ('D#3 A3 C#4 F#4', 'B C# D# F# G# A', 'B1', 'F#2'), 'Bm9': ('A3 C#4 D4 F#4', 'B C# D E F# A', 'B1', 'F#2'),
    'E9sus': ('F#3 A3 B3 D4', 'E F# G# A B C# D', 'E2', 'B1'), 'E7b9': ('F3 G#3 B3 D4', 'E F G# B D', 'E2', 'B1'),
    'E13': ('G#3 C#4 D4 F#4', 'E F# G# B C# D', 'E2', 'B1'), 'Fmaj9': ('G3 A3 C4 E4', 'F G A C D E', 'F2', 'C2'),
    'Dm9': ('F3 A3 C4 E4', 'D E F G A C', 'D2', 'A2'), 'Gm9': ('F3 Bb3 D4', 'G A Bb C D F', 'G2', 'D2'),
    'C13': ('E3 Bb3 D4', 'C D E G A Bb', 'C2', 'G2'), 'Abmaj9': ('G3 Bb3 C4 Eb4', 'Ab Bb C Eb F G', 'G#1', 'D#2'),
    'Fm9': ('Ab3 C4 Eb4', 'F G Ab Bb C Eb', 'F2', 'C2'), 'Bb13': ('D3 Ab3 C4 F4', 'Bb C D F G Ab', 'A#1', 'F2'),
    'D/E': ('F#3 A3 C#4 E4', 'D E F# A B C#', 'E2', 'E2'), 'C/E': ('G3 B3 D4 E4', 'C D E G A B', 'E2', 'E2'),
    'Bbmaj9': ('A3 C4 D4 F4', 'Bb C D F G A', 'A#1', 'F2'),
}
INTRO, A1, A2, B, SOLO, RUHE, F1, F2, ENDE = (4 * t for t in (0, 4, 12, 20, 28, 36, 40, 48, 56))
THEMA_H = 'Amaj9 C#m7 Dmaj9 G13 C#m7 F#7b9 B13 E9sus/E7b9'
SCHLUSS_H = 'Amaj9 C#m7 Dmaj9 G13 C#m7 F#7b9 Bm9/E13 A69'
ABLAUF = [(INTRO, 'Amaj9 Fmaj9 Amaj9 E9sus/E7b9'), (A1, THEMA_H), (A2, SCHLUSS_H), (B, 'Fmaj9 Dm9 Gm9 C13 Abmaj9 Fm9 Bb13 Bm9/E7b9'),
          (SOLO, THEMA_H), (RUHE, 'D/E C/E D/E E7b9'), (F1, THEMA_H), (F2, SCHLUSS_H), (ENDE, 'Fmaj9 Bbmaj9 Amaj9 Fmaj9 Bbmaj9 A69')]


def harmonie():
    """[(Schlag, Dauer, Akkord)] für das ganze Lied."""
    out = []
    for start, text in ABLAUF:
        for i, takt in enumerate(text.split()):
            teile = takt.split('/') if takt not in AKKORDE else [takt]
            for j, c in enumerate(teile): out.append((start + 4 * i + 4 / len(teile) * j, 4 / len(teile), c))
    return out


# Motiv: zwei Achtel Anlauf, großer Sprung nach oben, eine Stufe zurück – danach die kurze Antwort
MEL_A = '''-:.5 B4:.5 C#5:.5 G#5:1.5! F#5:1 | E5:1.5 C#5:.5 -:2 | -:.5 C#5:.5 D5:.5 A5:1.5! F#5:1 | E5:1.5 B4:.5 -:2
           -:.5 E5:.5 G#5:.5 B5:1! A5:.5? G#5:1 | G5:1.5! F#5:.5 E5:1 C#5:1 | -:.5 D#5:.5 F#5:.5 G#5:1.5! F#5:1 | F#5:.5 E5:1.5 -:2'''
MEL_A2 = '''-:.5 B4:.5 C#5:.5 G#5:1! A5:.5? G#5:.5 F#5:.5 | E5:1 G#5:.5 E5:.5 C#5:.5 B4:.5? -:1 | -:.5 C#5:.5 D5:.5 A5:1! B5:.5? A5:.5 E5:.5 | E5:1 F5:.5! E5:.5 B4:1 -:1
            -:.5 E5:.5 G#5:.5 B5:1.5! C#6:1 | A#5:1 G5:.5 F#5:.5 E5:1 -:1 | D5:1 F#5:.5 A5:.5! G#5:1 F#5:.5 E5:.5 | E5:1.5 C#5:.5 B4:1 -:1'''
MEL_B1 = 'A4:1.5! G4:.5 E5:2 | C5:1 D5:.5 C5:.5 A4:1.5 -:.5 | Bb4:1.5! A4:.5 F5:2 | E5:1 D5:.5 E5:.5 A4:1.5 -:.5'
MEL_B2 = 'C5:1.5! Bb4:.5 G5:2 | Eb5:1 F5:.5 Eb5:.5 C5:1.5 -:.5 | G5:1 F5:.5 G5:.5 D5:1.5 -:.5 | -:.5 D5:.5 F#5:.5 A5:.5! G#5:1 B5:.5 -:.5'
SOLO_V = '''-:1 E4:.5? G#4:.5 B4:.5 C#5:.5 E5:1! | C#5:.5 B4:.5 G#4:.5? E4:1.5 -:1 | -:.5 F#4:.5? A4:.5 C#5:.5 E5:1! C#5:.5 A4:.5? | B4:1.5 A4:.5 F4:.5 E4:.5? -:1
            G#4:.5 B4:.5 E5:.5 F#5:.5! E5:.5 B4:.5 G#4:1? | A#4:.5 C#5:.5 E5:.5! D5:.5 C#5:.5 A#4:.5? G4:.5 F#4:.5 | -:.5 F#4:.5? A4:.5 C#5:.5 D#5:1! C#5:.5 A4:.5? | B4:1 F#5:1! E5:.5 D5:.5? B4:1'''
MEL_F2 = '''-:.5 E5:.5 G#5:.5 C#6:1.5! B5:1 | G#5:1 B5:.5 G#5:.5 E5:1 -:1 | -:.5 F#5:.5 A5:.5 E6:1.5 C#6:1 | B5:1 A5:.5 F5:.5 E5:1 -:1
            -:.5 E5:.5 G#5:.5 B5:1! C#6:.5 B5:.5 G#5:.5 | A#5:1 G5:.5 F#5:.5 E5:1 -:1 | F#5:1 A5:.5 C#6:.5! B5:1 G#5:.5 F#5:.5 | E5:2 -:2'''


def MIDI(n):
    stufe = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[n[0]]
    return stufe + n.count('#') - n[1:].count('b') + 12 * (int(n[-1]) + 1)


def toene(text):
    """'C5:1!' -> (Versatz, Ton, Dauer, Betonung)"""
    t = 0
    for tok in text.replace('|', ' ').split():
        k = 1.14 if '!' in tok else .7 if '?' in tok else 1
        n, d = tok.rstrip('!?').split(':')
        if n != '-': yield t, n, float(d), k
        t += float(d)


def lied(s, beat, text, vel, inst='flute', stuetze='harp', st=.5):
    """Melodie; die zweite Stimme färbt den Anschlag und hält lange Töne mit leisen Achteln."""
    for t, n, d, k in toene(text):
        s.note(inst, beat + t, n, vel * k)
        m = MIDI(n) - (12 if inst == 'flute' else 0)
        s.note(stuetze, beat + t, m, vel * k * st)
        for j in range(1, int(min(d, 2) / .5)):  # Nachklang, jede Achtel leiser
            if (t + j * .5) % 4 == 3.5: continue  # Platz für den vorweggenommenen Akkord
            s.note(inst if j % 2 == 0 else stuetze, beat + t + j * .5, n if j % 2 == 0 else m, vel * k * (.42 - .06 * j))


def leise(s, inst, beat, text, vel):
    for t, n, d, k in toene(text): s.note(inst, beat + t, n, vel * k)


# Zweitaktige Bossa-Figuren der Gitarre (Schlag, Stärke); 3.5 nimmt den nächsten Akkord vorweg
FIGUREN = [([(0, 1), (1.5, .8), (3, .7)], [(1, .75), (2.5, .9), (3.5, .95)]),
           ([(.5, .8), (1.5, .9), (3, .7), (3.5, .9)], [(1, .8), (2, .6), (3.5, .95)]),
           ([(0, .95), (1, .6), (2.5, .9)], [(0, .7), (1.5, .9), (3, .65), (3.5, .95)])]


def gitarre(s, von, bis, vel, folge=(0, 1)):
    h = harmonie()
    akkord = lambda b: [c for a, d, c in h if a <= b][-1]
    for t in range((bis - von) // 4):
        b0 = von + 4 * t; fig = FIGUREN[folge[(t // 2) % len(folge)]][t % 2]
        for x, k in fig:
            b = b0 + x; c = akkord(b + .5 if x == 3.5 and b + .5 < bis else b)
            g = AKKORDE[c][0].split()
            s.chord('guitar', b, g if k > .65 else g[1:], vel * k, strum=.02)


def bass(s, von, bis, vel, lauf=()):
    """Grundton – Quinte mit Vorwegnahme auf der Vier-und; lauf: Takte mit chromatischem Übergang."""
    h = harmonie()
    for i, (b, d, c) in enumerate(h):
        if not von <= b < bis: continue
        g, q = MIDI(AKKORDE[c][2]), MIDI(AKKORDE[c][3])
        folge = h[i + 1] if i + 1 < len(h) and b + d < bis else None
        s.note('bass', b, g, vel * .95, dur=1.4); s.note('guitar', b, g + 12, vel * .42)
        if d == 4:
            s.note('bass', b + 1.5, q, vel * .6, dur=.5); s.note('bass', b + 2, q, vel * .85, dur=1)
            s.note('guitar', b + 2, q + 12, vel * .32)
        else: s.note('bass', b + 1.5, q, vel * .55, dur=.5)
        if folge and d == 4:
            z = MIDI(AKKORDE[folge[2]][2])
            von_oben = g > z or z - g <= 2; leiten = (b - von) // 4 in lauf
            if leiten: s.note('bass', b + 3, z + 2 if von_oben else z - 2, vel * .6, dur=.5)
            s.note('bass', b + 3.5, z if not leiten else z + 1 if von_oben else z - 1, vel * .62, dur=.45)


def schlagwerk(s, von, takte, vel, rim=True, kick=True, fuell=()):
    """Shaker aus dem Hut, Randschlag aus der hochgestimmten Snare, weiche Bassdrum."""
    for t in range(takte):
        b = von + 4 * t
        for i in range(8): s.note('hat', b + i * .5, None, vel * (.72 if i % 4 == 0 else .42 if i % 2 == 0 else .56))
        if t % 4 == 3: s.note('hat', b + 3.25, None, vel * .35); s.note('hat', b + 3.75, None, vel * .4)
        if kick:
            for x, k in ((0, .52), (1.5, .30), (2, .46), (3.5, .30)): s.note('kick', b + x, None, vel * k)
        if rim:
            for x in ((0, 1.5, 3) if t % 2 == 0 else (1, 2.5)): s.clip('note/snare', b + x, vel * .62, semis=7, pan=.3, hall=.15)
        if t in fuell:
            for x, k in ((2, .3), (2.5, .4), (2.75, .3), (3, .5), (3.25, .35), (3.5, .62)): s.note('snare', b + x, None, vel * k)


def build(s):
    s.gain('hat', 1.4)
    s.section('Intro', INTRO)
    gitarre(s, INTRO, A1, .55, (0,)); bass(s, INTRO + 8, A1, .55)
    s.note('bass', 0, 'A1', .55); s.note('bass', 4, 'F2', .5)
    schlagwerk(s, INTRO + 8, 2, .55, rim=False, kick=False, fuell=(1,))
    leise(s, 'harp', INTRO, '-:2 E4:.5 B4:.5 C#5:.5 E5:.5! | -:2 E4:.5 A4:.5 C5:.5 E5:.5! | -:2 G#4:.5 B4:.5 E5:.5 G#4:.5?', .62)
    leise(s, 'vibes', INTRO, '-:3 C#5:1 | -:3 C5:1 | -:3 C#5:1 | F#4:1 B4:1 G#4:1 D5:1', .46)
    leise(s, 'chime', INTRO, 'E6:4 | E6:4 | G#6:4', .32)

    s.section('Thema A', A1)
    gitarre(s, A1, A2, .48, (0, 1)); bass(s, A1, A2, .60, lauf=(5,))
    schlagwerk(s, A1, 8, .62, fuell=(7,))
    lied(s, A1, MEL_A, .80)
    # Vibraphon antwortet in den Pausen der Flöte
    leise(s, 'vibes', A1 + 4, '-:2 E5:.5 G#4:.5 B4:1!', .70)
    leise(s, 'vibes', A1 + 12, '-:2 F4:.5 A4:.5 B4:1!', .70)
    leise(s, 'vibes', A1 + 28, '-:1.5 B4:.5 D5:.5 F5:.5! D5:.5 B4:.5?', .70)

    s.section("Thema A'", A2)
    gitarre(s, A2, B, .48, (2, 1)); bass(s, A2, B, .62, lauf=(1, 5))
    schlagwerk(s, A2, 8, .66, fuell=(7,))
    lied(s, A2, MEL_A2, .83)
    # Harfe: ruhige Gegenstimme, die in Schritten fällt
    leise(s, 'harp', A2, 'E4:1.5 C#4:2.5? | B3:3 G#4:.5? B4:.5 | A3:1.5 F#4:2.5? | B3:3 D5:.5? B4:.5 | G#4:1.5 E4:2.5? | C#4:3 A#4:.5 C#5:.5 | A3:2 G#3:2', .62)
    leise(s, 'vibes', A2 + 28, '-:2 A4:.5 C#5:.5 E5:.5! C5:.5', .68)  # C5 kündigt F-Dur an
    leise(s, 'chime', A2, 'E6:8? A6:8? E6:12? E6:4', .32)

    s.section('Mittelteil', B)
    gitarre(s, B, SOLO, .42, (1, 0)); bass(s, B, SOLO, .58, lauf=(3,))
    schlagwerk(s, B, 4, .50, rim=False); schlagwerk(s, B + 16, 4, .60, fuell=(3,))
    lied(s, B, MEL_B1, .88, 'vibes', 'harp', .62)
    leise(s, 'flute', B + 7, 'E5:.5? G5:.5', .55); leise(s, 'flute', B + 15, 'G5:.5? Bb5:.5', .55)
    lied(s, B + 16, MEL_B2, .84)
    # Vibraphon in Sexten/Terzen unter der Flöte, Harfenläufe in die Taktwechsel
    leise(s, 'vibes', B + 16, 'Eb4:1.5 C4:.5 Bb4:2 | G4:1.5? F4:.5 Eb4:2? | D5:1 C5:.5 Bb4:.5 F4:2? | -:.5 B4:.5 D5:.5 F#5:.5 F5:1 D5:1', .56)
    for i, lauf in enumerate(('A3 C4 E4 G4', 'A3 C4 F4 A4', 'Bb3 D4 F4 A4', 'Bb3 C4 E4 G4', 'C4 Eb4 G4 Bb4', 'C4 Eb4 G4 C5', 'Ab3 D4 F4 C5')):
        s.chord('harp', B + 4 * i + 2, lauf.split(), .44, strum=.25)
    leise(s, 'chime', B, 'E6:8 F6:8 G6:8 G6:4', .28)

    s.section('Vibraphon-Solo', SOLO)
    gitarre(s, SOLO, RUHE, .46, (2, 0)); bass(s, SOLO, RUHE, .62, lauf=(1, 3, 5))
    schlagwerk(s, SOLO, 8, .64, fuell=(3, 7))
    lied(s, SOLO, SOLO_V, .95, 'vibes', 'harp', .45)
    leise(s, 'flute', SOLO, '-:7 E5:.5 G#5:.5! | F#5:1? -:6 G5:.5? F5:.5 | E5:1? -:14 | -:1 E5:.5? G#5:.5 B5:1? ', .52)

    s.section('Atempause', RUHE)
    gitarre(s, RUHE, F1, .56, (0,)); bass(s, RUHE, F1, .50)
    schlagwerk(s, RUHE, 4, .48, rim=True, kick=False, fuell=(3,))
    leise(s, 'harp', RUHE, '''F#4:.5? A4:.5 C#5:.5 E5:1.5! C#5:1? | G4:.5? B4:.5 D5:.5 E5:1.5! B4:1? | A4:.5? C#5:.5 E5:.5 F#5:1.5! E5:1?
                              | F4:.5? G#4:.5 B4:.5 D5:.5 F5:.5! D5:.5 B4:.5 G#4:.5''', .80)
    leise(s, 'flute', RUHE + 8, '-:2 A5:1.5? F#5:.5? | G#5:2 -:1 B4:.5 E5:.5', .58)
    leise(s, 'chime', RUHE, '-:1.5 A6:4 G6:4 A6:4 G#6:1', .32)

    s.section('Finale 1', F1)
    gitarre(s, F1, F2, .50, (0, 1)); bass(s, F1, F2, .66, lauf=(1, 5))
    schlagwerk(s, F1, 8, .70, fuell=(7,))
    lied(s, F1, MEL_A.replace('C#5:.5 -:2 | -:.5 C#5', 'C#5:.5 E5:.5? -:1.5 | -:.5 C#5'), .88)
    leise(s, 'vibes', F1, '''-:1.5 E5:1.5 C#5:1 | B4:1.5 G#4:.5 -:.5 B4:.5 E5:1! | -:1.5 F#5:1.5 C#5:1 | B4:1.5 F4:.5 A4:.5 B4:.5 E5:1!
                            | -:1.5 G#4:1.5 E5:1 | E5:1.5 C#5:.5 A#4:2? | -:1.5 D#5:1.5 C#5:1 | A4:2 F5:.5 D5:.5 B4:.5 G#4:.5''', .62)
    leise(s, 'harp', F1, 'C#4:3 E4:.5? G#4:.5 | -:3 C#4:.5? E4:.5 | F#4:3 A4:.5? C#5:.5 | -:3 B3:.5? D4:.5 | E4:3 G#4:.5? E4:.5 | C#4:3 E4:.5? F#4:.5 | D#4:4 | B3:2 G#3:2', .54)

    s.section('Finale 2', F2)
    gitarre(s, F2, ENDE, .52, (2, 1)); bass(s, F2, ENDE, .68, lauf=(1, 3, 5))
    schlagwerk(s, F2, 8, .72, fuell=(3,))
    lied(s, F2, MEL_F2, .88)
    leise(s, 'vibes', F2, '''-:1.5 E5:1.5 C#5:1 | B4:1 E5:.5 B4:.5 G#4:.5 B4:.5 E5:1! | -:1.5 C#5:1.5 E5:1 | D5:1 B4:.5 A4:.5 -:.5 D4:.5 B4:1!
                            | -:1.5 E5:1.5 B4:1 | C#5:1 A#4:.5 A#4:.5? -:.5 G4:.5 C#5:1! | D5:1 F#5:1 D5:1 C#5:1 | -:1 C#5:.5 B4:.5 A4:.5 F#4:.5 E4:1''', .64)
    # Leise Bläserkissen, nur kurze Tupfer
    for i, g in enumerate(('C#4 G#4', 'B3 G#4', 'C#4 F#4', 'A3 D4', 'B3 G#4', 'A#3 E4', 'B3 F#4')):
        s.chord('horn', F2 + 4 * i + (1.5 if i % 2 == 0 else 2.5), g, .40)
    leise(s, 'chime', F2, 'E6:4 -:3 E6:.5 F#6:.5 | A6:8 | E6:7 F#6:1 | A6:4', .30)

    s.section('Ausklang', ENDE)
    s.tempo_at(ENDE + 14, 118); s.tempo_at(ENDE + 16, 104); s.tempo_at(ENDE + 18, 88); s.tempo_at(ENDE + 19, 74)
    gitarre(s, ENDE, ENDE + 16, .46, (0, 2)); bass(s, ENDE, ENDE + 16, .56)
    schlagwerk(s, ENDE, 3, .56); schlagwerk(s, ENDE + 12, 1, .44, rim=False)
    lied(s, ENDE, '''-:.5 G4:.5 A4:.5 E5:1.5! C5:1 | D5:1.5 A4:.5 -:2 | -:.5 B4:.5 C#5:.5 G#5:1.5! E5:1 | E5:1 C5:.5 A4:.5 -:2 | -:.5 C5:.5 D5:.5 A5:1.5 F5:1''', .78)
    leise(s, 'vibes', ENDE + 4, '-:2 F4:.5 A4:.5 C5:1! | -:1.5 E4:1 G#4:.5 B4:1 | -:2 G4:.5 C5:.5 E5:1!', .62)
    s.chord('guitar', ENDE + 16, 'A3 C4 D4 F4'.split(), .42, strum=.05); s.note('bass', ENDE + 16, 'A#1', .52); s.note('bass', ENDE + 18, 'F2', .4)
    s.chord('harp', ENDE + 16, 'D4 F4 A4 C5'.split(), .42, strum=.5)
    s.note('bass', ENDE + 20, 'A1', .55); s.note('guitar', ENDE + 20, 'A2', .4)
    s.chord('guitar', ENDE + 20, 'E3 F#3 B3 C#4 E4'.split(), .48, strum=.09)
    s.chord('harp', ENDE + 20.5, 'C#4 E4 F#4 B4 E5'.split(), .46, strum=.13)
    lied(s, ENDE + 20, 'E5:2', .58)
    s.chord('vibes', ENDE + 22, 'B4 E5'.split(), .34, strum=.1)
    leise(s, 'chime', ENDE + 21.5, 'E6:.5 A6:.5 B6:1', .30)
