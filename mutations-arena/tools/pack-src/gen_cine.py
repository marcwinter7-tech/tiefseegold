"""Vollbild-Szenen für Göttlich (8), Glitch (9) und Evolution (10): fertige Einzelbilder aus cine/render.js als
Menü-Glyphen, dazu Kartenrahmen, Kartenaufschriften, die Entwicklung mitten im Match und der Bluescreen.

Die Bühne ist 480x270 GUI-Pixel groß und liegt mittig hinter der Kiste: Bühne (0, 0) = Menü (-152, -24)."""
import json
import os

import numpy as np
from PIL import Image

import px
import style as S
from px import hexc

KINDS = {'god': 8, 'glitch': 9, 'evo': 10}
OX, OY = -152, -24
W, H = 480, 270
TW, TH = 240, 90
CARD_IDS = {'god': ['zorn-des-himmels', 'aegis', 'waage-der-goetter', 'juengster-tag'],
            'glitch': ['fehler-404', 'lag', 'copy-paste', 'bluescreen'],
            'evo': ['drachenei', 'rostige-klinge', 'kokon', 'saatkorn']}
DARK = (8, 6, 16)
SHEET = 8          # Bilder je Textur
FADE_IN = (0.35, 0.65, 0.88)
FADE_OUT = (0.8, 0.5, 0.22)


def load(d, n):
    return np.asarray(Image.open(os.path.join(d, n + '.png')).convert('RGBA'))


def _edge():
    """Ränder laufen ins Dunkle, damit die Szene auch bei kleinerer GUI-Größe sauber in den schwarzen Grund übergeht."""
    ys, xs = np.mgrid[0:H, 0:W]
    d = np.minimum(np.minimum(xs, W - 1 - xs) / 26.0, np.minimum(ys, H - 1 - ys) / 16.0)
    return np.clip(np.floor(d * 8) / 8 + 0.06, 0, 1)[..., None]


