"""Erzeugt alle Quellen des Resource Packs unter resourcepack/ und die Glyphen-Tabelle pack-glyphs.json.

Aufruf: python3 -I tools/pack-src/gen_pack.py <client-assets/minecraft> <resourcepack-dir> <pack-glyphs.json> <szenenbilder>
(client-assets = entpackte assets/minecraft aus dem 26.3-Client, nur gelesen).
"""
import json
import os
import shutil
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import px  # noqa: E402
import style as S  # noqa: E402
import gen_draft as D  # noqa: E402
import gen_shop as SH  # noqa: E402
import gen_cosmetic as CO  # noqa: E402
import gen_hud as H  # noqa: E402
import gen_flow as FL  # noqa: E402
import gen_anim as AN  # noqa: E402
import gen_cine as CI  # noqa: E402
import gen_lobby as LB  # noqa: E402
import gen_citadel as CD  # noqa: E402
import icons as IC  # noqa: E402
from fontreg import FontReg, ascent_for  # noqa: E402
from mcfont import McFont  # noqa: E402
from px import hexc  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
PACK_FORMAT = (97, 1)  # 26.3: version.json pack_version.resource_major/minor

LINE_CHARS = ''.join(chr(c) for c in range(33, 127)) + 'ÄÖÜäöüß·★∞→×–„“…'


