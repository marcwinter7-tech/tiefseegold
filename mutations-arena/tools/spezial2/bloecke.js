'use strict';
/* Begehbare Teile als echte Blöcke -> src/main/resources/spezial/<id>.bin. liste: [{ i, um:[x,y,z], sel:(x,y,z)=>bool }], extra: [[x,y,z,'zustand']…]
   Entwurfs-Boden y = 0 entspricht der Fußhöhe der Spieler (Blöcke liegen darunter bei y = -1). */
const fs = require('fs'), zlib = require('zlib');
const ST = {
  grass: 'grass_block', magma: 'magma_block', hay: 'hay_block', bone: 'bone_block', bone_block_side: 'bone_block', chain: 'iron_chain', verdant: 'verdant_froglight', ochre: 'ochre_froglight', froglight: 'pearlescent_froglight', snow: 'snow_block', barrel: 'barrel[facing=up]',
  copper_bulb_lit: 'waxed_copper_bulb[lit=true]', oxidized_copper_bulb_lit: 'waxed_oxidized_copper_bulb[lit=true]', redstone_lamp_on: 'redstone_lamp[lit=true]', water: 'water[level=8]', lava: 'orange_stained_glass', fire_0: null, soul_fire_0: null
};
const BASE = { slab: '_slab', top: '_slab[type=top]' }, HOLZ = /^(oak|spruce|birch|jungle|acacia|dark_oak|mangrove|cherry|pale_oak|crimson|warped|bamboo)/, sing = n => n.replace(/bricks$/, 'brick').replace(/tiles$/, 'tile').replace(/_planks$/, '').replace(/^smooth_sandstone$/, 'smooth_sandstone').replace(/^stripped_(\w+?)_log$/, '$1').replace(/^(\w+?)_log$/, '$1').replace(/^quartz_block$/, 'quartz');
const STUFEN = /brick|tile|planks|_log$|cobble|blackstone|deepslate$|andesite|granite|diorite|sandstone|prismarine|purpur|quartz|copper$|stone$|tuff/;
/* unbekannte Formen (Pfosten, dünne Säulen …) bekommen einen passenden echten Block, die Hülle zeigt das genaue Aussehen */
function zustand(k, eigen) {
  if (eigen && k in eigen) return eigen[k]; const [n, s] = k.split('|'), b = n in ST ? ST[n] : n; if (!s) return b === null ? null : /_leaves$/.test(b) ? b + '[persistent=true]' : b;
  if (s === 'cross') return null; if (n === 'lantern' && s === 'lamp') return 'lantern'; if (n === 'lantern' && s === 'hang') return 'lantern[hanging=true]'; if (/candle$/.test(n)) return n + '[candles=3,lit=true]'; if (s === 'carpet') return /_wool$/.test(n) ? n.replace('_wool', '_carpet') : n === 'snow' ? 'snow' : null;
  if (s === 'slab' || s === 'top') return STUFEN.test(n) && !/^(smooth_)?basalt$|netherite|black_concrete/.test(n) ? sing(n) + BASE[s] : s === 'slab' ? 'stone_slab' : 'stone_slab[type=top]';
  if (/^[su][nsew]$/.test(s)) return (STUFEN.test(n) ? sing(n) : 'stone') + '_stairs[facing=' + { n: 'north', s: 'south', e: 'east', w: 'west' }[s[1]] + (s[0] === 'u' ? ',half=top' : '') + ']';
  if (s === 'wall' || s === 'post' || s === 'thin') { if (HOLZ.test(n.replace('stripped_', ''))) return sing(n) + '_fence'; if (/brick|cobble|blackstone$|andesite|granite|diorite|sandstone$|tuff$/.test(n) && !/smooth|cut|chiseled|quartz|red_sand/.test(n)) return sing(n) + '_wall'; return /ochre|verdant|shroom|sea_lantern|glow|froglight/.test(n) ? b : 'iron_bars'; }
  return null; // Balken, Schienen, Scheiben, Lampen: nur Hülle
}
module.exports = async (o, id, B, RES) => {
  const pal = new Map(), rec = new Map(), put = (x, y, z, s) => { if (!s) return; let i = pal.get(s); if (i === undefined) pal.set(s, i = pal.size); rec.set(x + ',' + y + ',' + z, [x, y, z, i]); };
  for (const g of B.liste || []) for (const [x, y, z, n] of await o.p.evaluate(i => film.gitter(i), g.i)) { if (g.sel && !g.sel(x, y, z, n)) continue; const u = g.um || [0, 0, 0]; const f = B.form && B.form(...n.split('|')), s = f !== undefined ? f : zustand(n, B.eigen); put(x + u[0], y + u[1], z + u[2], typeof s === 'function' ? s(x + u[0], y + u[1], z + u[2]) : s); }
  if (B.szene) for (const e of await o.p.evaluate(() => film.s.echt || [])) if (!rec.has(e[0] + ',' + e[1] + ',' + e[2])) put(...e); // zusätzliche echte Blöcke, die die Szene selbst nennt
  for (const e of B.extra || []) put(...e); const names = [...pal.keys()], head = Buffer.from(names.join('\n')), b = Buffer.alloc(8 + head.length + rec.size * 8); b.writeInt32BE(head.length, 0); head.copy(b, 4); b.writeInt32BE(rec.size, 4 + head.length); let p = 8 + head.length; for (const r of rec.values()) for (const q of r) { b.writeInt16BE(q, p); p += 2; }
  fs.writeFileSync(RES + id + '.bin', zlib.gzipSync(b, { level: 9 })); console.log('  Blöcke', rec.size, 'Zustände', names.length); fs.writeFileSync(RES + id + '.zustaende', names.join('\n'));
};
