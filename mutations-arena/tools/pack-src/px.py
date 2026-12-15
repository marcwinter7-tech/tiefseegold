"""Kleine Pixel-Grafik-Bibliothek für das Resource Pack (alles in GUI-Pixeln, keine Unschärfe).

Leinwand = numpy-Array (H, W, 4) float 0..1, nicht vormultipliziert. Weiche Verläufe (Leuchten, Strahlen)
werden pro Pixel berechnet und in wenige Stufen quantisiert, damit sie wie Pixel-Art wirken.
"""
import math

import numpy as np
from PIL import Image


def hexc(h, a=1.0):
    h = h.lstrip('#')
    return (int(h[0:2], 16) / 255, int(h[2:4], 16) / 255, int(h[4:6], 16) / 255, a)


def mix(c1, c2, t):
    return tuple(c1[i] * (1 - t) + c2[i] * t for i in range(4))


def canvas(w, h):
    return np.zeros((h, w, 4), dtype=np.float64)


def over(dst, src, x=0, y=0):
    """src über dst legen (Alpha-Compositing), src an Position x, y."""
    h, w = src.shape[:2]
    H, W = dst.shape[:2]
    x0, y0, x1, y1 = max(0, x), max(0, y), min(W, x + w), min(H, y + h)
    if x0 >= x1 or y0 >= y1:
        return dst
    s = src[y0 - y:y1 - y, x0 - x:x1 - x]
    d = dst[y0:y1, x0:x1]
    sa = s[..., 3:4]
    da = d[..., 3:4]
    oa = sa + da * (1 - sa)
    with np.errstate(invalid='ignore', divide='ignore'):
        oc = np.where(oa > 0, (s[..., :3] * sa + d[..., :3] * da * (1 - sa)) / oa, 0)
    d[..., :3] = oc
    d[..., 3:4] = oa
    return dst


def put(c, x, y, col):
    H, W = c.shape[:2]
    if 0 <= x < W and 0 <= y < H:
        src = np.array(col, dtype=np.float64).reshape(1, 1, 4)
        over(c, src, x, y)


def rect(c, x, y, w, h, col):
    if w <= 0 or h <= 0:
        return
    src = np.empty((h, w, 4))
    src[:] = col
    over(c, src, x, y)


def fill(c, x, y, w, h, col):
    """Ersetzt Pixel (kein Compositing)."""
    H, W = c.shape[:2]
    x0, y0, x1, y1 = max(0, x), max(0, y), min(W, x + w), min(H, y + h)
    if x0 < x1 and y0 < y1:
        c[y0:y1, x0:x1] = col


def clear(c, x, y, w, h):
    fill(c, x, y, w, h, (0, 0, 0, 0))


def outline(c, x, y, w, h, col, t=1):
    rect(c, x, y, w, t, col)
    rect(c, x, y + h - t, w, t, col)
    rect(c, x, y + t, t, h - 2 * t, col)
    rect(c, x + w - t, y + t, t, h - 2 * t, col)


def chamfer(c, x, y, w, h, n=1):
    """Pixel-Fase: Ecken um n Pixel abschneiden (transparent)."""
    for i in range(n):
        k = n - i
        clear(c, x, y + i, k, 1)
        clear(c, x + w - k, y + i, k, 1)
        clear(c, x, y + h - 1 - i, k, 1)
        clear(c, x + w - k, y + h - 1 - i, k, 1)


def quant(v, steps):
    return np.round(np.clip(v, 0, 1) * steps) / steps


def field(w, h, fn):
    """fn(X, Y) mit Pixelmitten-Koordinaten -> Array (h, w)."""
    ys, xs = np.mgrid[0:h, 0:w]
    return fn(xs + 0.5, ys + 0.5)


def gradient_box(c, x, y, w, h, stops, angle=135):
    """CSS-artiger linearer Verlauf (stops = [(pos, farbe), ...]) in die Box malen."""
    a = math.radians(angle)
    dx, dy = math.sin(a), -math.cos(a)
    L = abs(w * dx) + abs(h * dy)

    def f(X, Y):
        return ((X - w / 2) * dx + (Y - h / 2) * dy) / L + 0.5

    t = field(w, h, f)
    src = np.zeros((h, w, 4))
    for i in range(4):
        src[..., i] = np.interp(t, [p for p, _ in stops], [col[i] for _, col in stops])
    over(c, src, x, y)


