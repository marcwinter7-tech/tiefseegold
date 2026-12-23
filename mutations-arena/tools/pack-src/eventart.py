"""Gemeinsame Grafik für Arena-Events: Ankündigungs-Plakette (Kicker), Schattenband, Event-Symbole.

Wird vom Pack-Generator (Glyphen) und vom Design-Prototyp (Vorschaubilder) benutzt, damit beides
pixelgleich aussieht. Maße in GUI-Pixeln (1 GUI-Pixel = 3 Bildschirmpixel bei GUI-Skalierung 3).
"""
import os

import numpy as np
from PIL import Image

# id, Name, Art, Arena, Farbe, Symbol (Textur relativ zu textures/), Bossbar-Farbe, Untertitel
EVENTS = [
    ('blitz', 'Zorn der Götter', 'arena', 'Säulenhalle', '#9FC8FF', 'item/trident.png', 'blue',
     'Blitze schlagen in den Funkenkreisen ein!'),
    ('sturm', 'Sturmfront', 'arena', 'Schwebende Inseln', '#E8F6FF', 'item/wind_charge.png', 'white',
     'Starker Wind – schleich dich fest!'),
    ('vulkan', 'Vulkanausbruch', 'arena', 'Lavagrube', '#FF8A3A', 'item/magma_cream.png', 'yellow',
     'Lavafontänen schießen aus dem See!'),
    ('nacht', 'Nachtschatten', 'arena', 'Labyrinth', '#C8FF40', 'item/echo_shard.png', 'green',
     'Das Licht erlischt – nur Glühwürmchen leuchten'),
    ('blizzard', 'Blizzard', 'arena', 'Eisfeld', '#BFE6FF', 'item/snowball.png', 'white',
     'Schneesturm! Eiszapfen fallen in die Kreise'),
    ('mahlstrom', 'Mahlstrom', 'arena', 'Unterwasser-Dom', '#7FE6FF', 'item/heart_of_the_sea.png', 'blue',
     'Ein Strudel zieht alle zur Mitte!'),
    ('pilze', 'Sprungpilze', 'arena', 'Pilzwald', '#FF6B6B', 'block/red_mushroom.png', 'pink',
     'Die Pilzkappen werden zu Trampolinen!'),
    ('resonanz', 'Kristallresonanz', 'arena', 'Amethyst-Höhle', '#C88CFF', 'item/amethyst_shard.png', 'purple',
     'Die Kristalle singen – alle leuchten durch Wände'),
    ('goldregen', 'Goldregen', 'laune', '', '#FFD15C', 'item/gold_nugget.png', 'yellow',
     'Goldnuggets regnen – jedes +10 Gold!'),
    ('blutmond', 'Blutmond', 'laune', '', '#FF4D5E', 'block/wither_rose.png', 'pink',
     '+25 % Schaden · Treffer heilen 15 %'),
    ('meteor', 'Meteoritenschauer', 'laune', '', '#FF9A3A', 'item/fire_charge.png', 'yellow',
     'Achtet auf die Schatten am Boden!'),
    ('schwerelos', 'Schwerelosigkeit', 'laune', '', '#CFE6FF', 'item/phantom_membrane.png', 'white',
     'Die Schwerkraft fällt aus!'),
    ('kopfgeld', 'Kopfgeld', 'laune', '', '#FFD15C', 'item/golden_helmet.png', 'yellow',
     'Bot_Ben ist markiert – 250 Gold für den Kill!'),
    # weitere (bestehende) Arena-Ereignisse
    ('bruecke', 'Brückenbruch', 'arena', 'Schwebende Inseln', '#D9B38C', 'block/oak_planks.png', 'white',
     'Die Planken knirschen – runter von der Brücke!'),
    ('hecken', 'Wandernde Hecken', 'arena', 'Labyrinth', '#9BE36B', 'block/azalea_leaves.png', 'green',
     'Das Labyrinth verändert sich …'),
    ('sporen', 'Sporenwolken', 'arena', 'Pilzwald', '#C58BFF', 'item/fermented_spider_eye.png', 'purple',
     'Giftige Sporen – haltet Abstand!'),
    ('tropfstein', 'Höhlenbeben', 'arena', 'Amethyst-Höhle', '#D3A6FF', 'item/pointed_dripstone.png', 'purple',
     'Tropfsteine fallen – raus aus den Kreisen!'),
    ('fontaene', 'Blasenfontänen', 'arena', 'Unterwasser-Dom', '#7FE3FF', 'item/nautilus_shell.png', 'blue',
     'Die Fontänen schleudern nach oben!'),
    ('sandsturm', 'Sandsturm', 'arena', 'Pharaonengrab', '#E8C27A', 'block/sand.png', 'yellow',
     'Sand nimmt die Sicht – der Wind schiebt euch!'),
    ('fluch', 'Fluch des Pharaos', 'arena', 'Pharaonengrab', '#7FE3C8', 'item/bone.png', 'green',
     'Die Sarkophage erwachen – alle werden langsamer'),
    ('kanonen', 'Kanonenfeuer', 'arena', 'Piratenbucht', '#FF7A3A', 'item/fire_charge.png', 'red',
     'Kanonenkugeln schlagen in den Kreisen ein!'),
    ('flut', 'Flut', 'arena', 'Piratenbucht', '#5EC8FF', 'item/water_bucket.png', 'blue',
     'Das Wasser steigt – unten wird man langsam'),
    ('goldader', 'Goldader', 'arena', 'Zwergenmine', '#FFD15C', 'item/raw_gold.png', 'yellow',
     'Eine Ader glitzert – wer zuerst dort ist, kriegt 150 Gold!'),
    ('grubengas', 'Grubengas', 'arena', 'Zwergenmine', '#B5C27A', 'item/coal.png', 'green',
     'Giftiger Rauch – raus aus den Wolken!'),
    ('giesskanne', 'Gießkanne', 'arena', 'Riesengarten', '#7FD3FF', 'item/water_bucket.png', 'blue',
     'Ein Wasserschwall spült alle zur Seite!'),
    ('rasenmaeher', 'Rasenmäher', 'arena', 'Riesengarten', '#FF5A4A', 'item/iron_hoe.png', 'red',
     'Weg vom gelben Streifen – die Klinge kommt!'),
    ('pollen', 'Pollenflug', 'arena', 'Riesengarten', '#FFE15A', 'block/dandelion.png', 'yellow',
     'Gelber Staub – Niesen und schwere Beine'),
    ('ueberlastung', 'Überlastung', 'arena', 'Uhrwerk-Fabrik', '#FF5050', 'item/redstone.png', 'red',
     'Funken sprühen – Blitze schlagen in die Kreise!'),
    ('kolben', 'Kolbenfalle', 'arena', 'Uhrwerk-Fabrik', '#C8A060', 'block/piston_top.png', 'yellow',
     'Markierte Platten schleudern euch hoch!'),
    ('dampf', 'Dampfventile', 'arena', 'Uhrwerk-Fabrik', '#E8E8E8', 'item/glass_bottle.png', 'white',
     'Ventile zischen – heißer Dampf stößt weg!'),
    ('regenbogen', 'Regenbogensegen', 'arena', 'Einhornwiese', '#FF9AD5', 'item/firework_star.png', 'pink',
     'Ein Regenbogen – alle werden schneller und springen höher!'),
    ('sternschnuppen', 'Sternschnuppen', 'arena', 'Einhornwiese', '#FFF1B8', 'item/nether_star.png', 'yellow',
     'Fang die Sterne – Gold und Heilung!'),
    ('baerenfalle', 'Fallen scharf', 'arena', 'Fallenkeller', '#C0C0C0', 'block/iron_bars.png', 'white',
     'Fallen schnappen zu – raus aus den Kreisen!'),
    ('giftgas', 'Das Spiel beginnt', 'arena', 'Fallenkeller', '#7FFF3A', 'item/spider_eye.png', 'green',
     'Giftgas strömt ein – rettet euch in die Mitte!'),
    ('sog', 'Sog', 'arena', 'Ereignishorizont', '#FFAB52', 'item/ender_eye.png', 'yellow',
     'Das Schwarze Loch zieht – ihr springt doppelt so hoch!'),
    ('blasloch', 'Fontäne', 'arena', 'Himmelswal', '#8FE9FF', 'item/heart_of_the_sea.png', 'blue',
     'Der Wal bläst – das Blasloch schleudert euch hoch!'),
    ('tunnel', 'Tunnel', 'arena', 'Mitternachtsexpress', '#FFC861', 'item/minecart.png', 'yellow',
     'Schleicht, sonst trifft euch der Balken!'),
    ('glockenschlag', 'Glockenschlag', 'arena', 'Blutmond-Kathedrale', '#FF6A5C', 'item/bell.png', 'red',
     'Im Mondlicht: mehr Schaden, aber auch mehr einstecken'),
    ('zorn', 'Zorn des Titanen', 'arena', 'Hände des Titanen', '#86ECC9', 'item/prismarine_crystals.png', 'green',
     'Sein Blick markiert den Boden – raus aus dem Kreis!'),
    ('griff', 'Krakengriff', 'arena', 'Krakensturm', '#5FE0E6', 'item/ink_sac.png', 'blue',
     'Raus aus dem Schatten – der Arm schlägt ein!'),
    ('monsterwelle', 'Monsterwelle', 'arena', 'Krakensturm', '#8FD8FF', 'item/nautilus_shell.png', 'blue',
     'An den Mast oder unter Deck, sonst spült es euch weg!'),
    ('jahreszeiten', 'Jahreszeitenwechsel', 'arena', 'Weltenbaum', '#FFB45E', 'block/cherry_sapling.png', 'yellow',
     'Blüten heilen, Sommer macht schnell, Herbstwind schiebt, Winter wird glatt!'),
    ('wurzeln', 'Wurzelgriff', 'arena', 'Weltenbaum', '#C98A4B', 'block/hanging_roots.png', 'yellow',
     'Weg von den Rissen – gleich brechen Wurzeln hervor!'),
    ('sturzflug', 'Feuersturz', 'arena', 'Phönixhorst', '#FFB347', 'item/blaze_powder.png', 'yellow',
     'Raus aus dem glühenden Streifen – der Phönix kommt!'),
    ('wiedergeburt', 'Wiedergeburt', 'arena', 'Phönixhorst', '#FFD98A', 'item/feather.png', 'yellow',
     'Der Phönix holt den ersten Gefallenen aus der Asche zurück!'),
    ('kippen', 'Kippen', 'arena', 'Kippstadt', '#8FB4FF', 'item/compass_00.png', 'blue',
     'Die Schwerkraft dreht sich um – ihr fallt in die Stadt über euch!'),
    ('strassenbahn', 'Letzte Bahn', 'arena', 'Kippstadt', '#FFC46B', 'item/minecart.png', 'yellow',
     'Eine Straßenbahn rast über den Platz – weg vom Gleis oder aufspringen!'),
    ('glueckrad', 'Das Glücksrad', 'arena', 'Albtraum-Jahrmarkt', '#FFC24D', 'item/feather.png', 'yellow',
     'Ein Feld gilt für alle: Herz, Gold, Schuh, Feder, Kürbis oder Totenkopf'),
    ('geisterbahn', 'Entgleist', 'arena', 'Albtraum-Jahrmarkt', '#FF4F9A', 'item/chest_minecart.png', 'pink',
     'Der Zug rast über den Platz – ausweichen oder aufspringen!'),
    ('klinge', 'Klingenschnitt', 'arena', 'Neonfall', '#35F2FF', 'item/netherite_sword.png', 'red',
     'Weg von der roten Linie – ONI-9 zerteilt die Plattform!'),
    ('hack', 'Systemabsturz', 'arena', 'Neonfall', '#FF2F8E', 'item/ender_eye.png', 'pink',
     'Alles wird Code: hoch springen, raus aus den roten Feldern!'),
    ('jagd', 'Verfolgungsjagd', 'arena', 'Neonfall', '#FFE14A', 'item/gold_ingot.png', 'yellow',
     'Schnapp dir die Goldkisten – raus aus dem Scheinwerfer!'),
]


