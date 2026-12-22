"""Letzte Herzen – ein einsames Harfenmotiv wächst zum Trompeten-Refrain und kehrt am Ende still zurück.
Schwebt zwischen h-Moll und D-Dur, 116 bpm im halben Zeitgefühl."""
META = dict(titel='Letzte Herzen', stimmung='Zerbrechlich, hoffnungsvoll, groß', genre='Episch', icon='TOTEM_OF_UNDYING',
            song=dict(bpm=116, seed=73, reverb=1.25, human=.006, room=2.1))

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


# ---- Harmonie: Bass (Kontralage) und eine von Hand gesetzte Mittellage mit kleinen Bewegungen
AKK = {'G': ('G1', 'B3 D4 A4'), 'G9': ('G1', 'A3 B3 D4'), 'D/F#': ('F#1', 'A3 D4 F#4'), 'Bm': ('B1', 'B3 D4 F#4'), 'A': ('A1', 'A3 C#4 E4'),
       'Asus': ('A1', 'A3 D4 E4'), 'Em7': ('E2', 'G3 B3 D4'), 'D': ('D2', 'A3 D4 F#4'), 'D/A': ('A1', 'A3 D4 F#4'), 'F#m/A': ('A1', 'A3 C#4 F#4'),
       'Bm/D': ('D2', 'B3 D4 F#4'), 'C': ('C2', 'G3 C4 E4'), 'Gm': ('G1', 'G3 Bb3 D4'), 'Gm6': ('G1', 'Bb3 D4 E4'), 'A/G': ('G1', 'A3 C#4 E4')}


def bass(n): return hoehe(AKK[n][0])


def lage(n): return [hoehe(x) for x in AKK[n][1].split()]


def quinte(n):
    """Zweiter Basston: Quinte (oder nächster Akkordton) über dem Bass."""
    g = bass(n); ton = {(x - g) % 12 for x in lage(n)}
    return g + next(k for k in (7, 5, 8, 3, 4, 9) if k in ton)


def herz(s, beat, vel):
    """Herzschlag: zwei weiche, tiefe Schläge aus dem echten Wächter-Herz."""
    s.clip('mob/warden/heartbeat_1', max(0, beat - .05), vel, 0, dur=1.2, hall=.25); s.clip('mob/warden/heartbeat_1', beat + .5, vel * .66, 2, dur=.9, hall=.25)


# ---- Themen
MOTIV = ['F#4:1.5 B4:1 A4:1.5', 'F#4:3 -:1', 'F#4:1.5 B4:1 D5:1.5', 'C#5:3 -:1', 'B4:1.5 D5:1 E5:1.5', 'D5:1.5 A4:1 F#4:1.5', 'G4:1.5 B4:1 D5:1.5', 'C#5:1.5 B4:.5 A4:2']
HARM_M = ['G9', 'D/F#', 'Bm', 'A', 'G9', 'D/F#', 'Em7', 'A']
STROPHE = ['D5:.5 C#5:.5 B4:1 F#4:2', 'C#5:.5 B4:.5 A4:1 -:.5 F#4:.5 A4:1', 'B4:.5 A4:.5 B4:1 D5:2', 'A4:2.5 -:1.5',
           'G4:.5 A4:.5 B4:1 E5:2', 'D5:.5 C#5:.5 B4:1 F#4:1.5 -:.5', 'E5:1 D5:.5 C5:.5 G4:2', 'A4:1 B4:.5 C#5:.5 E5:2']
HARM_S = ['Bm', 'F#m/A', 'G9', 'D/F#', 'Em7', 'Bm/D', 'C', 'A']
REFRAIN = ['B4:1.5 D5:1 F#5:1.5!', 'E5:2.5 C#5:.5 E5:1', 'D5:1.5 C#5:1 B4:1.5', 'A4:2.5 -:.5 F#4:.5 A4:.5',
           'B4:1.5 D5:1 F#5:1.5!', 'E5:2! F#5:.5 E5:.5 C#5:1', 'D5:1 E5:.5 D5:.5 B4:2', 'C#5:2.5 -:1.5']
