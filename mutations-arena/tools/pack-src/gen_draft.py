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


def card_center(i):
    return CARD_X[i] + CARD_W // 2, CARD_Y + CARD_H // 2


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
    gap = (6 * n - 1) + 6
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
    # Knopf "WÄHLEN"
    bx, by, bwid, bh = BTN
    _button(c, font, PAD + bx, PAD + by, bwid, bh, col, 'WÄHLEN', S.INK)
    return c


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
    S.player_inventory(c, ox, oy, font)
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
    c[..., 3] = a
    return [c[0:256, 0:256], c[0:256, 256:512], c[256:512, 0:256], c[256:512, 256:512]]


def myth_flash():
    c = px.canvas(BG_W, BG_H)
    d = px.field(BG_W, BG_H, lambda X, Y: np.minimum(np.minimum(X, BG_W - X), np.minimum(Y, BG_H - Y)))
    a = px.quant(np.clip(1 - d / 34, 0, 1) ** 1.8, 8) * 0.62
    px.over(c, px.tint_mask(a, hexc('#FF1E46')))
    # zwei Blitze (Pfade aus dem Prototyp, auf das Menü skaliert): Leuchten, dann heller Kern
    sx, sy = BG_W / 860, BG_H / 470
    core = np.zeros((BG_H, BG_W))
    for path in ([(120, 0), (160, 120), (130, 130), (190, 280), (150, 290), (220, 460)],
                 [(740, 0), (690, 140), (724, 148), (654, 288), (694, 300), (634, 460)]):
        pts = [(x * sx, y * sy) for x, y in path]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = int(max(abs(x1 - x0), abs(y1 - y0)) * 3) + 1
            for k in range(n + 1):
                t = k / n
                x, y = int(x0 + (x1 - x0) * t), int(y0 + (y1 - y0) * t)
                if 0 <= x < BG_W - 1 and 0 <= y < BG_H:
                    core[y, x] = core[y, x + 1] = 1
    glow = px.quant(np.clip(px.blur_mask(core, 2) * 4, 0, 1), 4) * 0.7
    px.over(c, px.tint_mask(glow, hexc('#FF3B6B')))
    px.over(c, px.tint_mask(core, hexc('#FFE4EA')))
    return c


def myth_banner(font):
    text = 'MYTHISCH'
    sc = 2
    sp = 2
    tw = sum(font.advance(ch) * sc + sp for ch in text) - sp
    W, H = tw + 12, 7 * sc + 12
    c = px.canvas(W, H)
    # Leuchten
    m = px.canvas(W, H)
    x = 6
    for ch in text:
        font.draw(m, x, 6, ch, (1, 1, 1, 1), scale=sc)
        x += font.advance(ch) * sc + sp
    mask = m[..., 3]
    g = px.blur_mask(mask, 5)
    px.over(c, px.tint_mask(px.quant(np.clip(g * 1.6, 0, 1), 5) * 0.8, hexc('#FF3B6B')))
    x = 6
    for ch in text:
        font.draw(c, x + 2, 8, ch, (0, 0, 0, 1), scale=sc)
        x += font.advance(ch) * sc + sp
    x = 6
    for ch in text:
        cell = px.canvas(W, H)
        font.draw(cell, x, 6, ch, (1, 1, 1, 1), scale=sc)
        # Rot-Gold-Verlauf von oben nach unten (#FFE2A8 -> #FF3B6B -> #9A0F33)
        ys = np.arange(H)[:, None]
        t = np.clip((ys - 6) / (7 * sc), 0, 1)
        colr = np.zeros((H, W, 4))
        for i, (a0, a1, a2) in enumerate(zip(hexc('#FFE2A8'), hexc('#FF3B6B'), hexc('#9A0F33'))):
            colr[..., i] = np.where(t < 0.5, a0 + (a1 - a0) * (t / 0.5), a1 + (a2 - a1) * ((t - 0.5) / 0.5))
        colr[..., 3] = cell[..., 3]
        px.over(c, colr)
        x += font.advance(ch) * sc + sp
    return c
