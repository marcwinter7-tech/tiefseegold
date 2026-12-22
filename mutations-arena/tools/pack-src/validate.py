"""Prüft das Pack: JSON gültig, Texturen vorhanden, Glyph-Maße, keine doppelten Zeichen, Vertrag vollständig.
Aufruf: python3 -I tools/pack-src/validate.py <client-assets/minecraft> <resourcepack-dir> <pack-glyphs.json>"""
import json
import os
import sys

from PIL import Image

REQUIRED_GLYPHS = (
    ['draft_bg', 'card_back', 'card_back_charge_3', 'card_back_charge_4', 'card_back_charge_5']
    + ['card_frame_%d' % i for i in range(6)]
    + ['card_frame_%d_%s' % (t, s) for t in (4, 5) for s in 'abcd']
    + ['card_glow_%d' % i for i in range(4, 11)] + ['card_selected', 'card_dim', 'draft_bar_0', 'draft_bar_1', 'draft_bar_2']
    + ['pips_%d' % i for i in range(1, 7)]
    + ['timer_%d' % i for i in range(35)] + ['reroll_on', 'reroll_off']
    + ['shop_bg'] + ['shop_tab_%d' % i for i in range(7)] + ['shop_select', 'shop_buy', 'shop_buy_upgrade',
       'shop_buy_locked', 'shop_buy_poor', 'shop_buy_max', 'shop_sell_on', 'shop_sell_off', 'shop_flash_buy', 'shop_flash_error']
    + ['mut_frame_%d' % i for i in range(6)] + ['mut_frame_%d_%s' % (t, s) for t in (4, 5) for s in 'abcd']
    + ['mut_cd_%d' % i for i in range(9)] + ['mut_ready', 'mut_key_8', 'mut_key_9']
    + ['title_rays_4', 'title_rays_5', 'title_kill']
)
REQUIRED_LINES = ['card_name', 'card_kind', 'draft_head', 'draft_n0', 'draft_t0_0', 'draft_t2_1', 'hud_cd', 'shop_gold']
REQUIRED_SOUNDS = (['draft.flip'] + ['draft.reveal.%d' % i for i in range(6)] + ['draft.charge.3', 'draft.charge.4', 'draft.charge.5',
                   'draft.thunder', 'draft.pick', 'draft.tick', 'shop.coin', 'shop.upgrade', 'shop.max', 'shop.error',
                   'shop.sell', 'shop.talisman', 'shop.tab', 'shop.select', 'hud.gold', 'hud.ring_alarm'])
ALLOWED_VANILLA = {'font/default.json'} | {'textures/gui/sprites/hud/%s.png' % n for n in (
    'food_empty', 'food_half', 'food_full', 'food_empty_hunger', 'food_half_hunger', 'food_full_hunger')} | {
    'textures/gui/sprites/boss_bar/%s' % n for n in ('red_background.png', 'red_progress.png',
                                                    'red_background.png.mcmeta', 'red_progress.png.mcmeta',
                                                    'blue_background.png', 'blue_progress.png')} | {
    # Blutmond: ersetzt nur den sonst unsichtbaren Neumond (Arena-Welten sind tagsüber; nur das Event stellt Phase 4 ein)
    'textures/environment/celestial/moon/new_moon.png'} | {
    # Hotbar und Spielerinventar im dunklen Shop-Stil (Nutzerwunsch; Pack ist nur in der Arena aktiv)
    'textures/gui/container/inventory.png'} | {'textures/gui/sprites/hud/%s.png' % n for n in (
    'hotbar', 'hotbar_offhand_left', 'hotbar_offhand_right', 'hotbar_selection')}

errors = []


ALLOWED_VANILLA |= {'lang/%s.json' % c for c in ('de_de', 'de_at', 'de_ch', 'en_us', 'en_gb')}
ALLOWED_VANILLA |= {'textures/gui/sprites/container/slot_highlight_%s.png' % c for c in ('back', 'front')}

def err(msg):
    errors.append(msg)