HARM_R = ['G', 'A', 'Bm', 'D/F#', 'G', 'A', 'Em7', 'A']
REFRAIN2 = ['B4:1.5 D5:1 F#5:1.5!', 'E5:1.5 D5:.5 C#5:1 E5:1', 'D5:1.5 C#5:.5 D5:.5 B4:1.5', 'A4:2 F#4:.5 A4:.5 B4:.5 C#5:.5',
            'D5:1.5 B4:.5 D5:.5 F#5:1.5!', 'E5:2! F#5:.5 E5:.5 C#5:1', 'D5:1.5 E5:1 C#5:1.5', 'D5:3! -:1']
HARM_R2 = ['G', 'A', 'Bm', 'D/F#', 'G', 'A', 'Asus', 'D']
# Gegenstimmen in Posaune/Gitarre: bewegen sich, wenn die Melodie hält
GEGEN = ['D3:2 G3:1 B3:1', 'C#4:1 A3:1 E3:1 A3:1', 'F#3:2 B3:1 D4:1', 'F#3:1 A3:1 D4:2', 'B3:2 A3:1 G3:1', 'A3:1 C#4:1 E4:2', 'B3:1.5 G3:1 E3:1.5', 'E3:1 A3:1 C#4:1 E4:1']
GEGEN2 = GEGEN[:6] + ['D4:2 C#4:1 E4:1', 'F#4:1 E4:.5 D4:.5 A3:1 F#3:1']


def einsam(s, t0):
    s.section('Motiv', t0 * 4)
    for i in range(8):
        b = (t0 + i) * 4; v = [.72, .66, .74, .72, .78, .72, .74, .72][i]
        for x, h, d, a in toene(MOTIV[i]): s.note('harp', b + x, h, v * a, echo=.24 if d >= 1.5 else 0)
        l = lage(HARM_M[i])
        # linke Hand: erst nur ein Ton, dann gebrochene Dezimen
        s.note('guitar', b, bass(HARM_M[i]) + 12, .52)
        for x, k in (((2, 1),) if i < 2 else ((.5, 0), (2, 1), (3, 0)) if i < 5 else ((.5, 0), (1, 1), (2, 0), (3, 1))): s.note('harp', b + x, l[k] if l[k] >= 54 else l[k] + 12, .38)
    for i, n in ((3, 'E6'), (7, 'C#6')): s.note('bell', (t0 + i) * 4 + 2, n, .28); s.note('chime', (t0 + i) * 4 + 2.5, n, .2)
    singe(s, (t0 + 7) * 4, '-:2 E4:.5 A4:.5 C#5:.5 E5:.5', [('vibes', 0, 1)], .30)


def puls(s, t0):
    s.section('Herzschlag', t0 * 4)
    mel = MOTIV[:3] + ['C#5:2 B4:.5 C#5:.5 E5:1'] + ['B4:1.5 D5:1 E5:1.5', 'F#5:1 E5:.5 D5:.5 A4:2', 'G4:1 A4:.5 B4:.5 D5:2', 'C#5:1.5 D5:.5 E5:2']
    for i in range(8):
        b = (t0 + i) * 4; v = .72 + .012 * i; n = HARM_M[i]; l = lage(n)
        singe(s, b, mel[i], [('harp', 0, 1), ('vibes', 0, .5)], v, [('vibes', 0, .4), ('harp', 0, .34)])
        # Gitarrenpuls in Achteln, Akzent wandert 3+3+2
        zug = [l[0], l[1], l[2], l[1], l[0], l[2], l[1], l[2]] if i % 2 == 0 else [l[0], l[2], l[1], l[0], l[2], l[1], l[0], l[1]]
        for k, h in enumerate(zug): s.note('guitar', b + k * .5, h if h <= 66 else h - 12, (.46 if k in (0, 3, 6) else .32) + .008 * i)
        s.note('bass', b, bass(n), .60)
        if i >= 2: s.note('bass', b + 2.5, quinte(n), .42)
        herz(s, b, .25 + .01 * i)
        if i >= 4: herz(s, b + 2, .16 + .012 * i); s.drums(b, 1, .34, hat='..x...x...x...xo')
    singe(s, (t0 + 1) * 4, '-:1.5 A4:.5 D5:.5 F#5:1.5', [('flute', 0, 1)], .42, [('flute', 0, .5)])
    singe(s, (t0 + 4) * 4, 'D5:2 B4:2 | A4:2 D5:1 F#5:1 | E5:2 B4:2 | A4:2 C#5:.5 E5:.5 A5:1', [('flute', 0, 1)], .42, [('flute', 0, .55)])


