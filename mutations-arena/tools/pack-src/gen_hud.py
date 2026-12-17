"""Kampf-HUD (HUD-DESIGN.md, Prototyp hud.dc.html): Mutations-Mini-Karten (Actionbar), Feuerring-Bossbar,
Title-Einblendungen."""
import math

import numpy as np

import px
import style as S
from px import hexc

# Actionbar-Geometrie (GUI-Pixel relativ zu guiHeight bzw. Bildschirmmitte), wie im Prototyp (1920x1080, GUI x3)
MUT_X0 = 94          # erste Karte: links = Bildschirmmitte + 94 (rechts neben der Hotbar)
MUT_STEP = 18
MUT_W, MUT_H = 16, 20
MUT_TOP = -54        # Oberkante = guiHeight - 54 (Unterkante -34, auf Höhe der ausgeblendeten Hungerleiste)
ICON_DX, ICON_TOP = 3, -52
CD_TOP = -49


def mut_frame(tier, frame=0):
    f = S.FRAME[tier]
    col = S.RAR_COL[tier]
    c = px.canvas(MUT_W, MUT_H)
    if 'ring' in f:
        px.rect(c, 0, 0, MUT_W, MUT_H, hexc(f['base']))
        ring = px.conic(MUT_W, MUT_H, S.ring_stops(f['ring'], 2), rot=frame * 0.125)
        px.over(c, ring)
    else:
        px.gradient_box(c, 0, 0, MUT_W, MUT_H, S.stops(f['stops']), 135)
    px.rect(c, 1, 1, MUT_W - 2, MUT_H - 2, S.BLACK)
    tint = (col[0], col[1], col[2], 0.45)
    inner = px.radial(MUT_W - 4, MUT_H - 4, (MUT_W - 4) / 2, (MUT_H - 4) * 0.4, 9, tint, S.INK, steps=4)
    px.rect(c, 2, 2, MUT_W - 4, MUT_H - 4, S.INK)
    px.over(c, inner, 2, 2)
    if tier >= 4:
        pos = [0.2, 0.45, 0.7, 0.95][frame % 4]
        ys, xs = np.mgrid[0:MUT_H - 4, 0:MUT_W - 4]
        d = (xs + 0.5 - (ys + 0.5) * 0.27) / (MUT_W - 4) - pos + 0.25
        sw = np.zeros((MUT_H - 4, MUT_W - 4, 4))
        sw[..., :3] = 1
        sw[..., 3] = px.quant(np.clip(1 - np.abs(d) / 0.12, 0, 1), 2) * 0.28
        px.over(c, sw, 2, 2)
    # Stufen-Punkte (Seltenheit)
    n = tier + 1
    x0 = (MUT_W - (2 * n - 1)) // 2
    for i in range(n):
        px.fill(c, x0 + 2 * i, MUT_H - 5, 1, 1, col)
        px.fill(c, x0 + 2 * i, MUT_H - 4, 1, 1, px.mix(col, (0, 0, 0, 1), 0.45))
    px.chamfer(c, 0, 0, MUT_W, MUT_H, 1)
    return c


def mut_cd(k):
    """Abklingzeit-Abdunkelung: k/8 der Innenfläche von unten (Prototyp: rgba(8,6,12,.72))."""
    w, h = MUT_W - 2, MUT_H - 2
    c = px.canvas(w, h)
    hh = round(h * k / 8)
    if hh:
        px.rect(c, 0, h - hh, w, hh, (8 / 255, 6 / 255, 12 / 255, 0.74))
        if hh < h:
            px.rect(c, 0, h - hh, w, 1, (1, 1, 1, 0.18))
    return c


def mut_ready():
    c = px.canvas(MUT_W, MUT_H)
    px.rect(c, 0, 0, MUT_W, MUT_H, (1, 1, 1, 0.8))
    px.outline(c, 0, 0, MUT_W, MUT_H, (1, 1, 1, 1))
    px.chamfer(c, 0, 0, MUT_W, MUT_H, 1)
    return c


def mut_key(d):
    c = px.canvas(6, 7)
    px.rect(c, 0, 0, 6, 7, S.WHITE)
    px.rect(c, 0, 6, 6, 1, hexc('#9C95B0'))
    px.tiny_text(c, 1 if d != '1' else 2, 1, d, S.INK)
    return c


