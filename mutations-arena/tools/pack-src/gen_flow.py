"""Glyphen, Modelle und Texturen für Runden-Start, Rundenende, Matchende, Goldhaufen und Arena-Events.

Maßeinheiten im Title: 1 Einheit = 4 GUI-Pixel (Title ist x4 skaliert). Bilder mit 4 px je Einheit sind
pixelgenau (1 Bildpixel = 1 GUI-Pixel); große Schriftzüge nutzen 2 px je Einheit (1 Bildpixel = 2 GUI-Pixel).
Untertitel: 1 Einheit = 2 GUI-Pixel. Chat: 1 Einheit = 1 GUI-Pixel.
"""
import json
import math
import os

import numpy as np
from PIL import Image

import eventart
import icons as IC
import px
from px import hexc

# Arenen wie im Runden-Start-Prototyp (Farbe, Emblem)
ARENAS = [
    ('saeulenhalle', 'Säulenhalle', '#F2E3B3'),
    ('schwebende_inseln', 'Schwebende Inseln', '#8FE3FF'),
    ('lavagrube', 'Lavagrube', '#FF7A2A'),
    ('labyrinth', 'Labyrinth', '#7BEA88'),
    ('eisfeld', 'Eisfeld', '#B9E6FF'),
    ('unterwasser_dom', 'Unterwasser-Dom', '#5EE8C8'),
    ('pilzwald', 'Pilzwald', '#FF6B8A'),
    ('amethyst_hoehle', 'Amethyst-Höhle', '#C58BFF'),
    ('netherfestung', 'Netherfestung', '#FF5A4A'),
    ('kirschgarten', 'Kirschgarten', '#FFB7D5'),
    ('tiefe_stadt', 'Tiefe Stadt', '#3FD8E0'),
    ('endinsel', 'Das Ende', '#D58BFF'),
    ('friedhof', 'Friedhof', '#9FB4A0'),
    ('elderwald', 'Elderwald', '#7FE08A'),
    ('pharaonengrab', 'Pharaonengrab', '#F2C46A'),
    ('piratenbucht', 'Piratenbucht', '#5EC8FF'),
    ('zwergenmine', 'Zwergenmine', '#E0A050'),
    ('riesengarten', 'Riesengarten', '#9BE36B'),
    ('uhrwerk', 'Uhrwerk-Fabrik', '#E8945A'),
    ('einhornwiese', 'Einhornwiese', '#FF9AD5'),
    ('fallenkeller', 'Fallenkeller', '#B0B0A0'),
]


def tex(assets, rel):
    img = Image.open(os.path.join(assets, 'textures', rel)).convert('RGBA')
    if img.height > img.width:
        img = img.crop((0, 0, img.width, img.width))
    return img


def emblem_icon(assets, aid):
    t = lambda r: tex(assets, r)  # noqa: E731
    if aid == 'saeulenhalle':
        return IC.cube16(t('block/quartz_pillar_top.png'), t('block/quartz_pillar_side.png'), t('block/quartz_pillar_side.png'))
    if aid == 'schwebende_inseln':
        return IC.cube16(_tint(t('block/grass_block_top.png'), (0x79, 0xC0, 0x5A)), t('block/grass_block_side.png'), t('block/grass_block_side.png'))
    if aid == 'lavagrube':
        return IC.cube16(t('block/magma.png'), t('block/magma.png'), t('block/magma.png'))
    if aid == 'labyrinth':
        return IC.cube16(t('block/azalea_leaves.png'), t('block/azalea_leaves.png'), t('block/azalea_leaves.png'))
    if aid == 'eisfeld':
        return IC.cube16(t('block/packed_ice.png'), t('block/packed_ice.png'), t('block/packed_ice.png'))
    if aid == 'unterwasser_dom':
        return IC.cube16(t('block/sea_lantern.png'), t('block/sea_lantern.png'), t('block/sea_lantern.png'))
    if aid == 'pilzwald':
        return t('block/red_mushroom.png')
    if aid == 'amethyst_hoehle':
        return t('block/amethyst_cluster.png')
    if aid == 'kirschgarten':
        return IC.cube16(t('block/cherry_leaves.png'), t('block/cherry_log.png'), t('block/cherry_log.png'))
    if aid == 'tiefe_stadt':
        return IC.cube16(t('block/sculk_catalyst_top.png'), t('block/sculk_catalyst_side.png'), t('block/sculk_catalyst_side.png'))
    if aid == 'endinsel':
        return IC.cube16(t('block/end_stone.png'), t('block/purpur_block.png'), t('block/purpur_pillar_top.png'))
    if aid == 'friedhof':
        return IC.cube16(t('block/pumpkin_top.png'), t('block/jack_o_lantern.png'), t('block/pumpkin_side.png'))
    if aid == 'elderwald':
        return IC.cube16(t('block/moss_block.png'), t('block/dark_oak_log.png'), t('block/dark_oak_log.png'))
    if aid == 'pharaonengrab':
        return IC.cube16(t('block/sandstone_top.png'), t('block/chiseled_sandstone.png'), t('block/chiseled_sandstone.png'))
    if aid == 'piratenbucht':
        return t('item/oak_boat.png')
    if aid == 'zwergenmine':
        return t('item/iron_pickaxe.png')
    if aid == 'riesengarten':
        return t('block/dandelion.png')
    if aid == 'uhrwerk':
        return t('item/clock_00.png')
    if aid == 'einhornwiese':
        return t('block/pink_petals.png')
    if aid == 'fallenkeller':
        return t('block/iron_bars.png')
    return IC.cube16(t('block/nether_bricks.png'), t('block/nether_bricks.png'), t('block/nether_bricks.png'))