def build(assets, pack, out_json, cine):
    # Generierte Teile frisch anlegen (Sounds unter assets/mutationsarena/sounds bleiben erhalten)
    for sub in ('assets/minecraft', 'assets/mutationsarena/textures', 'assets/mutationsarena/items',
                'assets/mutationsarena/models'):
        shutil.rmtree(os.path.join(pack, sub), ignore_errors=True)
    font = McFont(assets)
    reg = FontReg(pack)
    L = reg.layout

    # ================= Draft =================
    reg.bitmap('draft_bg', D.draft_bg(font), 'menu', D.BG_Y, x=D.BG_X)
    card_top = D.CARD_Y - D.PAD
    for t in range(8):
        reg.bitmap('card_frame_%d' % t, D.card_front(font, t, 0), 'menu', card_top, x=-D.PAD)
    for t in (8, 9, 10):
        for k, s in enumerate('abcd'):
            reg.bitmap('card_frame_%d_%s' % (t, s), CI.frames(cine, D, font, t, k), 'menu', card_top, x=-D.PAD)
        reg.alias('card_frame_%d' % t, 'card_frame_%d_a' % t)
    for t in (4, 5, 6, 7):
        for k, s in enumerate('abcd'):
            reg.bitmap('card_frame_%d_%s' % (t, s), D.card_front(font, t, k), 'menu', card_top, x=-D.PAD)
    reg.bitmap('card_back', D.card_back(None), 'menu', card_top, x=-D.PAD)
    for t in (3, 4, 5, 6, 7):
        reg.bitmap('card_back_charge_%d' % t, D.card_back(t), 'menu', card_top, x=-D.PAD)
    for t in (8, 9, 10):   # Rückseite verrät noch nichts: die Szene beginnt mit einer gewöhnlichen Karte
        reg.alias('card_back_charge_%d' % t, 'card_back')
    cx_rel, cy = D.CARD_W // 2, D.CARD_Y + D.CARD_H // 2
    for t in (2, 3, 4, 5, 6, 7, 8, 9, 10):
        reg.bitmap('card_burst_%d' % t, D.card_burst(t), 'menu', cy - 50, x=cx_rel - 50)
    reg.bitmap('card_selected', D.card_selected(font), 'menu', card_top, x=-D.PAD)
    reg.bitmap('card_dim', D.card_dim(), 'menu', card_top, x=-D.PAD)
    a = D.badge_active()
    reg.bitmap('badge_active', a, 'menu', D.CARD_Y + D.BADGE_Y, x=(D.CARD_W - a.shape[1] + 1) // 2)
    p = D.badge_passive()
    reg.bitmap('badge_passive', p, 'menu', D.CARD_Y + D.BADGE_Y, x=(D.CARD_W - p.shape[1]) // 2)
    for n in range(1, 7):
        c = D.pips(n, S.RAR_COL[n - 1])
        reg.bitmap('pips_%d' % n, c, 'menu', D.CARD_Y + D.BAND_Y, x=(D.CARD_W - c.shape[1]) // 2)
    for t in (6, 7, 8, 9, 10):
        c = D.pips_special(t)
        reg.bitmap('pips_%d' % (t + 1), c, 'menu', D.CARD_Y + D.BAND_Y, x=(D.CARD_W - c.shape[1]) // 2)
    for t in (4, 5, 6, 7, 8, 9, 10):
        for k, s in enumerate('abcd'):
            q = D.rays_quadrants(t, k)
            names = []
            for qi, (qx, qy) in enumerate(((0, 0), (256, 0), (0, 256), (256, 256))):
                nm = '_rays_%d_%s_q%d' % (t, s, qi)
                reg.bitmap(nm, q[qi], 'menu', cy - 256 + qy, file='rays_%d_%s_%d' % (t, s, qi))
                names.append((qx, nm))
            reg.composite('rays_%d_%s' % (t, s), names, 512, x=cx_rel - 256)
        reg.alias('rays_%d' % t, 'rays_%d_a' % t)
    reg.bitmap('myth_flash', D.myth_flash(), 'menu', D.BG_Y, x=D.BG_X)
    # Verflucht: kriechende Adern + tropfendes Banner
    for k, s in enumerate('abcd'):
        reg.bitmap('curse_flash_%s' % s, D.curse_flash(k), 'menu', D.BG_Y, x=D.BG_X)
    cb = D.curse_banner(font)
    reg.bitmap('curse_banner', cb, 'menu', 70 - cb.shape[0] // 2, x=88 - cb.shape[1] // 2)
    # Secret: Abdunkeln, Prisma-Blitz, Regenbogen-Banner mit Glanz, Funkenregen
    reg.bitmap('secret_black', D.secret_black(), 'menu', D.BG_Y, x=D.BG_X)
    for k in (0, 1):
        reg.bitmap('secret_flash_%d' % k, D.secret_flash(k), 'menu', D.BG_Y, x=D.BG_X)
    for k, s in enumerate('abcd'):
        sb = D.secret_banner(font, k)
        reg.bitmap('secret_banner_%s' % s, sb, 'menu', 66 - sb.shape[0] // 2, x=88 - sb.shape[1] // 2)
        reg.bitmap('secret_sparks_%s' % s, D.secret_sparks(k), 'menu', D.BG_Y, x=D.BG_X)
    mb = D.myth_banner(font)
    reg.bitmap('myth_banner', mb, 'menu', 70 - mb.shape[0] // 2, x=88 - mb.shape[1] // 2)
    # große Animationen (Secret 10 s, Mythisch 7 s, Verflucht 7 s)
    AN.build(reg, font, cb, mb)
    # Göttlich, Glitch, Evolution: durchgehende Vollbild-Szenen
    CI.build(reg, font, cine)
    for k in range(21):
        reg.bitmap('timer_%d' % k, D.timer(k), 'menu', D.TIMER[1], x=D.TIMER[0])
    reg.bitmap('reroll_on', D.reroll(font, True), 'menu', D.REROLL[1], x=D.REROLL[0])
    reg.bitmap('reroll_off', D.reroll(font, False), 'menu', D.REROLL[1], x=D.REROLL[0])
    L.update({
        'card_x': D.CARD_X, 'card_w': D.CARD_W, 'card_y': D.CARD_Y, 'card_h': D.CARD_H,
        'card_glyph_dx': -D.PAD,
        'card_center_x': [x + D.CARD_W // 2 for x in D.CARD_X], 'card_center_y': cy,
        'card_item_slot_row': 1, 'card_item_slot': [1 + 9 * 1 + 3 * i for i in range(3)],
        'card_name_max_width': D.CARD_W - 10,
        'timer_x': D.TIMER[0], 'timer_text_right': D.TIMER[0] - 3, 'timer_steps': 20, 'timer_red_at': 4,
        'reroll_x': D.REROLL[0], 'reroll_slots': [45, 46, 47, 48],
        'draft_status_x': 84, 'draft_status_right': 170,
        'myth_banner_x': 88 - mb.shape[1] // 2,
    })

    # ================= Shop =================
    reg.bitmap('shop_bg', SH.shop_bg(font, assets), 'menu', SH.BG_Y, x=SH.BG_X)
    # Kosmetik-Menü (gleicher Stil wie der Shop)
    CO.build(reg, font)
    for i in range(7):
        reg.bitmap('shop_tab_%d' % i, SH.tab_highlight(i), 'menu', SH.TAB_Y - 1, x=-1)
        reg.bitmap('shop_glow_%d' % i, SH.detail_glow(i), 'menu', SH.BIG_ITEM[1] + 8 - 13, x=SH.BIG_ITEM[0] + 8 - 15)
    for r in range(4):
        reg.bitmap('shop_select_%d' % r, SH.select_frame(), 'menu', SH.GRID_Y[r] - 1, x=-1)
        reg.bitmap('shop_mark_poor_%d' % r, SH.mark_poor(), 'menu', SH.GRID_Y[r] + 1, x=1)
        reg.bitmap('shop_mark_max_%d' % r, SH.mark_max(), 'menu', SH.GRID_Y[r] + 1, x=1)
        reg.bitmap('shop_mark_locked_%d' % r, SH.mark_locked(), 'menu', SH.GRID_Y[r] + 1, x=1)
    reg.alias('shop_select', 'shop_select_0')
    for kind in ('buy', 'upgrade', 'locked', 'poor', 'max'):
        nm = 'shop_buy' if kind == 'buy' else 'shop_buy_' + kind
        reg.bitmap(nm, SH.buy_button(kind), 'menu', SH.BUY[1], x=SH.BUY[0])
    reg.bitmap('shop_sell_on', SH.sell_button(True), 'menu', SH.SELL[1], x=SH.SELL[0])
    reg.bitmap('shop_sell_off', SH.sell_button(False), 'menu', SH.SELL[1], x=SH.SELL[0])
    reg.bitmap('shop_flash_buy', SH.flash('buy'), 'menu', SH.DETAIL[1] - 1, x=SH.DETAIL[0] - 1)
    reg.bitmap('shop_flash_error', SH.flash('error'), 'menu', SH.DETAIL[1] - 1, x=SH.DETAIL[0] - 1)
    L.update({
        'shop_tab_x': SH.TAB_X, 'shop_tab_glyph_dx': -1,
        'shop_grid_x': SH.GRID_X, 'shop_grid_y': SH.GRID_Y, 'shop_select_dx': -1, 'shop_mark_dx': 1,
        'shop_select_glyphs': ['shop_select_%d' % r for r in range(4)],
        'shop_gold_x': SH.GOLD_TEXT_RIGHT, 'shop_gold_align': 'right',
        'shop_detail_x': SH.DETAIL[0] + 2, 'shop_detail_w': SH.DETAIL[2] - 4,
        'shop_detail_center_x': SH.DETAIL[0] + SH.DETAIL[2] // 2,
        'shop_price_center_x': SH.BUY[0] + SH.BUY[2] // 2,
        'shop_big_item_slot': 16,
    })

    # ================= HUD =================
    for t in range(11):
        reg.bitmap('mut_frame_%d' % t, H.mut_frame(t, 0), 'actionbar', H.MUT_TOP, x=0)
    for t in (4, 5, 6, 7, 8, 9, 10):
        for k, s in enumerate('abcd'):
            reg.bitmap('mut_frame_%d_%s' % (t, s), H.mut_frame(t, k), 'actionbar', H.MUT_TOP, x=0)
    for k in range(9):
        reg.bitmap('mut_cd_%d' % k, H.mut_cd(k), 'actionbar', H.MUT_TOP + 1, x=1)
    reg.bitmap('mut_ready', H.mut_ready(), 'actionbar', H.MUT_TOP, x=0)
    for d in ('8', '9'):
        reg.bitmap('mut_key_%s' % d, H.mut_key(d), 'actionbar', H.MUT_TOP - 2, x=H.MUT_W - 5)
    reg.bitmap('boss_flame', H.boss_flame(), 'bossbar', 1)
    # Title (x4): Hintergrund 240x240 Einheiten, Strahlen 128x128 Einheiten (256er-Bild), Seltenheitszeile
    reg.bitmap('_title_backdrop', H.title_backdrop(), 'title', -120, height=240, file='title_backdrop')
    bd_char = reg.glyphs.pop('_title_backdrop')
    reg.glyphs['title_backdrop'] = bd_char
    for t in (4, 5, 6, 7, 8, 9, 10):
        rr = H.title_rarity(font, t)
        rh = rr.shape[0] // 4
        for k, s in enumerate('abcd'):
            reg.bitmap('_tr_%d_%s' % (t, s), H.title_rays(t, k), 'title', -64, height=128, file='title_rays_%d_%s' % (t, s))
            reg.bitmap_wide('_trr_%d_%s' % (t, s), rr, 'title', -rh - 1, height=rh, file='title_rarity_%d' % t)
            parts = [(0, '_bd_%d_%s' % (t, s)), (56, '_tr_%d_%s' % (t, s)), (120 - (rr.shape[1] // 4) // 2, '_trr_%d_%s' % (t, s))]
            reg.glyphs['_bd_%d_%s' % (t, s)] = dict(bd_char)
            reg.composite('title_rays_%d_%s' % (t, s), parts, 240)
        reg.alias('title_rays_%d' % t, 'title_rays_%d_a' % t)
    tk = H.title_kill(font)
    reg.bitmap('title_kill', tk, 'title', -5, height=tk.shape[0] // 4)
    L.update({
        'hud_mut_x0': H.MUT_X0, 'hud_mut_step': H.MUT_STEP, 'hud_mut_w': H.MUT_W, 'hud_mut_h': H.MUT_H,
        'hud_mut_top': H.MUT_TOP, 'hud_icon_dx': H.ICON_DX, 'hud_cd_dx_center': H.MUT_W // 2,
        'hud_key_dx': H.MUT_W - 5, 'hud_cd_dx': 1, 'hud_ref': 'actionbar: x relativ zur Bildschirmmitte, y relativ zu guiHeight',
    })

    # ================= Runden-Start, Rundenende, Matchende, Events =================
    FL.build_flow(reg, font, assets, pack)
    LB.build(pack)
    CD.build(pack, assets)

    # ================= Item-Symbole =================
    mats = IC.mutation_icon_materials(os.path.join(ROOT, 'src', 'main', 'java', 'de', 'marc', 'arena', 'mutation'))
    res = IC.Resolver(assets)
    asc_icon = ascent_for('actionbar', H.ICON_TOP)
    derived = []
    icon_adv = {}
    icon_src = {}
    for m in mats:
        img, direct, desc = res.icon(m)
        alpha = np.asarray(img.convert('RGBA'))[..., 3]
        adv = FontReg.advance_of(alpha, IC.ICON_HEIGHT, 16)
        ch = reg._alloc()
        if direct:
            reg.ref_bitmap(direct, IC.ICON_HEIGHT, asc_icon, [ch])
        else:
            derived.append((ch, img))
        reg.icons[m] = ch
        icon_adv[m] = adv
        icon_src[m] = direct or ('abgeleitet: ' + desc)
    if derived:
        cols = 16
        rows = (len(derived) + cols - 1) // cols
        atlas = Image.new('RGBA', (16 * cols, 16 * rows))
        grid = []
        for r in range(rows):
            line = ''
            for c in range(cols):
                i = r * cols + c
                if i < len(derived):
                    ch, img = derived[i]
                    atlas.alpha_composite(img.convert('RGBA'), (16 * c, 16 * r))
                    line += ch
                else:
                    line += '\0'
            grid.append(line)
        atlas.save(os.path.join(reg.tex_dir, 'icons_derived.png'), optimize=True)
        reg.ref_bitmap('mutationsarena:font/icons_derived.png', IC.ICON_HEIGHT * rows, asc_icon, grid)
        # Achtung: Höhe gilt pro Zelle -> height = ICON_HEIGHT (Zellhöhe = Bildhöhe / Zeilen)
        reg.providers[-1]['height'] = IC.ICON_HEIGHT
    L['icon_advance'] = icon_adv
    L['icon_height'] = IC.ICON_HEIGHT

    # ================= Text-Zeilen (versetzte Alphabete) =================
    lines = [
        ('card_name', 'menu', D.CARD_Y + D.NAME_Y[0], 'normal'),
        ('card_name_2', 'menu', D.CARD_Y + D.NAME_Y[1], 'normal'),
        ('card_name_small', 'menu', D.CARD_Y + D.NAME_SMALL_Y[0], 'small'),
        ('card_name_small_2', 'menu', D.CARD_Y + D.NAME_SMALL_Y[1], 'small'),
        ('draft_status', 'menu', 113, 'normal'),
        ('hud_cd', 'actionbar', H.CD_TOP, 'normal'),
        ('shop_gold', 'menu', SH.GOLD_TEXT_TOP, 'normal'),
        ('shop_title', 'menu', SH.TITLE_Y[0], 'normal'),
        ('shop_title_small', 'menu', SH.TITLE_Y[0] + 1, 'small'),
        ('shop_sub', 'menu', SH.TITLE_Y[1], 'small'),
        ('shop_sub_2', 'menu', SH.TITLE_Y[1] + 5, 'small'),
        ('shop_price', 'menu', SH.PRICE_TOP, 'normal'),
        ('ev_name', 'subtitle', 4, 'normal'),  # Event-Name (kompakt, Untertitelgröße)
        ('ev_sub', 'subtitle', 14, 'small'),   # Event-Beschreibung darunter, halbe Größe
    ]
    sp4 = reg.extra_space(4)
    sp2 = reg.extra_space(2)
    umlaut_img = None
    for name, ctx, top, size in lines:
        chars = [c for c in LINE_CHARS if font.has(c)]
        mp, wd = {' ': sp4 if size == 'normal' else sp2}, {' ': 4 if size == 'normal' else 2}
        by_prov = {}
        for c in chars:
            prov = font.where[c][0]
            by_prov.setdefault(prov['rel'], []).append(c)
            mp[c] = reg._alloc('line')
        asc = ascent_for(ctx, top)
        for prov in font.providers:
            want = set(by_prov.get(prov['rel'], []))
            if not want:
                continue
            if size == 'normal':
                grid = [''.join(mp[c] if c in want else '\0' for c in row) for row in prov['rows']]
                reg.ref_bitmap(prov['file'], prov['height'], asc + (prov['ascent'] - 7), grid)
                for c in want:
                    wd[c] = font.advance(c)
            elif prov['ch'] == 8:
                grid = [''.join(mp[c] if c in want else '\0' for c in row) for row in prov['rows']]
                reg.ref_bitmap(prov['file'], prov['height'] // 2, asc + (prov['ascent'] - 7) // 2, grid)
                for c in want:
                    wd[c] = font.advance(c, scale_height=lambda p: p['height'] / 2)
            else:
                # Akzent-Bitmap (12er-Zellen, 3 Zeilen über ASCII-Oberkante): abgeleitete Kopie mit 4 Zeilen
                # darüber, damit die halbe Größe pixelgenau auf der Grundlinie sitzt.
                wl = sorted(want)
                if umlaut_img is None or umlaut_img[0] != wl:
                    cw = prov['cw']
                    img = Image.new('RGBA', (cw * len(wl), 12))
                    for i, c in enumerate(wl):
                        cell = Image.fromarray(font.cell(c))
                        img.alpha_composite(cell.crop((0, 0, cw, 11)), (i * cw, 1))
                    img.save(os.path.join(reg.tex_dir, 'accented_small.png'), optimize=True)
                    umlaut_img = (wl, img)
                reg.ref_bitmap('mutationsarena:font/accented_small.png', 6, asc + 2, [''.join(mp[c] for c in wl)])
                for c in wl:
                    wd[c] = int(0.5 + font.actual_width(c) * 0.5) + 1
        reg.lines[name] = {'map': mp, 'width': wd, 'default_width': 6 if size == 'normal' else 3,
                           'top': top, 'ctx': ctx, 'size': size}
    # Vanilla-Zeile (Menütitel-Zeile, unverändert) zum Messen
    reg.lines['title'] = {'map': {c: c for c in LINE_CHARS + ' ' if font.has(c)},
                          'width': {c: font.advance(c) for c in LINE_CHARS + ' ' if font.has(c)},
                          'default_width': 6, 'top': 6, 'ctx': 'menu', 'size': 'vanilla'}

    # ================= Schrift-Datei =================
    fdir = os.path.join(pack, 'assets', 'minecraft', 'font')
    os.makedirs(fdir, exist_ok=True)
    with open(os.path.join(fdir, 'default.json'), 'w', encoding='utf-8') as f:
        json.dump({'providers': reg.providers}, f, ensure_ascii=True, indent=1)
        f.write('\n')

    other_assets(pack, assets, font)
    FL.models(pack, assets, font)
    FL.dark_skin(pack, assets)

    table = {
        'format': 1,
        'pack_format': list(PACK_FORMAT),
        'space': reg.space,
        'glyphs': {k: v for k, v in sorted(reg.glyphs.items()) if not k.startswith('_')},
        'lines': reg.lines,
        'icons': reg.icons,
        'layout': L,
        'icon_source': icon_src,
    }
    os.makedirs(os.path.dirname(out_json), exist_ok=True)
    with open(out_json, 'w', encoding='utf-8') as f:
        json.dump(table, f, ensure_ascii=True, indent=1, sort_keys=False)
        f.write('\n')
    print('Glyphen:', len(table['glyphs']), 'Zeilen:', len(reg.lines), 'Symbole:', len(reg.icons),
          'Provider:', len(reg.providers))


# ---------------------------------------------------------------------------------------------------
def tooltip_style(tier=None, shop=False):
    """Hintergrund (nine-slice 100x100, Rand 9) + Rahmen (100x100, Rand 10, stretch_inner) wie Vanilla-Aufbau."""
    col = hexc('#FFB13B') if shop else S.RAR_COL[tier]
    W = 100
    bg = px.canvas(W, W)
    fillc = hexc('#120E18', 0.95)
    px.rect(bg, 8, 8, W - 16, W - 16, fillc)
    px.chamfer(bg, 8, 8, W - 16, W - 16, 1)
    grand = shop or tier >= 4
    if grand:
        # Leuchten im (sonst leeren) Außenrand
        g = px.glow_around(W, W, (8, 8, W - 16, W - 16), col, 7, 0.55 if tier is not None and tier >= 5 else 0.42, 4)
        px.over(bg, g)
        px.rect(bg, 8, 8, W - 16, W - 16, fillc)
        px.chamfer(bg, 8, 8, W - 16, W - 16, 1)
    fr = px.canvas(W, W)
    hi = px.mix(col, hexc('#FFFFFF'), 0.25)
    lo = px.mix(col, hexc('#000000'), 0.45)
    # Außenlinie (Position 9), senkrechter Verlauf hell -> dunkel
    for y in range(9, W - 9):
        t = (y - 9) / (W - 19)
        cc = px.mix(hi, lo, t)
        px.fill(fr, 9, y, 1, 1, cc)
        px.fill(fr, W - 10, y, 1, 1, cc)
    px.rect(fr, 10, 9, W - 20, 1, hi)
    px.rect(fr, 10, W - 10, W - 20, 1, lo)
    if tier is not None and tier >= 2 or shop:
        inner = (col[0], col[1], col[2], 0.28)
        px.outline(fr, 10, 10, W - 20, W - 20, inner)
    if grand:
        # Eckverzierung: kleine Raute in jeder Ecke
        orn = ['..#..', '.#o#.', '#ooo#', '.#o#.', '..#..']
        for (x, y) in ((7, 7), (W - 12, 7), (7, W - 12), (W - 12, W - 12)):
            px.sprite(fr, x, y, orn, {'#': hi, 'o': hexc('#FFF3C4') if (shop or tier == 4) else hexc('#D6FF9A') if tier == 6 else hexc('#FFFFFF') if tier == 7 else hexc('#FFE2A8')})
    return bg, fr


def other_assets(pack, assets, font):
    mc = os.path.join(pack, 'assets', 'minecraft')
    ma = os.path.join(pack, 'assets', 'mutationsarena')
    # Hungerleiste ausblenden (transparente 9x9-Sprites)
    hud = os.path.join(mc, 'textures', 'gui', 'sprites', 'hud')
    os.makedirs(hud, exist_ok=True)
    for n in ('food_empty', 'food_half', 'food_full', 'food_empty_hunger', 'food_half_hunger', 'food_full_hunger'):
        px.save(px.canvas(9, 9), os.path.join(hud, n + '.png'))
    # Feuerring-Bossbar (BarColor.RED)
    bb = os.path.join(mc, 'textures', 'gui', 'sprites', 'boss_bar')
    os.makedirs(bb, exist_ok=True)
    for n, prog in (('red_background', False), ('red_progress', True)):
        px.save(H.boss_bar(prog), os.path.join(bb, n + '.png'))
        with open(os.path.join(bb, n + '.png.mcmeta'), 'w', encoding='utf-8') as f:
            # 26.3: Bildgröße pro Animationsbild angeben (sonst Fehlertextur)
            json.dump({'animation': {'frametime': 2, 'width': 182, 'height': 5}}, f, indent=2)
            f.write('\n')
    # Tooltip-Stile
    tt = os.path.join(ma, 'textures', 'gui', 'sprites', 'tooltip')
    os.makedirs(tt, exist_ok=True)
    styles = [('rarity_%d' % t, t, False) for t in range(11)] + [('shop', None, True)]
    for name, t, shop in styles:
        bg, fr = tooltip_style(t, shop)
        px.save(bg, os.path.join(tt, name + '_background.png'))
        px.save(fr, os.path.join(tt, name + '_frame.png'))
        with open(os.path.join(tt, name + '_background.png.mcmeta'), 'w', encoding='utf-8') as f:
            json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': 100, 'height': 100, 'border': 9}}}, f, indent=2)
            f.write('\n')
        with open(os.path.join(tt, name + '_frame.png.mcmeta'), 'w', encoding='utf-8') as f:
            json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': 100, 'height': 100, 'border': 10,
                                           'stretch_inner': True}}}, f, indent=2)
            f.write('\n')
    # Beschriftung „Inventar“ in Kisten-Menüs ausblenden (läge sonst über den Vollbild-Szenen)
    lang = os.path.join(mc, 'lang')
    os.makedirs(lang, exist_ok=True)
    for code in ('de_de', 'de_at', 'de_ch', 'en_us', 'en_gb'):
        with open(os.path.join(lang, code + '.json'), 'w', encoding='utf-8') as f:
            json.dump({'container.inventory': ''}, f)
            f.write('\n')
    # Maus über einem Feld: feiner Rahmen statt weißer Fläche
    hl = os.path.join(mc, 'textures', 'gui', 'sprites', 'container')
    os.makedirs(hl, exist_ok=True)
    c = px.canvas(24, 24)
    px.save(c, os.path.join(hl, 'slot_highlight_back.png'))
    # kein Rahmen beim Darüberfahren: Karten und Waren sollen glatt bleiben (der Tooltip zeigt, wo man ist)
    px.save(c, os.path.join(hl, 'slot_highlight_front.png'))
    # Unsichtbares Klick-Item
    items = os.path.join(ma, 'items')
    os.makedirs(items, exist_ok=True)
    with open(os.path.join(items, 'leer.json'), 'w', encoding='utf-8') as f:
        json.dump({'model': {'type': 'minecraft:empty'}}, f, indent=2)
        f.write('\n')
    # pack.mcmeta + pack.png
    with open(os.path.join(pack, 'pack.mcmeta'), 'w', encoding='utf-8') as f:
        json.dump({'pack': {'description': 'MutationsArena', 'min_format': list(PACK_FORMAT),
                            'max_format': list(PACK_FORMAT)}}, f, indent=2, ensure_ascii=False)
        f.write('\n')
    icon = px.canvas(64, 64)
    S.panel(icon, 0, 0, 64, 64)
    card = D.card_front(font, 4, 0)
    small = px.to_image(card).crop((3, 3, 53, 97)).resize((25, 47), Image.NEAREST)
    big = px.from_image(small)
    px.over(icon, big, 20, 9)
    px.save(icon, os.path.join(pack, 'pack.png'))


if __name__ == '__main__':
    build(sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4])
