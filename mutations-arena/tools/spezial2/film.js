'use strict';
/* Öffnet eine Entwurfs-Szene im Browser und stellt seite.js bereit. Aufruf zum Nachsehen: node film.js <id> */
const fs = require('fs'), path = require('path'), { chromium } = require('playwright'), D = __dirname + '/';
async function open(id) {
  const b = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }), p = await b.newPage({ viewport: { width: 64, height: 64 } });
  p.on('pageerror', e => console.log('FEHLER', e.message, (e.stack || '').split('\n')[1])); p.on('console', m => m.type() === 'error' && !/404/.test(m.text()) && console.log(m.text().slice(0, 1500)));
  /* eigener Ordner <id>/ = Entwurf mit erweiterter Engine */
  const eigen = fs.existsSync(D + id + '/engine.js') ? D + id + '/' : null, js = ['three.min.js', 'tex.js', 'engine.js', 'base.js', ...(eigen ? ['schilder.js', 'stadt.js'] : []), 'arena-' + id + '.js', 'titles.js', 'seite.js', ...(eigen && fs.existsSync(eigen + 'neon.js') ? ['neon.js'] : [])];
  await p.route('**/*', r => { const u = new URL(r.request().url()).pathname.slice(1); if (!u) return r.fulfill({ contentType: 'text/html', body: '<meta charset=utf-8>' + js.map(f => `<script src="${f}"></script>`).join('') }); const f = eigen && fs.existsSync(eigen + path.basename(u)) ? eigen + path.basename(u) : D + path.basename(u); if (!fs.existsSync(f)) return r.fulfill({ status: 404 }); let B = fs.readFileSync(f); if (u === 'engine.js') { const t = B.toString(), n = t.replace('this.a = null;\n    return G;', 'G.vox = this;\n    return G;').replace('this.a = null; return G;', 'G.vox = this; return G;'); if (n === t) throw new Error('engine.js: Gitter-Haken fehlt'); B = n; } return r.fulfill({ body: B, contentType: /png$/.test(f) ? 'image/png' : 'text/javascript' }); });
  await p.goto('http://film.test/'); await p.evaluate(() => new Promise((ok, no) => { const i = new Image(); i.onload = () => { loadTex(i); ok(); }; i.onerror = no; i.src = 'tex.png'; }));
  if (eigen) await p.evaluate(() => SIGNREADY); const liste = await p.evaluate(i => film.start(i), id); return { b, p, liste, close: () => b.close() };
}
module.exports = { open, D };
if (require.main === module) (async () => { const o = await open(process.argv[2]); for (const m of o.liste) console.log([m.i, m.art, m.inst ? 'x' + m.inst : '', m.quads, 'ort', m.ort.join(','), 'box', m.box.join(','), m.sicht ? '' : 'AUS'].join(' ')); await o.close(); })().catch(e => { console.error(e); process.exit(1); });
