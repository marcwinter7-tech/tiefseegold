"""Große Draft-Animationen (Artefakt „Draft-Animationen ingame“): Secret (10 s), Mythisch (7 s), Verflucht (7 s).

Zwei Ebenen:
  * Vollbild hinter dem Menü (Title, x4 skaliert): fx_*  – 1 oder 2 Texturpixel pro Title-Einheit,
    Mitte = Bildschirmmitte = Menümitte. Bei GUI-Skala 4 (1080p) sind etwa 120 x 67 Einheiten sichtbar.
  * Menütitel-Glyphen (GUI-Pixel, Ursprung linke obere Ecke der Kiste 176x222): sx_/mx_/cx_*
"""
import math

import numpy as np
from PIL import Image, ImageDraw

import px
import style as S
from fontreg import ascent_for
from px import hexc

# ---- Vollbild: 1 px/Einheit (240x128) für weiche Flächen, 2 px/Einheit (480x256) für Details
F1W, F1H = 240, 128
F2W, F2H = 480, 256
# mittlere Karte (Menü 88/61) relativ zur Menümitte (88/111): 0/-50 GUI-Pixel = 0/-12.5 Einheiten
CARD_FS2 = (F2W / 2, F2H / 2 - 25)
CARD_FS1 = (F1W / 2, F1H / 2 - 12.5)
CARD_M = (88, 61)          # Kartenmitte im Menü
WHITE = (1, 1, 1, 1)
PRISM = S.PRISM


def rng(seed):
    return np.random.RandomState(seed)


def ss(w, h, draw, s=4):
    """Formen mit PIL zeichnen (s-fach überabgetastet, dann verkleinert) -> Leinwand."""
    img = Image.new('RGBA', (w * s, h * s), (0, 0, 0, 0))
    draw(ImageDraw.Draw(img), s)
    img = img.resize((w, h), Image.LANCZOS)
    return px.from_image(img)


def dist(w, h, cx, cy):
    return px.field(w, h, lambda X, Y: np.sqrt((X - cx) ** 2 + (Y - cy) ** 2))


def edge(w, h):
    return px.field(w, h, lambda X, Y: np.minimum(np.minimum(X, w - X), np.minimum(Y, h - Y)))


def vignette(w, h, reach, power, alpha, col, steps=10):
    d = edge(w, h)
    a = px.quant(np.clip(1 - d / reach, 0, 1) ** power, steps) * alpha
    return px.tint_mask(a, col)


def glow_of(c, r, strength, col, steps=6):
    g = px.blur_mask(c[..., 3], r)
    return px.tint_mask(px.quant(np.clip(g * strength, 0, 1), steps), col)


# =====================================================================================
# SECRET
# =====================================================================================


def feather_shape(d, s, x, y, ang, L):
    w = L * 0.36
    pts = []
    for t in np.linspace(0, 1, 9):
        pts.append((0 + w * math.sin(t * math.pi) * 0.9, -L * t))
    for t in np.linspace(1, 0, 9):
        pts.append((0 - w * math.sin(t * math.pi) * 0.9, -L * t))
    ca, sa = math.cos(ang), math.sin(ang)
    P = [((x + px_ * ca - py * sa) * s, (y + px_ * sa + py * ca) * s) for px_, py in pts]
    return P


