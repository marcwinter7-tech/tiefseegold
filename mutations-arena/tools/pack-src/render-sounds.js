// Rendert die Sounds exakt aus den Sfx-Klassen der abgenommenen Prototypen (docs/design/*.dc.html)
// per OfflineAudioContext in Chromium und schreibt WAV-Dateien (mono, 48 kHz, float -> 16 bit).
// Aufruf: node tools/pack-src/render-sounds.js <wav-ausgabeordner>
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const ROOT = path.resolve(__dirname, '..', '..');
const OUT = path.resolve(process.argv[2] || path.join(ROOT, 'build', 'pack-wav'));

function sfxClass(file) {
  const src = fs.readFileSync(path.join(ROOT, 'docs', 'design', file), 'utf8');
  const start = src.indexOf('class Sfx {');
  const end = src.indexOf('const SFX = new Sfx();', start);
  if (start < 0 || end < 0) throw new Error('Sfx-Klasse nicht gefunden in ' + file);
  return src.slice(start, end);
}

// name -> [prototyp, methode, argument, dauer in s]
const JOBS = [
  ['draft.flip', 'draft', 'flip', null, 1.0],
  ...[0, 1, 2, 3, 4, 5].map((t) => ['draft.reveal.' + t, 'draft', 'reveal', t, [2.6, 2.8, 3.2, 4.2, 5.4, 7.6][t]]),
  ['draft.charge.3', 'draft', 'charge', { tier: 3, dur: 0.7 }, 3.0],
  ['draft.charge.4', 'draft', 'charge', { tier: 4, dur: 1.1 }, 3.4],
  ['draft.charge.5', 'draft', 'charge', { tier: 5, dur: 2.1 }, 4.4],
  ['draft.thunder', 'draft', 'thunder', null, 4.6],
  ['draft.pick', 'draft', 'pick', 0, 2.2],
  ['draft.pick.4', 'draft', 'pick', 4, 6.0],
  ['draft.pick.5', 'draft', 'pick', 5, 8.2],
  ['draft.tick', 'draft', 'tick', null, 0.3],
  ['shop.coin', 'shop', 'coin', null, 2.4],
  ['shop.upgrade', 'shop', 'upgrade', null, 2.6],
  ['shop.max', 'shop', 'max', null, 3.2],
  ['shop.error', 'shop', 'error', null, 0.6],
  ['shop.sell', 'shop', 'sell', null, 0.8],
  ['shop.talisman', 'shop', 'talisman', null, 3.4],
  ['shop.tab', 'shop', 'tab', null, 0.25],
  ['shop.select', 'shop', 'select', null, 0.2],
  ['hud.gold', 'hud', 'gold', null, 3.0],
  ['hud.ring_alarm', 'hud', 'alarm', null, 1.0],
  // Runden-Start
  ['start.whoosh', 'start', 'whoosh', null, 1.6],
  ...[['saeulenhalle', 110], ['schwebende_inseln', 131], ['lavagrube', 98], ['labyrinth', 117], ['eisfeld', 147],
    ['unterwasser_dom', 123], ['pilzwald', 104], ['amethyst_hoehle', 139], ['netherfestung', 92], ['kirschgarten', 147], ['tiefe_stadt', 82], ['endinsel', 98], ['friedhof', 78], ['elderwald', 156], ['pharaonengrab', 110], ['piratenbucht', 131], ['zwergenmine', 87], ['riesengarten', 175], ['uhrwerk', 117], ['einhornwiese', 196], ['fallenkeller', 70]].map(([a, r]) => ['start.title.' + a, 'start', 'title', r, 3.2]),
  ['start.vs', 'start', 'vs', null, 2.2],
  ...[3, 2, 1].map((n) => ['start.count.' + n, 'start', 'count', n, 1.4]),
  ['start.fight', 'start', 'fight', null, 3.4],
  // Rundenende
  ['end.freeze', 'ende', 'freeze', null, 1.6],
  ['end.win', 'ende', 'win', null, 3.6],
  ['end.lose', 'ende', 'lose', null, 3.6],
  ['end.crack', 'ende', 'crack', null, 0.6],
  ['end.coin', 'ende', 'coin', null, 0.8],
  ['end.matchball', 'ende', 'matchball', null, 2.4],
  ['end.eliminated', 'ende', 'eliminated', null, 3.8],
  ['end.whoosh', 'ende', 'whoosh', null, 1.2],
  // Matchende
  ['match.boom', 'match', 'boom', null, 3.0],
  ['match.rise', 'match', 'rise', null, 1.6],
  ['match.anthem', 'match', 'anthem', null, 5.6],
  ...[1, 2, 3].map((n) => ['match.place.' + n, 'match', 'place', n, 1.6]),
  ['match.award', 'match', 'award', null, 1.2],
  ['match.row', 'match', 'row', null, 0.3],
  ['match.tick', 'match', 'tick', null, 0.25],
  // Goldhaufen
  ['gold.announce', 'gold', 'announce', null, 1.8],
  ['gold.count', 'gold', 'count', 2, 0.6],
  ['gold.count1', 'gold', 'count', 1, 0.6],
  ['gold.beam', 'gold', 'beam', null, 0.8],
  ['gold.impact', 'gold', 'impact', null, 2.2],
  ['gold.shimmer', 'gold', 'shimmer', null, 1.0],
  ...[0, 1, 2, 3, 4].map((k) => ['gold.tick.' + k, 'gold', 'tick', k / 4, 0.3]),
  ['gold.contested', 'gold', 'contested', null, 0.6],
  ['gold.steal', 'gold', 'steal', null, 1.6],
  // Arena-Events
  ['event.alarm', 'events', 'alarm', null, 1.4],
  ['event.laune', 'events', 'laune', null, 2.6],
  ['event.tick', 'events', 'warnTick', null, 0.2],
  ['event.end', 'events', 'end', null, 0.7],
  ['event.float', 'events', 'float', null, 3.2],
  ['event.drone', 'events', 'drone', null, 4.6],
];

