'use strict';
/* Kippstadt: eine aufgerollte Stadt. Alles ist in flachen Koordinaten (u quer, h hoch, z längs) gebaut und in Platten zerschnitten, die an Scharnieren hochklappen. */
{
const HW = 32, PW = 20, NP = 5, TOP = HW + NP * PW, LOOP = 2 * (TOP + HW), HGT = PW * [30, 60, 90, 120, 150].reduce((s, a) => s + Math.sin(a * PI / 180), 0);
const SEC = [-104, -77, -19, 21, 60], TRK = [-50, 13, 29], SLAM = 8.5;
const SUN = [.62, .5, .6], MOON = [.45, .8, .5];
/* Zusatzformen: an einer Zellseite anliegende Läden, Geländer, Markisen, Gleise */
const turn = q => q.map(([x0, y0, z0, x1, y1, z1]) => [16 - z1, y0, x0, 16 - z0, y1, x1]);
for (const [n, b] of [['kpw', [[0, 0, 0, 16, 16, 2]]], ['kpr', [[0, 11, 0, 16, 13, 2], [7, 0, 0, 9, 11, 2]]], ['kpa', [[0, 9, 0, 16, 12, 8], [0, 4, 8, 16, 7, 16]]]]) { let q = b; for (const d of 'nesw') { SHAPE[n + d] = q; q = turn(q); } }
SHAPE.kpgx = [[0, 0, 5, 16, 2, 9]]; SHAPE.kpbox = [[0, 0, 0, 16, 7, 16]]; SHAPE.kpstem = [[7, 0, 7, 9, 16, 9]];
const DIR = 'nesw', cache = {};
const rotName = (s, r) => { const k = s + r; return cache[k] || (cache[k] = s.replace(/>([nesw])/, (m, c) => DIR[(DIR.indexOf(c) + r) % 4])); };
/* Schreibt in Hauskoordinaten: a entlang der Front, b Tiefe, Front bei b = d-1 */
const local = (v, x0, z0, w, d, r) => (a, y, b, s) => { const [x, z] = r === 0 ? [x0 + a, z0 + b] : r === 1 ? [x0 + d - 1 - b, z0 + a] : r === 2 ? [x0 + w - 1 - a, z0 + d - 1 - b] : [x0 + b, z0 + w - 1 - a]; if (s === null) { v.set(x, y, z, 0); return; } s = pick(s, hash(x, y, z)); v.set(x, y, z, rotName(s, r)); };
const WIN = { 5: [1, 3], 6: [1, 4], 7: [1, 3, 5], 8: [1, 3, 4, 6], 9: [1, 4, 7], 10: [1, 2, 4, 5, 7, 8], 11: [1, 3, 5, 7, 9], 12: [1, 4, 7, 10], 13: [2, 4, 6, 8, 10], 14: [1, 4, 6, 7, 9, 12] };
const ST = [
  { w: 'smooth_sandstone:3,sandstone:1', t: 'quartz_block', c: 'quartz_block', s: 'oxidized_cut_copper' },
  { w: 'white_terracotta:3,calcite:1', t: 'stripped_dark_oak_log', c: 'dark_oak_log', s: 'dark_oak_planks', timber: 1 },
  { w: 'bricks:5,terracotta:1', t: 'smooth_sandstone', c: 'cut_sandstone', s: 'birch_planks' },
  { w: 'yellow_terracotta:2,stripped_oak_log:1', t: 'smooth_sandstone', c: 'sandstone', s: 'warped_planks' },
  { w: 'mud_bricks:4,packed_mud:1', t: 'cut_sandstone', c: 'cut_sandstone', s: 'spruce_planks' },
  { w: 'white_concrete_powder:2,quartz_bricks:3', t: 'cut_copper', c: 'quartz_pillar', s: 'oxidized_copper' },
  { w: 'pink_terracotta:1,terracotta:1', t: 'smooth_sandstone', c: 'smooth_sandstone', s: 'dark_oak_planks' },
  { w: 'light_blue_terracotta:3,cyan_terracotta:.6', t: 'quartz_block', c: 'quartz_block', s: 'white_concrete' },
  { w: 'calcite:3,diorite:1', t: 'stripped_spruce_log', c: 'spruce_log', s: 'red_terracotta', timber: 1 }];
const RF = ['oxidized_cut_copper:5,weathered_cut_copper:1.2,oxidized_copper:1', 'cut_copper:4,exposed_cut_copper:2,copper_block:1', 'bricks:3,red_terracotta:2,terracotta:1', 'deepslate_tiles:5,cracked_deepslate_tiles:1', 'red_terracotta:3,mangrove_planks:2', 'dark_prismarine:3,oxidized_cut_copper:1', 'weathered_cut_copper:3,oxidized_cut_copper:2,exposed_cut_copper:1', 'orange_terracotta:2,terracotta:2,bricks:1'];
const LITW = 'shroomlight:3,glowstone:1.5,ochre:.7', DARKW = 'cyan_terracotta:1,gray_stained_glass:0,blue_terracotta:1', AWN = ['red_wool', 'green_wool', 'orange_wool', 'blue_wool', 'cyan_wool'], FLOW = 'red_tulip:1,poppy:1,azure_bluet:1,orange_tulip:1,pink_tulip:1,allium:1';

function house(v, x0, z0, w, d, r, R, o = {}) {
  const nt = o.nt ?? 0, S = ST[o.st ?? +pick(nt > .5 ? '7:3,2:2,4:2,8:1.5,5:1,6:.6' : '0:3,1:2.5,2:1.6,3:2.6,4:1.4,5:1,6:1.6,8:1', R())], rf = RF[o.rf ?? +pick(nt > .5 ? '3:3,5:3,0:2,6:1' : '1:3,2:3,7:3,4:2,0:1.6,3:.7', R())], fl = o.fl ?? 2 + (R() * 2.3 | 0), H = fl * 4, p = local(v, x0, z0, w, d, r), lit = o.lit ?? .5, hi = o.hi, shop = o.shop ?? R() < .45, shut = R() < (hi ? .7 : .35), aw = AWN[R() * AWN.length | 0], ww = WIN[w] || [1, w - 2], wd = WIN[d] || [1, d - 2];
  const glass = () => R() < lit ? LITW : DARKW;
  for (let y = 0; y < H; y++) for (let a = 0; a < w; a++) for (let b = 0; b < d; b++) {
    const fr = b === d - 1, bk = b === 0, sd = a === 0 || a === w - 1; if (!fr && !bk && !sd) { p(a, y, b, 'stone'); continue; }
    const q = y % 4, co = (fr || bk) && sd, i = fr || bk ? a : b, W = fr || bk ? ww : wd, win = W.includes(i) && !co;
    let m = y < 4 ? (S.timber ? 'stone_bricks:2,cobblestone:1' : 'polished_andesite:2,stone_bricks:2') : S.w;
    if (co) m = y < 1 ? 'stone_bricks' : S.c; else if (q === 3) m = S.t; else if (win && (q === 1 || q === 2)) m = null; else if (S.timber && y > 3 && !win && (i % 3 === 0 || (q === 0 && (i + y) % 5 === 0))) m = S.c;
    if (fr && y < 3 && shop && !co) m = a % 4 === 2 || y === 0 ? S.t : LITW;
    p(a, y, b, m || glass());
  }
  const ca = w >> 1; p(ca, 0, d - 1, 'dark_oak_planks'); p(ca, 1, d - 1, S.s); p(ca, 2, d - 1, LITW);
  if (shop) for (let a = 1; a < w - 1; a++) p(a, 3, d, (a % 2 ? aw : 'white_wool') + '|kpa>n');
  else { p(ca, 0, d, 'stone_bricks|slab'); if (hi || R() < .5) p(ca + 2 < w ? ca + 2 : 0, 2, d, 'lantern|hang'); }
  if (shut && !S.timber) for (let f = 1; f < fl; f++) for (const a of ww) for (const s of [-1, 1]) if (!ww.includes(a + s) && a + s > 0 && a + s < w - 1 && !(ww.includes(a + 2 * s) && s < 0)) { p(a + s, f * 4 + 1, d, S.s + '|kpw>n'); p(a + s, f * 4 + 2, d, S.s + '|kpw>n'); }
  if (R() < .6) for (const a of ww) if (R() < .7) { p(a, 4, d, 'spruce_planks|kpbox'); p(a, 5, d, FLOW); }
  if (fl > 2 && R() < .5) { const f = 8; for (let a = ca - 2; a <= ca + 2; a++) { p(a, f - 1, d, S.t); p(a, f - 1, d + 1, 'smooth_stone|slab'); p(a, f, d + 1, 'polished_blackstone|kpr>s'); p(a, f, d, a % 2 ? 'azalea_leaves|kpbox' : null); } }
  else if (fl > 1 && w > 7 && R() < .6) { // Erker
    const t = Math.min(H, 4 + 4 * (1 + (R() * (fl - 1) | 0))); for (let y = 4; y < t; y++) for (let a = ca - 1; a <= ca + 1; a++) for (let b = d; b < d + 2; b++) { const q = y % 4; p(a, y, b, q === 3 ? S.t : q && (a === ca && b === d + 1 || a !== ca && b === d) ? LITW : a === ca || b === d ? S.w : S.c); }
    for (let a = ca - 1; a <= ca + 1; a++) { p(a, 3, d, S.t); p(a, t, d, rf); p(a, t, d + 1, a === ca ? rf : rf.split(':')[0] + '|slab'); } p(ca, t + 1, d, rf);
  }
  /* Dächer */
  const kind = o.roof ?? pick('front:3,side:3,step:2,hip:2,mans:3,flat:1.6,dome:.7', R()); let ch = H + 3; const ln = kind === 'side' ? d : w;
  if (kind === 'flat') {
    for (let a = 0; a < w; a++) for (let b = 0; b < d; b++) { const e = a === 0 || b === 0 || a === w - 1 || b === d - 1; p(a, H, b, e ? S.t : (a + b) % 7 === 0 ? 'moss_block' : 'grass'); if (e) p(a, H + 1, b, (a + b) % 2 ? 'smooth_stone|slab' : 'azalea_leaves:1,flowering_azalea_leaves:1'); else if (R() < .35) p(a, H + 1, b, 'short_grass:3,' + FLOW); }
    for (const [a, b] of [[2, 2], [w - 3, 2], [2, d - 3], [w - 3, d - 3]]) for (let y = 1; y < 4; y++) p(a, H + y, b, 'spruce_log|post'); for (let a = 2; a < w - 2; a++) for (let b = 2; b < d - 2; b++) if (a % 2 || b === 2 || b === d - 3) p(a, H + 4, b, (a + b) % 3 ? 'spruce_planks|slab' : 'oak_leaves'); p(ca, H + 3, d >> 1, 'lantern|hang');
  } else if (kind === 'dome') {
    const r0 = Math.min(w, d) / 2, ax = (w - 1) / 2, bx = (d - 1) / 2; for (let a = 0; a < w; a++) for (let b = 0; b < d; b++) { p(a, H, b, S.t); const g = Math.hypot(a - ax, b - bx); for (let y = 1; y <= r0 + 3; y++) { const q = y < 3 ? r0 - .4 : Math.sqrt(Math.max(0, r0 * r0 - (y - 2.5) ** 2 * .85)); if (g <= q && (y <= r0 + 2)) p(a, H + y, b, y < 3 ? ((a + b) % 3 === 0 ? LITW : S.t) : Math.abs(a - ax) < .6 || Math.abs(b - bx) < .6 ? 'gold_block:1,cut_copper:2' : rf); } }
    const t = H + Math.ceil(r0) + 2, A = ax | 0, B = bx | 0; for (const [q, w2] of [[0, 0], [1, 0], [0, 1], [1, 1]]) { p(A + q, t, B + w2, S.t); p(A + q, t + 1, B + w2, LITW); p(A + q, t + 2, B + w2, rf); } p(A, t + 3, B, 'gold_block'); p(A, t + 4, B, 'gold_block|post');
  } else {
    const k = kind === 'mans' ? e => e <= 0 ? 0 : e <= 2 ? e * 2 : 4 + Math.floor((e - 2) * .5) : kind === 'step' || R() < .3 ? e => Math.floor(e * 1.5) : e => e, mx = Math.floor((ln + 1) / 2);
    for (let a = -1; a <= w; a++) for (let b = -1; b <= d; b++) {
      const ea = Math.min(a + 1, w - a), eb = Math.min(b + 1, d - b), e = kind === 'side' ? eb : kind === 'front' || kind === 'step' ? ea : Math.min(ea, eb), end = kind === 'side' ? a < 0 || a >= w : kind === 'hip' || kind === 'mans' ? false : b < 0 || b >= d;
      if (kind === 'step' && end) continue; const y1 = k(e), y0 = Math.max(0, k(e - 1)), wall = kind === 'side' ? a === 0 || a === w - 1 : b === 0 || b === d - 1, inn = a >= 0 && a < w && b >= 0 && b < d;
      if (inn) for (let y = 0; y < y1 - (y1 > y0 ? y1 - y0 - 1 : 0) - 1 + 1; y++) p(a, H + y, b, wall && kind !== 'hip' && kind !== 'mans' ? (y > 0 && y < 3 + (mx > 5 ? 2 : 0) && e === mx && ln % 2 || y === 1 && e === mx - 2 ? glass() : S.timber && (y + e) % 3 === 0 ? S.c : S.w) : 'stone');
      if (e === 0) p(a, H - 1, b, v2(rf, a, b) + '|top'); else for (let y = y0; y <= Math.max(y0, y1 - 1); y++) p(a, H + y, b, rf);
      if (kind === 'step' && inn && wall) for (let y = 0; y <= y1 + 1; y++) if (y >= y0) p(a, H + y, b, y === y1 + 1 ? S.t : S.w);
    }
    const tp = H + k(mx); ch = tp; if (kind === 'hip' || kind === 'front') p(kind === 'hip' ? w >> 1 : w >> 1, tp, kind === 'hip' ? d >> 1 : d - 1, 'gold_block|post');
    if (kind === 'side' || kind === 'mans') for (const a of w > 9 ? [2, w - 3] : [ca]) { const b = d - 1, y = H; for (let q = -1; q <= 1; q++) for (let c = 0; c < 2; c++) for (let j = 0; j < 3; j++) p(a + q, y + j, b - c, q ? S.t : j < 2 ? LITW : S.t); for (let q = -1; q <= 1; q++) for (let c = 0; c < 2; c++) p(a + q, y + 3, b - c, q ? rf.split(':')[0] + '|slab' : rf); }
  }
  if (kind !== 'dome') { const a = R() < .5 ? 1 : w - 2, b = 1 + (R() * 2 | 0); const h0 = kind === 'flat' ? H : H + 1, t = kind === 'flat' ? H + 3 : ch + 1; for (let y = h0; y <= t; y++) p(a, y, b, 'bricks:3,terracotta:1'); p(a, t + 1, b, 'stone_bricks|wall'); if (o.smoke) { const q = r === 0 ? [x0 + a, z0 + b] : r === 1 ? [x0 + d - 1 - b, z0 + a] : r === 2 ? [x0 + w - 1 - a, z0 + d - 1 - b] : [x0 + b, z0 + w - 1 - a]; o.smoke.push([q[0] + .5, t + 2, q[1] + .5]); } }
}
const v2 = (s, a, b) => pick(s, hash(a, 5, b));
const lamp = (v, x, z, h = 3) => { v.set(x, 0, z, 'polished_blackstone|wall'); for (let y = 1; y < h; y++) v.set(x, y, z, 'polished_blackstone|kpstem'); v.set(x, h, z, 'glowstone|lamp'); };
const LV = ['orange_poplar_leaves:2,yellow_poplar_leaves:2', 'oak_leaves:3,yellow_poplar_leaves:1', 'cherry_leaves', 'oak_leaves:2,azalea_leaves:1', 'red_poplar_leaves:1,orange_poplar_leaves:2'];
const baum = (v, x, z, R, n = R() * 5 | 0, s = 1) => { const h = 3 + R() * 2 * s | 0; for (let y = 0; y < h; y++) v.set(x, y, z, 'oak_log|thin'); const r = (1.9 + R() * .9) * s; v.ell(x, h + r * .6, z, r, r * .85, r, LV[n], 0, (a, b, c, d) => d < .55 || R() < .8); };
/* Uhrturm mit vier Zifferblättern, Mitte genau auf x = 0 (damit die obere Hälfte geteilt werden kann) */
function turm(v, cz, top, rf) {
  const s = 7, W = 'cut_sandstone:3,sandstone:2,smooth_sandstone:1,terracotta:.5', C = 'quartz_block';
  for (let y = 0; y < 25; y++) { const g = y > 11 && y < 24 ? 1 : 0, r = y === 0 || y === 11 || y === 24 ? s + 2 : s + g; for (let x = -r; x < r; x++) for (let z = -r; z < r; z++) { const ex = x === -r || x === r - 1, ez = z === -r || z === r - 1; let m = 'spruce_planks:3,copper_block:1,cut_copper:1,gold_block:.4'; if (ex || ez) { m = W; const i = ex ? z : x, q = Math.abs(i + .5); if (ex && ez || y === 0) m = C; else if (y === 11 || y === 24) m = 'cut_copper:3,copper_block:1'; else if (g === 0) { if (q > 5) m = 'quartz_pillar'; else if (Math.abs(q - 3) < .6 && y > 6 && y < 10) m = LITW; else if (y === 6 || y === 10) m = 'cut_sandstone'; } else if (q > 6) m = 'quartz_pillar'; else m = 'bricks:4,terracotta:1'; } v.set(x, y, cz + z, pick(m, hash(x, y, z))); } }
  for (let y = 0; y < 6; y++) for (let x = -3; x < 3; x++) for (let z = -9; z < 9; z++) if (y < 4 || Math.abs(x + .5) < 2) v.set(x, y, cz + z, 0); // Durchgang
  for (const z of [-5, 0, 5]) v.set(-1, 5, cz + z, 'lantern|hang');
  for (let i = -6; i < 6; i++) for (let j = -6; j < 6; j++) { const q = Math.hypot(i + .5, j + .5); if (q > 6.1) continue; const a = Math.atan2(i + .5, j + .5) / TAU * 12, m = q > 5.1 ? 'gold_block:2,raw_gold_block:2,cut_copper:1' : q > 4 && Math.abs(a - Math.round(a)) < .24 ? 'black_concrete' : 'ochre'; for (const f of [7, -8]) { v.set(i, 18 + j, cz + f, pick(m, hash(i, j, 1))); v.set(f, 18 + j, cz + i, pick(m, hash(i, j, 1))); } }
  for (const x of [-8, 7]) for (const z of [-8, 7]) { v.box(x, 25, cz + z, x, 26, cz + z, 'quartz_pillar'); v.set(x, 27, cz + z, 'cut_copper'); v.set(x, 28, cz + z, 'gold_block|post'); }
  for (let y = 25; y < top; y++) { const t = y - 25, q = t < 1 ? 8 : t < 2 ? 7 : t < 6 ? 5 : t < 7 ? 5 : t < 8 ? 4 : t < 9 ? 3 : t < 10 ? 2 : 1, bel = t >= 2 && t < 5; if (t >= 1 && t < 2 || t < 1) { for (let x = -q; x < q; x++) for (let z = -q; z < q; z++) if (t || Math.abs(x + .5) < 8 && Math.abs(z + .5) < 8 && !((x === -8 || x === 7) && (z === -8 || z === 7))) v.set(x, y, cz + z, pick(rf, hash(x, y, z))); continue; }
    for (let x = -q; x < q; x++) for (let z = -q; z < q; z++) { const e = x === -q || x === q - 1, f = z === -q || z === q - 1; if (bel) { if (e && f || (e || f) && (x === 0 || x === -1 || z === 0 || z === -1) && t === 9) v.set(x, y, cz + z, 'quartz_pillar'); else if ((e || f) && t === 2) v.set(x, y, cz + z, 'polished_blackstone|wall'); else if (!e && !f && Math.abs(x + .5) < 2 && Math.abs(z + .5) < 2) v.set(x, y, cz + z, 'gold_block'); } else v.set(x, y, cz + z, t > 10 ? 'gold_block|' + (y > top - 3 ? 'post' : 'wall') : pick(rf, hash(x, y, z))); } }
}
/* Springbrunnen, Mitte (0, cz) */
function brunnen(v, cz) { for (let x = -8; x < 8; x++) for (let z = -8; z < 8; z++) { const q = Math.hypot(x + .5, z + .5); if (q < 7.6) v.set(x, -1, cz + z, q > 6.6 ? 'chiseled_stone_bricks' : 'prismarine_bricks'); if (q < 6.6 && q > 5.5) { v.set(x, 0, cz + z, 'quartz_block'); v.set(x, 1, cz + z, 'smooth_sandstone|slab'); } else if (q <= 5.5 && q > 2.4) v.set(x, 0, cz + z, 'water|kpbox'); if (q < 2.4) { v.set(x, 0, cz + z, 'quartz_bricks'); v.set(x, 1, cz + z, q < 1.6 ? 'prismarine_bricks' : 'quartz_block|slab'); } if (q < 1) for (let y = 2; y < 5; y++) v.set(x, y, cz + z, 'quartz_pillar'); if (q < 2.9) v.set(x, 5, cz + z, q > 2 ? 'quartz_block' : 'sea_lantern'); if (q < 1) { v.set(x, 6, cz + z, 'gold_block'); v.set(x, 7, cz + z, 'gold_block|wall'); } } }
const gleis = (v, x0, x1, z0) => { for (let x = x0; x <= x1; x++) for (let z = z0 - 3; z <= z0 + 3; z++) { const q = Math.abs(z - z0); v.set(x, -1, z, q === 3 ? 'polished_andesite' : q === 2 ? 'smooth_stone' : ((x % 2) + 2) % 2 ? 'spruce_planks' : 'gravel'); for (let y = 0; y < 14; y++) v.set(x, y, z, 0); if (q === 2) v.set(x, 0, z, 'iron_block|kpgx'); if (q === 3 && x % 12 === 6) lamp(v, x, z, 4); } };
/* Die Mittelplatte (unten y=0 und gespiegelt oben) */
function mitte(v, R, T, smoke) {
  const z0 = SEC[0], z1 = SEC[4] - 1, lit = T ? .8 : .45, CX = T ? 1 : -1, can = x => T ? x >= 25 && x <= 30 : x >= -31 && x <= -26;
  for (let x = -HW; x < HW; x++) for (let z = z0; z <= z1; z++) {
    const q = Math.hypot(x + .5, z + 3.5), pl = Math.abs(x) < 23 && z > -23 && z < 25; let m = pl ? 'stone_bricks:3,polished_andesite:3,andesite:1,smooth_stone:1' : 'cobblestone:2,stone_bricks:2,andesite:2,mud_bricks:1';
    if (pl) { const a = Math.atan2(z + 3.5, x + .5) / TAU * 16; if (Math.abs(q - 12) < .6 || Math.abs(q - 17.5) < .6) m = 'cut_sandstone:2,smooth_sandstone:2'; else if (q > 12 && q < 17.5 && Math.abs(a - Math.round(a)) < .12) m = 'bricks'; else if (q > 17.5 && (x + z) % 6 === 0) m = 'mud_bricks:3,bricks:2'; else if (q < 12 && (Math.round(q) % 3 === 0)) m = 'bricks:3,mud_bricks:2'; }
    v.mix(x, -2, z, 'stone:1,dirt:1'); v.mix(x, -1, z, m);
  }
  // Rathausflügel, Uhrturm
  turm(v, -36, T ? 37 : 37, T ? RF[5] : RF[0]);
  for (const s of [-1, 1]) { const x = s < 0 ? -21 : 9; house(v, x, -41, 13, 11, 0, R, { st: 0, rf: T ? 5 : 0, fl: 3, roof: 'mans', lit, hi: 1, shop: 0, smoke }); }
  // Reihen hinter dem Turm
  const row = (x, za, zb, r, wd, o = {}) => { let z = za; while (z < zb - 6) { let w = Math.min(zb - z, 7 + (R() * 6 | 0)); if (zb - z - w < 7) w = zb - z; if (w > 14) w = 9; house(v, x, z, w, wd, r, R, { lit, smoke, nt: T, ...o, ...(R() < .2 ? { fl: 4 } : {}) }); z += w + (R() < .2 ? 1 : 0); } };
  row(-22, -104, -80, 3, 9); row(-10, -104, -80, 1, 8); row(3, -104, -80, 3, 9); row(16, -104, -80, 1, 9); row(-22, -75, -55, 3, 9); row(14, -75, -55, 1, 9);
  // Kuppelkirche dahinter
  { const cz = -65; for (let x = -9; x < 9; x++) for (let z = -8; z < 8; z++) for (let y = 0; y < 14; y++) { const ed = x === -9 || x === 8 || z === -8 || z === 7, i = x === -9 || x === 8 ? z : x; v.set(x, y, cz + z, !ed ? 'stone' : y === 13 || y === 0 ? 'quartz_block' : ((i % 4) + 4) % 4 === 1 && y > 2 && y < 10 ? pick(R() < lit ? LITW : DARKW, R()) : ((i % 4) + 4) % 4 === 3 ? 'quartz_pillar' : pick('calcite:2,smooth_sandstone:2', R())); } for (let y = 14; y < 30; y++) for (let x = -8; x < 8; x++) for (let z = -8; z < 8; z++) { const q = Math.hypot(x + .5, z + .5), r = y < 18 ? 6.6 : Math.sqrt(Math.max(0, 7.4 ** 2 - ((y - 18) * .9) ** 2)); if (q < r) v.set(x, y, cz + z, y < 18 ? (Math.round(Math.atan2(x + .5, z + .5) / TAU * 16) % 2 ? 'ochre' : 'quartz_block') : pick(T ? RF[5] : RF[1], R())); } for (let y = 26; y < 31; y++) for (const x of [-1, 0]) for (const z of [-1, 0]) v.set(x, y, cz + z, y < 28 ? 'ochre' : 'gold_block'); for (const [x, z] of [[-9, 7], [8, 7], [-9, -8], [8, -8]]) { v.box(x, 14, cz + z, x, 18, cz + z, 'quartz_block'); v.set(x, 19, cz + z, 'gold_block|wall'); } }
  // Vorne, unter der Kamera
  const hi = { hi: 1, fl: 2 }; let zz = 34; for (const w of [9, 8, 9]) { for (const [x, r] of [[-23, 3], [-12, 1], [5, 3], [15, 1]]) house(v, x, zz, w, 8, r, R, { lit, smoke, nt: T, ...hi }); zz += w; }
  // Arkaden am Platz: unten Bögen, oben begehbare Terrasse mit Treppe
  const ax = T ? -32 : 24, af = T ? -25 : 24, ab = T ? -32 : 31, si = T ? -1 : 1; for (let z = -19; z <= 8; z++) { const pi = ((z + 19) % 5 + 5) % 5 === 0; for (let i = 0; i < 8; i++) { const x = af + i * si; if (i === 7) { for (let y = 0; y < 11; y++) v.set(x, y, z, y % 5 === 4 ? 'quartz_block' : !pi && y > 5 && y < 9 && (z + 19) % 5 !== 2 ? pick(R() < lit ? LITW : DARKW, R()) : pick(ST[0].w, R())); } v.set(x, 5, z, i === 0 ? 'quartz_block' : pick('smooth_stone:2,polished_andesite:1', R())); if (i > 0 && i < 7 && z % 5 === 0) v.set(x, -1, z, 'cut_sandstone'); } if (pi) for (let y = 0; y < 5; y++) v.set(af, y, z, y === 0 || y === 4 ? 'quartz_block' : 'quartz_pillar'); else { v.set(af, 4, z, 'quartz_block'); if ((z + 19) % 5 === 1) v.set(af, 3, z, 'quartz_block|us'.replace('us', 'un')); if ((z + 19) % 5 === 4) v.set(af, 3, z, 'quartz_block|us'); if ((z + 19) % 5 === 2) v.set(af + 2 * si, 4, z, 'lantern|hang'); } if (z > -14 && z < 6 || z < -16) v.set(af, 6, z, (z + 19) % 5 ? 'polished_blackstone|kpr' + (T ? 'e' : 'w') : 'quartz_block|wall'); if (z === -10 || z === 1) { v.set(af + 5 * si, 6, z, 'moss_block'); baum2(v, af + 5 * si, 7, z, R); } }
  for (let i = 0; i < 6; i++) for (let j = 0; j < 3; j++) { const x = af - (6 - i) * si, z = -16 + j; for (let y = 0; y < i; y++) v.set(x, y, z, 'stone_bricks'); v.set(x, i, z, 'smooth_sandstone|s' + (T ? 'w' : 'e')); }
  for (let i = 0; i < 8; i++) for (let z = -23; z < -19; z++) v.set(af + i * si, -1, z, 'grass');
  // Terrasse mit Pavillon links am Platz
  { const x0 = T ? 11 : -23, x1 = x0 + 10; v.box(x0, 0, -21, x1, 2, -11, 'stone_bricks:3,mossy_stone_bricks:1,andesite:1'); v.box(x0, 2, -21, x1, 2, -11, 'cut_sandstone:1,smooth_sandstone:3'); for (let i = 0; i < 3; i++) for (let x = x0 + 3; x <= x0 + 7; x++) { v.set(x, i, -8 - i, 'smooth_sandstone|sn'); for (let y = 0; y < i; y++) v.set(x, y, -8 - i, 'stone_bricks'); } for (let x = x0; x <= x1; x++) { if (x < x0 + 3 || x > x0 + 7) v.set(x, 3, -11, x === x0 || x === x1 ? 'quartz_block|wall' : 'polished_blackstone|kprs'); } for (const [x, z] of [[2, -19], [8, -19], [2, -14], [8, -14]]) v.box(x0 + x, 3, z, x0 + x, 6, z, 'quartz_pillar'); for (let x = 1; x <= 9; x++) for (let z = -20; z <= -13; z++) { const e = Math.min(x - 1, 9 - x, z + 20, -13 - z); v.set(x0 + x, 7 + e, z, pick(RF[T ? 5 : 1], R())); if (e < 3) v.set(x0 + x, 6 + e, z, e ? 'spruce_planks' : 0); } v.set(x0 + 5, 6, -17, 'lantern|hang'); }
  brunnen(v, -4 + 1);
  // Kanal
  for (let z = z0; z <= z1; z++) for (let x = -HW; x < HW; x++) if (can(x)) { v.set(x, -1, z, 0); v.set(x, -2, z, T ? 'water' : 0); if (T) v.set(x, -1, z, 'water|kpbox'); else v.set(x, -3, z, 'prismarine'); } else if (can(x + 1) || can(x - 1)) { v.set(x, -2, z, 'stone_bricks'); v.set(x, -1, z, 'polished_andesite'); if (!(z % 4) && z > -76) v.set(x, 0, z, 'polished_blackstone|wall'); else if (z > -76) v.set(x, 0, z, 'iron_block|' + (can(x + 1) ? 'kpre' : 'kprw')); }
  const c0 = T ? 25 : -31; for (const bz of [-2, -30, -78, 42]) for (let i = -1; i <= 6; i++) for (let z = bz; z < bz + 5; z++) { const h = [0, 1, 1, 2, 2, 1, 1, 0][i + 1], e = z === bz || z === bz + 4; v.set(c0 + i, h - 1, z, 'stone_bricks:1'.split(':')[0]); if (h) v.set(c0 + i, h - 2, z, 'stone_bricks'); v.set(c0 + i, h, z, e ? 'mossy_stone_bricks|wall' : 0); if (e && (i === 2 || i === 3)) v.set(c0 + i, h + 1, z, 'lantern|lamp'); }
  for (const z of TRK) gleis(v, -HW, HW - 1, z);
  // Bäume, Laternen, Bänke, Beete
  const qx = T ? 23 : -24; for (let z = -20; z < 9; z += 7) if (z < -4 || z > 4) baum(v, qx, z, R, T ? 3 : z & 1); for (const z of [18, 24]) for (const x of [-20, -8, 6, 18]) { v.box(x - 2, 0, z - 1, x + 1, 0, z, 'grass'); if (Math.abs(x) > 10) baum2(v, x, 1, z, R); else for (let q = -2; q < 2; q++) for (const w of [z - 1, z]) v.set(x + q, 1, w, pick('azalea_leaves|kpbox:1,flowering_azalea_leaves|kpbox:1,' + FLOW, R())); v.set(x - 2, 1, z, pick(FLOW, R())); v.set(x + 1, 1, z - 1, pick(FLOW, R())); }
  for (const [x, z] of [[-11, 7], [10, 7], [-11, -13], [10, -13], [-20, 7], [20, -21], [-8, -24], [7, -24], [-3, 23], [2, 23]]) lamp(v, x, z, 4);
  for (const [x, z] of [[-9, 8], [6, 8]]) { v.set(x, 0, z, 'spruce_planks|ss'); v.set(x + 1, 0, z, 'spruce_planks|ss'); v.set(x + 2, 0, z, 'spruce_planks|ss'); }
}
const baum2 = (v, x, y, z, R) => { for (let i = 0; i < 3; i++) v.set(x, y + i, z, 'oak_log|thin'); v.ell(x, y + 3.6, z, 1.9, 1.7, 1.9, LV[R() * 5 | 0]); };
/* Seitenstreifen: fünf Platten je Seite, Straßen an den Scharnieren */
function seite(v, s, R, smoke) {
  const LOT = [[-104, -79], [-75, -54], [-46, -21], [-17, 9], [33, 60]];
  for (let k = 0; k < NP; k++) {
    const u0 = s > 0 ? HW + k * PW : -HW - (k + 1) * PW, lit = .3 + k * .13, nt = k > 2 ? 1 : k === 2 ? .5 : 0;
    for (let x = u0; x < u0 + PW; x++) for (let z = SEC[0]; z < SEC[4]; z++) { const i = x - u0, l = s > 0 ? i : PW - 1 - i, st = i < 3 || i > 16; v.mix(x, -2, z, 'stone:1,dirt:1'); v.mix(x, -1, z, i === 3 || i === 16 ? 'smooth_stone:2,polished_andesite:1' : st ? (l === 0 && z % 4 < 2 ? 'smooth_sandstone' : 'cobblestone:2,stone_bricks:2,andesite:1,mud_bricks:1') : 'grass:3,cobblestone:1,stone_bricks:1'); }
    LOT.forEach(([a, b], li) => {
      let z = a; while (z < b - 5) {
        const rest = b - z; let w = 7 + (R() * 6 | 0); if (rest - w < 7) w = Math.min(rest, 13); const q = R(), r = R() < .5 ? 1 : 3;
        if (q < .13) { for (let n = 0; n < 3; n++) baum(v, u0 + 6 + (R() * 9 | 0), z + 2 + (R() * (w - 3) | 0), R); for (let x = u0 + 4; x < u0 + 16; x++) for (let c = z; c < z + w; c++) { if (R() < .12 && !v.get(x, 0, c)) v.set(x, 0, c, pick('short_grass:3,' + FLOW, R())); if ((x === u0 + 4 || x === u0 + 15) && c % 5) v.set(x, 0, c, 'azalea_leaves:1'.split(':')[0]); } v.set(u0 + 9, -1, z + 3, 'sea_lantern'); lamp(v, u0 + 10, z + 1, 3); }
        else if (q < .2 && w > 8) { const n = Math.min(w, 11); house(v, u0 + 5, z, n, 11, r, R, { lit, smoke, nt: nt === .5 ? R() : nt, roof: 'dome', fl: 2 }); }
        else if (q < .3) { const f = 5; house(v, u0 + (r === 3 ? 5 : 4), z, w, 11, r, R, { lit, smoke, nt: nt === .5 ? R() : nt, fl: f, roof: pick('hip:1,mans:1,step:1', R()) }); }
        else { const d = 9 + (R() * 3 | 0); house(v, r === 3 ? u0 + 15 - d + 0 : u0 + 5, z, w, d, r, R, { lit, smoke, nt: nt === .5 ? R() : nt }); }
        z += w + (R() < .15 ? 1 : 0);
      }
    });
    for (let z = SEC[0] + 3; z < SEC[4]; z += 9) { lamp(v, u0 + (z & 1 ? 2 : 17), z, 3); }
    for (const z of [18, 20, 23]) baum(v, u0 + 8 + (R() * 4 | 0), z, R, undefined, .75);
  }
  for (const z of TRK) gleis(v, s > 0 ? HW : -TOP, s > 0 ? TOP - 1 : -HW - 1, z);
}
const cut = (V, x0, x1, z0, z1, hx) => { const w = new Vox(x0 - hx, V.o[1], z0, x1 - 1 - hx, V.o[1] + V.h - 1, z1 - 1); for (let y = 0; y < V.h; y++) for (let z = z0; z < z1; z++) { const i = V.i(x0, y + V.o[1], z), j = (y * w.d + z - z0) * w.w; w.a.set(V.a.subarray(i, i + w.w), j); } return w; };
/* Straßenbahnwagen, fährt in +x */
function bahn(a, b) { const v = new Vox(-6, 0, -3, 5, 8, 2); for (let x = -5; x < 5; x++) for (let z = -2; z < 2; z++) { const e = z === -2 || z === 1, f = x === -5 || x === 4; for (let y = 1; y < 6; y++) v.set(x, y, z, y === 1 ? (e || f ? a : 'spruce_planks') : y === 2 ? (e || f ? (f && (z === -1 || z === 0) && y === 2 ? 'glowstone' : a) : 0) : y === 5 ? (e || f ? 'gold_block' : 'spruce_planks') : e || f ? (e && x % 3 === 0 || f && e ? b : 'ochre') : 0); v.set(x, 6, z, e ? b + '|slab' : b); if (!e && !f) v.set(x, 7, z, 'cut_copper|slab'); } for (const x of [-3, 2]) for (const z of [-2, 1]) { v.set(x, 0, z, 'polished_blackstone'); v.set(x + 1, 0, z, 'polished_blackstone'); } v.box(-5, 0, -1, 4, 0, 0, 'gray_concrete'); for (const x of [-6, 5]) for (let z = -2; z < 2; z++) v.set(x, 1, z, 'blackstone|slab'); v.set(0, 8, -1, 'iron_block|kpstem'); v.set(0, 8, 0, 'iron_block|kpstem'); return v; }
const stand = (c, R) => { const v = new Vox(-3, 0, -2, 2, 5, 2); for (const x of [-3, 2]) for (const z of [-1, 1]) for (let y = 0; y < 4; y++) v.set(x, y, z, 'spruce_log|post'); for (let x = -3; x < 3; x++) { const w = (x + 9) % 2 ? c : 'white_wool'; v.set(x, 4, 0, w); v.set(x, 4, -1, w + '|slab'); v.set(x, 4, 1, w + '|slab'); v.set(x, 3, 2, w + '|kpan'); v.set(x, 0, 0, x % 2 ? 'barrel' : 'spruce_planks'); v.set(x, 1, 0, pick('hay|slab:1,orange_wool|carpet:1,melon:0,red_wool|kpbox:1,lime_wool|kpbox:1,honeycomb_block|kpbox:1', R())); } v.set(0, 3, 0, 'lantern|hang'); v.set(-1, 0, 1, 'barrel'); return v; };

SCENES.push({
  id: 'kippstadt', name: 'Kippstadt', look: ['#ffc46b', '#14204a'], col: ['#fff3d6', '#ffb052'],
  text: {
    was: 'Eine Stadt, die in sich selbst zusammengefaltet ist. Unten liegt eine goldene Altstadt am Abend, an den Seiten laufen die Straßen die Wände hinauf, und über euch hängt kopfüber eine zweite Stadt in tiefer Nacht. Zwei Uhrtürme berühren sich fast mit den Spitzen.',
    kampf: 'Ihr kämpft auf dem großen Marktplatz mit Brunnen, Arkaden, Terrasse und Kanalbrücken. Marktstände und Kisten geben Deckung, auf der Arkade steht ihr höher. Statt eines Feuerrings klappen am Ende die Randstraßen Stück für Stück hoch, bis nur noch der Platz übrig ist.',
    intro: 'Ein ruhiger Abend, Glocke, Tauben. Dann bleibt die Uhr stehen und der Horizont hebt sich. Straße für Straße rollt sich die Stadt über euch zusammen, bis die Hälften oben mit einem Knall einrasten.'
  },
  events: [
    { id: 'kippen', name: 'Kippen', knopf: 'Schwerkraft kippen', text: 'Die Schwerkraft dreht sich um. Alle Kämpfer, Kisten und Marktstände heben ab, fallen nach oben und landen auf dem Platz der anderen Stadt. Dort geht der Kampf weiter, bis ihr wieder zurückfallt.', dur: 12.5,
      cam: [[0, [15, 13, 27], [0, 4, -2], 62, 0], [1.6, [13, 9, 26], [0, 4, -2], 62, 0], [3, [11, 17, 27], [0, 15, -3], 66, .35], [4.2, [5, 40, 28], [-1, 46, -4], 72, 1.7], [5.3, [-8, 58, 27], [-1, 70, -3], 66, 2.95], [6.2, [-13, 61, 24], [0, 72, -3], 60, PI], [8.7, [-17, 63, 18], [0, 71.5, -3], 58, PI], [9.7, [-8, 50, 27], [0, 52, -4], 70, 4], [11, [9, 24, 31], [0, 14, -4], 68, 5.8], [12.5, [14, 26, 38], [0, 20, -12], 68, TAU]], flash: [[1.7, .22, [.6, .7, 1]], [4.9, .2, [.7, .8, 1]], [11.2, .16, [1, .8, .5]]] },
    { id: 'strassenbahn', name: 'Letzte Bahn', knopf: 'Letzte Bahn', text: 'Es klingelt, und eine Straßenbahn rast die Hauswand herunter quer über den Platz. Sie reißt alles mit, was auf den Gleisen steht. Wer im richtigen Moment aufspringt, fährt mit bis in die obere Stadt.', dur: 11.5,
      cam: [[0, [-8, 13, 27], [30, 34, 10], 64, 0], [1.7, [-13, 8, 27], [36, 22, 12], 62, .05], [3.1, [-14, 5.5, 25], [14, 4, 12], 64, .1], [3.9, [-10, 8.5, 28.5], [-7, 4, 11], 68, 0], [4.8, [-19, 15, 30], [-46, 13, 12], 66, .3], [6, [-27, 40, 32], [-55, 51, 12], 64, 1.5], [7.4, [-12, 55, 31], [-24, 69, 12], 62, 2.8], [8.6, [-3, 57, 32], [4, 67, 11], 62, PI], [9.7, [4, 42, 36], [-3, 34, 8], 66, 4.7], [11.5, [14, 26, 38], [0, 20, -12], 68, TAU]], flash: [[3.55, .08, [1, .85, .6]]] }
  ],
  env: { sun: SUN, sunCol: [1.6, 1.0, .5], sky: [.2, .21, .32], fogA: [.35, .2, .14], fogB: [.5, .26, .13], fog: [.0036, -40, .02, .3], exp: 1.15, bloom: .5 },
  /* uS.x: 0 Abendhimmel, 1 Kippstadt; uS.y: Kippen-Licht */
  sky: `float S=uS.x;float h=d.y+.12*S;vec3 sd=normalize(vec3(-.18,.035,-1.));float g=max(dot(d,sd),0.);vec3 ev=mix(vec3(1.25,.55,.14),vec3(.8,.4,.3),smoothstep(-.02,.26,h));ev=mix(ev,vec3(.2,.2,.42),smoothstep(.18,.62,h));ev=mix(ev,vec3(.08,.13,.34),smoothstep(.5,1.,h));vec3 ni=mix(vec3(.85,.34,.09),vec3(.2,.12,.26),smoothstep(.02,.2,h));ni=mix(ni,vec3(.015,.035,.12),smoothstep(.12,.42,h));c=mix(ev,ni,S);c*=.62;c+=vec3(1.,.5,.18)*(pow(g,12.)*.22+pow(g,90.)*.4);c+=stars(d,26.)*smoothstep(.12,.5,h)*mix(.04,1.,S);
  vec2 q=floor(d.xz/(abs(h)+.12)*8.+uTime*.06)/8.;c=mix(c,mix(vec3(1.,.55,.32),vec3(.3,.26,.45),smoothstep(.05,.4,h)),smoothstep(.5,.75,fbm(q*.9))*.45*smoothstep(.0,.12,h)*(1.-S*.5));
  float a=atan(d.x,-d.z);for(int i=0;i<3;i++){float f=float(i),A=floor(a*(46.+f*22.));float m=.1-.028*f+.045*h2(vec2(A,f+3.))+.05*step(.9,h2(vec2(A,f+8.)));if(h<m&&h>-.6)c=mix(c,mix(vec3(.6,.25,.1),vec3(.07,.045,.09),f*.5),.92);if(i==2&&h<m-.012&&h>-.5){vec2 w=floor(vec2(a*300.,h*170.));c+=vec3(.9,.45,.12)*step(.94,h2(w))*step(.5,fract(w.x*.5))*S;};}`,
  build(root) {
    const R = rng(4711), smoke = [], E = this.env, plates = [], loc = (a, d) => { const c = Math.cos(a), s = Math.sin(a); return [d[0] * c + d[1] * s, -d[0] * s + d[1] * c, d[2]]; };
    const FL = new Vox(-HW, -4, SEC[0], HW - 1, 37, SEC[4] - 1); mitte(FL, R, 0, smoke);
    const upSmoke = [], UP = new Vox(-HW, -2, SEC[0], HW - 1, 37, SEC[4] - 1); mitte(UP, R, 1, upSmoke);
    const sideV = [1, -1].map(s => { const v = new Vox(s > 0 ? HW : -TOP, -2, SEC[0], s > 0 ? TOP - 1 : -HW - 1, 34, SEC[4] - 1); seite(v, s, R, smoke); return v; });
    const add = (vox, s, k, c, ang) => { const night = sstep(50, 165, ang * 180 / PI), sl = night > .5 ? MOON : loc(s * ang, SUN); if (sl[1] < .3) sl[1] = .3; sl[2] *= .3; const m = vmesh(vox, sl), u = m.u; for (const n of ['uSunCol', 'uSkyCol', 'uFogA', 'uFogB', 'uSunDir']) u[n] = { value: new THREE.Vector3() }; u.uBlock = { value: 1 }; u.uFog = { value: new THREE.Vector4(...E.fog) }; m.info = { s, k, c, ang }; m.frustumCulled = false; root.add(m); plates.push(m); return m; };
    for (let c = 0; c < 4; c++) { const a = SEC[c], b = SEC[c + 1]; add(cut(FL, -HW, HW, a, b, 0), 1, 0, c, 0);
      for (const [q, s] of [[0, 1], [1, -1]]) { for (let k = 1; k <= NP; k++) { const h = s * (HW + (k - 1) * PW), x0 = s > 0 ? h : h - PW; add(cut(sideV[q], x0, x0 + PW, a, b, h), s, k, c, k * PI / 6); } 
        const w = cut(UP, s > 0 ? -HW : 0, s > 0 ? 0 : HW, a, b, s > 0 ? -HW : HW); add(w, s, NP + 1, c, PI); } }
    for (const [x, y, z] of upSmoke) smoke.push([x < 0 ? x + TOP + HW : x - TOP - HW, y, z]);
    /* Faltzustand je Abschnitt: f 0 flach, 1 eingerastet */
    const st = SEC.slice(0, 4).map(() => Array.from({ length: NP + 2 }, () => [0, 0, 0]));
    const fold = it => { for (let c = 0; c < 4; c++) { const t0 = 3.9 + c * .5, g = sstep(t0, t0 + 3.0, it), sn = clamp((it - 8.12) / (SLAM - 8.12)), f = it >= SLAM ? 1 : (.945 + .012 * Math.sin(it * 5 + c) * sstep(t0 + 2.6, t0 + 3, it)) * g + (1 - .945) * sn * sn * sn * g; const b = st[c]; let x = HW, y = 0; b[0] = [0, 0, 0]; for (let k = 1; k <= NP + 1; k++) { const a = k * PI / 6 * f; b[k][0] = x; b[k][1] = y; b[k][2] = a; const l = k <= NP ? PW : HW; x += Math.cos(a) * l; y += Math.sin(a) * l; } } };
    const sec = z => z < SEC[1] ? 0 : z < SEC[2] ? 1 : z < SEC[3] ? 2 : 3;
    /* Punkt der aufgerollten Stadt: [x, y, Winkel] */
    const at = (u, h, z) => { u = ((u + LOOP / 2) % LOOP + LOOP) % LOOP - LOOP / 2; const s = u < 0 ? -1 : 1, l = Math.abs(u); if (l < HW) return [u, h, 0]; const k = Math.min(NP + 1, 1 + ((l - HW) / PW | 0)), b = st[sec(z)][k], q = l - HW - (k - 1) * PW, c = Math.cos(b[2]), n = Math.sin(b[2]); return [s * (b[0] + q * c - h * n), b[1] + q * n + h * c, s * b[2]]; };
    /* Wasser: unterer Kanal, zwei Säulen */
    const can = liquid({ w: 6, d: SEC[4] - SEC[0], cell: 1, step: .125, height: 'return -.55+.12*sin(p.y*.5-uTime*2.)+.18*n2(p*.6+vec2(0.,uTime*.9));', color: 'c=mix(vec3(.03,.24,.27),vec3(.1,.55,.52),smoothstep(-.6,-.25,h));c=mix(c,vec3(.75,.9,.85),step(.82,h2(floor(p*2.)))*step(-.38,h)*.6);' }); can.position.set(-28, -.35, (SEC[0] + SEC[4]) / 2); root.add(can);
    const fallV = n => { const v = new Vox(-3, 0, -2, 2, 95, 1); for (let y = 0; y < 96; y++) for (let x = -3; x < 3; x++) for (let z = -2; z < 2; z++) { const yy = (y + (hash(x, 1, z + n) * 12 | 0)) % 12; if ((x === -3 || x === 2) && (z === -2 || z === 1) && hash(x, yy, z) < .5) continue; v.set(x, y, z, yy < 2 ? 'white_concrete' : yy < 4 ? 'light_blue_concrete_powder' : yy < 9 ? 'light_blue_concrete' : 'cyan_concrete'); } return v; };
    const falls = [[-28, -26, -1], [27, -62, 1]].map(([x, z, d], i) => { const m = vmesh(fallV(i), [.4, .9, .6]); m.x0 = x; m.z0 = z; m.d = d; m.u.uTint.value.set(.55, .95, 1.05); root.add(m); m.u.uBlock = { value: .4 }; return m; });
    /* Bahnen */
    const mk = (a, b) => { const g = bahn(a, b).mesh([.5, .8, .5]); return () => { const m = vmesh(g); for (const n of ['uSunCol', 'uSkyCol']) m.u[n] = { value: new THREE.Vector3() }; m.u.uBlock = { value: .4 }; root.add(m); return m; }; };
    const red = mk('red_concrete', 'white_terracotta'), teal = mk('cyan_terracotta', 'smooth_sandstone'), grn = mk('green_concrete', 'smooth_sandstone');
    const last = [red(), red()], amb = [[teal(), TRK[0], 0, 9], [teal(), TRK[0], -11, 9], [teal(), TRK[0], 170, 9], [grn(), TRK[2], 60, -8], [grn(), TRK[2], 71, -8], [grn(), TRK[2], 230, -8]];
    const lightOf = (m, a) => { const n = sstep(.9, 2.9, Math.abs(a)); m.u.uSunCol.value.set(mixn(1.9, .15, n), mixn(1.1, .25, n), mixn(.45, .6, n)); m.u.uSkyCol.value.set(mixn(.25, .1, n), mixn(.24, .15, n), mixn(.32, .32, n)); m.u.uEmit.value = mixn(.13, .3, n); };
    const ride = (m, u, z) => { const a = at(u - 4, .12, z), b = at(u + 4, .12, z); m.position.set((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, z); m.rotation.z = Math.atan2(b[1] - a[1], b[0] - a[0]); lightOf(m, b[2]); return m; };
    /* Lose Dinge auf dem Platz: Stände, Kisten, Kämpfer. [x, z] ist frei auf beiden Plätzen */
    const cols = ['red_wool', 'blue_wool', 'green_wool', 'orange_wool', 'cyan_wool'], stands = [[-14, 3, .3], [14, 4, -.4], [-5, -17, .15], [6, -18, -.1], [15.5, -7, 1.4]].map(([x, z, r], i) => { const h = new THREE.Group(), m = vmesh(stand(cols[i], R), SUN); m.position.y = -2.4; m.rotation.y = r; h.add(m); root.add(h); return { h, x, z, y: 2.4, d: hash(i, 3, 3) * .7, i, m }; });
    const boxes = []; for (let i = 0; i < 46; i++) { const c = [[-11, 0], [11.5, 1], [-3, -14], [9, -14], [-16, -5], [17, -1], [-9, 5.5], [8, 6]][i % 8], x = c[0] + (hash(i, 1, 1) - .5) * 4, z = c[1] + (hash(i, 2, 1) - .5) * 2.4, s = .7 + hash(i, 3, 1) * .45; boxes.push({ x, z, s, y: s / 2 + (i > 38 ? 1 : 0), r: hash(i, 4, 1) * 1.5, d: hash(i, 5, 1) * .8, n: pick('barrel:4,spruce_planks:3,hay:2,oak_planks:2,bookshelf:.5,note_block:.5', hash(i, 6, 1)) }); }
    const rail = []; for (let i = 0; i < 34; i++) rail.push({ x: -7 + (i % 7) * 1.05 + (hash(i, 1, 2) - .5) * .3 + (i > 20 ? 9 : 0), z: TRK[1] - 1 + (i % 3), y: .55 + (i % 4 === 3 ? 1 : 0), s: .95, n: pick('barrel:3,spruce_planks:3,hay:2,red_wool:1,white_wool:1', hash(i, 2, 2)) });
    /* Schwerkraft: Anteil nach oben 0..1 zur Eventsekunde k */
    const grav = (k, d) => { if (k < 1.7 + d) return [0, 0]; if (k < 9 + d * .5) { const s = clamp((k - 1.7 - d) / 2.8); return [Math.min(1, .055 * sstep(0, .45, s) + .945 * Math.pow(s, 3.4)), PI * sstep(.12, .86, s)]; } const s = clamp((k - 9 - d * .5) / 2.2); return [1 - (.05 * sstep(0, .4, s) + .95 * Math.pow(s, 3)), PI + PI * sstep(.12, .86, s)]; };
    const putG = (o, k, g0, y, x, z, spin = 0) => { const [q, a] = g0; const lift = Math.sin(clamp(q) * PI); o.position.set(x + lift * spin * 3, mixn(y, HGT - y, q), z + lift * spin * 1.5); o.rotation.z = a; o.rotation.x = lift * spin * 1.6; };
    const pile = cubes([...boxes, ...rail].map(b => b.n), 0, (i, t, o) => {
      if (i < boxes.length) { const b = boxes[i], K = pile.K; const j = K > .6 && K < 1.7 + b.d ? Math.max(0, Math.sin(t * 26 + i)) * .1 * sstep(.6, 1.7, K) : 0; putG(o, K, K < 0 ? [0, 0] : grav(K, b.d), b.y + j, b.x, b.z, (hash(i, 7, 1) - .5) * 1.6); o.rotation.y = b.r; o.scale.setScalar(b.s); return; }
      const b = rail[i - boxes.length], K = pile.B, hit = K < 0 ? -1 : K - pile.hit(b.x); o.position.set(b.x, b.y, b.z); o.scale.setScalar(b.s); o.rotation.y = (hash(i, 1, 1) - .5) * .5;
      if (hit > 0) { const h1 = hash(i, 8, 1), h2 = hash(i, 9, 1), vz = (hash(i, 10, 1) - .5) * 16, vy = 9 + h1 * 11, T0 = Math.min(hit, 3.6); const y = b.y + vy * T0 - 9 * T0 * T0; o.position.set(b.x - (10 + h2 * 16) * Math.min(T0, 1.6), Math.max(.4, y), b.z + vz * Math.min(T0, 1.6)); o.rotation.set(T0 * 5 * h1, T0 * 4, T0 * 6 * h2); const back = sstep(7.6 + h1, 8.4 + h1, K), gone = sstep(2.6, 3.4, hit); if (K > 7.6 + h1) { o.position.set(b.x, b.y + (1 - back) * 4, b.z); o.rotation.set(0, (hash(i, 1, 1) - .5) * .5, 0); o.scale.setScalar(b.s * Math.max(.001, back)); } else o.scale.setScalar(b.s * Math.max(.001, 1 - gone)); }
    }); root.add(pile);
    /* Bahnfahrplan: eine ganze Runde, Start und Ziel oben an der Haltestelle (u = 138) */
    const U0 = 138, KP = [[0, 0], [1, 5], [2.2, 52], [3.4, 128], [4.4, 206], [5.6, 252], [7.4, 297], [9.2, 322], [10.6, LOOP], [99, LOOP]];
    const dist = k => { if (k <= 0) return 0; if (k >= 10.6) return LOOP; let i = 0; while (k > KP[i + 1][0]) i++; const sl = j => j <= 0 || j >= 8 ? 0 : (KP[j + 1][1] - KP[j - 1][1]) / (KP[j + 1][0] - KP[j - 1][0]), [a, p] = KP[i], [b, q] = KP[i + 1], h = b - a, x = (k - a) / h, x2 = x * x, x3 = x2 * x; return (2 * x3 - 3 * x2 + 1) * p + (x3 - 2 * x2 + x) * h * sl(i) + (-2 * x3 + 3 * x2) * q + (x3 - x2) * h * sl(i + 1); };
    const uAt = k => U0 - dist(k), HT = []; for (let k = 2; k < 6; k += .02) HT.push([k, uAt(k) - 6]); pile.hit = x => { for (const [k, u] of HT) if (u <= x) return k; return 9; };
    const kJump = pile.hit(-12) + .0;
    /* Kämpfer */
    const F4 = [['red_concrete', -7, 3, 0], ['blue_concrete', -4.6, 3, 1], ['lime_concrete', 11, -10, 2], ['orange_concrete', -12.5, TRK[1] - 2.2, 3]].map(([c, x, z, i]) => { const h = new THREE.Group(), f = fighter(c); h.add(f); root.add(h); return { h, f, x, z, i, d: [.1, .35, .2, .5][i] }; });
    const pf = (o, r, t, run, hit) => { o.f.pose(0, -.9, 0, r, t, run, hit); };
    const kampf = (t, o) => { // ruhige Grundbewegung: zwei fechten, einer läuft im Kreis, einer wartet
      const s = Math.sin(t * 1.1), hit = q => Math.max(0, Math.sin(t * 3.1 + q)) ** 6; if (o.i === 0) return [o.x + s * .7, o.z, PI / 2, Math.abs(Math.cos(t * 1.1)) * .5, hit(0)]; if (o.i === 1) return [o.x + s * .7, o.z, -PI / 2, Math.abs(Math.cos(t * 1.1)) * .5, hit(2.2)]; if (o.i === 2) { const a = t * .35; return [Math.cos(a) * 9.6, -3 + Math.sin(a) * 9.6, -a, .9, 0]; } return [o.x, o.z, 1.2 + s * .2, 0, 0]; };
    /* Tauben, Papier, Rauch, Wassertropfen, Funken */
    const doves = cubes(Array.from({ length: 78 }, (_, i) => i % 3 === 0 ? 'light_gray_concrete' : 'white_concrete'), 0, (i, t, o) => { const n = i / 3 | 0, p = i % 3, it = doves.it, up = it < 90 ? sstep(1.1 + (n % 7) * .1, 3.4 + (n % 7) * .1, it) : 1, a = t * (.32 + (n % 5) * .03) + n * .7 + (n % 3) * 2, r = 13 + (n % 6) * 3.2, h = 24 + (n % 9) * 3.2 + Math.sin(t * .5 + n) * 2; const gx = -10 + (n % 6) * 1.6, gz = 2 + (n % 5) * 1.3; const x = mixn(gx, Math.cos(a) * r, up), y = mixn(.35, h, up), z = mixn(gz, Math.sin(a) * r - 4, up), f = up > .02 ? Math.sin(t * 9 + n) * .8 : 0, ry = -a; o.rotation.order = 'YXZ'; o.rotation.y = ry; if (p === 0) { o.position.set(x, y, z); o.scale.set(.3, .28, .75); } else { const s = p === 1 ? 1 : -1; o.position.set(x + Math.cos(ry) * s * .45, y + .1 + f * s * s * .3, z - Math.sin(ry) * s * .45); o.rotation.z = s * f; o.scale.set(.75, .07, .42); if (up < .02) o.scale.set(.1, .1, .5); } }); root.add(doves);
    const pap = cubes(Array.from({ length: 170 }, (_, i) => i % 9 === 0 ? 'yellow_poplar_leaves' : i % 5 === 0 ? 'orange_concrete' : i % 7 === 0 ? 'pink_concrete' : 'white_concrete'), 0, (i, t, o) => { const a = hash(i, 1, 4) * TAU + t * .06 * (hash(i, 5, 4) > .5 ? 1 : -1.2), r = 6 + hash(i, 2, 4) * 34, y = (hash(i, 3, 4) * 74 + t * (hash(i, 6, 4) - .5) * 2.4 + 740) % 74, v = pap.k; o.position.set(Math.cos(a) * r, mixn(y * .25 + 1, y, v), Math.sin(a) * r * 1.5 - 14); o.rotation.set(t * .9 + i, t * .6 + i * 2, i); o.scale.set(.42, .03, .3); }); root.add(pap);
    const sm = smoke.filter((_, i) => i % 3 !== 1).slice(0, 78), rauch = cubes(Array.from({ length: sm.length * 6 }, () => 'light_gray_wool'), 0, (i, t, o) => { const s = sm[i / 6 | 0], k = ((t * .16 + (i % 6) / 6 + hash(i / 6 | 0, 1, 7)) % 1), p = at(s[0] + Math.sin(t * .4 + i) * .5 + k * 2.4, s[1] + k * 7, s[2]); o.position.set(p[0], p[1], s[2] + k * 1.2); o.rotation.z = p[2] + k; o.scale.setScalar(Math.max(.001, (.35 + k * 1.1) * sstep(0, .12, k) * (1 - sstep(.6, 1, k)))); }); root.add(rauch);
    const NW = 210, tr = cubes(Array.from({ length: NW }, (_, i) => i % 4 === 0 ? 'white_concrete' : i % 3 === 0 ? 'cyan_concrete' : 'light_blue_concrete'), .25, (i, t, o) => { const v = tr.k; if (i < 120) { const d = i % 2 ? 1 : -1, k = ((t * .075 + i / 120) % 1), a = k * 9 * d + (i % 2) * PI + t * .5, w = 1.1 + Math.sin(k * PI) * 2.6, y = mixn(7.5, HGT - 7.5, d > 0 ? k : 1 - k); o.position.set(Math.cos(a) * w, y, -3 + Math.sin(a) * w); o.scale.setScalar(.42 * v * sstep(0, .04, k) * (1 - sstep(.96, 1, k)) + .001); o.rotation.set(t + i, t * 1.3, 0); } else { const n = i - 120, top = n % 2, k = (t * .8 + hash(n, 1, 8)) % 1, a = (n % 12) / 12 * TAU + top * .2, r = .8 + k * 3.6, h = 6.2 + 5 * k - 11 * k * k; o.position.set(Math.cos(a) * r, top ? HGT - h : h, -3 + Math.sin(a) * r); o.scale.setScalar(top && v < .9 ? .001 : .32); } }); root.add(tr);
    const gischt = cubes(Array.from({ length: 90 }, () => 'white_concrete'), .1, (i, t, o) => { const f = falls[i % 2], e = i % 4 < 2, k = (t * .9 + hash(i, 1, 6)) % 1, a = hash(i, 2, 6) * TAU, r = 2 + k * 3.5, h = .2 + 5 * k - 5 * k * k; const y = e ? h : HGT - h; o.position.set(f.x0 + Math.cos(a) * r, y, f.z0 + Math.sin(a) * r * .8); o.scale.setScalar(Math.max(.001, .55 * (1 - k) * tr.k)); }); root.add(gischt);
    const staub = cubes(Array.from({ length: 150 }, (_, i) => i % 3 ? 'smooth_sandstone' : 'light_gray_wool'), 0, (i, t, o) => { const it = staub.it, K = staub.K, h = q => hash(i, q, 12); o.scale.setScalar(.001); let k, x, y, z, s; if (it < 90) { k = (it - SLAM - h(1) * .15) / 2.6; if (k < 0 || k > 1) return; x = (h(2) - .5) * 5 + (h(2) - .5) * 26 * k; z = -90 + h(3) * 140; y = HGT - 1 - 20 * k * k - h(4) * 7 * k; s = 1; } else { const top = K > 4 && K < 7, k0 = top ? 4.6 : 11.15; k = (K - k0 - h(1) * .6) / 1.3; if (K < 0 || k < 0 || k > 1) return; const a = h(2) * TAU, r = 6 + h(3) * 11 + k * 3; x = Math.cos(a) * r; z = -3 + Math.sin(a) * r; const e = .3 + h(4) * 2.6 * Math.sqrt(k); y = top ? HGT - e : e; s = .7; } o.position.set(x, y, z); o.rotation.set(i + k * 4, k * 3, i); o.scale.setScalar(Math.max(.001, s * (.3 + h(5) * .8) * (1 - k))); }); root.add(staub);
    /* Uhrzeiger: unten 4 Seiten, oben 4 Seiten */
    const zeiger = cubes(Array.from({ length: 24 }, (_, i) => i % 3 === 2 ? 'gold_block' : 'blackstone'), 0, (i, t, o) => { const f = i % 12, top = i >= 12, sd = f / 3 | 0, part = f % 3, ry = sd * PI / 2, h = top ? zeiger.h2 : zeiger.h1, a = part === 0 ? h * TAU : h * TAU / 12 + .9, L = part === 0 ? 4.3 : 3; const lx = part === 2 ? 0 : Math.sin(a) * L * .45, ly = part === 2 ? 0 : Math.cos(a) * L * .45, off = 8.25 + (part === 1 ? 0 : .12), Y = 18; const c = Math.cos(ry), s = Math.sin(ry), sg = top ? -1 : 1; o.rotation.order = 'YZX'; o.position.set(lx * sg * c + off * s, top ? HGT - Y - ly : Y + ly, -36 - lx * sg * s + off * c); o.rotation.set(0, ry, -a + (top ? PI : 0)); if (part === 2) o.scale.set(1, 1, .5); else o.scale.set(part ? .75 : .5, L, .2); if (top && zeiger.off) o.scale.setScalar(.001); }); root.add(zeiger);
    /* Treibgut zwischen den Städten */
    const dr = (f, x, y, z, s, w) => { const v = new Vox(-7, -5, -7, 7, 9, 7); f(v); const m = vmesh(v, [.5, .8, .5]); m.base = [x, y, z]; m.sp = w; m.scale.setScalar(s); root.add(m); return m; };
    const insel = n => v => { v.ell(0, -1, 0, 5, 3.4, 4.4, 'stone:2,dirt:2,cobblestone:1', 0, (x, y) => y < 0); for (let x = -4; x <= 4; x++) for (let z = -4; z <= 4; z++) if (v.get(x, -1, z)) v.mix(x, -1, z, 'cobblestone:1,grass:3'); if (n) { baum(v, -1, 0, R, 0); lamp(v, 3, 1, 3); } else { lamp(v, -3, 0, 3); for (let i = 0; i < 6; i++) for (let j = -1; j < 2; j++) { v.set(-1 + i, i, j, 'smooth_sandstone|se'); if (i) v.set(-1 + i, i - 1, j, 'stone_bricks'); } } };
    const treib = [dr(insel(1), -33, 38, -14, 1, .22), dr(insel(0), 31, 40, -30, 1, -.2), dr(v => { for (let x = -4; x <= 4; x++) for (let z = -1; z <= 1; z++) { const e = Math.abs(x) === 4; if (e && z) continue; v.set(x, 0, z, 'spruce_planks'); if (z || e) v.set(x, 1, z, 'spruce_planks'); } v.box(0, 1, 0, 0, 6, 0, 'spruce_log|post'); for (let y = 2; y < 6; y++) for (let x = 1; x < 6 - (y - 2); x++) v.set(x, y, 0, (y % 2 ? 'white_wool' : 'red_wool') + '|panex'); v.set(-3, 2, 0, 'lantern|lamp'); }, 18, 47, 2, 1, .3), dr(v => { v.box(-2, 0, 0, 2, 0, 0, 'spruce_planks|slab'); v.box(-2, 0, -1, 2, 1, -1, 'spruce_planks|panex'); lamp(v, 4, 0, 4); }, -30, 55, 4, 1, .5), dr(v => { v.box(-2, 0, -1, 1, 4, 1, 'dark_oak_planks'); v.box(-3, 5, -1, 2, 5, 1, 'dark_oak_log'); v.box(-1, 1, 2, 0, 3, 2, 'ochre'); v.set(0, 6, 0, 'gold_block|post'); }, -20, 49, -22, .9, -.4), dr(v => { v.box(-3, 0, -1, 3, 0, 1, 'spruce_planks'); for (const x of [-3, 3]) for (const z of [-1, 1]) v.box(x, -2, z, x, -1, z, 'spruce_log|post'); v.set(-1, 1, 0, 'candle|candle'); v.set(1, 1, 0, 'bookshelf|slab'); }, 21, 27, -14, .7, .45)];
    const ltn = cubes(Array.from({ length: 60 }, () => 'shroomlight'), 1, (i, t, o) => { const a = hash(i, 1, 21) * TAU, x = Math.cos(a) * (18 + hash(i, 2, 21) * 26), z = -70 + hash(i, 3, 21) * 104, y = 14 + ((hash(i, 4, 21) * 48 + t * .5) % 48); o.position.set(x + Math.sin(t * .4 + i) * 1.2, y, z); o.scale.set(.6, .8, .6).multiplyScalar(ltn.k * sstep(14, 18, y) * (1 - sstep(56, 62, y)) + .001); }); root.add(ltn);
    let run = null;
    return { tick(t, it, ev) {
      /* bricht man ab, läuft das Ereignis ohne Kamera weich zu Ende */
      if (ev) run = { id: ev.id, k: ev.k, t }; let e = ev; if (!ev && run && it > 13) { const k = run.k + t - run.t; if (k >= 0 && k < 12.4 && t >= run.t) e = { id: run.id, k }; else run = null; }
      const KG = e && e.id === 'kippen' ? e.k : -1, KB = e && e.id === 'strassenbahn' ? e.k : -1;
      fold(it); const fin = it >= SLAM, turnd = KG < 0 ? 0 : sstep(1.2, 4.4, KG) * (1 - sstep(9, 11.4, KG)), S = sstep(4.5, 8.8, it); this.sky.uS.value.set(S, turnd, 0, 0);
      const cs = [0, 0, 0].map((_, i) => 0); for (const m of plates) { const { s, k, c } = m.info, b = st[c][k]; m.position.set(s * b[0], b[1], 0); if (k === 0) m.position.x = 0; m.rotation.z = s * b[2]; const n = sstep(.7, 2.3, b[2]), fl = S * .16, q = clamp(n + fl + turnd * (k === 0 ? .45 : 0) * (1 - n) - turnd * n * .3), u = m.u, ca = Math.cos(s * b[2]), sa = Math.sin(s * b[2]);
        u.uSunCol.value.set(mixn(1.75, .1, q), mixn(.96, .21, q), mixn(.36, .62, q)); u.uSkyCol.value.set(mixn(.23, .05, q), mixn(.21, .1, q), mixn(.3, .27, q));
        const md = [MOON[0] * ca - MOON[1] * sa, MOON[0] * sa + MOON[1] * ca, MOON[2]]; u.uSunDir.value.set(mixn(SUN[0], md[0], n), mixn(SUN[1], md[1], n), mixn(SUN[2], md[2], n)).normalize();
        u.uFogA.value.set(mixn(.46, .02, q), mixn(.23, .045, q), mixn(.12, .16, q)); u.uFogB.value.set(mixn(.6, .03, q), mixn(.3, .06, q), mixn(.14, .18, q)); u.uFog.value.set(...E.fog); u.uEmit.value = mixn(.2, .42, q); u.uBlock.value = mixn(.16, .42, q); }
      const vis = sstep(SLAM - .1, SLAM + 1.2, it); falls.forEach(f => { const per = ((t * 17) % 12 + 12) % 12, g = fin ? 1 : 0; f.visible = fin; const p = sstep(SLAM, SLAM + 1.1, it); f.position.set(f.x0, f.d < 0 ? -10 + 12 - per + (1 - p) * HGT : -12 + per - (1 - p) * HGT, f.z0); });
      tr.k = vis; pap.k = sstep(4, 8.5, it); ltn.k = sstep(9, 11, it); doves.it = pap.it = it; staub.it = it; staub.K = KG; tr.tick(t); gischt.tick(t); pap.tick(t); doves.tick(t); rauch.tick(t); staub.tick(t); ltn.tick(t);
      /* Uhr: tickt, bleibt bei 3.0 stehen, läuft nach dem Einrasten weiter, beim Kippen rasend rückwärts */
      const tick = x => { const f = Math.floor(x), r = x - f; return f + sstep(0, .18, r); }, stop = it < SLAM ? tick(Math.min(it, 3)) : 3 + tick(it > 90 ? t : it - SLAM); const sp = KG < 0 ? 0 : -6 * PI * 0 - (sstep(.3, 4.6, KG) * 5 - sstep(8.6, 11.6, KG) * 5); zeiger.h1 = .86 + stop / 60 + sp; zeiger.h2 = .2 - stop / 60 - sp; zeiger.off = !fin; zeiger.tick(t);
      /* Bahnen */
      for (const [m, z, o, v] of amb) { const u = it < 3 || fin ? o + v * t : o + v * t; ride(m, u, z); m.visible = it < 3.2 || it > SLAM + .2; if (it >= 3 && it < SLAM) m.visible = true; }
      const ub = KB < 0 ? U0 : uAt(KB); ride(last[0], ub, TRK[1]); ride(last[1], ub + 11, TRK[1]);
      pile.K = KG; pile.B = KB; pile.tick(t);
      for (const s of stands) { const j = KG > .6 && KG < 1.7 + s.d ? Math.sin(t * 24 + s.i) * .05 * sstep(.6, 1.7, KG) : 0; putG(s.h, KG, KG < 0 ? [0, 0] : grav(KG, s.d), s.y, s.x, s.z, (hash(s.i, 7, 5) - .5) * 1.1); s.h.rotation.z += j; const on = grav(Math.max(0, KG), s.d)[0]; s.m.u.uEmit.value = mixn(.2, .35, on); }
      for (const o of F4) { let [x, z, r, rn, ht] = kampf(t, o), y = .9, g = [0, 0], rz = 0, sp2 = 0;
        if (KG >= 0) { g = grav(KG, o.d); if (g[0] > .001 && g[0] < .999) { rn = .8; ht = .5 + .5 * Math.sin(t * 4 + o.i); sp2 = o.i % 2 ? .5 : -.5; } }
        if (KB >= 0 && o.i === 3) { /* springt auf, fährt mit, springt oben ab */
          const roof = (k) => { const u = uAt(k) + 11, p = at(u, 8.5, TRK[1]); return [p[0], p[1], TRK[1], p[2]]; }, j0 = kJump - .55, j1 = kJump + .35, off = 8.6; if (KB < j0) { r = 1.4; rn = 0; ht = KB > 1.2 ? .3 : 0; } else if (KB < j1) { const s = (KB - j0) / (j1 - j0), q = roof(j1); x = mixn(o.x, q[0], s * s); z = mixn(o.z, q[2], s); y = mixn(.9, q[1], Math.sin(s * PI / 2)) + Math.sin(s * PI) * 1.6; r = -PI / 2; rn = 1; } else if (KB < off) { const q = roof(KB), lp = q[3]; x = q[0]; y = q[1]; z = q[2]; rz = lp; r = -PI / 2; rn = 0; ht = .8; } else { const s = clamp((KB - off) / 2), q = roof(off), s2 = s * s; x = mixn(q[0], o.x, sstep(0, 1, s)); z = mixn(q[2], o.z, sstep(0, 1, s)); y = mixn(q[1], .9, s2); rz = q[3] + (q[3] < 0 ? 1 : -1) * Math.abs(q[3]) * sstep(0, .6, s); rn = s < 1 ? .7 : 0; r = mixn(-PI / 2, 1.2, s); } }
        if (KB >= 0 && o.i < 2) { const a = sstep(2.4, 3, KB) * (1 - sstep(5.6, 6.6, KB)); z -= a * 3.2; r = mixn(r, 0, a); ht *= 1 - a; }
        pf(o, r, t, rn, ht); putG(o.h, KG, g, y, x, z, sp2); if (KB >= 0) o.h.rotation.z = rz; }
      treib.forEach((m, i) => { const q = vis, b = m.base; m.visible = it > SLAM - 2.2; const rise = sstep(SLAM - 2.2, SLAM + 1.5, it); m.position.set(b[0] + Math.sin(t * .23 + i * 2) * 1.6, b[1] * rise + Math.sin(t * .4 + i) * 1.5 - (1 - rise) * 20, b[2] + Math.cos(t * .19 + i) * 1.5); m.rotation.set(Math.sin(t * .21 + i) * .35, t * m.sp + i, (i === 1 ? PI : 0) + Math.sin(t * .27 + i) * .3 + turnd * PI); });
      /* Lichter */
      const w = S; light(0, 0, 7, -3, 26, [.25 * w, .45 * w, .5 * w]); light(1, 0, HGT - 7, -3, 30, [.8 * vis, .5 * vis, .22 * vis]); light(2, 0, HGT / 2 - 1, -22, 34, [.7 * vis, .42 * vis, .16 * vis]);
      const hp = at(ub - 12, 3, TRK[1]); light(3, hp[0], hp[1], TRK[1], 24, KB > 0 ? [1.3 * sstep(0, 1, KB) * (1 - sstep(9.5, 10.6, KB)), .85 * sstep(0, 1, KB) * (1 - sstep(9.5, 10.6, KB)), .4 * sstep(0, 1, KB) * (1 - sstep(9.5, 10.6, KB))] : [0, 0, 0]);
      if (KG > 0) { const a = sstep(.8, 1.8, KG) * (1 - sstep(10.6, 12, KG)), y = mixn(4, HGT - 4, grav(KG, .4)[0]); light(4, 0, y, 2, 34, [.7 * a, .9 * a, 1.8 * a]); }
      const tl = at(amb[3][2] + amb[3][3] * t - 7, 3, TRK[2]); light(5, tl[0], tl[1], TRK[2], 18, [1.4, .9, .45]);
    } };
  },
  shake: (it, id, k) => id === 'kippen' ? .1 * sstep(.6, 1.6, k) * (1 - sstep(1.8, 2.6, k)) : id === 'strassenbahn' ? .16 * sstep(2, 3.2, k) * (1 - sstep(3.8, 4.8, k)) : it > 3.2 && it < SLAM ? .1 * sstep(3.2, 4.2, it) : 0,
  title: ({ x, y, t, rows, px, H, e3 }) => {
    const L = title.L || (title.L = (() => { const m = TITLES.kippstadt, n = m[0].length, c = []; let a = -1, id = 0; for (let i = 0; i <= n; i++) { const on = i < n && m.some(r => r[i] === '#'); if (on && a < 0) a = i; if (!on && a >= 0) { for (let j = a; j < i; j++) c[j] = [(a + i - 1) / 2, id]; a = -1; id++; } } return c; })());
    const [cx, id] = L[x], k = clamp((t - .05 - id * .085) / .75), u = k < 1 ? 1 - (1 - k) ** 3 : 1, over = Math.sin(k * PI) * .22 * k, a = PI * (1 - u - over * (1 - k) * 2), rx = x - cx, ry = y - (rows - 1) / 2, c = Math.cos(a), s = Math.sin(a);
    return { dx: (rx * c - ry * s - rx) * px, dy: (rx * s + ry * c - ry) * px - (1 - u) ** 2 * H * .2, a: sstep(0, .2, k) };
  },
  dur: 13.5, titleAt: 8.95, flash: [[SLAM, .55, [1, .86, .62]]],
  cam: [[0, [-6, 5, 17], [3, 13, -30], 60, 0], [2.6, [-3, 6, 20], [0, 18, -36], 56, 0], [4, [0, 11, 26], [0, 20, -50], 62, 0], [5.6, [3, 17, 34], [0, 26, -60], 74, .12], [7.2, [2, 27, 36], [0, 36, -50], 84, .9], [8.5, [0, 36, 34], [0, 38, -40], 82, 2.5], [10, [4, 37, 36], [0, 37, -40], 78, 5.0], [11.6, [-12, 40, 42], [2, 34, -24], 72, 6.2], [13.5, [-25, 44, 34], [4, 33, -17], 75, TAU]],
  orbit: { c: [0, 33, -12], az: [-.75, .75], el: [-.32, .3], r: [26, 54] }
});
const title = SCENES[SCENES.length - 1].title;
}
