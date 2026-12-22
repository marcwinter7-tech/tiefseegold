// Rendert die Szenen der Sonder-Seltenheiten als Einzelbilder (PNG) in einen Ordner.
// Aufruf: node tools/pack-src/cine/render.js <zielordner>
const fs = require('fs'), path = require('path'), http = require('http');
const { chromium } = require('playwright');
const out = process.argv[2];
const T0 = 1.1;                                    // Szenenzeit beim Start (Tick 0)
// [bis Szenenzeit, Ticks je Bild]
const PACE = {
  god: [[2.95, 2], [3.75, 1], [6.0, 2], [8.9, 3]],
  glitch: [[3.15, 2], [3.95, 1], [6.9, 2], [8.9, 3]],
  evo: [[2.9, 2], [3.9, 2], [4.3, 1], [4.95, 2], [6.0, 1], [7.5, 2], [8.9, 3]],
};
(async () => {
  fs.rmSync(out, { recursive: true, force: true });
  fs.mkdirSync(out, { recursive: true });
  const srv = http.createServer((q, r) => fs.readFile(path.join(__dirname, path.basename(q.url)), (e, d) => { r.writeHead(e ? 404 : 200); r.end(d); }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1000, height: 600 } });
  p.on('pageerror', e => { console.error('FEHLER', e.message); process.exitCode = 1; });
  await p.goto(`http://127.0.0.1:${srv.address().port}/scene.html`);
  await p.evaluate(async () => { await document.fonts.load('50px "Jersey 10"'); await BG.decode(); });
  const save = (n, url) => fs.writeFileSync(path.join(out, n + '.png'), Buffer.from(url.split(',')[1], 'base64'));
  const meta = {};
  for (const [k, pace] of Object.entries(PACE)) {
    const at = [];
    let e = 0;
    for (const [end, step] of pace) while (T0 + e / 20 < end - 1e-9) { at.push(e); e += step; }
    meta[k] = { at, len: e };
    for (let i = 0; i < at.length; i++) save(`${k}_${String(i).padStart(3, '0')}`, await p.evaluate(([k, t]) => scene(k, t), [k, T0 + at[i] / 20]));
    const cards = await p.evaluate(k => cards(k), k);
    meta[k].cards = cards.map(c => c[0]);
    for (let c = 0; c < cards.length; c++) {
      for (let v = 0; v < (k === 'evo' ? 3 : k === 'glitch' ? 2 : 1); v++) save(`label_${k}_${c}_${v}`, await p.evaluate(([k, c, v]) => label(k, c, v), [k, c, v]));
      if (k !== 'evo') continue;
      for (let i = 0; i < at.length; i++) {
        const t = T0 + at[i] / 20;
        if (t > 2.4 && t < 7.1) save(`evocard_${c}_${String(i).padStart(3, '0')}`, await p.evaluate(([c, t]) => evoCard(c, t), [c, t]));
      }
      for (let v = 0; v < 3; v++) save(`evoicon_${c}_${v}`, await p.evaluate(n => icon(n), cards[c][1][v]));
    }
    for (let f = 0; f < 4; f++) save(`frame_${k}_${f}`, await p.evaluate(([k, f]) => menuFrame(k, f), [k, f]));
  }
  fs.writeFileSync(path.join(out, 'meta.json'), JSON.stringify(meta));
  console.log(Object.entries(meta).map(([k, m]) => `${k}: ${m.at.length} Bilder, ${m.len} Ticks`).join(' | '));
  await b.close();
  srv.close();
})();
