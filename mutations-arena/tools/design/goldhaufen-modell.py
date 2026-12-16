"""Rendert das Goldhaufen-Modell (Quader im 16er-Modellraum) als Drehsprite.

Aufruf: pile.py <tex_dir> <out.png> [frames] [size]
Das gleiche Quader-Set wird später als Item-Modell ins Resource Pack übernommen.
"""
import math
import sys

import numpy as np
from PIL import Image

TEX = sys.argv[1]
OUT = sys.argv[2]
FRAMES = int(sys.argv[3]) if len(sys.argv) > 3 else 16
SIZE = int(sys.argv[4]) if len(sys.argv) > 4 else 192

gold = np.array(Image.open(TEX + '/block/gold_block.png').convert('RGB')).astype(np.float32)
raw = np.array(Image.open(TEX + '/item/raw_gold.png').convert('RGBA')).astype(np.float32)

# (cx, y0, cz, sx, sy, sz, rotY_deg, texture)
BOXES = []
# Unterste Lage: 6 Barren
for i, (x, z) in enumerate([(-3.4, -2.2), (0, -2.2), (3.4, -2.2), (-3.4, 2.2), (0, 2.2), (3.4, 2.2)]):
    BOXES.append((x, 0.0, z, 3.0, 2.2, 6.0, 0, 'gold'))
# zweite Lage quer: 4 Barren
for x in (-3.3, 3.3):
    for z in (-1.7, 1.7):
        BOXES.append((x * 0.55, 2.2, z, 6.0, 2.2, 3.0, 0, 'gold'))
# dritte Lage: 2 Barren
for x in (-1.6, 1.6):
    BOXES.append((x, 4.4, 0, 3.0, 2.2, 6.0, 0, 'gold'))
# Krone: Rohgold-Brocken oben
# Krone: separate, sich drehende Münze (eigenes ItemDisplay)
# Münzen rundherum
for k in range(9):
    a = k / 9 * math.tau + 0.4
    r = 7.2 + (k % 3) * 0.5
    BOXES.append((math.cos(a) * r, 0.0, math.sin(a) * r, 2.8, 0.7, 2.8, k * 23, 'coin'))
for k in range(4):
    a = k / 4 * math.tau + 1.1
    BOXES.append((math.cos(a) * 6.4, 0.7, math.sin(a) * 6.4, 2.6, 0.7, 2.6, k * 37 + 10, 'coin'))


def render(theta):
    n = SIZE
    img = np.zeros((n, n, 4), np.float32)
    depth = np.full((n, n), np.inf)
    pitch = math.radians(28)
    dist = 60.0
    # Kamera kreist um das Modell
    cam = np.array([math.sin(theta) * math.cos(pitch), math.sin(pitch), math.cos(theta) * math.cos(pitch)]) * dist
    cam[1] += 3.5
    target = np.array([0, 3.5, 0])
    fwd = target - cam
    fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    th = math.tan(math.radians(9.5))
    ys, xs = np.mgrid[0:n, 0:n]
    sx = (xs + 0.5 - n / 2) / (n / 2) * th
    sy = -(ys + 0.5 - n / 2 - n * 0.06) / (n / 2) * th
    dirs = fwd[None, None] + sx[..., None] * right + sy[..., None] * up
    dirs /= np.linalg.norm(dirs, axis=-1, keepdims=True)
    for (cx, y0, cz, bx, by, bz, rot, tex) in BOXES:
        r = math.radians(rot)
        c, s = math.cos(r), math.sin(r)
        # in lokale Box-Koordinaten drehen
        o = cam - np.array([cx, y0 + by / 2, cz])
        ol = np.array([c * o[0] + s * o[2], o[1], -s * o[0] + c * o[2]])
        dl = np.stack([c * dirs[..., 0] + s * dirs[..., 2], dirs[..., 1], -s * dirs[..., 0] + c * dirs[..., 2]], -1)
        half = np.array([bx, by, bz]) / 2
        with np.errstate(divide='ignore', invalid='ignore'):
            t1 = (-half - ol) / dl
            t2 = (half - ol) / dl
        tmin = np.nanmax(np.minimum(t1, t2), axis=-1)
        tmax = np.nanmin(np.maximum(t1, t2), axis=-1)
        hit = (tmax >= tmin) & (tmin > 0) & (tmin < depth)
        if not hit.any():
            continue
        p = ol + dl * tmin[..., None]
        ax = np.argmax(np.abs(p / half), axis=-1)
        u = np.where(ax == 0, p[..., 2], p[..., 0])
        v = np.where(ax == 1, p[..., 2], p[..., 1])
        # Rundmaske für Münzen
        if tex == 'coin':
            rr = np.sqrt(p[..., 0] ** 2 + p[..., 2] ** 2) / half[0]
            hit &= rr <= 1.0
        if tex == 'vcoin':
            rr = np.sqrt(p[..., 0] ** 2 + p[..., 1] ** 2) / half[0]
            hit &= rr <= 1.0
        if not hit.any():
            continue
        tu = (np.floor((u + 8) * 1.0) % 16).astype(int)
        tv = (np.floor((v + 8) * 1.0) % 16).astype(int)
        if tex == 'raw':
            col = raw[tv, tu, :3]
        else:
            col = gold[tv, tu]
        # Weltnormalen für Schattierung
        sign = np.take_along_axis(np.sign(p), ax[..., None], -1)[..., 0]
        shade = np.where(ax == 1, np.where(sign > 0, 1.0, 0.5), 0.0)
        nx = np.where(ax == 0, sign, 0.0)
        nz = np.where(ax == 2, sign, 0.0)
        wx = c * nx - s * nz
        side = np.where(np.abs(wx) > 0.7, 0.62, 0.8)
        shade = np.where(ax == 1, shade, side)
        col = col * shade[..., None]
        if tex in ('coin', 'vcoin'):
            ring = (rr > 0.62) & (rr < 0.8)
            col = np.where(ring[..., None], col * 0.72, col)
            col = np.where((rr < 0.3)[..., None], np.minimum(col * 1.18, 255), col)
        else:
            # Kanten der Barren abdunkeln
            fu = np.where(ax == 0, p[..., 2] / half[2], p[..., 0] / half[0])
            fv = np.where(ax == 1, p[..., 2] / half[2], p[..., 1] / half[1])
            hu = np.where(ax == 0, half[2], half[0])
            hv = np.where(ax == 1, half[2], half[1])
            edge = ((1 - np.abs(fu)) * hu < 0.45) | ((1 - np.abs(fv)) * hv < 0.45)
            col = np.where(edge[..., None], col * 0.74, col)
        # Kanten leicht abdunkeln (Pixel-Look wie MC-Modelle)
        img[hit, :3] = col[hit]
        img[hit, 3] = 255
        depth[hit] = tmin[hit]
    return img


frames = [render(i / FRAMES * math.tau) for i in range(FRAMES)]
sheet = np.concatenate(frames, axis=1)
Image.fromarray(sheet.clip(0, 255).astype(np.uint8), 'RGBA').save(OUT)
print('ok', sheet.shape)
