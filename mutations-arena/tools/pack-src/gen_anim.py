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


def rgba8(col, a=None):
    return tuple(int(round(v * 255)) for v in col[:3]) + (int(round((col[3] if a is None else a) * 255)),)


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

def sdark(level):
    """Welt verdunkelt sich mit jedem Herzschlag (0..4)."""
    c = px.canvas(F1W, F1H)
    a = [0.18, 0.32, 0.48, 0.62, 0.78][level]
    px.over(c, px.tint_mask(np.full((F1H, F1W), a), hexc('#02030A')))
    px.over(c, vignette(F1W, F1H, 60, 1.4, 0.5 + level * 0.1, hexc('#000000')))
    return c


def sbeat(k):
    """Herzschlag-Flackern: schwarz + dunkelrote Vignette, k=0 am stärksten."""
    c = px.canvas(F1W, F1H)
    black = [0.72, 0.45, 0.22, 0.08][k]
    red = [0.85, 0.62, 0.38, 0.16][k]
    px.over(c, px.tint_mask(np.full((F1H, F1W), black), hexc('#000000')))
    d = dist(F1W, F1H, F1W / 2, F1H / 2) / (F1W * 0.55)
    px.over(c, px.tint_mask(px.quant(np.clip(d, 0, 1) ** 1.6, 10) * red, hexc('#780018')))
    return c


def sring(k):
    """Lichtring um die Karte bei jedem Schlag (wird größer und blasser)."""
    W = H = 200
    r = [30, 50, 70, 92][k]
    a = [0.9, 0.7, 0.45, 0.22][k]
    d = dist(W, H, W / 2, H / 2)
    ring = np.clip(1 - np.abs(d - r) / 5, 0, 1)
    c = px.canvas(W, H)
    px.over(c, px.tint_mask(px.quant(np.clip(1 - np.abs(d - r) / 14, 0, 1) ** 2, 5) * a * 0.5, hexc('#FF6BD5')))
    px.over(c, px.tint_mask(px.quant(ring, 6) * a, hexc('#4DFFF3')))
    return c


def ssuck(k):
    """Lichtteilchen werden in die Karte gesogen."""
    W = H = 200
    c = px.canvas(W, H)
    R = rng(3)
    for i in range(32):
        ang = i * (2 * math.pi / 32) + R.rand() * 0.2
        rr = (95 - ((k * 22 + R.rand() * 60) % 85))
        x, y = W / 2 + math.cos(ang) * rr, H / 2 + math.sin(ang) * rr
        col = WHITE if i % 2 else PRISM[i % 5]
        for t in range(5):
            xx, yy = x + math.cos(ang) * t * 1.4, y + math.sin(ang) * t * 1.4
            px.put(c, int(xx), int(yy), (col[0], col[1], col[2], 1 - t * 0.18))
    px.over(c, glow_of(c, 2, 2.0, hexc('#BFFFFA')), 0, 0)
    return c


def swhite(k):
    c = px.canvas(F1W, F1H)
    a = [0.96, 0.72, 0.42, 0.16][k]
    d = dist(F1W, F1H, *CARD_FS1) / (F1W * 0.6)
    base = px.tint_mask(np.full((F1H, F1W), a), WHITE)
    px.over(c, base)
    px.over(c, px.tint_mask(px.quant(np.clip(d, 0, 1), 6) * a * 0.5, hexc('#FFC8F2')))
    return c


def swave(k):
    """Prisma-Druckwellen + Splitter aus der Karte (2 px/Einheit)."""
    c = px.canvas(F2W, F2H)
    cx, cy = CARD_FS2
    d = dist(F2W, F2H, cx, cy)
    fade = 1 - k / 6
    for j, col in enumerate((WHITE, hexc('#FF6BD5'), hexc('#8B7BFF'))):
        r = 18 + (k - j * 0.7) * 46
        if r <= 0:
            continue
        ring = np.clip(1 - np.abs(d - r) / (7 + k), 0, 1) ** 1.5
        px.over(c, px.tint_mask(px.quant(ring, 6) * fade * 0.9, col))
    R = rng(17)
    for i in range(44):
        ang = i * (2 * math.pi / 44) + R.rand() * 0.15
        sp = 0.6 + R.rand() * 0.8
        rr = 14 + k * 46 * sp
        x, y = cx + math.cos(ang) * rr, cy + math.sin(ang) * rr
        s = max(2, int(7 - k + R.rand() * 3))
        col = PRISM[i % 5]
        for yy in range(-s, s + 1):
            for xx in range(-s, s + 1):
                if abs(xx) + abs(yy) <= s:
                    px.put(c, int(x + xx), int(y + yy), (col[0], col[1], col[2], fade))
    px.over(c, glow_of(c, 3, 1.4, hexc('#FFFFFF')), 0, 0)
    return c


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


