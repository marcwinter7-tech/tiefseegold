# Baut ein Sprite-Bild aus echten Minecraft-Item-Texturen (16x16) für das Shop-Mockup.
# Nutzung: python3 -I sprite.py <raw-dir> <out.png> <out.json>
import json
import sys
from PIL import Image

RAW = sys.argv[1] + '/assets/minecraft/textures/'
OUT_PNG, OUT_JSON = sys.argv[2], sys.argv[3]
CELL = 16


def item(name):
    return Image.open(RAW + 'item/' + name + '.png').convert('RGBA')


def block(name):
    return Image.open(RAW + 'block/' + name + '.png').convert('RGBA')


def tint(img, rgb):
    r, g, b = rgb
    px = img.load()
    out = img.copy()
    po = out.load()
    for y in range(img.height):
        for x in range(img.width):
            pr, pg, pb, pa = px[x, y]
            po[x, y] = (pr * r // 255, pg * g // 255, pb * b // 255, pa)
    return out


def layered(base, overlay, rgb, tint_base=False):
    b = item(base)
    o = item(overlay)
    if tint_base:
        b = tint(b, rgb)
        out = b
        out.alpha_composite(o)
        return out
    out = b.copy()
    out.alpha_composite(tint(o, rgb))
    return out


def potion(kind, rgb):
    # Flüssigkeit (eingefärbt) unter die Flasche legen
    liquid = tint(item('potion_overlay'), rgb)
    liquid.alpha_composite(item(kind))
    return liquid


def cube(top, side, front=None):
    """Isometrischer Block wie im Inventar (inverse Abbildung je Zielpixel), 64 px -> 16 px."""
    D = 64
    out = Image.new('RGBA', (D, D), (0, 0, 0, 0))
    T, L, R, C = (32, 3), (5, 17), (59, 17), (32, 31)
    BL, BR = (5, 47), (59, 47)
    faces = [
        (T, (R[0] - T[0], R[1] - T[1]), (L[0] - T[0], L[1] - T[1]), top, 1.0),
        (L, (C[0] - L[0], C[1] - L[1]), (BL[0] - L[0], BL[1] - L[1]), front or side, 0.78),
        (C, (R[0] - C[0], R[1] - C[1]), (0, BR[1] - R[1]), side, 0.6),
    ]
    px = out.load()
    for (o, a, bv, tex, sh) in faces:
        det = a[0] * bv[1] - a[1] * bv[0]
        tp = tex.load()
        for y in range(D):
            for x in range(D):
                dx, dy = x + 0.5 - o[0], y + 0.5 - o[1]
                u = (dx * bv[1] - dy * bv[0]) / det
                v = (a[0] * dy - a[1] * dx) / det
                if 0 <= u < 1 and 0 <= v < 1:
                    r, g, b, al = tp[int(u * 16), int(v * 16)]
                    if al:
                        px[x, y] = (int(r * sh), int(g * sh), int(b * sh), al)
    return out.resize((CELL, CELL), Image.LANCZOS)


LEATHER = (0xA0, 0x65, 0x40)
SPRITES = {}
for m in ['wooden', 'stone', 'iron', 'diamond', 'netherite']:
    SPRITES[m + '_sword'] = item(m + '_sword')
    if m != 'wooden':
        SPRITES[m + '_axe'] = item(m + '_axe')
for piece in ['helmet', 'chestplate', 'leggings', 'boots']:
    SPRITES['leather_' + piece] = layered('leather_' + piece, 'leather_' + piece + '_overlay', LEATHER, tint_base=True)
    for m in ['chainmail', 'iron', 'diamond', 'netherite']:
        SPRITES[m + '_' + piece] = item(m + '_' + piece)
for n in ['mace', 'trident', 'bow', 'crossbow_standby', 'fishing_rod', 'arrow', 'spectral_arrow', 'enchanted_book',
          'golden_apple', 'ender_pearl', 'wind_charge', 'snowball', 'ghast_tear', 'feather', 'quartz', 'turtle_scute',
          'clock_00', 'heart_of_the_sea', 'nether_star', 'ender_eye', 'amethyst_shard', 'blaze_powder']:
    SPRITES[n] = item(n)
SPRITES['poison_arrow'] = layered('tipped_arrow_base', 'tipped_arrow_head', (0x87, 0xA3, 0x63))
SPRITES['splash_healing'] = potion('splash_potion', (0xF8, 0x24, 0x23))
SPRITES['potion_strength'] = potion('potion', (0xFF, 0xC7, 0x00))
SPRITES['potion_swiftness'] = potion('potion', (0x33, 0xEB, 0xFF))
SPRITES['cobweb'] = block('cobweb')
SPRITES['lily_pad'] = tint(block('lily_pad'), (0x20, 0x80, 0x30))
SPRITES['sunflower'] = block('sunflower_front')
SPRITES['tnt'] = cube(block('tnt_top'), block('tnt_side'))
SPRITES['white_wool'] = cube(block('white_wool'), block('white_wool'))
SPRITES['iron_block'] = cube(block('iron_block'), block('iron_block'))

names = list(SPRITES)
cols = 8
rows = (len(names) + cols - 1) // cols
sheet = Image.new('RGBA', (cols * CELL, rows * CELL), (0, 0, 0, 0))
index = {}
for i, n in enumerate(names):
    im = SPRITES[n]
    if im.size != (CELL, CELL):
        im = im.resize((CELL, CELL), Image.NEAREST)
    sheet.paste(im, ((i % cols) * CELL, (i // cols) * CELL), im)
    index[n] = [i % cols, i // cols]
# 4x vergrößert (Pixel bleiben scharf, auch wenn der Browser glättet)
sheet = sheet.resize((cols * CELL * 4, rows * CELL * 4), Image.NEAREST)
sheet.save(OUT_PNG)
json.dump({'cols': cols, 'rows': rows, 'index': index}, open(OUT_JSON, 'w'))
print(len(names), 'Items', sheet.size)
