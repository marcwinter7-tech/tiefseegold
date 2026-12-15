"""Item-Symbole (icons.<MATERIAL>) für die HUD-Mini-Karten: Vanilla-Itemtexturen des 26.3-Clients.

* Einfache, unveränderte 16x16-Itemtexturen werden direkt referenziert (minecraft:item/...png, keine Kopie).
* Alles andere (eingefärbte Ebenen, Animationen, Block-Items als Würfel, Sonder-Renderer wie Köpfe,
  Schild, Banner, Topf) wird aus den Vanilla-Texturen abgeleitet und in einen eigenen Atlas gelegt.
"""
import json
import os
import re

import numpy as np
from PIL import Image

ICON_HEIGHT = 10  # Schrift-Einheiten (16-px-Textur auf 10 GUI-Pixel)


def mutation_icon_materials(src_dir):
    mats = set()
    rx = re.compile(r'\(\s*"[^"]*"\s*,\s*"[^"]*"\s*,\s*[A-Za-z_.]+\s*,\s*Material\.([A-Z_0-9]+)')
    for root, _, files in os.walk(src_dir):
        for f in files:
            if f.endswith('.java'):
                with open(os.path.join(root, f), encoding='utf-8') as fh:
                    mats.update(rx.findall(fh.read()))
    return sorted(mats)


