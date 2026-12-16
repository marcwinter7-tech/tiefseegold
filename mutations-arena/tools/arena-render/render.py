#!/usr/bin/env python3
"""
Isometrischer Offline-Renderer für MutationsArena-Arenen.

Liest die vom Java-Exporter (RenderExport) geschriebenen Blocklisten und rendert sie mit den
echten Minecraft-Texturen (Blockmodelle aus dem Client-Jar: blockstates/ + models/ + textures/).

Aufruf:  python3 -I render.py <assets-dir> <blocks.txt> <out.png> [--debug]
  <assets-dir> = Verzeichnis, das assets/minecraft/... enthält (aus dem Client-Jar entpackt)
"""
import json
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFont

ASSETS = None
WATER_ALPHA = 0.72
MC = None

# --------------------------------------------------------------------------- Biome-Farben
BIOMES = {
    # grass, foliage, water
    "plains": (0x91BD59, 0x77AB2F, 0x3F76E4),
    "the_end": (0x8EB971, 0x71A74D, 0x3F76E4),
    "desert": (0xBFB755, 0xAEA42A, 0x3F76E4),
    "beach": (0x91BD59, 0x77AB2F, 0x3F76E4),
    "pale_garden": (0x778272, 0x878D76, 0x76889D),
    "old_growth_spruce_taiga": (0x86B87F, 0x68A55F, 0x3F76E4),
    "cherry_grove": (0xB6DB61, 0xB6DB61, 0x5DB7EF),
    "meadow": (0x83BB6D, 0x63A948, 0x0E4ECF),
    "snowy_plains": (0x80B497, 0x60A17B, 0x3F76E4),
    "ice_spikes": (0x80B497, 0x60A17B, 0x3F76E4),
    "snowy_taiga": (0x80B497, 0x60A17B, 0x3D57D6),
    "frozen_peaks": (0x80B497, 0x60A17B, 0x3F76E4),
    "warm_ocean": (0x8EB971, 0x71A74D, 0x43D5EE),
    "lukewarm_ocean": (0x8EB971, 0x71A74D, 0x45ADF2),
    "lush_caves": (0x8EB971, 0x71A74D, 0x3F76E4),
    "mushroom_fields": (0x55C93F, 0x2BBB0F, 0x3F76E4),
    "basalt_deltas": (0xBFB755, 0xAEA42A, 0x3F76E4),
    "nether_wastes": (0xBFB755, 0xAEA42A, 0x3F76E4),
    "dark_forest": (0x507A32, 0x59AE30, 0x3F76E4),
    "forest": (0x79C05A, 0x59AE30, 0x3F76E4),
    "flower_forest": (0x79C05A, 0x59AE30, 0x3F76E4),
    "savanna": (0xBFB755, 0xAEA42A, 0x3F76E4),
    "jungle": (0x59C93C, 0x30BB0B, 0x3F76E4),
    "windswept_hills": (0x8AB689, 0x6DA36B, 0x3F76E4),
    "deep_dark": (0x91BD59, 0x77AB2F, 0x3F76E4),
    "dripstone_caves": (0x91BD59, 0x77AB2F, 0x3F76E4),
    "badlands": (0x90814D, 0x9E814D, 0x3F76E4),
}

EMISSIVE = {
    "lava", "glowstone", "sea_lantern", "shroomlight", "lantern", "soul_lantern", "torch", "wall_torch",
    "soul_torch", "soul_wall_torch", "fire", "soul_fire", "magma_block", "jack_o_lantern", "end_rod",
    "ochre_froglight", "verdant_froglight", "pearlescent_froglight", "glow_lichen", "campfire",
    "soul_campfire", "beacon", "crying_obsidian", "sea_pickle", "conduit", "redstone_lamp", "copper_lantern",
    "amethyst_cluster", "large_amethyst_bud", "copper_torch", "copper_wall_torch", "light",
}

