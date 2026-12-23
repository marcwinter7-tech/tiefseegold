'use strict';
/* Gemeinsame Helfer. Jede Arena (arena-*.js) liefert Aufbau, Kamerafahrt des Intros, Himmel und Bewegung. 1 Einheit = 1 Block, Arenaboden bei y = 0. */
const PI = Math.PI, TAU = PI * 2;
const tree = (v, x, y, z, h, log, leaf, r, rnd) => { for (let i = 0; i < h; i++) v.set(x, y + i, z, log); v.ell(x, y + h, z, r, r * .7, r, leaf, 0, (a, b, c, d) => d < .6 || rnd() < .75); };
const spruce = (v, x, y, z, h, snow) => { for (let i = 0; i < h; i++) { v.set(x, y + i, z, 'spruce_log'); if (i > 1) { const r = Math.max(1, (h - i) * .34 + (i % 2 ? .9 : -.1)); for (let a = -4; a <= 4; a++) for (let b = -4; b <= 4; b++) if ((a || b) && a * a + b * b <= r * r) { v.set(x + a, y + i, z + b, 'spruce_leaves'); if (snow && !(i % 2 === 0) && hash(x + a, i, z + b) < .75) v.set(x + a, y + i + 1, z + b, 'snow|carpet'); } } } v.set(x, y + h, z, 'spruce_leaves'); if (snow) v.set(x, y + h + 1, z, 'snow|carpet'); };
/* Wolkenmeer als endlos kachelbare Blockfläche */
function clouds(P, H, seed, th) { const v = new Vox(0, -1, 0, P - 1, H + 1, P - 1); for (let z = 0; z < P; z++) for (let x = 0; x < P; x++) { const n = noise(x / 8, seed, z / 8, P / 8) * .62 + noise(x / 4, seed + 5, z / 4, P / 4) * .28 + noise(x / 2, seed + 9, z / 2, P / 2) * .1, h = Math.round((n - th) * H * 1.9); for (let y = 0; y <= Math.min(H, h); y++) v.set(x, y, z, 'white_concrete'); } return v; }

const SCENES = [];

