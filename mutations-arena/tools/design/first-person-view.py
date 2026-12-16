# Rendert eine Ich-Perspektive (wie im Spiel) aus einer exportierten Arena mit Original-Texturen.
# Nutzung: python3 -I fpview.py <client-raw-dir> <arena-export.txt> <out.png> <out.json>
import json
import math
import os
import re
import sys

import numpy as np
from PIL import Image

RAW = sys.argv[1] + '/assets/minecraft/textures/'
EXPORT, OUT_PNG, OUT_JSON = sys.argv[2], sys.argv[3], sys.argv[4]
W, H = 960, 540           # Renderauflösung (wird 2x auf 1920x1080 vergrößert)
FOV = math.radians(70)    # vertikales Sichtfeld wie Minecraft-Standard

SKIP = re.compile(r'(grass$|short_grass|tall_grass|fern|roots|vines|dripstone|lantern|chain|banner|torch|flower|poppy|dandelion|tulip|orchid|allium|azure|oxeye|cornflower|lily_of|rose|bush|sapling|button|carpet|pressure|candle|sign|head|skull|lever|rail|ladder|pane|bars|cobweb|glow_lichen|vine$|moss_carpet|petals|leaf_litter|sea_?grass|kelp|coral(?!_block)|pickle|frame|pot$|end_rod|amethyst_cluster|bud$|mushroom$|spore|dead_bush|light$|structure_void|barrier)')
TINT = {'grass_block_top': (0x79, 0xC0, 0x5A), 'oak_leaves': (0x59, 0xAE, 0x30), 'spruce_leaves': (0x61, 0x99, 0x61),
        'birch_leaves': (0x80, 0xA7, 0x55), 'jungle_leaves': (0x59, 0xAE, 0x30), 'acacia_leaves': (0x59, 0xAE, 0x30),
        'dark_oak_leaves': (0x59, 0xAE, 0x30), 'mangrove_leaves': (0x8D, 0xB1, 0x27), 'water_still': (0x3F, 0x76, 0xE4)}


def load(name):
    try:
        im = Image.open(RAW + 'block/' + name + '.png').convert('RGBA')
    except FileNotFoundError:
        return None
    if im.height > im.width:  # animierte Texturen: erstes Bild
        im = im.crop((0, 0, im.width, im.width))
    im = im.resize((16, 16), Image.NEAREST)
    if name in TINT:
        a = np.array(im).astype(np.float32)
        a[..., :3] *= np.array(TINT[name]) / 255.0
        im = Image.fromarray(a.astype(np.uint8))
    arr = np.array(im)
    if 'leaves' in name:  # Lücken mit dunklerem Blattton füllen statt schwarz
        m = arr[..., 3] < 128
        if m.any() and (~m).any():
            avg = arr[~m][:, :3].mean(axis=0) * 0.6
            arr[m, :3] = avg.astype(np.uint8)
            arr[..., 3] = 255
    return arr


def base_of(n):
    n = re.sub(r'_(stairs|slab|wall)$', '', n)
    fixes = {'quartz': 'quartz_block', 'smooth_quartz': 'quartz_block_bottom', 'stone_brick': 'stone_bricks',
             'mossy_stone_brick': 'mossy_stone_bricks', 'nether_brick': 'nether_bricks', 'brick': 'bricks',
             'end_stone_brick': 'end_stone_bricks', 'polished_blackstone_brick': 'polished_blackstone_bricks',
             'deepslate_brick': 'deepslate_bricks', 'deepslate_tile': 'deepslate_tiles', 'mud_brick': 'mud_bricks',
             'tuff_brick': 'tuff_bricks', 'oak': 'oak_planks', 'spruce': 'spruce_planks', 'dark_oak': 'dark_oak_planks',
             'birch': 'birch_planks', 'smooth_stone': 'smooth_stone', 'prismarine_brick': 'prismarine_bricks',
             'cut_copper': 'cut_copper', 'smooth_sandstone': 'sandstone_top', 'water': 'water_still', 'lava': 'lava_still'}
    return fixes.get(n, n)


