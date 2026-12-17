"""Kosmetik-Menü im Pack-Stil (wie Shop/Draft) als Menütitel-Glyphen auf der 9x6-Kiste.

Aufbau (Spalten 0..8, Reihen 0..5, Zelle oben links x = 7 + 18*Spalte, y = 17 + 18*Reihe):
  Reihe 0: vier Reiter (Spalten 1, 3, 5, 7) in Kategoriefarbe
  Reihe 1: Bühne mit dem ausgewählten Cosmetic (Spalte 4)
  Reihen 2..4: Auswahl (Spalten 1..7, 21 Plätze)
  Reihe 5: Schließen (Spalte 4)
"""
import numpy as np

import px
import style as S
from px import hexc

BG_X, BG_Y, BG_W, BG_H = -10, -8, 196, 238
CAT_COL = ['#FF5C6B', '#FFD15C', '#7CFF8A', '#4DD4FF']      # Kill, Sieg, Spur, Titel
TAB_COLS = [1, 3, 5, 7]
GRID_COLS = list(range(1, 8))
GRID_ROWS = [2, 3, 4]


def cell_x(col):
    return 7 + 18 * col


def cell_y(row):
    return 17 + 18 * row


def cos_bg(font):
    c = px.canvas(BG_W, BG_H)
    S.panel(c, 0, 0, BG_W, BG_H)
    ox, oy = -BG_X, -BG_Y
    px.rect(c, ox - 4, oy + 15, 184, 1, hexc('#2C2738'))
    # Reiter
    for i, col in enumerate(TAB_COLS):
        cc = hexc(CAT_COL[i])
        x, y = ox + cell_x(col), oy + cell_y(0)
        S.slot_cell(c, x, y, inner='#1B1823')
        px.rect(c, x + 1, y + 15, 16, 2, px.mix(hexc('#1B1823'), cc, 0.6))
        px.rect(c, x + 1, y + 1, 1, 14, px.mix(hexc('#1B1823'), cc, 0.35))
    # Bühne (Reihe 1): breites Band, in der Mitte die Auswahl
    bx, by = ox + cell_x(1), oy + cell_y(1)
    px.rect(c, bx - 1, by, 18 * 7 + 2, 18, S.BLACK)
    px.rect(c, bx, by + 1, 18 * 7, 16, hexc('#18151F'))
    for k in range(18 * 7):
        t = abs(k - 18 * 3.5) / (18 * 3.5)
        px.rect(c, bx + k, by + 1, 1, 16, (0.24, 0.21, 0.32, 0.35 * (1 - t)))
    S.slot_cell(c, ox + cell_x(4), oy + cell_y(1), inner='#241C30', hi='#4A3E62', lo='#120F18')
    # kleine Sterne links und rechts der Bühne
    star = ['..#..', '.###.', '#####', '.###.', '..#..']
    for sx in (cell_x(2) + 6, cell_x(6) + 6):
        px.sprite(c, ox + sx, oy + cell_y(1) + 6, star, {'#': hexc('#6A5A8A')})
    # Auswahlfeld (Reihen 2..4, Spalten 1..7)
    px.rect(c, ox + cell_x(1) - 1, oy + cell_y(2) - 1, 18 * 7 + 2, 18 * 3 + 2, hexc('#191620'))
    for r in GRID_ROWS:
        for col in GRID_COLS:
            S.slot_cell(c, ox + cell_x(col), oy + cell_y(r), inner='#1E1A27')
    # Leiste (Reihe 5): Schließen in Spalte 4
    px.rect(c, ox + 4, oy + cell_y(5) + 1, 168, 1, S.BEVEL_LO)
    px.rect(c, ox + 4, oy + cell_y(5) + 2, 168, 17, hexc('#15121C'))
    x, y = ox + cell_x(4), oy + cell_y(5)
    S.slot_cell(c, x, y, inner='#2A1218', hi='#7A2A36', lo='#14060A')
    red = hexc('#FF4D5E')
    for k in range(8):
        px.put(c, x + 5 + k, y + 5 + k, red)
        px.put(c, x + 6 + k, y + 5 + k, red)
        px.put(c, x + 12 - k, y + 5 + k, red)
        px.put(c, x + 13 - k, y + 5 + k, red)
    S.player_inventory(c, ox, oy, font)
    return c


def tab_highlight(i):
    col = hexc(CAT_COL[i])
    c = px.canvas(20, 22)
    px.over(c, px.glow_around(20, 22, (1, 1, 18, 18), col, 1.5, 0.6, 2))
    px.outline(c, 0, 0, 20, 20, col)
    px.rect(c, 1, 1, 18, 18, (col[0], col[1], col[2], 0.16))
    px.rect(c, 1, 1, 18, 1, px.mix(col, S.WHITE, 0.4))
    for k in range(3):
        px.rect(c, 7 + k, 20 + k, 6 - 2 * k, 1, col)
    return c


def stage_glow(i):
    """Leuchten hinter dem ausgewählten Cosmetic in Kategoriefarbe."""
    col = hexc(CAT_COL[i])
    w, h = 60, 22
    g = px.radial(w, h, w / 2, h / 2, w / 2, (col[0], col[1], col[2], 0.55), (col[0], col[1], col[2], 0), steps=6, power=0.9)
    c = px.canvas(w, h)
    px.over(c, g)
    return c


def select_frame(i):
    col = hexc(CAT_COL[i])
    c = px.canvas(20, 20)
    px.outline(c, 0, 0, 20, 20, S.WHITE)
    for (x, y) in ((0, 0), (17, 0), (0, 17), (17, 17)):
        px.rect(c, x, y, 3, 3, col)
    px.outline(c, 1, 1, 18, 18, (col[0], col[1], col[2], 0.45))
    return c


def mark_locked():
    c = px.canvas(16, 16)
    px.rect(c, 0, 0, 16, 16, (0.03, 0.02, 0.05, 0.66))
    lock = ['.###.', '#...#', '#...#', '#####', '##.##', '#####']
    px.sprite(c, 10, 9, lock, {'#': hexc('#9C95B0')})
    return c


def build(reg, font):
    reg.bitmap('cos_bg', cos_bg(font), 'menu', BG_Y, x=BG_X)
    for i in range(4):
        reg.bitmap('cos_tab_%d' % i, tab_highlight(i), 'menu', cell_y(0) - 1, x=cell_x(TAB_COLS[i]) - 1)
        reg.bitmap('cos_glow_%d' % i, stage_glow(i), 'menu', cell_y(1) - 2, x=cell_x(4) + 9 - 30)
        for r in GRID_ROWS:
            reg.bitmap('cos_sel_%d_%d' % (i, r), select_frame(i), 'menu', cell_y(r) - 1, x=-1)
    for r in GRID_ROWS:
        reg.bitmap('cos_lock_%d' % r, mark_locked(), 'menu', cell_y(r) + 1, x=1)
    reg.layout.update({'cos_cell_x0': 7, 'cos_cell_step': 18, 'cos_grid_cols': GRID_COLS, 'cos_grid_rows': GRID_ROWS})
