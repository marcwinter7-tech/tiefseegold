'use strict';
/* Kleine Voxel-Engine: Blöcke setzen, Licht einbacken (Fackellicht in Farbe, Himmelslicht, Sonnenschatten, Kantenschatten), Netz bauen. */
const LAYER = Object.fromEntries(TEX.map((n, i) => [n, i]));
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v)), mixn = (a, b, t) => a + (b - a) * t;
const sstep = (a, b, v) => { const t = clamp((v - a) / (b - a)); return t * t * (3 - 2 * t); };
function rng(seed) { let s = seed >>> 0; return () => { s = (s + 0x6D2B79F5) >>> 0; let t = s; t = Math.imul(t ^ t >>> 15, t | 1); t ^= t + Math.imul(t ^ t >>> 7, t | 61); return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
function hash(x, y, z) { let h = Math.imul(x, 374761393) + Math.imul(y, 668265263) + Math.imul(z, 1274126177) | 0; h = Math.imul(h ^ h >>> 13, 1103515245); return ((h ^ h >>> 16) >>> 0) / 4294967296; }
function noise(x, y, z, per = 0) {
  const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z), f = t => t * t * (3 - 2 * t), u = f(x - X), v = f(y - Y), w = f(z - Z);
  const m = per ? c => ((c % per) + per) % per : c => c, h = (a, b, c) => hash(m(X + a), Y + b, m(Z + c));
  return mixn(mixn(mixn(h(0, 0, 0), h(1, 0, 0), u), mixn(h(0, 1, 0), h(1, 1, 0), u), v), mixn(mixn(h(0, 0, 1), h(1, 0, 1), u), mixn(h(0, 1, 1), h(1, 1, 1), u), v), w);
}
/* Mischpalette: 'stein:3,moos:1' */
const PAL = {};
function pick(p, r) { let q = PAL[p]; if (!q) { let s = 0; q = p.split(',').map(e => { const [n, w] = e.split(':'); s += +(w || 1); return [n, s]; }); q.s = s; PAL[p] = q; } r *= q.s; for (const e of q) if (r < e[1]) return e[0]; return q[0][0]; }

const TOPS = { grass: ['grass_block_top', 'grass_block_side', 'dirt'], quartz_block: ['quartz_block_top', 'quartz_block_side', 'quartz_block_top'], quartz_pillar: ['quartz_pillar_top', 'quartz_pillar', 'quartz_pillar_top'], purpur_pillar: ['purpur_pillar_top', 'purpur_pillar', 'purpur_pillar_top'], dark_oak_log: ['dark_oak_log_top', 'dark_oak_log', 'dark_oak_log_top'], spruce_log: ['spruce_log_top', 'spruce_log', 'spruce_log_top'], barrel: ['barrel_top', 'barrel_side', 'barrel_top'], hay: ['hay_block_top', 'hay_block_side', 'hay_block_top'], bone: ['bone_block_top', 'bone_block_side', 'bone_block_top'], water: ['water_still', 'water_still', 'water_still'], froglight: ['pearlescent_froglight_side'], verdant: ['verdant_froglight_side'], ochre: ['ochre_froglight_side'], lodestone: ['lodestone_top', 'lodestone_side', 'lodestone_side'], birch_log: ['birch_log_top', 'birch_log', 'birch_log_top'], oak_log: ['oak_log_top', 'oak_log', 'oak_log_top'], mangrove_log: ['mangrove_log_top', 'mangrove_log', 'mangrove_log_top'], pale_oak_log: ['pale_oak_log_top', 'pale_oak_log', 'pale_oak_log_top'],
  basalt: ['basalt_top', 'basalt_side', 'basalt_top'], polished_basalt: ['polished_basalt_top', 'polished_basalt_side', 'polished_basalt_top'], sandstone: ['sandstone_top', 'sandstone', 'sandstone_top'], cut_sandstone: ['sandstone_top', 'cut_sandstone', 'sandstone_top'], podzol: ['podzol_top', 'podzol_side', 'dirt'], warped_nylium: ['warped_nylium', 'warped_nylium_side', 'netherrack'], lava: ['lava_still', 'lava_still', 'lava_still'], tnt: ['tnt_top', 'tnt_side', 'tnt_top'], jukebox: ['jukebox_top', 'jukebox_side', 'jukebox_side'], target: ['target_top', 'target_side', 'target_top'], piston: ['piston_top', 'piston_side', 'piston_side'], ancient_debris: ['ancient_debris_side', 'ancient_debris_side', 'ancient_debris_side'], dried_kelp: ['dried_kelp_top', 'dried_kelp_side', 'dried_kelp_top'], honey_block: ['honey_block_side'], sculk_catalyst: ['sculk_catalyst_top', 'sculk_catalyst_side', 'sculk_catalyst_side'] };
/* Lichtquellen: [r,g,b 0..15, Eigenleuchten 0..1] */
const GLOW = { sea_lantern: [7, 13, 15, 1], shroomlight: [15, 8, 3, 1], glowstone: [15, 11, 5, 1], magma: [13, 5, 1, .8], lantern: [15, 10, 4, 1], candle: [14, 8, 3, 1], red_candle: [14, 7, 3, .9], crying_obsidian: [6, 2, 10, .5], redstone_lamp_on: [15, 9, 4, 1], froglight: [14, 9, 14, 1], verdant: [6, 15, 9, 1], ochre: [15, 11, 4, 1], red_stained_glass: [13, 1, 1, 1], orange_stained_glass: [14, 6, 1, 1], magenta_stained_glass: [11, 1, 8, 1], purple_stained_glass: [6, 1, 12, 1], yellow_stained_glass: [15, 11, 3, 1], redstone_block: [12, 1, 1, .9], copper_bulb_lit: [15, 10, 5, 1], oxidized_copper_bulb_lit: [10, 13, 11, 1], jack_o_lantern: [15, 9, 3, 1], light_blue_stained_glass: [4, 11, 15, 1], glow_lichen: [3, 7, 6, .5], lava: [15, 7, 2, 1], white_stained_glass: [13, 13, 13, 1], blue_stained_glass: [2, 4, 15, 1], cyan_stained_glass: [2, 12, 13, 1], lime_stained_glass: [7, 15, 2, 1], green_stained_glass: [2, 11, 3, 1], pink_stained_glass: [15, 7, 11, 1], beacon: [8, 15, 15, 1], end_rod: [15, 13, 14, 1], weathered_copper_bulb_lit: [13, 12, 8, 1], fire_0: [15, 9, 3, 1], soul_fire_0: [3, 12, 14, 1], cave_vines_lit: [14, 9, 3, .8], amethyst_cluster: [6, 4, 10, .6], open_eyeblossom: [12, 6, 2, .6], torchflower: [10, 6, 2, .4] };
const PLANT = /^(dandelion|poppy|blue_orchid|allium|short_grass|fern|chain|glow_lichen|sunflower_front|cornflower|azure_bluet|oxeye_daisy|\w+_tulip|lily_of_the_valley|wither_rose|dead_bush|crimson_roots|warped_roots|nether_sprouts|sugar_cane|kelp|seagrass|torchflower|open_eyeblossom|fire_0|soul_fire_0|weeping_vines|cave_vines_lit|twisting_vines|cobweb|(fire|tube|horn|brain)_coral|(red|brown)_mushroom|amethyst_cluster|pale_hanging_moss|end_rod)$/, CUT = /leaves|iron_bars|trapdoor|copper_grate|copper_bars|stained_glass|^glass$|vine|mangrove_roots|ladder/;
/* Formen in Sechzehnteln: x0,y0,z0,x1,y1,z1 */
const SHAPE = {
  slab: [[0, 0, 0, 16, 8, 16]], top: [[0, 8, 0, 16, 16, 16]], carpet: [[0, 0, 0, 16, 1, 16]], post: [[6, 0, 6, 10, 16, 10]], wall: [[4, 0, 4, 12, 16, 12]], thin: [[2, 0, 2, 14, 16, 14]],
  lamp: [[5, 0, 5, 11, 8, 11]], hang: [[5, 3, 5, 11, 11, 11], [7, 11, 7, 9, 16, 9]], candle: [[7, 0, 7, 9, 7, 9], [3, 0, 10, 5, 5, 12], [11, 0, 4, 13, 4, 6]], railx: [[0, 0, 6, 16, 3, 10]], railz: [[6, 0, 0, 10, 3, 16]],
  panex: [[0, 0, 7, 16, 16, 9]], panez: [[7, 0, 0, 9, 16, 16]], beamx: [[0, 6, 6, 16, 10, 10]], beamz: [[6, 6, 0, 10, 10, 16]],
  sn: [[0, 0, 0, 16, 8, 16], [0, 8, 0, 16, 16, 8]], ss: [[0, 0, 0, 16, 8, 16], [0, 8, 8, 16, 16, 16]], sw: [[0, 0, 0, 16, 8, 16], [0, 8, 0, 8, 16, 16]], se: [[0, 0, 0, 16, 8, 16], [8, 8, 0, 16, 16, 16]],
  un: [[0, 8, 0, 16, 16, 16], [0, 0, 0, 16, 8, 8]], us: [[0, 8, 0, 16, 16, 16], [0, 0, 8, 16, 8, 16]], uw: [[0, 8, 0, 16, 16, 16], [0, 0, 0, 8, 8, 16]], ue: [[0, 8, 0, 16, 16, 16], [8, 0, 0, 16, 8, 16]]
};
const DEFS = [null], IDS = {};
function blockId(s) {
  let id = IDS[s]; if (id) return id;
  const [n, sh] = s.split('|'), t = TOPS[n] || [n, n, n], g = GLOW[n];
  const l = i => { const v = LAYER[t[i] || t[0]]; if (v === undefined) { console.error('Textur fehlt', n); return 0; } return v; };
  const plant = !sh && PLANT.test(n) || sh === 'cross';
  if (sh && sh !== 'cross' && !SHAPE[sh]) console.error('Form fehlt', s);
  DEFS.push({ l: [l(0), l(1), l(2)], g, boxes: SHAPE[sh] || null, plant, cut: CUT.test(n), full: !sh && !plant, solid: !sh && !plant && !CUT.test(n) && !(g && g[3] < 0), n });
  return IDS[s] = DEFS.length - 1;
}
/* Seiten: Normale, vier Ecken (gegen den Uhrzeigersinn), Achsen für Nachbarn */
const F = [[[0, 1, 0], [[0, 1, 1], [1, 1, 1], [1, 1, 0], [0, 1, 0]]], [[0, -1, 0], [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]]], [[0, 0, 1], [[0, 0, 1], [1, 0, 1], [1, 1, 1], [0, 1, 1]]], [[0, 0, -1], [[1, 0, 0], [0, 0, 0], [0, 1, 0], [1, 1, 0]]], [[1, 0, 0], [[1, 0, 1], [1, 0, 0], [1, 1, 0], [1, 1, 1]]], [[-1, 0, 0], [[0, 0, 0], [0, 0, 1], [0, 1, 1], [0, 1, 0]]]];

