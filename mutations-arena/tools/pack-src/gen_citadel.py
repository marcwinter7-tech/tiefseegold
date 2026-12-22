#!/usr/bin/env python3
"""
Drachenzitadelle: Teile des großen Drachen (Aufbau wie der Enderdrache, eigene Glut-Textur mit leuchtenden Rissen),
Feuerstoß, Aschewolken und Kraterglut der Vulkane.

  cit_dragon_*   Kopf, Kiefer, Hals-/Schwanzglied, Rumpf, Flügel (innen/außen, links/rechts), Beine
  cit_fire_*     Flammenwolken (Billboard), cit_smoke_* Aschewolken, cit_glow Kraterglut

Modellmaße: 1 Vanilla-Modellpixel = 0,5 Einheiten (Rumpf und Flügel passen so in die 3-Block-Grenze); das Plugin
skaliert mit 2 × Drachengröße. Das Modell ist um 180° um die Längsachse gedreht (Vanilla-Modelle hängen kopfüber).
"""
import json
import os

import numpy as np
from PIL import Image

from gen_lobby import fbm


def _noise(shape, scale, seed):
    yy, xx = np.mgrid[0:shape[0], 0:shape[1]]
    p = np.stack([xx.ravel(), yy.ravel(), np.zeros(xx.size)], 1).astype(float)
    return fbm(p, scale, seed).reshape(shape)