def sfeathers(k):
    """Fallende weiße Federn (Schleife über 8 Bilder)."""
    R = rng(23)
    items = [(R.rand() * F2W, R.rand() * F2H, R.rand() * 6.28, 10 + R.rand() * 8) for _ in range(16)]

    def draw(d, s):
        for i, (x, y, ph, L) in enumerate(items):
            yy = (y + k * 9) % (F2H + 30) - 15
            xx = x + math.sin(ph + k * 0.6) * 8
            ang = math.sin(ph + k * 0.5) * 0.6
            d.polygon(feather_shape(d, s, xx, yy, ang, L), fill=(255, 255, 255, 235))
            d.line([((xx) * s, (yy) * s), ((xx - math.sin(ang) * L * 0.95) * s, (yy - math.cos(ang) * L * 0.95) * s)], fill=(232, 211, 154, 255), width=max(1, s // 2))
    c = ss(F2W, F2H, draw, 2)
    return c


def halo(k):
    W, H = 84, 34
    bob = [0, -1, -2, -1][k]
    c = px.canvas(W, H)
    d = px.field(W, H, lambda X, Y: np.sqrt(((X - W / 2) / 30) ** 2 + ((Y - H / 2 - bob) / 8) ** 2))
    ring = np.clip(1 - np.abs(d - 1) / 0.16, 0, 1)
    px.over(c, px.tint_mask(px.quant(np.clip(1 - np.abs(d - 1) / 0.6, 0, 1) ** 2, 5) * 0.6, hexc('#FFE14D')))
    px.over(c, px.tint_mask(px.quant(ring, 4), hexc('#FFE58A')))
    px.over(c, px.tint_mask((np.abs(d - 1) < 0.05).astype(float) * 0.9, WHITE))
    return c


# =====================================================================================
# MYTHISCH
# =====================================================================================


FLAME_BASE = 188


FLAME_N = 12


def _flame_heights(W, seed, n, hmax, k, drift):
    R = rng(seed)
    xs = np.arange(W) + 0.5
    h = np.zeros(W)
    x = -20.0
    while x < W + 40:
        w = 14 + R.rand() * 22
        ph = R.rand() * 6.28
        a = 2 * math.pi * k / FLAME_N          # nahtlose Schleife über FLAME_N Bilder (1 Bild pro Tick)
        H = hmax * (0.45 + 0.55 * R.rand()) * (0.78 + 0.22 * math.sin(ph + a))
        cxx = x + drift * 2 * math.sin(ph * 0.5 + a) + math.sin(ph + 2 * a) * 3
        lean = (R.rand() - 0.5) * 0.6
        t = np.clip(1 - np.abs(xs - cxx) / w, 0, 1)
        prof = t ** 1.8 * H
        h = np.maximum(h, prof)
        x += w * (0.7 + R.rand() * 0.5)
    return h


def mflame(level, k):
    """Durchgehende Flammenwand am unteren Rand (Stufe 0..3, Bild 0..5), drei Schichten."""
    hmax = [36, 62, 100, 150][level]
    c = px.canvas(F2W, F2H)
    Y = px.field(F2W, F2H, lambda X, Y: Y)
    base = FLAME_BASE
    layers = [(hmax, 11, 2.2, hexc('#E8261E'), hexc('#5A0614'), 0.95),
              (hmax * 0.62, 12, -1.6, hexc('#FF9A1A'), hexc('#FF5A1A'), 0.97),
              (hmax * 0.32, 13, 1.2, hexc('#FFFBE6'), hexc('#FFE14D'), 1.0)]
    for H, seed, drift, cbot, ctop, alpha in layers:
        h = _flame_heights(F2W, seed + level * 7, 0, H, k, drift)
        top = base - h[None, :]
        inside = (Y >= top).astype(float)
        rel = np.clip((Y - top) / np.maximum(h[None, :] + 30, 1), 0, 1)
        col = np.zeros((F2H, F2W, 4))
        for i in range(3):
            col[..., i] = ctop[i] + (cbot[i] - ctop[i]) * px.quant(rel, 6)
        col[..., 3] = inside * alpha
        px.over(c, col)
    glow = px.blur_mask(c[..., 3], 6)
    g = px.canvas(F2W, F2H)
    px.over(g, px.tint_mask(px.quant(np.clip(glow * 0.8, 0, 1), 5) * 0.5, hexc('#FF7A1A')))
    px.over(g, c)
    # Glut über der Wand
    R = rng(40 + level)
    for i in range(18 + level * 6):
        x = int(R.rand() * F2W)
        y = int(base - hmax * (0.6 + R.rand()) - ((k * 80 / FLAME_N + R.rand() * 80) % 80))
        px.fill(g, x, y, 2, 2, hexc('#FFD25A') if i % 2 else hexc('#FF7A1A'))
    return g


METEOR_START = (300, -66)


# =====================================================================================
# VERFLUCHT
# =====================================================================================

EYES = [(140, 84), (156, 150), (128, 120), (338, 92), (352, 160), (322, 128), (170, 66), (300, 70),
        (150, 184), (330, 186), (176, 108), (308, 112)]


def _eye(c, x, y, i, closed=False):
    w = 4 + (i % 3)
    h = 1 if closed else 2 + (i % 2)
    gap = 5 + (i % 3) * 2
    for ex in (x - gap // 2 - w, x + gap // 2):
        px.fill(c, ex, y, w, h, hexc('#B9FF7A'))


def cfog(level, void=False):
    c = px.canvas(F2W, F2H)
    if void:
        px.over(c, px.tint_mask(np.full((F2H, F2W), 0.94), hexc('#020104')))
    else:
        px.over(c, vignette(F2W, F2H, 150, 1.2, 0.25 + level * 0.15, hexc('#08040E')))
        d = dist(F2W, F2H, F2W / 2, F2H / 2) / (F2W * 0.5)
        px.over(c, px.tint_mask(px.quant(np.clip(d - 0.35, 0, 1) * (0.25 + level * 0.12), 6), hexc('#1E3A0A')))
        # Schleim oben
        R = rng(61)
        px.fill(c, 0, 0, F2W, 46, hexc('#1A0F22', 0.0))
        for i in range(30):
            x = int(i * 16 + R.rand() * 8)
            L = int((6 + R.rand() * 30) * (0.3 + level * 0.25))
            w = 3 + int(R.rand() * 4)
            for y in range(40, 40 + L):
                t = (y - 40) / max(1, L)
                col = px.mix(hexc('#2E5E12'), hexc('#8BFF3A'), t)
                px.fill(c, x, y, w, 1, col)
            px.fill(c, x - 1, 40 + L, w + 2, 2, hexc('#8BFF3A'))
        px.fill(c, 0, 34, F2W, 7, hexc('#1A0F22'))
    glow = px.canvas(F2W, F2H)
    n = 12 if void else level * 3
    for i in range(n):
        _eye(glow, EYES[i][0], EYES[i][1], i)
    px.over(c, glow_of(glow, 3, 2.0, hexc('#8BFF3A')))
    px.over(c, glow)
    return c


HAND = [(22, 160), (20, 84), (18, 70), (8, 58), (6, 44), (4, 36), (12, 34), (16, 42), (24, 60), (22, 14), (22, 6), (31, 6), (31, 14),
        (33, 54), (36, 6), (36, -2), (46, -2), (46, 6), (45, 54), (51, 12), (52, 4), (61, 5), (60, 13), (55, 60), (63, 30), (65, 22),
        (74, 24), (72, 32), (62, 84), (58, 104), (56, 130), (58, 160)]
HANDS = [(130, 36, -10), (165, 30, 6), (200, 40, -4), (290, 38, 5), (330, 32, -7), (365, 40, 9), (240, 26, 2)]


# =====================================================================================
# Registrierung
# =====================================================================================

def jumpscare():
    """Fratze für den Bereit-Jumpscare (480x256): fahles Gesicht, leere Augen, rot glühende Pupillen, Zahnreihe."""
    from PIL import Image, ImageDraw, ImageFilter
    W, H = 480, 256
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    bg = Image.new('RGBA', (W, H), (6, 0, 0, 235))
    img.alpha_composite(bg)
    d = ImageDraw.Draw(img)
    cx, cy = W // 2, H // 2 + 6
    # Gesicht
    d.ellipse([cx - 96, cy - 118, cx + 96, cy + 128], fill=(178, 182, 160, 255))
    d.ellipse([cx - 84, cy - 104, cx + 84, cy + 116], fill=(204, 206, 186, 255))
    # Risse und Adern
    import random
    rnd = random.Random(7)
    for _ in range(26):
        x, y = cx + rnd.randint(-80, 80), cy + rnd.randint(-100, 100)
        for _k in range(5):
            nx, ny = x + rnd.randint(-12, 12), y + rnd.randint(-10, 14)
            d.line([x, y, nx, ny], fill=(120, 40, 40, 170), width=1)
            x, y = nx, ny
    # Augenhöhlen
    for sx in (-1, 1):
        ex, ey = cx + sx * 40, cy - 26
        d.ellipse([ex - 30, ey - 36, ex + 30, ey + 30], fill=(8, 4, 4, 255))
        d.ellipse([ex - 7, ey - 6, ex + 7, ey + 8], fill=(255, 30, 20, 255))
        d.ellipse([ex - 3, ey - 2, ex + 3, ey + 4], fill=(255, 220, 160, 255))
        d.line([ex + sx * 6, ey + 28, ex + sx * 10, ey + 84], fill=(20, 4, 4, 220), width=3)    # schwarze Tränen
    # Mund mit Zähnen
    mx0, mx1, my0, my1 = cx - 62, cx + 62, cy + 44, cy + 104
    d.ellipse([mx0, my0, mx1, my1], fill=(10, 2, 2, 255))
    for k in range(10):
        tx = mx0 + 10 + k * 10.4
        d.polygon([(tx, my0 + 8), (tx + 8, my0 + 8), (tx + 4, my0 + 26)], fill=(232, 226, 200, 255))
        d.polygon([(tx + 2, my1 - 8), (tx + 10, my1 - 8), (tx + 6, my1 - 24)], fill=(222, 216, 190, 255))
    # roter Schimmer und Vignette
    glow = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([cx - 150, cy - 160, cx + 150, cy + 170], fill=(160, 0, 0, 90))
    glow = glow.filter(ImageFilter.GaussianBlur(30))
    out = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    out.alpha_composite(glow)
    out.alpha_composite(img)
    return np.asarray(out, dtype=np.float64) / 255.0


def _menu(reg, name, cv, x, top):
    h = cv.shape[0]
    asc = ascent_for('menu', top)
    units = max(h, asc)
    c = px.canvas(cv.shape[1], units)
    px.over(c, cv, 0, 0)
    if c.shape[1] > 256 or c.shape[0] > 256:
        return reg.bitmap_wide(name, c, 'menu', top, height=units, x=x)
    return reg.bitmap(name, c, 'menu', top, height=units, x=x)


def _fs2(reg, name, cv):
    reg.bitmap_wide(name, cv, 'title', -64, height=128)


def build(reg):
    """Jumpscare und die Nachwirkungen hinter dem Menü, wenn eine Szene (gen_cine.py) vorbei ist."""
    _fs2(reg, 'fx_jumpscare', jumpscare())
    for k in range(4):
        _menu(reg, 'sx_halo_%d' % k, halo(k), CARD_M[0] - 42, -14)
    for k in range(8):
        _fs2(reg, 'fx_feathers_%d' % k, sfeathers(k))
    for k in range(FLAME_N):
        _fs2(reg, 'fx_mflame_1_%d' % k, mflame(1, k))
    _fs2(reg, 'fx_cfog_1', cfog(1))