class Resolver:
    def __init__(self, assets):
        self.a = assets

    def _json(self, *p):
        with open(os.path.join(self.a, *p), encoding='utf-8') as f:
            return json.load(f)

    def tex(self, ident):
        ident = ident.split(':', 1)[-1]
        p = os.path.join(self.a, 'textures', ident + '.png')
        img = Image.open(p).convert('RGBA')
        animated = False
        if img.height > img.width:
            fr = 0
            mp = p + '.mcmeta'
            if os.path.exists(mp):
                with open(mp, encoding='utf-8') as f:
                    m = json.load(f).get('animation', {})
                frames = m.get('frames')
                if frames:
                    fr = frames[0] if isinstance(frames[0], int) else frames[0]['index']
            img = img.crop((0, fr * img.width, img.width, (fr + 1) * img.width))
            animated = True
        return img, animated, ident

    @staticmethod
    def _pick(node):
        """Erstes darstellbares Modell aus einer Item-Definition (GUI-Fall bevorzugt)."""
        t = node.get('type', '').split(':')[-1]
        if t == 'model':
            return ('model', node['model'], node.get('tints', []))
        if t == 'special':
            return ('special', node['model'].get('type', '').split(':')[-1], node['model'], node.get('base'))
        if t == 'select':
            for case in node.get('cases', []):
                w = case.get('when')
                w = w if isinstance(w, list) else [w]
                if 'gui' in w:
                    return Resolver._pick(case['model'])
            if 'fallback' in node:
                return Resolver._pick(node['fallback'])
            return Resolver._pick(node['cases'][0]['model'])
        if t == 'condition':
            return Resolver._pick(node['on_false'])
        if t == 'range_dispatch':
            if node.get('entries'):
                return Resolver._pick(node['entries'][0]['model'])
            return Resolver._pick(node['fallback'])
        if t == 'composite':
            return Resolver._pick(node['models'][0])
        raise ValueError('unbekannter Item-Modelltyp ' + t)

    def _model_chain(self, ident):
        textures, parents = {}, []
        cur = ident
        elements = None
        while cur:
            cur = cur.split(':', 1)[-1]
            parents.append(cur)
            if cur.startswith('builtin/'):
                break
            m = self._json('models', cur + '.json')
            for k, v in m.get('textures', {}).items():
                textures.setdefault(k, v)
            if elements is None and 'elements' in m:
                elements = m['elements']
            cur = m.get('parent')
        def res(v, depth=0):
            if isinstance(v, dict):
                v = v.get('sprite', '')
            while isinstance(v, str) and v.startswith('#') and depth < 10:
                v = textures.get(v[1:], v)
                depth += 1
            return v
        out = {k: res(v) for k, v in textures.items()}
        out = {k: (v.get('sprite', '') if isinstance(v, dict) else v) for k, v in out.items()}
        return out, parents, elements

    def icon(self, material):
        """-> (PIL-Bild 16x16, direkte Referenz oder None, Beschreibung)."""
        item = material.lower()
        if material in OVERRIDES:
            return OVERRIDES[material](self), None, 'Ersatz (eigene Ansicht aus Vanilla-Textur)'

        d = self._json('items', item + '.json')
        pick = self._pick(d['model'])
        if pick[0] == 'special':
            return self._special(item, pick), None, 'Ersatz (Sonder-Renderer %s)' % pick[1]
        _, model, tints = pick
        textures, parents, elements = self._model_chain(model)
        if any(p in ('item/generated', 'builtin/generated') for p in parents) or 'layer0' in textures:
            layers = []
            i = 0
            while 'layer%d' % i in textures:
                layers.append(textures['layer%d' % i])
                i += 1
            out = Image.new('RGBA', (16, 16))
            direct = None
            any_anim = False
            for li, lt in enumerate(layers):
                img, anim, ident = self.tex(lt)
                any_anim |= anim
                img = img.resize((16, 16), Image.NEAREST) if img.size != (16, 16) else img
                col = _tint_color(tints[li]) if li < len(tints) else None
                if col is not None:
                    img = _tint(img, col)
                out.alpha_composite(img)
            if len(layers) == 1 and not any_anim and (not tints or _tint_color(tints[0]) is None):
                img, _, ident = self.tex(layers[0])
                if img.size == (16, 16):
                    direct = 'minecraft:%s.png' % ident
            return out, direct, 'Itemtextur ' + ', '.join(layers)
        # Block-Item
        def t(*keys):
            for k in keys:
                if k in textures:
                    return self.tex(textures[k])[0]
            return None
        top = t('top', 'end', 'up', 'all', 'texture', 'particle', 'side')
        side = t('side', 'all', 'texture', 'particle', 'north', 'front')
        front = t('front', 'north', 'side', 'all', 'texture', 'particle')
        full = elements is None or (len(elements) == 1 and min(elements[0]['to'][i] - elements[0]['from'][i] for i in range(3)) >= 13)
        if full and top is not None and side is not None:
            col = _tint_color(tints[0]) if tints else None
            if col is not None:
                top, side, front = _tint(top, col), _tint(side, col), _tint(front, col)
            return cube16(top, side, front), None, 'Blockwürfel'
        # Sonderform (Druckplatte, Schnee, Mauer …): flache Seitenansicht der Haupttextur
        face = t('texture', 'particle', 'all', 'side', 'wall')
        if elements:
            ys = [e['from'][1] for e in elements] + [e['to'][1] for e in elements]
            h = max(ys) - min(ys)
            if h < 8:  # flach (Druckplatte, Schneeschicht) -> als niedriger Würfel
                return slab16(face, max(2, int(h))), None, 'flache Blockform'
            if 'wall' in textures:
                return cube16(face, face, face), None, 'Blockwürfel (Mauer)'
        return face, None, 'Blocktextur (flach)'

    def _special(self, item, pick):
        kind = pick[1]

        def face(path, x, y, w=8, h=8):
            img = self.tex(path)[0]
            return img.crop((x, y, x + w, y + h))

        if kind == 'player_head':
            f = face('entity/player/wide/steve', 8, 8)
            hat = face('entity/player/wide/steve', 40, 8)
            f.alpha_composite(hat)
            return f.resize((16, 16), Image.NEAREST)
        if kind == 'head':
            m = pick[2]
            k = m.get('kind', 'zombie')
            src = {'zombie': ('entity/zombie/zombie', 8, 8, 8), 'wither_skeleton': ('entity/skeleton/wither_skeleton', 8, 8, 8),
                   'skeleton': ('entity/skeleton/skeleton', 8, 8, 8), 'creeper': ('entity/creeper/creeper', 8, 8, 8),
                   'dragon': ('entity/enderdragon/dragon', 128, 46, 16), 'piglin': ('entity/piglin/piglin', 8, 8, 8)}[k]
            f = face(src[0], src[1], src[2], src[3], src[3])
            return f.resize((16, 16), Image.NEAREST)
        if kind == 'shield':
            f = face('entity/shield/shield_base_nopattern', 1, 1, 12, 22)
            return _fit16(f)
        if kind == 'banner':
            col = _DYE.get(pick[2].get('color', 'white'), (255, 255, 255))
            base = face('entity/banner/banner_base', 1, 1, 20, 40)
            pat = _tint(face('entity/banner/base', 1, 1, 20, 40), col)
            base.alpha_composite(pat)
            cloth = base.resize((8, 14), Image.NEAREST)
            out = Image.new('RGBA', (16, 16))
            out.alpha_composite(cloth, (4, 2))
            wood = (0x8F, 0x6A, 0x3E, 255)
            for x in range(2, 14):
                out.putpixel((x, 1), wood)
            return out
        if kind == 'decorated_pot':
            return self.tex('entity/decorated_pot/decorated_pot_side')[0]
        if kind == 'trident':
            return self.tex('item/trident')[0]
        raise ValueError('kein Ersatz für ' + item + ' / ' + kind)


