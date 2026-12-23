'use strict';
/* Albtraum-Jahrmarkt: Teile, Auflösung und Bewegung fürs Spiel. Netze werden über ihren Namen in der Szene gefunden. */
module.exports = ({ liste }) => {
  const FERTIG = [20, 99, null], M = [], T = [], RAD = [0, 2, 3, 4, 5].map(n => 'glueckrad_' + n), all = n => liste.filter(m => m.name === n).map(m => m.i), ix = n => { const a = all(n); if (!a.length) throw new Error('Netz fehlt: ' + n); return a[0]; }, von = n => liste.find(m => m.name === n);
  const add = (name, o, teile) => { M.push({ name, pose: FERTIG, ...o }); for (const t of teile || [{}]) T.push({ modell: name, i: o.i, wo: o.wo, pose: o.pose, nur: ['intro', 'ruhe'], ...t }); }, W1 = 2 * Math.PI / 58;
  /* Orte der Intro-Kamera und Plätze im Kampf: Flächen, die von keinem aus zu sehen sind, fallen weg */
  const INTRO = [[-22, 35, 76], [-32, 42, 76], [-43, 49, 79], [-51, 50, 77], [-54, 49, 72], [-50, 46, 61], [-44, 29, 50], [-39, 9, 38], [-32, 10, 21], [-33, 22, 28], [-33, 8, 31], [-22, 11, 7], [-10, 10, -21], [-4, 21, -1], [-1, 23, 6], [2, 26, 14], [9, 28, 26], [16, 29, 36], [27, 29, 49], [36, 33, 67]];
  const PLATZ = [[0, 2, 14], [14, 2, 14], [-14, 2, 14], [18, 2, 0], [-18, 2, 0], [14, 2, -14], [-14, 2, -14], [0, 2, -20], [0, 2, 24], [24, 2, 16], [-24, 2, 16], [0, 8, 14], [10, 8, -12]], BEIDE = [...INTRO, ...PLATZ];
  /* Abschnitte: was ein Ereignis nicht bewegt, läuft einfach weiter. Der Zug entgleist aus 29 möglichen Stellen seiner Runde. */
  const IMMER = ['intro', 'ruhe', 'glueckrad', 'geisterbahn'], ZUG = [...Array(28).keys()].map(i => i + 1), BAHN = ['intro', 'ruhe', 'geisterbahn', ...ZUG.map(i => 'geisterbahn_' + i)], KOPF = [{ nur: IMMER, tol: .04 }];
  const NATUR = { natur: 1.05 }, NUR = [{ nur: ['intro'], licht: true }], INTROLICHT = [{ licht: 'intro' }];

  /* ---- Im Kampf echte Blöcke, als Modell nur im Intro. Streifen quer zur Lichterwelle gehen nacheinander an. ---- */
  const D = '(.3*x-.954*z)', G = [-999, -34, -12, 6, 24, 48, 999];
  for (let g = 0; g < 6; g++) { const w = `${D}>=${G[g]}&&${D}<${G[g + 1]}`; add('platz' + g, { i: ix('haupt'), wo: `(x,y,z)=>${w}&&Math.hypot(x,z)<33`, den: 6, quad: 24, sicht: INTRO, weite: 200, farben: 1, ...NATUR }, NUR); add('land' + g, { i: ix('haupt'), wo: `(x,y,z)=>${w}&&Math.hypot(x,z)>=33`, den: 2, quad: 16, pflanzen: false, sicht: INTRO, weite: 200, farben: 1, ...NATUR }, NUR); }
  for (let i = 0; i < 8; i++) { const pose = [i === 2 || i === 3 ? 1 : 20, 99, null]; add('bude' + i, { i: ix('bude' + i), den: 8, quad: 20, sicht: INTRO, weite: 200, farben: 1, ...NATUR, pose }, NUR); add('budeb' + i, { i: ix('budeb' + i), buendel: 1, relativ: ix('budeb' + i), den: 6, max: 4, ...NATUR, pose }, [{ ganz: 1 }]); }
  add('lukas', { i: ix('lukas'), den: 8, sicht: INTRO, weite: 200, farben: 1, ...NATUR }, NUR);
  for (const s of [0, 1]) add('tuer' + s, { i: ix('tuer' + s), den: 16, ...NATUR }, [{ nur: ['intro', 'glueckrad'], licht: 'intro', evlicht: 13 }]);
  for (const [n, k] of [['fass', 0], ['heu', 1]]) add('kiste_' + n, { i: ix('kisten'), inst: k, den: 16, ...NATUR, pose: [1, 99, null] }, Array.from({ length: 24 }, (_, i) => i).filter(i => (i % 3 === 1) === (k === 1)).map(i => ({ k: i, nur: ['intro', 'geisterbahn'], licht: 'intro', evlicht: 13, tol: .12 })));

  /* ---- Ferne Kulisse und der Clown (Licht des Entwurfs) ---- */
  add('fern', { i: ix('fern'), den: 2, quad: 60, sicht: [...INTRO, [0, 2, 20], [0, 2, -20], [20, 8, 0], [-20, 8, 0]], weite: 200, farben: 1 });
  for (const s of [0, 1]) add('zelt' + s, { i: ix('zelt'), wo: s ? '(x,y,z)=>x>=0' : '(x,y,z)=>x<0', den: 3, quad: 30, nebel: [0, 8, -35], sicht: BEIDE, weite: 200, farben: 1 });
  add('kopf', { i: ix('kopf'), wo: '(x,y,z)=>z>-4&&Math.abs(x)<19&&y<41', den: 6, quad: 30, sicht: BEIDE, weite: 160, farben: 1 }, KOPF); add('haar', { i: ix('kopf'), wo: '(x,y,z)=>!(z>-4&&Math.abs(x)<19&&y<41)', den: 3, quad: 30, sicht: BEIDE, weite: 160, farben: 1 }, KOPF); add('kiefer', { i: ix('kiefer'), den: 5, quad: 30, sicht: BEIDE, weite: 160, farben: 1 }, KOPF); add('zaehne', { i: ix('zaehne'), den: 8 }, KOPF); add('nase', { i: ix('nase'), den: 6 }, KOPF); add('schlund', { i: ix('schlund'), nebel: [0, 8, -30], den: 4, quad: 30, sicht: BEIDE, weite: 160, farben: 1 }, KOPF);
  for (const s of [0, 1]) { add('auge' + s, { i: ix('auge' + s), den: 6 }, KOPF); add('lid' + s, { i: ix('lid' + s), den: 4 }, KOPF); add('hand' + s, { i: ix('hand' + s), den: 6, quad: 20, sicht: BEIDE }); }
  add('braue', { i: ix('braue'), den: 4 }, all('braue').map(i => ({ i, tol: .05, nur: IMMER }))); add('finger', { i: ix('finger'), den: 6 }, all('finger').map(i => ({ i, tol: .05 }))); add('daumen', { i: ix('daumen'), den: 6 }, all('daumen').map(i => ({ i, tol: .05 })));

  /* ---- Fahrgeschäfte: normale Blocktextur ---- */
  add('kar', { i: ix('kar'), wo: '(x,y,z)=>y<9.9', den: 16, quad: 20, ...NATUR }, INTROLICHT); add('kardach', { i: ix('kar'), wo: '(x,y,z)=>y>=9.9', den: 4, quad: 20, ...NATUR }, INTROLICHT);
  for (const c of [0, 1, 2]) add('pferd' + c, { i: ix('pferd' + c), den: 8, ...NATUR }, all('pferd' + c).map(i => ({ i, licht: 'intro', tol: .035 })));
  add('rad', { i: ix('rad'), den: 5, quad: 20, ...NATUR }, INTROLICHT); for (let c = 0; c < 5; c++) add('gondel' + c, { i: ix('gondel' + c), den: 8, ...NATUR }, all('gondel' + c).map(i => ({ i, licht: 'intro', tol: .06 })));
  add('kk', { i: ix('kk'), den: 8, ...NATUR }, INTROLICHT); add('sitze', { i: ix('sitze'), buendel: 1, relativ: ix('sitze'), den: 8, ...NATUR }, [{ ganz: 1, licht: 'intro' }]);
  add('puck', { i: ix('puck'), inst: 0, den: 8 }, [{ k: 0, tol: .08 }]); add('erste', { i: ix('erste'), inst: 0, den: 8 }, [{ k: 0 }]);
  add('flagge', { i: ix('flagge'), den: 4 }, all('flagge').map(i => ({ i, tol: .08 })));
  for (let i = 0; i < 5; i++) { add('wagen' + i, { i: ix('wagen' + i), den: 8, ...NATUR }, [{ licht: 'intro', tol: .06, nur: BAHN }]); add('wagenb' + i, { i: ix('wagenb' + i), buendel: 1, relativ: ix('wagenb' + i), den: 8, ...NATUR }, [{ ganz: 1, licht: false, tol: .06, nur: BAHN }]); }
  /* Schiene in Streifen der Lichterwelle */
  { const m = von('schiene'), d = m.orte.map(p => .3 * p[0] - .954 * p[2]); for (let g = 0; g < 6; g++) { const ks = d.map((v, k) => v >= G[g] && v < G[g + 1] ? k : -1).filter(k => k >= 0); if (ks.length) add('schiene' + g, { i: m.i, buendel: 1, relativ: m.i, ks, den: 8, max: 16, ...NATUR }, [{ ganz: 1, k: ks[ks.length >> 1], licht: 'intro' }]); } }
  add('draht', { i: ix('draht'), buendel: 1, relativ: ix('draht'), den: 2, max: 2, seiten: false, ...NATUR }, [{ ganz: 1, licht: false }]);
  /* Glühbirnen in drei Takten, damit das Licht weiterläuft */
  const birnen = (n, o = {}, t = {}, streifen) => { const m = von(n); for (let p = 0; p < 3; p++) { const ks = m.takt.map((v, k) => Math.floor(v * 3 + 1e-6) % 3 === p ? k : -1).filter(k => k >= 0); if (!ks.length) continue; const gr = streifen ? G.slice(0, 6).map((_, g) => ks.filter(k => { const q = m.orte[k], d = .3 * q[0] - .954 * q[2]; return d >= G[g] && d < G[g + 1]; })) : [ks]; gr.forEach((ks, g) => ks.length && add(n + p + (streifen ? '_' + g : ''), { i: m.i, buendel: 1, relativ: m.i, ks, den: 6, max: 4, ...NATUR, ...o }, [{ ganz: 1, k: ks[0], ...t }])); } };
  birnen('birnen', {}, {}, true); birnen('kopfb', {}, { tol: .05, nur: IMMER }); birnen('kieferb', {}, { tol: .05, nur: IMMER }); birnen('karb'); birnen('radb'); birnen('kkb'); birnen('lukasb');

  /* ---- Glücksrad: 'feder' ist der Lauf des Entwurfs, die übrigen Felder sind Spielarten ---- */
  const RP = [22, 99, { id: 'glueckrad', k: 5, dur: 12.4 }], GR = { nur: ['glueckrad', ...RAD], licht: false, tol: .05 };
  add('grad', { i: ix('grad'), den: 6, quad: 24, ...NATUR, pose: RP }, [{ ...GR, licht: true }]); birnen('gradb', { pose: RP }, GR); for (const n of ['kopf', 'feder', 'gold', 'herz', 'kuerbis', 'schuh']) add('sym_' + n, { i: ix('sym_' + n), den: 8, ...NATUR, pose: RP }, [{ ...GR, licht: true }]);
  add('rahmen', { i: ix('rahmen'), den: 8, quad: 30, ...NATUR, pose: RP }, [{ nur: ['glueckrad'], licht: false }]); birnen('rahmenb', { pose: RP }, { nur: ['glueckrad'] }); add('zeiger', { i: ix('zeiger'), den: 12, ...NATUR, pose: RP }, [{ nur: ['glueckrad'], licht: false }]);
  add('rampe', { i: ix('rampe'), den: 8, ...NATUR, pose: [24, 99, { id: 'geisterbahn', k: 4, dur: 11.6 }] }, [{ nur: ['geisterbahn'], licht: false }]);

  /* ---- Teilchen: nach Farbe, nur jedes zweite ---- */
  const KP = [11.6, 11.6, null]; for (let c = 0; c < 7; c++) add('konf' + c, { i: ix('konfetti'), inst: c, den: 2, seiten: false, pose: KP }, Array.from({ length: 13 }, (_, j) => ({ k: j * 14 + c, licht: false, nur: ['intro', 'glueckrad', 'geisterbahn'], tol: .35, gross: 1.4, frei: [3.5, .35] })));
  const FP = [24, 99, { id: 'geisterbahn', k: 4, dur: 11.6 }]; for (const c of [0, 1, 4]) add('funke' + c, { i: ix('funken'), inst: c, den: 2, seiten: false, pose: FP }, Array.from({ length: 170 }, (_, k) => k).filter(k => (k % 5 === 4 ? 4 : k % 3 ? 1 : 0) === c && k % 2 === 0).map(k => ({ k, licht: false, nur: ['geisterbahn'], tol: .3, gross: 1.4, frei: [3.5, .35] })));
  for (const c of [0, 1]) add('feder' + c, { i: ix('federn'), inst: c, den: 4, seiten: false, pose: [29, 99, { id: 'glueckrad', k: 9.4, dur: 12.4 }] }, Array.from({ length: 80 }, (_, k) => k).filter(k => (k % 3 ? 1 : 0) === c && k % 5 < 3).map(k => ({ k, licht: false, nur: ['glueckrad', ...RAD], tol: .25, gross: 1.3, frei: [3.5, .35] })));
  for (const c of [0, 1]) add('licht' + c, { i: ix('lichter'), inst: c, den: 2, seiten: false }, Array.from({ length: 96 }, (_, k) => k).filter(k => (k % 3 === 1 ? 1 : 0) === c && k % 2 === 0).map(k => ({ k, licht: false, nur: ['ruhe'], tol: .3, gross: 1.3, frei: [3.5, .35] })));
  { const m = ix('ballon'), n = 30; for (let c = 0; c < 6; c++) add('ballon' + c, { i: m, inst: c, den: 2, ...NATUR }, Array.from({ length: n }, (_, k) => k).filter(k => k % 6 === c && k >= 18).map(k => ({ k, licht: false, tol: .25, frei: [5.6, 0] }))); add('schnur', { i: m, inst: n, den: 2, ...NATUR }, Array.from({ length: 12 }, (_, k) => ({ k: n + 18 + k, licht: false, tol: .25, frei: [3.5, 0] })));
    [[0, 7], [7, 13], [13, 18]].forEach(([a, b], g) => { const o = [[-10.5, 7, 24.5], [-22.5, 7, -15.5], [-25.5, 7, -2.5]][g]; add('traube' + g, { i: m, buendel: 1, ks: [...Array(b - a).keys()].flatMap(k => [a + k, n + a + k]), den: 4, um: o, ...NATUR }, [{ ganz: 1, licht: false, tol: .05, spur: `(t,it)=>({p:[${o}],r:[Math.sin(t*${(W1 * 9).toFixed(5)}+${g})*.05,0,Math.cos(t*${(W1 * 7).toFixed(5)}+${g})*.05]})` }]); }); }
  add('mausk', { i: ix('maus'), inst: 0, den: 4, ...NATUR }, Array.from({ length: 7 }, (_, j) => ({ k: j * 3, licht: false, tol: .2 }))); add('mausf', { i: ix('maus'), inst: 1, den: 4, ...NATUR }, Array.from({ length: 14 }, (_, j) => ({ k: (j >> 1) * 3 + 1 + j % 2, licht: false, tol: .35 })));

  /* ---- Nebel am Boden und Scheinwerfer ---- */
  for (const n of [0, 1]) { const y = [-1.45, -.8][n]; add('nebel' + n, { flaeche: 1, doppelt: false, i: ix('nebel' + n), is: [ix('nebel' + n)], w: 232, h: 232, b: 232, hoch: 232, mitte: [0, y, 0], blick: [0, -1, 0], oben: [0, 0, -1] }, [{ licht: 'intro', spur: `(t,it)=>({p:[Math.sin(t*${(W1 * (n + 1)).toFixed(5)})*7,${y},Math.cos(t*${(W1 * (n + 1)).toFixed(5)})*5],r:[-Math.PI/2,0,0]})` }]); }
  [[-26, -64], [26, -64], [-44, 30], [58, 6]].forEach(([x, z], i) => add('strahl' + i, { flaeche: 1, kreuz: 1, i: ix('strahl' + i), is: [ix('strahl' + i)], w: 48, h: 190, b: 20, hoch: 95, mitte: [x, 46.5, z + 200], blick: [0, 0, -1], pose: [20, 98, null] }, [{ licht: false, spur: `(t,it)=>{const e=new THREE.Euler(-.12+Math.sin(t*${(W1 * 2).toFixed(5)}+${(i * 1.7).toFixed(2)})*.3,0,Math.sin(t*${(W1 * (2 + i % 2)).toFixed(5)}+${(i * 2.3).toFixed(2)})*.42),v=new THREE.Vector3(0,47.5,0).applyEuler(e);return{p:[${x}+v.x,-1+v.y,${z}+v.z],r:[e.x,e.y,e.z],an:it>${(4.5 + [1, .9, 0, .4][i]).toFixed(1)}?1:0}}` }]));

  /* ---- Echte Blöcke ---- */
  const zurMitte = (x, y, z) => Math.abs(x) > Math.abs(z) ? (x > 0 ? 'west' : 'east') : z > 0 ? 'north' : 'south', KERZE = c => c + '_candle[candles=4,lit=true]', KUERBIS = (x, y, z) => `jack_o_lantern[facing=${zurMitte(x, y, z)}]`;
  const eigen = { mycelium_top: 'mycelium', jack_o_lantern: KUERBIS, 'jack_o_lantern|lamp': KERZE('orange'), 'jack_o_lantern|thin': KUERBIS, 'ochre|lamp': 'lantern', 'magenta_stained_glass|lamp': KERZE('magenta'), 'orange_concrete|lamp': 'pumpkin', 'bone|thin': 'skeleton_skull[rotation=4]', 'purple_wool|thin': 'piglin_head[rotation=4]', 'lime_wool|thin': 'creeper_head[rotation=4]', 'iron_block|thin': 'decorated_pot[facing=west]', 'copper_block|thin': 'flower_pot', 'honey_block|thin': 'honey_block', 'iron_block|railz': 'lightning_rod[facing=south]', 'gold_block|lamp': 'bell[attachment=floor]', 'bell_side|thin': 'bell[attachment=floor]', 'iron_block|slab': 'heavy_core', 'gold_block|slab': 'lightning_rod[facing=up]', 'redstone_lamp_on|lamp': 'redstone_lamp[lit=true]', 'red_concrete|slab': 'red_nether_brick_slab' };
  for (const c of ['red', 'white', 'yellow', 'pink', 'light_blue', 'cyan', 'magenta', 'lime', 'orange', 'purple']) { eigen[c + '_wool|lamp'] = KERZE(c); eigen[c + '_wool|slab'] = c + '_wool'; if (!eigen[c + '_wool|thin']) eigen[c + '_wool|thin'] = c + '_wool'; }
  /* Säule des Karussells: unsichtbar fest, weil sich das Modell dreht. Kisten auf der Bahn fliegen im Ereignis als Modell. */
  const extra = []; for (let x = -3; x <= 3; x++) for (let z = -3; z <= 3; z++) if (Math.hypot(x, z) < 2.7) for (let y = 1; y <= 10; y++) extra.push([x, y, z, 'barrier']);
  von('kisten').orte.forEach((p, i) => extra.push([...p.slice(0, 3).map(Math.floor), i % 3 === 1 ? 'hay_block' : 'barrel[facing=up]']));
  const BUDEN = [[2, 0, 25], [-9, -2, 35], [25, 0, 5], [25, 0, -7], [22, 0, -19], [-26, 0, -3], [-23, 0, -16], [-11, 0, 24]];
  return { key: 'jah', schleife: 58, varianten: { glueckrad: [0, 2, 3, 4, 5], geisterbahn: ZUG.map(i => ({ name: i, t0: 20 + i })) }, modelle: M, teile: T, himmel: { rad: 124, stufen: 40, pose: FERTIG, mit: [ix('fern')] },
    bloecke: { eigen, liste: [{ i: ix('haupt') }, { i: ix('tuer0'), um: [-1, -1, -14] }, { i: ix('tuer1'), um: [12, -1, -14] }, { i: ix('lukas'), um: [-17, 0, -24] }, ...BUDEN.map((um, i) => ({ i: ix('bude' + i), um }))], extra } };
};
