'use strict';
/* Überträgt die fünf Special-Arenen aus dem abgenommenen Entwurf (scenes.js) ins Spiel:
     blocks  – begehbare/feste Teile als Blockzustände  -> src/main/resources/spezial/<id>.bin (gzip)
     models  – bewegte Teile und Hintergrund als Pack-Modelle mit eingebackenem Licht -> models/item/spz_*, textures/block/spezial
   Aufruf: node tools/spezial/bake.js [szene …]   (Himmel und Loch macht sky.js) */
const fs = require('fs'), path = require('path'), zlib = require('zlib'), vm = require('vm');
const D = __dirname + '/', ROOT = path.resolve(D, '../..') + '/', PACK = (process.env.SPZ_OUT || ROOT + 'resourcepack/assets/mutationsarena').replace(/\/$/, '') + '/';
global.THREE = require(D + 'three.min.js'); global.window = global; global.document = {};
const only = process.argv.slice(2);

/* ---- PNG lesen/schreiben (RGBA, 8 Bit) ---- */
function crcT() { const t = []; for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; }
const CT = crcT(), crc = b => { let c = 0xffffffff; for (const x of b) c = CT[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
function png(file, w, h, px) {
  const ch = (t, d) => { const b = Buffer.alloc(12 + d.length); b.writeUInt32BE(d.length, 0); b.write(t, 4, 'latin1'); d.copy(b, 8); b.writeUInt32BE(crc(b.subarray(4, 8 + d.length)), 8 + d.length); return b; };
  const raw = Buffer.alloc(h * (w * 4 + 1)); for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; Buffer.from(px.buffer, px.byteOffset + y * w * 4, w * 4).copy(raw, y * (w * 4 + 1) + 1); }
  const hd = Buffer.alloc(13); hd.writeUInt32BE(w, 0); hd.writeUInt32BE(h, 4); hd[8] = 8; hd[9] = 6;
  fs.writeFileSync(file, Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), ch('IHDR', hd), ch('IDAT', zlib.deflateSync(raw, { level: 9 })), ch('IEND', Buffer.alloc(0))]));
}
function readPng(f) { // nur für tex.png (RGBA oder Palette)
  const b = fs.readFileSync(f); let p = 8, id = [], w, h, ct, pal, tr; while (p < b.length) { const n = b.readUInt32BE(p), t = b.toString('latin1', p + 4, p + 8), d = b.subarray(p + 8, p + 8 + n); if (t === 'IHDR') { w = d.readUInt32BE(0); h = d.readUInt32BE(4); ct = d[9]; if (d[8] !== 8) throw 'bit'; } if (t === 'PLTE') pal = d; if (t === 'tRNS') tr = d; if (t === 'IDAT') id.push(d); p += 12 + n; }
  const r = zlib.inflateSync(Buffer.concat(id)), bp = ct === 6 ? 4 : ct === 2 ? 3 : 1, L = w * bp, o = Buffer.alloc(L * h), out = new Uint8Array(w * h * 4);
  for (let y = 0; y < h; y++) { const f = r[y * (L + 1)]; for (let x = 0; x < L; x++) { const v = r[y * (L + 1) + 1 + x], a = x >= bp ? o[y * L + x - bp] : 0, u = y ? o[(y - 1) * L + x] : 0, c = x >= bp && y ? o[(y - 1) * L + x - bp] : 0; let q = 0; if (f === 1) q = a; else if (f === 2) q = u; else if (f === 3) q = (a + u) >> 1; else if (f === 4) { const e = a + u - c, pa = Math.abs(e - a), pb = Math.abs(e - u), pc = Math.abs(e - c); q = pa <= pb && pa <= pc ? a : pb <= pc ? u : c; } o[y * L + x] = v + q; } }
  for (let i = 0; i < w * h; i++) { if (bp === 1) { const k = o[i]; out[i * 4] = pal[k * 3]; out[i * 4 + 1] = pal[k * 3 + 1]; out[i * 4 + 2] = pal[k * 3 + 2]; out[i * 4 + 3] = tr && k < tr.length ? tr[k] : 255; } else for (let c = 0; c < 4; c++) out[i * 4 + c] = c < bp ? o[i * bp + c] : 255; }
  return { w, h, px: out };
}

