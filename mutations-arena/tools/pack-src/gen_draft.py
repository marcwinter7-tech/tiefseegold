"""Draft-Menü (DRAFT-DESIGN.md, Prototyp draft-variante-a.dc.html) als Menütitel-Glyphen."""
import math

import numpy as np

import px
import style as S
from px import hexc

# ---- Geometrie (GUI-Pixel, Ursprung = linke obere Ecke der 6-Reihen-Kiste 176x222) ----
BG_X, BG_Y, BG_W, BG_H = -10, -12, 196, 142   # Fenster mit den Karten
TX_X, TX_Y, TX_W, TX_H = -64, 123, 304, 103   # breites Textfeld darunter (passt in 320 GUI-Pixel)
CARD_X = [9, 63, 117]          # Karte i über Spalten 3i..3i+2 (Slots x 7+54i .. 61+54i)
CARD_Y, CARD_W, CARD_H = 12, 50, 94
PAD = 3                        # Glyph-Rand um die Karte (Leuchten), alle Karten-Glyphen 56x100 ab card_x-3
BW = 2                         # Rahmenbreite
ART = (2, 2, 46, 51)           # Bildfeld (lokal), echtes Item im Slot Reihe 1 / mittlere Spalte -> lokal x 17..33, y 24..40
NAME_Y = (56, 65)              # Oberkanten der zwei Namenszeilen (lokal)
NAME_MID_Y = 61                # Name in einer Zeile
NAME_SMALL_Y = (58, 65)        # zwei Zeilen in halber Größe
KIND_Y = 80                    # „Aktiv · 35 s“ in halber Größe
BTN = (4, 78, 42, 12)
BAND_Y = 5
HEAD_Y = -4                    # Kopfzeile
TIMER = (3, 7, 170, 2)         # schmale Zeitleiste über die ganze Breite
TIMER_STEPS = 34
REROLL = (7, 108, 72, 14)
STATUS_Y = 111
ROW_Y = [128, 159, 190]        # Textzeilen je Karte
ROW_H = 30
TEXT_X = TX_X + 12
TEXT_W = TX_W - 22
GLOW = 14


def _border(c, tier, frame, x, y, w, h):
    f = S.FRAME[tier]
    bw = BW
    if 'ring' in f:
        px.rect(c, x, y, w, h, hexc(f['base']))
        ring = px.conic(w, h, S.ring_stops(f['ring'], 2), rot=frame * 0.125)
        m = np.zeros((h, w, 1))
        m[:bw, :] = m[-bw:, :] = 1
        m[:, :bw] = m[:, -bw:] = 1
        ring[..., 3:4] *= m
        px.over(c, ring, x, y)
    else:
        px.gradient_box(c, x, y, w, h, S.stops(f['stops']), 135)
    # Pixel-Fase außen
    px.chamfer(c, x, y, w, h, 1)
    return bw


def card_front(font, tier, frame=0):
    f = S.FRAME[tier]
    col = S.RAR_COL[tier]
    W, H = CARD_W + 2 * PAD, CARD_H + 2 * PAD
    c = px.canvas(W, H)
    if tier >= 2:
        px.over(c, px.glow_around(W, H, (PAD, PAD, CARD_W, CARD_H), col, PAD + 0.5, 0.35 + 0.1 * tier, 3))
    bw = _border(c, tier, frame, PAD, PAD, CARD_W, CARD_H)
    ix, iy, iw, ih = PAD + bw, PAD + bw, CARD_W - 2 * bw, CARD_H - 2 * bw
    px.rect(c, ix, iy, iw, ih, hexc(f['inner']))
    # Bildfeld mit radialem Leuchten über die ganze Breite, darunter eine Trennlinie
    ax, ay, aw, ah = ART
    px.rect(c, PAD + ax, PAD + ay + ah - 1, aw, 1, hexc(f['line']))
    c1, c2 = hexc(f['art'][0]), hexc(f['art'][1])
    r = math.hypot(aw / 2, ah * 0.55) * 0.8
    art = px.radial(aw, ah - 1, aw / 2, 30.0, r, c1, c2, steps=9)
    px.over(c, art, PAD + ax, PAD + ay)
    if tier >= 4:
        # Lichtschimmer (105°), wandert über die 4 Animationsbilder
        pos = [0.2, 0.45, 0.7, 0.95][frame % 4]
        sw = np.zeros((ah - 2, aw - 2, 4))
        sw[..., :3] = 1.0
        X, Y = np.mgrid[0:ah - 2, 0:aw - 2][1] + 0.5, np.mgrid[0:ah - 2, 0:aw - 2][0] + 0.5
        d = (X - Y * math.tan(math.radians(15))) / (aw - 2) - pos + 0.25
        sw[..., 3] = px.quant(np.clip(1 - np.abs(d) / 0.09, 0, 1), 3) * 0.13
        px.over(c, sw, PAD + ax + 1, PAD + ay + 1)
    if tier == 3:
        px.outline(c, PAD + ax, PAD + ay, aw, ah - 1, (col[0], col[1], col[2], 0.3))
    if tier == 6:
        _cursed_deco(c, frame)
    if tier == 7:
        _secret_deco(c, frame)
    return c