def faces(n):
    b = base_of(n)
    cand_top = [b + '_top', b + '_end', b]
    cand_side = [b + '_side', b]
    if n == 'grass_block':
        cand_top, cand_side = ['grass_block_top'], ['grass_block_side']
    if b == 'quartz_block':
        cand_top, cand_side = ['quartz_block_top'], ['quartz_block_side']
    if n == 'quartz_pillar':
        cand_top, cand_side = ['quartz_pillar_top'], ['quartz_pillar']
    top = next((t for t in (load(c) for c in cand_top) if t is not None), None)
    side = next((t for t in (load(c) for c in cand_side) if t is not None), None)
    if top is None and side is None:
        return None
    return top if top is not None else side, side if side is not None else top


# --- Arena laden ---
blocks = []
sky = ('3D4E8C', 'F2A15E')
for line in open(EXPORT, encoding='utf-8'):
    if line.startswith('# sky='):
        sky = line.strip().split('=', 1)[1].split(',')
    if line.startswith('#') or line.startswith('S '):
        continue
    p = line.split()
    if len(p) < 4:
        continue
    name = p[3].split('[')[0].replace('minecraft:', '')
    if SKIP.search(name):
        continue
    blocks.append((int(p[0]), int(p[1]), int(p[2]), name))
xs = [b[0] for b in blocks]; ys = [b[1] for b in blocks]; zs = [b[2] for b in blocks]
ox, oy, oz = min(xs), min(ys), min(zs)
dims = (max(xs) - ox + 1, max(ys) - oy + 1, max(zs) - oz + 1)
grid = np.zeros(dims, dtype=np.int16)
types = {}
atlas = [np.zeros((2, 16, 16, 4), np.uint8)]
for x, y, z, n in blocks:
    if n not in types:
        f = faces(n)
        if f is None:
            types[n] = 0
            continue
        types[n] = len(atlas)
        atlas.append(np.stack(f))
    t = types[n]
    if t:
        grid[x - ox, y - oy, z - oz] = t
atlas = np.stack(atlas)

# --- Kamera: Spieler steht am eigenen Spawn und schaut zur Mitte ---
def ground(x, z):
    gx, gz = int(math.floor(x)) - ox, int(math.floor(z)) - oz
    col = np.nonzero(grid[gx, :, gz])[0]
    col = col[col + oy < 8]
    return (col.max() + oy + 1) if col.size else -1


CAMX, CAMZ = float(sys.argv[5]) if len(sys.argv) > 5 else 16.5, float(sys.argv[6]) if len(sys.argv) > 6 else -0.5
cam = np.array([CAMX, ground(CAMX, CAMZ) + 1.62, CAMZ])
yaw = math.radians(float(sys.argv[7]) if len(sys.argv) > 7 else 184)
pitch = math.radians(float(sys.argv[9]) if len(sys.argv) > 9 else -4)
fwd = np.array([math.cos(pitch) * math.cos(yaw), math.sin(pitch), math.cos(pitch) * math.sin(yaw)])
right = np.cross(fwd, [0, 1, 0]); right /= np.linalg.norm(right)
up = np.cross(right, fwd)
th = math.tan(FOV / 2)
ys_, xs_ = np.mgrid[0:H, 0:W]
sx = (xs_ + 0.5 - W / 2) / (H / 2) * th
sy = -(ys_ + 0.5 - H / 2) / (H / 2) * th
d = fwd[None, None, :] + sx[..., None] * right[None, None, :] + sy[..., None] * up[None, None, :]
d /= np.linalg.norm(d, axis=-1, keepdims=True)
d = d.reshape(-1, 3)
N = d.shape[0]
o = cam - np.array([ox, oy, oz], dtype=float)
pos = np.floor(np.broadcast_to(o, (N, 3))).astype(np.int32)
step = np.sign(d).astype(np.int32)
with np.errstate(divide='ignore'):
    tdelta = np.abs(1.0 / d)