DEFAULTS = {"shape": "straight", "half": "bottom", "type": "bottom", "axis": "y", "facing": "north",
            "hanging": "false", "lit": "true", "snowy": "false", "age": "0", "layers": "1", "waterlogged": "false",
            "up": "true", "north": "none", "east": "none", "south": "none", "west": "none", "attachment": "floor",
            "face": "floor", "powered": "false", "open": "false", "hinge": "left", "level": "0", "candles": "1",
            "thickness": "tip", "vertical_direction": "up", "berries": "false", "pickles": "1", "distance": "7",
            "persistent": "true", "rotation": "0", "tilt": "none", "orientation": "north_up", "segment_amount": "1",
            "flower_amount": "1", "bottom": "false", "drag": "true", "in_wall": "false", "leaves": "none",
            "stage": "0", "hatch": "0", "eggs": "1", "moisture": "0", "power": "0", "note": "0", "unstable": "false"}


def parse_state(s):
    if s.startswith("minecraft:"):
        s = s[10:]
    if "[" in s:
        name, rest = s.split("[", 1)
        props = dict(kv.split("=", 1) for kv in rest[:-1].split(",") if kv)
    else:
        name, props = s, {}
    return name, props


def load_json(rel):
    p = os.path.join(MC, rel)
    if not os.path.isfile(p):
        return None
    with open(p, "r", encoding="utf-8") as f:
        return json.load(f)


_model_cache = {}


def resolve_model(ref):
    ref = ref.replace("minecraft:", "")
    if ref in _model_cache:
        return _model_cache[ref]
    textures, elements = {}, None
    chain = []
    cur = ref
    while cur:
        if cur.startswith("builtin/"):
            chain.append({"builtin": cur})
            break
        m = load_json("models/" + cur + ".json")
        if m is None:
            break
        chain.append(m)
        cur = m.get("parent", "").replace("minecraft:", "") or None
    for m in reversed(chain):
        textures.update(m.get("textures", {}))
        if "elements" in m:
            elements = m["elements"]
    res = (textures, elements)
    _model_cache[ref] = res
    return res


def resolve_tex(textures, ref, depth=0):
    if ref is None or depth > 10:
        return None
    if ref.startswith("#"):
        return resolve_tex(textures, textures.get(ref[1:]), depth + 1)
    return ref.replace("minecraft:", "")


def match_when(when, props):
    if "OR" in when:
        return any(match_when(w, props) for w in when["OR"])
    if "AND" in when:
        return all(match_when(w, props) for w in when["AND"])
    for k, v in when.items():
        val = props.get(k, DEFAULTS.get(k, "false"))
        if val not in str(v).split("|"):
            return False
    return True


def pick_models(name, props):
    if name.endswith("mushroom_block") or name == "mushroom_stem":
        props = dict(props)
        for k in ("north", "south", "east", "west", "up", "down"):
            props.setdefault(k, "true")
    bs = load_json("blockstates/" + name + ".json")
    if bs is None:
        return []
    out = []
    if "variants" in bs:
        best, best_score = None, -1
        for key, val in bs["variants"].items():
            score, ok = 0, True
            if key:
                for kv in key.split(","):
                    k, v = kv.split("=", 1)
                    if k in props:
                        if props[k] != v:
                            ok = False
                            break
                        score += 2
                    elif DEFAULTS.get(k) == v:
                        score += 1
            if ok and score > best_score:
                best, best_score = val, score
        if best is not None:
            out.append(best[0] if isinstance(best, list) else best)
    else:
        for part in bs.get("multipart", []):
            if "when" not in part or match_when(part["when"], props):
                a = part["apply"]
                out.append(a[0] if isinstance(a, list) else a)
    return out


# --------------------------------------------------------------------------- Texturen
_tex_cache = {}


def load_tex(path, leaves=False):
    key = (path, leaves)
    if key in _tex_cache:
        return _tex_cache[key]
    p = os.path.join(MC, "textures", path + ".png")
    if not os.path.isfile(p):
        img = Image.new("RGBA", (16, 16), (255, 0, 255, 255))
    else:
        img = Image.open(p).convert("RGBA")
        w, h = img.size
        if h > w:  # animiert: erstes Bild
            img = img.crop((0, 0, w, w))
        if w != 16:
            img = img.resize((16, 16), Image.NEAREST)
    if leaves:
        # Blätter undurchsichtig darstellen ("schnelle Grafik"): Löcher mit dunkler Durchschnittsfarbe füllen
        px = [p for p in img.convert('RGBA').get_flattened_data() if p[3] > 0] if hasattr(img, 'get_flattened_data') else [p for p in img.getdata() if p[3] > 0]
        if px:
            avg = tuple(int(sum(c[i] for c in px) / len(px) * 0.55) for i in range(3))
            bg = Image.new("RGBA", img.size, avg + (255,))
            bg.alpha_composite(img)
            img = bg
    _tex_cache[key] = img
    return img