# Kurzer Satz für die kleine Meldung oben: was passiert oder was zu tun ist (höchstens TEXT_MAX GUI-Pixel breit)
TEXT_MAX = 160
SHORT = {
    'blitz': 'Raus aus den Funkenkreisen!', 'sturm': 'Schleichen hält dich fest!',
    'vulkan': 'Lava schießt aus dem Boden!', 'nacht': 'Das Licht geht aus!',
    'blizzard': 'Raus aus den Kreisen!', 'mahlstrom': 'Der Strudel zieht zur Mitte!',
    'pilze': 'Pilzkappen sind Trampoline!', 'resonanz': 'Alle leuchten durch Wände!',
    'goldregen': 'Nuggets sammeln: je +10 Gold!', 'blutmond': '+25 % Schaden, Treffer heilen!',
    'meteor': 'Achte auf die Schatten!', 'schwerelos': 'Die Schwerkraft fällt aus!',
    'kopfgeld': 'Kill den Markierten für Gold!', 'bruecke': 'Runter von der Brücke!',
    'hecken': 'Das Labyrinth ändert sich!', 'sporen': 'Abstand von den Giftwolken!',
    'tropfstein': 'Raus aus den Kreisen!', 'fontaene': 'Fontänen werfen dich hoch!',
    'sandsturm': 'Wenig Sicht, der Wind schiebt!', 'fluch': 'Alle werden langsamer!',
    'kanonen': 'Raus aus den Kreisen!', 'flut': 'Unten wirst du langsam!',
    'goldader': 'Wer zuerst da ist: 150 Gold!', 'grubengas': 'Raus aus den Giftwolken!',
    'giesskanne': 'Das Wasser spült dich weg!', 'rasenmaeher': 'Weg vom gelben Streifen!',
    'pollen': 'Niesen und schwere Beine!', 'ueberlastung': 'Raus aus den Kreisen!',
    'kolben': 'Platten schleudern dich hoch!', 'dampf': 'Dampf stößt dich weg!',
    'regenbogen': 'Schneller und höher springen!', 'sternschnuppen': 'Fang sie: Gold und Heilung!',
    'baerenfalle': 'Raus aus den Kreisen!', 'giftgas': 'Rettet euch in die Mitte!',
    'sog': 'Zieht zum Loch, hohe Sprünge!', 'blasloch': 'Übers Blasloch: hoch hinaus!',
    'tunnel': 'Schleichen! Der Balken kommt!', 'glockenschlag': 'Im Licht: mehr Schaden!',
    'zorn': 'Raus aus dem Kreis!', 'griff': 'Raus aus dem Schatten!',
    'monsterwelle': 'An den Mast oder unter Deck!',
    'jahreszeiten': 'Vier Jahreszeiten im Wechsel!', 'wurzeln': 'Weg von den Rissen!',
    'sturzflug': 'Raus aus dem Glutstreifen!', 'wiedergeburt': 'Der Phönix holt einen zurück!',
    'klinge': 'Weg von der roten Linie!', 'hack': 'Raus aus den roten Feldern!',
    'kippen': 'Ihr fallt nach oben!', 'strassenbahn': 'Weg vom Gleis!',
    'glueckrad': 'Das Feld gilt für alle!', 'geisterbahn': 'Weg da! Oder aufspringen!',
    'jagd': 'Goldkisten schnappen!',
}
PANEL_H = {True: 26, False: 15}   # groß (Ankündigung) / klein (läuft)


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