nxt = np.where(step > 0, pos + 1 - o, o - pos)
tmax = np.where(d != 0, nxt * tdelta, np.inf)
hit = np.zeros(N, dtype=np.int16)
axis = np.full(N, -1, dtype=np.int8)
dist = np.full(N, np.inf)
active = np.ones(N, dtype=bool)
for _ in range(220):
    idx = np.nonzero(active)[0]
    if idx.size == 0:
        break
    tm = tmax[idx]
    a = np.argmin(tm, axis=1)
    t_here = tm[np.arange(idx.size), a]
    pos[idx, a] += step[idx, a]
    tmax[idx, a] += tdelta[idx, a]
    p = pos[idx]
    inside = (p[:, 0] >= 0) & (p[:, 0] < dims[0]) & (p[:, 1] >= 0) & (p[:, 1] < dims[1]) & (p[:, 2] >= 0) & (p[:, 2] < dims[2])
    # Strahlen, die den Bereich verlassen, enden (Himmel)
    leaving = ~inside & (((p[:, 0] < 0) & (step[idx, 0] < 0)) | ((p[:, 0] >= dims[0]) & (step[idx, 0] > 0)) |
                         ((p[:, 1] < 0) & (step[idx, 1] < 0)) | ((p[:, 1] >= dims[1]) & (step[idx, 1] > 0)) |
                         ((p[:, 2] < 0) & (step[idx, 2] < 0)) | ((p[:, 2] >= dims[2]) & (step[idx, 2] > 0)))
    v = np.zeros(idx.size, dtype=np.int16)
    pi = p[inside]
    v[inside] = grid[pi[:, 0], pi[:, 1], pi[:, 2]]
    got = v > 0
    hit[idx[got]] = v[got]
    axis[idx[got]] = a[got]
    dist[idx[got]] = t_here[got]
    active[idx[got | leaving]] = False

# --- Farbe bestimmen ---
img = np.zeros((N, 3))
s0 = np.array([int(sky[0][i:i + 2], 16) for i in (0, 2, 4)], float)
s1 = np.array([int(sky[1][i:i + 2], 16) for i in (0, 2, 4)], float)
elev = np.clip(d[:, 1] * 2.2 + 0.25, 0, 1)[:, None]
skycol = s1 * (1 - elev) + s0 * elev
img[:] = skycol
m = hit > 0
hp = o + d[m] * dist[m][:, None]
ax = axis[m]
u = np.where(ax == 0, hp[:, 2], hp[:, 0])
vv = np.where(ax == 1, hp[:, 2], hp[:, 1])
tu = (np.floor((u % 1.0) * 16)).astype(int).clip(0, 15)
tv = (15 - np.floor((vv % 1.0) * 16)).astype(int).clip(0, 15)
tv = np.where(ax == 1, 15 - tv, tv)
face = np.where(ax == 1, 0, 1)
tex = atlas[hit[m], face, tv, tu].astype(float)
shade = np.where(ax == 1, np.where(d[m][:, 1] < 0, 1.0, 0.5), np.where(ax == 0, 0.8, 0.62))
col = tex[:, :3] * shade[:, None]
fog = np.clip((dist[m] - 30) / 60, 0, 0.75)[:, None]
col = col * (1 - fog) + skycol[m] * fog
img[m] = col
depth = np.full(N, np.inf); depth[m] = dist[m] * (d[m] @ fwd)

img = img.reshape(H, W, 3)
depth = depth.reshape(H, W)


# --- Gegner als Figur (Skin von vorn) ---
def figure(skin_name, tint):
    skin = Image.open(sys.argv[1] + '/assets/minecraft/textures/entity/player/wide/' + skin_name + '.png').convert('RGBA')
    f = Image.new('RGBA', (16, 32))
    f.paste(skin.crop((8, 8, 16, 16)), (4, 0))
    f.alpha_composite(skin.crop((40, 8, 48, 16)), (4, 0))
    f.paste(skin.crop((20, 20, 28, 32)), (4, 8))
    f.paste(skin.crop((44, 20, 48, 32)), (0, 8))
    f.paste(skin.crop((36, 52, 40, 64)), (12, 8))
    f.paste(skin.crop((4, 20, 8, 32)), (4, 20))
    f.paste(skin.crop((20, 52, 24, 64)), (8, 20))
    a = np.array(f).astype(float)
    # Lederrüstung in Teamfarbe auf Körper und Beinen
    a[8:30, 4:12, :3] = a[8:30, 4:12, :3] * 0.35 + np.array(tint) * 0.65
    return a


