"""Vollbild-Szenen der sechs Sonder-Seltenheiten (Mythisch 5 … Evolution 10): fertige Einzelbilder aus cine/render.js als
Menü-Glyphen, dazu Kartenrahmen, Kartenaufschriften, die Entwicklung mitten im Match und der Bluescreen.

Die Bühne ist 512x256 GUI-Pixel groß und liegt mittig hinter der Kiste. Die Mitte (256x256) hat 1,5 oder 2 Texturpixel je
GUI-Pixel (scharf), die abgedunkelten Seiten 1. Koordinaten der alten 480x270-Bühne: (0, 0) = Menü (-152, -24)."""
import json
import os

import numpy as np
from PIL import Image

import px
import style as S
from px import hexc

KINDS = {'myth': 5, 'curse': 6, 'secret': 7, 'god': 8, 'glitch': 9, 'evo': 10}
OX, OY = -152, -24
SX, SY, SW = -168, -16, 512   # Bühne im Menü
T = 128                       # Kachel in der Mitte (GUI-Pixel)
CARD_IDS = {'god': ['zorn-des-himmels', 'aegis', 'waage-der-goetter', 'juengster-tag'],
            'glitch': ['fehler-404', 'lag', 'copy-paste', 'bluescreen'],
            'evo': ['drachenei', 'rostige-klinge', 'kokon', 'saatkorn']}
DARK = (8, 6, 16)
SHEET = 8          # Bilder je Textur
FADE_IN = (0.35, 0.65, 0.88)
FADE_OUT = (0.8, 0.5, 0.22)


def load(d, n):
    return np.asarray(Image.open(os.path.join(d, n + '.png')).convert('RGBA'))


