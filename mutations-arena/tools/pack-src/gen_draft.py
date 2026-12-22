"""Draft-Menü (DRAFT-DESIGN.md, Prototyp draft-variante-a.dc.html) als Menütitel-Glyphen."""
import math

import numpy as np

import px
import style as S
from px import hexc

# ---- Geometrie (GUI-Pixel, Ursprung = linke obere Ecke der 6-Reihen-Kiste 176x222) ----
BG_X, BG_Y, BG_W, BG_H = -10, -8, 196, 238
CARD_X = [9, 63, 117]          # Karte i über Spalten 3i..3i+2 (Slots x 7+54i .. 61+54i)
CARD_Y, CARD_W, CARD_H = 14, 50, 94
PAD = 3                        # Glyph-Rand um die Karte (Leuchten), alle Karten-Glyphen 56x100 ab card_x-3, y 11
ART = (5, 13, 40, 34)          # Bildfeld (lokal), echtes Item im Slot Reihe 1 / mittlere Spalte -> lokal x 17..33, y 22..38
NAME_Y = (49, 58)              # Oberkanten der zwei Namenszeilen (lokal)
NAME_SMALL_Y = (50, 56)        # zwei Zeilen in halber Größe
BADGE_Y = 68
BTN = (4, 78, 42, 12)
BAND_Y = 5
TIMER = (120, 7, 48, 7)
REROLL = (7, 109, 72, 15)