def tint_img(img, rgb):
    r, g, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
    ch = img.split()
    return Image.merge("RGBA", (ch[0].point(lambda v: v * r // 255), ch[1].point(lambda v: v * g // 255),
                                ch[2].point(lambda v: v * b // 255), ch[3]))


def shade_img(img, f, alpha=None):
    if f >= 0.999 and alpha is None:
        return img
    ch = img.split()
    a = ch[3] if alpha is None else ch[3].point(lambda v: int(v * alpha))
    return Image.merge("RGBA", (ch[0].point(lambda v: int(v * f)), ch[1].point(lambda v: int(v * f)),
                                ch[2].point(lambda v: int(v * f)), a))


# --------------------------------------------------------------------------- Geometrie
FACE_N = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0),
          "west": (-1, 0, 0)}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}


def face_points(face, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    # liefert P(s,t)-Funktion-Eckpunkte: (P00, P10, P01)
    if face == "north":
        return (x1, y1, z0), (x0, y1, z0), (x1, y0, z0)
    if face == "south":
        return (x0, y1, z1), (x1, y1, z1), (x0, y0, z1)
    if face == "east":
        return (x1, y1, z1), (x1, y1, z0), (x1, y0, z1)
    if face == "west":
        return (x0, y1, z0), (x0, y1, z1), (x0, y0, z0)
    if face == "up":
        return (x0, y1, z0), (x1, y1, z0), (x0, y1, z1)
    # down
    return (x0, y0, z1), (x1, y0, z1), (x0, y0, z0)


def default_uv(face, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if face in ("up", "down"):
        return [x0, z0, x1, z1] if face == "up" else [x0, 16 - z1, x1, 16 - z0]
    if face == "north":
        return [16 - x1, 16 - y1, 16 - x0, 16 - y0]
    if face == "south":
        return [x0, 16 - y1, x1, 16 - y0]
    if face == "east":
        return [16 - z1, 16 - y1, 16 - z0, 16 - y0]
    return [z0, 16 - y1, z1, 16 - y0]


def rot_point(p, axis, angle, origin):
    a = math.radians(angle)
    c, s = math.cos(a), math.sin(a)
    x, y, z = p[0] - origin[0], p[1] - origin[1], p[2] - origin[2]
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def variant_rot(p, xr, yr):
    # Blockstate-Rotation: erst x, dann y (beide im Uhrzeigersinn in 90°-Schritten), um (8,8,8)
    x, y, z = p
    for _ in range((xr // 90) % 4):
        y, z = z, 16 - y  # Oberseite -> Norden (wie Minecraft)
    for _ in range((yr // 90) % 4):
        x, z = 16 - z, x
    return (x, y, z)


def rot_dir(d, xr, yr):
    v = FACE_N[d]
    p = variant_rot((8 + v[0], 8 + v[1], 8 + v[2]), xr, yr)
    v2 = (round(p[0] - 8), round(p[1] - 8), round(p[2] - 8))
    for k, n in FACE_N.items():
        if n == v2:
            return k
    return d


# --------------------------------------------------------------------------- Blockmodell -> Flächen
_faces_cache = {}

SPECIAL_BOX = {  # Blockobjekte ohne Modell-Elemente: (from, to, textur)
    "chest": ((1, 0, 1), (15, 14, 15), "block/oak_planks"),
    "trapped_chest": ((1, 0, 1), (15, 14, 15), "block/oak_planks"),
    "ender_chest": ((1, 0, 1), (15, 14, 15), "block/obsidian"),
    "decorated_pot": ((1, 0, 1), (15, 16, 15), "block/terracotta"),
    "conduit": ((5, 5, 5), (11, 11, 11), "block/prismarine"),
    "bell": ((4, 4, 4), (12, 13, 12), "block/gold_block"),
    "skeleton_skull": ((4, 0, 4), (12, 8, 12), "block/bone_block_side"),
    "wither_skeleton_skull": ((4, 0, 4), (12, 8, 12), "block/blackstone"),
    "player_head": ((4, 0, 4), (12, 8, 12), "block/brown_wool"),
}


def block_faces(state, biome):
    """Liste von Flächen: (P00,P10,P01 in Blockkoordinaten 0..1, Bild, Normale, cullface, emissive)."""
    if state in _faces_cache:
        return _faces_cache[state]
    name, props = parse_state(state)
    faces = []
    emis = name in EMISSIVE or (name.endswith("candle") and props.get("lit") == "true") or "froglight" in name
    gcol, fcol, wcol = BIOMES.get(biome, BIOMES["plains"])
    leaves = name.endswith("_leaves")

    def tint_for():
        if name in ("grass_block", "short_grass", "tall_grass", "fern", "large_fern", "sugar_cane", "potted_fern", "bush"):
            return gcol
        if name in ("birch_leaves",):
            return 0x80A755
        if name in ("spruce_leaves",):
            return 0x619961
        if name in ("lily_pad",):
            return 0x208030
        if name in ("oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "vine"):
            return fcol
        if name in ("water", "bubble_column", "water_cauldron"):
            return wcol
        if name in ("leaf_litter",):
            return 0xA07A3A
        if name in ("pink_petals", "wildflowers"):
            return gcol
        return 0xFFFFFF

    if name in ("water", "bubble_column", "lava"):
        tex = load_tex("block/water_still" if name != "lava" else "block/lava_still")
        img = tint_img(tex, tint_for()) if name != "lava" else tex
        lvl = props.get("level", "0")
        top = 14 / 16 if lvl == "0" else 1.0
        for fn in FACE_N:
            p00, p10, p01 = face_points(fn, (0, 0, 0), (1, top if fn != "down" else 0, 1))
            alpha = WATER_ALPHA if name != "lava" else None
            faces.append((p00, p10, p01, shade_img(img, 1.0 if name == "lava" else SHADE[fn], alpha), FACE_N[fn],
                          fn, name == "lava", True))
        _faces_cache[state] = faces
        return faces

    if name.endswith("_wall_banner") or name.endswith("_banner"):
        color = name.replace("_wall_banner", "").replace("_banner", "")
        tex = load_tex("block/" + color + "_wool")
        f = props.get("facing", "north")
        wall = name.endswith("_wall_banner")
        if wall:
            # Stoffbahn an der Wand (Rückseite = facing-Gegenrichtung), 2 Blöcke hoch nach unten
            boxes = [((1, -16, 14.5), (15, 14, 15.5))]
            yrot = {"south": 0, "west": 90, "north": 180, "east": 270}[f]
        else:
            boxes = [((7.5, 0, 7.5), (8.5, 28, 8.5)), ((1, 4, 7), (15, 28, 8))]
            yrot = int(props.get("rotation", "0")) // 4 * 90
        for (fr, to) in boxes:
            for fn in FACE_N:
                p = face_points(fn, fr, to)
                p = [variant_rot(q, 0, yrot) for q in p]
                p = [(q[0] / 16, q[1] / 16, q[2] / 16) for q in p]
                nd = rot_dir(fn, 0, yrot)
                faces.append((p[0], p[1], p[2], shade_img(tex, SHADE[nd]), FACE_N[nd], None, False, False))
        _faces_cache[state] = faces
        return faces

    if name in SPECIAL_BOX:
        fr, to, tp = SPECIAL_BOX[name]
        tex = load_tex(tp)
        for fn in FACE_N:
            p = face_points(fn, fr, to)
            p = [(q[0] / 16, q[1] / 16, q[2] / 16) for q in p]
            faces.append((p[0], p[1], p[2], shade_img(tex, SHADE[fn]), FACE_N[fn], None, emis, False))
        _faces_cache[state] = faces
        return faces

    tint = tint_for()
    for mv in pick_models(name, props):
        textures, elements = resolve_model(mv["model"])
        if not elements:
            continue
        xr, yr = mv.get("x", 0), mv.get("y", 0)
        for el in elements:
            fr, to = el["from"], el["to"]
            rot = el.get("rotation")
            for fn, fd in el.get("faces", {}).items():
                tp = resolve_tex(textures, fd.get("texture"))
                if tp is None:
                    continue
                tex = load_tex(tp, leaves)
                uv = fd.get("uv") or default_uv(fn, fr, to)
                u0, v0, u1, v1 = uv
                crop = tex.crop((int(min(u0, u1)), int(min(v0, v1)), max(int(max(u0, u1)), int(min(u0, u1)) + 1),
                                 max(int(max(v0, v1)), int(min(v0, v1)) + 1)))
                if u1 < u0:
                    crop = crop.transpose(Image.FLIP_LEFT_RIGHT)
                if v1 < v0:
                    crop = crop.transpose(Image.FLIP_TOP_BOTTOM)
                fr_rot = fd.get("rotation", 0)
                if fr_rot:
                    crop = crop.rotate(-fr_rot, expand=True)
                if "tintindex" in fd and tint != 0xFFFFFF:
                    crop = tint_img(crop, tint)
                pts = face_points(fn, fr, to)
                if rot:
                    pts = [rot_point(q, rot["axis"], rot["angle"], rot["origin"]) for q in pts]
                pts = [variant_rot(q, xr, yr) for q in pts]
                pts = [(q[0] / 16, q[1] / 16, q[2] / 16) for q in pts]
                nd = rot_dir(fn, xr, yr)
                cull = fd.get("cullface")
                cull = rot_dir(cull, xr, yr) if cull else None
                thin = min(abs(to[0] - fr[0]), abs(to[1] - fr[1]), abs(to[2] - fr[2])) < 0.01
                shade = 1.0 if emis else SHADE[nd]
                if rot and not thin:
                    shade = 1.0 if emis else 0.85
                faces.append((pts[0], pts[1], pts[2], shade_img(crop, shade), FACE_N[nd], cull, emis, thin))
    _faces_cache[state] = faces
    return faces


_occ_cache = {}


def is_occluder(state):
    """Voller, undurchsichtiger Würfel (verdeckt Nachbarflächen)."""
    if state in _occ_cache:
        return _occ_cache[state]
    name, props = parse_state(state)
    res = False
    if name.endswith("_leaves"):
        res = True
    elif name in ("water", "lava", "bubble_column") or "glass" in name or name in ("ice", "barrier", "slime_block",
                                                                                     "honey_block", "spawner"):
        res = False
    else:
        ms = pick_models(name, props)
        if len(ms) == 1:
            tx, els = resolve_model(ms[0]["model"])
            if els and len(els) == 1 and els[0]["from"] == [0, 0, 0] and els[0]["to"] == [16, 16, 16] \
                    and len(els[0].get("faces", {})) == 6:
                res = True
                for fd in els[0]["faces"].values():
                    tp = resolve_tex(tx, fd.get("texture"))
                    if tp is None:
                        res = False
                        break
                    t = load_tex(tp)
                    if t.getextrema()[3][0] < 250:
                        res = False
                        break
    _occ_cache[state] = res
    return res


def same_family(a, b):
    na, nb = parse_state(a)[0], parse_state(b)[0]
    if na in ("water", "bubble_column") and nb in ("water", "bubble_column"):
        return True
    return na == nb and ("glass" in na or na in ("ice", "lava", "slime_block", "honey_block"))


# --------------------------------------------------------------------------- Rendern
DIRV = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0),
        "west": (-1, 0, 0)}


def render(blocks, biome, A, B, C, azimuth, sky, title=None, subtitle=None, markers=None, shadow=True, cut=None):
    # Azimut-Drehung (0..3, 90°-Schritte) der Welt um die y-Achse
    def rw(x, z):
        for _ in range(azimuth):
            x, z = -z, x
        return x, z

    if cut is not None:
        # Schnittansicht: Kulisse im vorderen Bereich (zur Kamera hin) oberhalb des Bodens weglassen
        rad, ymin = cut
        kept = {}
        for (x, y, z), st in blocks.items():
            X, Z = rw(x, z)
            if x * x + z * z > rad * rad and (X + Z) > rad * 0.35 and y > ymin:
                continue
            kept[(x, y, z)] = st
        blocks = kept

    def rwf(x, z):
        for _ in range(azimuth):
            x, z = -z, x
        return x, z

    view = (1.0, 2.0 * B / C, 1.0)
    vl = math.sqrt(sum(v * v for v in view))
    view = tuple(v / vl for v in view)

    def proj(x, y, z):
        return (x * A - z * A, x * B + z * B - y * C)

    # Bildgrenzen
    xs, ys = [], []
    for (x, y, z) in blocks:
        X, Z = rw(x, z)
        for dx in (0, 1):
            for dz in (0, 1):
                for dy in (0, 1):
                    u, v = proj(X + dx, y + dy, Z + dz)
                    xs.append(u)
                    ys.append(v)
    minx, maxx, miny, maxy = min(xs), max(xs), min(ys), max(ys)
    pad = 30
    top_pad = 90 if title else pad
    W, H = int(maxx - minx) + 2 * pad, int(maxy - miny) + pad + top_pad
    ox, oy = -minx + pad, -miny + top_pad
    img = Image.new("RGBA", (W, H))
    # Himmel
    t, b = sky
    g = ImageDraw.Draw(img)
    for yy in range(H):
        f = yy / max(1, H - 1)
        col = tuple(int(((t >> s) & 255) * (1 - f) + ((b >> s) & 255) * f) for s in (16, 8, 0))
        g.line([(0, yy), (W, yy)], fill=col + (255,))

    occ = {}
    for p, s in blocks.items():
        occ[p] = is_occluder(s)

    # Schatten: Block hat einen undurchsichtigen Block irgendwo über sich
    col_top = {}
    if shadow:
        for (x, y, z), o in occ.items():
            if o:
                k = (x, z)
                if k not in col_top or col_top[k] < y:
                    col_top[k] = y

    # Sprite-Cache pro (Zustand, Schattenstufe)
    sprite_cache = {}

    def sprites_for(state, shade):
        key = (state, shade)
        if key in sprite_cache:
            return sprite_cache[key]
        out = []
        for (p00, p10, p01, tex, n, cull, emis, thin) in block_faces(state, biome):
            # Drehen (Azimut) um Blockmitte
            def tr(p):
                X, Z = rwf(p[0] - 0.5, p[2] - 0.5)
                return (X + 0.5, p[1], Z + 0.5)
            q00, q10, q01 = tr(p00), tr(p10), tr(p01)
            nx, nz = rwf(n[0], n[2])
            nn = (nx, n[1], nz)
            dot = nn[0] * view[0] + nn[1] * view[1] + nn[2] * view[2]
            if dot <= 1e-6 and not thin:
                continue
            s00, s10, s01 = proj(*q00), proj(*q10), proj(*q01)
            s11 = (s10[0] + s01[0] - s00[0], s10[1] + s01[1] - s00[1])
            ax, ay = s10[0] - s00[0], s10[1] - s00[1]
            bx, by = s01[0] - s00[0], s01[1] - s00[1]
            det = ax * by - ay * bx
            if abs(det) < 0.5:
                continue
            tw, th = tex.size
            pxs = [s00[0], s10[0], s01[0], s11[0]]
            pys = [s00[1], s10[1], s01[1], s11[1]]
            bx0, by0 = math.floor(min(pxs)) - 1, math.floor(min(pys)) - 1
            bw, bh = math.ceil(max(pxs)) - bx0 + 2, math.ceil(max(pys)) - by0 + 2
            # inverse Abbildung: Bildschirm (X,Y) -> Textur (u,v)
            ia, ib = by / det, -bx / det
            ic, idd = -ay / det, ax / det
            # u = tw * (ia*(X-s00x) + ib*(Y-s00y)), v = th * (ic*(X-s00x) + idd*(Y-s00y))
            X0, Y0 = s00[0] - bx0, s00[1] - by0
            coeffs = (tw * ia, tw * ib, -tw * (ia * X0 + ib * Y0) + 0.0,
                      th * ic, th * idd, -th * (ic * X0 + idd * Y0) + 0.0)
            f = 1.0 if emis else shade
            src = shade_img(tex, f) if f < 0.999 else tex
            # Rand um 1 px erweitern (gegen Nähte)
            padded = Image.new("RGBA", (tw + 2, th + 2))
            padded.paste(src.resize((tw, th)), (1, 1))
            padded.paste(src.crop((0, 0, tw, 1)), (1, 0))
            padded.paste(src.crop((0, th - 1, tw, th)), (1, th + 1))
            padded.paste(padded.crop((1, 0, 2, th + 2)), (0, 0))
            padded.paste(padded.crop((tw, 0, tw + 1, th + 2)), (tw + 1, 0))
            c2 = (coeffs[0], coeffs[1], coeffs[2] + 1, coeffs[3], coeffs[4], coeffs[5] + 1)
            spr = padded.transform((bw, bh), Image.AFFINE, c2, resample=Image.NEAREST)
            mask = Image.new("L", (bw, bh), 0)
            cx, cy = sum(pxs) / 4, sum(pys) / 4
            poly = []
            for (px, py) in ((s00[0], s00[1]), (s10[0], s10[1]), (s11[0], s11[1]), (s01[0], s01[1])):
                dx, dy = px - cx, py - cy
                ln = math.hypot(dx, dy) or 1
                poly.append((px - bx0 + dx / ln * 0.6, py - by0 + dy / ln * 0.6))
            ImageDraw.Draw(mask).polygon(poly, fill=255)
            a = spr.split()[3]
            spr.putalpha(ImageChops.multiply(a, mask))
            fc = ((p00[0] + p10[0] + p01[0]) / 3, (p00[1] + p10[1] + p01[1]) / 3, (p00[2] + p10[2] + p01[2]) / 3)
            fct = tr(fc)
            depth = fct[0] * view[0] + fct[1] * view[1] + fct[2] * view[2]
            out.append((spr, bx0, by0, cull, depth))
        out.sort(key=lambda e: e[4])
        sprite_cache[key] = out
        return out

    # Zeichenreihenfolge: von hinten nach vorne
    order = []
    for (x, y, z), s in blocks.items():
        X, Z = rw(x, z)
        d = (X + 0.5) * view[0] + (y + 0.5) * view[1] + (Z + 0.5) * view[2]
        order.append((d, x, y, z, X, Z, s))
    order.sort()
    for (d, x, y, z, X, Z, s) in order:
        shade = 1.0
        if shadow:
            ct = col_top.get((x, z))
            if ct is not None and ct > y:
                shade = 0.62
            else:
                # schräger Schatten (Sonne von hinten-links)
                for k in range(1, 9):
                    if occ.get((x - k, y + k, z - k // 2)):
                        shade = 0.72
                        break
        sx, sy = proj(X, y, Z)
        bxp, byp = int(round(sx + ox)), int(round(sy + oy))
        for (spr, bx0, by0, cull, depth) in sprites_for(s, shade):
            if cull:
                v = DIRV[cull]
                nb = (x + v[0], y + v[1], z + v[2])
                ns = blocks.get(nb)
                if ns is not None and (occ.get(nb) or same_family(s, ns)):
                    continue
            img.paste(spr, (bxp + bx0, byp + by0), spr)

    if markers:
        dr = ImageDraw.Draw(img)
        for (x, y, z, color, label) in markers:
            X, Z = rw(x, z)
            sx, sy = proj(X + 0.5, y + 0.1, Z + 0.5)
            px, py = sx + ox, sy + oy
            dr.ellipse((px - 7, py - 7, px + 7, py + 7), fill=color, outline=(0, 0, 0))
            if label:
                dr.text((px + 9, py - 8), label, fill=(255, 255, 255), stroke_width=2, stroke_fill=(0, 0, 0))

    if title:
        dr = ImageDraw.Draw(img)
        try:
            f1 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf", 40)
            f2 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 20)
        except OSError:
            f1 = f2 = ImageFont.load_default()
        dr.text((28, 18), title, font=f1, fill=(255, 255, 255), stroke_width=3, stroke_fill=(20, 20, 30))
        if subtitle:
            dr.text((30, 64), subtitle, font=f2, fill=(235, 235, 235), stroke_width=2, stroke_fill=(20, 20, 30))
    return img.convert("RGB")


def main():
    global ASSETS, MC
    ASSETS = sys.argv[1]
    MC = os.path.join(ASSETS, "assets", "minecraft")
    src, out = sys.argv[2], sys.argv[3]
    debug = "--debug" in sys.argv
    views = "both"
    for a in sys.argv:
        if a.startswith("--views="):
            views = a.split("=", 1)[1]
    meta, blocks, spawns = {}, {}, []
    with open(src, "r", encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if line.startswith("#"):
                k, _, v = line[1:].strip().partition("=")
                meta[k.strip()] = v.strip()
            elif line.startswith("S "):
                _, x, y, z, side, sides = line.split()
                spawns.append((float(x) - 0.5, float(y), float(z) - 0.5, int(side), int(sides)))
            elif line:
                x, y, z, s = line.split(" ", 3)
                blocks[(int(x), int(y), int(z))] = s
    biome = meta.get("biome", "plains")
    sky = tuple(int(v, 16) for v in meta.get("sky", "6E9FE6,C9DDF2").split(","))
    title = meta.get("name", "")
    sub = meta.get("description", "")
    az = int(meta.get("azimuth", "0"))
    markers = None
    if debug:
        cols = [(230, 50, 50), (60, 110, 240), (60, 200, 80)]
        markers = [(x, y, z, cols[side], f"{sides}:{side}") for (x, y, z, side, sides) in spawns]
    imgs = []
    if "roof" in meta.get("hints", ""):
        # Höhlendecke abheben, damit man hineinsieht
        blocks = {p: st for p, st in blocks.items()
                  if not (p[1] > 7 and p[0] * p[0] + p[2] * p[2] < 31 * 31) and not (p[1] > 4 and 26 * 26 < p[0] * p[0] + p[2] * p[2] < 31 * 31)
                  and not ("facing=down" in st or "vertical_direction=down" in st or "up=true" in st and "lichen" in st)}
    if "xray" in meta.get("hints", ""):
        # Meerwasser ausblenden (nur Kanäle im Dom bleiben), damit man Riff und Kuppel sieht
        WET = ("water", "bubble_column", "kelp", "kelp_plant")
        global WATER_ALPHA
        WATER_ALPHA = 0.16
        blocks = {p: st for p, st in blocks.items() if not (p[1] > -1 and parse_state(st)[0] in ("bubble_column",))}
    rad0 = int(meta.get('radius', '26')) + 1
    scale = float(meta.get("scale", "1.0"))
    if views in ("both", "top"):
        A = round(14 * scale)
        imgs.append(render(blocks, biome, A, round(A * 0.58), round(A * 1.15), az, sky, title, sub, markers, cut=(rad0, -2)))
    if views in ("both", "side"):
        A = round(14 * scale)
        imgs.append(render(blocks, biome, A, round(A * 0.34), round(A * 1.33), (az + 2) % 4, sky, None, None, markers, cut=(rad0, -2)))
    if views in ("both", "close"):
        rad = int(meta.get("radius", "26")) + 2
        near = {p: st for p, st in blocks.items() if p[0] * p[0] + p[2] * p[2] <= rad * rad and p[1] >= -8}
        if "xray" in meta.get("hints", ""):
            near = {p: st for p, st in near.items() if (p[1] <= 4 or not ("glass" in st or "prismarine" in st or "sea_lantern" in st))
                    and not (p[1] > -1 and parse_state(st)[0] in ("water", "kelp", "kelp_plant", "bubble_column"))}
        A = round(22 * 26 / rad)
        imgs.append(render(near, biome, A, round(A * 0.5), round(A * 1.2), (az + 1) % 4, sky, None, None, markers))
    W = max(i.size[0] for i in imgs)
    H = sum(i.size[1] for i in imgs)
    final = Image.new("RGB", (W, H), (0, 0, 0))
    y = 0
    for i in imgs:
        final.paste(i, ((W - i.size[0]) // 2, y))
        y += i.size[1]
    final.save(out, optimize=True)
    print("ok", out, final.size, len(blocks), "Blöcke")


if __name__ == "__main__":
    main()