class Vox {
  constructor(x0, y0, z0, x1, y1, z1) { this.o = [x0, y0, z0]; this.w = x1 - x0 + 1; this.h = y1 - y0 + 1; this.d = z1 - z0 + 1; this.a = new Uint16Array(this.w * this.h * this.d); }
  i(x, y, z) { x -= this.o[0]; y -= this.o[1]; z -= this.o[2]; return x < 0 || y < 0 || z < 0 || x >= this.w || y >= this.h || z >= this.d ? -1 : (y * this.d + z) * this.w + x; }
  set(x, y, z, b) { const i = this.i(Math.round(x), Math.round(y), Math.round(z)); if (i >= 0) this.a[i] = b ? blockId(b.indexOf(':') > 0 ? pick(b, hash(Math.round(x), Math.round(y), Math.round(z))) : b) : 0; }
  get(x, y, z) { const i = this.i(x, y, z); return i < 0 ? 0 : this.a[i]; }
  solid(x, y, z) { const b = this.get(x, y, z); return b > 0 && DEFS[b].solid; }
  mix(x, y, z, p, sc = 0) { x = Math.round(x); y = Math.round(y); z = Math.round(z); this.set(x, y, z, pick(p, sc ? clamp((noise(x / sc, y / sc, z / sc) - .5) * 1.7 + .5 + (hash(x, y, z) - .5) * .25, 0, .999) : hash(x, y, z))); }
  box(x0, y0, z0, x1, y1, z1, p) { for (let y = y0; y <= y1; y++) for (let z = z0; z <= z1; z++) for (let x = x0; x <= x1; x++) p ? this.mix(x, y, z, p) : this.set(x, y, z, 0); }
  ell(cx, cy, cz, rx, ry, rz, p, sc, cond) { for (let y = Math.floor(cy - ry); y <= cy + ry; y++) for (let z = Math.floor(cz - rz); z <= cz + rz; z++) for (let x = Math.floor(cx - rx); x <= cx + rx; x++) { const d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2; if (d <= 1 && (!cond || cond(x, y, z, d))) p ? this.mix(x, y, z, p, sc) : this.set(x, y, z, 0); } }
  tube(a, b, r0, r1, p, sc) { const n = Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1], b[2] - a[2]) / Math.max(1, Math.min(r0, r1) * .4)); for (let i = 0; i <= n; i++) { const t = i / n, r = mixn(r0, r1, t); if (r < .7) this.mix(mixn(a[0], b[0], t), mixn(a[1], b[1], t), mixn(a[2], b[2], t), p, sc); else this.ell(mixn(a[0], b[0], t), mixn(a[1], b[1], t), mixn(a[2], b[2], t), r, r, r, p, sc); } }
  bake(sun) {
    const { w, h, d, a } = this, N = a.length, st = [1, -1, w, -w, w * d, -w * d], L = [0, 1, 2, 3].map(() => new Uint8Array(N)), op = new Uint8Array(N);
    for (let i = 0; i < N; i++) op[i] = a[i] && DEFS[a[i]].solid ? 1 : 0;
    const flood = (l, q) => { for (let k = 0; k < q.length; k++) { const i = q[k], v = l[i]; if (v < 2) continue; const x = i % w, z = (i / w | 0) % d, y = i / (w * d) | 0; for (let s = 0; s < 6; s++) { if (s === 0 && x === w - 1 || s === 1 && !x || s === 2 && z === d - 1 || s === 3 && !z || s === 4 && y === h - 1 || s === 5 && !y) continue; const j = i + st[s]; if (!op[j] && l[j] < v - 1) { l[j] = v - 1; q.push(j); } } } };
    const em = []; for (let i = 0; i < N; i++) if (a[i] && DEFS[a[i]].g) em.push(i);
    for (let c = 0; c < 3; c++) { const q = em.filter(i => DEFS[a[i]].g[c]).sort((i, j) => DEFS[a[j]].g[c] - DEFS[a[i]].g[c]); for (const i of q) L[c][i] = DEFS[a[i]].g[c]; flood(L[c], q); }
    const sky = L[3], q = [], top = new Int16Array(w * d);
    for (let k = 0; k < w * d; k++) { let y = h - 1; while (y >= 0 && !op[y * w * d + k]) { sky[y * w * d + k] = 15; y--; } top[k] = y; }
    for (let z = 0; z < d; z++) for (let x = 0; x < w; x++) { const k = z * w + x; let m = top[k]; if (x) m = Math.max(m, top[k - 1]); if (x < w - 1) m = Math.max(m, top[k + 1]); if (z) m = Math.max(m, top[k - w]); if (z < d - 1) m = Math.max(m, top[k + w]); for (let y = top[k] + 1; y <= m; y++) q.push(y * w * d + k); }
    flood(sky, q);
    const shc = new Uint8Array(N), len = Math.hypot(...sun), dx = sun[0] / len, dy = sun[1] / len, dz = sun[2] / len;
    const lit = (x, y, z) => { const i = (y * d + z) * w + x; if (shc[i]) return shc[i] - 1; let px = x + .5, py = y + .5, pz = z + .5, r = 1; for (let k = 0; k < 150; k++) { px += dx; py += dy; pz += dz; const X = px | 0, Y = py | 0, Z = pz | 0; if (px < 0 || py < 0 || pz < 0 || X >= w || Y >= h || Z >= d) break; if (op[(Y * d + Z) * w + X]) { r = 0; break; } } shc[i] = r + 1; return r; };
    return { L, op, lit };
  }
  mesh(sun = [.5, 1, .3]) {
    const { w, h, d, a, o } = this, { L, op, lit } = this.bake(sun);
    let cap = 1 << 15, n = 0, P = new Float32Array(cap * 3), A = new Uint8Array(cap * 4), B = new Uint8Array(cap * 4), T = new Float32Array(cap * 3);
    const grow = () => { cap *= 2; const g = (o, k) => { const v = new o.constructor(cap * k); v.set(o); return v; }; P = g(P, 3); A = g(A, 4); B = g(B, 4); T = g(T, 3); };
    const inr = (x, y, z) => x >= 0 && y >= 0 && z >= 0 && x < w && y < h && z < d, ix = (x, y, z) => (y * d + z) * w + x;
    const vert = (x, y, z, u, v, l, f, ao, s, r, g, b, k, e) => { if (n >= cap) grow(); P[n * 3] = x + o[0]; P[n * 3 + 1] = y + o[1]; P[n * 3 + 2] = z + o[2]; T[n * 3] = u; T[n * 3 + 1] = v; T[n * 3 + 2] = l; A[n * 4] = f; A[n * 4 + 1] = ao; A[n * 4 + 2] = s; A[n * 4 + 3] = e; B[n * 4] = r; B[n * 4 + 1] = g; B[n * 4 + 2] = b; B[n * 4 + 3] = k; n++; };
    const idx = [], quad = flip => { const b = n - 4; flip ? idx.push(b + 1, b + 2, b + 3, b + 1, b + 3, b) : idx.push(b, b + 1, b + 2, b, b + 2, b + 3); };
    for (let y = 0; y < h; y++) for (let z = 0; z < d; z++) for (let x = 0; x < w; x++) {
      const id = a[ix(x, y, z)]; if (!id) continue; const D = DEFS[id], e = D.g ? Math.round(D.g[3] * 255) : 0;
      if (D.full) {
        for (let f = 0; f < 6; f++) {
          const [nn, cs] = F[f], X = x + nn[0], Y = y + nn[1], Z = z + nn[2];
          if (Y < 0) continue;
          if (inr(X, Y, Z)) { const j = ix(X, Y, Z); if (op[j] || a[j] === id && D.cut) continue; }
          const l = D.l[f === 0 ? 0 : f === 1 ? 2 : 1], ao = [];
          for (let c = 0; c < 4; c++) {
            const C = cs[c], ax = f < 2 ? [0, 2] : f < 4 ? [0, 1] : [2, 1], p1 = [X, Y, Z], p2 = [X, Y, Z], p3 = [X, Y, Z], s1 = C[ax[0]] ? 1 : -1, s2 = C[ax[1]] ? 1 : -1;
            p1[ax[0]] += s1; p2[ax[1]] += s2; p3[ax[0]] += s1; p3[ax[1]] += s2;
            const o1 = inr(...p1) && op[ix(...p1)], o2 = inr(...p2) && op[ix(...p2)], o3 = inr(...p3) && op[ix(...p3)], q = o1 && o2 ? 0 : 3 - (o1 ? 1 : 0) - (o2 ? 1 : 0) - (o3 ? 1 : 0); ao.push(q);
            let r = 0, g = 0, b = 0, k = 0, s = 0, m = 0;
            for (const p of [[X, Y, Z], p1, p2, o1 && o2 ? null : p3]) { if (!p) continue; if (!inr(...p)) { k += 15; s++; m++; continue; } const j = ix(...p); if (op[j]) continue; r += L[0][j]; g += L[1][j]; b += L[2][j]; k += L[3][j]; s += lit(...p); m++; }
            if (!m) m = 1;
            const u = f < 2 ? C[0] : f < 4 ? (f === 2 ? C[0] : 1 - C[0]) : (f === 4 ? 1 - C[2] : C[2]), v = f < 2 ? C[2] : 1 - C[1];
            vert(x + C[0], y + C[1], z + C[2], u, v, l, f, q * 85, s / m * 255, r / m * 17, g / m * 17, b / m * 17, k / m * 17, e);
          }
          quad(ao[0] + ao[2] < ao[1] + ao[3]);
        }
      } else {
        const j = ix(x, y, z), r = L[0][j] * 17, g = L[1][j] * 17, b = L[2][j] * 17, k = L[3][j] * 17, s = lit(x, y, z) * 255;
        if (D.plant) { const l = D.l[1]; for (const [x0, z0, x1, z1] of [[.1, .1, .9, .9], [.9, .1, .1, .9]]) for (const f of [0, 1]) { const [ax, az, bx, bz] = f ? [x1, z1, x0, z0] : [x0, z0, x1, z1]; vert(x + ax, y, z + az, 0, 1, l, 0, 255, s, r, g, b, k, e); vert(x + bx, y, z + bz, 1, 1, l, 0, 255, s, r, g, b, k, e); vert(x + bx, y + 1, z + bz, 1, 0, l, 0, 255, s, r, g, b, k, e); vert(x + ax, y + 1, z + az, 0, 0, l, 0, 255, s, r, g, b, k, e); quad(false); } }
        else for (const bx of D.boxes) for (let f = 0; f < 6; f++) {
          const [nn, cs] = F[f], l = D.l[f === 0 ? 0 : f === 1 ? 2 : 1];
          const edge = f === 0 ? bx[4] === 16 : f === 1 ? bx[1] === 0 : f === 2 ? bx[5] === 16 : f === 3 ? bx[2] === 0 : f === 4 ? bx[3] === 16 : bx[0] === 0;
          if (edge && inr(x + nn[0], y + nn[1], z + nn[2]) && op[ix(x + nn[0], y + nn[1], z + nn[2])]) continue;
          for (const C of cs) { const q = [bx[C[0] ? 3 : 0] / 16, bx[C[1] ? 4 : 1] / 16, bx[C[2] ? 5 : 2] / 16], u = f < 2 ? q[0] : f < 4 ? (f === 2 ? q[0] : 1 - q[0]) : (f === 4 ? 1 - q[2] : q[2]), v = f < 2 ? q[2] : 1 - q[1]; vert(x + q[0], y + q[1], z + q[2], u, v, l, f, 235, s, r, g, b, k, e); }
          quad(false);
        }
      }
    }
    const G = new THREE.BufferGeometry(), at = (nm, arr, k, nrm) => G.setAttribute(nm, new THREE.BufferAttribute(arr.slice(0, n * k), k, nrm));
    at('position', P, 3); at('aT', T, 3); at('aA', A, 4, true); at('aL', B, 4, true); G.setIndex(new THREE.BufferAttribute(new Uint32Array(idx), 1)); G.computeBoundingSphere(); this.a = null;
    return G;
  }
}

