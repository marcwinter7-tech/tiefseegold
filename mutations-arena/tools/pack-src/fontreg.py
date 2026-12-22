"""Glyph-Registry: vergibt PUA-Zeichen, schreibt Bitmap-Provider, Leerzeichen-Provider und die
Glyphen-Tabelle (pack-glyphs.json) – Vorschub exakt wie Minecraft (BitmapProvider) ihn berechnet."""
import os

import numpy as np
from PIL import Image

import px

# Bezugssysteme für die vertikale Lage (ascent): Oberkante eines Glyphs = Zeilenoberkante + 7 - ascent
#  menu:      Menütitel, Zeilenoberkante GUI-y 6 (Kiste)              -> ascent = 13 - top
#  actionbar: Actionbar, Zeilenoberkante guiHeight-72                 -> ascent = -65 - top   (top relativ zu guiHeight, negativ)
#  title:     Title (x4 skaliert), Zeilenoberkante -10 Einheiten      -> ascent = -3 - top    (top in Einheiten relativ zur Bildschirmmitte)
#  bossbar:   Bossbar-Name, Zeilenoberkante y 3                        -> ascent = 10 - top
#  subtitle:  Untertitel (x2 skaliert), Zeilenoberkante +5 Einheiten   -> ascent = 12 - top
#  chat:      normale Zeile (Chat, Namensschild), Zeilenoberkante 0  -> ascent = 7 - top
CTX_LINE_TOP = {'menu': 6, 'actionbar': -72, 'title': -10, 'bossbar': 3, 'subtitle': 5, 'chat': 0}


def ascent_for(ctx, top):
    return CTX_LINE_TOP[ctx] + 7 - top