def _sheet(reg, file, cells, ctx, top, cw, ch, height=None):
    """Zellen (RGBA uint8) untereinander/nebeneinander in eine Textur; gibt je Zelle (Zeichen, Vorschub) zurück."""
    height = height or ch
    adv = lambda nz: int(0.5 + (int(nz[-1]) + 1) * height / ch) + 1 if len(nz) else 1
    cols = min(len(cells), 1024 // cw, 4 if cw > 128 else 8)
    rows = (len(cells) + cols - 1) // cols
    img = np.zeros((rows * ch, cols * cw, 4), np.uint8)
    out, grid = [], []
    for r in range(rows):
        line = ''
        for c in range(cols):
            i = r * cols + c
            if i >= len(cells):
                line += '\0'
                continue
            img[r * ch:(r + 1) * ch, c * cw:(c + 1) * cw] = cells[i]
            g = reg.alloc_cine()
            line += g
            out.append(g)
        grid.append(line)
    im = Image.fromarray(img)
    if (img[..., 3] == 255).all():
        im = im.convert('RGB').quantize(240, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    else:
        im = im.quantize(200, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    p = os.path.join(reg.tex_dir, file + '.png')
    im.save(p, optimize=True)
    # Vorschub aus der gespeicherten Datei bestimmen (Alpha kann beim Reduzieren wegfallen)
    back = np.asarray(Image.open(p).convert('RGBA'))[..., 3]
    fixed = []
    for i, g in enumerate(out):
        r, c = divmod(i, cols)
        nz = np.nonzero(back[r * ch:(r + 1) * ch, c * cw:(c + 1) * cw].max(axis=0))[0]
        fixed.append((g, adv(nz)))
    from fontreg import ascent_for
    reg.ref_bitmap('mutationsarena:font/%s.png' % file, height, ascent_for(ctx, top), grid)
    return fixed


def _entry(reg, name, parts, width, x):
    s, pen = '', 0
    for dx, (g, adv) in parts:
        s += reg.spaces(dx - pen) + g
        pen = dx + adv
    s += reg.spaces(width + 1 - pen)
    reg.glyphs[name] = {'char': s, 'advance': width + 1, 'width': width, 'x': x, 'ctx': 'menu'}


def scenes(reg, d, meta):
    for kind, tier in KINDS.items():
        m = meta[kind]
        n = len(m['at'])
        at = list(m['at'])
        # 6 Kacheln je Bild: Mitte 2x2 (scharf), dazu je ein Streifen links und rechts (1x)
        spots = [(128, 0, T), (256, 0, T), (128, T, T), (256, T, T), (0, 0, 256), (384, 0, 256)]
        frames = []
        for i in range(n):
            im = Image.open(os.path.join(d, '%s_%03d.png' % (kind, i))).convert('RGB')
            z = m['z'][i]
            px_ = lambda v: int(v * z)
            cells = []
            for x, y, h in spots:
                cell = im.crop((px_(x), px_(y), px_(x + T), px_(y + h)))
                if h == 256:
                    cell = cell.resize((T, 256), Image.Resampling.BOX)
                a = np.asarray(cell)
                cells.append(np.dstack([a, np.full(a.shape[:2], 255, np.uint8)]))
            frames.append(cells)

        def faded(cells, alpha):
            out = [c.copy() for c in cells]
            for c in out:
                c[..., 3] = int(alpha * 255)
            return out
        # Einblenden über dem echten Menü und Ausblenden auf die aufgedeckte Karte
        for i, a in enumerate(FADE_IN):
            frames[i] = faded(frames[i], a)
        last = frames[n - 1]
        for i, a in enumerate(FADE_OUT):
            frames.append(faded(last, a))
            at.append(m['len'] + 2 * i)
        at.append(m['len'] + 2 * len(FADE_OUT))
        n = len(frames)
        tiles = [[None] * 6 for _ in range(n)]
        for t, (x, y, h) in enumerate(spots):
            seen, order = {}, {}
            for i in range(n):          # gleiche Kacheln nur einmal speichern
                key = frames[i][t].tobytes()
                order[i] = key
                seen.setdefault(key, frames[i][t])
            groups, cur = [], []
            for key, cell in seen.items():
                kind_ = (cell.shape, cell[0, 0, 3] == 255)
                if cur and (len(cur) == SHEET or cur_kind != kind_):
                    groups.append(cur)
                    cur = []
                cur_kind = kind_
                cur.append(key)
            groups.append(cur)
            got = {}
            for gi, grp in enumerate(groups):
                cells = [seen[k] for k in grp]
                ch, cw = cells[0].shape[:2]
                for k, g in zip(grp, _sheet(reg, 'cine_%d_%d_%02d' % (tier, t, gi), cells, 'menu', SY + y, cw, ch, h)):
                    got[k] = g
            for i in range(n):
                tiles[i][t] = got[order[i]]
        for i in range(n):
            _entry(reg, 'cine_%d_%03d' % (tier, i), [(spots[t][0], tiles[i][t]) for t in (4, 0, 1, 5, 2, 3)], SW, SX)
        reg.layout['cine_%d_n' % tier] = n
        reg.layout['cine_%d_len' % tier] = m['len']
        reg.layout['cine_%d_at' % tier] = at
        reg.layout['cine_%d_card' % tier] = {'myth': 104, 'curse': 100, 'secret': 128, 'god': 66, 'glitch': 112, 'evo': 120}[kind]


def labels(reg, d, meta):
    """Kartenaufschrift (Symbol, Name) in doppelter Auflösung: 172x244 Pixel auf 86x122 GUI-Pixel."""
    for kind, tier in KINDS.items():
        cy = {'god': 254, 'secret': 234}.get(kind, 238)
        for c, cid in enumerate(CARD_IDS.get(kind) or meta[kind]['ids']):
            for v in range({'glitch': 2, 'evo': 3}.get(kind, 1)):
                img = load(d, 'label_%s_%d_%d' % (kind, c, v)).astype(float) / 255
                name = 'cine_card_%s_%d' % (cid, v)
                reg.bitmap(name, img, 'menu', OY + (cy - 122) // 2, height=122, x=OX + 197,
                           file='cine_label_%d_%d_%d' % (tier, c, v))


def evo_sprites(reg, d, meta):
    """Ei, Jungtier und Verwandlung je Evolutionskarte (liegen über der neutralen Szene)."""
    m = meta['evo']
    for c, cid in enumerate(CARD_IDS['evo']):
        img = {}
        for i in range(len(m['at'])):
            if os.path.exists(os.path.join(d, 'evocard_%d_%03d.png' % (c, i))):
                a = load(d, 'evocard_%d_%03d' % (c, i)).copy()
                a[..., 3] = np.where(a[..., 3] >= 110, 255, 0)
                if a[..., 3].max():
                    img[i] = a
        idx, parts = list(img), {i: [] for i in img}
        for gi in range(0, len(idx), 3):      # gemeinsamer Ausschnitt je Block hält die Texturen klein
            grp = idx[gi:gi + 3]
            z = m['z'][grp[0]]
            assert all(m['z'][i] == z for i in grp)
            al = np.max([img[i][..., 3] for i in grp], axis=0)
            ys, xs = np.nonzero(al.max(axis=1))[0], np.nonzero(al.max(axis=0))[0]
            x0, y0 = int(xs[0] / z) // 2 * 2, int(ys[0] / z) // 2 * 2
            x1, y1 = int(xs[-1] / z) // 2 * 2 + 2, int(ys[-1] / z) // 2 * 2 + 2
            for ty, y in enumerate(range(y0, y1, T)):
                for tx, x in enumerate(range(x0, x1, T)):
                    w, h = min(T, x1 - x), min(T, y1 - y)
                    use = [i for i in grp if img[i][int(y * z):int((y + h) * z), int(x * z):int((x + w) * z), 3].max()]
                    if not use:
                        continue
                    cells = [img[i][int(y * z):int((y + h) * z), int(x * z):int((x + w) * z)] for i in use]
                    got = _sheet(reg, 'cine_evo_%d_%02d_%d%d' % (c, gi // 3, ty, tx), cells, 'menu', SY + y, int(w * z), int(h * z), h)
                    for i, g in zip(use, got):
                        parts[i].append((x, g))
        for i in idx:
            _entry(reg, 'cine_evo_%s_%03d' % (cid, i), parts[i], SW, SX)


def _scaled(img, k):
    return np.kron(img, np.ones((k, k, 1)))


def evolve(reg, d):
    """Entwicklung mitten im Match (Untertitel-Ebene, 2x): Silhouette der alten Stufe, weißer Blitz, neue Stufe mit Strahlen."""
    N = 96
    ys, xs = np.mgrid[0:N, 0:N]
    X, Y = xs + .5 - N / 2, ys + .5 - N / 2
    rad = np.sqrt(X * X + Y * Y)
    ang = np.degrees(np.arctan2(X, -Y))
    for c, cid in enumerate(CARD_IDS['evo']):
        for v in range(3):
            sp = load(d, 'evoicon_%d_%d' % (c, v)).astype(float) / 255
            k = max(2, min(4, 48 // max(sp.shape[:2])))
            big = _scaled(sp, k)
            hh, ww = big.shape[:2]
            for mode in ('a', 'w', 'r', 's'):   # normal, weiße Silhouette, Strahlen, Strahlen gedreht
                cv = px.canvas(N, N)
                if mode in 'rs':
                    col = hexc('#7FF0BD')
                    sp1 = ((ang + (0 if mode == 'r' else 12)) % 24 < 9) & (rad < 47)
                    px.over(cv, px.tint_mask(sp1 * np.clip(1 - rad / 48, 0, 1) * 0.75, col))
                part = big.copy()
                if mode == 'w':
                    part[..., :3] = hexc('#EAFFF4')[:3]
                px.over(cv, part, (N - ww) // 2, (N - hh) // 2)
                reg.bitmap('evo_%s_%d_%s' % (cid, v, mode), cv, 'title', -46, height=N // 4 * 2, file='evo_%d_%d_%s' % (c, v, mode))


def bluescreen(reg, font):
    """Bildfehler über den ganzen Schirm: 4 Bilder, 240 Einheiten breit (Title, 4x)."""
    rnd = np.random.RandomState(404)
    cols = [hexc(c) for c in ('#FF3EC8', '#35F2FF', '#FFFFFF', '#05040A', '#8A0F73')]
    for f in range(4):
        c = px.canvas(240, 136)
        px.rect(c, 0, 0, 240, 136, hexc('#8A0F73') if f % 2 == 0 else hexc('#0A0714'))
        for _ in range(150):
            w, h = int(4 + rnd.rand() ** 2 * 70), int(1 + rnd.rand() * 6)
            px.rect(c, int(rnd.rand() * 240) - w // 2, int(rnd.rand() * 136), w, h, cols[rnd.randint(5)])
        if f % 2 == 0:
            for k, (txt, sc) in enumerate(((':(', 4), ('SYSTEMFEHLER', 1), ('Bitte warten ...', 1))):
                x, y = 120 - font.text_width(txt) * sc // 2, (34, 66, 78)[k]   # mittig: seitlich schneidet der Schirm ab
                px.rect(c, x - 4, y - 3, font.text_width(txt) * sc + 8, 8 * sc + 5, hexc('#8A0F73'))
                pen = x
                for ch in txt:
                    if ch != ' ':
                        font.draw(c, pen, y, ch, S.WHITE, scale=sc)
                    pen += (font.advance(ch) if ch != ' ' else 4) * sc
        reg.bitmap('fx_blue_%d' % f, c, 'title', -68)


def black(reg):
    """Schwarzer Grund hinter der Szene, größer als jeder Bildschirm (Title: 400x200 Einheiten = 1600x800 GUI-Pixel)."""
    c = px.canvas(32, 32)
    px.rect(c, 0, 0, 32, 32, (DARK[0] / 255, DARK[1] / 255, DARK[2] / 255, 1))
    for i in range(2):
        reg.bitmap('_cb%d' % i, c, 'title', -100, height=200, file='cine_black')
    reg.composite('fx_cine_black', [(0, '_cb0'), (200, '_cb1')], 400)


def frames(reg_dir_loader, D, font, tier, k):
    """Kartenrahmen im Menü (56x100) aus der Szene, Knopf in der Menüschrift."""
    kind = {v: n for n, v in KINDS.items()}[tier]
    c = load(reg_dir_loader, 'frame_%s_%d' % (kind, k)).astype(float) / 255
    bx, by, bw, bh = D.BTN
    D._button(c, font, D.PAD + bx, D.PAD + by, bw, bh, S.RAR_COL[tier], 'WÄHLEN', S.INK)
    return c


def build(reg, font, d):
    with open(os.path.join(d, 'meta.json'), encoding='utf-8') as f:
        meta = json.load(f)
    scenes(reg, d, meta)
    labels(reg, d, meta)
    evo_sprites(reg, d, meta)
    evolve(reg, d)
    bluescreen(reg, font)
    black(reg)