/* ---- Szenen ohne Grafikkarte laden: Netze behalten ihr Blockgitter ---- */
const src = ['tex.js', 'engine.js', 'scenes.js'].map(f => fs.readFileSync(D + f, 'utf8').replace(/^'use strict';/, '')).join('\n')
  .replace('const SCENES = [];', 'Vox.prototype.mesh=function(){const G=new THREE.BufferGeometry();G.vox=this;return G;};const SCENES = [];');
vm.runInThisContext(src + '\nglobalThis.X={SCENES,Vox,DEFS,F,SHAPE,IDS,TEX,noise,hash,rng,clouds,clamp,mixn,sstep};');
const { SCENES, Vox, DEFS, F, clamp, mixn, noise, hash } = X;
const TEXPX = readPng(D + 'tex.png');
const nameOf = []; const KEY = id => Object.keys(X.IDS).find(k => X.IDS[k] === id);
const keyName = id => nameOf[id] || (nameOf[id] = KEY(id));

/* Texturkachel in d×d Pixel (linear gemittelt), Rückgabe Float [r,g,b (linear), a] */
const tileC = {};
function tile(layer, d) {
  const k = layer * 100 + d; if (tileC[k]) return tileC[k]; const o = new Float32Array(d * d * 4), s = 16 / d, X0 = layer % 16 * 16, Y0 = (layer >> 4) * 16;
  for (let y = 0; y < d; y++) for (let x = 0; x < d; x++) { let r = 0, g = 0, b = 0, a = 0; for (let j = 0; j < s; j++) for (let i = 0; i < s; i++) { const q = ((Y0 + y * s + j) * TEXPX.w + X0 + x * s + i) * 4, al = TEXPX.px[q + 3] / 255; a += al; r += al * (TEXPX.px[q] / 255) ** 2.2; g += al * (TEXPX.px[q + 1] / 255) ** 2.2; b += al * (TEXPX.px[q + 2] / 255) ** 2.2; } const i = (y * d + x) * 4; if (a > 0) { o[i] = r / a; o[i + 1] = g / a; o[i + 2] = b / a; } o[i + 3] = a / (s * s); }
  return tileC[k] = o;
}
/* Minecraft dunkelt Modellseiten nach Richtung ab (oben 1, unten .4, z .74, x .5) – im Entwurfslicht wird das herausgerechnet */
const FACT = [1, .4, .74, .74, .5, .5];
const aces = x => clamp(x * (2.51 * x + .03) / (x * (2.43 * x + .59) + .14));
/* Licht wie im Entwurf: Himmel, Sonne mit Schatten, Fackellicht, Eigenleuchten, Tonwertkurve */
const artLight = (env, o = {}) => (c, f, L, e) => {
  const n = F[f][0], sl = Math.hypot(...env.sun), nd = Math.max(0, (n[0] * env.sun[0] + n[1] * env.sun[1] + n[2] * env.sun[2]) / sl), ao = (.45 + .55 * L.ao) * (.72 + .28 * n[1] + .1 * Math.abs(n[2])), sk = Math.pow(L.k, 1.6), r = [0, 0, 0], ex = env.exp * (o.gain || 1);
  for (let i = 0; i < 3; i++) { const bl = Math.pow(L.b[i], 2) * (o.block === undefined ? 1 : o.block); let v = c[i] * (env.sky[i] * sk * ao + env.sunCol[i] * L.s * nd + bl * (.35 + .65 * ao)) + c[i] * e * 2.6 * (o.emit === undefined ? 1 : o.emit); r[i] = aces(v * ex); }
  const g = r[0] * .3 + r[1] * .59 + r[2] * .11; for (let i = 0; i < 3; i++) r[i] = Math.pow(clamp(mixn(g, r[i], 1.14)), 1 / 2.2) / (o.raw ? 1 : FACT[f]); return r;
};
/* Licht wie Minecraft die echten Blöcke zeigt – für Teile, die nahtlos an echte Blöcke grenzen */
const MCF = [1, .5, .8, .8, .6, .6];
const mcLight = (sky, o = {}) => (c, f, L, e) => {
  const q = v => { v = clamp(v); return v / (4 - 3 * v); }, sk = q(L.k), b = q(Math.max(...L.b)), a = 1 - (1 - L.ao) * .55, r = [];
  const bt = [1, .87, .68]; for (let i = 0; i < 3; i++) { const l = Math.max(e > .4 ? 1 : 0, clamp(sk * sky[i] + b * bt[i] * .95 + .04)); r[i] = Math.pow(c[i], 1 / 2.2) * l * (e > .4 ? 1 : a * (o.warm ? 1 + o.warm[i] * L.s * Math.max(0, F[f][0][0] * .8 + .2) : 1)) * MCF[f] / FACT[f]; } return r;
};