def boss_bar(progress):
    """182x5, 4 Animationsbilder (Streifen wandern), Flammenoptik (#FF3B1F/#FF8A1F/#FFC93B)."""
    W, H, F = 182, 5, 4
    c = px.canvas(W, H * F)
    rnd = np.random.RandomState(7)
    flick = rnd.rand(F, W)
    for f in range(F):
        y0 = f * H
        if not progress:
            px.rect(c, 0, y0, W, H, hexc('#120402'))
            px.rect(c, 1, y0 + 1, W - 2, H - 2, hexc('#6B2410'))
            px.rect(c, 1, y0 + 2, W - 2, H - 3, hexc('#2A0E08'))
            for x in range(1, W - 1):
                if (x + f * 3) % 11 == 0:
                    px.put(c, x, y0 + 3, hexc('#4A160A'))
            continue
        for x in range(W):
            ph = (x + f * 2) % 8
            base = hexc('#FF3B1F') if ph < 3 else (hexc('#FF8A1F') if ph < 6 else hexc('#FFC93B'))
            top = px.mix(base, S.WHITE, 0.28)
            bot = px.mix(base, hexc('#8A1A08'), 0.45)
            px.fill(c, x, y0 + 1, 1, 1, top)
            px.fill(c, x, y0 + 2, 1, 1, base)
            px.fill(c, x, y0 + 3, 1, 1, bot)
            # Flammenspitzen oben, Glut unten
            if flick[f, x] > 0.72:
                px.fill(c, x, y0 + 0, 1, 1, hexc('#FFC93B') if flick[f, x] > 0.9 else hexc('#FF8A1F'))
            else:
                px.fill(c, x, y0 + 0, 1, 1, hexc('#3A0A04'))
            px.fill(c, x, y0 + 4, 1, 1, hexc('#5A1204') if flick[(f + 1) % F, x] > 0.5 else hexc('#2A0602'))
    return c


def boss_flame():
    rows = ['....#....', '...##....', '...###...', '..####.#.', '.#####.#.', '.#######.', '##oo####.', '#oooo###.', '#oooo###.', '.#ooo##..', '..####...']
    c = px.canvas(9, 11)
    px.sprite(c, 0, 0, rows, {'#': hexc('#FF7A2A'), 'o': hexc('#FFC93B')})
    return c


def title_backdrop():
    c = px.canvas(32, 32)
    px.rect(c, 0, 0, 32, 32, (6 / 255, 4 / 255, 10 / 255, 0.86))
    return c


def title_rays(tier, frame):
    """256x256 Bild, im Spiel 512x512 GUI-Pixel (Title x4, Höhe 128): Strahlen + Lichtring + Glühen."""
    col = S.RAR_COL[tier]
    N = 256
    ys, xs = np.mgrid[0:N, 0:N]
    X, Y = xs + 0.5 - N / 2, ys + 0.5 - N / 2
    r = np.sqrt(X ** 2 + Y ** 2)
    ang = (np.degrees(np.arctan2(X, -Y)) - frame * 4.5) % 18.0
    spoke = (ang < 6.0).astype(float)
    fade = np.clip((127 - r) / (127 - 14), 0, 1)
    fade = (fade * fade * (3 - 2 * fade)) ** 1.4
    a_spoke = px.quant(spoke * fade * 0.42, 24)
    tint = px.quant(np.clip(1 - r / 105, 0, 1) ** 1.6 * 0.38, 16)
    ring = (np.abs(r - 44) < 1.0).astype(float) * 0.75
    ringglow = px.quant(np.clip(1 - np.abs(r - 44) / 8, 0, 1) ** 2 * 0.35, 6)
    a = np.maximum.reduce([a_spoke, tint, ringglow, ring])
    c = np.zeros((N, N, 4))
    hi = px.mix(col, S.WHITE, 0.1)
    for i in range(3):
        c[..., i] = np.where(ring > 0, px.mix(col, S.WHITE, 0.35)[i], np.where(a_spoke >= tint, hi[i], col[i]))
    c[..., 3] = a
    # aufsteigende Funken (feste Positionen, pro Bild versetzt)
    rnd = np.random.RandomState(11 + tier)
    for k in range(18):
        x = int(rnd.rand() * 220) + 18
        y = int((rnd.rand() * 200 + 40 - frame * 12) % 220) + 20
        px.fill(c, x, y, 2, 2, px.mix(col, S.WHITE, 0.4))
    return c


def title_rarity(font, tier):
    stars = '★' * (tier + 1) if tier < 6 else '★★★'
    text = stars + ' ' + S.RAR_NAME[tier] + ' ' + stars
    col = S.RAR_COL[tier]
    w = font.text_width(text) * 2 + 8
    w += (-w) % 4
    c = px.canvas(w, 20)
    font.draw(c, 4, 4, text, col, scale=2, shadow=(0, 0, 0, 1))
    return c


SKULL = ['.######.', '########', '##..#..#', '#...#...', '########', '.##.##..', '.#.#.#..']


def title_kill(font):
    text = 'AUSGESCHALTET'
    sp = 2
    tw = sum(font.advance(ch) + sp for ch in text) - sp
    W, H = tw + 2 * 22, 16
    c = px.canvas(W, H)
    col = hexc('#FFB13B')
    # Band
    px.rect(c, 16, 3, W - 32, 11, (0.05, 0.04, 0.08, 0.72))
    px.rect(c, 16, 3, W - 32, 1, (col[0], col[1], col[2], 0.7))
    px.rect(c, 16, 13, W - 32, 1, (col[0], col[1], col[2], 0.7))
    x = 22
    for ch in text:
        font.draw(c, x, 5, ch, col, shadow=(0, 0, 0, 1))
        x += font.advance(ch) + sp
    skull = ['.######.', '########', '#..##..#', '#..##..#', '########', '.##..##.', '.#.##.#.', '..####..']
    for sx in (3, W - 13):
        px.sprite(c, sx + 1, 5, skull, {'#': (0, 0, 0, 1)})
        px.sprite(c, sx, 4, skull, {'#': hexc('#ECE8F4')})
    return c