def _tint(img, rgb):
    a = np.asarray(img.convert('RGBA')).astype(np.float64)
    a[..., :3] *= np.array(rgb) / 255.0
    return Image.fromarray(a.clip(0, 255).astype(np.uint8), 'RGBA')


def emblem(assets, aid, col):
    """64x64: leuchtende Raute (Rahmen in Arenafarbe) mit Vanilla-Symbol in der Mitte."""
    N = 64
    c = px.canvas(N, N)
    cc = hexc(col)
    ys, xs = np.mgrid[0:N, 0:N]
    d = np.abs(xs + 0.5 - N / 2) + np.abs(ys + 0.5 - N / 2)
    glow = px.quant(np.clip(1 - np.abs(d - 27) / 6, 0, 1) ** 2 * 0.55, 5)
    c[..., 0], c[..., 1], c[..., 2] = cc[0], cc[1], cc[2]
    c[..., 3] = glow
    inner = d < 24
    c[inner] = (0.06, 0.05, 0.09, 0.92)
    edge_o = (d >= 24) & (d < 27)
    hi = px.mix(cc, hexc('#FFFFFF'), 0.45)
    c[edge_o] = (cc[0], cc[1], cc[2], 1)
    edge_i = (d >= 24) & (d < 25)
    c[edge_i] = (hi[0], hi[1], hi[2], 1)
    ic = emblem_icon(assets, aid).resize((32, 32), Image.NEAREST)
    px.over(c, px.from_image(ic), 16, 16)
    # Funken an den Spitzen
    for (x, y) in ((31, 2), (2, 31), (60, 31), (31, 60)):
        px.fill(c, x, y, 2, 2, hi)
    return c


def rays(frame, N=256, spokes=20):
    """Weiße Strahlen (werden im Spiel per Textfarbe eingefärbt), 4 Drehstufen."""
    ys, xs = np.mgrid[0:N, 0:N]
    X, Y = xs + 0.5 - N / 2, ys + 0.5 - N / 2
    r = np.sqrt(X ** 2 + Y ** 2)
    per = 360 / spokes
    ang = (np.degrees(np.arctan2(X, -Y)) - frame * per / 4) % per
    spoke = (ang < per / 3).astype(float)
    fade = np.clip((N / 2 - 1 - r) / (N / 2 - 30), 0, 1)
    fade = (fade * fade * (3 - 2 * fade)) ** 1.3
    a = np.maximum(px.quant(spoke * fade * 0.5, 16), px.quant(np.clip(1 - r / (N * 0.42), 0, 1) ** 1.8 * 0.35, 8))
    c = np.ones((N, N, 4))
    c[..., 3] = a
    return c