def main(assets, pack, table_path):
    # JSON
    for root, _, files in os.walk(pack):
        for f in files:
            if f.endswith('.json') or f.endswith('.mcmeta'):
                p = os.path.join(root, f)
                try:
                    json.load(open(p, encoding='utf-8'))
                except Exception as e:
                    err('JSON ungültig: %s (%s)' % (p, e))
    meta = json.load(open(os.path.join(pack, 'pack.mcmeta'), encoding='utf-8'))['pack']
    v = json.load(open(os.path.join(os.path.dirname(os.path.dirname(assets)), 'version.json'), encoding='utf-8'))
    fmt = [v['pack_version']['resource_major'], v['pack_version']['resource_minor']]
    if meta.get('min_format') != fmt or meta.get('max_format') != fmt:
        err('pack.mcmeta Format %s/%s passt nicht zu Client %s' % (meta.get('min_format'), meta.get('max_format'), fmt))
    # nur erlaubte Vanilla-Dateien
    mcdir = os.path.join(pack, 'assets', 'minecraft')
    for root, _, files in os.walk(mcdir):
        for f in files:
            rel = os.path.relpath(os.path.join(root, f), mcdir).replace(os.sep, '/')
            if rel not in ALLOWED_VANILLA:
                err('ersetzt Vanilla-Datei: ' + rel)
    # Schrift
    font = json.load(open(os.path.join(mcdir, 'font', 'default.json'), encoding='utf-8'))
    seen = {}
    defined = set()
    for i, p in enumerate(font['providers']):
        if p['type'] == 'space':
            for c in p['advances']:
                if c in seen:
                    err('Zeichen doppelt: U+%04X' % ord(c))
                seen[c] = i
                defined.add(c)
            continue
        ns, rel = p['file'].split(':', 1)
        base = assets if ns == 'minecraft' else os.path.join(pack, 'assets', ns)
        path = os.path.join(base, 'textures', rel)
        if not os.path.exists(path):
            err('Textur fehlt: ' + p['file'])
            continue
        img = Image.open(path)
        rows = p['chars']
        if len({len(r) for r in rows}) != 1:
            err('Zeilen ungleich lang: ' + p['file'])
        cw, chh = img.width / len(rows[0]), img.height / len(rows)
        if cw != int(cw) or chh != int(chh):
            err('Bildgröße nicht durch Raster teilbar: %s %s' % (p['file'], img.size))
        if cw > 256 or chh > 256:
            err('Glyph-Zelle > 256 px: ' + p['file'])
        h = p.get('height', 8)
        if h > 256:
            err('Glyph-Höhe > 256: %s (%d)' % (p['file'], h))
        if p['ascent'] > h:
            err('ascent > height: %s' % p['file'])
        for r in rows:
            for c in r:
                if c == '\0':
                    continue
                if c in seen:
                    err('Zeichen doppelt: U+%04X (%s)' % (ord(c), p['file']))
                seen[c] = i
                defined.add(c)
                if not (0xE000 <= ord(c) <= 0xF8FF or 0xF0000 <= ord(c) <= 0xFFFFD):
                    err('Zeichen außerhalb PUA: U+%04X' % ord(c))
    # Tabelle
    t = json.load(open(table_path, encoding='utf-8'))
    for k in REQUIRED_GLYPHS:
        if k not in t['glyphs']:
            err('Pflicht-Glyph fehlt: ' + k)
    for k in REQUIRED_LINES:
        if k not in t['lines']:
            err('Pflicht-Zeile fehlt: ' + k)
    for n in [str(s * (1 << i)) for i in range(8) for s in (1, -1)]:
        if n not in t['space']:
            err('Leerzeichen fehlt: ' + n)

    def chk(s, where):
        for c in s:
            if c not in defined:
                err('%s: Zeichen U+%04X nicht in der Schrift' % (where, ord(c)))
    for k, g in t['glyphs'].items():
        chk(g['char'], 'glyph ' + k)
    for k, ln in t['lines'].items():
        if ln.get('size') == 'vanilla':
            continue
        for c, m in ln['map'].items():
            chk(m, 'line %s %r' % (k, c))
    for k, c in t['icons'].items():
        chk(c, 'icon ' + k)
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import icons as IC
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    for m in IC.mutation_icon_materials(os.path.join(root, 'src', 'main', 'java', 'de', 'marc', 'arena', 'mutation')):
        if m not in t['icons']:
            err('Symbol fehlt: ' + m)
    # Sounds
    sj = json.load(open(os.path.join(pack, 'assets', 'mutationsarena', 'sounds.json'), encoding='utf-8'))
    for s in REQUIRED_SOUNDS:
        if s not in sj:
            err('Sound fehlt: ' + s)
    for k, e in sj.items():
        for snd in e['sounds']:
            name = snd['name'] if isinstance(snd, dict) else snd
            ns, rel = name.split(':', 1)
            if not os.path.exists(os.path.join(pack, 'assets', ns, 'sounds', rel + '.ogg')):
                err('Sound-Datei fehlt: ' + name)
    # Tooltips, Item-Modell
    tt = os.path.join(pack, 'assets', 'mutationsarena', 'textures', 'gui', 'sprites', 'tooltip')
    for st in ['rarity_%d' % i for i in range(6)] + ['shop']:
        for part in ('background', 'frame'):
            for ext in ('.png', '.png.mcmeta'):
                if not os.path.exists(os.path.join(tt, '%s_%s%s' % (st, part, ext))):
                    err('Tooltip-Datei fehlt: %s_%s%s' % (st, part, ext))
    if not os.path.exists(os.path.join(pack, 'assets', 'mutationsarena', 'items', 'leer.json')):
        err('Item-Modell leer fehlt')
    if errors:
        print('PRÜFUNG FEHLGESCHLAGEN:')
        for e in errors:
            print('  -', e)
        sys.exit(1)
    print('Prüfung OK: %d Provider, %d Zeichen, %d Glyphen, %d Zeilen, %d Symbole, %d Sounds' % (
        len(font['providers']), len(defined), len(t['glyphs']), len(t['lines']), len(t['icons']), len(sj)))


if __name__ == '__main__':
    main(*sys.argv[1:4])
