"""Baut alle Bild-Daten für den Event-Prototyp v2 (echte MC-Texturen, MC-Schrift, Bodenprojektion).

Aufruf: evgen.py <assets/minecraft> <pack-src-dir> <evbg-dir> <out.json>
"""
import base64
import io
import json
import math
import sys

import numpy as np
from PIL import Image

A, PS, BGD, OUT = sys.argv[1:5]
sys.path.insert(0, PS)
import eventart  # noqa: E402
import mcfont  # noqa: E402

font = mcfont.McFont(A)
T = A + '/textures/'


def uri(img, fmt='PNG', q=88):
    b = io.BytesIO()
    if fmt == 'JPEG':
        img.convert('RGB').save(b, 'JPEG', quality=q)
        return 'data:image/jpeg;base64,' + base64.b64encode(b.getvalue()).decode()
    img.save(b, 'PNG', optimize=True)
    return 'data:image/png;base64,' + base64.b64encode(b.getvalue()).decode()


def tex(rel):
    return Image.open(T + rel).convert('RGBA')


def tint(img, rgb):
    a = np.array(img.convert('RGBA')).astype(np.float64)
    a[..., :3] = a[..., :3] * (np.array(rgb) / 255.0)
    return Image.fromarray(a.clip(0, 255).astype(np.uint8), 'RGBA')


def la(rel, rgb=(255, 255, 255)):
    """Graustufen-Partikel (LA) einfärben wie im Spiel."""
    im = Image.open(T + rel).convert('LA')
    g = np.array(im).astype(np.float64)
    out = np.zeros(g.shape[:2] + (4,), np.uint8)
    for i in range(3):
        out[..., i] = (g[..., 0] * rgb[i] / 255).clip(0, 255)
    out[..., 3] = g[..., 1]
    return Image.fromarray(out, 'RGBA')


def strip(frames):
    w, h = frames[0].size
    s = Image.new('RGBA', (w * len(frames), h))
    for i, f in enumerate(frames):
        s.alpha_composite(f, (i * w, 0))
    return s


TEX = {}


