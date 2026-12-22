"""Gemeinsamer Look (abgenommene Prototypen docs/design/*.dc.html), umgerechnet in GUI-Pixel."""
import px
from px import hexc

BG = hexc('#221E2B')
BLACK = hexc('#07060B')
BEVEL_HI = hexc('#3F3950')
BEVEL_LO = hexc('#15121C')
INK = hexc('#0E0C14')
TEXT = hexc('#ECE8F4')
MUTED = hexc('#9C95B0')
WHITE = hexc('#F4F1FA')

RAR_COL = [hexc(h) for h in ('#C9CED6', '#5BD16B', '#4F8DFF', '#B067FF', '#FFB13B', '#FF3B6B', '#8BFF3A', '#4DFFF3', '#FFE9A8', '#FF62D4', '#4FE0AE')]
RAR_NAME = ['GEWÖHNLICH', 'UNGEWÖHNLICH', 'SELTEN', 'EPISCH', 'LEGENDÄR', 'MYTHISCH', 'VERFLUCHT', 'SECRET', 'GÖTTLICH', 'GLITCH', 'EVOLUTION']
# Prisma-Farben der Secret-Stufe
PRISM = [hexc(h) for h in ('#FF6BD5', '#FFE14D', '#7CFF8A', '#4DFFF3', '#8B7BFF')]

# Rahmen je Stufe (FRAME im Draft-Prototyp): Verlauf, Innenfläche, Linie, Bildfeld (Mitte, Rand)
FRAME = [
    dict(bw=2, stops=[(0, '#8C929B'), (1, '#5A5F67')], inner='#17161C', line='#3A3D44', art=('#3A3D44', '#1B1C21')),
    dict(bw=2, stops=[(0, '#7BEA88'), (.6, '#2F7A3A'), (1, '#5BD16B')], inner='#121A14', line='#2F5A36', art=('#2C6A37', '#10190F')),
    dict(bw=3, stops=[(0, '#B9D2FF'), (.4, '#4F8DFF'), (.7, '#1E3A6E'), (1, '#7FAEFF')], inner='#10162A', line='#2B4A86', art=('#2C5BB0', '#0C1428')),
    dict(bw=3, stops=[(0, '#E6C9FF'), (.35, '#B067FF'), (.65, '#4B1E86'), (1, '#D4A6FF')], inner='#160F22', line='#5A2F96', art=('#6A35B8', '#120A20')),
    dict(bw=3, base='#7A4A0E', inner='#1C1309', line='#8A5A12', art=('#B8741A', '#1C1206'),
         ring=['#FFF3C4', '#FFB13B', '#8A5A12', '#FFB13B', '#FFF3C4', '#C8761A', '#FFF3C4']),
    dict(bw=4, base='#4A0A1C', inner='#1A060C', line='#8A1634', art=('#C0183F', '#1A050B'),
         ring=['#FF3B6B', '#FFE2A8', '#FF3B6B', '#3A0C18', '#FF7A9A', '#FFE2A8', '#FF3B6B']),
    # Verflucht: giftgrün auf fauligem Violett-Schwarz
    dict(bw=4, base='#120A18', inner='#0A0610', line='#2E5E12', art=('#3E7A1A', '#07040A'),
         ring=['#8BFF3A', '#1A0F22', '#3E7A1A', '#0B0710', '#8BFF3A', '#3A1A4A', '#5BCF2A', '#1A0F22', '#8BFF3A']),
    # Secret: Prisma-Ring (Regenbogen), tiefblauer Grund
    dict(bw=4, base='#0E1A2E', inner='#060B16', line='#3A6A9A', art=('#4DFFF3', '#0A0F1C'),
         ring=['#FF6BD5', '#FFE14D', '#7CFF8A', '#4DFFF3', '#8B7BFF', '#FF6BD5', '#FFFFFF', '#FF6BD5']),
    # Göttlich: weißer Marmor mit Gold
    dict(bw=4, base='#D9A93A', inner='#0D1A33', line='#D9A93A', art=('#7FB8F0', '#0D1A33'),
         ring=['#F4F7FF', '#FFFFFF', '#FFD76A', '#DFE6F2', '#F4F7FF', '#B9C6DA', '#FFF3C4', '#F4F7FF']),
    # Glitch: Cyan/Magenta-Blöcke auf Schwarz
    dict(bw=4, base='#05040A', inner='#0A0714', line='#8A1F8F', art=('#8A1F8F', '#0A0714'),
         ring=['#FF3EC8', '#35F2FF', '#05040A', '#FF3EC8', '#FFFFFF', '#1B1230', '#35F2FF', '#FF3EC8']),
    # Evolution: Holz mit jungem Grün
    dict(bw=4, base='#3A2413', inner='#07160F', line='#1F8F6C', art=('#1F8F6C', '#07160F'),
         ring=['#7A4F2A', '#A8713F', '#4FE0AE', '#5A3819', '#7A4F2A', '#7FF0BD', '#A8713F', '#7A4F2A']),
]