/* ---------- Schattierer ---------- */
const GLSL_V = `precision highp float;precision highp sampler2DArray;
uniform vec3 uSunCol,uSkyCol,uFogA,uFogB,uSunDir;uniform vec4 uFog,uNet;uniform float uTime,uBlock,uPw,uNetI;
vec3 fogc(vec3 c,vec3 wp,vec3 cam){vec3 v=wp-cam;float d=length(v);v/=d;float f=1.-exp(-pow(d*uFog.x,1.6));float hb=clamp((uFog.y-wp.y)*uFog.z,0.,1.);f=max(f,hb*hb*uFog.w);
vec3 fc=mix(uFogA,uFogB,pow(max(dot(v,normalize(uSunDir)),0.),3.));return mix(c,fc,clamp(f,0.,1.));}
float strom(vec3 p){return 1.-smoothstep(uPw-9.,uPw+9.,length(p.xz-vec2(0.,-60.)));}
float hN(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
`;
const GLSL_COMMON = GLSL_V + `/* Cyberspace: Welt als Drahtgitter mit fallendem Code; uv = Lage auf der Blockseite, k = 1 im Netz, y = Rand der Welle */
vec2 netk(vec3 p){float d=length(p-uNet.xyz);return vec2(step(d,uNet.w)*step(uNetI,d),exp(-abs(d-uNet.w)*.7)*step(.5,uNet.w)+exp(-abs(d-uNetI)*.7)*step(.5,uNetI));}
vec3 netz(vec3 c,vec3 p,vec2 uv,float ly,vec3 cam){vec2 k=netk(p);if(k.x+k.y<.002)return c;float d=length(p-cam);vec2 g=abs(uv-.5);vec2 fw=max(fwidth(uv)*1.2,vec2(.05));vec2 q=smoothstep(vec2(.5)-fw,vec2(.5),g);float l=max(q.x,q.y)*clamp(1.6-max(fw.x,fw.y)*3.,0.12,1.);
vec3 a=mix(vec3(0.,.85,1.),vec3(1.,.06,.55),smoothstep(-6.,34.,p.y));float col=hN(floor(p.xz+.01)+7.),z=fract(p.y*.06+uTime*(.18+.3*col)+col*9.);float code=smoothstep(.72,1.,z)*step(.35,hN(vec2(floor(p.y*2.)+floor(uTime*3.+col*7.),floor((p.x+p.z)*2.))))*.9;
code*=clamp(1.25-d*.008,.25,1.);vec3 n=dot(c,vec3(.3,.6,.1))*a*.35+a*(l*(.55+.5*code)+code*.35+.012);n*=exp(-d*.006);return mix(c,n,k.x)+vec3(.5,1.,1.)*k.y*1.4;}`;
const U = { uSunCol: { value: new THREE.Vector3() }, uSkyCol: { value: new THREE.Vector3() }, uFogA: { value: new THREE.Vector3() }, uFogB: { value: new THREE.Vector3() }, uSunDir: { value: new THREE.Vector3(0, 1, 0) }, uFog: { value: new THREE.Vector4() }, uTime: { value: 0 }, uBlock: { value: 1 }, uPL: { value: [0, 1, 2, 3, 4, 5].map(() => new THREE.Vector4(0, 0, 0, 1)) }, uPC: { value: [0, 1, 2, 3, 4, 5].map(() => new THREE.Vector3()) }, uTex: { value: null }, uRes: { value: new THREE.Vector2() }, uNet: { value: new THREE.Vector4(0, 0, 0, 0) }, uNP: { value: Array.from({ length: 10 }, () => new THREE.Vector4()) }, uNS: { value: Array.from({ length: 10 }, () => new THREE.Vector4()) }, uNC: { value: Array.from({ length: 10 }, () => new THREE.Vector3()) }, uNetI: { value: 0 }, uPw: { value: 1e4 } };
/* Bewegliche Lichtquelle: light(0..5, x, y, z, Reichweite, [r,g,b]); jedes Bild neu setzen, sonst aus */
function light(i, x, y, z, r, c) { U.uPL.value[i].set(x, y, z, r); U.uPC.value[i].set(...c); }
function lightsOff() { for (const c of U.uPC.value) c.set(0, 0, 0); }
const VERT = (inst, vi) => `${GLSL_V}
${inst ? 'in vec4 iL;' : 'in vec3 aT;in vec4 aA;in vec4 aL;'}
uniform vec4 uSway;uniform vec3 uSwayDir;out vec3 vN;
out vec3 vT;out vec4 vL;out vec3 vS;out vec3 vW;out vec3 vP;
void main(){${inst ? 'mat4 M=modelMatrix*instanceMatrix;vec3 n=normalize(mat3(M)*normal);vT=vec3(uv.x,1.-uv.y,iL.x);vL=vec4(0.,0.,0.,.8);float sun=1.,ao=1.;vS.z=iL.y;vP=vec3(0.);' :
  `mat4 M=modelMatrix${vi ? '*instanceMatrix' : ''};int f=int(aA.x*255.+.5);vec3 n=f==0?vec3(0,1,0):f==1?vec3(0,-1,0):f==2?vec3(0,0,1):f==3?vec3(0,0,-1):f==4?vec3(1,0,0):vec3(-1,0,0);n=normalize(mat3(M)*n);vT=aT;vL=aL;float sun=aA.z,ao=aA.y;vS.z=aA.w;vP=position;`}
 vec4 w=M*vec4(position,1.);if(uSway.x!=0.){float q=max(0.,(position.y-uSway.w))*uSway.x;w.xyz+=uSwayDir*q*(sin(uTime*uSway.z+(w.x+w.z)*uSway.y)+.35*sin(uTime*uSway.z*2.3+w.x*uSway.y*1.7+w.y*.3));}vW=w.xyz;vN=n;vS.x=sun*max(dot(n,normalize(uSunDir)),0.);vS.y=(.45+.55*ao)*(.72+.28*n.y+.1*abs(n.z));gl_Position=projectionMatrix*viewMatrix*w;}`;