def conic(w, h, stops, rot=0.0, cx=None, cy=None):
    """Kegelverlauf (CSS conic-gradient, Start oben, im Uhrzeigersinn), um rot (0..1) gedreht."""
    cx = w / 2 if cx is None else cx
    cy = h / 2 if cy is None else cy

    def f(X, Y):
        ang = (np.arctan2(X - cx, -(Y - cy)) / (2 * math.pi)) % 1.0
        return (ang - rot) % 1.0

    t = field(w, h, f)
    src = np.zeros((h, w, 4))
    for i in range(4):
        src[..., i] = np.interp(t, [p for p, _ in stops], [col[i] for _, col in stops])
    return src


def radial(w, h, cx, cy, r, inner, outer, steps=6, power=1.0):
    """Radiales Leuchten, in Stufen quantisiert (Pixel-Look)."""
    d = field(w, h, lambda X, Y: np.sqrt((X - cx) ** 2 + (Y - cy) ** 2) / r)
    t = quant(np.clip(d, 0, 1) ** power, steps)
    src = np.zeros((h, w, 4))
    for i in range(4):
        src[..., i] = inner[i] * (1 - t) + outer[i] * t
    return src


def glow_around(w, h, box, col, radius, strength=0.8, steps=5):
    """Weiches Leuchten außen um ein Rechteck box=(x, y, bw, bh) – quantisiert."""
    bx, by, bw, bh = box

    def f(X, Y):
        dx = np.maximum(np.maximum(bx - X, X - (bx + bw)), 0)
        dy = np.maximum(np.maximum(by - Y, Y - (by + bh)), 0)
        return np.sqrt(dx ** 2 + dy ** 2)

    d = field(w, h, f)
    a = quant(np.clip(1 - d / radius, 0, 1) ** 1.6, steps) * strength
    src = np.zeros((h, w, 4))
    src[..., 0], src[..., 1], src[..., 2] = col[0], col[1], col[2]
    src[..., 3] = a
    return src


def save(c, path, alpha_threshold=1 / 255):
    a = np.clip(c, 0, 1)
    img = (a * 255 + 0.5).astype(np.uint8)
    img[a[..., 3] < alpha_threshold] = 0
    Image.fromarray(img, 'RGBA').save(path, optimize=True)


def from_image(img):
    return np.asarray(img.convert('RGBA'), dtype=np.float64) / 255.0


def to_image(c):
    a = np.clip(c, 0, 1)
    img = (a * 255 + 0.5).astype(np.uint8)
    img[img[..., 3] == 0] = 0
    return Image.fromarray(img, 'RGBA')


def mul_alpha(c, f):
    c = c.copy()
    c[..., 3] *= f
    return c


def tint_mask(mask, col):
    """mask (h, w) 0..1 -> farbige Ebene."""
    h, w = mask.shape
    src = np.zeros((h, w, 4))
    src[..., 0], src[..., 1], src[..., 2] = col[0], col[1], col[2]
    src[..., 3] = mask * col[3]
    return src