def strophe(s, t0):
    s.section('Strophe', t0 * 4)
    for i in range(8):
        b = (t0 + i) * 4; v = [.70, .68, .70, .66, .72, .72, .76, .80][i]; n = HARM_S[i]; l = lage(n); g = bass(n)
        singe(s, b, STROPHE[i], [('vibes', 0, 1), ('harp', 0, .9), ('horn', 0, .4 if i < 4 else .6)], v + .06, [('harp', 0, .42), ('vibes', 0, .4)])
        for x, k, w in ((0, 0, .72), (1.5, 0, .5), (2.5, 1, .56), (3.5, 0, .44)): s.note('bass', b + x, quinte(n) if k else g, w)
        for k in range(8):
            h = [l[0], l[2], l[1], l[2], l[0], l[1], l[2], l[1]][k] if i % 2 else [l[0], l[1], l[2], l[1], l[2], l[1], l[0], l[2]][k]
            s.note('guitar', b + k * .5, h, .44 if k in (0, 3, 6) else .32)
        s.note('guitar', b, g + 12, .5)
        s.drums(b, 1, .50, kick=['x.....o.....x...', 'x.....o...x.....', 'x.....o.....x.o.', 'x.....x...x...x.'][i % 4],
                snare=['........x.......', '........x.....o.', '........x..o....', '........x...o.oo'][i % 4], hat='x.o.x.o.x.o.x.oo' if i % 2 else 'x.o.x.o.x.o.x.o.')
    singe(s, (t0 + 3) * 4, '-:1 D5:.5 E5:.5 F#5:1 A5:1', [('flute', 0, 1)], .46)
    singe(s, (t0 + 4) * 4, 'B4:2 G4:2 | F#4:2 B4:1 D5:1 | G4:2 C5:2 | C#5:2 -:2', [('trombone', -1, 1), ('horn', -1, .5)], .46, [('trombone', -1, .5)])
    b = (t0 + 7) * 4
    s.roll('snare', b + 2, 2, v0=.12, v1=.55, step=.125)
    singe(s, b, '-:2 A4:.25 B4:.25 C#5:.25 E5:.25 A5:.25 E5:.25 C#5:.25 A4:.25', [('flute', 0, 1)], .42)
    herz(s, b + 2, .22); herz(s, b + 3, .32)


def treiben(s, b, i, vel, voll):
    """Treibendes Schlagzeug: halbes Zeitgefühl (Schlag 3), darunter laufende Kicks; voll = letzter Refrain."""
    kick = ['x..o..x...x.o...', 'x..o..x...x..ox.', 'x..o..x.o.x.....', 'x..o..x...x.x.x.'][i % 4]
    sn = ['....o...X....o..', '....o...X..o..o.', '..o.....X....o..', '....o...X..ox.xx'][i % 4]
    if voll: kick = ['x.x...x.x.x.o...', 'x.x...x...x.x.x.', 'x.x.o.x.x.x.....', 'x.x...x.x.xxx.x.'][i % 4]; sn = ['....x...X..o.x..', '....x...X.oo..xo', '..o.x...X..o.x..', '....x.ooX..xxxxx'][i % 4]
    s.drums(b, 1, vel, kick=kick, snare=sn, hat='X.o.x.o.X.o.x.oo' if i % 2 else 'X.o.x.o.X.oox.o.')
    s.clip('mob/warden/heartbeat_1', b - .05, vel * .55, 0, dur=1.2, hall=.3); s.clip('mob/warden/heartbeat_1', b + 1.95, vel * .45, 3, dur=.9, hall=.3)