const FRAG = `${GLSL_COMMON}
uniform sampler2DArray uTex;uniform float uEmit,uOwn,uWet,uBlockK;uniform vec4 uNP[10],uNS[10];uniform vec3 uNC[10];
float nz(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hN(i),hN(i+vec2(1,0)),f.x),mix(hN(i+vec2(0,1)),hN(i+1.),f.x),f.y);}
/* Nasser Boden: spiegelt die großen Leuchtflächen (Rechtecke uNP/uNS/uNC), Pfützen auf dem 16er-Raster */
vec3 nass(vec3 w,vec3 cam,float pw){vec2 g=floor(w.xz*16.)/16.;float pf=smoothstep(.50,.56,nz(g*.21+3.)*.7+nz(g*.9)*.3);vec3 V=normalize(w-cam);
vec2 rc=floor(w.xz*1.2),rf=fract(w.xz*1.2)-.5;float rh=hN(rc),rt=fract(uTime*(.9+rh*.5)+rh*7.),rd=length(rf-(vec2(hN(rc+3.),hN(rc+8.))-.5)*.5),ring=smoothstep(.05,0.,abs(rd-rt*.34))*(1.-rt);
vec2 wob=(vec2(nz(w.xz*2.3+uTime*.9),nz(w.zx*2.3-uTime*.8+9.))-.5);vec3 n=normalize(vec3(wob.x*mix(.11,.03,pf)+rf.x*ring*.5,1.,wob.y*mix(.11,.03,pf)+rf.y*ring*.5));vec3 r=reflect(V,n);r.y=abs(r.y)+.001;float rough=mix(.16,.035,pf);
vec3 s=mix(vec3(.10,.025,.10),vec3(.012,.02,.05),smoothstep(0.,.5,r.y));
for(int i=0;i<10;i++){vec4 P=uNP[i],S=uNS[i];float ax=P.w<.5?r.z:r.x,t=(P.w<.5?P.z-w.z:P.x-w.x)/(abs(ax)<1e-4?1e-4:ax);if(t<=0.||S.x<=0.)continue;vec3 h=w+r*t;vec2 d=abs((P.w<.5?h.xy:h.zy)-(P.w<.5?P.xy:P.zy))-S.xy;float q=rough*t+.12;s+=uNC[i]*mix(pw,1.,S.z)*smoothstep(q,-q,d.x)*smoothstep(q*2.6,-q*1.2,d.y)*min(1.,min(S.x,S.y)/(q*.7)+.12);}
float fr=.05+.95*pow(1.-max(-V.y,0.),4.);return s*mix(.32,1.25,pf)*(.22+.9*fr);}uniform vec4 uRev,uPL[6];uniform vec3 uPC[6],uTint;uniform vec4 uCut;in vec3 vN;in vec3 vT;in vec4 vL;in vec3 vS;in vec3 vW;in vec3 vP;out vec4 o;
void main(){vec4 t=texture(uTex,vec3(vT.xy,floor(vT.z+.5)));if(t.a<.45)discard;if(uCut.w<1e4&&dot(vP,uCut.xyz)>uCut.w)discard;vec3 c=pow(t.rgb,vec3(2.2))*uTint;
float rv=uRev.w>1e4?1.:smoothstep(0.,14.,uRev.w-dot(vP,uRev.xyz));
float pw=max(uOwn,strom(vW));rv*=pw;vec3 bl=pow(vL.rgb,vec3(2.))*uBlock*uBlockK*rv;float sk=pow(vL.a,1.6);
vec3 l=uSkyCol*sk*vS.y+uSunCol*vS.x+bl*(.35+.65*vS.y);
for(int i=0;i<6;i++){vec3 q=uPL[i].xyz-vW;float d=length(q),a=max(0.,1.-d/uPL[i].w);l+=uPC[i]*a*a*(.25+.75*max(0.,dot(vN,q/max(d,.01))))*(.4+.6*vS.y);}
vec3 e=c*vS.z*uEmit*rv;vec3 rf=uWet>0.&&vN.y>.6&&vS.z<.05?nass(vW,cameraPosition,pw)*uWet:vec3(0.);vec3 oc=fogc(c*l*(uWet>0.&&vN.y>.6?.8:1.)+e*2.6+rf,vW,cameraPosition);vec3 nc=netz(oc,vW,vT.xy,vT.z,cameraPosition);if(uOwn>.5&&netk(vW).x>.5)nc=dot(nc,vec3(.34))*vec3(2.6,.22,.16)+e*1.4;o=vec4(uOwn>1.5?oc:nc,1.);}`;
const allMats = [];
function blockMat(inst, vi) { const m = new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, vertexShader: VERT(inst, vi), fragmentShader: FRAG, uniforms: { ...U, uEmit: { value: 1 }, uOwn: { value: 0 }, uBlockK: { value: .55 }, uWet: { value: 0 }, uRev: { value: new THREE.Vector4(0, 0, 0, 1e5) }, uCut: { value: new THREE.Vector4(0, 0, 0, 1e5) }, uTint: { value: new THREE.Vector3(1, 1, 1) }, uSway: { value: new THREE.Vector4(0, .1, 1, 0) }, uSwayDir: { value: new THREE.Vector3(1, 0, .4) } }, side: THREE.FrontSide }); m.raw = 1; return m; }
function vmesh(v, sun) { const m = new THREE.Mesh(v instanceof Vox ? v.mesh(sun) : v, blockMat(false)); m.u = m.material.uniforms; return m; }
/* Fertiges Voxelmodell n-mal: fn(i, t, dummy) setzt Lage, scale 0 = unsichtbar */
function voxes(v, n, fn, sun) { const m = new THREE.InstancedMesh(v instanceof Vox ? v.mesh(sun) : v, blockMat(false, 1), n), dm = new THREE.Object3D(); m.frustumCulled = false; m.u = m.material.uniforms; m.tick = t => { for (let i = 0; i < n; i++) { dm.position.set(0, 0, 0); dm.rotation.set(0, 0, 0); dm.scale.setScalar(1); fn(i, t, dm); dm.updateMatrix(); m.setMatrixAt(i, dm.matrix); } m.instanceMatrix.needsUpdate = true; }; return m; }
/* Fliegende Einzelblöcke: names je Stück, fn(i,t,dummy) setzt Lage */
function cubes(names, emit, fn) {
  const g = new THREE.BoxGeometry(1, 1, 1), m = new THREE.InstancedMesh(g, blockMat(true), names.length), l = new Float32Array(names.length * 4), dm = new THREE.Object3D();
  names.forEach((n, i) => { const D = DEFS[blockId(n)]; l[i * 4] = D.l[1]; l[i * 4 + 1] = typeof emit === 'function' ? emit(i) : emit; });
  g.setAttribute('iL', new THREE.InstancedBufferAttribute(l, 4)); m.frustumCulled = false; m.u = m.material.uniforms;
  m.tick = t => { for (let i = 0; i < names.length; i++) { dm.position.set(0, 0, 0); dm.rotation.set(0, 0, 0); dm.scale.setScalar(1); fn(i, t, dm); dm.updateMatrix(); m.setMatrixAt(i, dm.matrix); } m.instanceMatrix.needsUpdate = true; };
  return m;
}
/* Bewegte Voxel-Fläche (Meer, Lava, Schlamm): Raster aus Säulen, Höhe kommt aus GLSL.
   liquid({ w, d, cell, tex, height, color, emit })  height: GLSL-Rumpf von float H(vec2 p) mit p in Weltblöcken, uTime, uA/uB (vec4, frei belegbar), muss return enthalten.
   color: GLSL-Zeilen, die vec3 c (Texturfarbe, linear) und vec3 e (Eigenleuchten) aus p (Zellmitte), h (Höhe), top (1 Oberseite, 0 Seite) verändern. Höhe auf ganze/halbe Stufen runden sieht nach Blöcken aus. */