def fc(rgb, a=1.0):
    """0..255-RGB -> px-Farbe (0..1, mit Alpha)."""
    return (rgb[0] / 255, rgb[1] / 255, rgb[2] / 255, a)


def load_tex(assets, rel, size=16):
    img = Image.open(os.path.join(assets, 'textures', rel)).convert('RGBA')
    if img.height > img.width:
        img = img.crop((0, 0, img.width, img.width))
    if img.size != (size, size):
        img = img.resize((size, size), Image.NEAREST)
    return img


def panel(font, assets, ev, big):
    """Kleine Event-Meldung unter der Feuerring-Leiste (1 px = 1 GUI-Pixel).

    big: Symbol, Name (rechts Platz für den Countdown) und kurzer Satz; sonst nur Symbol und Name.
    Unten liegt die leere Zeitleiste, das Plugin legt die Füllung darüber.
    Gibt (RGBA-Bild, x hinter dem Namen) zurück."""
    c = hexrgb(ev[4])
    short = SHORT[ev[0]]
    tw = font.text_width(short)
    assert tw <= TEXT_MAX, (ev[0], tw, 'Event-Kurztext zu lang')
    tx = 23 if big else 16
    w = tx + (max(font.text_width(ev[1] + ' in 10 s'), tw) if big else font.text_width(ev[1])) + 6
    w = max(w, 90)
    w += w % 2
    h = PANEL_H[big]
    a = np.zeros((h, w, 4), np.uint8)
    a[1:h - 1, :] = (16, 13, 24, 205)
    a[:, 1:w - 1] = (16, 13, 24, 205)
    a[h - 3:h - 1, 3:w - 3] = (*mix(c, (0, 0, 0), 0.72), 255)
    img = Image.fromarray(a, 'RGBA')
    ic = load_tex(assets, ev[5])
    layer = Image.new('RGBA', img.size)
    layer.paste(ic if big else ic.resize((8, 8), Image.NEAREST), (3, 3) if big else (5, 2))
    img.alpha_composite(layer)
    cv = np.zeros((h, w, 4), np.float64)
    end = font.draw(cv, tx, 3 if big else 2, ev[1], fc(c), shadow=fc(mix(c, (0, 0, 0), 0.75)))
    if big:
        font.draw(cv, tx, 13, short, (0.88, 0.86, 0.94, 1), shadow=(0.17, 0.16, 0.2, 1))
    img.alpha_composite(Image.fromarray((np.clip(cv, 0, 1) * 255).astype(np.uint8), 'RGBA'))
    return img, end


