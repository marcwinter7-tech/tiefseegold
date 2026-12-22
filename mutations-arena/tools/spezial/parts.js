'use strict';
/* Welche Teile jeder Szene echte Blöcke werden und welche Modelle. */
module.exports = only => {
  const B = require('./bake.js'), { bake, blocks, scene, artLight, mcLight, X } = B, { Vox, noise, hash, clouds, mixn } = X, on = id => !only.length || only.includes(id);
  /* halbe Auflösung für ferne Kopien */
  const half = v => { const o = v.o.map(q => Math.floor(q / 2)), r = new Vox(o[0], o[1], o[2], o[0] + (v.w >> 1) + 1, o[1] + (v.h >> 1) + 1, o[2] + (v.d >> 1) + 1); for (let y = 0; y < r.h; y++) for (let z = 0; z < r.d; z++) for (let x = 0; x < r.w; x++) { const c = {}; let b = 0, n = 0, t = 0; for (let i = 0; i < 8; i++) { const id = v.get((x + o[0]) * 2 + (i & 1), (y + o[1]) * 2 + (i >> 1 & 1), (z + o[2]) * 2 + (i >> 2)); if (id && X.DEFS[id].full) { t++; c[id] = (c[id] || 0) + (X.DEFS[id].g ? 3 : 1); if (c[id] > n) { n = c[id]; b = id; } } } if (t > 1) r.a[(y * r.d + z) * r.w + x] = b; } return r; };

  if (on('ereignishorizont')) {
    const { s, v } = scene('ereignishorizont'), li = artLight(s.env, { gain: 1.25 });
    blocks(s.id, [[v[0]]]);
    bake('loch_ring', v[1], { den: 8, light: li, sun: [0, .3, -1], at: [.5, .5, .5], quad: 10 });
    v.slice(2).forEach((q, i) => bake('loch_insel_' + i, q, { den: 8, light: li, sun: s.env.sun, at: [.5, 0, .5], quad: 10 }));
    for (const n of ['end_stone_bricks', 'smooth_basalt', 'quartz_bricks', 'obsidian', 'gold_block', 'magma']) { const c = new Vox(0, 0, 0, 0, 0, 0); c.set(0, 0, 0, n); bake('loch_stein_' + n, c, { den: 16, light: li, sun: [.4, .8, -.6] }); }
  }
  if (on('himmelswal')) {
    const { s, v } = scene('himmelswal'), [body, finR, finL, tail, cg] = [v[0], v.find(q => q.o[0] === -40), v.find(q => q.o[0] === 0 && q.w === 41), v.find(q => q.o[0] === -30), v.find(q => q.w === 64)];
    const mc = mcLight([.93, .9, .95]);
    blocks(s.id, [[body]]);
    /* Kameraorte des Intros, umgerechnet in die (geneigte) Lage des Wals */ const cam = [[52, 20, -92], [51, -8, -71], [48, -31, -53], [45, -50, -41], [44, -59, -39], [48, -48, -45], [52, -30, -48], [54, -12, -47], [55, 5, -43], [57, 10, -44], [59, 0, -48], [60, -1, -44], [60, 0, -42]];
    bake('wal_koerper', body, { den: 8, light: mc, at: [0, 0, 0], views: cam, quad: 14, maxRect: 512 });
    bake('wal_flosse_l', finL, { den: 8, light: mc, at: [0, 0, 0], quad: 30 }); bake('wal_flosse_r', finR, { den: 8, light: mc, at: [0, 0, 0], quad: 30 }); bake('wal_fluke', tail, { den: 8, light: mc, at: [0, 0, 0], quad: 20 });
    const all = new Vox(-60, -40, -56, 60, 16, 80); for (const [q, ox, oy, oz] of [[body, 0, 0, 0], [finR, -17, -20, -18], [finL, 17, -20, -18], [tail, 0, -8, 46]]) for (let y = 0; y < q.h; y++) for (let z = 0; z < q.d; z++) for (let x = 0; x < q.w; x++) { const b = q.a[(y * q.d + z) * q.w + x]; if (b) { const i = all.i(x + q.o[0] + ox, y + q.o[1] + oy, z + q.o[2] + oz); if (i >= 0) all.a[i] = b; } }
    bake('wal_kalb', half(all), { den: 4, light: artLight(s.env, { gain: 1.1 }), sun: s.env.sun, at: [0, -5, 0], boxes: false, quad: 40 });
    bake('wal_wolken', cg, { den: 4, light: artLight(s.env), sun: [.6, .5, .3], at: [32, 0, 32], skip: [1], quad: 60 });
  }
  if (on('mitternachtsexpress')) {
    const { s, v } = scene('mitternachtsexpress'), ter = v[0], t1 = v[1], t2 = v[2], rad = v[3], li = artLight(s.env, { gain: 1.3 }), P = 128;
    blocks(s.id, [[t1], [t2]]);
    /* Schienen und Schwellen in die Kiesfläche malen, Schneeauflage auf Bäume */
    const S = {}, carpet = new Set(); for (let y = 0; y < ter.h; y++) for (let z = 0; z < ter.d; z++) for (let x = 0; x < ter.w; x++) { const i = (y * ter.d + z) * ter.w + x, b = ter.a[i]; if (!b) continue; const D = X.DEFS[b]; if (D.boxes && D.n === 'snow') { ter.a[i] = 0; carpet.add((x + ter.o[0]) + ',' + (y - 1 + ter.o[1]) + ',' + (z + ter.o[2])); } else if (D.boxes && y + ter.o[1] === -9 && Math.abs(x + ter.o[0]) < 11) ter.a[i] = 0; }
    const over = (R, cx, cy, x, y, z, f, d) => {
      const put = (i, j, r, g, b) => { const p = ((cy + j) * R.W + cx + i) * 4; R.px[p] = r; R.px[p + 1] = g; R.px[p + 2] = b; R.px[p + 3] = 255; };
      if (carpet.has(x + ',' + y + ',' + z)) { if (f === 0) for (let j = 0; j < d; j++) for (let i = 0; i < d; i++) { const q = 118 + (hash(x * 4 + i, 5, z * 4 + j) * 22 | 0); put(i, j, q - 30, q - 8, q + 34); } else if (f > 1) for (let i = 0; i < d; i++) put(i, d - 1, 92, 112, 150); }
      if (f === 0 && y === -10 && Math.abs(x) < 11) { const ax = Math.abs(x); if (ax >= 3 && ax <= 9) for (let j = 0; j < d; j++) for (let i = 0; i < d; i++) if ((z * d + j) % 8 < 3) put(i, j, 52, 38, 34); if (ax === 4 || ax === 8) for (let j = 0; j < d; j++) for (let i = 1; i < 3; i++) put(i, j, i === 1 ? 142 : 104, i === 1 ? 158 : 118, i === 1 ? 190 : 150); }
    };
    // an der Naht der Schleife nur Flächen weglassen, die der Nachbar wirklich verdeckt (sonst schaut man in den Berg)
    const solid = (x, y, z) => { const b = ter.a[((y - ter.o[1]) * ter.d + z - ter.o[2]) * ter.w + x - ter.o[0]]; return b && X.DEFS[b].full; };
    const vw = []; for (let z = -80; z <= 208; z += 24) for (const [x, y] of [[-7, 4], [7, 4], [30, 16], [-26, 10], [0, -4]]) vw.push([x, y, z]);
    for (let k = 0; k < 4; k++) bake('zug_land_' + k, ter, { den: 4, light: (c, f, L, e) => li(c, f, { ...L, k: Math.max(.62, L.k) }, e), sun: [-.6, .62, -.45], at: [0, 0, k * 32 + 16], views: vw, reach: 110, quad: 26, over, skip: [1], sel: (x, y, z, f) => z >= k * 32 && z < k * 32 + 32 && !((z === 0 && f === 3 || z === P - 1 && f === 2) && solid(x, y, z ? 0 : P - 1)) });
    bake('zug_rad', rad, { den: 8, light: li, at: [.5, .5, .5], quad: 60 });
  }
  if (on('blutmond-kathedrale')) { const { s, v } = scene('blutmond-kathedrale'), ex = []; for (const sd of [-1, 1]) for (let z = -31; z <= 34; z += 10) for (let k = -1; k <= 1; k++) for (const y of k ? [13, 11] : [13]) ex.push([sd * 8, y, z + k, 'red_wall_banner[facing=' + (sd > 0 ? 'west' : 'east') + ']']); blocks(s.id, [[v[0]]], ex); }
  if (on('haende-des-titanen')) {
    const { s, v } = scene('haende-des-titanen'), T = v[0], K = v[1], lid = v[2], A = v[v.length - 2], cg = v[v.length - 1]; const mc = mcLight([.93, .92, .93]);
    const isEye = (x, y, z) => Math.abs(x) >= 5 && Math.abs(x) <= 12 && y >= 24 && y <= 27 && z === 14;
    blocks(s.id, [[T, (x, y, z) => z > -96 || y > -10], [A]]);
    const vw = [[0, 40, 90], [-40, 30, 90], [40, 30, 90], [0, 5, 80], [0, -20, 90], [-60, 60, 60], [60, 60, 60]];
    bake('titan_kopf', K, { den: 8, light: mc, at: [0, 0, 0], views: vw, quad: 14, sel: (x, y, z) => !isEye(x, y, z) });
    bake('titan_augen', K, { den: 16, light: () => [.8, 1, .97], at: [0, 0, 0], quad: 60, boxes: false, sel: (x, y, z, f) => isEye(x, y, z) && f === 2 });
    bake('titan_lid', lid, { den: 8, light: mc, at: [.5, 0, 0] });
    bake('titan_wolken', cg, { den: 4, light: artLight(s.env), sun: [.6, .6, .4], at: [24, 0, 24], skip: [1], quad: 60 });
  }
};