CAT = [('Waffen', '#FF6B6B'), ('Fernkampf', '#5BD16B'), ('Rüstung', '#4FD4FF'), ('Verzauberung', '#C58BFF'),
       ('Verbrauch', '#FFB13B'), ('Talismane', '#FF7AD9'), ('Draft', '#FFE14D')]


def stops(lst):
    return [(p, hexc(c)) for p, c in lst]


def ring_stops(cols, repeat=2):
    """Kegelverlauf-Stopps; repeat=2 -> Muster wiederholt sich je halbe Drehung (4 Bilder = 1 Periode)."""
    out = []
    n = len(cols) - 1
    for r in range(repeat):
        for i, c in enumerate(cols):
            if r > 0 and i == 0:
                continue
            out.append(((r + i / n) / repeat, hexc(c)))
    return out


def panel(c, x, y, w, h, fill=BG, chamfer=2):
    """Dunkles Pixel-Paneel: Außenring, schwarzer Rand, Fase (hell oben/links, dunkel unten/rechts)."""
    px.rect(c, x, y, w, h, BEVEL_HI)
    px.rect(c, x + 1, y + 1, w - 2, h - 2, BLACK)
    px.rect(c, x + 2, y + 2, w - 4, h - 4, BEVEL_LO)
    px.rect(c, x + 2, y + 2, w - 5, h - 5, BEVEL_HI)
    px.rect(c, x + 3, y + 3, w - 6, h - 6, fill)
    px.chamfer(c, x, y, w, h, chamfer)
    # Fase auch am schwarzen Rand andeuten
    for (cx, cy) in ((x + chamfer, y + 1), (x + w - 1 - chamfer, y + 1), (x + chamfer, y + h - 2), (x + w - 1 - chamfer, y + h - 2)):
        px.put(c, cx, cy, BLACK)


def slot_cell(c, x, y, size=18, inner='#15121C', hi='#3A3448', lo='#0B0A10'):
    """Vertiefte Slot-Zelle im dunklen Stil (wie Vanilla, aber dunkel)."""
    px.rect(c, x, y, size, size, hexc(inner))
    px.rect(c, x, y, size - 1, 1, hexc(lo))
    px.rect(c, x, y, 1, size - 1, hexc(lo))
    px.rect(c, x + 1, y + size - 1, size - 1, 1, hexc(hi))
    px.rect(c, x + size - 1, y + 1, 1, size - 1, hexc(hi))


def player_inventory(c, ox, oy, font, label=True):
    """Spielerinventar-Bereich einer 6-Reihen-Kiste (GUI y 126..222) im dunklen Stil; ox, oy = Lage von Kisten-(0,0)."""
    for r in range(3):
        for col in range(9):
            slot_cell(c, ox + 7 + 18 * col, oy + 139 + 18 * r)
    for col in range(9):
        slot_cell(c, ox + 7 + 18 * col, oy + 197)
    # Trennlinie über dem Inventar
    px.rect(c, ox + 6, oy + 126, 164, 1, BEVEL_LO)
    px.rect(c, ox + 6, oy + 127, 164, 1, hexc('#2C2738'))