def _cracks(h, w, seed, cell):
    """Abstand zur nächsten Zellgrenze (Voronoi): kleine Werte = Riss."""
    r = np.random.default_rng(seed)
    gy, gx = np.mgrid[0:h // cell + 2, 0:w // cell + 2]   # verwackeltes Gitter: gleichmäßig große Schollen
    pts = np.stack([(gy.ravel() + r.random(gy.size) * 0.95 - 0.5) * cell, (gx.ravel() + r.random(gx.size) * 0.95 - 0.5) * cell], 1)
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sort(np.sqrt((yy[..., None] - pts[:, 0]) ** 2 + (xx[..., None] - pts[:, 1]) ** 2), axis=2)
    return d[..., 1] - d[..., 0]


def dragon_textures(assets):
    src = np.asarray(Image.open(os.path.join(assets, 'textures', 'entity', 'enderdragon', 'dragon.png')).convert('RGBA')).astype(float)
    eyes = np.asarray(Image.open(os.path.join(assets, 'textures', 'entity', 'enderdragon', 'dragon_eyes.png')).convert('RGBA')).astype(float)
    H, W = src.shape[:2]
    k = W // 256
    a = src[..., 3]
    lum = src[..., :3].mean(2) / 255.0
    n = _noise((H, W), 26 * k, 5)
    # Schuppen: dunkler Obsidian, Lichter leicht violett-rot
    t = np.clip(lum * 2.1 + (n - 0.5) * 0.16, 0, 1)
    body = np.stack([20 + t * 150, 15 + t * 112, 22 + t * 128], -1)
    bone = (lum > 0.3)[..., None]   # Knochen und Stacheln: aschgrau statt rosa
    body = np.where(bone, body * (0.62, 0.68, 0.6), body)
    # Flughaut: glutrote Membran, zu den Knochen hin heller
    yy, xx = np.mgrid[0:H, 0:W] / k
    skin = (xx < 56) & (yy >= 88)
    vy = np.where(yy >= 144, yy - 144, yy - 88) / 56
    m = np.clip(0.35 + lum * 2.2 + (n - 0.5) * 0.4, 0, 1.2)
    memb = np.stack([(150 - 70 * vy) * m, (34 - 18 * vy) * m, (30 - 8 * vy) * m], -1)
    out = np.where(skin[..., None], memb, body)
    base = np.dstack([np.clip(out, 0, 255), a]).astype(np.uint8)
    # Glut: feine Risse, unregelmäßig aufglühend, dazu die Augen
    c = _cracks(H, W, 9, 11 * k)
    heat = _noise((H, W), 34 * k, 21)
    glow = (c < 0.85 * k) & (heat > 0.52) & (a > 200) & ~skin
    core = (c < 0.45 * k) & (heat > 0.56) & glow
    veins = skin & (a > 200) & (_cracks(H, W, 4, 15 * k) < 0.7 * k) & (vy < 0.55 + (heat - 0.5))
    g = np.zeros((H, W, 4), np.uint8)
    g[glow] = (232, 74, 14, 255)
    g[veins] = (214, 58, 18, 255)
    g[core] = (255, 178, 62, 255)
    e = eyes[..., 3] > 40
    g[e] = (255, 208, 84, 255)
    return Image.fromarray(base), Image.fromarray(g)


def box(x, y, z, w, h, d, u, v, mirror=False, off=(0, 0, 0), flat=False):
    """Vanilla-ModelPart-Quader -> Item-Element (gedreht um 180° um z, halbe Größe). off = Versatz im Modell."""
    x0, y0, z0 = x + off[0], y + off[1], z + off[2]
    fr = [8 + (-(x0 + w)) / 2, 8 + (-(y0 + h)) / 2, 8 + z0 / 2]
    to = [8 + (-x0) / 2, 8 + (-y0) / 2, 8 + (z0 + d) / 2]
    s = 16 / 256

    def uv(u1, v1, u2, v2):
        return [round(q * s, 5) for q in ((u2, v1, u1, v2) if mirror else (u1, v1, u2, v2))]
    top = (u + d + w, v + d, u + d, v)
    faces = {'up': {'texture': '#t', 'uv': uv(*top)}}
    if flat:   # Flughaut: beide Seiten zeigen dieselbe Fläche
        faces['down'] = {'texture': '#t', 'uv': [faces['up']['uv'][0], faces['up']['uv'][3], faces['up']['uv'][2], faces['up']['uv'][1]]}
    else:
        faces['down'] = {'texture': '#t', 'uv': uv(u + d + 2 * w, v, u + d + w, v + d)}
        faces['north'] = {'texture': '#t', 'uv': uv(u + d, v + d, u + d + w, v + d + h)}
        faces['south'] = {'texture': '#t', 'uv': uv(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}
        west, east = (u + d + w, v + d, u + 2 * d + w, v + d + h), (u, v + d, u + d, v + d + h)
        if mirror:
            west, east = east, west
        faces['west'] = {'texture': '#t', 'uv': uv(*west)}
        faces['east'] = {'texture': '#t', 'uv': uv(*east)}
    return {'from': fr, 'to': to, 'faces': faces}


PARTS = {
    'head': [box(-6, -1, -24, 12, 5, 16, 176, 44), box(-8, -8, -10, 16, 16, 16, 112, 30),
             box(-5, -12, -4, 2, 4, 6, 0, 0, True), box(-5, -3, -22, 2, 2, 4, 112, 0, True),
             box(3, -12, -4, 2, 4, 6, 0, 0), box(3, -3, -22, 2, 2, 4, 112, 0)],
    'jaw': [box(-6, 0, -16, 12, 4, 16, 176, 65)],
    'neck': [box(-5, -5, -5, 10, 10, 10, 192, 104), box(-1, -9, -3, 2, 4, 6, 48, 0)],
    # Rumpf: Drehpunkt in der Mitte des Körpers (z = 16), damit 64 Pixel in die Modellgrenze passen
    'body': [box(-12, 0, -16, 24, 24, 64, 0, 0, off=(0, 0, -16)), box(-1, -6, -10, 2, 6, 12, 220, 53, off=(0, 0, -16)),
             box(-1, -6, 10, 2, 6, 12, 220, 53, off=(0, 0, -16)), box(-1, -6, 30, 2, 6, 12, 220, 53, off=(0, 0, -16))],
    # Flügel: um 28 Pixel zur Mitte geschoben (Grenze ±24 Einheiten), das Plugin rechnet das wieder heraus
    'wing_r': [box(-56, -4, -4, 56, 8, 8, 112, 88, off=(28, 0, -28)), box(-56, 0, 2, 56, 0, 56, -56, 88, off=(28, 0, -28), flat=True)],
    'wing_l': [box(0, -4, -4, 56, 8, 8, 112, 88, True, off=(-28, 0, -28)), box(0, 0, 2, 56, 0, 56, -56, 88, True, off=(-28, 0, -28), flat=True)],
    'tip_r': [box(-56, -2, -2, 56, 4, 4, 112, 136, off=(28, 0, -28)), box(-56, 0, 2, 56, 0, 56, -56, 144, off=(28, 0, -28), flat=True)],
    'tip_l': [box(0, -2, -2, 56, 4, 4, 112, 136, True, off=(-28, 0, -28)), box(0, 0, 2, 56, 0, 56, -56, 144, True, off=(-28, 0, -28), flat=True)],
    'fleg': [box(-4, -4, -4, 8, 24, 8, 112, 104)],
    'flegtip': [box(-3, -1, -3, 6, 24, 6, 226, 138)],
    'ffoot': [box(-4, 0, -12, 8, 4, 16, 144, 104)],
    'hleg': [box(-8, -4, -8, 16, 32, 16, 0, 0)],
    'hlegtip': [box(-6, -2, 0, 12, 32, 12, 196, 0)],
    'hfoot': [box(-9, 0, -20, 18, 6, 24, 112, 0)],
}


def puff(size, seed, stops, soft=0.55, lit=None):
    """Weiche, geballte Wolke: Farbverlauf nach Dichte, optional Glut von unten."""
    yy, xx = np.mgrid[0:size, 0:size]
    nx, ny = (xx + 0.5) / size * 2 - 1, (yy + 0.5) / size * 2 - 1
    n = _noise((size, size), size * 0.34, seed)
    r = np.sqrt(nx ** 2 + ny ** 2) + (0.5 - n) * 0.95
    dens = np.clip((0.86 - r) / soft, 0, 1)
    shade = np.clip(0.5 - ny * 0.35 + (n - 0.5) * 1.5, 0, 1)
    out = np.zeros((size, size, 3))
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        m = (shade >= p0) & (shade <= p1)
        q = ((shade - p0) / (p1 - p0))[m][:, None]
        out[m] = np.array(c0) * (1 - q) + np.array(c1) * q
    if lit is not None:
        g = np.clip((ny + 0.1) * 0.9 + (n - 0.5) * 1.1, 0, 1)[..., None]
        out = out * (1 - g) + np.array(lit) * g
    alpha = np.round(np.clip(dens * 1.25, 0, 1) * 5) / 5 * 235   # gestufte Kante, passt zum Pixelstil
    return Image.fromarray(np.dstack([np.clip(out, 0, 255), alpha]).astype(np.uint8))


def glow(size, c1, c2):
    yy, xx = np.mgrid[0:size, 0:size]
    r = np.sqrt((xx + 0.5 - size / 2) ** 2 + (yy + 0.5 - size / 2) ** 2) / (size / 2)
    f = np.clip(1 - r, 0, 1)
    f = f ** 2.8
    col = np.array(c1) * f[..., None] + np.array(c2) * (1 - f[..., None])
    return Image.fromarray(np.dstack([col, f * 190]).astype(np.uint8))


def build(pack, assets):
    ma = os.path.join(pack, 'assets', 'mutationsarena')
    mdl, items, tx = (os.path.join(ma, *p) for p in (('models', 'item'), ('items',), ('textures', 'item', 'lobby')))
    for d in (mdl, items, tx):
        os.makedirs(d, exist_ok=True)

    def write(name, textures, elements):
        with open(os.path.join(mdl, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump({'textures': textures, 'elements': elements}, f, separators=(',', ':'))
        with open(os.path.join(items, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump({'model': {'type': 'minecraft:model', 'model': 'mutationsarena:item/' + name}}, f)

    base, emb = dragon_textures(assets)
    base.save(os.path.join(tx, 'cit_dragon.png'), optimize=True)
    emb.save(os.path.join(tx, 'cit_dragon_glow.png'), optimize=True)
    for part, els in PARTS.items():
        out = []
        for e in els:
            out.append(e)
            g = json.loads(json.dumps(e))   # leuchtende Schicht knapp darüber
            grow = 0.03
            g['from'] = [q - grow for q in g['from']]
            g['to'] = [q + grow for q in g['to']]
            g['light_emission'] = 15
            g['shade'] = False
            for f in g['faces'].values():
                f['texture'] = '#g'
            out.append(g)
        for e in out:
            assert min(e['from']) >= -16 and max(e['to']) <= 32, (part, e['from'], e['to'])
        write('cit_dragon_' + part, {'t': 'mutationsarena:item/lobby/cit_dragon', 'g': 'mutationsarena:item/lobby/cit_dragon_glow',
                                     'particle': 'mutationsarena:item/lobby/cit_dragon'}, out)

    def billboard(name, img):
        img.save(os.path.join(tx, name + '.png'), optimize=True)
        t = 'mutationsarena:item/lobby/' + name
        write(name, {'t': t, 'particle': t}, [{'from': [-16, -16, 8], 'to': [32, 32, 8], 'shade': False, 'faces': {
            'south': {'texture': '#t', 'uv': [0, 0, 16, 16]}, 'north': {'texture': '#t', 'uv': [16, 0, 0, 16]}}}])

    for i in range(3):
        billboard('cit_smoke_%d' % i, puff(64, 40 + i, [(0, (34, 26, 30)), (0.5, (74, 60, 62)), (1, (132, 112, 110))]))
        billboard('cit_ember_%d' % i, puff(64, 50 + i, [(0, (34, 20, 20)), (0.5, (66, 44, 42)), (1, (104, 78, 72))], lit=(255, 104, 24)))
        billboard('cit_fire_%d' % i, puff(48, 60 + i, [(0, (196, 42, 8)), (0.45, (255, 122, 20)), (1, (255, 236, 150))]))
    billboard('cit_glow', glow(96, (255, 176, 84), (255, 84, 18)))