/* ---- Netz: sichtbare Seiten je Ebene zu Rechtecken zusammenfassen (Löcher durchsichtig), Licht einbacken ---- */
function bake(name, v, o) {
  const { w, h, d } = v, a = v.a, den = o.den || 8, { L, op, lit } = v.bake(o.sun || [.5, 1, .3]), N = [w, h, d], org = v.o, ix = (x, y, z) => (y * d + z) * w + x, inr = (x, y, z) => x >= 0 && y >= 0 && z >= 0 && x < w && y < h && z < d;
  const sel = o.sel || (() => true), views = o.views, els = [], rects = []; let nf = 0;
  const AX = [[0, 2, 1], [0, 2, 1], [0, 1, 2], [0, 1, 2], [2, 1, 0], [2, 1, 0]]; // u, v, Normale je Seite
  const see = (x, y, z, f) => { if (!views) return true; const n = F[f][0], px = x + .5 + n[0] * .55, py = y + .5 + n[1] * .55, pz = z + .5 + n[2] * .55; for (const V of views) { let dx = V[0] - org[0] - px, dy = V[1] - org[1] - py, dz = V[2] - org[2] - pz; if (dx * n[0] + dy * n[1] + dz * n[2] <= 0) continue; const l = Math.hypot(dx, dy, dz), st = Math.min(l, o.reach || 170); dx /= l; dy /= l; dz /= l; let ok = true; for (let t = .4; t < st; t += .8) { const X = Math.floor(px + dx * t), Y = Math.floor(py + dy * t), Z = Math.floor(pz + dz * t); if (!inr(X, Y, Z)) break; if (op[ix(X, Y, Z)]) { ok = false; break; } } if (ok) return true; } return false; };
  const faceL = (x, y, z, f) => { // Licht an den vier Ecken: [uv 00,10,01,11]
    const n = F[f][0], [u, vv] = AX[f], X = x + n[0], Y = y + n[1], Z = z + n[2], out = [];
    for (let c = 0; c < 4; c++) { const s1 = c & 1 ? 1 : -1, s2 = c & 2 ? 1 : -1, p1 = [X, Y, Z], p2 = [X, Y, Z], p3 = [X, Y, Z]; p1[u] += s1; p2[vv] += s2; p3[u] += s1; p3[vv] += s2; const o1 = inr(...p1) && op[ix(...p1)], o2 = inr(...p2) && op[ix(...p2)], o3 = inr(...p3) && op[ix(...p3)], q = o1 && o2 ? 0 : 3 - (o1 ? 1 : 0) - (o2 ? 1 : 0) - (o3 ? 1 : 0); let r = 0, g = 0, b = 0, k = 0, s = 0, m = 0;
      for (const p of [[X, Y, Z], p1, p2, o1 && o2 ? null : p3]) { if (!p) continue; if (!inr(...p)) { k += 15; s++; m++; continue; } const j = ix(...p); if (op[j]) continue; r += L[0][j]; g += L[1][j]; b += L[2][j]; k += L[3][j]; s += lit(...p); m++; } m = m || 1; out.push([r / m / 15, g / m / 15, b / m / 15, k / m / 15, s / m, q / 3]); } return out; };
  const paint = (R, cx, cy, layer, f, lc, e, tu, tv, tw, th, flipU, flipV) => { // Pixel eines (Teil-)Blocks malen; tu.. in 1/16
    const T = tile(layer, den); for (let j = 0; j < th; j++) for (let i = 0; i < tw; i++) { const U = (i + .5) / den, V = (j + .5) / den, tx = clamp(flipU ? den - 1 - i - tu : i + tu, 0, den - 1), ty = clamp(flipV ? den - 1 - j - tv : j + tv, 0, den - 1), q = (ty * den + tx) * 4; if (T[q + 3] < .45) continue; const m = k => mixn(mixn(lc[0][k], lc[1][k], U), mixn(lc[2][k], lc[3][k], U), V); const r = o.light([T[q], T[q + 1], T[q + 2]], f, { b: [m(0), m(1), m(2)], k: m(3), s: m(4), ao: m(5) }, e); const p = ((cy + j) * R.W + cx + i) * 4; for (let k = 0; k < 3; k++) R.px[p + k] = Math.round(clamp(r[k]) * 255); R.px[p + 3] = 255; } };
  for (let f = 0; f < 6; f++) {
    if (o.skip && o.skip.includes(f)) continue; const n = F[f][0], [u, vv, nn] = AX[f], A = N[u], B = N[vv];
    for (let s = 0; s < N[nn]; s++) {
      const mask = new Uint8Array(A * B); let any = 0; const p = [0, 0, 0]; p[nn] = s;
      for (let j = 0; j < B; j++) for (let i = 0; i < A; i++) { p[u] = i; p[vv] = j; const id = a[ix(p[0], p[1], p[2])]; if (!id || !DEFS[id].full) continue; if (!sel(p[0] + org[0], p[1] + org[1], p[2] + org[2], f, id)) continue; const X = p[0] + n[0], Y = p[1] + n[1], Z = p[2] + n[2]; if (inr(X, Y, Z)) { const k = ix(X, Y, Z); if (op[k] || a[k] === id && DEFS[id].cut) continue; } if (!see(p[0], p[1], p[2], f)) continue; mask[j * A + i] = 1; any++; }
      if (!any) continue; nf += any;
      const I = new Int32Array((A + 1) * (B + 1)); for (let j = 0; j < B; j++) for (let i = 0; i < A; i++) I[(j + 1) * (A + 1) + i + 1] = I[j * (A + 1) + i + 1] + I[(j + 1) * (A + 1) + i] - I[j * (A + 1) + i] + mask[j * A + i];
      const cnt = (x0, y0, x1, y1) => I[y1 * (A + 1) + x1] - I[y0 * (A + 1) + x1] - I[y1 * (A + 1) + x0] + I[y0 * (A + 1) + x0], BC = o.quad || 24, mx = Math.floor((o.maxRect || 512) / den);
      const shrink = r => { let [x0, y0, x1, y1] = r; if (!cnt(x0, y0, x1, y1)) return null; while (!cnt(x0, y0, x0 + 1, y1)) x0++; while (!cnt(x1 - 1, y0, x1, y1)) x1--; while (!cnt(x0, y0, x1, y0 + 1)) y0++; while (!cnt(x0, y1 - 1, x1, y1)) y1--; return [x0, y0, x1, y1]; }, ar = r => r ? (r[2] - r[0]) * (r[3] - r[1]) + BC : 0;
      const done = [], st = [shrink([0, 0, A, B])];
      while (st.length) { const r = st.pop(); if (!r) continue; const W = r[2] - r[0], H = r[3] - r[1], big = W > mx || H > mx, full = cnt(...r) === W * H; let best = big ? 1e9 : ar(r), cut = null; if (!full || big) { for (let x = r[0] + 1; x < r[2]; x++) { const l = shrink([r[0], r[1], x, r[3]]), q = shrink([x, r[1], r[2], r[3]]), c = ar(l) + ar(q); if (c < best) { best = c; cut = [l, q]; } } for (let y = r[1] + 1; y < r[3]; y++) { const l = shrink([r[0], r[1], r[2], y]), q = shrink([r[0], y, r[2], r[3]]), c = ar(l) + ar(q); if (c < best) { best = c; cut = [l, q]; } } } if (cut) st.push(...cut); else done.push(r); }
      for (const [x0, y0, x1, y1] of done) {
        const R = { W: (x1 - x0) * den, H: (y1 - y0) * den }; R.px = new Uint8ClampedArray(R.W * R.H * 4);
        for (let j = y0; j < y1; j++) for (let i = x0; i < x1; i++) { if (!mask[j * A + i]) continue; p[u] = i; p[vv] = j; const id = a[ix(p[0], p[1], p[2])], De = DEFS[id], e = De.g ? De.g[3] : 0; let layer = De.l[f === 0 ? 0 : f === 1 ? 2 : 1]; paint(R, (i - x0) * den, (j - y0) * den, layer, f, faceL(p[0], p[1], p[2], f), e, 0, 0, den, den, f === 3 || f === 4, f > 1); if (o.over) o.over(R, (i - x0) * den, (j - y0) * den, p[0] + org[0], p[1] + org[1], p[2] + org[2], f, den); }
        const lo = [0, 0, 0], hi = [0, 0, 0]; lo[u] = x0; hi[u] = x1; lo[vv] = y0; hi[vv] = y1; lo[nn] = hi[nn] = s + (n[nn] > 0 ? 1 : 0); R.f = f; R.lo = lo; R.hi = hi; rects.push(R);
      }
    }
  }
  if (o.boxes !== false) for (let y = 0; y < h; y++) for (let z = 0; z < d; z++) for (let x = 0; x < w; x++) { // Platten, Laternen, Mauern …
    const id = a[ix(x, y, z)]; if (!id) continue; const De = DEFS[id]; if (De.full || De.plant || !De.boxes || !sel(x + org[0], y + org[1], z + org[2], -1, id)) continue; const j = ix(x, y, z), l = [L[0][j] / 15, L[1][j] / 15, L[2][j] / 15, L[3][j] / 15, lit(x, y, z), .92], lc = [l, l, l, l], e = De.g ? De.g[3] : 0;
    for (const bx of De.boxes) for (let f = 0; f < 6; f++) { if (o.skip && o.skip.includes(f)) continue; const nn = F[f][0], [u, vv, na] = AX[f], edge = nn[na] > 0 ? bx[na + 3] === 16 : bx[na] === 0; if (edge) { const X = x + nn[0], Y = y + nn[1], Z = z + nn[2]; if (inr(X, Y, Z) && op[ix(X, Y, Z)]) continue; } if (!see(x, y, z, f)) continue;
      const s = den / 16, tw = Math.max(1, Math.round((bx[u + 3] - bx[u]) * s)), th = Math.max(1, Math.round((bx[vv + 3] - bx[vv]) * s)), R = { W: tw, H: th, px: new Uint8ClampedArray(tw * th * 4), f }; paint(R, 0, 0, De.l[f === 0 ? 0 : f === 1 ? 2 : 1], f, lc, e, Math.floor(bx[u] * s), Math.floor(bx[vv] * s), tw, th, f === 3 || f === 4, f > 1);
      const b = [x, y, z], lo = [0, 1, 2].map(k => b[k] + bx[k] / 16), hi = [0, 1, 2].map(k => b[k] + bx[k + 3] / 16); lo[na] = hi[na] = nn[na] > 0 ? hi[na] : lo[na]; R.lo = lo; R.hi = hi; rects.push(R); }
  }
  /* Löcher mit Nachbarfarben füllen (gegen Säume in der Ferne) */
  for (const R of rects) { let r = 0, g = 0, b = 0, m = 0; for (let i = 0; i < R.px.length; i += 4) if (R.px[i + 3]) { r += R.px[i]; g += R.px[i + 1]; b += R.px[i + 2]; m++; } if (m) for (let i = 0; i < R.px.length; i += 4) if (!R.px[i + 3]) { R.px[i] = r / m; R.px[i + 1] = g / m; R.px[i + 2] = b / m; } R.m = m; }
  const rs = rects.filter(r => r.m); rs.sort((p, q) => q.H - p.H || q.W - p.W);
  /* gleiche Bilder nur einmal */
  const seen = new Map(), uniq = []; for (const R of rs) { const k = R.W + 'x' + R.H + ':' + Buffer.from(R.px.buffer).toString('latin1'); const u = seen.get(k); if (u) R.same = u; else { seen.set(k, R); uniq.push(R); } }
  const area = uniq.reduce((s, r) => s + (r.W + 2) * (r.H + 2), 0); let TW = Math.max(16, Math.ceil(Math.max(Math.sqrt(area * 1.04), ...uniq.map(r => r.W + 2)) / 16) * 16), x = 0, y = 0, sh = 0; TW = Math.min(2048, TW);
  for (const R of uniq) { if (x + R.W + 2 > TW) { x = 0; y += sh; sh = 0; } R.x = x + 1; R.y = y + 1; x += R.W + 2; sh = Math.max(sh, R.H + 2); } const TH = Math.ceil((y + sh) / 16) * 16, out = new Uint8Array(TW * TH * 4);
  for (const R of uniq) for (let j = -1; j <= R.H; j++) for (let i = -1; i <= R.W; i++) { const q = (clamp(j, 0, R.H - 1) * R.W + clamp(i, 0, R.W - 1)) * 4, t = ((R.y + j) * TW + R.x + i) * 4; for (let k = 0; k < 4; k++) out[t + k] = R.px[q + k]; }
  /* Modell: längste Seite auf 48 Einheiten; Mitte = o.at (Drehpunkt) */
  const at = o.at || [0, 1, 2].map(k => org[k] + N[k] / 2); let far = 0; for (const R of rs) for (let k = 0; k < 3; k++) far = Math.max(far, Math.abs(R.lo[k] + org[k] - at[k]), Math.abs(R.hi[k] + org[k] - at[k])); const sc = far / 1.5, U = q => +q.toFixed(4), dir = ['up', 'down', 'south', 'north', 'east', 'west'];
  for (const R of rs) { const q = R.same || R, cv = (k, t) => U((t + org[k] - at[k]) / sc * 16 + 8), u0 = q.x / TW * 16, u1 = (q.x + q.W) / TW * 16, v0 = q.y / TH * 16, v1 = (q.y + q.H) / TH * 16, f = R.f; const uv = f === 0 ? [u0, v0, u1, v1] : f === 1 ? [u0, v1, u1, v0] : f === 2 ? [u0, v1, u1, v0] : f === 3 ? [u1, v1, u0, v0] : f === 4 ? [u1, v1, u0, v0] : [u0, v1, u1, v0]; els.push({ from: [0, 1, 2].map(k => cv(k, R.lo[k])), to: [0, 1, 2].map(k => cv(k, R.hi[k])), faces: { [dir[f]]: { texture: '#t', uv: uv.map(q => +q.toFixed(5)) } } }); }
  write(name, els, { t: [TW, TH, out] }); META[name] = +sc.toFixed(5); TOTAL += TW * TH; console.log(name.padEnd(22), 'Seiten', nf, '-> Flächen', els.length, 'Textur', TW + 'x' + TH, 'Maßstab', sc.toFixed(2));
}
const META = fs.existsSync(ROOT + 'src/main/resources/spezial/modelle.json') ? JSON.parse(fs.readFileSync(ROOT + 'src/main/resources/spezial/modelle.json')) : {}; let TOTAL = 0;
function write(name, els, tex) {
  for (const p of ['models/item', 'items', 'textures/block/spezial']) fs.mkdirSync(PACK + p, { recursive: true });
  const t = { particle: 'mutationsarena:block/spezial/' + name }; for (const k in tex) { const n = k === 't' ? name : name + '_' + k; png(PACK + 'textures/block/spezial/' + n + '.png', ...tex[k]); t[k] = 'mutationsarena:block/spezial/' + n; }
  fs.writeFileSync(PACK + 'models/item/spz_' + name + '.json', JSON.stringify({ textures: t, elements: els })); fs.writeFileSync(PACK + 'items/spz_' + name + '.json', JSON.stringify({ model: { type: 'minecraft:model', model: 'mutationsarena:item/spz_' + name } }));
}