PIPW = {6: 23, 7: 29, 8: 29, 9: 29, 10: 23}


def _cursed_deco(c, frame):
    """Verflucht: giftgrüne Tropfen an der Oberkante, Risse im Bildfeld (pulsieren über die 4 Bilder)."""
    g = hexc('#8BFF3A')
    dk = hexc('#2E5E12')
    rnd = np.random.RandomState(66)
    drips = [(int(rnd.rand() * (CARD_W - 12)) + 6, 2 + int(rnd.rand() * 5)) for _ in range(6)]
    for i, (x, ln) in enumerate(drips):
        ln2 = ln + (frame + i) % 3
        for k in range(ln2):
            px.put(c, PAD + x, PAD + 4 + k, g if k < ln2 - 1 else dk)
    # Risse im Bildfeld
    ax, ay, aw, ah = ART
    pulse = [0.45, 0.65, 0.85, 0.65][frame % 4]
    for (x0, y0, x1, y1) in ((6, 4, 18, 16), (18, 16, 14, 26), (18, 16, 30, 22), (30, 22, 36, 30), (26, 6, 30, 12)):
        x0, x1, y0, y1 = x0 * 1.1, x1 * 1.1, y0 * 1.4, y1 * 1.4
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for k in range(n):
            t = k / max(1, n - 1)
            px.put(c, PAD + ax + int(x0 + (x1 - x0) * t), PAD + ay + int(y0 + (y1 - y0) * t), (g[0], g[1], g[2], pulse))


def _secret_deco(c, frame):
    """Secret: Prisma-Funken im Bildfeld und an den Ecken (wandern über die 4 Bilder)."""
    ax, ay, aw, ah = ART
    rnd = np.random.RandomState(77)
    for i in range(10):
        x = int(rnd.rand() * (aw - 6)) + 3
        y = int((rnd.rand() * (ah - 6) + frame * 5) % (ah - 6)) + 3
        col = S.PRISM[(i + frame) % len(S.PRISM)]
        px.put(c, PAD + ax + x, PAD + ay + y, col)
        if i % 3 == 0:
            for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                px.put(c, PAD + ax + x + dx, PAD + ay + y + dy, (col[0], col[1], col[2], 0.55))
    for (x, y) in ((PAD + 2, PAD + 2), (PAD + CARD_W - 3, PAD + 2), (PAD + 2, PAD + CARD_H - 3), (PAD + CARD_W - 3, PAD + CARD_H - 3)):
        px.put(c, x, y, S.PRISM[frame % len(S.PRISM)])