function liquid({ w = 200, d = 200, cell = 2, tex = 'water_still', height, color = '', step = .5, spec = 1 }) {
  const nx = Math.round(w / cell), nz = Math.round(d / cell), P = [], C = [], K = [], I = []; let n = 0;
  const q = (x, z, ax, az, a, b, k) => { for (const [px, pz, up] of [[a[0], a[1], 1], [b[0], b[1], 1], [b[0], b[1], 0], [a[0], a[1], 0]]) { P.push(px, 0, pz); C.push(x, z, up ? x : x + ax, up ? z : z + az); K.push(k); } I.push(n, n + 1, n + 2, n, n + 2, n + 3); n += 4; };
  for (let j = 0; j < nz; j++) for (let i = 0; i < nx; i++) { const x0 = i * cell - w / 2, z0 = j * cell - d / 2, x1 = x0 + cell, z1 = z0 + cell, x = x0 + cell / 2, z = z0 + cell / 2; for (const [px, pz] of [[x0, z1], [x1, z1], [x1, z0], [x0, z0]]) { P.push(px, 0, pz); C.push(x, z, x, z); K.push(0); } I.push(n, n + 1, n + 2, n, n + 2, n + 3); n += 4; if (i < nx - 1) q(x, z, cell, 0, [x1, z0], [x1, z1], 1); if (j < nz - 1) q(x, z, 0, cell, [x0, z1], [x1, z1], 2); }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(P), 3)); g.setAttribute('aC', new THREE.BufferAttribute(new Float32Array(C), 4)); g.setAttribute('aK', new THREE.BufferAttribute(new Float32Array(K), 1)); g.setIndex(new THREE.BufferAttribute(new Uint32Array(I), 1));
  const HF = `uniform vec4 uA,uB;float H0(vec2 p){${height}}float H(vec2 p){float s=${step.toFixed(3)};return s>0.?floor(H0(p)/s+.5)*s:H0(p);}`;
  const m = new THREE.Mesh(g, new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, side: THREE.DoubleSide, uniforms: { ...U, uA: { value: new THREE.Vector4() }, uB: { value: new THREE.Vector4() }, uEmit: { value: 1 } },
    vertexShader: `${GLSL_V}${SKYLIB}${HF}in vec4 aC;in float aK;out vec3 vW,vN,vP;out vec2 vC;out float vH,vK;void main(){float a=H(aC.zw),b=H(aC.xy);vec3 p=position;p.y=a;vH=max(a,b);vK=aK;vC=aC.xy;vN=vec3(0,1,0);if(aK>.5){vec4 o=aC;float s=0.;}vec4 w=modelMatrix*vec4(p,1.);vW=w.xyz;vP=p;gl_Position=projectionMatrix*viewMatrix*w;}`,
    fragmentShader: `${GLSL_COMMON}${SKYLIB}uniform sampler2DArray uTex;uniform vec4 uA,uB,uPL[6];uniform vec3 uPC[6];uniform float uEmit;in vec3 vW,vN,vP;in vec2 vC;in float vH,vK;out vec4 o;void main(){float top=vK<.5?1.:0.;vec3 n=top>.5?vec3(0,1,0):normalize(cross(dFdx(vW),dFdy(vW)));vec3 V=normalize(cameraPosition-vW);if(dot(n,V)<0.)n=-n;vec2 uv=top>.5?vP.xz:vK<1.5?vP.zy:vP.xy;vec3 c=pow(texture(uTex,vec3(fract(uv),@LAY@.)).rgb,vec3(2.2)),e=vec3(0.);vec2 p=vC;float h=vH;{${color}}
vec3 S=normalize(uSunDir),l=uSkyCol*(top>.5?1.:.62)+uSunCol*max(dot(n,S),0.)*.9;for(int i=0;i<6;i++){vec3 q=uPL[i].xyz-vW;float d=length(q),a=max(0.,1.-d/uPL[i].w);l+=uPC[i]*a*a*(.3+.7*max(0.,dot(n,q/max(d,.01))));}
vec3 r=reflect(-V,n);float sp=pow(max(dot(r,S),0.),24.)*${spec.toFixed(2)}*top;o=vec4(fogc(c*l+uSunCol*sp*.35+e*uEmit*2.6,vW,cameraPosition),1.);}`.replace('@LAY@', LAYER[tex] ?? 0) }));
  m.frustumCulled = false; m.u = m.material.uniforms; return m;
}
/* Blitz: gezackte Kette leuchtender Würfel von a nach b; tick(k) mit k = 0..1 seit Zündung (1 = weg) */
function bolt(n = 46, name = 'white_concrete', emit = 5) { const sd = Array.from({ length: n }, (_, i) => [hash(i, 1, 9) - .5, hash(i, 2, 9) - .5, hash(i, 3, 9)]), m = cubes(Array.from({ length: n * 2 }, () => name), emit, (i, t, o) => { const main = i < n, j = main ? i : i - n, f = main ? j / n : .3 + .5 * (j / n) * m.br, z = (q) => { let x = 0, y = 0; for (let k = 1; k <= 4; k++) { const c = q * n / (k * 3), a = Math.floor(c), h = (u, s) => hash(u, k, s + m.seed) - .5; x += mixn(h(a, 1), h(a + 1, 1), c - a) * k; y += mixn(h(a, 2), h(a + 1, 2), c - a) * k; } return [x * m.amp, y * m.amp]; }, [dx, dz] = z(f), off = main ? 0 : (j / n) * 16 * (hash(m.seed, 5, 5) > .5 ? 1 : -1), e = Math.sin(Math.min(1, f) * Math.PI) ** .4; o.position.set(mixn(m.a[0], m.b[0], f) + dx * e + off, mixn(m.a[1], m.b[1], f), mixn(m.a[2], m.b[2], f) + dz * e + off * .4); const len = Math.hypot(m.a[0] - m.b[0], m.a[1] - m.b[1], m.a[2] - m.b[2]) / n, s = m.on ? (main ? 1 : .55) * m.w * m.k : .0001; o.scale.set(s, m.on ? len * (main ? 1.25 : .6) : .0001, s); }); m.a = [0, 60, 0]; m.b = [0, 0, 0]; m.amp = 2.2; m.w = .7; m.k = 1; m.br = 1; m.seed = 1; m.on = false; m.fire = k => { m.on = k >= 0 && k < 1; m.visible = m.on; if (m.on) { m.k = 1 - k * k; m.tick(0); } }; m.visible = false; return m; }
/* Kleine Kämpferfigur als Größenvergleich (Beine, Körper, Arme, Kopf, Schwert): fighter(['red_concrete','blue_concrete']); f.pose(x, y, z, Blickrichtung, t, lauf 0..1, hieb 0..1) */
function fighter(col = 'red_concrete', legs = 'gray_concrete', sword = 'light_blue_concrete') { const g = new THREE.Group(), part = (n, w, h, d, x, y, z, py) => { const q = cubes([n], 0, (i, t, o) => { o.position.set(0, py, 0); o.scale.set(w, h, d); }); q.tick(0); q.position.set(x, y, z); g.add(q); return q; }; const lg = [-1, 1].map(s => part(legs, .24, .72, .25, s * .125, .72, 0, -.36)); part(col, .5, .72, .26, 0, 1.08, 0, 0); const ar = [-1, 1].map(s => part(col, .23, .7, .24, s * .375, 1.4, 0, -.3)); part('smooth_sandstone', .48, .48, .48, 0, 1.68, 0, 0); part('dark_oak_planks', .5, .16, .5, 0, 1.87, 0, 0); const sw = part(sword, .08, .95, .16, 0, -.6, .1, .45); sw.rotation.x = 1.9; ar[1].add(sw); g.pose = (x, y, z, r, t, run = 0, hit = 0) => { g.position.set(x, y, z); g.rotation.y = r; lg.forEach((l, i) => l.rotation.x = Math.sin(t * 9 + i * Math.PI) * .8 * run); ar[0].rotation.x = Math.sin(t * 9) * .8 * run; ar[1].rotation.x = -.35 - hit * 1.7 + Math.sin(t * 9 + Math.PI) * .4 * run; }; return g; }
/* Leuchtflächen (additiv): Lichtkegel, Strahlen */
function beam(geo, col, frag) { const m = new THREE.Mesh(geo, new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, side: THREE.DoubleSide, uniforms: { ...U, uK: { value: 1 }, uC: { value: new THREE.Vector3(...col) } }, vertexShader: 'out vec2 vU;out vec3 vW;void main(){vU=uv;vec4 w=modelMatrix*vec4(position,1.);vW=w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}', fragmentShader: `precision highp float;uniform float uTime,uK;uniform vec3 uC;in vec2 vU;in vec3 vW;out vec4 o;void main(){float a=0.;${frag}o=vec4(uC*a*uK,0.);}` })); m.u = m.material.uniforms; m.renderOrder = 5; return m; }
const SKYLIB = `float h2(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float n2(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h2(i),h2(i+vec2(1,0)),f.x),mix(h2(i+vec2(0,1)),h2(i+1.),f.x),f.y);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<4;i++){s+=a*n2(p);p=p*2.03+7.1;a*=.5;}return s;}
float stars(vec3 d,float k){vec3 a=abs(d);vec2 p=a.y>a.x&&a.y>a.z?d.xz/a.y+3.:a.x>a.z?d.yz/a.x+9.:d.xy/a.z+17.;p*=k;vec2 c=floor(p);float r=h2(c);vec2 q=abs(fract(p)-.5-.3*vec2(h2(c+3.)-.5,h2(c+9.)-.5));return step(.93,r)*step(max(q.x,q.y),.05+.06*h2(c+5.))*(.4+1.6*h2(c+1.));}`;
function skyMesh(body) {
  const m = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, depthWrite: false, depthTest: false, uniforms: { ...U, uInv: { value: new THREE.Matrix4() }, uS: { value: new THREE.Vector4(1, 1, 0, 0) } }, vertexShader: 'uniform mat4 uInv;out vec3 vD;void main(){vec4 a=uInv*vec4(position.xy,1.,1.);vD=a.xyz/a.w-cameraPosition;gl_Position=vec4(position.xy,1.,1.);}', fragmentShader: `${GLSL_COMMON}${SKYLIB}uniform vec4 uS;in vec3 vD;out vec4 o;void main(){vec3 d=normalize(vD);vec3 c=vec3(0.);${body}o=vec4(c,1.);}` }));
  m.frustumCulled = false; m.renderOrder = -10; m.u = m.material.uniforms; return m;
}
function loadTex(img) { const c = document.createElement('canvas'); c.width = img.width; c.height = img.height; const x = c.getContext('2d', { willReadFrequently: true }); x.drawImage(img, 0, 0); const n = TEX.length, b = new Uint8Array(n * 1024); for (let i = 0; i < n; i++) b.set(x.getImageData(i % 16 * 16, (i / 16 | 0) * 16, 16, 16).data, i * 1024); const t = new THREE.DataTexture2DArray(b, 16, 16, n); t.format = THREE.RGBAFormat; t.type = THREE.UnsignedByteType; t.magFilter = THREE.NearestFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.needsUpdate = true; U.uTex.value = t; }

