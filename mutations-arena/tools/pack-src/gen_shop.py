"""Shop/Händler (SHOP-DESIGN.md, Prototyp shop.dc.html) als Menütitel-Glyphen auf der 9x6-Kiste."""
import numpy as np

import px
import style as S
from px import hexc

BG_X, BG_Y, BG_W, BG_H = -10, -8, 196, 238
TAB_X = [7 + 18 * c for c in range(7)]     # Reihe 0, Spalten 0..6
TAB_Y = 17
GOLD_SLOT = (151, 17)                      # Reihe 0, Spalte 8
GRID_X = [7 + 18 * c for c in range(6)]    # Waren: Reihen 1..4, Spalten 0..5 (Zellen-Oberkante links)
GRID_Y = [35 + 18 * r for r in range(4)]
DETAIL = (115, 35, 55, 54)                 # Spalten 6..8, Reihen 1..3
BIG_ITEM = (134, 36)                       # Spalte 7, Reihe 1 (Item 16x16)
BUY = (115, 89, 37, 18)                    # Reihe 4, Spalten 6..7
SELL = (152, 89, 18, 18)                   # Reihe 4, Spalte 8
GOLD_BOX = (112, -2, 60, 17)
GOLD_TEXT_RIGHT = 167                      # rechter Rand der Goldzahl (lines.shop_gold, Oberkante y 1)
GOLD_TEXT_TOP = 5
TITLE_Y = (56, 65)                         # Detail: Name, Zusatzzeile (Oberkanten)
PRICE_TOP = 98                             # Preis im Kaufen-Knopf (lines.shop_price)
GEAR_Y = 107                               # Reihe 5

COIN = ['.###.', '#oo##', '#o###', '#####', '.###.']


def coin(c, x, y):
    pal = {'#': hexc('#FFB13B'), 'o': hexc('#FFF1B8')}
    px.sprite(c, x, y, COIN, pal)
    px.put(c, x + 4, y + 3, hexc('#A86A10'))
    px.put(c, x + 3, y + 4, hexc('#A86A10'))
    px.put(c, x + 2, y + 4, hexc('#A86A10'))