class FontReg:
    SPACE_BASE = 0xF800  # Leerzeichen-Glyphen
    GLYPH_BASE = 0xE000
    LINE_BASE = 0xEC00
    CINE_BASE = 0xF0000  # Szenenbilder (eigener Bereich, damit E000–EBFF frei bleibt)

    def __init__(self, pack_dir):
        self.pack = pack_dir
        self.tex_dir = os.path.join(pack_dir, 'assets', 'mutationsarena', 'textures', 'font')
        os.makedirs(self.tex_dir, exist_ok=True)
        self.providers = []
        self.next_glyph = self.GLYPH_BASE
        self.next_line = self.LINE_BASE
        self.next_cine = self.CINE_BASE
        self.used = set()
        self.glyphs = {}
        self.lines = {}
        self.icons = {}
        self.layout = {}
        self.space = {}
        self.space_adv = {}
        self.files = set()
        self.meta = {}
        self._space_provider()

    # ---------- Zeichen ----------
    def _alloc(self, kind='glyph'):
        if kind == 'glyph':
            c = self.next_glyph
            self.next_glyph += 1
            assert c < self.LINE_BASE
        else:
            c = self.next_line
            self.next_line += 1
            assert c < self.SPACE_BASE
        assert c not in self.used
        self.used.add(c)
        return chr(c)

    def alloc_cine(self):
        c = self.next_cine
        self.next_cine += 1
        self.used.add(c)
        return chr(c)

    def _space_provider(self):
        adv = {}
        cp = self.SPACE_BASE
        for i in range(8):
            for sign in (1, -1):
                v = sign * (1 << i)
                ch = chr(cp)
                cp += 1
                self.used.add(ord(ch))
                adv[ch] = v
                self.space[str(v)] = ch
        self.space_adv = adv
        self.space_cp = cp
        self.providers.append({'type': 'space', 'advances': adv})

    def extra_space(self, advance):
        """Zusätzliches Leerzeichen mit beliebigem Vorschub (z. B. Leertaste der versetzten Alphabete)."""
        ch = chr(self.space_cp)
        self.space_cp += 1
        self.used.add(ord(ch))
        self.providers[0]['advances'][ch] = advance
        return ch

    def spaces(self, n):
        """Abstand n aus Zweierpotenzen zusammensetzen (wie das Plugin es tut)."""
        out = []
        sign = 1 if n >= 0 else -1
        n = abs(int(n))
        for i in range(7, -1, -1):
            while n >= (1 << i):
                out.append(self.space[str(sign * (1 << i))])
                n -= 1 << i
        return ''.join(out)

    # ---------- Bitmap-Glyphen ----------
    @staticmethod
    def advance_of(img_alpha, height, cell_h):
        cols = np.nonzero(img_alpha.max(axis=0) > 0)[0]
        aw = int(cols[-1]) + 1 if len(cols) else 0
        return int(0.5 + aw * (height / cell_h)) + 1

    def bitmap(self, name, cv, ctx, top, height=None, file=None, x=None, meta=None):
        """cv (Leinwand) als eigenes PNG speichern und als Glyph registrieren.
        top = Oberkante im jeweiligen Bezugssystem (ctx), height = Höhe in Schrift-Einheiten (Standard: Bildhöhe)."""
        h, w = cv.shape[:2]
        assert h <= 256 and w <= 256, (name, w, h)
        height = h if height is None else height
        asc = ascent_for(ctx, top)
        assert asc <= height, (name, asc, height)
        file = file or name
        path = os.path.join(self.tex_dir, file + '.png')
        px.save(cv, path)
        self.files.add(path)
        img = np.asarray(Image.open(path).convert('RGBA'))
        ch = self._alloc()
        self.providers.append({'type': 'bitmap', 'file': 'mutationsarena:font/%s.png' % file,
                               'height': height, 'ascent': asc, 'chars': [ch]})
        adv = self.advance_of(img[..., 3], height, h)
        entry = {'char': ch, 'advance': adv}
        if x is not None:
            entry['x'] = x
        entry['width'] = round(w * height / h, 3) if height != h else w
        entry['top'] = top
        entry['ctx'] = ctx
        if meta:
            entry.update(meta)
        self.glyphs[name] = entry
        return entry

    def composite(self, name, parts, width, x=None, meta=None):
        """Mehrere Glyphen als ein Eintrag: parts = [(x_offset, glyph_name), ...]. Vorschub = width + 1."""
        s = ''
        pen = 0
        for dx, g in parts:
            e = self.glyphs.pop(g)
            s += self.spaces(dx - pen) + e['char']
            pen = dx + e['advance']
        s += self.spaces(width + 1 - pen)
        entry = {'char': s, 'advance': width + 1, 'width': width}
        if x is not None:
            entry['x'] = x
        if meta:
            entry.update(meta)
        self.glyphs[name] = entry
        return entry

    def alias(self, name, other):
        self.glyphs[name] = dict(self.glyphs[other])

    def ref_bitmap(self, file_id, height, asc, grid):
        """Provider auf eine vorhandene Textur (Vanilla oder eigene) mit eigenem Zeichenraster."""
        self.providers.append({'type': 'bitmap', 'file': file_id, 'height': height, 'ascent': asc, 'chars': grid})

    def bitmap_wide(self, name, cv, ctx, top, height=None, x=None, file=None, slice_w=256):
        """Breite Bilder (> 256 px) in Streifen zerlegen und als ein Eintrag (composite) registrieren.
        Streifenbreite * height / Bildhöhe muss ganzzahlig sein (Abstände in Schrift-Einheiten)."""
        h, w = cv.shape[:2]
        height = h if height is None else height
        if w <= slice_w:
            return self.bitmap(name, cv, ctx, top, height=height, x=x, file=file)
        k = h // height if h % height == 0 else 1
        slice_w -= slice_w % max(1, k)
        parts = []
        for i, x0 in enumerate(range(0, w, slice_w)):
            nm = '_%s_s%d' % (name, i)
            self.bitmap(nm, cv[:, x0:x0 + slice_w], ctx, top, height=height, file='%s_%d' % (file or name, i))
            parts.append((x0 * height // h, nm))
        return self.composite(name, parts, w * height // h, x=x)
