#!/usr/bin/env python3
"""
Lobby „Sternwarte über den Wolken“: Item-Modelle für die Himmels-Displays.

  lob_planet_*   Voxel-Planeten (Reihen-Quader, Farben über einen Streifen-Atlas je Planet)
  lob_moon_*     Monde, im Modell seitlich versetzt – das Plugin dreht sie um den Planeten
  lob_orrery_*   Planetenmodell im Sternenplatz: Arm + Stab + Kugel, um die Mitte drehbar
  lob_ring_*     Ringe (flache Ebene mit Ring-Textur)
  lob_halo_*     Atmosphären-Schein (Billboard hinter dem Planeten)
  lob_star_*     Funkelsterne, lob_nebula_*, lob_galaxy, lob_comet, lob_cloud_*, lob_aurora,
  lob_vortex_*   Wirbel im Sternentor, lob_streak Sternschnuppe, lob_constellation Sternbild der Sieger,
  lob_orbits     Bahnlinien des Planetenmodells

Alles wird mit voller Display-Helligkeit gezeigt; Ebenen sind beidseitig und ohne Schattierung.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

RNG = np.random.default_rng(26)


# --------------------------------------------------------------------------- Rauschen

def _hash3(ix, iy, iz, seed):
    h = (ix * 374761393 + iy * 668265263 + iz * 2147483647 + seed * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def vnoise(p, scale, seed):
    """Wertrauschen 0..1 an Punkten p (N,3)."""
    q = p / scale
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                out = out + w * _hash3(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
    return out


def fbm(p, scale, seed, octaves=4):
    s, a, tot = scale, 1.0, 0.0
    out = 0
    for o in range(octaves):
        out = out + a * vnoise(p, s, seed + o * 17)
        tot += a
        s /= 2.0
        a *= 0.5
    return out / tot


def mix(a, b, t):
    t = np.clip(t, 0, 1)[..., None]
    return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


def ramp(stops, t):
    """Farbverlauf: stops = [(pos, (r,g,b)), ...]."""
    t = np.clip(t, 0, 1)
    out = np.zeros(t.shape + (3,))
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        m = (t >= p0) & (t <= p1)
        k = ((t - p0) / max(p1 - p0, 1e-6))[m]
        out[m] = np.asarray(c0) * (1 - k[:, None]) + np.asarray(c1) * k[:, None]
    return out


# --------------------------------------------------------------------------- Planeten-Farben (Einheitsvektor n -> RGB)

def col_giant(n):
    lat = n[:, 1]
    turb = fbm(n * 4, 1.0, 11) - 0.5
    b = lat * 6.5 + turb * 1.3 + 0.35 * np.sin(n[:, 0] * 3 + lat * 9)
    band = (np.sin(b * math.pi) + 1) / 2
    fine = (np.sin(b * math.pi * 3.1 + turb * 4) + 1) / 2
    c = ramp([(0, (122, 72, 38)), (0.35, (196, 128, 64)), (0.6, (236, 196, 132)), (0.82, (250, 232, 196)), (1, (214, 160, 98))], band * 0.75 + fine * 0.25)
    # großer Sturm
    d = np.sqrt((n[:, 0] - 0.72) ** 2 + (n[:, 1] + 0.32) ** 2 * 2.2 + (n[:, 2] - 0.55) ** 2)
    storm = np.clip(1 - d / 0.33, 0, 1)
    swirl = (np.sin(d * 40 + np.arctan2(n[:, 1] + 0.32, n[:, 0] - 0.72) * 2) + 1) / 2
    c = mix(c, ramp([(0, (150, 52, 32)), (0.6, (214, 96, 52)), (1, (250, 190, 140))], swirl), storm ** 0.7)
    pole = np.clip((np.abs(lat) - 0.82) / 0.18, 0, 1)
    return mix(c, (170, 120, 80), pole * 0.6)


def col_lava(n):
    crust = fbm(n * 3, 1.0, 21)
    # Risse: Kanten eines Voronoi-Musters auf der Kugel (verrauscht)
    rng = np.random.default_rng(21)
    seeds = rng.normal(size=(46, 3))
    seeds /= np.linalg.norm(seeds, axis=1, keepdims=True)
    q = n + (fbm(n * 6, 1.0, 22)[:, None] - 0.5) * 0.18
    d = np.sort(np.linalg.norm(q[:, None, :] - seeds[None, :, :], axis=2), axis=1)
    edge = d[:, 1] - d[:, 0]
    crack = np.clip(1 - edge / 0.075, 0, 1)
    c = ramp([(0, (22, 14, 16)), (0.5, (48, 28, 26)), (1, (84, 50, 40))], crust)
    lava = ramp([(0, (170, 30, 8)), (0.55, (255, 110, 18)), (1, (255, 236, 130))], crack)
    glow = np.clip(1 - edge / 0.16, 0, 1)
    c = mix(c, (120, 36, 14), glow * 0.7)
    return mix(c, lava, np.clip(crack * 1.6, 0, 1))


def col_ice(n):
    f = fbm(n * 3, 1.0, 31)
    c = ramp([(0, (90, 150, 210)), (0.45, (150, 205, 240)), (0.7, (215, 238, 252)), (1, (250, 254, 255))], f)
    q = n * 4.0
    crev = np.abs(np.sin(q[:, 0] * 2.3 + q[:, 2] * 1.7 + fbm(n * 6, 1.0, 33) * 3))
    c = mix(c, (60, 110, 180), np.clip(1 - crev / 0.08, 0, 1) * 0.8)
    pole = np.clip((np.abs(n[:, 1]) - 0.7) / 0.2, 0, 1)
    return mix(c, (252, 255, 255), pole)


def col_ocean(n):
    h = fbm(n * 2.2, 1.0, 41, 5)
    lat = np.abs(n[:, 1])
    sea = ramp([(0, (10, 30, 92)), (0.5, (18, 64, 150)), (1, (44, 120, 196))], h / 0.53)
    land = ramp([(0, (210, 196, 140)), (0.12, (88, 150, 64)), (0.5, (44, 110, 52)), (0.8, (120, 110, 90)), (1, (240, 240, 240))], (h - 0.53) / 0.3)
    c = np.where((h > 0.53)[:, None], land, sea)
    pole = np.clip((lat - 0.78) / 0.12, 0, 1)
    return mix(c, (244, 250, 255), pole)


def col_crystal(n):
    f = fbm(n * 3, 1.0, 51)
    c = ramp([(0, (46, 18, 84)), (0.45, (98, 46, 160)), (0.75, (160, 96, 220)), (1, (230, 190, 255))], f)
    q = n * 5
    vein = np.abs(np.sin(q[:, 0] * 1.9 + q[:, 1] * 2.3) + np.sin(q[:, 2] * 2.1 - q[:, 0]))
    c = mix(c, (255, 120, 240), np.clip(1 - vein / 0.12, 0, 1))
    spark = (fbm(n * 12, 1.0, 53, 2) > 0.74)
    return mix(c, (255, 236, 255), spark.astype(float) * 0.8)


def col_moon(n, tint=(1.0, 1.0, 1.0), seed=61):
    f = fbm(n * 3, 1.0, seed)
    c = ramp([(0, (84, 84, 92)), (0.5, (150, 150, 156)), (1, (206, 206, 210))], f)
    # Krater
    rng = np.random.default_rng(seed)
    for _ in range(22):
        v = rng.normal(size=3)
        v /= np.linalg.norm(v)
        r = rng.uniform(0.08, 0.3)
        d = np.linalg.norm(n - v, axis=1)
        rim = np.clip(1 - np.abs(d - r) / 0.04, 0, 1)
        inside = np.clip(1 - d / r, 0, 1)
        c = mix(c, (60, 60, 66), (inside > 0) * 0.35 * (1 - inside))
        c = mix(c, (228, 228, 232), rim * 0.5)
    mare = np.clip((fbm(n * 1.6, 1.0, seed + 5) - 0.56) / 0.1, 0, 1)
    c = mix(c, (70, 72, 84), mare * 0.6)
    return c * np.asarray(tint)


def col_sun(n):
    f = fbm(n * 5, 1.0, 71)
    return ramp([(0, (255, 140, 20)), (0.5, (255, 200, 60)), (1, (255, 250, 200))], f)


def col_clouds(n):
    """Wolkenhülle: Farbe weiß, Rückgabe zusätzlich Maske (Bedeckung)."""
    f = fbm(n * 3, 1.0, 81, 5)
    return f


# --------------------------------------------------------------------------- Voxel-Modell

class Atlas:
    def __init__(self, w=256):
        self.w = w
        self.rows = []
        self.x = 0
        self.y = 0
        self.img = {}

    def strip(self, cols):
        L = len(cols)
        if self.x + L > self.w:
            self.x = 0
            self.y += 1
        u = (self.x, self.y)
        for i, c in enumerate(cols):
            self.img[(self.x + i, self.y)] = c
        self.x += L
        return u

    def image(self):
        h = 1
        while h < self.y + 1:
            h *= 2
        a = np.zeros((h, self.w, 4), np.uint8)
        for (x, y), c in self.img.items():
            a[y, x] = c
        return Image.fromarray(a, 'RGBA'), h


def voxel_model(R, unit, colfn, center=(8, 8, 8), shell=None, alpha=255, reserve=()):
    """
    Kugel aus Voxeln (Radius R Voxel, Kantenlänge unit Modelleinheiten) als Reihen-Quader.
    colfn(n) -> RGB je Oberflächen-Voxel. shell: optionale Maske(n)->bool (nur bestimmte Voxel, z. B. Wolken).
    Liefert (elements, atlas-Bild).
    """
    rng = range(-R, R)
    cells = {}
    pts, keys = [], []
    for x in rng:
        for y in rng:
            for z in rng:
                p = np.array([x + 0.5, y + 0.5, z + 0.5])
                d = np.linalg.norm(p)
                if d <= R and (shell is None or d > R - 1.6):
                    pts.append(p / max(d, 1e-6))
                    keys.append((x, y, z))
    pts = np.array(pts)
    if shell is not None:
        keep = shell(pts)
        pts = pts[keep]
        keys = [k for k, m in zip(keys, keep) if m]
    cols = np.clip(colfn(pts), 0, 255).astype(np.uint8)
    for k, c in zip(keys, cols):
        cells[k] = (int(c[0]), int(c[1]), int(c[2]), alpha)
    atlas = Atlas(256)
    for i, c in enumerate(reserve):
        atlas.img[(i, 0)] = c
    atlas.x = len(reserve)
    elements = []
    rows = {}
    for (x, y, z) in cells:
        rows.setdefault((y, z), []).append(x)
    W = 256
    pend = []
    for (y, z), xs in sorted(rows.items()):
        xs.sort()
        # zusammenhängende Läufe
        runs, start, prev = [], xs[0], xs[0]
        for x in xs[1:]:
            if x != prev + 1:
                runs.append((start, prev))
                start = x
            prev = x
        runs.append((start, prev))
        for x0, x1 in runs:
            faces = {}
            line = [cells[(x, y, z)] for x in range(x0, x1 + 1)]

            def vis(dx, dy, dz):
                return any((x + dx, y + dy, z + dz) not in cells for x in range(x0, x1 + 1))
            for f, (dx, dy, dz), rev in (('up', (0, 1, 0), False), ('down', (0, -1, 0), False),
                                          ('north', (0, 0, -1), True), ('south', (0, 0, 1), False)):
                if vis(dx, dy, dz):
                    faces[f] = (atlas.strip(line[::-1] if rev else line), len(line))
            if (x0 - 1, y, z) not in cells:
                faces['west'] = (atlas.strip([line[0]]), 1)
            if (x1 + 1, y, z) not in cells:
                faces['east'] = (atlas.strip([line[-1]]), 1)
            if not faces:
                continue
            fr = [center[0] + x0 * unit, center[1] + y * unit, center[2] + z * unit]
            to = [center[0] + (x1 + 1) * unit, center[1] + (y + 1) * unit, center[2] + (z + 1) * unit]
            pend.append((fr, to, faces))
    img, H = atlas.image()
    for fr, to, faces in pend:
        fj = {}
        for f, ((u, v), L) in faces.items():
            # halber Texel Abstand gegen Ausbluten
            u0 = (u + 0.02) / W * 16
            u1 = (u + L - 0.02) / W * 16
            v0 = (v + 0.02) / H * 16
            v1 = (v + 0.98) / H * 16
            fj[f] = {'texture': '#t', 'uv': [round(u0, 5), round(v0, 5), round(u1, 5), round(v1, 5)]}
        elements.append({'from': [round(a, 4) for a in fr], 'to': [round(a, 4) for a in to], 'faces': fj})
    return elements, img


# --------------------------------------------------------------------------- Ebenen-Texturen

def radial(size):
    y, x = np.mgrid[0:size, 0:size]
    c = (size - 1) / 2
    return np.sqrt((x - c) ** 2 + (y - c) ** 2) / c, np.arctan2(y - c, x - c)


def rgba(rgb, a):
    out = np.zeros(a.shape + (4,), np.uint8)
    out[..., :3] = np.clip(rgb, 0, 255)
    out[..., 3] = np.clip(a * 255, 0, 255)
    return Image.fromarray(out, 'RGBA')


def tex_ring(size, inner, outer, palette, seed):
    r, _ = radial(size)
    t = (r - inner) / (outer - inner)
    rng = np.random.default_rng(seed)
    bands = np.zeros_like(t)
    for _ in range(26):
        p = rng.uniform(0, 1)
        w = rng.uniform(0.005, 0.05)
        bands += rng.uniform(0.2, 1.0) * np.exp(-((t - p) / w) ** 2)
    bands = np.clip(bands / 1.6, 0, 1)
    gap = np.exp(-((t - 0.62) / 0.025) ** 2)
    a = np.where((t >= 0) & (t <= 1), 0.25 + 0.7 * bands, 0) * (1 - 0.92 * gap)
    a *= np.clip(t / 0.05, 0, 1) * np.clip((1 - t) / 0.05, 0, 1)
    rgb = ramp(palette, np.clip(t, 0, 1)) * (0.75 + 0.35 * bands[..., None])
    return rgba(rgb, a)


def tex_halo(size, color, inner=0.58):
    r, _ = radial(size)
    a = np.where(r < inner, 0, np.exp(-((r - inner) / 0.17) ** 2) * 0.85 + np.exp(-((r - inner) / 0.45) ** 2) * 0.25)
    a = np.where(r > 1, 0, a) * np.clip((1 - r) / 0.15, 0, 1)
    rgb = np.zeros(r.shape + (3,)) + np.asarray(color)
    rgb = rgb + np.clip(1 - (r - inner) / 0.08, 0, 1)[..., None] * 60
    return rgba(rgb, a)


def tex_star(size, color, spikes=4, soft=False):
    r, ang = radial(size)
    core = np.exp(-(r / 0.10) ** 2)
    glow = np.exp(-(r / 0.35) ** 2) * 0.45
    ray = 0
    if spikes:
        ray = (np.abs(np.cos(ang * spikes / 2)) ** 60) * np.clip(1 - r, 0, 1) ** 2 * 0.9
        ray += (np.abs(np.cos(ang * spikes / 2 + math.pi / spikes)) ** 80) * np.clip(1 - r * 1.8, 0, 1) ** 2 * 0.35
    a = np.clip(core + glow + ray, 0, 1) * np.clip((1 - r) / 0.1, 0, 1)
    rgb = mix(color, (255, 255, 255), core)
    return rgba(rgb, a)


def tex_cloud(size, seed, tint):
    y, x = np.mgrid[0:size, 0:size] / size
    p = np.stack([x.ravel() * 6, y.ravel() * 6, np.zeros(x.size) + seed], 1)
    n = fbm(p, 1.6, seed, 5).reshape(size, size)
    r, _ = radial(size)
    blob = np.clip(1 - r ** 1.6, 0, 1)
    d = np.clip((n * 1.15 - 0.42 + blob * 0.55 - 0.32), 0, 1)
    a = np.clip(d * 1.9, 0, 0.92) * np.clip((1 - r) / 0.25, 0, 1)
    shade = 0.78 + 0.32 * n
    rgb = np.asarray(tint)[None, None, :] * shade[..., None]
    return rgba(rgb, a)


def tex_nebula(size, seed, c1, c2, c3):
    y, x = np.mgrid[0:size, 0:size] / size
    p = np.stack([x.ravel() * 4, y.ravel() * 4, np.zeros(x.size) + seed * 3.3], 1)
    n1 = fbm(p, 1.2, seed, 5).reshape(size, size)
    n2 = fbm(p * 1.7, 1.0, seed + 9, 4).reshape(size, size)
    r, _ = radial(size)
    fall = np.clip(1 - r, 0, 1) ** 1.3
    n1 = (n1 - n1.min()) / (n1.max() - n1.min())
    n2 = (n2 - n2.min()) / (n2.max() - n2.min())
    dens = np.clip((n1 - 0.3) * 1.8, 0, 1) * fall
    rgb = mix(c1, c2, n2) * (1 - dens[..., None] * 0.2) + mix((0, 0, 0), c3, np.clip((n2 - 0.6) * 3, 0, 1))[...] * 0.6
    a = np.clip(dens * 1.1, 0, 0.75)
    # eingebettete Sterne
    rng = np.random.default_rng(seed)
    img = rgba(rgb, a)
    d = ImageDraw.Draw(img)
    for _ in range(int(size * 0.35)):
        sx, sy = rng.uniform(0, size, 2)
        if ((sx - size / 2) ** 2 + (sy - size / 2) ** 2) ** .5 > size * 0.46:
            continue
        b = int(rng.uniform(140, 255))
        d.point((sx, sy), fill=(b, b, 255, b))
    return img


def tex_galaxy(size):
    r, ang = radial(size)
    arms = 0
    for k in (0, math.pi):
        arms = arms + np.exp(-((np.sin((ang - np.log(r + 0.03) * 2.6 + k) / 1) ** 2) / 0.10)) * np.clip(1 - r, 0, 1)
    core = np.exp(-(r / 0.16) ** 2)
    y, x = np.mgrid[0:size, 0:size] / size
    n = fbm(np.stack([x.ravel() * 9, y.ravel() * 9, np.zeros(x.size)], 1), 1.0, 91, 3).reshape(size, size)
    dens = np.clip(arms * (0.55 + 0.6 * n) + core, 0, 1) * np.clip((1 - r) / 0.2, 0, 1)
    rgb = mix((120, 150, 255), (255, 214, 240), core * 1.3 + 0.2 * n)
    return rgba(rgb, np.clip(dens * 1.4, 0, 1))


def tex_comet(w, h):
    y, x = np.mgrid[0:h, 0:w]
    u = x / (w - 1)               # 0 Schweifende .. 1 Kopf
    v = (y - (h - 1) / 2) / ((h - 1) / 2)
    width = 0.08 + 0.92 * (1 - u) ** 1.2
    tail = np.exp(-(v / width) ** 2) * u ** 1.6
    head = np.exp(-(((u - 0.93) / 0.035) ** 2 + (v / 0.18) ** 2))
    a = np.clip(tail * 0.8 + head, 0, 1)
    rgb = mix((120, 200, 255), (255, 255, 255), np.clip(head * 2 + u ** 3, 0, 1))
    return rgba(rgb, a)


def tex_aurora(w, h, seed):
    y, x = np.mgrid[0:h, 0:w]
    t = y / (h - 1)               # 0 oben .. 1 unten
    rng = np.random.default_rng(seed)
    rays = np.zeros(w)
    for _ in range(40):
        c = rng.uniform(0, w)
        rays += rng.uniform(0.3, 1) * np.exp(-((np.arange(w) - c) / rng.uniform(0.6, 3.5)) ** 2)
    rays = np.clip(rays / rays.max(), 0, 1)
    body = np.clip((t - 0.05) / 0.5, 0, 1) ** 1.4 * np.clip((1 - t) / 0.12, 0, 1)
    edge = np.exp(-((t - 0.86) / 0.05) ** 2)
    side = np.clip(np.minimum(x, w - 1 - x) / (w * 0.12), 0, 1)
    a = np.clip((0.35 + 0.75 * rays[None, :]) * body * 0.95 + edge * 0.6, 0, 1) * side
    rgb = ramp([(0, (150, 60, 220)), (0.45, (60, 200, 210)), (0.8, (90, 255, 150)), (1, (200, 255, 210))], t)
    return rgba(rgb, a)


def tex_vortex(size, c1, c2, seed):
    r, ang = radial(size)
    sw = np.sin(ang * 3 + np.log(r + 0.02) * 5.5)
    y, x = np.mgrid[0:size, 0:size] / size
    n = fbm(np.stack([x.ravel() * 8, y.ravel() * 8, np.zeros(x.size) + seed], 1), 1.0, seed, 3).reshape(size, size)
    arms = np.clip((sw + 0.3 + n * 0.6) / 1.6, 0, 1) ** 2
    core = np.exp(-(r / 0.22) ** 2)
    a = np.clip(arms * 0.85 + core * 0.9, 0, 1) * np.clip((1 - r) / 0.12, 0, 1)
    rgb = mix(mix(c1, c2, n), (255, 255, 255), core * 0.8)
    return rgba(rgb, a)


def tex_streak(w, h):
    y, x = np.mgrid[0:h, 0:w]
    u = x / (w - 1)
    v = (y - (h - 1) / 2) / ((h - 1) / 2)
    a = np.exp(-(v / (0.12 + 0.6 * (1 - u) * 0.2)) ** 2) * u ** 2.2
    head = np.exp(-(((u - 0.97) / 0.03) ** 2 + (v / 0.3) ** 2))
    a = np.clip(a + head, 0, 1)
    return rgba(mix((150, 210, 255), (255, 255, 255), np.clip(u ** 4 + head, 0, 1)), a)


def tex_constellation(size):
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Krone der Champions: fünf Zacken und ein Band
    s = size / 256
    pts = [(40, 170), (62, 92), (98, 140), (128, 60), (158, 140), (194, 92), (216, 170)]
    band = [(48, 196), (128, 206), (208, 196)]
    lines = list(zip(pts, pts[1:])) + [(pts[0], band[0]), (band[0], band[1]), (band[1], band[2]), (band[2], pts[-1])]
    for (a, b) in lines:
        d.line([(a[0] * s, a[1] * s), (b[0] * s, b[1] * s)], fill=(170, 210, 255, 150), width=max(1, int(2 * s)))
    glow = img.filter(ImageFilter.GaussianBlur(3 * s))
    img = Image.alpha_composite(glow, img)
    d = ImageDraw.Draw(img)
    for i, p in enumerate(pts + band):
        r = (7 if i in (3,) else 5) * s
        for k, al in ((3.2, 50), (2.0, 110), (1.0, 255)):
            d.ellipse([p[0] * s - r * k / 2, p[1] * s - r * k / 2, p[0] * s + r * k / 2, p[1] * s + r * k / 2],
                      fill=(255, 236, 170, al) if i == 3 else (220, 236, 255, al))
    return img


def tex_orbits(size, radii):
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2
    for i, r in enumerate(radii):
        rr = r * c
        d.ellipse([c - rr, c - rr, c + rr, c + rr], outline=(255, 200, 120, 150), width=2)
        # Strichmarken
        for k in range(24):
            a = k / 24 * math.tau
            d.line([(c + math.cos(a) * (rr - 4), c + math.sin(a) * (rr - 4)), (c + math.cos(a) * (rr + 4), c + math.sin(a) * (rr + 4))],
                   fill=(255, 220, 160, 90), width=1)
    return img


# --------------------------------------------------------------------------- Modelle schreiben

def plane(axis, size=48, y=8, both=True):
    """Ebene, mittig um (8,8,8): axis 'y' = waagrecht, 'z' = senkrecht (Blick entlang z)."""
    lo, hi = 8 - size / 2, 8 + size / 2
    if axis == 'y':
        el = {'from': [lo, y, lo], 'to': [hi, y, hi], 'shade': False,
              'faces': {'up': {'texture': '#t', 'uv': [0, 0, 16, 16]}, 'down': {'texture': '#t', 'uv': [0, 16, 16, 0]}}}
    else:
        el = {'from': [lo, lo, 8], 'to': [hi, hi, 8], 'shade': False,
              'faces': {'south': {'texture': '#t', 'uv': [0, 0, 16, 16]}, 'north': {'texture': '#t', 'uv': [16, 0, 0, 16]}}}
    return [el]


def build(pack):
    ma = os.path.join(pack, 'assets', 'mutationsarena')
    items = os.path.join(ma, 'items')
    mdl = os.path.join(ma, 'models', 'item')
    tx = os.path.join(ma, 'textures', 'item', 'lobby')
    for d in (items, mdl, tx):
        os.makedirs(d, exist_ok=True)
    names = []

    def save(name, elements, img, extra_tex=None):
        img.save(os.path.join(tx, name + '.png'), optimize=True)
        model = {'textures': {'t': 'mutationsarena:item/lobby/' + name, 'particle': 'mutationsarena:item/lobby/' + name},
                 'elements': elements}
        with open(os.path.join(mdl, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump(model, f, separators=(',', ':'))
        with open(os.path.join(items, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump({'model': {'type': 'minecraft:model', 'model': 'mutationsarena:item/' + name}}, f)
        names.append(name)

    # Planeten (R=12 Voxel à 2 Einheiten → Durchmesser 48 Einheiten = 3 Blöcke × Skalierung)
    for name, fn in (('giant', col_giant), ('lava', col_lava), ('ice', col_ice), ('ocean', col_ocean),
                     ('crystal', col_crystal), ('moon', lambda n: col_moon(n, (1.0, 0.98, 0.94), 61))):
        el, img = voxel_model(12, 2.0, fn)
        save('lob_planet_' + name, el, img)
    # Wolkenhülle des Ozeanplaneten (etwas größer, nur bedeckte Voxel)
    el, img = voxel_model(13, 48 / 26, lambda n: np.zeros((len(n), 3)) + (246, 250, 255),
                          shell=lambda n: col_clouds(n) > 0.55, alpha=235)
    save('lob_planet_clouds', el, img)
    # Monde im Modell versetzt (Mitte bei x=8+19), Radius 4 Voxel à 1.2 Einheiten
    for name, fn in (('grey', lambda n: col_moon(n, (1, 1, 1), 62)), ('rust', lambda n: col_moon(n, (1.15, 0.78, 0.6), 63)),
                     ('frost', lambda n: col_moon(n, (0.85, 0.95, 1.15), 64))):
        el, img = voxel_model(4, 0.85, fn, center=(27.2, 8, 8))
        save('lob_moon_' + name, el, img)
    # Sonne des Planetenmodells
    el, img = voxel_model(6, 1.0, col_sun)
    save('lob_orrery_sun', el, img)
    # Planetenmodell: je Arm (Radius in Blöcken bei Skalierung 6 → 1 Block = 16/6 Einheiten)
    S = 16 / 8.0
    orrery = [('a', 2.6, -0.6, 0.45, lambda n: col_lava(n) * 1.1), ('b', 4.0, -0.9, 0.6, col_ocean),
              ('c', 5.6, -1.2, 0.55, lambda n: col_moon(n, (1.2, 0.7, 0.5), 65)), ('d', 7.4, -1.5, 0.95, col_giant),
              ('e', 9.0, -1.8, 0.7, col_ice)]
    radii = []
    for key, r, arm_y, rad, fn in orrery:
        cx = 8 + r * S
        cy = 8
        vox = 3 if rad < 0.7 else 4
        unit = rad * S / vox
        el, img = voxel_model(vox, unit, fn, center=(cx, cy, 8), reserve=[(214, 150, 86, 255), (214, 150, 86, 255)])
        H = img.size[1]
        brass = [0.1 / 256 * 16, 0.1 / H * 16, 1.9 / 256 * 16, 0.9 / H * 16]
        # Arm (waagrecht, unter der Kugel) und Stab nach oben
        ay = 8 + arm_y * S
        w = 0.09 * S
        el.append({'from': [8, ay - w, 8 - w], 'to': [cx, ay + w, 8 + w], 'faces': {f: {'texture': '#t', 'uv': brass} for f in ('up', 'down', 'north', 'south', 'east', 'west')}})
        el.append({'from': [cx - w, ay - w, 8 - w], 'to': [cx + w, cy - vox * unit, 8 + w], 'faces': {f: {'texture': '#t', 'uv': brass} for f in ('north', 'south', 'east', 'west')}})
        if key == 'd':  # Ring um den Gasriesen des Modells
            ring = 2.0 * rad * S
            el.append({'from': [cx - ring, cy, 8 - ring], 'to': [cx + ring, cy, 8 + ring], 'shade': False,
                       'rotation': {'angle': 22.5, 'axis': 'x', 'origin': [cx, cy, 8]},
                       'faces': {'up': {'texture': '#r', 'uv': [0, 0, 16, 16]}, 'down': {'texture': '#r', 'uv': [0, 16, 16, 0]}}})
        save('lob_orrery_' + key, el, img)
        radii.append(r)
    # Ring-Textur für Modell-d
    tex_ring(128, 0.55, 1.0, [(0, (200, 160, 110)), (1, (250, 230, 190))], 5).save(os.path.join(tx, 'lob_orrery_ring.png'))
    p = os.path.join(mdl, 'lob_orrery_d.json')
    m = json.load(open(p))
    m['textures']['r'] = 'mutationsarena:item/lobby/lob_orrery_ring'
    json.dump(m, open(p, 'w'), separators=(',', ':'))

    # Ringe (Ebene 48×48 Einheiten; Planet-Radius-Verhältnis über die Skalierung im Plugin)
    save('lob_ring_giant', plane('y'), tex_ring(512, 0.52, 1.0, [(0, (160, 118, 80)), (0.4, (226, 190, 140)), (0.7, (250, 230, 196)), (1, (196, 160, 120))], 7))
    save('lob_ring_ice', plane('y'), tex_ring(512, 0.62, 1.0, [(0, (150, 200, 255)), (1, (230, 245, 255))], 8))
    save('lob_ring_crystal', plane('y'), tex_ring(512, 0.6, 1.0, [(0, (190, 110, 255)), (1, (255, 190, 250))], 9))
    # Halos
    for name, col in (('gold', (255, 190, 110)), ('red', (255, 110, 50)), ('blue', (120, 190, 255)), ('cyan', (110, 220, 255)),
                      ('violet', (200, 120, 255)), ('white', (220, 230, 255))):
        save('lob_halo_' + name, plane('z'), tex_halo(256, col))
    # Sterne
    for name, col in (('white', (235, 240, 255)), ('blue', (150, 190, 255)), ('gold', (255, 220, 150)), ('pink', (255, 170, 220))):
        save('lob_star_' + name, plane('z'), tex_star(64, col))
    save('lob_star_dot', plane('z'), tex_star(32, (220, 230, 255), spikes=0))
    # Nebel, Galaxie, Komet
    save('lob_nebula_a', plane('z'), tex_nebula(256, 3, (120, 60, 200), (60, 120, 230), (255, 120, 200)))
    save('lob_nebula_b', plane('z'), tex_nebula(256, 5, (40, 140, 190), (120, 70, 210), (120, 255, 220)))
    save('lob_nebula_c', plane('z'), tex_nebula(256, 8, (200, 70, 140), (90, 60, 200), (255, 200, 120)))
    save('lob_galaxy', plane('z'), tex_galaxy(256))
    save('lob_comet', plane('z'), tex_comet(256, 64))
    # Wolken (waagrecht)
    for i, tint in enumerate(((206, 206, 240), (190, 196, 236), (222, 214, 246), (180, 190, 230))):
        save('lob_cloud_%d' % i, plane('y'), tex_cloud(128, 100 + i * 7, tint))
    # Polarlicht (senkrecht, Unterkante bei y=0 des Modells → Mitte der Ebene bei 8)
    save('lob_aurora', plane('z'), tex_aurora(64, 256, 4))
    # Wirbel im Sternentor
    save('lob_vortex_a', plane('z'), tex_vortex(256, (130, 60, 255), (60, 220, 255), 3))
    save('lob_vortex_b', plane('z'), tex_vortex(256, (255, 80, 200), (120, 80, 255), 9))
    # Sternschnuppe: zwei gekreuzte Ebenen entlang x
    el = [
        {'from': [-16, 6, 8], 'to': [32, 10, 8], 'shade': False,
         'faces': {'south': {'texture': '#t', 'uv': [0, 0, 16, 16]}, 'north': {'texture': '#t', 'uv': [16, 0, 0, 16]}}},
        {'from': [-16, 8, 6], 'to': [32, 8, 10], 'shade': False,
         'faces': {'up': {'texture': '#t', 'uv': [0, 0, 16, 16]}, 'down': {'texture': '#t', 'uv': [0, 16, 16, 0]}}},
    ]
    save('lob_streak', el, tex_streak(256, 24))
    save('lob_constellation', plane('z'), tex_constellation(256))
    save('lob_orbits', plane('y'), tex_orbits(512, [r / 10.0 for r in radii]))
    return names


if __name__ == '__main__':
    import sys
    print(len(build(sys.argv[1])), 'Modelle')