def _sheet(reg, file, cells, ctx, top, cw, ch):
    """Zellen (RGBA uint8) untereinander/nebeneinander in eine Textur; gibt je Zelle (Zeichen, Vorschub) zurück."""
    cols = max(1, min(len(cells), 480 // cw))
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
            nz = np.nonzero(cells[i][..., 3].max(axis=0))[0]
            out.append((g, int(nz[-1]) + 2 if len(nz) else 1))
        grid.append(line)
    im = Image.fromarray(img)
    if (img[..., 3] == 255).all():
        im = im.convert('RGB').quantize(160, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    else:
        im = im.quantize(200, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    p = os.path.join(reg.tex_dir, file + '.png')
    im.save(p, optimize=True)
    # Vorschub aus der gespeicherten Datei bestimmen (Alpha kann beim Reduzieren wegfallen)
    back = np.asarray(Image.open(p).convert('RGBA'))[..., 3]
    fixed = []
    for i, (g, _) in enumerate(out):
        r, c = divmod(i, cols)
        nz = np.nonzero(back[r * ch:(r + 1) * ch, c * cw:(c + 1) * cw].max(axis=0))[0]
        fixed.append((g, int(nz[-1]) + 2 if len(nz) else 1))
    from fontreg import ascent_for
    reg.ref_bitmap('mutationsarena:font/%s.png' % file, ch, ascent_for(ctx, top), grid)
    return fixed


def _entry(reg, name, parts, width, x):
    s, pen = '', 0
    for dx, (g, adv) in parts:
        s += reg.spaces(dx - pen) + g
        pen = dx + adv
    s += reg.spaces(width + 1 - pen)
    reg.glyphs[name] = {'char': s, 'advance': width + 1, 'width': width, 'x': x, 'ctx': 'menu'}


def scenes(reg, d, meta):
    edge = _edge()
    dark = np.array(DARK, float)
    for kind, tier in KINDS.items():
        m = meta[kind]
        n = len(m['at'])
        frames = []
        for i in range(n):
            f = load(d, '%s_%03d' % (kind, i)).astype(float)
            rgb = f[..., :3] * edge + dark * (1 - edge)
            frames.append(np.dstack([rgb, np.full((H, W), 255.0)]).round().astype(np.uint8))
        at = list(m['at'])
        # Einblenden über dem echten Menü und Ausblenden auf die aufgedeckte Karte
        for i, a in enumerate(FADE_IN):
            frames[i][..., 3] = int(a * 255)
        for i, a in enumerate(FADE_OUT):
            f = frames[n - 1].copy()
            f[..., 3] = int(a * 255)
            frames.append(f)
            at.append(m['len'] + 2 * i)
        at.append(m['len'] + 2 * len(FADE_OUT))
        n = len(frames)
        tiles = [[None] * 6 for _ in range(n)]
        for r in range(3):
            solid = list(range(3, n - 3))
            groups = [[0, 1, 2, n - 3, n - 2, n - 1]] + [solid[i:i + SHEET] for i in range(0, len(solid), SHEET)]
            for gi, grp in enumerate(groups):
                cells, ref, seen = [], {}, {}
                for i in grp:
                    for c in range(2):
                        cell = frames[i][r * TH:(r + 1) * TH, c * TW:(c + 1) * TW]
                        key = cell.tobytes()
                        if key not in seen:
                            seen[key] = len(cells)
                            cells.append(cell)
                        ref[(i, c)] = seen[key]
                got = _sheet(reg, 'cine_%d_%d_%02d' % (tier, r, gi), cells, 'menu', OY + r * TH, TW, TH)
                for (i, c), k in ref.items():
                    tiles[i][r * 2 + c] = got[k]
        for i in range(n):
            _entry(reg, 'cine_%d_%03d' % (tier, i), [((t % 2) * TW, tiles[i][t]) for t in range(6)], W, OX)
        reg.layout['cine_%d_n' % tier] = n
        reg.layout['cine_%d_len' % tier] = m['len']
        reg.layout['cine_%d_at' % tier] = at
        reg.layout['cine_%d_card' % tier] = {'god': 66, 'glitch': 112, 'evo': 120}[kind]


def labels(reg, d):
    """Kartenaufschrift (Symbol, Name) in doppelter Auflösung: 172x244 Pixel auf 86x122 GUI-Pixel."""
    for kind, tier in KINDS.items():
        cy = 254 if kind == 'god' else 238
        for c, cid in enumerate(CARD_IDS[kind]):
            for v in range({'god': 1, 'glitch': 2, 'evo': 3}[kind]):
                img = load(d, 'label_%s_%d_%d' % (kind, c, v)).astype(float) / 255
                name = 'cine_card_%s_%d' % (cid, v)
                reg.bitmap(name, img, 'menu', OY + (cy - 122) // 2, height=122, x=OX + 197,
                           file='cine_label_%d_%d_%d' % (tier, c, v))


def evo_sprites(reg, d, meta):
    """Ei, Jungtier und Verwandlung je Evolutionskarte (liegen über der neutralen Szene)."""
    n = len(meta['evo']['at'])
    x0, x1 = 132, 348
    for c, cid in enumerate(CARD_IDS['evo']):
        idx = [i for i in range(n) if os.path.exists(os.path.join(d, 'evocard_%d_%03d.png' % (c, i)))]
        img = {i: load(d, 'evocard_%d_%03d' % (c, i)) for i in idx}
        idx = [i for i in idx if img[i][..., 3].max() > 0]
        # gemeinsamer Ausschnitt je Block hält die Texturen klein
        for gi in range(0, len(idx), 12):
            grp = idx[gi:gi + 12]
            a = np.max([img[i][:, x0:x1, 3] for i in grp], axis=0)
            ys = np.nonzero(a.max(axis=1))[0]
            y0, y1 = int(ys[0]), int(ys[-1]) + 1
            y1 = min(y1, y0 + 250)
            cells = []
            for i in grp:
                cell = img[i][y0:y1, x0:x1].copy()
                cell[..., 3] = np.where(cell[..., 3] >= 110, 255, 0)
                cells.append(cell)
            got = _sheet(reg, 'cine_evo_%d_%02d' % (c, gi // 12), cells, 'menu', OY + y0, x1 - x0, y1 - y0)
            for i, g in zip(grp, got):
                _entry(reg, 'cine_evo_%s_%03d' % (cid, i), [(0, g)], x1 - x0, OX + x0)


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
    labels(reg, d)
    evo_sprites(reg, d, meta)
    evolve(reg, d)
    bluescreen(reg, font)
    black(reg)