def _wing(rot, scale, shift):
    """Linker Flügel (Schulter rechts), 160x180. rot in Grad (negativ = nach oben), scale 0..1, shift px nach rechts."""
    W, H = 160, 180
    sx0, sy0 = 152 + shift, 112
    rows = [(11, 118, 62, -6, 64, 16), (9, 82, 44, 2, 58, 14), (7, 52, 30, 12, 52, 12)]

    def draw(d, s):
        cr, sr = math.cos(math.radians(rot)), math.sin(math.radians(rot))

        def tf(x, y):
            x, y = (x - sx0) * scale, (y - sy0) * scale
            return ((sx0 + x * cr - y * sr) * s, (sy0 + x * sr + y * cr) * s)

        for (n, L0, L1, a0, a1, wd0) in rows:
            for k in range(n):
                t = k / (n - 1)
                L = L0 + (L1 - L0) * t
                ang = math.radians(-40 - (a0 + (a1 - a0) * t) * 1.5)
                wd = wd0 * (1 - 0.25 * t)
                pts = []
                for u in np.linspace(0, 1, 10):
                    pts.append((wd * 0.5 * math.sin(u * math.pi) * (1.1 - u * 0.3), -L * u))
                for u in np.linspace(1, 0, 10):
                    pts.append((-wd * 0.5 * math.sin(u * math.pi) * (1.1 - u * 0.3), -L * u))
                ca, sa = math.cos(ang), math.sin(ang)
                P = [tf(sx0 + x * ca - y * sa, sy0 + x * sa + y * ca) for x, y in pts]
                d.polygon(P, fill=(255, 252, 238, 255), outline=(222, 200, 140, 255))
                tip = tf(sx0 - (-L * 0.92) * sa, sy0 + (-L * 0.92) * ca)
                d.line([tf(sx0, sy0), tip], fill=(232, 214, 160, 200), width=max(1, s // 3))
        # Deckfedern an der Schulter
        d.polygon([tf(sx0 - 17 + math.cos(u) * 23, sy0 - 6 + math.sin(u) * 20) for u in np.linspace(0, 2 * math.pi, 24)], fill=(255, 250, 230, 255))
    c = ss(W, H, draw, 3)
    out = px.canvas(W, H)
    px.over(out, glow_of(c, 4, 1.5, hexc('#FFECAA')), 0, 0)
    px.over(out, c, 0, 0)
    return out


def wing_frames():
    # 10 Bilder Ausklappen (weich auslaufend), 16 Bilder Flügelschlag – je ein Bild pro Tick
    emerge = []
    for i in range(10):
        t = (i + 1) / 10
        e = 1 - (1 - t) ** 3
        emerge.append((-55 * (1 - e), 0.3 + 0.7 * e, -90 * (1 - e)))
    flap = []
    for i in range(16):
        c = math.cos(2 * math.pi * i / 16)
        flap.append((-3 + 3 * c, 1.0 + 0.006 * (1 - c), 0))
    return [_wing(*e) for e in emerge], [_wing(*f) for f in flap]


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


def holy():
    W, H = 90, 140
    c = px.canvas(W, H)
    X, Y = np.meshgrid(np.arange(W) + 0.5, np.arange(H) + 0.5)
    half = 10 + (Y / H) * 34
    inside = np.clip(1 - np.abs(X - W / 2) / half, 0, 1)
    a = px.quant(inside ** 0.8 * (0.1 + 0.25 * (Y / H)), 6)
    px.over(c, px.tint_mask(a, hexc('#FFF4C8')))
    return c


# =====================================================================================
# MYTHISCH
# =====================================================================================

def mheat(level):
    c = px.canvas(F1W, F1H)
    px.over(c, px.tint_mask(np.full((F1H, F1W), 0.06 + level * 0.07), hexc('#FF4A14')))
    Y = px.field(F1W, F1H, lambda X, Y: Y)
    up = px.quant(np.clip((Y - (F1H * (0.95 - level * 0.12))) / (F1H * 0.5), 0, 1), 8)
    px.over(c, px.tint_mask(up * (0.25 + level * 0.1), hexc('#FF7A1A')))
    px.over(c, vignette(F1W, F1H, 50, 1.3, 0.3 + level * 0.08, hexc('#3A0606')))
    return c


def mpulse(k):
    c = px.canvas(F1W, F1H)
    a = [0.8, 0.5, 0.22][k]
    d = dist(F1W, F1H, F1W / 2, F1H * 0.6) / (F1W * 0.5)
    px.over(c, px.tint_mask(px.quant(np.clip(d, 0, 1) ** 1.3, 8) * a, hexc('#FF4614')))
    px.over(c, px.tint_mask(np.full((F1H, F1W), a * 0.15), hexc('#FFB13B')))
    return c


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


def meclipse():
    c = px.canvas(F1W, F1H)
    px.over(c, px.tint_mask(np.full((F1H, F1W), 0.86), hexc('#12020A')))
    px.over(c, vignette(F1W, F1H, 40, 1.2, 0.6, hexc('#000000')))
    return c


def msun(k, alpha=1.0):
    """Sonne links neben dem Menü: Granulation, Flecken, Randverdunklung, Korona, Protuberanzen, Plasmaausbrüche."""
    W, H = 170, 170
    cx, cy, r = 85, 85, 40
    c = px.canvas(W, H)
    d = dist(W, H, cx, cy)
    # Korona
    cor = np.clip(1 - (d - r) / 46, 0, 1) * (d > r - 2)
    px.over(c, px.tint_mask(px.quant(cor ** 1.6, 6) * 0.7 * (0.9 + 0.1 * math.sin(k * 1.6)), hexc('#FFB43A')))
    Yg, Xg = np.mgrid[0:H, 0:W] + 0.5
    theta = (np.degrees(np.arctan2(Xg - cx, -(Yg - cy))) + k * 2) % 15
    streak = (theta < 3) * np.clip(1 - (d - r) / 30, 0, 1) * (d > r)
    px.over(c, px.tint_mask(px.quant(streak, 4) * 0.35, hexc('#FFE9A0')))

    # Protuberanzen (Plasmabögen) am Rand
    def draw(dr, s):
        R = rng(77)
        for i in range(7):
            a0 = R.rand() * 2 * math.pi
            grow = ((k + i) % 4) / 3
            hgt = (10 + R.rand() * 16) * (0.5 + 0.6 * grow)
            span = 0.25 + R.rand() * 0.2
            pts_o, pts_i = [], []
            for u in np.linspace(0, 1, 16):
                aa = a0 - span / 2 + span * u
                hh = math.sin(u * math.pi) * hgt
                pts_o.append(((cx + math.sin(aa) * (r + hh + 2)) * s, (cy - math.cos(aa) * (r + hh + 2)) * s))
                pts_i.append(((cx + math.sin(aa) * (r + hh - 3)) * s, (cy - math.cos(aa) * (r + hh - 3)) * s))
            alpha8 = int(255 * (1.0 - 0.5 * grow))
            dr.polygon(pts_o + pts_i[::-1], fill=(255, 120, 40, alpha8))
        # Plasmaausbrüche
        for j in range(4):
            a0 = [-0.9, -2.1, 2.6, 0.5][j]
            for q in range(7):
                rr = r + 8 + ((k * 7 + q * 9 + j * 5) % 48)
                aa = a0 + (q - 3) * 0.06
                x, y = cx + math.sin(aa) * rr, cy - math.cos(aa) * rr
                sz = max(1, 3 - (rr - r) / 20)
                dr.ellipse([(x - sz) * s, (y - sz) * s, (x + sz) * s, (y + sz) * s], fill=(255, 220, 120, 220))
    px.over(c, ss(W, H, draw, 3))
    # Scheibe mit Randverdunklung
    t = np.clip(d / r, 0, 1)
    disk = np.zeros((H, W, 4))
    stops = [(0, '#FFFBE6'), (0.35, '#FFE38A'), (0.6, '#FFB43A'), (0.8, '#FF7A1A'), (0.93, '#E0401A'), (1, '#A8180C')]
    for i in range(3):
        disk[..., i] = np.interp(t, [p for p, _ in stops], [hexc(h)[i] for _, h in stops])
    disk[..., 3] = (d <= r).astype(float)
    # Granulation (wandert pro Bild)
    R = rng(5)
    noise = R.rand(H // 3 + 4, W // 3 + 4)
    nz = np.kron(noise, np.ones((3, 3)))
    off = k % 3
    nz = nz[off:off + H, off:off + W]
    for i in range(3):
        disk[..., i] *= 0.84 + 0.16 * nz
    for (sx, sy, sr) in ((-12, -6, 4), (14, 10, 3), (4, -18, 2)):
        m = dist(W, H, cx + sx, cy + sy) < sr
        disk[m, 0], disk[m, 1], disk[m, 2] = 0.35, 0.09, 0.03
    px.over(c, disk)
    # Aufblitzen einer Eruption
    if k == 2:
        px.over(c, px.tint_mask(px.quant(np.clip(1 - dist(W, H, cx + 18, cy - 26) / 12, 0, 1), 4), WHITE))
    if alpha < 1:
        c[..., 3] *= alpha
    return c


METEOR_START = (300, -66)


def meteor(k, n=8):
    """Meteor auf dem Weg zur mittleren Karte. Gibt (Leinwand, x, top) zurück."""
    t = ((k + 1) / n) ** 1.5
    tx, ty = CARD_M
    x = METEOR_START[0] + (tx - METEOR_START[0]) * t
    y = METEOR_START[1] + (ty - METEOR_START[1]) * t
    W, H = 170, 120
    ox, oy = 40, 80        # Lage des Gesteins in der Leinwand
    dx, dy = METEOR_START[0] - tx, METEOR_START[1] - ty
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    scale = 0.7 + 0.5 * t
    c = px.canvas(W, H)

    def draw(d, s):
        R = rng(9 + k)
        # Schweif aus Feuerwolken: weißglühend -> orange -> rot -> Rauch
        for i in range(16, -1, -1):
            u = i / 16
            dd = 6 + u * 120
            rr = (4 + u * 12) * scale
            jx, jy = (R.rand() - 0.5) * 6 * u, (R.rand() - 0.5) * 6 * u
            px_, py_ = ox + ux * dd + jx, oy + uy * dd + jy
            if u < 0.2:
                col = (255, 250, 220, 240)
            elif u < 0.45:
                col = (255, 170, 50, 220)
            elif u < 0.7:
                col = (230, 60, 30, 170)
            else:
                col = (70, 40, 40, int(150 * (1.2 - u)))
            d.ellipse([(px_ - rr) * s, (py_ - rr) * s, (px_ + rr) * s, (py_ + rr) * s], fill=col)
        # Funken
        for i in range(10):
            dd = 10 + R.rand() * 100
            px_, py_ = ox + ux * dd + (R.rand() - 0.5) * 24, oy + uy * dd + (R.rand() - 0.5) * 24
            d.rectangle([px_ * s, py_ * s, (px_ + 2) * s, (py_ + 1) * s], fill=(255, 225, 120, 255))
        # Gesteinskern mit glühenden Rissen
        rr = 9 * scale
        d.ellipse([(ox - rr) * s, (oy - rr) * s, (ox + rr) * s, (oy + rr) * s], fill=(58, 34, 24, 255))
        for i in range(3):
            a = R.rand() * 6.28
            d.line([((ox + math.cos(a) * rr * 0.2) * s, (oy + math.sin(a) * rr * 0.2) * s),
                    ((ox + math.cos(a + 0.5) * rr * 0.9) * s, (oy + math.sin(a + 0.5) * rr * 0.9) * s)], fill=(255, 154, 26, 255), width=max(1, s))
    px.over(c, ss(W, H, draw, 3))
    halo_ = px.tint_mask(px.quant(np.clip(1 - dist(W, H, ox, oy) / (24 * scale), 0, 1), 5) * 0.8, hexc('#FFE9A0'))
    out = px.canvas(W, H)
    px.over(out, halo_)
    px.over(out, c)
    return out, int(round(x - ox)), int(round(y - oy))


def mgold(k):
    c = px.canvas(F1W, F1H)
    a = [0.95, 0.6, 0.25][k]
    px.over(c, px.tint_mask(np.full((F1H, F1W), a), hexc('#FFF3C4')))
    d = dist(F1W, F1H, *CARD_FS1) / (F1W * 0.55)
    px.over(c, px.tint_mask(px.quant(np.clip(d, 0, 1), 6) * a * 0.6, hexc('#FF7A1A')))
    return c


def mfwave(k):
    c = px.canvas(F2W, F2H)
    cx, cy = CARD_FS2
    d = dist(F2W, F2H, cx, cy)
    fade = 1 - k / 5
    r = 20 + k * 52
    ring = np.clip(1 - np.abs(d - r) / (12 + k * 3), 0, 1)
    col = np.zeros((F2H, F2W, 4))
    t = px.quant(np.clip((d - r + 14) / 28, 0, 1), 5)
    for i, (a0, a1) in enumerate(zip(hexc('#FFF3C4'), hexc('#E8261E'))):
        col[..., i] = a0 + (a1 - a0) * t
    col[..., 3] = px.quant(ring ** 1.3, 6) * fade
    px.over(c, col)
    # Lichtsäule
    X = px.field(F2W, F2H, lambda X, Y: X)
    pillar = np.clip(1 - np.abs(X - cx) / (60 * (1 - k / 6)), 0, 1) * max(0, 1 - k / 3)
    px.over(c, px.tint_mask(px.quant(pillar, 6) * 0.85, hexc('#FFF3C4')))
    R = rng(51)
    for i in range(46):
        ang = R.rand() * 6.28
        rr = 10 + k * 50 * (0.5 + R.rand())
        x, y = cx + math.cos(ang) * rr, cy + math.sin(ang) * rr + k * k * 3
        s = max(1, 4 - k // 2)
        px.fill(c, int(x), int(y), s, s, (hexc('#FFD25A') if i % 2 else hexc('#FF7A1A'))[:3] + (fade,))
    return c


def mbanner(base, k):
    """MYTHISCH: weißglühend (k=0) kühlt zu Rot-Gold (k=3) ab."""
    c = base.copy()
    t = 1 - k / 3
    m = c[..., 3] > 0.5
    for i in range(3):
        c[..., i] = np.where(m, c[..., i] * (1 - t) + 1.0 * t, c[..., i])
    out = px.canvas(*c.shape[1::-1])
    if t > 0:
        px.over(out, glow_of(c, 4, 2.0, hexc('#FF7A1A')), 0, 0)
    px.over(out, c)
    return out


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


def cglitch(k):
    """Glitch-Streifen: verschobene Farbbänder, Pixelblöcke, Rauschen."""
    R = rng(100 + k)
    c = px.canvas(F2W, F2H)
    cols = [hexc('#8BFF3A'), hexc('#FF2BD6'), hexc('#4DFFF3'), hexc('#000000'), hexc('#6A2A8A'), hexc('#E6FFB8')]
    for b in range(6 + k % 3):
        y = int(40 + R.rand() * 180)
        h = int(3 + R.rand() * 22)
        col = cols[int(R.rand() * len(cols))]
        a = 0.45 + R.rand() * 0.4
        band = np.zeros((h, F2W, 4))
        band[..., 0], band[..., 1], band[..., 2] = col[:3]
        stripes = (R.rand(F2W) > 0.35).astype(float)
        noise = R.rand(h, F2W) > 0.25
        band[..., 3] = a * stripes[None, :] * noise
        px.over(c, band, 0, y)
        # Farbversatz-Kante
        px.fill(c, 0, y, F2W, 1, (cols[(int(R.rand() * 3))][:3]) + (0.8,))
    for i in range(16):
        x, y = int(R.rand() * F2W), int(30 + R.rand() * 200)
        w, h = int(6 + R.rand() * 50), int(2 + R.rand() * 12)
        col = cols[i % len(cols)]
        px.fill(c, x, y, w, h, col[:3] + (0.85,))
    return c


def cscan(k):
    R = rng(200 + k)
    c = px.canvas(F2W, F2H)
    Y = np.arange(F2H)[:, None] * np.ones((1, F2W))
    a = ((Y.astype(int) % 3) == 0).astype(float) * 0.22
    px.over(c, px.tint_mask(a, hexc('#000000')))
    noise = (R.rand(F2H, F2W) > 0.93).astype(float) * 0.35
    px.over(c, px.tint_mask(noise, hexc('#B9FF7A')))
    bar = ((k * 40) % F2H)
    px.over(c, px.tint_mask(np.clip(1 - np.abs(Y - bar) / 12, 0, 1) * 0.12, hexc('#E6FFB8')))
    return c


HAND = [(22, 160), (20, 84), (18, 70), (8, 58), (6, 44), (4, 36), (12, 34), (16, 42), (24, 60), (22, 14), (22, 6), (31, 6), (31, 14),
        (33, 54), (36, 6), (36, -2), (46, -2), (46, 6), (45, 54), (51, 12), (52, 4), (61, 5), (60, 13), (55, 60), (63, 30), (65, 22),
        (74, 24), (72, 32), (62, 84), (58, 104), (56, 130), (58, 160)]
HANDS = [(130, 36, -10), (165, 30, 6), (200, 40, -4), (290, 38, 5), (330, 32, -7), (365, 40, 9), (240, 26, 2)]


def chands(level, sway):
    rise = (1 - (level + 1) / 4) * 70

    def draw(d, s):
        for i, (x0, w, rot) in enumerate(HANDS):
            sc = w / 80
            r = math.radians(rot + (5 if sway else -5) * (1 if i % 2 else -1))
            cr, sr = math.cos(r), math.sin(r)
            base_y = F2H - 40 + rise + (i % 3) * 6
            P = []
            for hx, hy in HAND:
                xx, yy = (hx - 40) * sc, (hy - 160) * sc
                P.append(((x0 + xx * cr - yy * sr) * s, (base_y + xx * sr + yy * cr) * s))
            d.polygon(P, fill=(18, 34, 10, 240), outline=(150, 255, 90, 255), width=max(1, s))
    return ss(F2W, F2H, draw, 2)


def cflash(k):
    c = px.canvas(F1W, F1H)
    a = [0.95, 0.65, 0.3][k]
    d = dist(F1W, F1H, *CARD_FS1) / (F1W * 0.5)
    t = px.quant(np.clip(d, 0, 1), 8)
    col = np.zeros((F1H, F1W, 4))
    for i, (a0, a1) in enumerate(zip(hexc('#B9FF7A'), hexc('#050208'))):
        col[..., i] = a0 + (a1 - a0) * np.clip(t * 2.2, 0, 1)
    col[..., 3] = a
    px.over(c, col)
    return c


def _ghost(d, s, x, y, sc, a):
    w, h = 13 * sc, 16 * sc
    d.ellipse([(x - w / 2) * s, (y - h / 2) * s, (x + w / 2) * s, (y + h / 2) * s], fill=(200, 255, 170, int(230 * a)))
    d.polygon([((x - w / 2) * s, y * s), ((x + w / 2) * s, y * s), ((x + 1) * s, (y + h * 1.3) * s), ((x - 1) * s, (y + h * 1.1) * s)],
              fill=(139, 255, 58, int(150 * a)))
    for ex in (-3, 2):
        d.rectangle([(x + ex * sc) * s, (y - 2 * sc) * s, (x + (ex + 2) * sc) * s, (y + 1 * sc) * s], fill=(11, 20, 5, int(255 * a)))


def csouls(k):
    R = rng(70)
    cx, cy = CARD_FS2
    items = [(R.rand() - 0.5, 0.6 + R.rand() * 0.8, R.rand() * 6.28) for _ in range(16)]

    def draw(d, s):
        for i, (spread, sp, ph) in enumerate(items):
            t = k / 5
            x = cx + spread * 300 * t + math.sin(ph + k * 0.9) * 14
            y = cy - t * 170 * sp
            _ghost(d, s, x, y, 0.8 + t * 0.6, 1 - t * 0.7)
    c = ss(F2W, F2H, draw, 3)
    out = px.canvas(F2W, F2H)
    px.over(out, glow_of(c, 4, 1.4, hexc('#8BFF3A')))
    px.over(out, c)
    return out


def runes(k, bright):
    W = H = 156
    cx = cy = 78
    rot = k * 7.5

    def draw(d, s):
        a = 255 if bright else 120
        for r, wdt, col in ((74, 2, (139, 255, 58, a)), (69, 1, (62, 122, 26, a)), (58, 1, (139, 255, 58, a))):
            d.ellipse([(cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s], outline=col, width=max(1, wdt * s))
        for i in range(24):
            ang = math.radians(i * 15 + rot)
            x, y = cx + math.sin(ang) * 64, cy - math.cos(ang) * 64
            g = i % 4
            ca, sa = math.cos(ang), math.sin(ang)
            segs = [[(0, -4), (0, 4)], [(0, -4), (3, -1)], [(-2, 4), (0, -4), (2, 4)], [(-2, -4), (2, 0), (-2, 4)]][g]
            P = [((x + px_ * ca - py * sa) * s, (y + px_ * sa + py * ca) * s) for px_, py in segs]
            d.line(P, fill=(185, 255, 122, a), width=max(1, s))
        for i in range(36):
            ang = math.radians(i * 10 - rot * 1.5)
            r0, r1 = 50, 50 - (5 if i % 3 == 0 else 2)
            d.line([((cx + math.sin(ang) * r0) * s, (cy - math.cos(ang) * r0) * s), ((cx + math.sin(ang) * r1) * s, (cy - math.cos(ang) * r1) * s)],
                   fill=(139, 255, 58, a), width=max(1, s))
        for off in (0, 60):
            P = [((cx + math.sin(math.radians(off - rot * 1.5 + j * 120)) * 50) * s, (cy - math.cos(math.radians(off - rot * 1.5 + j * 120)) * 50) * s) for j in range(3)]
            d.polygon(P, outline=(106, 42, 138, a))
    c = ss(W, H, draw, 3)
    out = px.canvas(W, H)
    if bright:
        px.over(out, glow_of(c, 3, 1.5, hexc('#8BFF3A')))
    px.over(out, c)
    return out


def chains(k):
    W, H = 80, 124
    j = 1 if k else 0

    def draw(d, s):
        for sx in (1, -1):
            x0, y0 = (40 - sx * 34, 4)
            x1, y1 = (40 + sx * 34, 118)
            n = 13
            ang = math.atan2(y1 - y0, x1 - x0)
            for i in range(n):
                t = i / (n - 1)
                x, y = x0 + (x1 - x0) * t + (j if i % 2 else -j), y0 + (y1 - y0) * t
                flat = i % 2 == 1
                lw, lh = (8, 2.5) if flat else (8, 5)
                ca, sa = math.cos(ang), math.sin(ang)
                pts = []
                for u in np.linspace(0, 2 * math.pi, 20):
                    ex, ey = math.cos(u) * lw, math.sin(u) * lh
                    pts.append(((x + ex * ca - ey * sa) * s, (y + ex * sa + ey * ca) * s))
                d.polygon(pts, outline=(154, 191, 138, 255), width=max(1, 2 * s // 2))
    c = ss(W, H, draw, 3)
    out = px.canvas(W, H)
    px.over(out, glow_of(c, 2, 1.5, hexc('#8BFF3A')))
    px.over(out, c)
    return out


def vortex(k):
    W = H = 200
    cx = cy = 100
    R0 = 95 * (1 - k * 0.18)
    d = dist(W, H, cx, cy)
    Yg, Xg = np.mgrid[0:H, 0:W] + 0.5
    ang = np.degrees(np.arctan2(Xg - cx, -(Yg - cy)))
    spiral = (ang + d * 3.2 - k * 40) % 45
    arm_g = (spiral < 12).astype(float)
    arm_v = ((spiral >= 22) & (spiral < 32)).astype(float)
    inside = np.clip(1 - d / R0, 0, 1)
    c = px.canvas(W, H)
    px.over(c, px.tint_mask(px.quant(inside ** 0.6, 5) * arm_v * 0.85, hexc('#6A2A8A')))
    px.over(c, px.tint_mask(px.quant(inside ** 0.6, 5) * arm_g * 0.85, hexc('#8BFF3A')))
    px.over(c, px.tint_mask(px.quant(np.clip(1 - d / (R0 * 0.25), 0, 1), 4), hexc('#E6FFB8')))
    return c


def shatter(k):
    W = H = 220
    cx, cy = 110, 110

    def draw(d, s):
        R = rng(88)
        for i in range(26):
            ang = R.rand() * 6.28
            r = 10 + R.rand() * 40 + k * (30 + R.rand() * 30)
            x, y = cx + math.cos(ang) * r, cy + math.sin(ang) * r + k * k * 2
            a = int(255 * (1 - k / 4))
            rot = ang + k * 1.2
            pts = []
            for u in np.linspace(0, 2 * math.pi, 16):
                ex, ey = math.cos(u) * 6, math.sin(u) * 3.5
                pts.append(((x + ex * math.cos(rot) - ey * math.sin(rot)) * s, (y + ex * math.sin(rot) + ey * math.cos(rot)) * s))
            d.polygon(pts, outline=(154, 191, 138, a), width=max(1, s))
    c = ss(W, H, draw, 3)
    out = px.canvas(W, H)
    px.over(out, glow_of(c, 2, 1.5, hexc('#8BFF3A')))
    px.over(out, c)
    return out


def banner_glitch(base, k):
    """VERFLUCHT mit Farbversatz (k=1,2) – k=0 unverändert."""
    if k == 0:
        return base
    H, W = base.shape[:2]
    out = px.canvas(W + 8, H)
    off = [0, 3, -4][k]
    mag = base.copy()
    mag[..., 0], mag[..., 1], mag[..., 2] = 1.0, 0.17, 0.84
    mag[..., 3] *= 0.7
    grn = base.copy()
    grn[..., 0], grn[..., 1], grn[..., 2] = 0.55, 1.0, 0.23
    grn[..., 3] *= 0.7
    px.over(out, mag, 4 - off, 0)
    px.over(out, grn, 4 + off, 0)
    b2 = base.copy()
    # Streifen verschoben
    y0 = H // 3 if k == 1 else H // 2
    b2[y0:y0 + 3] = np.roll(b2[y0:y0 + 3], 5 * (1 if k == 1 else -1), axis=1)
    px.over(out, b2, 4, 0)
    return out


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


def _fs1(reg, name, cv):
    reg.bitmap(name, cv, 'title', -64, height=128)


def _fs2(reg, name, cv):
    reg.bitmap_wide(name, cv, 'title', -64, height=128)


def build(reg, font, curse_banner, myth_banner):
    _fs2(reg, 'fx_jumpscare', jumpscare())
    # ---- Secret
    for lv in range(5):
        _fs1(reg, 'fx_sdark_%d' % lv, sdark(lv))
    for k in range(4):
        _fs1(reg, 'fx_sbeat_%d' % k, sbeat(k))
        _fs1(reg, 'fx_swhite_%d' % k, swhite(k))
        _menu(reg, 'sx_ring_%d' % k, sring(k), CARD_M[0] - 100, CARD_M[1] - 100)
        _menu(reg, 'sx_suck_%d' % k, ssuck(k), CARD_M[0] - 100, CARD_M[1] - 100)
        _menu(reg, 'sx_halo_%d' % k, halo(k), CARD_M[0] - 42, -12)
    for k in range(6):
        _fs2(reg, 'fx_swave_%d' % k, swave(k))
    for k in range(8):
        _fs2(reg, 'fx_feathers_%d' % k, sfeathers(k))
    emerge, flap = wing_frames()
    for i, w in enumerate(emerge + flap):
        nm = ('e%d' % i) if i < len(emerge) else ('f%d' % (i - len(emerge)))
        _menu(reg, 'sx_wing_l_' + nm, w, 4 - w.shape[1], -24)
        _menu(reg, 'sx_wing_r_' + nm, w[:, ::-1].copy(), 172, -24)
    _menu(reg, 'sx_holy', holy(), CARD_M[0] - 45, -30)
    # ---- Mythisch
    for lv in range(5):
        _fs1(reg, 'fx_mheat_%d' % lv, mheat(lv))
    for k in range(3):
        _fs1(reg, 'fx_mpulse_%d' % k, mpulse(k))
        _fs1(reg, 'fx_mgold_%d' % k, mgold(k))
    for lv in range(4):
        for k in range(FLAME_N):
            _fs2(reg, 'fx_mflame_%d_%d' % (lv, k), mflame(lv, k))
    _fs1(reg, 'fx_meclipse', meclipse())
    for k in range(4):
        _menu(reg, 'mx_sun_%d' % k, msun(k), -168, -24)
    for k, a in enumerate((0.3, 0.65)):
        _menu(reg, 'mx_sunin_%d' % k, msun(0, a), -168, -24)
    for k in range(8):
        cv, x, top = meteor(k)
        _menu(reg, 'mx_meteor_%d' % k, cv, x, top)
    for k in range(5):
        _fs2(reg, 'fx_mfwave_%d' % k, mfwave(k))
    for k in range(4):
        mb = mbanner(myth_banner, k)
        _menu(reg, 'mx_banner_%d' % k, mb, 88 - mb.shape[1] // 2, 70 - mb.shape[0] // 2)
    # ---- Verflucht
    for lv in range(5):
        _fs2(reg, 'fx_cfog_%d' % lv, cfog(lv))
    _fs2(reg, 'fx_cvoid', cfog(4, void=True))
    for k in range(12):
        _fs2(reg, 'fx_cglitch_%d' % k, cglitch(k))
    for k in range(3):
        _fs2(reg, 'fx_cscan_%d' % k, cscan(k))
        _fs1(reg, 'fx_cflash_%d' % k, cflash(k))
    for lv in range(4):
        for sw in range(2):
            _fs2(reg, 'fx_chands_%d_%d' % (lv, sw), chands(lv, sw))
    for k in range(6):
        _fs2(reg, 'fx_csouls_%d' % k, csouls(k))
    for k in range(4):
        _menu(reg, 'cx_runes_%d' % k, runes(k, True), CARD_M[0] - 78, CARD_M[1] - 78)
        _menu(reg, 'cx_runesd_%d' % k, runes(k, False), CARD_M[0] - 78, CARD_M[1] - 78)
        _menu(reg, 'cx_shatter_%d' % k, shatter(k), CARD_M[0] - 110, CARD_M[1] - 110)
    for k in range(2):
        _menu(reg, 'cx_chains_%d' % k, chains(k), CARD_M[0] - 40, CARD_M[1] - 62)
    for k in range(5):
        _menu(reg, 'cx_vortex_%d' % k, vortex(k), CARD_M[0] - 100, CARD_M[1] - 100)
    for k in range(3):
        bg = banner_glitch(curse_banner, k)
        _menu(reg, 'cx_banner_%d' % k, bg, 88 - bg.shape[1] // 2, 70 - bg.shape[0] // 2)