def _button(c, font, x, y, w, h, fillc, label, txtc):
    px.rect(c, x, y, w, h, S.BLACK)
    px.rect(c, x + 1, y + 1, w - 2, h - 2, fillc)
    px.rect(c, x + 1, y + h - 2, w - 2, 1, px.mix(fillc, (0, 0, 0, 1), 0.28))
    tw = font.text_width(label)
    font.draw(c, x + (w - tw + 1) // 2, y + 3, label, txtc)


def card_back(tier=None):
    W, H = CARD_W + 2 * PAD, CARD_H + 2 * PAD
    c = px.canvas(W, H)
    line = S.RAR_COL[tier] if tier is not None else hexc('#3A3548')
    if tier is not None:
        px.over(c, px.glow_around(W, H, (PAD, PAD, CARD_W, CARD_H), line, PAD + 0.5, 0.85, 3))
    px.rect(c, PAD, PAD, CARD_W, CARD_H, line)
    px.rect(c, PAD + 2, PAD + 2, CARD_W - 4, CARD_H - 4, hexc('#1A1722'))
    px.chamfer(c, PAD, PAD, CARD_W, CARD_H, 1)
    if tier is not None:
        # inneres Leuchten
        inner = px.glow_around(CARD_W - 4, CARD_H - 4, (0, 0, CARD_W - 4, CARD_H - 4), line, 1, 0, 1)
        ys, xs = np.mgrid[0:CARD_H - 4, 0:CARD_W - 4]
        d = np.minimum(np.minimum(xs, CARD_W - 5 - xs), np.minimum(ys, CARD_H - 5 - ys))
        inner[..., 3] = px.quant(np.clip(1 - d / 7, 0, 1) ** 1.5, 4) * 0.55
        px.over(c, inner, PAD + 2, PAD + 2)
    px.outline(c, PAD + 4, PAD + 4, CARD_W - 8, CARD_H - 8, hexc('#2E2A3A'))
    cx, cy = PAD + CARD_W // 2, PAD + CARD_H // 2
    if tier is not None:
        # Runenkreise (gestrichelt)
        for rr, dash, gapd, a in ((21, 6, 5, 0.95), (16, 2, 4, 0.7)):
            n = int(2 * math.pi * rr)
            for k in range(n * 3):
                t = k / (n * 3)
                if (t * n) % (dash + gapd) < dash:
                    x = cx + rr * math.sin(2 * math.pi * t) - 0.5
                    y = cy - rr * math.cos(2 * math.pi * t) - 0.5
                    px.fill(c, int(round(x)), int(round(y)), 1, 1, (line[0], line[1], line[2], a))
    # Rauten-Emblem
    for yy in range(-12, 13):
        for xx in range(-12, 13):
            d = abs(xx) + abs(yy)
            if 10 <= d <= 12:
                px.fill(c, cx + xx, cy + yy, 1, 1, line)
            elif d <= 3:
                px.fill(c, cx + xx, cy + yy, 1, 1, line)
    return c


def card_glow(tier):
    """Sanftes Leuchten hinter der besten offenen Karte (ab Legendär)."""
    W, H = CARD_W + 2 * GLOW, CARD_H + 2 * GLOW
    c = px.glow_around(W, H, (GLOW, GLOW, CARD_W, CARD_H), S.RAR_COL[tier], GLOW, 0.55, 8)
    px.clear(c, GLOW + 1, GLOW + 1, CARD_W - 2, CARD_H - 2)
    return c


def card_selected(font):
    W, H = CARD_W + 2 * PAD, CARD_H + 2 * PAD
    c = px.canvas(W, H)
    px.over(c, px.glow_around(W, H, (PAD - 2, PAD - 2, CARD_W + 4, CARD_H + 4), S.WHITE, 2.5, 0.5, 2))
    px.clear(c, PAD, PAD, CARD_W, CARD_H)
    px.outline(c, PAD - 2, PAD - 2, CARD_W + 4, CARD_H + 4, S.WHITE, 2)
    bx, by, bwid, bh = BTN
    _button(c, font, PAD + bx, PAD + by, bwid, bh, S.WHITE, 'GEWÄHLT', S.INK)
    return c


def card_dim():
    W, H = CARD_W + 2 * PAD, CARD_H + 2 * PAD
    c = px.canvas(W, H)
    px.rect(c, PAD - 1, PAD - 1, CARD_W + 2, CARD_H + 2, (0.03, 0.02, 0.05, 0.66))
    return c


STAR = ['..#..', '.###.', '#####', '.###.', '#...#']


SKULL = ['.###.', '#####', '#.#.#', '#####', '.#.#.']
DIAMOND = ['..#..', '.###.', '#####', '.###.', '..#..']


def pips_special(tier):
    """Verflucht: drei Totenköpfe; Secret: fünf Prisma-Rauten."""
    if tier == 6:
        c = px.canvas(PIPW[6], 5)
        for i in range(3):
            px.sprite(c, 1 + 8 * i, 0, SKULL, {'#': hexc('#8BFF3A')})
        return c
    if tier == 8:      # drei Strahlenkränze
        c = px.canvas(PIPW[8], 5)
        for i in range(3):
            px.sprite(c, 2 + 9 * i, 0, ['#.#.#', '.ooo.', '#ooo#', '.ooo.', '#.#.#'], {'#': hexc('#FFD76A'), 'o': S.WHITE})
        return c
    if tier == 9:      # verrutschte Blöcke
        c = px.canvas(PIPW[9], 5)
        for i in range(4):
            px.sprite(c, 7 * i + 1, i % 2, ['cc.mm', 'ccwmm', '.www.', 'mm.cc'],
                      {'c': hexc('#35F2FF'), 'm': hexc('#FF3EC8'), 'w': S.WHITE})
        return c
    if tier == 10:     # drei Stufen: Keim, Blatt, Blüte
        c = px.canvas(PIPW[10], 5)
        g, l, y = hexc('#23A06F'), hexc('#7FF0BD'), hexc('#FFE07A')
        px.sprite(c, 1, 0, ['.....', '.....', '..l..', '.gg..', '..g..'], {'g': g, 'l': l})
        px.sprite(c, 9, 0, ['.....', 'll.ll', '.gll.', '..g..', '..g..'], {'g': g, 'l': l})
        px.sprite(c, 17, 0, ['.lyl.', 'lyyyl', '.lyl.', '..g..', '.gg..'], {'g': g, 'l': l, 'y': y})
        return c
    c = px.canvas(PIPW[7], 5)
    for i in range(5):
        px.sprite(c, 6 * i, 0, DIAMOND, {'#': S.PRISM[i]})
    return c


def pips(n, col):
    w = 6 * n - 1
    c = px.canvas(w, 5)
    dark = px.mix(col, (0, 0, 0, 1), 0.35)
    for i in range(n):
        px.sprite(c, 6 * i, 0, STAR, {'#': col})
        px.put(c, 6 * i + 2, 4, dark)
        px.put(c, 6 * i + 0, 4, dark)
        px.put(c, 6 * i + 4, 4, dark)
    return c


def draft_bg():
    """Kartenfenster und breites Textfeld in einem Bild ab (TX_X, BG_Y)."""
    c = px.canvas(TX_W, TX_Y + TX_H - BG_Y)
    S.panel(c, BG_X - TX_X, 0, BG_W, BG_H)
    S.panel(c, 0, TX_Y - BG_Y, TX_W, TX_H)
    # Übergang: das Kartenfenster geht ohne Kante in das Textfeld über
    px.rect(c, BG_X - TX_X + 3, TX_Y - BG_Y - 1, BG_W - 6, 5, S.BG)
    for y in ROW_Y:
        px.rect(c, 6, y - BG_Y, TX_W - 12, ROW_H, hexc('#14111B'))
    return c


def row_bar():
    """Farbstreifen links am Text (weiß, wird im Titel in der Seltenheitsfarbe eingefärbt)."""
    c = px.canvas(2, ROW_H)
    px.rect(c, 0, 0, 2, ROW_H, S.WHITE)
    return c


def timer(k):
    x, y, w, h = TIMER
    c = px.canvas(w, h + 6)      # Rand unten: Minecraft verlangt ascent <= Höhe
    px.rect(c, 0, 0, w, h, S.BLACK)
    fw = round(w * k / TIMER_STEPS)
    if fw > 0:
        px.rect(c, 0, 0, fw, h, hexc('#FF3B6B') if k <= TIMER_STEPS // 5 else hexc('#FFB13B'))
    return c


def reroll(font, on):
    x, y, w, h = REROLL
    c = px.canvas(w, h)
    fillc = hexc('#3B354A') if on else hexc('#2A2634')
    px.rect(c, 0, 0, w, h, S.BLACK)
    px.rect(c, 1, 1, w - 2, h - 2, fillc)
    px.rect(c, 1, 1, w - 2, 1, px.mix(fillc, S.WHITE, 0.15 if on else 0.05))
    label = 'Neu würfeln'
    font.draw(c, (w - font.text_width(label) + 1) // 2, 3, label, hexc('#FFE14D') if on else hexc('#6E6880'),
              shadow=(0, 0, 0, 0.6) if on else None)
    return c