def shop_bg(font, assets):
    c = px.canvas(BG_W, BG_H)
    S.panel(c, 0, 0, BG_W, BG_H)
    ox, oy = -BG_X, -BG_Y
    # Goldzähler oben rechts
    gx, gy, gw, gh = GOLD_BOX
    px.rect(c, ox + gx, oy + gy, gw, gh, S.BLACK)
    px.rect(c, ox + gx + 1, oy + gy + 1, gw - 2, gh - 2, hexc('#5A4214'))
    px.rect(c, ox + gx + 2, oy + gy + 2, gw - 4, gh - 4, hexc('#15121C'))
    big = ['..###..', '.#ooo##', '#oo####', '#o#####', '#######', '.#####.', '..###..']
    px.sprite(c, ox + gx + 4, oy + gy + 5, big, {'#': hexc('#FFB13B'), 'o': hexc('#FFF1B8')})
    for (a, b) in ((5, 5), (4, 6), (3, 6), (6, 4)):
        px.put(c, ox + gx + 4 + a, oy + gy + 5 + b, hexc('#A86A10'))
    px.rect(c, ox - 4, oy + 15, 184, 1, hexc('#2C2738'))
    # Reiter (Reihe 0, Spalten 0..6) mit Kategoriefarbe
    for i, x in enumerate(TAB_X):
        col = hexc(S.CAT[i][1])
        S.slot_cell(c, ox + x, oy + TAB_Y, inner='#1B1823')
        px.rect(c, ox + x + 1, oy + TAB_Y + 15, 16, 2, px.mix(hexc('#1B1823'), col, 0.6))
        px.rect(c, ox + x + 1, oy + TAB_Y + 1, 1, 14, px.mix(hexc('#1B1823'), col, 0.35))
    # Gold-Slot (Reihe 0, Spalte 8)
    S.slot_cell(c, ox + GOLD_SLOT[0], oy + GOLD_SLOT[1], inner='#241C10', hi='#8A6418', lo='#3A2A0A')
    # Warenfeld (Reihen 1..4, Spalten 0..5)
    px.rect(c, ox + 6, oy + 34, 110, 74, hexc('#191620'))
    for r, y in enumerate(GRID_Y):
        for x in GRID_X:
            S.slot_cell(c, ox + x, oy + y, inner='#1E1A27')
    # Detailfeld (Spalten 6..8, Reihen 1..3)
    dx, dy, dw, dh = DETAIL
    px.rect(c, ox + dx, oy + dy, dw, dh + 18, S.BLACK)
    px.rect(c, ox + dx + 1, oy + dy + 1, dw - 2, dh + 16, hexc('#3F3950'))
    px.rect(c, ox + dx + 2, oy + dy + 2, dw - 4, dh + 14, hexc('#18151F'))
    # großes Item: Bühne
    bx, by = BIG_ITEM
    stage = px.radial(26, 20, 13, 10, 13, hexc('#2E2840'), hexc('#18151F', 0), steps=5)
    px.over(c, stage, ox + bx - 5, oy + by - 2)
    # Stufenleiter (Reihe 3, Spalten 6..8): kleine Zellen
    for col_i in range(3):
        S.slot_cell(c, ox + 115 + 18 * col_i + 1, oy + 71 + 1, size=16, inner='#15121C', hi='#2C2738', lo='#0B0A10')
    # Ausrüstung (Reihe 5)
    px.rect(c, ox + 4, oy + GEAR_Y - 1, 168, 1, S.BEVEL_LO)
    px.rect(c, ox + 4, oy + GEAR_Y, 168, 19, hexc('#15121C'))
    ghosts = ['sword', None, 'helmet', 'chestplate', 'leggings', 'boots']
    for i in range(9):
        x = 7 + 18 * i
        if i >= 6:
            pink = hexc('#FF7AD9')
            px.rect(c, ox + x, oy + GEAR_Y, 18, 18, hexc('#1A1220'))
            for k in range(18):
                if k % 3 != 2:
                    for (a, b) in ((k, 0), (k, 17), (0, k), (17, k)):
                        px.put(c, ox + x + a, oy + GEAR_Y + b, px.mix(pink, hexc('#1A1220'), 0.45))
            # kleines Herz in der Mitte (leerer Talisman-Platz)
            heart = ['.#.#.', '#####', '.###.', '..#..']
            px.sprite(c, ox + x + 7, oy + GEAR_Y + 7, heart, {'#': px.mix(pink, hexc('#1A1220'), 0.7)})
        else:
            S.slot_cell(c, ox + x, oy + GEAR_Y, inner='#221E2B')
            g = ghosts[i]
            if g is not None or i == 1:
                _ghost(c, assets, 'bow' if i == 1 else g, ox + x + 1, oy + GEAR_Y + 1)
    S.player_inventory(c, ox, oy, font)
    return c


def _ghost(c, assets, name, x, y):
    """Blasse Umriss-Silhouette (wie Vanilla-Rüstungsplätze) aus den Vanilla-Slot-/Itemtexturen."""
    import os
    from PIL import Image
    p = os.path.join(assets, 'textures', 'gui', 'sprites', 'container', 'slot', name + '.png')
    if not os.path.exists(p):
        p = os.path.join(assets, 'textures', 'item', name + '.png')
    a = np.asarray(Image.open(p).convert('RGBA'), dtype=float)[..., 3] / 255
    px.over(c, px.tint_mask((a > 0).astype(float) * 0.22, hexc('#9C95B0')), x, y)


def tab_highlight(i):
    col = hexc(S.CAT[i][1])
    c = px.canvas(20, 22)
    px.over(c, px.glow_around(20, 22, (1, 1, 18, 18), col, 1.5, 0.6, 2))
    px.outline(c, 0, 0, 20, 20, col)
    px.rect(c, 1, 1, 18, 18, (col[0], col[1], col[2], 0.14))
    px.rect(c, 1, 1, 18, 1, px.mix(col, S.WHITE, 0.4))
    # Pfeilspitze nach unten
    for k in range(3):
        px.rect(c, 7 + k, 20 + k, 6 - 2 * k, 1, col)
    return c