def put(key, img, n=1):
    TEX[key] = {'uri': uri(img), 'n': n, 'w': img.width // n, 'h': img.height}


P = 'particle/'
put('spark', la(P + 'glow.png', (215, 240, 255)))
put('endrod', strip([la(P + f'glitter_{i}.png') for i in range(7, -1, -1)]), 8)
put('endrodgold', strip([la(P + f'glitter_{i}.png', (255, 214, 90)) for i in range(7, -1, -1)]), 8)
put('flame', tex(P + 'flame.png'))
put('lava', tex(P + 'lava.png'))
put('smoke', strip([tex(P + f'big_smoke_{i}.png') for i in range(12)]), 12)
put('explosion', strip([la(P + f'explosion_{i}.png', (196, 194, 190)) for i in range(16)]), 16)
put('cloud', strip([la(P + f'generic_{i}.png') for i in range(7, -1, -1)]), 8)
put('gust', strip([la(P + f'gust_{i}.png') for i in range(12)]), 12)
put('snowflake', strip([la(P + f'generic_{i}.png', (240, 248, 255)) for i in range(7, -1, -1)]), 8)
put('dustred', strip([la(P + f'generic_{i}.png', (255, 60, 60)) for i in range(7, -1, -1)]), 8)
put('dustorange', strip([la(P + f'generic_{i}.png', (255, 140, 40)) for i in range(7, -1, -1)]), 8)
put('dustpurple', strip([la(P + f'generic_{i}.png', (200, 120, 255)) for i in range(7, -1, -1)]), 8)
put('ash', la(P + 'generic_0.png', (120, 20, 28)))
put('bubble', tex(P + 'bubble.png'))
put('bubblepop', strip([tex(P + f'bubble_pop_{i}.png') for i in range(5)]), 5)
put('splash', strip([tex(P + f'splash_{i}.png') for i in range(4)]), 4)
put('firefly', tex(P + 'firefly.png'))
put('spore', tint(tex(P + 'drip_fall.png'), (205, 120, 255)))
put('glowpurple', la(P + 'glow.png', (200, 130, 255)))
put('glowgold', la(P + 'glow.png', (255, 210, 80)))
put('crit', tex(P + 'critical_hit.png'))
# Blöcke / Umgebung
lava = tex('block/lava_still.png')
put('lavablock', lava, lava.height // lava.width)
put('lavaface', lava.crop((0, 0, 16, 16)))
mag = tex('block/magma.png')
put('magma', mag, mag.height // mag.width)
put('mushroomcap', tex('block/red_mushroom_block.png'))
put('ice', tex('block/ice.png'))
put('packedice', tex('block/packed_ice.png'))
put('snowweather', tex('environment/snow.png'))
put('moon', tex('environment/celestial/moon/full_moon.png'))
pso = tex('misc/powder_snow_outline.png')
put('powdersnow', pso)
vig = np.array(Image.open(T + 'misc/vignette.png').convert('L')).astype(np.float64)
# Vanilla-Vignette (Weltrand-Warnung) rot einfärben: dunkle Bereiche -> Alpha
va = np.zeros(vig.shape + (4,), np.uint8)
va[..., 0], va[..., 1], va[..., 2] = 200, 10, 20
va[..., 3] = (vig * 0.85).clip(0, 255)
put('vignettered', Image.fromarray(va, 'RGBA'))
put('nugget', tex('item/gold_nugget.png'))
put('crown', tex('item/golden_helmet.png'))
# Eiszapfen: Tropfstein-Spitze in Eisfarben (Pack-Textur)
tip = np.array(tex('block/pointed_dripstone_down_tip.png')).astype(np.float64)
fr = np.array(tex('block/pointed_dripstone_down_frustum.png')).astype(np.float64)
mid = np.array(tex('block/pointed_dripstone_down_middle.png')).astype(np.float64)


def icy(a):
    lum = a[..., :3].mean(axis=2, keepdims=True) / 255
    col = np.array([150, 205, 255]) * (0.55 + lum) + np.array([40, 40, 40])
    o = a.copy()
    o[..., :3] = col.clip(0, 255)
    return o


ici = np.concatenate([icy(mid), icy(fr), icy(tip)], axis=0)
put('icicle', Image.fromarray(ici.astype(np.uint8), 'RGBA'))
# Bossbars
for c in ('blue', 'white', 'red', 'green', 'pink', 'purple', 'yellow'):
    put('bb_' + c + '_bg', tex(f'gui/sprites/boss_bar/{c}_background.png'))
    put('bb_' + c + '_fg', tex(f'gui/sprites/boss_bar/{c}_progress.png'))
put('bb_notch_bg', tex('gui/sprites/boss_bar/notched_10_background.png'))
put('bb_notch_fg', tex('gui/sprites/boss_bar/notched_10_progress.png'))


# Spielerfiguren (Vorderansicht, Lederrüstung in Teamfarbe) wie im Renderer
def figure(skin_name, rgb):
    skin = tex(f'entity/player/wide/{skin_name}.png')
    f = Image.new('RGBA', (16, 32))
    f.paste(skin.crop((8, 8, 16, 16)), (4, 0))
    f.alpha_composite(skin.crop((40, 8, 48, 16)), (4, 0))
    f.paste(skin.crop((20, 20, 28, 32)), (4, 8))
    f.paste(skin.crop((44, 20, 48, 32)), (0, 8))
    f.paste(skin.crop((36, 52, 40, 64)), (12, 8))
    f.paste(skin.crop((4, 20, 8, 32)), (4, 20))
    f.paste(skin.crop((20, 52, 24, 64)), (8, 20))
    a = np.array(f).astype(float)
    if rgb:
        a[8:30, 4:12, :3] = a[8:30, 4:12, :3] * 0.35 + np.array(rgb) * 0.65
    return Image.fromarray(a.clip(0, 255).astype(np.uint8), 'RGBA')


RED, BLUE = (200, 50, 60), (60, 90, 220)
put('fig_ben', figure('steve', BLUE))
put('fig_cem', figure('kai', BLUE))
put('fig_anna', figure('alex', RED))
put('fig_zuri', figure('zuri', BLUE))


# ---------------------------------------------------------------- Texte in MC-Schrift
def text_img(text, rgb, scale, bold=False, shadow=True, bg=None, pad=0, icon=None):
    w = font.text_width(text, bold=bold) + (10 if icon else 0)
    h = 9
    top = 2  # Platz für Umlaut-Punkte (accented.png ragt nach oben)
    cv = np.zeros((h + 2 * pad + top, w + 2 * pad + 1, 4))
    if bg:
        cv[..., :] = bg
    x = pad
    if icon:
        ic = np.array(load_icon(icon).resize((8, 8), Image.NEAREST)).astype(np.float64) / 255
        mask = ic[..., 3:4]
        y0 = pad + top
        cv[y0:y0 + 8, x:x + 8, :3] = cv[y0:y0 + 8, x:x + 8, :3] * (1 - mask) + ic[..., :3] * mask
        cv[y0:y0 + 8, x:x + 8, 3:4] = np.maximum(cv[y0:y0 + 8, x:x + 8, 3:4], mask)
        x += 10
    sh = eventart.fc(tuple(int(v / 4) for v in rgb)) if shadow else None
    font.draw(cv, x, pad + top, text, eventart.fc(rgb), shadow=sh, bold=bold)
    img = Image.fromarray((np.clip(cv, 0, 1) * 255).astype(np.uint8), 'RGBA')
    return img.resize((img.width * scale, img.height * scale), Image.NEAREST)


def load_icon(rel):
    return eventart.load_tex(A, rel)


EVS = {}
for ev in eventart.EVENTS:
    eid, name, kind, arena, col, icon, bb, sub = ev
    rgb = eventart.hexrgb(col)
    k = eventart.kicker(font, A, ev)
    ti = text_img(name.upper(), rgb, 12, bold=True)
    si = text_img(sub, (255, 255, 255), 6)
    EVS[eid] = {
        'tw': ti.width, 'sw': si.width,
        'kicker': uri(k.resize((k.width * 3, k.height * 3), Image.NEAREST)), 'kw': k.width * 3, 'kh': k.height * 3,
        'title': uri(text_img(name.upper(), rgb, 12, bold=True)),
        'sub': uri(text_img(sub, (255, 255, 255), 6)),
        'bossWarn': uri(text_img('⚠ ' + name + ' in Kürze', (255, 255, 255), 3)),
        'bossAct': uri(text_img(name + ' – aktiv', (255, 255, 255), 3)),
        'chat': uri(text_img(('Arena-Laune: ' if kind == 'laune' else 'Ereignis: ') + sub, (255, 255, 255), 3,
                             bg=(0, 0, 0, 0.5), pad=1, icon=icon)),
        'chatEnd': uri(text_img(name + ' ist vorbei.', (170, 170, 170), 3, bg=(0, 0, 0, 0.5), pad=1)),
        'bb': bb, 'col': col,
    }
EXTRA = {
    'bounty': uri(text_img('KOPFGELD · 250 Gold', (255, 209, 92), 3, bg=(0, 0, 0, 0.25), pad=1, icon='item/golden_helmet.png')),
    'bountyName': uri(text_img('Bot_Ben', (111, 160, 255), 3, bg=(0, 0, 0, 0.25), pad=1)),
    'plus10': uri(text_img('+10 Gold', (255, 209, 92), 3)),
    'band': uri(eventart.shade_band().resize((420 * 3, 64 * 3), Image.NEAREST)),
}

# ---------------------------------------------------------------- Arenen: Hintergründe + Bodenpunkte
ARENAS = {
    'saeulenhalle': 'saeulenhalle', 'inseln': 'schwebende_inseln', 'lava': 'lc_0.5_14.5', 'labyrinth': 'labyrinth',
    'eis': 'eisfeld', 'wasser': 'unterwasser_dom', 'pilz': 'pilzwald', 'amethyst': 'amethyst_hoehle'}
AR = {}
for key, f in ARENAS.items():
    d = json.load(open(f'{BGD}/{f}.json'))
    pts = [p for p in d['proj'] if p['vis'] and 4.5 < p['dist'] < 20 and 220 < p['sx'] < 1700 and p['sy'] < 900]
    if pts:
        ys = [p['y'] for p in pts]
        floor = max(set(ys), key=ys.count)
        fl = [p for p in pts if p['y'] == floor] or pts
    else:
        fl = []
    AR[key] = {'img': f'{BGD}/{f}.png', 'pts': fl}
json.dump({'tex': TEX, 'ev': EVS, 'extra': EXTRA,
           'arenas': {k: {'pts': v['pts'], 'img': v['img']} for k, v in AR.items()}}, open(OUT, 'w'))
print('ok', len(TEX), 'Texturen', {k: len(v['pts']) for k, v in AR.items()})