def _border(c, tier, frame, x, y, w, h):
    f = S.FRAME[tier]
    bw = f['bw']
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
    px.rect(c, ix, iy, iw, ih, hexc(f['line']))
    px.rect(c, ix + 1, iy + 1, iw - 2, ih - 2, hexc(f['inner']))
    # Seltenheits-Band: zwei Linien, Mitte frei für pips_N
    n = tier + 1
    gap = (6 * n - 1) + 6 if tier < 6 else PIPW[tier] + 6
    lx0, lx1 = PAD + bw + 3, PAD + CARD_W // 2 - gap // 2
    rx0, rx1 = PAD + CARD_W - (CARD_W // 2 - gap // 2) + (CARD_W % 2), PAD + CARD_W - bw - 3
    lc = (col[0], col[1], col[2], 0.55)
    px.rect(c, lx0, PAD + BAND_Y + 2, lx1 - lx0, 1, lc)
    px.rect(c, rx0, PAD + BAND_Y + 2, rx1 - rx0, 1, lc)
    # Bildfeld mit radialem Leuchten
    ax, ay, aw, ah = ART
    px.rect(c, PAD + ax, PAD + ay, aw, ah, hexc(f['line']))
    c1, c2 = hexc(f['art'][0]), hexc(f['art'][1])
    r = math.hypot(aw / 2, ah * 0.55) * 0.7
    art = px.radial(aw - 2, ah - 2, (aw - 2) / 2, (ah - 2) * 0.55, r, c1, c2, steps=7)
    px.over(c, art, PAD + ax + 1, PAD + ay + 1)
    if tier >= 4:
        # Lichtschimmer (105°), wandert über die 4 Animationsbilder
        pos = [0.2, 0.45, 0.7, 0.95][frame % 4]
        sw = np.zeros((ah - 2, aw - 2, 4))
        sw[..., :3] = 1.0
        X, Y = np.mgrid[0:ah - 2, 0:aw - 2][1] + 0.5, np.mgrid[0:ah - 2, 0:aw - 2][0] + 0.5
        d = (X - Y * math.tan(math.radians(15))) / (aw - 2) - pos + 0.25
        sw[..., 3] = px.quant(np.clip(1 - np.abs(d) / 0.09, 0, 1), 3) * 0.32
        px.over(c, sw, PAD + ax + 1, PAD + ay + 1)
    if tier == 3:
        px.outline(c, PAD + ax + 1, PAD + ay + 1, aw - 2, ah - 2, (col[0], col[1], col[2], 0.35))
    if tier == 6:
        _cursed_deco(c, frame)
    if tier == 7:
        _secret_deco(c, frame)
    # Knopf "WÄHLEN"
    bx, by, bwid, bh = BTN
    _button(c, font, PAD + bx, PAD + by, bwid, bh, col, 'WÄHLEN', S.INK)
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
        n = max(abs(x1 - x0), abs(y1 - y0)) + 1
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


def card_burst(tier):
    col = S.RAR_COL[tier]
    c = px.canvas(100, 100)
    d = px.field(100, 100, lambda X, Y: np.sqrt((X - 50) ** 2 + (Y - 50) ** 2))
    ring = np.clip(1 - np.abs(d - 38) / 1.6, 0, 1) > 0
    glow = px.quant(np.clip(1 - np.abs(d - 38) / 9, 0, 1) ** 1.5, 5) * 0.75
    px.over(c, px.tint_mask(glow, col))
    px.over(c, px.tint_mask(ring.astype(float), px.mix(col, S.WHITE, 0.35)))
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


BOLT = ['..##', '.##.', '####', '.##.', '##..']
INF = ['.#.#.', '#.#.#', '.#.#.']


def badge_active():
    tw = px.tiny_width('AKTIV')
    w = 2 + 4 + 2 + tw + 3
    c = px.canvas(w + 1, 10)
    px.rect(c, 1, 1, w, 9, S.BLACK)
    px.rect(c, 0, 0, w, 9, S.WHITE)
    px.sprite(c, 2, 2, BOLT, {'#': S.INK})
    px.tiny_text(c, 8, 2, 'AKTIV', S.INK)
    return c


def badge_passive():
    tw = px.tiny_width('PASSIV')
    w = 3 + 5 + 2 + tw + 3
    c = px.canvas(w, 9)
    dc = hexc('#8E86A6')
    for x in range(w):
        if x % 3 != 2:
            px.put(c, x, 0, dc)
            px.put(c, x, 8, dc)
    for y in range(9):
        if y % 3 != 2:
            px.put(c, 0, y, dc)
            px.put(c, w - 1, y, dc)
    tc = hexc('#C9C2DC')
    px.sprite(c, 3, 3, INF, {'#': tc})
    px.tiny_text(c, 10, 2, 'PASSIV', tc)
    return c


def draft_bg(font):
    c = px.canvas(BG_W, BG_H)
    S.panel(c, 0, 0, BG_W, BG_H)
    ox, oy = -BG_X, -BG_Y
    # Kopfzeile: dezente Trennlinie
    px.rect(c, ox - 4, oy + 12, 184, 1, hexc('#2C2738'))
    # Kartentisch (leicht abgesenkt)
    px.rect(c, ox + 4, oy + 13, 168, 96, hexc('#1D1A25'))
    px.outline(c, ox + 4, oy + 13, 168, 96, hexc('#191620'))
    # Leiste unten (Reihe 5)
    px.rect(c, ox + 4, oy + 109, 168, 16, hexc('#1A1721'))
    px.rect(c, ox + 4, oy + 108, 168, 1, S.BEVEL_LO)
    # unten bewusst glatt (kein Inventar-Raster): sanfter Verlauf mit Bedienhinweis
    top, bot = hexc('#1D1A25'), hexc('#15121C')
    for y in range(oy + 128, BG_H - 7):
        px.rect(c, ox + 4, y, 168, 1, px.mix(top, bot, (y - oy - 128) / max(1, BG_H - 7 - oy - 128)))
    for i, line in enumerate(('Fahre über eine Karte,', 'um sie zu lesen.', 'Ein Klick wählt sie.')):
        tw = font.text_width(line)
        font.draw(c, ox + 4 + (168 - tw) // 2, oy + 158 + i * 11, line, hexc('#6E6880'), shadow=None)
    return c


def timer(k):
    x, y, w, h = TIMER
    c = px.canvas(w, h)
    px.rect(c, 0, 0, w, h, S.BEVEL_HI)
    px.rect(c, 1, 1, w - 2, h - 2, S.BLACK)
    fw = round((w - 2) * k / 20)
    col = hexc('#FF3B6B') if k <= 4 else hexc('#FFB13B')
    if fw > 0:
        px.rect(c, 1, 1, fw, h - 2, col)
        px.rect(c, 1, 1, fw, 1, px.mix(col, S.WHITE, 0.35))
        px.rect(c, 1, h - 2, fw, 1, px.mix(col, (0, 0, 0, 1), 0.25))
    return c


def reroll(font, on):
    x, y, w, h = REROLL
    c = px.canvas(w, h)
    fillc = hexc('#3B354A') if on else hexc('#2A2634')
    txt = S.TEXT if on else hexc('#6E6880')
    px.rect(c, 0, 0, w, h, S.BLACK)
    px.rect(c, 1, 1, w - 2, h - 2, fillc)
    px.rect(c, 1, 1, w - 2, 1, px.mix(fillc, S.WHITE, 0.12))
    px.rect(c, 1, h - 2, w - 2, 1, px.mix(fillc, (0, 0, 0, 1), 0.3))
    # Würfel-Symbol
    dice = ['#####', '#.#.#', '#####', '#.#.#', '#####']
    dc = hexc('#FFE14D') if on else hexc('#6E6880')
    px.rect(c, 3, 4, 7, 7, dc)
    px.rect(c, 4, 5, 5, 5, px.mix(dc, (0, 0, 0, 1), 0.15))
    for (a, b) in ((4, 5), (8, 5), (6, 7), (4, 9), (8, 9)):
        px.put(c, a, b, S.INK)
    label = 'Neu würfeln'
    tw = font.text_width(label)
    font.draw(c, 12 + (w - 14 - tw) // 2, 4, label, txt, shadow=(0, 0, 0, 0.6) if on else None)
    return c


def rays_quadrants(tier, frame):
    """512x512 Lichtstrahlen um die Mitte (256, 256): 18 Speichen (7° von 20°), weich auslaufend, Farbglühen."""
    col = S.RAR_COL[tier]
    N = 512
    ys, xs = np.mgrid[0:N, 0:N]
    X, Y = xs + 0.5 - N / 2, ys + 0.5 - N / 2
    r = np.sqrt(X ** 2 + Y ** 2)
    ang = (np.degrees(np.arctan2(X, -Y)) - frame * 5.0) % 20.0
    spoke = (ang < 7.0).astype(float)
    fade = np.clip((245 - r) / (245 - 30), 0, 1)
    fade = (fade * fade * (3 - 2 * fade)) ** 1.6
    a_spoke = px.quant(spoke * fade * 0.30, 24)
    tint = px.quant(np.clip(1 - r / 170, 0, 1) ** 1.8 * 0.24, 16)
    a = np.maximum(a_spoke, tint)
    # Farbe: Speichen leicht heller als das Glühen
    c = np.zeros((N, N, 4))
    hi = px.mix(col, S.WHITE, 0.12)
    for i in range(3):
        c[..., i] = np.where(a_spoke >= tint, hi[i], col[i])
    if tier == 7:
        # jede Speiche in einer Prisma-Farbe
        idx = (((np.degrees(np.arctan2(X, -Y)) - frame * 5.0) % 360.0) // 20.0).astype(int) % len(S.PRISM)
        for i in range(3):
            pal = np.array([p[i] for p in S.PRISM])
            c[..., i] = np.where(a_spoke >= tint, pal[idx], col[i])
    c[..., 3] = a
    return [c[0:256, 0:256], c[0:256, 256:512], c[256:512, 0:256], c[256:512, 256:512]]


# ---------------------------------------------------------------- Verflucht / Secret: Einblendungen