enemies = []
FIGS = json.loads(sys.argv[8]) if len(sys.argv) > 8 else [(1.8, -8.5, 'steve', (60, 90, 220), 'Bot_Ben'), (-2.6, -4.5, 'alex', (60, 90, 220), 'Bot_Cleo')]
for fig_def in FIGS:
    ex, ez, skin, tint, name = fig_def[:5]
    fy = fig_def[5] if len(fig_def) > 5 else None
    fig = figure(skin, tint)
    base = np.array([ex, float(fy if fy is not None else ground(ex, ez)), ez])
    rel = base - cam
    zc = rel @ fwd
    if zc <= 0.5:
        continue
    cx = (rel @ right) / (zc * th) * (H / 2) + W / 2
    feet_y = -(rel @ up) / (zc * th) * (H / 2) + H / 2
    hpx = 1.8 / (zc * th) * (H / 2)
    wpx = hpx / 2
    x0, y0 = int(cx - wpx / 2), int(feet_y - hpx)
    for yy in range(max(0, y0), min(H, int(feet_y))):
        fy = int((yy - y0) / hpx * 32)
        for xx in range(max(0, x0), min(W, int(x0 + wpx))):
            fx = int((xx - x0) / wpx * 16)
            if 0 <= fx < 16 and 0 <= fy < 32 and fig[fy, fx, 3] > 0 and zc < depth[yy, xx]:
                fogf = min(0.6, max(0, (zc - 30) / 60))
                img[yy, xx] = fig[fy, fx, :3] * (1 - fogf) + img[yy, xx] * fogf
    enemies.append({'name': name, 'x': cx * 2, 'top': y0 * 2, 'h': hpx * 2, 'dist': round(float(zc), 1)})

proj = []
if os.environ.get('PROJGRID'):
    R = int(os.environ.get('PROJGRID'))
    for gx in range(-R, R + 1):
        for gz in range(-R, R + 1):
            px_, pz_ = gx + 0.5, gz + 0.5
            try:
                gy = ground(px_, pz_)
            except IndexError:
                continue
            if gy < -5:
                continue
            rel = np.array([px_, gy, pz_]) - cam
            zc = rel @ fwd
            if zc <= 1.0:
                continue
            cx = (rel @ right) / (zc * th) * (H / 2) + W / 2
            cy = -(rel @ up) / (zc * th) * (H / 2) + H / 2
            if not (0 <= cx < W and 0 <= cy < H):
                continue
            # sichtbar? Tiefe knapp über dem Boden prüfen
            yy = int(cy) - 1
            if yy < 0:
                continue
            vis = bool(depth[yy, int(cx)] >= zc - 0.6)
            proj.append({'x': px_, 'z': pz_, 'y': int(gy), 'sx': round(cx * 2, 1), 'sy': round(cy * 2, 1), 'ppb': round(1.0 / (zc * th) * (H / 2) * 2, 2), 'dist': round(float(zc), 2), 'vis': vis})

out = Image.fromarray(img.clip(0, 255).astype(np.uint8)).resize((W * 2, H * 2), Image.NEAREST)
out.save(OUT_PNG)
json.dump({'enemies': enemies, 'proj': proj, 'cam': [float(cam[0]), float(cam[1]), float(cam[2])], 'unknown': [n for n, t in types.items() if t == 0]}, open(OUT_JSON, 'w'))
print('fertig', out.size, 'Gegner:', enemies, 'ohne Textur:', [n for n, t in types.items() if t == 0][:20])
