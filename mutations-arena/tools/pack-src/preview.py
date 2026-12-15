"""Vorschau: simuliert aus pack-glyphs.json + Pack-Bildern, wie Draft, Shop und HUD im Spiel aussehen.

Die Titel werden genau so zusammengesetzt, wie das Plugin es tun soll (TitleBuilder = Referenz-Logik):
'§f' + Abstand(-8) + Glyphen/Leerzeichen/Text. Gerendert wird mit dem Schrift-Modell von Minecraft
(Oberkante = Zeilenoberkante + 7 - ascent, Breite = Zellbreite * height / Zellhöhe, nächster Nachbar).

Aufruf: python3 -I tools/pack-src/preview.py <client-assets/minecraft> <resourcepack-dir> <pack-glyphs.json> <ausgabe-ordner>
"""
import json
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import icons as IC  # noqa: E402

SCALE = 3


class FontSim:
    def __init__(self, assets, pack):
        self.assets, self.pack = assets, pack
        self.map = {}
        self.space = {}
        self.cache = {}
        own = json.load(open(os.path.join(pack, 'assets', 'minecraft', 'font', 'default.json'), encoding='utf-8'))
        van = json.load(open(os.path.join(assets, 'font', 'include', 'default.json'), encoding='utf-8'))
        for p in own['providers'] + van['providers'] + [{'type': 'space', 'advances': {' ': 4}}]:
            self._add(p)

    def _img(self, ident):
        if ident not in self.cache:
            ns, path = ident.split(':', 1)
            base = self.assets if ns == 'minecraft' else os.path.join(self.pack, 'assets', ns)
            self.cache[ident] = Image.open(os.path.join(base, 'textures', path)).convert('RGBA')
        return self.cache[ident]

    def _add(self, p):
        if p['type'] == 'space':
            for c, a in p['advances'].items():
                self.space.setdefault(c, a)
            return
        if p['type'] != 'bitmap':
            return
        img = self._img(p['file'])
        rows = p['chars']
        cw, ch = img.width // len(rows[0]), img.height // len(rows)
        h = p.get('height', 8)
        for gy, r in enumerate(rows):
            for gx, c in enumerate(r):
                if c == '\0' or c in self.map:
                    continue
                cell = img.crop((gx * cw, gy * ch, (gx + 1) * cw, (gy + 1) * ch))
                bb = cell.getchannel('A').getbbox()
                aw = bb[2] if bb else 0
                adv = int(0.5 + aw * h / ch) + 1
                self.map[c] = (cell, h, p['ascent'], adv)

    def draw(self, screen, text, x, line_top, color=(255, 255, 255), scale=1.0, shadow=False):
        """text an GUI-Position x (Zeilenoberkante line_top) zeichnen; screen = Bild in Bildschirmpixeln."""
        pen = 0.0
        col = color
        i = 0
        while i < len(text):
            c = text[i]
            if c == '§' and i + 1 < len(text):
                code = text[i + 1].lower()
                col = LEGACY.get(code, col)
                i += 2
                continue
            if c in self.space:
                pen += self.space[c]
            elif c in self.map:
                cell, h, asc, adv = self.map[c]
                w = cell.width * h / cell.height
                gx = x + pen * scale
                gy = line_top + (7 - asc) * scale
                spr = cell
                if cell.mode == 'RGBA':
                    # Farbe multiplizieren (weiß = unverändert)
                    if col != (255, 255, 255):
                        r, g, b, a = spr.split()
                        r = r.point(lambda v, k=col[0]: v * k // 255)
                        g = g.point(lambda v, k=col[1]: v * k // 255)
                        b = b.point(lambda v, k=col[2]: v * k // 255)
                        spr = Image.merge('RGBA', (r, g, b, a))
                sw, sh = max(1, round(w * scale * SCALE)), max(1, round(h * scale * SCALE))
                big = spr.resize((sw, sh), Image.NEAREST)
                if shadow and not (0xE000 <= ord(c) <= 0xF8FF):
                    sh_img = big.copy()
                    sh_img.putdata([(p[0] // 4, p[1] // 4, p[2] // 4, p[3]) for p in big.getdata()])
                    screen.alpha_composite(sh_img, (round((gx + scale) * SCALE), round((gy + scale) * SCALE)))
                screen.alpha_composite(big, (round(gx * SCALE), round(gy * SCALE)))
                pen += adv
            i += 1
        return pen

    def width(self, text):
        w = 0
        skip = False
        for c in text:
            if skip:
                skip = False
                continue
            if c == '§':
                skip = True
                continue
            w += self.space.get(c, self.map[c][3] if c in self.map else 0)
        return w


LEGACY = {'0': (0, 0, 0), 'f': (255, 255, 255), '7': (170, 170, 170), '8': (85, 85, 85), '6': (255, 170, 0),
          'e': (255, 255, 85), 'c': (255, 85, 85), 'a': (85, 255, 85), 'b': (85, 255, 255), '9': (85, 85, 255),
          'd': (255, 85, 255), '5': (170, 0, 170)}


class TitleBuilder:
    """Referenz-Logik für das Plugin: Glyphen absolut positionieren (pen in GUI-Pixeln ab x = 0)."""

    def __init__(self, table, start='§f', shift=-8):
        self.t = table
        self.s = start
        self.pen = 0
        self.move(shift)
        self.pen = 0

    def move(self, n):
        sp = self.t['space']
        sign = 1 if n >= 0 else -1
        n = abs(int(n))
        for i in range(7, -1, -1):
            while n >= (1 << i):
                self.s += sp[str(sign * (1 << i))]
                n -= 1 << i
                self.pen += sign * (1 << i)

    def to(self, x):
        self.move(x - self.pen)

    def glyph(self, name, anchor=0):
        g = self.t['glyphs'].get(name)
        if g is None:
            return self
        self.to(anchor + g.get('x', 0))
        self.s += g['char']
        self.pen += g['advance']
        return self

    def icon(self, mat, x):
        ch = self.t['icons'].get(mat)
        if ch is None:
            return self
        self.to(x)
        self.s += ch
        self.pen += self.t['layout']['icon_advance'][mat]
        return self

    def text(self, line, txt, x, align='left', color=''):
        ln = self.t['lines'][line]
        w = sum(ln['width'].get(c, ln['default_width']) for c in txt)
        if align == 'center':
            x = x - w // 2
        elif align == 'right':
            x = x - w
        self.to(x)
        self.s += color
        for c in txt:
            self.s += ln['map'].get(c, '')
        self.pen += w
        if color:
            self.s += '§f'
        return self

    def width(self, line, txt):
        ln = self.t['lines'][line]
        return sum(ln['width'].get(c, ln['default_width']) for c in txt)


def item_img(res, mat):
    img, _, _ = res.icon(mat)
    return img.convert('RGBA')


def chest_screen(assets, W=427, H=240):
    scr = Image.new('RGBA', (W * SCALE, H * SCALE), (0, 0, 0, 255))
    # Welt-Hintergrund (abgedunkelt wie hinter Menüs)
    d = ImageDraw.Draw(scr)
    for y in range(H * SCALE):
        t = y / (H * SCALE)
        d.line([(0, y), (W * SCALE, y)], fill=(int(70 + 40 * t), int(110 + 30 * t), int(160 - 80 * t), 255))
    d.rectangle([0, int(H * SCALE * 0.62), W * SCALE, H * SCALE], fill=(76, 120, 52, 255))
    scr.alpha_composite(Image.new('RGBA', scr.size, (16, 16, 16, 170)))
    tex = Image.open(os.path.join(assets, 'textures', 'gui', 'container', 'generic_54.png')).convert('RGBA')
    left, top = (W - 176) // 2, (H - 222) // 2
    gui = Image.new('RGBA', (176, 222))
    gui.alpha_composite(tex.crop((0, 0, 176, 6 * 18 + 17)), (0, 0))
    gui.alpha_composite(tex.crop((0, 126, 176, 222)), (0, 6 * 18 + 17))
    scr.alpha_composite(gui.resize((176 * SCALE, 222 * SCALE), Image.NEAREST), (left * SCALE, top * SCALE))
    return scr, left, top


def put_item(scr, img, gx, gy, count=None, fs=None, dim=False):
    big = img.resize((16 * SCALE, 16 * SCALE), Image.NEAREST)
    if dim:
        big.putdata([(p[0] // 3 + 20, p[1] // 3 + 20, p[2] // 3 + 20, p[3]) for p in big.getdata()])
    scr.alpha_composite(big, (gx * SCALE, gy * SCALE))
    if count and fs:
        s = str(count)
        w = fs.width(s)
        fs.draw(scr, s, gx + 17 - w, gy + 9, shadow=True)


def slot_xy(left, top, idx):
    r, c = divmod(idx, 9)
    return left + 8 + 18 * c, top + 18 + 18 * r


def player_items(scr, res, left, top, fs):
    hot = ['NETHERITE_SWORD', 'BOW', 'GOLDEN_APPLE', 'SPLASH_POTION', 'ENDER_PEARL', 'ARROW', None, 'BLUE_ICE', 'FIRE_CHARGE']
    for i, m in enumerate(hot):
        if m:
            try:
                put_item(scr, item_img(res, m), left + 8 + 18 * i, top + 198, count={'ARROW': 16, 'GOLDEN_APPLE': 2}.get(m), fs=fs)
            except Exception:
                pass


def draft(table, fs, res, assets, out, variant):
    scr, left, top = chest_screen(assets)
    L = table['layout']
    tb = TitleBuilder(table)
    tb.glyph('draft_bg')
    cards = variant['cards']
    # Strahlen hinter den Karten (seltenste offene Karte)
    opened = [i for i in range(3) if variant.get('state', ['open'] * 3)[i] == 'open']
    best = max(opened, key=lambda i: cards[i][1]) if opened else 0
    if opened and cards[best][1] >= 4 and variant.get('rays', True):
        tb.glyph('rays_%d_%s' % (cards[best][1], variant.get('frame', 'a')), L['card_center_x'][best])
    for i, (name, tier, active, mat) in enumerate(cards):
        x = L['card_x'][i]
        st = variant.get('state', ['open'] * 3)[i]
        if st == 'back':
            tb.glyph('card_back', x)
            continue
        if st.startswith('charge'):
            tb.glyph('card_back_charge_%d' % tier, x)
            continue
        fr = 'card_frame_%d' % tier
        if tier >= 4:
            fr += '_' + variant.get('frame', 'a')
        tb.glyph(fr, x)
        tb.glyph('pips_%d' % (tier + 1), x)
        tb.glyph('badge_active' if active else 'badge_passive', x)
        # Name: eine Zeile normal, sonst zwei Zeilen normal, sonst klein (mit Trennung)
        cx = L['card_center_x'][i]
        maxw = L['card_name_max_width']
        col = ['§f', '§a', '§9', '§d', '§6', '§c'][tier]
        if tb.width('card_name', name) <= maxw:
            tb.text('card_name', name, cx, 'center', col)
        else:
            parts = name.split(' ')
            two = None
            for k in range(1, len(parts)):
                a, b = ' '.join(parts[:k]), ' '.join(parts[k:])
                if tb.width('card_name', a) <= maxw and tb.width('card_name_2', b) <= maxw:
                    two = (a, b)
            if two:
                tb.text('card_name', two[0], cx, 'center', col)
                tb.text('card_name_2', two[1], cx, 'center', col)
            else:
                a, b = split_small(tb, name, maxw)
                tb.text('card_name_small', a, cx, 'center', col)
                if b:
                    tb.text('card_name_small_2', b, cx, 'center', col)
        if variant.get('burst') == i:
            tb.glyph('card_burst_%d' % tier, x)
    if variant.get('picked') is not None:
        for i in range(3):
            tb.glyph('card_selected' if i == variant['picked'] else 'card_dim', L['card_x'][i])
    k = variant.get('timer', 14)
    tb.glyph('timer_%d' % k)
    secs = round(k * 45 / 20)
    tb.text('title', '%d s' % secs, L['timer_text_right'], 'right', '§c' if k <= 4 else '§6')
    tb.glyph('reroll_on')
    tb.text('draft_status', variant.get('status', 'Klick auf eine Karte'), L['draft_status_x'], color='§7')
    if variant.get('myth'):
        tb.glyph('myth_flash')
        tb.glyph('myth_banner')
    # Kopfzeile als normaler Text am Titel-Ursprung
    tb.to(0)
    tb.s += '§fDRAFT 4 / 6'
    fs.draw(scr, tb.s, left + 8, top + 6)
    # echte Items
    for i, (name, tier, active, mat) in enumerate(cards):
        if variant.get('state', ['open'] * 3)[i] == 'open' and variant.get('picked') in (None, i):
            gx, gy = slot_xy(left, top, L['card_item_slot'][i])
            put_item(scr, item_img(res, mat), gx, gy)
    player_items(scr, res, left, top, fs)
    hover = variant.get('hover')
    if hover is not None:
        gx, gy = slot_xy(left, top, hover)
        ov = Image.new('RGBA', (16 * SCALE, 16 * SCALE), (255, 255, 255, 80))
        scr.alpha_composite(ov, (gx * SCALE, gy * SCALE))
    scr.convert('RGB').save(out)
    return tb.s


def split_small(tb, name, maxw):
    if tb.width('card_name_small', name) <= maxw:
        return name, None
    words = name.split(' ')
    for k in range(len(words) - 1, 0, -1):
        a, b = ' '.join(words[:k]), ' '.join(words[k:])
        if tb.width('card_name_small', a) <= maxw and tb.width('card_name_small_2', b) <= maxw:
            return a, b
    # Silbentrennung (einfach): späteste Stelle, die passt, bevorzugt vor Konsonant+Vokal
    vow = 'aeiouäöüy'
    best = None
    for k in range(len(name) - 2, 2, -1):
        a = name[:k] + '-'
        if tb.width('card_name_small', a) > maxw:
            continue
        good = name[k].lower() not in vow and name[k + 1].lower() in vow and name[k - 1].lower() not in 'cs'
        if good:
            return a, name[k:]
        if best is None:
            best = (a, name[k:])
    if best:
        return best
    return name, None


def shop(table, fs, res, assets, out):
    scr, left, top = chest_screen(assets)
    L = table['layout']
    tb = TitleBuilder(table)
    tb.glyph('shop_bg')
    tab = 0
    tb.glyph('shop_tab_%d' % tab, L['shop_tab_x'][tab])
    tb.glyph('shop_glow_%d' % tab)
    sel = (1, 0)  # Spalte, Reihe
    tb.glyph(L['shop_select_glyphs'][sel[1]], L['shop_grid_x'][sel[0]])
    tb.glyph('shop_mark_max_0', L['shop_grid_x'][0])
    tb.glyph('shop_mark_poor_0', L['shop_grid_x'][3])
    tb.glyph('shop_mark_locked_1', L['shop_grid_x'][1])
    tb.glyph('shop_buy_upgrade')
    tb.glyph('shop_sell_on')
    tb.text('shop_gold', '1450', L['shop_gold_x'], 'right', '§e')
    name = 'Netherit-Schwert'
    line = 'shop_title' if tb.width('shop_title', name) <= L['shop_detail_w'] else 'shop_title_small'
    tb.text(line, name, L['shop_detail_center_x'], 'center', '§f')
    tb.text('shop_sub', 'Stufe 4/5 -> Netherit', L['shop_detail_center_x'], 'center', '§7')
    tb.text('shop_price', '1100', L['shop_price_center_x'], 'center', '§0')
    tb.to(0)
    tb.s += '§fHÄNDLER §8· Runde 5'
    fs.draw(scr, tb.s, left + 8, top + 6)
    tabs = ['IRON_SWORD', 'BOW', 'IRON_CHESTPLATE', 'BOOK', 'GOLDEN_APPLE', 'HEART_OF_THE_SEA', 'NETHER_STAR']
    for i, m in enumerate(tabs):
        put_item(scr, item_img(res, m), *slot_xy(left, top, i))
    put_item(scr, item_img(res, 'GOLD_INGOT'), *slot_xy(left, top, 8))
    goods = ['DIAMOND_SWORD', 'IRON_AXE', 'MACE', 'TRIDENT', None, None]
    for c, m in enumerate(goods):
        if m:
            put_item(scr, item_img(res, m), *slot_xy(left, top, 9 + c))
    put_item(scr, item_img(res, 'NETHERITE_SWORD'), *slot_xy(left, top, 16))
    for i, m in enumerate(['STONE_SWORD', 'IRON_SWORD', 'DIAMOND_SWORD']):
        put_item(scr, item_img(res, m), *slot_xy(left, top, 33 + i))
    gear = ['DIAMOND_SWORD', 'BOW', 'IRON_HELMET', 'DIAMOND_CHESTPLATE', None, 'IRON_BOOTS', 'GHAST_TEAR', None, None]
    for i, m in enumerate(gear):
        if m:
            put_item(scr, item_img(res, m), *slot_xy(left, top, 45 + i))
    player_items(scr, res, left, top, fs)
    scr.convert('RGB').save(out)
    return tb.s


def hud(table, fs, res, assets, pack, out):
    W, H = 640, 360
    scr = Image.new('RGBA', (W * SCALE, H * SCALE))
    d = ImageDraw.Draw(scr)
    for y in range(H * SCALE):
        t = y / (H * SCALE)
        d.line([(0, y), (W * SCALE, y)], fill=(int(120 + 50 * t), int(170 + 20 * t), int(230 - 40 * t), 255))
    d.rectangle([0, int(H * SCALE * 0.55), W * SCALE, H * SCALE], fill=(92, 140, 60, 255))
    d.rectangle([0, int(H * SCALE * 0.55), W * SCALE, int(H * SCALE * 0.58)], fill=(110, 160, 72, 255))
    spr = lambda n: Image.open(os.path.join(assets, 'textures', 'gui', 'sprites', n + '.png')).convert('RGBA')
    own = lambda n: Image.open(os.path.join(pack, 'assets', 'minecraft', 'textures', 'gui', 'sprites', n + '.png')).convert('RGBA')

    def blit(img, x, y):
        scr.alpha_composite(img.resize((img.width * SCALE, img.height * SCALE), Image.NEAREST), (x * SCALE, y * SCALE))

    cx = W // 2
    blit(spr('hud/hotbar'), cx - 91, H - 22)
    blit(spr('hud/hotbar_selection'), cx - 91 - 1, H - 23)
    hot = ['NETHERITE_SWORD', 'BOW', 'GOLDEN_APPLE', 'SPLASH_POTION', 'ENDER_PEARL', 'ARROW', None, 'BLUE_ICE', 'FIRE_CHARGE']
    for i, m in enumerate(hot):
        if m:
            put_item(scr, item_img(res, m), cx - 90 + i * 20 + 2, H - 19, count={'ARROW': 16, 'GOLDEN_APPLE': 2}.get(m), fs=fs)
    blit(spr('hud/experience_bar_background'), cx - 91, H - 29)
    blit(spr('hud/experience_bar_progress').crop((0, 0, 120, 5)), cx - 91, H - 29)
    lvl = '1450'
    w = fs.width(lvl)
    for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        fs.draw(scr, lvl, cx - w / 2 + ox, H - 31 - 4 + oy, color=(0, 0, 0))
    fs.draw(scr, lvl, cx - w / 2, H - 35, color=(128, 255, 32))
    for i in range(10):
        blit(spr('hud/heart/container'), cx - 91 + i * 8, H - 39)
        blit(spr('hud/heart/full'), cx - 91 + i * 8, H - 39)
        blit(spr('hud/armor_full' if i < 7 else 'hud/armor_empty'), cx - 91 + i * 8, H - 49)
        blit(own('hud/food_full'), cx + 91 - i * 8 - 9, H - 39)   # transparent im Pack
    # Bossbar (Feuerring)
    bg = own('boss_bar/red_background').crop((0, 0, 182, 5))
    pr = own('boss_bar/red_progress').crop((0, 0, 182, 5))
    blit(bg, cx - 91, 12)
    blit(pr.crop((0, 0, 120, 5)), cx - 91, 12)
    tb = TitleBuilder(table, start='', shift=0)
    tb.glyph('boss_flame')
    tb.s += ' §6Feuerring schließt sich in 34 s'
    bw = fs.width(tb.s)
    fs.draw(scr, tb.s, cx - bw // 2, 3)
    # Actionbar: Text mittig + Mutations-Karten rechts neben der Hotbar
    L = table['layout']
    muts = [(0, 'FEATHER', None, None), (1, 'BONE', None, None), (2, 'CROSSBOW', None, None),
            (2, 'BLUE_ICE', '8', 5), (3, 'FIRE_CHARGE', '9', None), (4, 'BLAZE_ROD', None, None)]
    text = 'Frostnova 12 s · Feuerball bereit'
    # Plugin-Logik: Zeile = Vorlauf(R) + Text + Glyphen. Der Client zentriert die Gesamtbreite W;
    # mit Vorlauf R (= Breite der Glyphen hinter dem Text) liegt der Text genau mittig und die Glyphen
    # stehen relativ zur Bildschirmmitte (pen 0 = Mitte).
    tw = fs.width(text)
    ab = TitleBuilder(table, start='', shift=0)
    ab.pen = tw // 2
    for i, (tier, mat, key, cd) in enumerate(muts):
        x = L['hud_mut_x0'] + i * L['hud_mut_step']
        ab.glyph('mut_frame_%d' % tier + ('_a' if tier >= 4 else ''), x)
        ab.icon(mat, x + L['hud_icon_dx'])
        if cd is not None:
            ab.glyph('mut_cd_%d' % cd, x)
            ab.text('hud_cd', '12', x + L['hud_cd_dx_center'], 'center')
        if key:
            ab.glyph('mut_key_%s' % key, x)
    R = ab.pen - tw // 2
    lead = TitleBuilder(table, start='', shift=0)
    lead.move(R)
    s = lead.s + text + ab.s
    width_total = fs.width(s)
    fs.draw(scr, s, cx - width_total // 2, H - 72, shadow=True)
    # Kill-Feed (Vanilla-Text, nur Andeutung)
    scr.convert('RGB').save(out)
    return s


def title_preview(table, fs, assets, out, tier=5):
    W, H = 640, 360
    scr = Image.new('RGBA', (W * SCALE, H * SCALE), (92, 140, 60, 255))
    d = ImageDraw.Draw(scr)
    d.rectangle([0, 0, W * SCALE, int(H * SCALE * 0.55)], fill=(140, 180, 230, 255))
    t = table['glyphs']['title_rays_%d_a' % tier]['char']
    w = fs.width(t)
    fs.draw(scr, t, W / 2 - w * 4 / 2, H / 2 - 40, scale=4)
    name = 'Schwarzes Loch'
    w2 = fs.width(name)
    fs.draw(scr, '§c' + name, W / 2 - w2 * 2 / 2, H / 2 + 10, scale=2, shadow=True)
    scr.convert('RGB').save(out)


def main(assets, pack, table_path, outdir):
    table = json.load(open(table_path, encoding='utf-8'))
    fs = FontSim(assets, pack)
    res = IC.Resolver(assets)
    os.makedirs(outdir, exist_ok=True)
    cards = [('Wetzstein', 0, False, 'IRON_SWORD'), ('Gravitationsbrunnen', 3, True, 'HEAVY_WEIGHTED_PRESSURE_PLATE'),
             ('Schwarzes Loch', 5, True, 'ECHO_SHARD')]
    draft(table, fs, res, assets, os.path.join(outdir, 'draft.png'), {'cards': cards, 'timer': 14})
    cards2 = [('Federfall', 0, False, 'FEATHER'), ('Phönixasche', 4, False, 'BLAZE_ROD'), ('Kettenblitz', 3, False, 'LIGHTNING_ROD')]
    draft(table, fs, res, assets, os.path.join(outdir, 'draft-legendaer.png'), {'cards': cards2, 'timer': 4, 'frame': 'b', 'burst': 2})
    draft(table, fs, res, assets, os.path.join(outdir, 'draft-mythisch-intro.png'),
          {'cards': cards, 'timer': 20, 'state': ['open', 'open', 'charge'], 'myth': True, 'status': 'Karten werden aufgedeckt …'})
    draft(table, fs, res, assets, os.path.join(outdir, 'draft-gewaehlt.png'),
          {'cards': cards, 'timer': 9, 'picked': 2, 'status': 'Gewählt: Schwarzes Loch'})
    shop(table, fs, res, assets, os.path.join(outdir, 'shop.png'))
    hud(table, fs, res, assets, pack, os.path.join(outdir, 'hud.png'))
    title_preview(table, fs, assets, os.path.join(outdir, 'title-mythisch.png'))


if __name__ == '__main__':
    main(*sys.argv[1:5])