const FILES = { draft: 'draft-variante-a.dc.html', shop: 'shop.dc.html', hud: 'hud.dc.html', start: 'start.dc.html', ende: 'ende.dc.html', match: 'matchende.dc.html', gold: 'goldhaufen.dc.html', events: 'events.dc.html' };

(async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const classes = Object.fromEntries(Object.entries(FILES).map(([k, f]) => [k, sfxClass(f)]));
  const browser = await chromium.launch();
  const page = await browser.newPage();
  await page.setContent('<html><body></body></html>');
  const RATE = 48000;
  for (const [name, proto, method, arg, dur] of JOBS) {
    const data = await page.evaluate(async ({ cls, method, arg, dur, RATE }) => {
      // fester Zufall (Hall + Rauschen) -> reproduzierbare Dateien
      let seed = 0x9E3779B9;
      Math.random = () => { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296; };
      const ctx = new OfflineAudioContext(2, Math.ceil(RATE * dur), RATE);
      window.AudioContext = function () { return ctx; };
      const Sfx = new Function(cls + '; return Sfx;')();
      const sfx = new Sfx();
      try { sfx.unlock(); } catch (e) { }
      sfx.on = true;
      // Prototyp: this[name](this.t, arg) mit t = currentTime + 0.02
      sfx[method](0.02, arg);
      const buf = await ctx.startRendering();
      const a = buf.getChannelData(0), b = buf.getChannelData(1);
      const out = new Array(a.length);
      for (let i = 0; i < a.length; i++) out[i] = (a[i] + b[i]) / 2;
      return out;
    }, { cls: classes[proto], method, arg, dur, RATE });
    // WAV (float32) schreiben – Normalisierung macht build-sounds.py
    const n = data.length; const buf = Buffer.alloc(44 + n * 4);
    buf.write('RIFF', 0); buf.writeUInt32LE(36 + n * 4, 4); buf.write('WAVE', 8); buf.write('fmt ', 12);
    buf.writeUInt32LE(16, 16); buf.writeUInt16LE(3, 20); buf.writeUInt16LE(1, 22); buf.writeUInt32LE(RATE, 24);
    buf.writeUInt32LE(RATE * 4, 28); buf.writeUInt16LE(4, 32); buf.writeUInt16LE(32, 34); buf.write('data', 36); buf.writeUInt32LE(n * 4, 40);
    for (let i = 0; i < n; i++) buf.writeFloatLE(data[i], 44 + i * 4);
    fs.writeFileSync(path.join(OUT, name + '.wav'), buf);
    let peak = 0; for (const v of data) peak = Math.max(peak, Math.abs(v));
    console.log(name.padEnd(18), (n / RATE).toFixed(2) + ' s', 'peak', peak.toFixed(3));
  }
  await browser.close();
})().catch((e) => { console.error(e); process.exit(1); });