def refrain(s, t0, mel, harm, gegen, voll):
    s.section('Refrain' if not voll else 'Letzter Refrain', t0 * 4)
    zweite = ['G4:1.5 B4:1 D5:1.5', 'C#5:2.5 A4:.5 C#5:1', 'B4:1.5 A4:1 F#4:1.5', 'F#4:2.5 -:1.5', 'G4:1.5 B4:1 D5:1.5', 'C#5:2 D5:.5 C#5:.5 A4:1', 'B4:1 B4:.5 B4:.5 G4:2', 'E4:2.5 -:1.5']
    if voll: zweite = ['G4:1.5 B4:1 D5:1.5', 'C#5:1.5 B4:.5 A4:1 C#5:1', 'B4:1.5 A4:.5 B4:.5 F#4:1.5', 'F#4:2 D4:.5 F#4:.5 G4:.5 A4:.5', 'B4:1.5 G4:.5 B4:.5 D5:1.5', 'C#5:2 D5:.5 C#5:.5 A4:1', 'A4:1.5 B4:1 A4:1.5', 'A4:3 -:1']
    p = 1.0 if voll else .88
    for i in range(8):
        b = (t0 + i) * 4; v = [.90, .88, .88, .82, .94, .96, .90, .90][i] * p; n = harm[i]; l = lage(n); g = bass(n)
        singe(s, b, mel[i], [('trumpet', 0, 1), ('flute', 0, .8), ('harp', 0, .7)] + ([('flute', 1, .4)] if voll else []), v,
              [('flute', 0, .5), ('trumpet', 0, .45), ('harp', 0, .5), ('horn', 0, .5)])
        singe(s, b, zweite[i], [('horn', 0, .62), ('trumpet', 0, .5 if voll else .3)], v)
        singe(s, b, gegen[i], [('trombone', 0, 1), ('guitar', 0, .7)], .66 * p + (.08 if voll else 0), [('trombone', 0, .45)])
        # laufender Bass in Achteln, Gitarre eine Oktave höher für kleine Lautsprecher
        gang = [g, g, quinte(n), g, g + 12 if g + 12 <= 54 else g, quinte(n), g, quinte(n)]
        for k, h in enumerate(gang): s.note('bass', b + k * .5, h, (.78 if k in (0, 3, 6) else .56) * p)
        for k in (0, 3, 6): s.note('guitar', b + k * .5, gang[k] + 12, .56 * p)
        # Harfen-/Gitarrenfiguration
        for k in range(16 if voll else 8):
            x = k * (.25 if voll else .5)
            if n == 'Asus' and x >= 2: l = lage('A')  # Vorhalt löst sich zur Taktmitte
            h = [l[0], l[1], l[2], l[1]][k % 4]
            s.note('harp' if voll else 'vibes', b + x, h, (.42 if k % 4 == 0 else .32) * p)
        treiben(s, b, i, .62 * p, voll)
        if i in (0, 4): s.note('bell', b, 'D6', .36); s.note('chime', b, 'B6', .24)
    b = (t0 + 3) * 4
    if not voll: singe(s, b, '-:1 D5:.5 F#5:.5 A5:1 F#5:.5 A5:.5', [('flute', 0, 1), ('harp', -1, .7)], .46)


def nachspiel(s, t0):
    """Der Refrain läuft instrumental aus: Motiv in Posaune, Trompeten rufen von oben."""
    s.section('Nachspiel', t0 * 4)
    harm = ['Bm', 'G9', 'D/A', 'A']
    unten = ['F#3:1.5 B3:1 D4:1.5', 'D4:1 B3:3', 'F#3:1.5 A3:1 D4:1.5', 'C#4:1.5 B3:.5 A3:2']
    oben = ['-:2 F#4:.5 B4:.5 D5:1!', '-:1 D5:.5 C#5:.5 B4:2', '-:2 A4:.5 D5:.5 F#5:1!', 'E5:3! -:1']
    for i in range(4):
        b = (t0 + i) * 4; n = harm[i]; l = lage(n); g = bass(n); p = [1, .95, .92, .8][i]
        singe(s, b, unten[i], [('trombone', 0, 1), ('horn', 0, .5), ('harp', 1, .7)], .84 * p, [('trombone', 0, .5), ('harp', 1, .4)])
        singe(s, b, oben[i], [('trumpet', 0, 1), ('flute', 0, .8)], .74 * p, [('flute', 0, .5), ('horn', 0, .5)])
        for k in range(8): s.note('guitar', b + k * .5, [l[0], l[1], l[2], l[1]][k % 4], .46 * p); s.note('bass', b + k * .5, quinte(n) if k in (3, 7) else g, (.72 if k in (0, 3, 6) else .5) * p)
        if i < 3: treiben(s, b, i, .54 * p, False)
        else: herz(s, b, .4); herz(s, b + 2, .28); s.drums(b, 1, .4, kick='x...............', snare='........x.......')