# ---- winzige 3x5-Pixelschrift für Plaketten/Knöpfe (Großbuchstaben, Ziffern) ----
TINY = {
    'A': ['.#.', '#.#', '###', '#.#', '#.#'], 'B': ['##.', '#.#', '##.', '#.#', '##.'],
    'C': ['.##', '#..', '#..', '#..', '.##'], 'D': ['##.', '#.#', '#.#', '#.#', '##.'],
    'E': ['###', '#..', '##.', '#..', '###'], 'F': ['###', '#..', '##.', '#..', '#..'],
    'G': ['.##', '#..', '#.#', '#.#', '.##'], 'H': ['#.#', '#.#', '###', '#.#', '#.#'],
    'I': ['###', '.#.', '.#.', '.#.', '###'], 'J': ['..#', '..#', '..#', '#.#', '.#.'],
    'K': ['#.#', '#.#', '##.', '#.#', '#.#'], 'L': ['#..', '#..', '#..', '#..', '###'],
    'M': ['#.#', '###', '###', '#.#', '#.#'], 'N': ['#.#', '###', '###', '###', '#.#'],
    'O': ['.#.', '#.#', '#.#', '#.#', '.#.'], 'P': ['##.', '#.#', '##.', '#..', '#..'],
    'Q': ['.#.', '#.#', '#.#', '##.', '.##'], 'R': ['##.', '#.#', '##.', '#.#', '#.#'],
    'S': ['.##', '#..', '.#.', '..#', '##.'], 'T': ['###', '.#.', '.#.', '.#.', '.#.'],
    'U': ['#.#', '#.#', '#.#', '#.#', '###'], 'V': ['#.#', '#.#', '#.#', '#.#', '.#.'],
    'W': ['#.#', '#.#', '###', '###', '#.#'], 'X': ['#.#', '#.#', '.#.', '#.#', '#.#'],
    'Y': ['#.#', '#.#', '.#.', '.#.', '.#.'], 'Z': ['###', '..#', '.#.', '#..', '###'],
    'Ä': ['#.#', '.#.', '#.#', '###', '#.#'], 'Ö': ['#.#', '.#.', '#.#', '#.#', '.#.'],
    'Ü': ['#.#', '...', '#.#', '#.#', '###'],
    '0': ['###', '#.#', '#.#', '#.#', '###'], '1': ['.#.', '##.', '.#.', '.#.', '###'],
    '2': ['##.', '..#', '.#.', '#..', '###'], '3': ['##.', '..#', '.#.', '..#', '##.'],
    '4': ['#.#', '#.#', '###', '..#', '..#'], '5': ['###', '#..', '##.', '..#', '##.'],
    '6': ['.##', '#..', '###', '#.#', '###'], '7': ['###', '..#', '.#.', '.#.', '.#.'],
    '8': ['###', '#.#', '###', '#.#', '###'], '9': ['###', '#.#', '###', '..#', '##.'],
    '+': ['...', '.#.', '###', '.#.', '...'], '-': ['...', '...', '###', '...', '...'],
    '%': ['#.#', '..#', '.#.', '#..', '#.#'], '.': ['...', '...', '...', '...', '.#.'],
    '/': ['..#', '..#', '.#.', '#..', '#..'], ':': ['...', '.#.', '...', '.#.', '...'],
    '·': ['...', '...', '.#.', '...', '...'], '!': ['.#.', '.#.', '.#.', '...', '.#.'],
}
NARROW = {'I': ['#', '#', '#', '#', '#'], '1': ['.#', '##', '.#', '.#', '.#'], '.': ['.', '.', '.', '.', '#'],
          ':': ['.', '#', '.', '#', '.'], '!': ['#', '#', '#', '.', '#'], '·': ['.', '.', '#', '.', '.']}


def tiny_width(text, spacing=1):
    w = 0
    for ch in text:
        if ch == ' ':
            w += 2 + spacing
            continue
        g = NARROW.get(ch) or TINY[ch]
        w += len(g[0]) + spacing
    return max(0, w - spacing)


def tiny_text(c, x, y, text, col, spacing=1, shadow=None):
    for ch in text:
        if ch == ' ':
            x += 2 + spacing
            continue
        g = NARROW.get(ch) or TINY[ch]
        for gy, row in enumerate(g):
            for gx, p in enumerate(row):
                if p == '#':
                    if shadow:
                        put(c, x + gx + 1, y + gy + 1, shadow)
                    put(c, x + gx, y + gy, col)
        x += len(g[0]) + spacing
    return x


def sprite(c, x, y, rows, palette):
    """Kleine Pixel-Sprites aus Zeichen-Zeilen: palette = {zeichen: farbe}."""
    for gy, row in enumerate(rows):
        for gx, p in enumerate(row):
            if p in palette:
                put(c, x + gx, y + gy, palette[p])


def blur_mask(mask, r):
    """Einfache (separierbare) Box-Unschärfe mehrfach -> ~Gauß, nur für Leucht-Masken (danach quantisieren)."""
    m = mask.astype(np.float64)
    for _ in range(3):
        k = 2 * r + 1
        p = np.pad(m, ((0, 0), (r, r)))
        cs = np.cumsum(np.pad(p, ((0, 0), (1, 0))), axis=1)
        m = (cs[:, k:] - cs[:, :-k]) / k
        p = np.pad(m, ((r, r), (0, 0)))
        cs = np.cumsum(np.pad(p, ((1, 0), (0, 0))), axis=0)
        m = (cs[k:, :] - cs[:-k, :]) / k
    return m
