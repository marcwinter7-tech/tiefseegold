'use strict';
/* Phönixhorst: Teile, Auflösung und Bewegung fürs Spiel */
module.exports = () => {
  const FERTIG = [20, 99, null], KALT = [1.2, 1.2, null], GLUT = [5.23, 5.23, null], M = [], T = [], add = (name, o, teile) => { M.push({ name, ...o }); for (const t of teile || [{}]) T.push({ modell: name, i: o.i, ...t }); };
  const L = 44.4; // Dauerschleife = 12 Flügelschläge
  let z = 9; const rnd = () => (z = (z * 16807) % 2147483647) / 2147483647, F = (v, n = 3) => v.toFixed(n);

  /* ---------- Nest und Krater: im Kampf stehen bis Radius 62 echte Blöcke, die Modelle davon gibt es nur im Intro ---------- */
  const INSEL = [[.08, 66], [Math.PI - .1, 64], [2.05, 58]].map(([a, r]) => [Math.cos(a) * r, Math.sin(a) * r]), nah = (x, z) => Math.hypot(x, z) < 62 || INSEL.some(([a, b]) => Math.hypot(x - a, z - b) < 6.6), NAH = `(${INSEL.map(([a, b]) => `Math.hypot(x-(${F(a)}),z-(${F(b)}))<6.6`).join('||')}||Math.hypot(x,z)<62)`;
  const VOR = [[6, 4.2, 18], [5.5, 3.6, 14], [5.2, 3.4, 12], [7, 4.4, 12.6], [9.5, 6, 13.5], [12, 9.5, 17.5], [15.5, 14, 22.5], [17, 9.5, 21.5]], NACH = [[17, 9.5, 21.5], [17.6, 8, 20], [17.8, 8.2, 19.8], [18, 9, 20], [18.6, 10, 23], [22, 14, 38], [25, 19, 47], [28, 25, 56]], KAMPF = [[0, 3, 0], [18, 3, 14], [-18, 3, 14], [18, 3, -14], [-18, 3, -14], [0, 3, 22], [0, 3, -22], [31, 2, 3], [-31, 2, -3], [-15, 2, 28], [0, 12, 0], [40, 3, 4], [-40, 3, -4]];
  const vorher = '(t,it)=>it<6', nachher = '(t,it)=>it>=6';
  add('wand', { i: 2, zelle: `(x,y,z,f)=>y>-9.5&&!${NAH}`, sicht: [...KAMPF, ...NACH], weite: 220, den: 4, quad: 40, palette: 1, pose: FERTIG }, [{ licht: false, wann: nachher }]);
  add('wandkalt', { i: 2, zelle: `(x,y,z,f)=>y>-9.5&&!${NAH}`, sicht: VOR, weite: 220, den: 2, quad: 40, palette: 1, pose: KALT }, [{ licht: false, nur: ['intro'], wann: vorher }]);
  const nest = { i: 2, licht: 'kachel', sicht: NACH, weite: 220, pose: FERTIG, anteil: .55, stufe: 2.5 }, zu = (n, w) => [{ licht: false, nur: ['intro'], wann: w }];
  add('nest', { ...nest, zelle: `(x,y,z,f)=>y>-8.5&&${NAH}` }, zu('nest', nachher));
  add('nestkalt', { ...nest, zelle: `(x,y,z,f)=>y>-8.5&&${NAH}`, sicht: VOR, anteil: 1, grau: .85, palette: 1, pose: KALT }, zu('nest', vorher));
  /* Glut läuft ringförmig durch die Risse */
  [[0, 7], [7, 12.5], [12.5, 18.5], [18.5, 27]].forEach(([a, b], n) => add('glut' + n, { ...nest, zelle: `(x,y,z,f)=>{const r=Math.hypot(x,z);return y>-.5&&y<3.6&&r>=${a}&&r<${b}}`, sicht: VOR, anteil: 1, grau: .15, warm: 1, farbe: [1, .84, .75], pose: [5.05, 5.05, null], huelle: .014 }, zu('', `(t,it)=>it>${F(2.75 + (a + b) / 24, 2)}&&it<6`)));
  /* Herzschlag: der Boden um den Haufen und der Haufen selbst leuchten auf und verglimmen */
  const SCHLAG = `(t,it)=>[2.5,3.35,4.1,4.7,5.15].some(b=>it>=b+.02&&it<b+.42)||it>5.5&&it<6`;
  add('puls', { ...nest, zelle: `(x,y,z,f)=>y>-.5&&y<5&&Math.hypot(x,z)<15`, sicht: VOR, anteil: 1, farbe: [1, .84, .75], pose: GLUT, huelle: .024 }, [{ nur: ['intro'], wann: SCHLAG }]);
  add('asche', { i: 5, licht: 'kachel', grau: .5, warm: 1, stufe: 3, pose: [2.45, 2.45, null] }, [{ licht: false, nur: ['intro'], tol: .02 }]);
  add('aschekalt', { i: 5, licht: 'kachel', grau: .85, stufe: 3, pose: KALT, huelle: .02 }, [{ licht: false, nur: ['intro'], tol: .02, wann: '(t,it)=>it<2.1' }]);
  add('ascheglut', { i: 5, licht: 'kachel', stufe: 3, pose: GLUT, huelle: .03 }, [{ nur: ['intro'], tol: .02, wann: SCHLAG }]);
  const alle = (i, n) => Array.from({ length: n }, (_, k) => [i, k]), holz = { gleich: 1, ausgleich: false, den: 16, quad: 20, stuecke: [...alle(0, 317), ...alle(1, 64)] };
  add('staemme', { ...holz, palette: 1, pose: FERTIG }, [{ i: 5, licht: false, nur: ['intro'], spur: '()=>({})', wann: nachher }]);
  add('staemmekalt', { ...holz, palette: 1, pose: KALT }, [{ i: 5, licht: false, nur: ['intro'], spur: '()=>({})', wann: vorher }]);
  /* grauer Dunst statt Himmel, solange der Krater schläft */
  const D = 112, g = (k, r = .335, h = .35, b = .39) => '#' + [r, h, b].map(v => Math.min(255, Math.round(v / k * 255)).toString(16).padStart(2, '0')).join('');
  add('dunst', { quader: [[-D, -40, -D, D, 110, -D, g(.74), 's'], [-D, -40, D, D, 110, D, g(.74), 'n'], [-D, -40, -D, -D, 110, D, g(.5), 'e'], [D, -40, -D, D, 110, D, g(.5), 'w'], [-D, 110, -D, D, 110, D, g(.4), 'u']] }, [{ i: 5, licht: false, nur: ['intro'], spur: '()=>({})', wann: vorher }]);

  /* ---------- Lavasee: bewegte Lava, darauf dunkle Kruste mit Löchern, die langsam treibt; hebt und senkt sich (siehe PhoenixRule) ---------- */
  const STAND = `const L=it<14?-12.4+4.4*(u=>u*u*(3-2*u))(Math.min(1,Math.max(0,(it-4)/2.2))):-8+8.55*Math.pow((1-Math.cos(t*${F(2 * Math.PI / L, 6)}))/2,1.3);`, SEE = { nur: ['intro', 'ruhe'], i: 5, licht: false, tol: .04 };
  const felder = []; for (let x = -84; x < 84; x += 3) for (let zz = -84; zz < 84; zz += 3) { const r = Math.hypot(x + 1.5, zz + 1.5); if (r > 11 && r < 84) felder.push([x, zz, x + 3, zz + 3]); }
  add('lava', { tex: 'minecraft:block/lava_still', felder }, [{ ...SEE, spur: `(t,it)=>{${STAND}return{p:[0,L,0],an:it>3.95?1:0}}` }]);
  const LOCH = [['e=mix(vec3(.75,.05,.002)', 'if(g1>.4&&heat>.5)discard;e=mix(vec3(.75,.05,.002)']];
  [[11, 30], [30, 45], [45, 62], [62, 86]].forEach(([a, b], n) => add('kruste' + n, { wasser: 1, i: 4, tausch: LOCH, den: n < 2 ? 3 : 2, quad: 60, flach: 0, palette: 1, box: [-90, -90, 90, 90], nur: `(x,z)=>{const r=Math.hypot(x,z);return r>=${a - 1}&&r<${b + 1.5}}`, pose: FERTIG }, [{ ...SEE, spur: `(t,it)=>{${STAND}const w=${F(2 * Math.PI / L, 6)};return{p:[Math.sin(t*w*2+${n})*.9,L+.1+${n % 2 ? .05 : 0}+.09*Math.sin(t*w*${7 + n * 2}+${n * 2}),Math.cos(t*w*2+${n * 2})*.9],r:[0,${n % 2 ? -1 : 1}*${F(2.2 / b, 3)}*Math.sin(t*w+${n * 1.7})*2,0],an:it>3.95?1:0}}` }]));
  add('seekalt', { wasser: 1, i: 4, den: 1, quad: 60, flach: 0, palette: 1, box: [-90, -90, 90, 90], nur: '(x,z)=>Math.hypot(x,z)<86', pose: KALT }, [{ ...SEE, nur: ['intro'], spur: '(t,it)=>({p:[0,-12.35,0],an:it<4.9?1:0})' }]);
  /* Lavafälle: fließende Vanilla-Lava, läuft im Intro von oben herunter */
  for (let n = 0; n < 6; n++) { const o = 42 - n * 9; add('fall' + n, { i: 3, tex: 'minecraft:block/lava_flow', einzeln: 1, seiten: true, zelle: `(x,y,z,f)=>y>-9&&y<=${n ? o : 99}&&y>${n === 5 ? -99 : o - 9}`, sicht: [...KAMPF, ...VOR, ...NACH], weite: 220 }, [{ licht: false, wann: `(t,it)=>it>${F(4.45 + n * .3, 2)}` }]); }

  /* ---------- Der Phönix: Federn in starren Gruppen ---------- */
  const feder = { farbe: [1.1, .8, .7], pose: FERTIG, dreh: 'auto', den: 3, mittel: 4, quad: 400, nurFlaechen: [0, 1] }, koerper = { farbe: [1.05, .9, .8], pose: FERTIG, dreh: 'auto', den: 5, mittel: 3, quad: 30 }, VOGEL = { tol: .11, licht: false }, grp = (name, o, stuecke, anker, t) => add(name, { ...o, stuecke, anker, i: anker[0] }, [{ k: anker[1], ...VOGEL, ...t }]);
  for (const s of [0, 1]) {
    for (let k = 0; k < 11; k++) grp(`hand${s}_${k}`, feder, [[21, s * 11 + k]], [21, s * 11 + k]);
    [[0, 1, 2], [3, 4, 5], [6, 7, 8], [9, 10, 11], [12, 13, 14, 15], [16, 17, 18]].forEach((q, n) => grp(`arm${s}_${n}`, feder, q.map(k => [22, s * 19 + k]), [22, s * 19 + q[1]]));
    /* kleine Deckfedern nach Lage am Flügel */
    const g = (n, i) => .06 + i / (n - 1) * 2.86, deck = []; for (let i = 0; i < 24; i++) deck.push([23, s * 46 + i, g(24, i)]); for (let i = 0; i < 22; i++) deck.push([23, s * 46 + 24 + i, g(22, i)], [24, s * 42 + i, g(22, i)]); for (let i = 0; i < 20; i++) deck.push([24, s * 42 + 22 + i, g(20, i)]);
    for (let b = 0; b < 6; b++) { const q = deck.filter(d => Math.min(5, Math.floor(d[2] * 2)) === b), a = q.filter(d => d[0] === 23 && d[1] < s * 46 + 24); grp(`deck${s}_${b}`, feder, q.map(d => d.slice(0, 2)), a[a.length >> 1].slice(0, 2)); }
    for (let b = 0; b < 3; b++) grp(`knochen${s}_${b}`, koerper, [[25 + b, s]], [25 + b, s]);
  }
  for (let n = 0; n < 3; n++) grp('faecher' + n, feder, [0, 1, 2].map(k => [22, 38 + n * 3 + k]), [22, 39 + n * 3]);
  grp('rumpf', { ...koerper, quad: 40 }, [[28, 0]], [28, 0]); grp('kopf', { ...koerper, den: 7, quad: 40 }, [[30, 0]], [30, 0]);
  for (let n = 0; n < 5; n++) grp('hals' + n, koerper, [0, 1, 2].map(k => [29, n * 3 + k]), [29, n * 3 + 1]);
  for (let n = 0; n < 3; n++) grp('schopf' + n, feder, [0, 1, 2].map(k => [31, n * 3 + k]), [31, n * 3 + 1]);
  grp('faenge', koerper, [[34, 0], [34, 1]], [34, 0]);
  for (let j = 0; j < 9; j++) { for (let n = 0; n < 6; n++) grp(`schweif${j}_${n}`, feder, [[32, j * 13 + n * 2], [32, j * 13 + n * 2 + 1]], [32, j * 13 + n * 2], { tol: .17 }); grp(`auge${j}`, feder, [[32, j * 13 + 12], [33, j]], [33, j], { tol: .17 }); }

  /* ---------- Teilchen: wenige, etwas größere Würfel; Bahnen passen in die Schleife ---------- */
  const wuerfel = { farbe: [1, .8, .5], seiten: false, den: 8 }, teil = (n, f) => Array.from({ length: n }, (_, i) => f(i));
  [0, 1, 2].forEach(n => add('glimm' + n, { i: 20, inst: [0, 3, 5][n], ...wuerfel, pose: FERTIG }, teil(22, i => ({ k: (i * 3 + n) * 3 + i % 3, licht: false, tol: .3, gross: 1.6 }))));
  [0, 1].forEach(n => add('funke' + n, { i: 17, inst: [0, 2][n], ...wuerfel, pose: FERTIG }, teil(22, i => { const a = rnd() * 6.283, r = 27 + Math.sqrt(rnd()) * 40, c = 2 + Math.floor(rnd() * 3), p = rnd(), h = 24 + rnd() * 30, s = .22 + rnd() * .34, w = F(2 * Math.PI / L, 6); return { licht: false, tol: .5, spur: `(t,it)=>{const k=(${F(p)}+t*${F(c / L, 6)})%1;return{p:[${F(Math.cos(a) * r, 1)}+Math.sin(t*${w}*5+${i})*3-k*5,-8+k*${F(h, 1)},${F(Math.sin(a) * r, 1)}+Math.cos(t*${w}*4+${i * 2})*3-k*6],r:[t*${w}*7+${i},t*${w}*9,${i}],s:Array(3).fill(${F(s)}*Math.min(1,k*10)*(1-k)+.001),an:it>4.6?1:0}}` }; })));
  add('flocke', { i: 16, inst: 0, ...wuerfel, farbe: [.72, .72, .72], den: 16, pose: FERTIG }, teil(34, i => { const x = (rnd() - .5) * 84, y = (rnd() - .5) * 84, c = 2 + Math.floor(rnd() * 2), p = rnd(), s = .22 + rnd() * .2, w = F(2 * Math.PI / L, 6); return { licht: false, tol: .5, spur: `(t,it)=>{const k=(${F(p)}+t*${F(c / L, 6)})%1,s=${F(s)}*Math.min(1,k*8,(1-k)*8)+.001;return{p:[${F(x, 1)}+Math.sin(t*${w}*5+${i})*2.4,44-k*52,${F(y, 1)}+Math.cos(t*${w}*4+${i * 2})*2.4],r:[t*${w}*8+${i},t*${w}*5,0],s:[s,s*.3,s]}}` }; }));
  add('flocken', { i: 16, inst: 0, ...wuerfel, farbe: [.7, .7, .7], den: 16, pose: KALT }, teil(60, i => ({ k: i * 5, licht: false, nur: ['intro'], tol: .2, gross: 1.2, wann: vorher })));
  const SCHALE = [[-6.5, -20], [6.5, -20], [-22, -1], [21, 9], [-6.5, 21], [-15, -19, 2], [15, -19, 2]].map(([x, zz, y = 0]) => [Math.round(x) + .5, y + 4, zz + .5]);
  [0, 1].forEach(n => add('flamme' + n, { i: 18, inst: [0, 1][n], ...wuerfel, pose: FERTIG }, teil(18, i => { const b = SCHALE[(i * 2 + n) % 7], c = 30 + Math.floor(rnd() * 16), p = rnd(), x = (rnd() - .5) * 1.3, y = (rnd() - .5) * 1.3, h = 2.2 + rnd(); return { licht: false, tol: .18, spur: `(t,it)=>{const k=(${F(p)}+t*${F(c / L, 6)})%1;return{p:[${b[0]}+${F(x)}*(1-k*.7),${b[1] - .2}+k*${F(h)},${b[2]}+${F(y)}*(1-k*.7)],r:[0,k*2+${i},0],s:Array(3).fill(.72*Math.pow(1-k,.8)*Math.min(1,k*8)+.001),an:it>5.2?1:0}}` }; })));
  [0, 1, 2].forEach(n => add('brocken' + n, { i: 19, inst: [0, 3, 6][n], ...wuerfel, den: 16, ...(n === 2 && { farbe: [.24, .2, .2] }), pose: [6.9, 6.9, null] }, teil(30, i => ({ k: i * 8 + n * 2, licht: false, nur: ['intro'], tol: .25, gross: 1.35 }))));
  /* verlorene Federn */
  add('feder', { ...feder, stuecke: [[35, 0]], anker: [35, 0] }, teil(12, i => { const c = 4 + i % 2, p = rnd(), x = -5 + (rnd() - .5) * 60, y = -19 + (rnd() - .3) * 26, w = 2 * Math.PI / L; return { i: 5, licht: false, tol: .16, spur: `(t,it)=>{const k=(${F(p)}+t*${F(c / L, 6)})%1,a=t*${F(w * 11, 6)}+${i * 2},s=.55*Math.min(1,k*8,(1-k)*6)*Math.min(1,Math.max(0,(it-6)*2))+.001;return{p:[${F(x, 1)}+Math.sin(a)*2.4,34-k*40,${F(y, 1)}+Math.cos(t*${F(w * 8, 6)}+${i})*1.5],r:[.4*Math.cos(t*${F(w * 11, 6)}+${i}),${i}+t*${F(w * 3, 6)},Math.sin(a)*.7+.2],o:'YXZ',s:[s,s,s],an:it>6?1:0}}` }; }));

  /* ---------- Feuersturz: Feuerspur (den Streifen am Boden setzt PhoenixEvent aus echten Blöcken) ---------- */
  const ST = [20, 99, { id: 'sturzflug', k: 6, dur: 11.6 }], WG = k => [20, 99, { id: 'wiedergeburt', k, dur: 11.8 }];
  [0, 1, 2].forEach(n => add('spur' + n, { i: 37, inst: [0, 1, 4][n], ...wuerfel, pose: ST }, teil(34, i => ({ k: i * 8 + n * 3, licht: false, nur: ['sturzflug'], tol: .2, gross: 1.45 }))));

  /* ---------- Wiedergeburt: Aschefigur, goldene Feder, Herzen, Flammenschild ---------- */
  const NW = ['wiedergeburt'], fig = [[], [], []]; for (let k = 0; k < 160; k += 2) fig[k % 5 === 0 ? 0 : k % 3 ? 1 : 2].push(k); fig.forEach((q, n) => add('figur' + n, { i: 38, inst: [0, 1, 3][n], ...wuerfel, farbe: [1, .95, .9], den: 16, pose: WG(1.9) }, q.map(k => ({ k, licht: false, nur: NW, tol: .06, gross: 1.25 }))));
  add('gabe', { ...feder, stuecke: [[36, 0]], anker: [36, 0], pose: WG(3.4), i: 36 }, [{ k: 0, licht: false, nur: NW, tol: .05 }]);
  const H = ['.........', '..##.##..', '.#######.', '.#######.', '..#####..', '...###...', '....#....', '.........'], hz = []; H.forEach((r, y) => [...r].forEach((c, x) => { const q = [(x - 4.5) * .13, (3.5 - y) * .13]; if (c === '#') hz.push([q[0], q[1], -.065, q[0] + .13, q[1] + .13, .065, y === 2 && x === 2 ? '#ffffff' : y < 3 ? '#ff2a2a' : '#c81414']); else if ([[1, 0], [-1, 0], [0, 1], [0, -1]].some(([i, j]) => (H[y + j] || '')[x + i] === '#')) hz.push([q[0], q[1], -.06, q[0] + .13, q[1] + .13, .06, '#1a0c0c']); }));
  add('herz', { quader: hz }, [0, 1].map(h => ({ i: 5, licht: false, nur: NW, tol: .03, spur: `(t,it,ev,k)=>{const e=(a,b,v)=>{v=Math.min(1,Math.max(0,(v-a)/(b-a)));return v*v*(3-2*v)},s=1.25*e(${6.5 + h * .18},${6.85 + h * .18},k)*(1-e(10,10.5,k))*(1+.1*Math.pow(Math.max(0,Math.sin(k*5)),6));return{p:[-.2+${(h - .5) * 1.6},4.3,9],s:[s,s,s],an:s>.01?1:0}}` })));
  [0, 1].forEach(n => add('ring' + n, { i: 40, inst: n, ...wuerfel, pose: WG(7.2) }, teil(10, i => ({ k: i * 3 - i * 3 % 2 + n, licht: false, nur: NW, tol: .12, gross: 1.3 }))));
  [0, 1, 2].forEach(n => add('schild' + n, { i: 40, inst: 32 + n, ...wuerfel, pose: WG(7.2) }, teil(10, i => ({ k: 30 + i * 6 + n, licht: false, nur: NW, tol: .12, gross: 1.5 }))));
  [0, 1].forEach(n => add('welle' + n, { i: 41, inst: n, ...wuerfel, pose: WG(6.3) }, teil(16, i => ({ k: i * 4 + n, licht: false, nur: NW, tol: .12, gross: 1.5 }))));

  return { key: 'pho', schleife: L, modelle: M, teile: T, himmel: { rad: 124, pose: FERTIG, mit: [7, 8, 9, 10, 11, 12, 13, 14, 15] },
    bloecke: { szene: 1, eigen: { fire_0: 'fire', cut_copper: 'waxed_cut_copper', 'cut_copper|slab': 'waxed_cut_copper_slab', 'light_gray_concrete|carpet': 'light_gray_carpet', 'gravel|slab': 'andesite_slab', 'basalt|slab': 'blackstone_slab', 'coal_block|slab': 'blackstone_slab', 'dark_oak_log|slab': 'dark_oak_slab', 'gold_block|slab': 'bamboo_slab', 'raw_gold_block|slab': 'bamboo_slab', 'netherite_block|thin': 'dark_oak_fence' },
      liste: [{ i: 2, sel: (x, y, zz) => nah(x + .5, zz + .5) }] } };
};