def zerbrechlich(s, t0):
    s.section('Zerbrechlich', t0 * 4)
    mel = ['B4:1.5 D5:1 F#5:1.5', 'D5:1.5 Bb4:2.5', 'A4:1.5 D5:1 E5:1.5', 'F#5:1.5 D5:2.5', 'E5:1.5 D5:1 B4:1.5', 'Bb4:1.5 D5:1 E5:1.5']
    harm = ['G9', 'Gm', 'D/F#', 'Bm', 'Em7', 'Gm6']
    glanz = [('D6', 'A6'), ('Bb5', 'D6'), ('F#6', 'A6'), ('B5', 'F#6'), ('G6', 'B6'), ('Bb5', 'E6')]
    for i in range(6):
        b = (t0 + i) * 4; v = .56 + .018 * i; l = lage(harm[i]); g = bass(harm[i])
        for x, h, d, a in toene(mel[i]):
            s.note('flute', b + x, h, v, echo=.26 if d >= 2 else 0); s.note('harp', b + x, h, v * .62)
            if d >= 1.5: s.note('flute', b + x + .5, h, v * .5); s.note('vibes', b + x + 1, h, v * .42)
        s.note('guitar', b, g + 12, .44); s.note('bass', b, g, .40)
        for x, k in ((.5, 0), (1, 1), (2, 2), (3, 1)) if i % 2 == 0 else ((.5, 1), (1.5, 2), (2.5, 0), (3.5, 1)): s.note('guitar', b + x, l[k], .32)
        s.note('bell', b + 3, glanz[i][0], .28); s.note('chime', b + 3.5, glanz[i][1], .22)
        if i >= 2: herz(s, b, .20 + .02 * i)
    b = (t0 + 6) * 4; s.section('Anlauf', b)
    singe(s, b, 'F#5:1.5 E5:.5 D5:2 | E5:1 A4:.5 C#5:.5 E5:1.5 -:.5', [('flute', 0, 1), ('harp', 0, .7), ('trumpet', 0, .55)], .72, [('flute', 0, .5), ('horn', 0, .5)])
    singe(s, b, 'A3:2 F#3:1 A3:1 | C#4:2 E4:1.5 -:.5', [('trombone', 0, 1), ('horn', 0, .5)], .60, [('trombone', 0, .5)])
    for k in range(15):
        l = lage('D/A' if k < 8 else 'A'); v = .36 + .026 * k
        s.note('bass', b + k * .5, 33, v); s.note('guitar', b + k * .5, [45, 52 if k >= 8 else 50][k % 2], v * .9)
        s.note('harp', b + k * .5, l[[0, 1, 2, 1][k % 4]], v * .8); s.note('kick', b + k * .5, None, v * .75)
    s.roll('snare', b + 3, 4.5, v0=.08, v1=.72, step=.125)
    for k in range(4): herz(s, b + k * 2, .26 + .06 * k)