def kicker(font, assets, ev, label=None):
    """Plakette über dem Titel: Band mit Schwalbenschwanz-Enden, Symbol links und rechts, Text in MC-Schrift.

    Gibt ein RGBA-Bild in GUI-Pixeln zurück (Höhe 18)."""
    eid, name, kind, arena, col, icon, _, _ = ev
    c = hexrgb(col)
    laune = kind == 'laune'
    text = label or ('ARENA-LAUNE' if laune else 'ARENA-EREIGNIS')
    sub = '' if laune else arena.upper()
    tw = font.text_width(text)
    sw = font.text_width(sub) if sub else 0
    gap = 7 if sub else 0
    inner = 16 + 4 + tw + (gap + sw if sub else 0) + 4 + 16
    W = inner + 2 * 10
    H = 18
    a = np.zeros((H, W, 4), np.uint8)

    dark = (21, 18, 28)
    edge = (8, 7, 11)
    trim = c if not laune else (255, 92, 130)
    trim_lo = mix(trim, (0, 0, 0), 0.45)
    # Körper
    for y in range(H):
        for x in range(W):
            body = 8 <= x < W - 8
            # Schwalbenschwanz-Enden
            if not body:
                ex = x if x < 8 else W - 1 - x
                notch = abs(y - (H - 1) / 2)
                if ex < 8 - (0 if notch > 3 else (4 - int(notch))) and (2 <= y <= H - 3):
                    a[y, x] = (*trim_lo, 255)
                    if y in (2, H - 3) or ex == 0:
                        a[y, x] = (*edge, 255)
                continue
            if y == 0 or y == H - 1:
                a[y, x] = (*edge, 255)
            elif y == 1:
                a[y, x] = (*trim, 255)
            elif y == H - 2:
                a[y, x] = (*trim_lo, 255)
            else:
                t = (y - 2) / (H - 4)
                a[y, x] = (*mix((34, 29, 44), dark, t), 240)
        # seitliche Kanten des Körpers
    for y in range(H):
        for x in (8, W - 9):
            if 0 < y < H - 1:
                a[y, x] = (*edge, 255)
    img = Image.fromarray(a, 'RGBA')
    ic = load_tex(assets, icon)
    img.alpha_composite(ic, (10, 1))
    img.alpha_composite(ic.transpose(Image.FLIP_LEFT_RIGHT) if 'trident' in icon else ic, (W - 26, 1))
    cv = np.zeros((H, W, 4), np.float64)
    light = mix(trim, (255, 255, 255), 0.55)
    x = 10 + 16 + 4
    x = font.draw(cv, x, 5, text, fc(light), shadow=fc(mix(trim, (0, 0, 0), 0.75)))
    if sub:
        cx = x + 2
        # kleine Raute als Trenner
        for dy, w in ((-1, 1), (0, 3), (1, 1)):
            for dx in range(w):
                cv[9 + dy, cx + dx - (w // 2) + 1] = fc(trim)
        font.draw(cv, x + gap, 5, sub, fc((200, 194, 218)), shadow=fc((40, 36, 52)))
    txt = Image.fromarray((np.clip(cv, 0, 1) * 255).astype(np.uint8), 'RGBA')
    img.alpha_composite(txt)
    if laune:
        # Funkeln an den Ecken
        sp = (255, 236, 160, 255)
        for (sx, sy) in ((9, 0), (W - 10, H - 1), (W // 2, 0)):
            for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= sx + dx < W and 0 <= sy + dy < H:
                    img.putpixel((sx + dx, sy + dy), sp)
    return img


def shade_band(w=420, h=64):
    """Weiches dunkles Band hinter Titel und Untertitel (für Lesbarkeit), in 4 Stufen quantisiert."""
    ys = np.linspace(-1, 1, h)[:, None]
    xs = np.linspace(-1, 1, w)[None, :]
    a = np.clip(1 - np.abs(ys) ** 2.2, 0, 1) * np.clip(1 - np.abs(xs) ** 3, 0, 1)
    a = np.round(a * 4) / 4 * 0.55
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = (10, 8, 14)
    out[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(out, 'RGBA')