def select_frame():
    c = px.canvas(20, 20)
    px.outline(c, 0, 0, 20, 20, S.WHITE)
    gold = hexc('#FFD15C')
    for (x, y) in ((0, 0), (17, 0), (0, 17), (17, 17)):
        px.rect(c, x, y, 3, 3, gold)
    px.clear(c, 1, 1, 1, 1); px.clear(c, 18, 1, 1, 1); px.clear(c, 1, 18, 1, 1); px.clear(c, 18, 18, 1, 1)
    px.outline(c, 1, 1, 18, 18, (1, 1, 1, 0.25))
    return c


def mark_poor():
    c = px.canvas(16, 16)
    red = hexc('#FF4D5E')
    px.rect(c, 0, 14, 16, 2, red)
    px.rect(c, 0, 13, 16, 1, (red[0], red[1], red[2], 0.35))
    return c


def mark_max():
    c = px.canvas(16, 16)
    g = hexc('#5BD16B')
    px.rect(c, 0, 14, 16, 2, g)
    chk = ['....#', '...##', '#.##.', '###..', '.#...']
    px.sprite(c, 11, 0, chk, {'#': g})
    return c


def mark_locked():
    c = px.canvas(16, 16)
    px.rect(c, 0, 0, 16, 16, (0.03, 0.02, 0.05, 0.62))
    lock = ['.###.', '#...#', '#...#', '#####', '##.##', '#####']
    px.sprite(c, 10, 9, lock, {'#': hexc('#9C95B0')})
    return c


def buy_button(kind):
    x, y, w, h = BUY
    c = px.canvas(w, h)
    spec = {
        'buy': ('#FFB13B', 'KAUFEN', S.INK),
        'upgrade': ('#5BD16B', 'UPGRADE', S.INK),
        'locked': ('#3B354A', 'GESPERRT', hexc('#8E86A6')),
        'poor': ('#5A1E28', 'ZU TEUER', hexc('#FF7A9A')),
        'max': ('#1E3A26', 'MAXIMAL', hexc('#7BEA88')),
    }[kind]
    fillc = hexc(spec[0])
    px.rect(c, 0, 0, w, h, S.BLACK)
    px.rect(c, 1, 1, w - 2, h - 2, fillc)
    px.rect(c, 1, 1, w - 2, 1, px.mix(fillc, S.WHITE, 0.25))
    px.rect(c, 1, h - 2, w - 2, 1, px.mix(fillc, (0, 0, 0, 1), 0.3))
    tw = px.tiny_width(spec[1])
    px.tiny_text(c, (w - tw) // 2, 2, spec[1], spec[2])
    return c


def sell_button(on):
    x, y, w, h = SELL
    c = px.canvas(w, h)
    fillc = hexc('#2E2A3A') if on else hexc('#221E2B')
    px.rect(c, 0, 0, w, h, S.BLACK)
    px.rect(c, 1, 1, w - 2, h - 2, fillc)
    if on:
        coin(c, 4, 4)
        arrow = ['..#..', '.###.', '#####']
        px.sprite(c, 9, 9, arrow, {'#': hexc('#5BD16B')})
        px.tiny_text(c, 2, 11, '+', hexc('#5BD16B'))
    else:
        dim = ['.###.', '#...#', '#...#', '#...#', '.###.']
        px.sprite(c, 6, 6, dim, {'#': hexc('#4A4458')})
    return c


def flash(kind):
    dx, dy, dw, dh = DETAIL
    w, h = dw + 2, dh + 20
    c = px.canvas(w, h)
    col = hexc('#FFD15C') if kind == 'buy' else hexc('#FF3B6B')
    px.rect(c, 1, 1, w - 2, h - 2, (col[0], col[1], col[2], 0.28 if kind == 'buy' else 0.22))
    px.outline(c, 0, 0, w, h, col, 2)
    return c


def detail_glow(i):
    col = hexc(S.CAT[i][1])
    return px.radial(30, 26, 15, 13, 14, (col[0], col[1], col[2], 0.5), (col[0], col[1], col[2], 0), steps=5)