def ausklang(s, t0):
    s.section('Loslassen', t0 * 4)
    mel = ['B4:1.5 D5:1 F#5:1.5!', 'E5:2.5 D5:.5 C#5:1', 'D5:1.5 E5:1 F#5:1.5!', 'D5:1.5 Bb4:2.5']
    unter = ['G4:1.5 B4:1 D5:1.5', 'C#5:2.5 B4:.5 A4:1', 'B4:1.5 B4:1 D5:1.5', 'Bb4:1.5 G4:2.5']
    gegen = ['B3:1 A3:1 G3:1 B3:1', 'A3:1 C#4:1 E4:2', 'F#4:1 D4:1 B3:2', 'G3:4']
    harm = ['G', 'A/G', 'Bm', 'Gm']
    for i in range(4):
        b = (t0 + i) * 4; n = harm[i]; l = lage(n); g = bass(n); v = [.96, .94, .96, .72][i]; p = [1, .96, 1, .6][i]
        singe(s, b, mel[i], [('trumpet', 0, 1), ('flute', 0, .8), ('harp', 0, .7), ('flute', 1, .4)], v, [('flute', 0, .6), ('horn', 0, .5), ('harp', 0, .5)])
        singe(s, b, unter[i], [('horn', 0, .6), ('trumpet', 0, .45)], v)
        singe(s, b, gegen[i], [('trombone', 0, 1), ('guitar', 0, .7)], .74 * p, [('trombone', 0, .45)])
        for k in range(16 if i < 3 else 8): s.note('harp', b + k * (.25 if i < 3 else .5), [l[0], l[1], l[2], l[1]][k % 4], (.42 if k % 4 == 0 else .32) * (1 if i < 3 else 1 - .06 * k))
        for k in range(8 if i < 3 else 1): s.note('bass', b + k * .5, quinte(n) if k in (2, 5, 7) else g, .74 if k in (0, 3, 6) else .54); s.note('guitar', b + k * .5, (quinte(n) if k in (2, 5, 7) else g) + 12, .46)
        if i < 3: treiben(s, b, [0, 1, 2][i], .60, True)
        else: s.drums(b, 1, .5, kick='x...............'); herz(s, b, .42)
    s.note('bell', t0 * 4, 'D6', .36)


def heimkehr(s, t0):
    """Das erste Motiv, wieder allein. Diesmal endet es in D-Dur."""
    e = t0 * 4; s.section('Heimkehr', e)
    mel = ['F#4:1.5 B4:1 A4:1.5', 'F#4:3 -:1', 'E4:1.5 A4:1 C#5:1.5', 'D5:4']
    harm = ['G9', 'D/F#', 'A', 'D']
    for i in range(4):
        b = e + i * 4; v = [.72, .64, .66, .68][i]
        for x, h, d, _ in toene(mel[i]): s.note('harp', b + x, h, v, echo=.26 if d >= 1.5 else 0)
        s.note('guitar', b, bass(harm[i]) + 12, .52)
        if i < 3: herz(s, b, .27 - .05 * i)
    for b, n, w in ((e + 2, 'B3', .3), (e + 6, 'A3', .3), (e + 6.5, 'D4', .26), (e + 9.5, 'E4', .24)): s.note('harp', b, n, w)
    singe(s, e + 4, '-:1.5 A4:.5 D5:.5 F#5:1.5', [('flute', 0, 1)], .36, [('flute', 0, .5)])
    f = e + 12
    s.note('bass', f, 'D2', .5)
    for k, n in enumerate(('A3', 'D4', 'F#4', 'A4')): s.note('harp', f + .5 + k * .5, n, .40 - .02 * k); s.note('guitar', f + .5 + k * .5, hoehe(n) - 12, .28)
    s.note('harp', f + 2.5, 'E5', .36); s.note('harp', f + 3, 'F#5', .40); s.note('vibes', f + 3, 'F#5', .26)
    s.note('bell', f + 3.5, 'A6', .26); s.note('chime', f + 4, 'D7', .2)
    herz(s, f + 4, .2)
    s.tempo_at(e - 2, 104); s.tempo_at(e, 100); s.tempo_at(e + 8, 88); s.tempo_at(f - 1, 74); s.tempo_at(f, 70)


def build(s):
    s.gain('snare', 1.8); s.gain('hat', 1.3); s.gain('kick', .75); s.gain('bass', .60); s.gain('trumpet', 1.45); s.gain('trombone', 1.3); s.gain('guitar', 1.1)
    einsam(s, 0); puls(s, 8); strophe(s, 16); refrain(s, 24, REFRAIN, HARM_R, GEGEN, False); nachspiel(s, 32)
    zerbrechlich(s, 36); refrain(s, 44, REFRAIN2, HARM_R2, GEGEN2, True); ausklang(s, 52); heimkehr(s, 56)