_DYE = {'white': (0xF9, 0xFF, 0xFE), 'red': (0xB0, 0x2E, 0x26), 'black': (0x1D, 0x1D, 0x21)}


def _tint_color(tint):
    t = tint.get('type', '').split(':')[-1]
    v = tint.get('value') if t == 'constant' else tint.get('default')
    if v is None:
        return None
    v &= 0xFFFFFFFF
    if v == 0xFFFFFFFF:
        return None
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def _tint(img, rgb):
    a = np.asarray(img.convert('RGBA'), dtype=np.float64)
    a[..., 0] *= rgb[0] / 255
    a[..., 1] *= rgb[1] / 255
    a[..., 2] *= rgb[2] / 255
    return Image.fromarray(np.clip(a + 0.5, 0, 255).astype(np.uint8), 'RGBA')


def _fit16(img):
    w, h = img.size
    s = 16 / max(w, h)
    nw, nh = max(1, round(w * s)), max(1, round(h * s))
    small = img.resize((nw, nh), Image.NEAREST)
    out = Image.new('RGBA', (16, 16))
    out.alpha_composite(small, ((16 - nw) // 2, (16 - nh) // 2))
    return out


def cube16(top, side, front):
    """Inventar-Würfel direkt in 16x16 (inverse Abbildung je Zielpixel, nächster Nachbar – pixelig)."""
    D = 16
    out = Image.new('RGBA', (D, D))
    px = out.load()
    T, L, R, C = (8, 0.5), (1, 4.5), (15, 4.5), (8, 8.5)
    BL, BR = (1, 12.0), (15, 12.0)
    faces = [
        (T, (R[0] - T[0], R[1] - T[1]), (L[0] - T[0], L[1] - T[1]), top, 1.0),
        (L, (C[0] - L[0], C[1] - L[1]), (BL[0] - L[0], BL[1] - L[1]), front, 0.8),
        (C, (R[0] - C[0], R[1] - C[1]), (0, BR[1] - R[1]), side, 0.62),
    ]
    for (o, a, bv, tex, sh) in faces:
        tex = tex.convert('RGBA').resize((16, 16), Image.NEAREST)
        tp = tex.load()
        det = a[0] * bv[1] - a[1] * bv[0]
        for y in range(D):
            for x in range(D):
                if px[x, y][3]:
                    continue
                dx, dy = x + 0.5 - o[0], y + 0.5 - o[1]
                u = (dx * bv[1] - dy * bv[0]) / det
                v = (a[0] * dy - a[1] * dx) / det
                if 0 <= u < 1 and 0 <= v < 1:
                    r, g, b, al = tp[int(u * 16), int(v * 16)]
                    if al:
                        px[x, y] = (int(r * sh), int(g * sh), int(b * sh), 255)
    return out


def slab16(tex, h):
    """Flache Platte (Druckplatte/Schneeschicht) isometrisch: Deckfläche + schmale Seiten."""
    tex = tex.convert('RGBA').resize((16, 16), Image.NEAREST)
    top = tex
    side = tex.crop((0, 16 - h, 16, 16)).resize((16, 16), Image.NEAREST)
    full = cube16(top, side, side)
    # untere Teile des Würfels auf die Plattenhöhe zusammenschieben
    k = 7 - max(1, round(h * 7 / 16))
    out = Image.new('RGBA', (16, 16))
    out.alpha_composite(full.crop((0, 0, 16, 9)), (0, k))
    out.alpha_composite(full.crop((0, 9 + k if 9 + k < 16 else 15, 16, 16)), (0, 9 + k if 9 + k < 16 else 15))
    return out


def _shape(tex, rows):
    """Textur durch eine Pixel-Maske (Zeichenzeilen, '#' = sichtbar) schneiden."""
    tex = tex.convert('RGBA').resize((16, 16), Image.NEAREST)
    out = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                r, g, b, a = tex.getpixel((x, y))
                k = {'#': 1.0, 'd': 0.72, 'l': 1.18}[ch]
                out.putpixel((x, y), (min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), 255))
    return out


def _rod(tex, tip):
    tex = tex.convert('RGBA')
    a = np.asarray(tex, dtype=np.float64)
    m = a[..., 3] > 0
    body = tuple(int(v) for v in a[m][:, :3].mean(axis=0)) if m.any() else (200, 200, 200)
    out = Image.new('RGBA', (16, 16))
    hi = tuple(min(255, int(v * 1.25)) for v in body)
    lo = tuple(int(v * 0.6) for v in body)
    for i in range(2, 14):
        x, y = i, 15 - i
        out.putpixel((x, y), hi + (255,))
        if y + 1 < 16:
            out.putpixel((x, y + 1), lo + (255,))
    for (x, y) in tip:
        out.putpixel((x, y), body + (255,))
    return out


EGG = ['................', '......####......', '.....######.....', '....###l####....', '...###l######..',
       '...##l#######...', '..############..', '..############..', '..#####d#######.', '..############..',
       '..###d########..', '...##########...', '...####d#####...', '....########....', '.....######.....', '................']
EGG = [r[:16].ljust(16, '.') for r in EGG]
POT = ['................', '.....######.....', '.....#dddd#.....', '......####......', '....########....',
       '...##########...', '..############..', '..############..', '..############..', '..############..',
       '..############..', '..############..', '...##########...', '...##########...', '....dddddddd....', '................']

OVERRIDES = {
    'BEACON': lambda r: cube16(r.tex('block/beacon')[0], r.tex('block/beacon')[0], r.tex('block/beacon')[0]),
    'CACTUS': lambda r: cube16(r.tex('block/cactus_top')[0], r.tex('block/cactus_side')[0], r.tex('block/cactus_side')[0]),
    'CHORUS_FLOWER': lambda r: cube16(r.tex('block/chorus_flower')[0], r.tex('block/chorus_flower')[0], r.tex('block/chorus_flower')[0]),
    'MANGROVE_ROOTS': lambda r: cube16(r.tex('block/mangrove_roots_top')[0], r.tex('block/mangrove_roots_side')[0], r.tex('block/mangrove_roots_side')[0]),
    'DRAGON_EGG': lambda r: _shape(r.tex('block/dragon_egg')[0], EGG),
    'DECORATED_POT': lambda r: _shape(r.tex('entity/decorated_pot/decorated_pot_side')[0], POT),
    'END_ROD': lambda r: _rod(r.tex('block/end_rod')[0].crop((0, 0, 2, 15)), [(1, 13), (2, 14), (1, 14), (2, 13), (3, 14)]),
    'LIGHTNING_ROD': lambda r: _rod(r.tex('block/lightning_rod')[0].crop((0, 4, 2, 16)), [(12, 1), (13, 1), (14, 1), (12, 2), (13, 2), (14, 2), (12, 3), (13, 3), (14, 3)]),
}