/* ---- Blockzustände ---- */
const ST = {
  grass: 'grass_block', magma: 'magma_block', hay: 'hay_block', bone: 'bone_block', chain: 'iron_chain', verdant: 'verdant_froglight', ochre: 'ochre_froglight', snow: 'snow_block', bell_side: 'bell', barrel: 'barrel[facing=up]',
  copper_bulb_lit: 'waxed_copper_bulb[lit=true]', oxidized_copper_bulb_lit: 'waxed_oxidized_copper_bulb[lit=true]', redstone_lamp_on: 'redstone_lamp[lit=true]', water: 'water[level=8]',
  'quartz_pillar|wall': null, 'lantern|lamp': 'lantern', 'lantern|hang': 'lantern[hanging=true]', 'verdant|thin': 'verdant_froglight', 'bell_side|thin': 'bell[attachment=floor,facing=east]', 'iron_block|post': 'iron_bars', 'gold_block|wall': 'gold_block', 'gold_block|slab': 'gold_block', 'gold_block|beamx': 'iron_chain[axis=x]', 'gold_block|beamz': 'iron_chain[axis=z]', 'dark_oak_planks|post': 'dark_oak_fence', 'candle|candle': 'candle[candles=3,lit=true]', 'red_candle|candle': 'red_candle[candles=3,lit=true]',
  'smooth_basalt|slab': 'polished_deepslate_slab', 'copper_grate|slab': 'waxed_cut_copper_slab', 'spruce_planks|top': 'spruce_slab[type=top]', 'gold_block|top': 'waxed_cut_copper_slab[type=top]', 'red_wool|carpet': 'red_carpet', 'gold_block|panez': null, 'red_wool|panez': null, 'polished_andesite|wall': 'andesite_wall', 'stone|post': 'cobblestone_wall', 'deepslate_bricks|post': 'deepslate_brick_wall', 'mossy_cobblestone|wall': 'mossy_cobblestone_wall'
};
const sing = n => n.replace(/bricks$/, 'brick').replace(/tiles$/, 'tile').replace(/_planks$/, '');
function state(k) {
  if (k in ST) return ST[k]; const [n, s] = k.split('|'), b = ST[n] || n;
  if (!s) return /_leaves$/.test(b) ? b + '[persistent=true]' : b; if (s === 'slab') return sing(n) + '_slab'; if (s === 'top') return sing(n) + '_slab[type=top]'; if (s === 'wall') return sing(n) + '_wall'; if (/^s[nsew]$/.test(s)) return sing(n) + '_stairs[facing=' + { n: 'north', s: 'south', e: 'east', w: 'west' }[s[1]] + ']'; throw 'Form ' + k;
}
/* Datei: Palette, dann je Block x,y,z (int16, y um 1 tiefer: Spieler stehen auf y = 0) + Palettenindex */
function blocks(id, grids, extra = []) {
  const pal = new Map(), rec = [], put = (x, y, z, s) => { if (!s) return; let i = pal.get(s); if (i === undefined) pal.set(s, i = pal.size); rec.push([x, y - 1, z, i]); };
  for (const [v, sel, all] of grids) { const { w, h, d, a, o } = v; for (let y = 0; y < h; y++) for (let z = 0; z < d; z++) for (let x = 0; x < w; x++) { const b = a[(y * d + z) * w + x]; if (!b) continue; const X = x + o[0], Y = y + o[1], Z = z + o[2]; if (sel && !sel(X, Y, Z)) continue; if (!all) { let vis = false; for (const [n] of F) if (!v.solid(X + n[0], Y + n[1], Z + n[2])) { vis = true; break; } if (!vis) continue; } put(X, Y, Z, state(keyName(b))); } }
  for (const e of extra) put(...e); const names = [...pal.keys()], head = Buffer.from(names.join('\n'), 'utf8'), b = Buffer.alloc(8 + head.length + rec.length * 8); b.writeInt32BE(head.length, 0); head.copy(b, 4); b.writeInt32BE(rec.length, 4 + head.length); let p = 8 + head.length; for (const r of rec) for (const q of r) { b.writeInt16BE(q, p); p += 2; }
  fs.mkdirSync(ROOT + 'src/main/resources/spezial', { recursive: true }); fs.writeFileSync(ROOT + 'src/main/resources/spezial/' + id + '.bin', zlib.gzipSync(b, { level: 9 })); console.log(id, 'Blöcke', rec.length, 'Zustände', names.length);
}
function scene(id) { const s = SCENES.find(q => q.id === id), root = new THREE.Group(); s.build(root); const v = []; root.traverse(o => { if (o.geometry && o.geometry.vox && !v.some(q => q.v === o.geometry.vox)) v.push({ v: o.geometry.vox, o }); }); return { s, v: v.map(q => q.v), o: v.map(q => q.o) }; }
module.exports = { bake, blocks, scene, artLight, mcLight, write, png, X, META, ROOT, PACK, FACT };
/* Kamerafahrten, Zeiten und Schriftzüge für das Plugin */
function timings() {
  const T = {}; vm.runInThisContext(fs.readFileSync(D + 'titles.js', 'utf8') + '\nX.TITLES=TITLES;');
  // das fette „M“ der Minecraft-Schrift läuft in dieser Größe zu und liest sich wie ein H: eine Spalte breiter mit offener Mitte
  const old = ['##..##', '######', '######', '##..##', '##..##', '##..##', '##..##'], neu = ['##...##', '###.###', '#######', '##.#.##', '##...##', '##...##', '##...##'];
  for (const k in X.TITLES) { let r = X.TITLES[k]; if (k === 'label') continue; for (let x = 0; x < r[0].length; x++) if (r.length === 7 && old.every((m, y) => r[y].substr(x, 6) === m)) { r = r.map((l, y) => l.slice(0, x) + neu[y] + l.slice(x + 6)); x += 6; } X.TITLES[k] = r; }
  const o = { titel: X.TITLES, szenen: {} }; for (const s of SCENES) o.szenen[s.id] = { mode: s.mode, col: s.col, dur: s.dur, titleAt: s.titleAt, flash: s.flash.map(f => [f[0], f[1], ...f[2]]), cam: s.cam.map(k => [k[0], ...k[1], ...k[2], k[3]]) };
  fs.writeFileSync(ROOT + 'src/main/resources/spezial/szenen.json', JSON.stringify(o));
}
if (require.main === module) { timings(); require('./parts.js')(only); fs.writeFileSync(ROOT + 'src/main/resources/spezial/modelle.json', JSON.stringify(META)); console.log('Textur-Pixel gesamt', (TOTAL / 1e6).toFixed(2), 'Mio.'); }