/* Nachbearbeitung: Leuchten, Tonwerte, Vignette */
class Post {
  constructor(r) {
    this.r = r; const ok = r.getContext().getExtension('EXT_color_buffer_float') || r.getContext().getExtension('EXT_color_buffer_half_float');
    const o = { type: ok ? THREE.HalfFloatType : THREE.UnsignedByteType, minFilter: THREE.LinearFilter, magFilter: THREE.LinearFilter };
    this.main = new THREE.WebGLMultisampleRenderTarget(4, 4, o); this.main.samples = 4;
    this.b = [0, 1, 2, 3].map(() => new THREE.WebGLRenderTarget(4, 4, { ...o, depthBuffer: false }));
    const q = (f, u) => new THREE.ShaderMaterial({ depthTest: false, depthWrite: false, uniforms: u, vertexShader: 'varying vec2 v;void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}', fragmentShader: 'precision highp float;varying vec2 v;' + f });
    this.blur = q('uniform sampler2D t;uniform vec2 s;uniform float k;void main(){vec3 c=vec3(0.);float w=0.;for(int i=-6;i<=6;i++){float g=exp(-float(i*i)/14.);vec3 a=texture2D(t,v+s*float(i)).rgb;if(k>0.){float l=max(a.r,max(a.g,a.b));a*=smoothstep(k,k*2.2,l);a=min(a,vec3(6.));}c+=a*g;w+=g;}gl_FragColor=vec4(c/w,1.);}', { t: { value: null }, s: { value: new THREE.Vector2() }, k: { value: 0 } });
    this.fin = q('uniform sampler2D t,b1,b2;uniform float dim,exp0,flash,bl,ca,gl,gs;uniform vec3 fcol;float hh(float x){return fract(sin(x*91.7+gs*13.1)*4758.5);}vec3 aces(vec3 x){return clamp(x*(2.51*x+.03)/(x*(2.43*x+.59)+.14),0.,1.);}void main(){vec2 w=v,z=(v-.5)*ca*(.3+2.*dot(v-.5,v-.5));if(gl>0.){float r=floor(v.y*22.),q=hh(r);if(q>1.-gl*.45)w.x+=(hh(r+40.)-.5)*.22*gl;z.x+=.012*gl;}vec3 c=vec3(texture2D(t,w+z).r,texture2D(t,w).g,texture2D(t,w-z).b)+(texture2D(b1,v).rgb*.55+texture2D(b2,v).rgb*.7)*bl;c=aces(c*exp0);float g=dot(c,vec3(.3,.59,.11));c=max(vec3(0.),mix(vec3(g),c,1.14));vec2 q=v-.5;c*=1.-dot(q,q)*.75;c+=fcol*fcol*flash*(.045+c*1.5);c=min(c,1.);c*=dim;gl_FragColor=vec4(pow(c,vec3(1./2.2)),1.);}', { t: { value: null }, b1: { value: null }, b2: { value: null }, dim: { value: 1 }, bl: { value: 1 }, exp0: { value: 1 }, ca: { value: 0 }, gl: { value: 0 }, gs: { value: 0 }, flash: { value: 0 }, fcol: { value: new THREE.Vector3(1, 1, 1) } });
    this.s = new THREE.Scene(); this.q = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), this.blur); this.q.frustumCulled = false; this.s.add(this.q); this.c = new THREE.Camera();
  }
  size(w, h) { this.w = w; this.h = h; this.main.setSize(w, h); const a = Math.max(2, w >> 2), b = Math.max(2, h >> 2); this.b[0].setSize(a, b); this.b[1].setSize(a, b); this.b[2].setSize(Math.max(1, a >> 2), Math.max(1, b >> 2)); this.b[3].setSize(Math.max(1, a >> 2), Math.max(1, b >> 2)); }
  pass(src, dst, x, y, k) { const u = this.blur.uniforms; u.t.value = src.texture; u.s.value.set(x / src.width, y / src.height); u.k.value = k; this.q.material = this.blur; this.r.setRenderTarget(dst); this.r.render(this.s, this.c); }
  render(scene, cam) {
    const r = this.r, b = this.b; r.setRenderTarget(this.main); r.clear(); r.render(scene, cam);
    this.pass(this.main, b[0], 2, 0, .75); this.pass(b[0], b[1], 0, 1, 0); this.pass(b[1], b[0], 1, 0, 0);
    this.pass(b[0], b[2], 2, 0, 0); this.pass(b[2], b[3], 0, 1, 0); this.pass(b[3], b[2], 1, 0, 0); 
    const u = this.fin.uniforms; u.t.value = this.main.texture; u.b1.value = b[0].texture; u.b2.value = b[2].texture; this.q.material = this.fin; r.setRenderTarget(null); r.render(this.s, this.c);
  }
}