def outline_text(font, text, scale, top_col, bot_col, outline=hexc('#140C08'), bold=False, glow=None, pad=None):
    """Großer Schriftzug in MC-Schrift: Verlauf oben->unten, dunkle Kontur, optional weiches Leuchten."""
    pad = pad if pad is not None else 3 * scale
    w = font.text_width(text, scale=scale, bold=bold) + 2 * pad
    h = 9 * scale + 2 * pad
    m = px.canvas(w, h)
    font.draw(m, pad, pad + scale, text, (1, 1, 1, 1), scale=scale, bold=bold)
    mask = m[..., 3] > 0.5
    # Kontur (Dilatation um 'scale//2+1')
    k = max(1, scale // 2)
    dil = np.zeros_like(mask)
    for dy in range(-k, k + 1):
        for dx in range(-k, k + 1):
            dil |= np.roll(np.roll(mask, dy, 0), dx, 1)
    c = px.canvas(w, h)
    if glow is not None:
        g = px.blur_mask(dil.astype(float), max(2, scale * 2))
        g = px.quant(np.clip(g * 1.6, 0, 1) * glow[3], 6)
        c[..., 0], c[..., 1], c[..., 2], c[..., 3] = glow[0], glow[1], glow[2], g
    # Schatten (versetzt) + Kontur
    sh = np.roll(np.roll(dil, k, 0), k, 1) & ~dil
    c[sh] = (0, 0, 0, 0.55)
    c[dil] = outline
    ys = np.arange(h)[:, None].repeat(w, 1)
    t = np.clip((ys - pad - scale) / max(1, 8 * scale), 0, 1)
    for i in range(3):
        c[..., i] = np.where(mask, top_col[i] * (1 - t) + bot_col[i] * t, c[..., i])
    c[mask, 3] = 1
    # Glanzlinie in der oberen Hälfte
    hl = mask & (np.abs(ys - (pad + scale * 3)) < max(1, scale // 2))
    c[hl, :3] = np.minimum(1, c[hl, :3] * 0.6 + 0.4)
    return c


def count_digit(font, n, col):
    """Countdown-Ziffer mit Lichtring, 128x128 (2 px je Einheit -> 64 Einheiten groß)."""
    N = 128
    c = px.canvas(N, N)
    cc = hexc(col)
    ys, xs = np.mgrid[0:N, 0:N]
    r = np.sqrt((xs + 0.5 - N / 2) ** 2 + (ys + 0.5 - N / 2) ** 2)
    ringglow = px.quant(np.clip(1 - np.abs(r - 50) / 12, 0, 1) ** 2 * 0.5, 6)
    ring = (np.abs(r - 50) < 2.2)
    c[..., 0], c[..., 1], c[..., 2], c[..., 3] = cc[0], cc[1], cc[2], ringglow
    hi = px.mix(cc, hexc('#FFFFFF'), 0.5)
    c[ring] = (hi[0], hi[1], hi[2], 1)
    dg = outline_text(font, str(n), 9, px.mix(cc, hexc('#FFFFFF'), 0.55), cc, pad=4)
    px.over(c, dg, (N - dg.shape[1]) // 2 + 2, (N - dg.shape[0]) // 2 - 4)
    return c


def fight_pill(font, col='#FF4D3A'):
    """„KAMPF!“ im Stil der Countdown-Ziffern: Lichtring als Kapsel, Schriftzug mit Kontur und Verlauf."""
    H, W = 128, 288
    c = px.canvas(W, H)
    cc = hexc(col)
    ys, xs = np.mgrid[0:H, 0:W]
    L = (W - 128) / 2
    dx = np.maximum(np.abs(xs + 0.5 - W / 2) - L, 0)
    r = np.sqrt(dx ** 2 + (ys + 0.5 - H / 2) ** 2)
    ringglow = px.quant(np.clip(1 - np.abs(r - 50) / 12, 0, 1) ** 2 * 0.5, 6)
    ring = np.abs(r - 50) < 2.2
    c[..., 0], c[..., 1], c[..., 2], c[..., 3] = cc[0], cc[1], cc[2], ringglow
    hi = px.mix(cc, hexc('#FFFFFF'), 0.5)
    c[ring] = (hi[0], hi[1], hi[2], 1)
    t = outline_text(font, 'KAMPF!', 6, px.mix(cc, hexc('#FFFFFF'), 0.55), cc, pad=4, bold=True)
    px.over(c, t, (W - t.shape[1]) // 2 + 2, (H - t.shape[0]) // 2 - 2)
    return c


def heart_imgs(assets):
    hp = lambda n: tex(assets, 'gui/sprites/hud/heart/%s.png' % n)  # noqa: E731
    cont = hp('container')
    full = hp('full')
    half = hp('half')
    out = {}
    for name, layers in (('heart_full', [cont, full]), ('heart_half', [cont, half]), ('heart_empty', [cont])):
        im = Image.new('RGBA', (9, 9))
        for l in layers:
            im.alpha_composite(l)
        out[name] = px.from_image(im)
    # Zerbrechen: 3 Stufen (Riss, Hälften auseinander, verblasst)
    base = np.array(out['heart_full'])
    k1 = base.copy()
    for y in range(9):
        x = 4 + (1 if y % 3 == 1 else 0)
        k1[y, x] = (0.2, 0.0, 0.0, 1) if base[y, x, 3] > 0 else k1[y, x]
    k2 = np.zeros_like(base)
    k2[1:, :4] = base[:-1, :4]
    k2[1:, 5:] = base[:-1, 5:] * 1
    k2[:, :, 3] *= 0.9
    k2s = np.zeros((9, 11, 4))
    k2s[:, 0:4] = k2[:, 0:4]
    k2s[:, 7:11] = k2[:, 5:9]
    k3 = k2s.copy()
    k3[..., 3] *= 0.4
    out['heart_break_1'] = k1
    out['heart_break_2'] = k2s
    out['heart_break_3'] = k3
    return out


def fs_rect(col):
    c = px.canvas(32, 18)
    px.rect(c, 0, 0, 32, 18, col)
    return c


def band(w=256, h=64):
    ys = np.linspace(-1, 1, h)[:, None]
    xs = np.linspace(-1, 1, w)[None, :]
    a = np.clip(1 - np.abs(ys) ** 2.4, 0, 1) * np.clip(1 - np.abs(xs) ** 3, 0, 1)
    a = px.quant(a * 0.6, 6)
    c = px.canvas(w, h)
    c[..., 0], c[..., 1], c[..., 2] = 10 / 255, 8 / 255, 14 / 255
    c[..., 3] = a
    return c


def soft_glow(w=192, h=48):
    ys = np.linspace(-1, 1, h)[:, None]
    xs = np.linspace(-1, 1, w)[None, :]
    a = np.clip(1 - (xs ** 2 + ys ** 2), 0, 1) ** 1.6
    c = np.ones((h, w, 4))
    c[..., 3] = px.quant(a * 0.55, 8)
    return c


def coin16():
    """Goldmünze 16x16 (gleich wie im Goldhaufen-Prototyp)."""
    return None


def padded(cv, ctx, top, ppu):
    """Unten transparent auffüllen, bis die Glyph-Höhe (Einheiten) mindestens den ascent erreicht."""
    from fontreg import ascent_for
    h = cv.shape[0]
    asc = ascent_for(ctx, top)
    units = max(-(-h // ppu), asc)
    out = px.canvas(cv.shape[1], units * ppu)
    px.over(out, cv, 0, 0)
    return out, units


def put(reg, name, cv, ctx, top, ppu, wide=False):
    c, units = padded(cv, ctx, top, ppu)
    if wide or c.shape[1] > 256:
        return reg.bitmap_wide(name, c, ctx, top, height=units)
    return reg.bitmap(name, c, ctx, top, height=units)


def build_flow(reg, font, assets, pack):
    L = reg.layout
    # ---------------- gemeinsam
    reg.bitmap('fs_black', fs_rect((0, 0, 0, 1)), 'title', -48, height=96)
    reg.bitmap('fs_white', fs_rect((1, 1, 1, 1)), 'title', -48, height=96)
    for n in (35, 40, 50):   # Lichtblitze der Special-Arenen (blenden aus)
        reg.bitmap('fs_white%d' % n, fs_rect((1, 1, 1, n / 100)), 'title', -48, height=96)
    reg.bitmap('title_band', band(), 'title', -21, height=30)
    reg.bitmap('title_glow', soft_glow(), 'title', -15, height=18)
    # ---------------- Runden-Start
    for k, s in enumerate('abcd'):
        reg.bitmap('start_rays_%s' % s, rays(k), 'title', -50, height=52)
    for aid, name, col in ARENAS:
        put(reg, 'start_emblem_%s' % aid, emblem(assets, aid, col), 'title', -16, 8)
    cols = {3: '#FFD15C', 2: '#FF9A3A', 1: '#FF4D3A'}
    for n in (3, 2, 1):
        reg.bitmap('count_%d' % n, count_digit(font, n, cols[n]), 'title', -19, height=16)
    reg.bitmap_wide('fight', fight_pill(font), 'title', -19, height=16)
    vs = outline_text(font, 'VS', 3, hexc('#FFF1B8'), hexc('#FFB13B'), bold=True, pad=4)
    reg.bitmap('vs', vs, 'subtitle', 2, height=vs.shape[0] // 2 if vs.shape[0] % 2 == 0 else vs.shape[0])
    # ---------------- Rundenende
    for key, text, top, bot, gl in (('end_win', 'GEWONNEN', '#FFF6C8', '#FFB13B', (1, 0.8, 0.3, 0.6)),
                                    ('end_lose', 'VERLOREN', '#E8E2F4', '#8A82A0', (0.35, 0.3, 0.5, 0.5)),
                                    ('match_win', 'SIEG!', '#FFF6C8', '#FFB13B', (1, 0.8, 0.3, 0.7)),
                                    ('match_lose', 'NIEDERLAGE', '#E8E2F4', '#8A82A0', (0.35, 0.3, 0.5, 0.5)),
                                    ('match_over', 'MATCH VORBEI', '#FFFFFF', '#C9C2DA', (1, 1, 1, 0.35))):
        im = outline_text(font, text, 4, hexc(top), hexc(bot), glow=gl, bold=True)
        h2 = im.shape[0] + (im.shape[0] % 2)
        w2 = im.shape[1] + (im.shape[1] % 2)
        cv = px.canvas(w2, h2)
        px.over(cv, im, 0, 0)
        reg.bitmap_wide(key, cv, 'title', -6 - h2 // 4, height=h2 // 2)
    for name, img in heart_imgs(assets).items():
        reg.bitmap(name, img, 'subtitle', 4, height=9)
        # kleine Herzen für die Actionbar (Rundenende)
        reg.bitmap(name + '_s', img, 'chat', -1, height=9, file=name + '_s')
    # ---------------- Chat-Symbole (8 px, Vanilla-Texturen)
    chat_icons = {
        'chat_coin': 'item/gold_nugget.png', 'chat_trophy': 'item/totem_of_undying.png', 'chat_sword': 'item/netherite_sword.png',
        'chat_heart': 'item/golden_apple.png', 'chat_crown': 'item/golden_helmet.png', 'chat_star': 'item/nether_star.png',
        'chat_skull': 'item/wither_skeleton_spawn_egg.png', 'chat_emerald': 'item/emerald.png', 'chat_shield': 'item/shield.png',
    }
    for ev in eventart.EVENTS:
        chat_icons['chat_ev_' + ev[0]] = ev[5]
    for name, rel in chat_icons.items():
        try:
            im = tex(assets, rel)
        except FileNotFoundError:
            im = tex(assets, 'item/gold_nugget.png')
        reg.bitmap(name, px.from_image(im), 'chat', 0, height=8)
    # Trophäe über dem Siegernamen (Title)
    tr = px.from_image(tex(assets, 'item/totem_of_undying.png').resize((32, 32), Image.NEAREST))
    put(reg, 'match_trophy', tr, 'title', -22, 4)
    # ---------------- Events: kleine Meldung unter der Feuerring-Leiste (Name einer unsichtbaren Bossbar)
    for ev in eventart.EVENTS:
        for big, n in ((True, 'ev_big_'), (False, 'ev_small_')):
            img, end = eventart.panel(font, assets, ev, big)
            reg.bitmap(n + ev[0], np.asarray(img, dtype=np.float64) / 255, 'bossbar', 0, x=end)
    for big, n in ((True, 'ev_fill_big_'), (False, 'ev_fill_small_')):
        for k in range(8):   # Füllung der Zeitleiste aus Zweierpotenzen
            bar = px.canvas(1 << k, 2)
            bar[:] = 1
            reg.bitmap(n + str(1 << k), bar, 'bossbar', eventart.PANEL_H[big] - 3)
    build_compact(reg, font, assets)
    build_sidebar(reg)
    L.update({'ev_ids': [e[0] for e in eventart.EVENTS], 'start_arenas': [a[0] for a in ARENAS]})


def models(pack, assets, font):
    """Item-Modelle (Goldhaufen, Münze, Lichtsäule, Eiszapfen) + Blutmond-Textur."""
    ma = os.path.join(pack, 'assets', 'mutationsarena')
    items = os.path.join(ma, 'items')
    mdl = os.path.join(ma, 'models', 'item')
    tx = os.path.join(ma, 'textures', 'item')
    for d in (items, mdl, tx):
        os.makedirs(d, exist_ok=True)

    def save_model(name, model, item_model=None):
        with open(os.path.join(mdl, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump(model, f, indent=1)
            f.write('\n')
        with open(os.path.join(items, name + '.json'), 'w', encoding='utf-8') as f:
            json.dump(item_model or {'model': {'type': 'minecraft:model', 'model': 'mutationsarena:item/' + name}}, f, indent=1)
            f.write('\n')

    gold = np.array(tex(assets, 'block/gold_block.png').convert('RGB')).astype(float)
    # Münze 16x16 mit Rand, Prägung und Glanz (wie Goldhaufen-Prototyp)
    coin = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
            if r <= 7.6:
                col = gold[y, x] * 1.05
                if r > 6.4:
                    col = col * 0.62
                elif 4.6 < r < 5.6:
                    col = col * 0.78
                elif r < 2.2:
                    col = np.minimum(col * 1.25, 255)
                if (x - y) in (-6, -5):
                    col = np.minimum(col * 1.3 + 20, 255)
                coin[y, x, :3] = col.clip(0, 255)
                coin[y, x, 3] = 255
    Image.fromarray(coin, 'RGBA').save(os.path.join(tx, 'goldmuenze.png'))
    # 26.3: Block- und Item-Atlas sind getrennt – das Goldhaufen-Modell nutzt Goldblock (Block-Atlas),
    # also liegt die Münze für das Modell zusätzlich im Block-Ordner.
    bt = os.path.join(ma, 'textures', 'block')
    os.makedirs(bt, exist_ok=True)
    Image.fromarray(coin, 'RGBA').save(os.path.join(bt, 'goldmuenze.png'))
    save_model('goldmuenze', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mutationsarena:item/goldmuenze'}})

    # Goldhaufen: 3 Lagen Barren + Münzen (Drehungen nur in 22,5°-Schritten erlaubt)
    def cube(fr, to, tex_ref, rot=None):
        faces = {f: {'texture': '#' + tex_ref, 'uv': [0, 0, 16, 16] if tex_ref == 'coin' or f in ('up', 'down') else None}
                 for f in ('north', 'south', 'east', 'west', 'up', 'down')}
        for f in faces.values():
            if f['uv'] is None:
                del f['uv']
        e = {'from': fr, 'to': to, 'faces': faces}
        if rot:
            e['rotation'] = rot
        return e

    els = []
    s = 0.62  # Modell auf ~1,2 Blöcke Breite
    def B(cx, y0, cz, sx, sy, sz):  # noqa: E306
        return ([8 + (cx - sx / 2) * s, y0 * s, 8 + (cz - sz / 2) * s], [8 + (cx + sx / 2) * s, (y0 + sy) * s, 8 + (cz + sz / 2) * s])
    for x, z in [(-3.4, -2.2), (0, -2.2), (3.4, -2.2), (-3.4, 2.2), (0, 2.2), (3.4, 2.2)]:
        els.append(cube(*B(x, 0, z, 3.0, 2.2, 6.0), 'gold'))
    for x in (-3.3, 3.3):
        for z in (-1.7, 1.7):
            els.append(cube(*B(x * 0.55, 2.2, z, 6.0, 2.2, 3.0), 'gold'))
    for x in (-1.6, 1.6):
        els.append(cube(*B(x, 4.4, 0, 3.0, 2.2, 6.0), 'gold'))
    angs = [-45, -22.5, 0, 22.5, 45]
    for k in range(9):
        a = k / 9 * math.tau + 0.4
        r = 7.2 + (k % 3) * 0.5
        fr, to = B(math.cos(a) * r, 0, math.sin(a) * r, 2.8, 0.7, 2.8)
        org = [(fr[0] + to[0]) / 2, fr[1], (fr[2] + to[2]) / 2]
        els.append(cube(fr, to, 'coin', {'angle': angs[k % 5], 'axis': 'y', 'origin': org}))
    # Koordinaten in den gültigen Bereich (-16..32) – Modell liegt mittig
    save_model('goldhaufen', {
        'textures': {'gold': 'minecraft:block/gold_block', 'coin': 'mutationsarena:block/goldmuenze', 'particle': 'minecraft:block/gold_block'},
        'elements': els,
        'display': {'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
                    'ground': {'scale': [0.5, 0.5, 0.5]}, 'gui': {'rotation': [30, 225, 0], 'scale': [0.625, 0.625, 0.625]}}})

    # Lichtsäule: zwei gekreuzte, hohe Flächen mit Verlaufstextur (voll hell über Display-Helligkeit)
    beam = np.zeros((64, 16, 4), np.uint8)
    for y in range(64):
        t = y / 63  # 0 oben, 1 unten
        a = int(255 * (0.15 + 0.85 * t ** 1.5))
        for x in range(16):
            core = 1 - abs(x - 7.5) / 8
            beam[y, x] = (255, int(220 + 30 * core), int(110 + 120 * core), int(a * core ** 0.8))
    Image.fromarray(beam, 'RGBA').save(os.path.join(tx, 'lichtsaeule.png'))
    planes = []
    for rot in (45, -45):
        planes.append({'from': [7, 0, 8], 'to': [9, 16, 8], 'shade': False,
                       'rotation': {'angle': rot, 'axis': 'y', 'origin': [8, 8, 8]},
                       'faces': {'north': {'texture': '#beam', 'uv': [0, 0, 16, 16]}, 'south': {'texture': '#beam', 'uv': [0, 0, 16, 16]}}})
    save_model('lichtsaeule', {'textures': {'beam': 'mutationsarena:item/lichtsaeule', 'particle': 'mutationsarena:item/lichtsaeule'},
                               'elements': planes})

    # Eiszapfen: Tropfstein-Teile in Eisfarben, drei Stufen gekreuzter Flächen
    def icy(rel):
        a = np.array(tex(assets, rel)).astype(np.float64)
        lum = a[..., :3].mean(axis=2, keepdims=True) / 255
        o = a.copy()
        o[..., :3] = (np.array([150, 205, 255]) * (0.55 + lum) + 40).clip(0, 255)
        return Image.fromarray(o.astype(np.uint8), 'RGBA')
    for part in ('middle', 'frustum', 'tip'):
        icy('block/pointed_dripstone_down_%s.png' % part).save(os.path.join(tx, 'eiszapfen_%s.png' % part))
    els = []
    for i, part in enumerate(('middle', 'frustum', 'tip')):
        y1 = 16 - i * 16 / 3 * 1.0
        y0 = y1 - 16 / 3
        for rot in (45, -45):
            els.append({'from': [0.8, y0, 8], 'to': [15.2, y1, 8], 'shade': False,
                        'rotation': {'angle': rot, 'axis': 'y', 'origin': [8, 8, 8]},
                        'faces': {'north': {'texture': '#' + part, 'uv': [0, 0, 16, 16]}, 'south': {'texture': '#' + part, 'uv': [0, 0, 16, 16]}}})
    save_model('eiszapfen', {'textures': {p: 'mutationsarena:item/eiszapfen_' + p for p in ('middle', 'frustum', 'tip')} | {'particle': 'mutationsarena:item/eiszapfen_tip'},
                             'elements': els})

    # Blutmond: ersetzt den (sonst unsichtbaren) Neumond – das Plugin stellt für das Event Mondphase 4 ein
    moon = np.array(tex(assets, 'environment/celestial/moon/full_moon.png')).astype(np.float64)
    lum = moon[..., :3].mean(axis=2, keepdims=True) / 255
    red = np.concatenate([np.clip(lum * np.array([255, 70, 60]) + np.array([60, 0, 0]), 0, 255), moon[..., 3:4]], axis=2)
    mdir = os.path.join(pack, 'assets', 'minecraft', 'textures', 'environment', 'celestial', 'moon')
    os.makedirs(mdir, exist_ok=True)
    Image.fromarray(red.astype(np.uint8), 'RGBA').save(os.path.join(mdir, 'new_moon.png'))


def dark_skin(pack, assets):
    """Hotbar und Spielerinventar im dunklen Shop-Stil (Vanilla-Texturen umgefärbt, Formen bleiben gleich)."""
    def recolor(rel, table, ramp):
        src = Image.open(os.path.join(assets, 'textures', rel)).convert('RGBA')
        a = np.array(src)
        out = a.copy()
        h, w = a.shape[:2]
        for y in range(h):
            for x in range(w):
                r, g, b, al = (int(v) for v in a[y, x])
                if al == 0:
                    continue
                key = (r, g, b)
                if key in table:
                    nr, ng, nb, na = table[key]
                    out[y, x] = (nr, ng, nb, al if na is None else na)
                else:
                    lum = (r * 0.3 + g * 0.59 + b * 0.11) / 255
                    lo, hi = ramp
                    out[y, x] = (int(lo[0] + (hi[0] - lo[0]) * lum), int(lo[1] + (hi[1] - lo[1]) * lum),
                                 int(lo[2] + (hi[2] - lo[2]) * lum), al)
        dst = os.path.join(pack, 'assets', 'minecraft', 'textures', rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        Image.fromarray(out, 'RGBA').save(dst, optimize=True)

    ramp = ((7, 6, 11), (80, 72, 100))
    inv = {(139, 139, 139): (21, 18, 28, None), (198, 198, 198): (34, 30, 43, None), (0, 0, 0): (7, 6, 11, None),
           (255, 255, 255): (63, 57, 80, None), (55, 55, 55): (11, 10, 16, None), (85, 85, 85): (21, 18, 28, None)}
    recolor('gui/container/inventory.png', inv, ramp)
    hot = {(147, 147, 147): (63, 57, 80, None), (126, 126, 126): (44, 39, 56, None), (93, 93, 93): (34, 30, 43, None),
           (0, 0, 0): (7, 6, 11, None), (39, 37, 5): (21, 18, 28, 205), (37, 36, 4): (21, 18, 28, 205),
           (39, 36, 6): (21, 18, 28, 205), (38, 36, 4): (21, 18, 28, 205), (38, 36, 5): (21, 18, 28, 205),
           (39, 36, 5): (21, 18, 28, 205), (4, 4, 4): (11, 10, 16, 205)}
    for n in ('hotbar', 'hotbar_offhand_left', 'hotbar_offhand_right'):
        recolor('gui/sprites/hud/%s.png' % n, hot, ramp)
    sel = {(213, 232, 208): (255, 209, 92, None), (161, 178, 157): (200, 150, 31, None), (95, 109, 92): (122, 90, 16, None),
           (247, 249, 247): (255, 243, 196, None), (154, 171, 150): (184, 138, 28, None), (0, 0, 0): (7, 6, 11, None)}
    recolor('gui/sprites/hud/hotbar_selection.png', sel, ((60, 40, 5), (255, 230, 150)))


# ---------------------------------------------------------------- kompaktes Mittel-Panel (Rundenbeginn/-ende)
CP_W, CP_H = 240, 36
CP_TOP = -14   # Title-Einheiten über der Bildschirmmitte
TEAM_COLS = {'red': ('TEAM ROT', '#FF6B6B'), 'blue': ('TEAM BLAU', '#6FA0FF'), 'green': ('TEAM GRÜN', '#7BEA88'),
             'yellow': ('TEAM GELB', '#FFD15C'), 'gray': ('GEGNER', '#C9C2DA')}


def _cp():
    # unsichtbarer Pixel ganz rechts: Minecraft misst den Vorschub bis zur letzten nicht-leeren Spalte,
    # so bleiben alle Panel-Ebenen gleich breit und liegen beim Zentrieren exakt übereinander
    c = px.canvas(CP_W, CP_H)
    c[0, CP_W - 1] = (0, 0, 0, 2 / 255)
    return c


def _text_at(font, cv, text, x, y, col, scale=1, align='left', shadow=True, bold=False):
    w = font.text_width(text, scale=scale, bold=bold)
    if align == 'right':
        x = x - w
    elif align == 'center':
        x = x - w // 2
    font.draw(cv, x, y, text, col, scale=scale, shadow=(0, 0, 0, 0.85) if shadow else None, bold=bold)


def cp_panel():
    c = _cp()
    px.rect(c, 0, 0, CP_W, CP_H, hexc('#07060B', 0.9))
    px.rect(c, 1, 1, CP_W - 2, CP_H - 2, hexc('#15121C', 0.92))
    px.rect(c, 1, 1, CP_W - 2, 1, hexc('#3F3950'))
    px.rect(c, 1, CP_H - 2, CP_W - 2, 1, hexc('#0B0A10'))
    # Trenner links/rechts der Mitte
    for x in (84, CP_W - 85):
        px.rect(c, x, 6, 1, CP_H - 12, hexc('#2C2738'))
    px.chamfer(c, 0, 0, CP_W, CP_H, 2)
    return c


def build_compact(reg, font, assets):
    put(reg, 'cp_panel', cp_panel(), 'title', CP_TOP, 4)
    for key, (label, col) in TEAM_COLS.items():
        for side in ('l', 'r'):
            c = _cp()
            if side == 'l':
                _text_at(font, c, label, 8, 4, hexc(col), bold=True)
            else:
                _text_at(font, c, label, CP_W - 8, 4, hexc(col), align='right', bold=True)
            put(reg, 'cp_team_%s_%s' % (key, side), c, 'title', CP_TOP, 4)
    for n in range(0, 41):
        for side in ('l', 'r'):
            c = _cp()
            if side == 'l':
                _text_at(font, c, str(n), 30, 17, hexc('#FFFFFF'), scale=2)
            else:
                _text_at(font, c, str(n), CP_W - 30, 17, hexc('#FFFFFF'), scale=2, align='right')
            put(reg, 'cp_num_%d_%s' % (n, side), c, 'title', CP_TOP, 4)
    for n in range(1, 16):
        for side in ('l', 'r'):
            c = _cp()
            if side == 'l':
                _text_at(font, c, '-%d' % n, 62, 21, hexc('#FF4D5E'))
            else:
                _text_at(font, c, '-%d' % n, CP_W - 62, 21, hexc('#FF4D5E'), align='right')
            put(reg, 'cp_minus_%d_%s' % (n, side), c, 'title', CP_TOP, 4)
    hearts = heart_imgs(assets)
    for name in ('heart_full', 'heart_empty', 'heart_break_1', 'heart_break_2'):
        img = hearts[name]
        big = np.kron(img, np.ones((2, 2, 1)))
        for side in ('l', 'r'):
            c = _cp()
            x = 8 if side == 'l' else CP_W - 8 - big.shape[1]
            px.over(c, big, x, 16)
            put(reg, 'cp_%s_%s' % (name, side), c, 'title', CP_TOP, 4)
    for key, word, top, bot in (('vs', 'VS', '#FFF1B8', '#FFB13B'), ('sieg', 'SIEG', '#FFF6C8', '#FFB13B'),
                                ('niederlage', 'NIEDERLAGE', '#E8E2F4', '#8A82A0'), ('remis', 'REMIS', '#E8E2F4', '#8A82A0')):
        c = _cp()
        scale = 2 if len(word) <= 5 else 1
        t = outline_text(font, word, scale, hexc(top), hexc(bot), pad=2, bold=True)
        px.over(c, t, (CP_W - t.shape[1]) // 2, (CP_H - t.shape[0]) // 2)
        put(reg, 'cp_%s' % key, c, 'title', CP_TOP, 4)


# ---------------------------------------------------------------- Seitenleiste (Scoreboard) im dunklen Stil
SB_W = 104


def build_sidebar(reg):
    """Dunkles Panel hinter der Seitenleiste: liegt in der Titelzeile und reicht über n Zeilen nach unten."""
    for n in range(3, 16):
        w, h = SB_W + 4, (n + 1) * 9 + 4
        c = px.canvas(w, h)
        px.rect(c, 0, 0, w, h, hexc('#07060B', 0.95))
        px.rect(c, 1, 1, w - 2, h - 2, hexc('#15121C', 0.96))
        px.rect(c, 1, 1, w - 2, 1, hexc('#3F3950'))
        # Kopfzeile etwas heller, goldene Linie darunter
        px.rect(c, 1, 2, w - 2, 7, hexc('#221E2B', 0.98))
        px.rect(c, 3, 9, w - 6, 1, hexc('#FFB13B', 0.85))
        px.rect(c, 1, h - 2, w - 2, 1, hexc('#0B0A10'))
        px.chamfer(c, 0, 0, w, h, 2)
        reg.bitmap('sb_panel_%d' % n, c, 'chat', -2, height=h)
    reg.layout['sb_width'] = SB_W
