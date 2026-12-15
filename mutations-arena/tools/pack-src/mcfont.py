"""Zugriff auf die Vanilla-Schriftbitmaps des 26.3-Clients (minecraft:font/ascii.png, accented.png,
nonlatin_european.png) – Breiten exakt wie BitmapProvider sie berechnet, Text-Rendering für eingebackene
Beschriftungen."""
import json
import os

import numpy as np
from PIL import Image

import px


class McFont:
    def __init__(self, assets):
        self.assets = assets  # .../assets/minecraft
        d = json.load(open(os.path.join(assets, 'font', 'include', 'default.json'), encoding='utf-8'))
        self.providers = []
        self.where = {}
        for p in d['providers']:
            if p['type'] != 'bitmap':
                continue
            rel = p['file'].split(':', 1)[1]
            img = Image.open(os.path.join(assets, 'textures', rel)).convert('RGBA')
            rows = p['chars']
            cw, ch = img.width // len(rows[0]), img.height // len(rows)
            height = p.get('height', 8)
            prov = {'file': p['file'], 'rel': rel, 'img': img, 'rows': rows, 'cw': cw, 'ch': ch,
                    'height': height, 'ascent': p['ascent'], 'arr': np.asarray(img)}
            self.providers.append(prov)
            for gy, r in enumerate(rows):
                for gx, c in enumerate(r):
                    if c == '\0':
                        continue
                    # erster Provider gewinnt (Reihenfolge wie in default.json)
                    self.where.setdefault(c, (prov, gx, gy))

    def has(self, c):
        return c == ' ' or c in self.where

    def actual_width(self, c):
        prov, gx, gy = self.where[c]
        a = prov['arr'][gy * prov['ch']:(gy + 1) * prov['ch'], gx * prov['cw']:(gx + 1) * prov['cw'], 3]
        cols = np.nonzero(a.max(axis=0))[0]
        return int(cols[-1]) + 1 if len(cols) else 0

    def advance(self, c, scale_height=None):
        """Vorschub wie BitmapProvider: (int)(0.5 + actualWidth * height/cellHeight) + 1."""
        if c == ' ':
            return 4
        prov, _, _ = self.where[c]
        h = prov['height'] if scale_height is None else scale_height(prov)
        s = h / prov['ch']
        return int(0.5 + self.actual_width(c) * s) + 1

    def width(self, text):
        return sum(self.advance(c) for c in text)

    def cell(self, c):
        prov, gx, gy = self.where[c]
        return prov['arr'][gy * prov['ch']:(gy + 1) * prov['ch'], gx * prov['cw']:(gx + 1) * prov['cw']]

    def draw(self, cv, x, y, text, col, scale=1, shadow=None, bold=False):
        """Text mit Oberkante der ASCII-Zeile bei y (Grundlinie y+7*scale) malen. Gibt Endposition x zurück."""
        for c in text:
            if c == ' ':
                x += 4 * scale
                continue
            prov, _, _ = self.where[c]
            cell = self.cell(c)
            top = y + (7 - prov['ascent']) * scale
            mask = (cell[..., 3] > 0).astype(np.float64)
            if scale != 1:
                mask = np.kron(mask, np.ones((scale, scale)))
            layer = px.tint_mask(mask, col)
            if shadow:
                px.over(cv, px.tint_mask(mask, shadow), x + scale, top + scale)
                if bold:
                    px.over(cv, px.tint_mask(mask, shadow), x + 2 * scale, top + scale)
            px.over(cv, layer, x, top)
            if bold:
                px.over(cv, layer, x + scale, top)
            x += self.advance(c) * scale + (scale if bold else 0)
        return x

    def text_width(self, text, scale=1, bold=False):
        return sum((4 if c == ' ' else self.advance(c) + (1 if bold else 0)) for c in text) * scale
