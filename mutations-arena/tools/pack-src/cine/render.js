// Rendert die Szenen der Sonder-Seltenheiten als Einzelbilder (PNG) in einen Ordner.
// Aufruf: node tools/pack-src/cine/render.js <zielordner>
const fs = require('fs'), path = require('path'), http = require('http');
const { chromium } = require('playwright');
const out = process.argv[2];
const T0 = 1.1;                                    // Szenenzeit beim Start (Tick 0)
// [bis Szenenzeit, Ticks je Bild, Texturpixel je GUI-Pixel in der Mitte]: schnelle Stellen jedes Tick, stehende Karte doppelt scharf
const PACE = {
  myth: [[2.6, 2, 1.5], [3.7, 2, 1.5], [5.7, 1, 1.5], [6.4, 2, 1.5], [8.0, 2, 2]],
  curse: [[2.1, 2, 1.5], [3.4, 2, 1.5], [4.3, 1, 1.5], [4.72, 2, 1.5], [6.1, 1, 1.5], [7.9, 2, 2]],
  secret: [[1.6, 2, 1.5], [3.7, 1, 1.5], [4.1, 2, 1.5], [7.0, 1, 1.5], [7.4, 2, 1.5], [9.1, 2, 2]],
  god: [[2.2, 2, 1.5], [4.4, 1, 1.5], [5.2, 2, 1.5], [7.9, 2, 2]],
  glitch: [[3.15, 2, 1.5], [3.95, 1, 1.5], [5.7, 2, 1.5], [6.8, 1, 1.5], [8.2, 2, 2]],
  evo: [[2.2, 2, 1.5], [4.5, 1, 1.5], [4.95, 2, 1.5], [6.1, 1, 1.5], [6.7, 2, 1.5], [7.5, 1, 1.5], [8.6, 2, 2]],
};
const cardsFile = JSON.parse(fs.readFileSync(path.join(__dirname, 'cards.json'), 'utf8'));
(async () => {
  fs.rmSync(out, { recursive: true, force: true });
  fs.mkdirSync(out, { recursive: true });
  const srv = http.createServer((q, r) => fs.readFile(path.join(__dirname, path.basename(q.url)), (e, d) => { r.writeHead(e ? 404 : 200); r.end(d); }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const b = await chromium.launch();
  const save = (n, url) => fs.writeFileSync(path.join(out, n + '.png'), Buffer.from(url.split(',')[1], 'base64'));
  const meta = {};
  async function render(k) {
    const p = await (await b.newContext({ viewport: { width: 1100, height: 600 } })).newPage();
    p.on('pageerror', e => { console.error('FEHLER', e.message); process.exitCode = 1; });
    await p.goto(`http://127.0.0.1:${srv.address().port}/scene.html`);
    await p.evaluate(async o => {
      await document.fonts.load('50px "Jersey 10"');
      await BG.decode();
      await Promise.all(Object.values(FR).flat().map(i => i.decode()));
      setCards(o);
    }, cardsFile);
    const at = [], z = [];
    let e = 0;
    for (const [end, step, q] of PACE[k]) while (T0 + e / 20 < end - 1e-9) { at.push(e); z.push(q); e += step; }
    meta[k] = { at, z, len: e };
    for (let i = 0; i < at.length; i++) save(`${k}_${String(i).padStart(3, '0')}`, await p.evaluate(([k, t, z]) => scene(k, t, z), [k, T0 + at[i] / 20, z[i]]));
    const cards = await p.evaluate(k => cards(k), k);
    if (cardsFile[k]) meta[k].ids = cardsFile[k].map(c => c[1]);
    for (let c = 0; c < cards.length; c++) {
      for (let v = 0; v < (k === 'evo' ? 3 : k === 'glitch' ? 2 : 1); v++) save(`label_${k}_${c}_${v}`, await p.evaluate(([k, c, v]) => label(k, c, v), [k, c, v]));
      if (k !== 'evo') continue;
      for (let i = 0; i < at.length; i++) {
        const t = T0 + at[i] / 20;
        if (t > 2.4 && t < 7.1) save(`evocard_${c}_${String(i).padStart(3, '0')}`, await p.evaluate(([c, t, z]) => evoCard(c, t, z), [c, t, z[i]]));
      }
      for (let v = 0; v < 3; v++) save(`evoicon_${c}_${v}`, await p.evaluate(n => icon(n), cards[c][1][v]));
    }
    if (!cardsFile[k]) for (let f = 0; f < 4; f++) save(`frame_${k}_${f}`, await p.evaluate(([k, f]) => menuFrame(k, f), [k, f]));
    await p.close();
  }
  await Promise.all(Object.keys(PACE).map(render));
  fs.writeFileSync(path.join(out, 'meta.json'), JSON.stringify(meta));
  console.log(Object.entries(meta).map(([k, m]) => `${k}: ${m.at.length} Bilder, ${m.len} Ticks`).join(' | '));
  await b.close();
  srv.close();
})();
