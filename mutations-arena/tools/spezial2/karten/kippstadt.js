'use strict';
/* Kippstadt: Teile, Auflösung und Bewegung fürs Spiel. Zwei Bühnen: unten die goldene Altstadt (echte Blöcke bei y = 0), darüber hängt die zweite
   Stadt als Modell. Beim Kippen wechseln alle auf die zweite Bühne (HOCH Blöcke höher): dieselbe Welt um 180° gedreht, dort ist die obere Stadt echt.
   buehne: 0 = zieht beim Kippen mit um, 1 = nur unten, 2 = steht immer gedreht auf der zweiten Bühne. */
module.exports = ({ liste }) => {
  const FERTIG = [20, 99, null], M = [], T = [], HGT = 74.641, HOCH = 115, ZA = -48, ZB = 50, all = n => liste.filter(m => m.name === n).map(m => m.i), ix = n => { const a = all(n); if (!a.length) throw new Error('Netz fehlt: ' + n); return a[0]; }, von = n => liste.find(m => m.name === n);
  const add = (name, o, teile) => { M.push({ name, pose: FERTIG, ...o }); for (const t of teile || [{}]) T.push({ modell: name, i: o.i, wo: o.wo, pose: o.pose, nur: ['intro', 'ruhe'], ...t }); }, NATUR = { natur: 1.05 };
  const INTRO = [[-4, 6, 9], [-4, 7, 8], [-2, 9, 6], [-1, 11, 11], [2, 14, 27], [3, 18, 43], [2, 26, 43], [0, 35, 40], [5, 37, 41], [-3, 39, 45], [-16, 41, 43], [-27, 45, 39]];
  const PLATZ = [[0, 2, 14], [18, 2, 18], [-18, 2, 18], [18, 2, -4], [-18, 2, -4], [8, 2, -20], [-8, 2, -20], [0, 20, 0], [0, 37, 12], [0, 37, -14]], UNTEN = [...INTRO, ...PLATZ], OBEN = PLATZ.map(([x, y, z]) => [-x, HGT - y, z]);
  const RUHE1 = [{ buehne: 1, licht: 'intro' }], RUHE2 = [{ buehne: 2, nur: ['ruhe'], licht: false }], INTR = [{ nur: ['intro'], buehne: 1 }];
  const NAH = `(x,y,z)=>z>=${ZA}&&z<${ZB}`, WEIT = `(x,y,z)=>z<${ZA}||z>=${ZB}`;

  /* ---- Unten: am Platz im Kampf echte Blöcke (Modell nur im Intro), dahinter bleibt das Modell stehen; auf der zweiten Bühne hängt alles oben ---- */
  add('unten0', { i: ix('unten0'), den: 2, quad: 40, sicht: UNTEN, weite: 200, farben: 1 }, RUHE1);
  for (const c of [1, 3]) add('untenw' + c, { i: ix('unten' + c), wo: WEIT, den: 3, quad: 40, sicht: UNTEN, weite: 200, farben: 1 }, RUHE1);
  for (const c of [1, 2, 3]) add('unten' + c, { i: ix('unten' + c), wo: NAH, den: 4, quad: 40, sicht: INTRO, weite: 200, farben: 1 }, INTR);
  for (const c of [0, 1, 2, 3]) add('haengt' + c, { i: ix('unten' + c), den: 2, quad: 40, sicht: OBEN, weite: 200, farben: 1, kopfueber: 1, pflanzen: false }, RUHE2);
  /* ---- Oben: hängt über dem Platz; auf der zweiten Bühne sind nur die fernen Häuser Modell ---- */
  for (const s of 'rl') for (const c of [0, 1, 2, 3]) add('oben' + s + c, { i: ix('oben' + s + c), den: c ? 3 : 2, quad: 40, sicht: UNTEN, weite: 200, farben: 1, pflanzen: false }, RUHE1);
  for (const s of 'rl') for (const c of [0, 1, 3]) add('obenw' + s + c, { i: ix('oben' + s + c), wo: c ? WEIT : undefined, den: c ? 3 : 2, quad: 40, sicht: OBEN, weite: 200, farben: 1, kopfueber: 1, pflanzen: false }, RUHE2);
  /* ---- Seiten: zweimal, weil Minecraft nach oben und unten zeigende Flächen verschieden hell macht ---- */
  for (const s of 'rl') for (let k = 1; k < 6; k++) for (const c of [0, 1, 2, 3]) { const i = ix('seite' + s + k + '_' + c); add('s' + s + k + c, { i, den: k < 3 && c ? 3 : 2, quad: 40, sicht: UNTEN, weite: 200, farben: 1, pflanzen: false }, RUHE1); add('t' + s + k + c, { i, den: k > 3 && c ? 3 : 2, quad: 40, sicht: OBEN, weite: 200, farben: 1, kopfueber: 1, pflanzen: false }, RUHE2); }

  /* ---- Wasser ---- */
  add('kanal', { wasser: 1, i: ix('kanal'), den: 2, quad: 60, box: [-99, -99, 99, 99], nur: '(x,z)=>true' }, INTR.map(t => ({ ...t, licht: false })));
  for (const n of [0, 1]) add('fall' + n, { i: ix('fall' + n), den: 2, quad: 10 }, [{ licht: false, tol: .3, sprung: 20 }]);

  /* ---- Bahnen, Zeiger, Treibgut ---- */
  for (const n of ['cya', 'gre', 'red']) add(n + 'bahn', { i: ix(n + 'bahn'), den: 8, quad: 16, ...NATUR }, all(n + 'bahn').map(i => ({ i, licht: false, tol: .08, ...(n === 'red' ? { nur: ['intro', 'ruhe', 'strassenbahn'] } : {}) })));
  for (const p of [0, 1, 2]) add('zeiger' + p, { i: ix('zeiger'), inst: p, den: 8, seiten: false, ...NATUR }, Array.from({ length: 8 }, (_, f) => ({ k: f * 3 + p, licht: false, tol: .08, nur: ['intro', 'ruhe', 'kippen'] })));
  for (let n = 1; n < 7; n++) add('treib' + n, { i: ix('treib' + n), den: 4, quad: 16, ...NATUR }, [{ licht: false, tol: .12 }]);

  /* ---- Lose Dinge: im Kampf echte Blöcke, fliegen im Ereignis als Modell ---- */
  for (let n = 0; n < 5; n++) add('stand' + n, { i: ix('stand' + n), den: 8, quad: 16, ...NATUR }, [{ nur: ['intro', 'kippen'], licht: false, evlicht: 13, tol: .06 }]);
  const kisten = von('kisten').orte, sorten = [...new Set(kisten.filter(p => p[3]).map(p => p[4]))];
  sorten.forEach((n, j) => { const ks = kisten.map((p, k) => p[3] && p[4] === n ? k : -1).filter(k => k >= 0); add('kiste' + j, { i: ix('kisten'), inst: ks[0], den: 16, ...NATUR }, ks.map(k => ({ k, licht: false, evlicht: 13, tol: .1, nur: ['intro', k < 46 ? 'kippen' : 'strassenbahn'] }))); });

  /* ---- Kleines: nach Farbe, weniger als im Entwurf, dafür etwas größer ---- */
  const teilchen = (name, netz, n, farbe, wahl, o = {}, p = {}) => { const ks = Array.from({ length: n }, (_, k) => k).filter(wahl); for (const f of new Set(ks.map(farbe))) { const L = ks.filter(k => farbe(k) === f); add(name + f, { i: ix(netz), inst: L[0], den: 2, seiten: false, ...NATUR, ...o }, L.map(k => ({ k, licht: false, tol: .25, ...p }))); } };
  teilchen('taube', 'tauben', 78, k => k % 3 ? 1 : 0, k => k < 27, { den: 8 }, { tol: .12 });
  teilchen('papier', 'papier', 170, k => k % 9 === 0 ? 0 : k % 5 === 0 ? 1 : k % 7 === 0 ? 2 : 3, k => k < 30, {}, { tol: .4, gross: 1.4, frei: [3.5, 0, HGT] });
  teilchen('rauch', 'rauch', 468, () => 0, k => (k / 6 | 0) % 9 === 0 && k % 2 === 0, { den: 4 }, { tol: .35, gross: 1.4 });
  teilchen('tropfen', 'tropfen', 210, k => k % 4 === 0 ? 0 : k % 3 === 0 ? 1 : 2, k => k < 120 ? k % 4 === 0 : k % 5 === 0, {}, { tol: .3, gross: 1.3, frei: [3.5, .35, HGT] });
  teilchen('gischt', 'gischt', 90, () => 0, k => k % 4 < 2 && k < 34, {}, { tol: .3, gross: 1.3, frei: [3.5, .35, HGT] });
  teilchen('laterne', 'laternen', 60, () => 0, k => k % 3 === 0, { den: 8 }, { tol: .3 });
  teilchen('staub', 'staub', 150, k => k % 3 ? 1 : 0, k => k % 5 < 2, { pose: [9.2, 9.2, null] }, { nur: ['intro', 'kippen'], tol: .4, gross: 1.5, frei: [3.5, .35, HGT] });

  /* ---- Echte Blöcke ---- */
  const SEITE = { n: 'south', s: 'north', e: 'west', w: 'east' }, LADEN = { dark_oak_planks: 'dark_oak', birch_planks: 'birch', warped_planks: 'warped', spruce_planks: 'spruce', oxidized_cut_copper: 'waxed_oxidized_copper', oxidized_copper: 'waxed_oxidized_copper', white_concrete: 'pale_oak', red_terracotta: 'mangrove', iron_block: 'iron', polished_blackstone: 'dark_oak' };
  const TUCH = { red_wool: 'mangrove_slab', white_wool: 'smooth_quartz_slab', green_wool: 'waxed_oxidized_cut_copper_slab', orange_wool: 'waxed_cut_copper_slab', blue_wool: 'dark_prismarine_slab', cyan_wool: 'warped_slab' };
  const form = (n, s) => {
    if (/^kp[wr][nsew]$/.test(s || '')) return `${LADEN[n] || 'spruce'}_trapdoor[facing=${SEITE[s[3]]},open=true]`;
    if (/^kpa[nsew]$/.test(s || '')) return (TUCH[n] || 'oak_slab') + '[type=top]'; if (n in TUCH && s === 'slab') return TUCH[n] + '[type=bottom]';
    if (s === 'kpgx') return 'rail[shape=east_west]'; if (s === 'kpstem') return n === 'iron_block' ? 'iron_chain' : 'nether_brick_fence'; if (n === 'glowstone' && s === 'lamp') return 'lantern';
    if (s === 'kpbox') return n === 'water' ? 'water' : n === 'spruce_planks' ? 'spruce_slab' : /_leaves$/.test(n) ? n + '[persistent=true]' : n === 'red_wool' ? 'red_carpet' : n === 'lime_wool' ? 'lime_carpet' : 'yellow_carpet';
    if (n === 'gold_block' && (s === 'post' || s === 'wall')) return 'lightning_rod[facing=up]'; if (n === 'quartz_block' && s === 'wall') return 'diorite_wall'; if (s === 'thin' && /_log$/.test(n)) return n; if (n === 'hay' && s) return 'hay_block'; if (n === 'water') return 'water';
    if (/copper/.test(n) && !/^waxed|raw/.test(n)) { const w = 'waxed_' + n; if (!s) return w; if (s === 'slab' || s === 'top') return (/cut/.test(w) ? w : w.replace('_copper', '_cut_copper').replace('waxed_cut_copper_block', 'waxed_cut_copper')) + '_slab[type=' + (s === 'top' ? 'top' : 'bottom') + ']'; if (s === 'slab' || s === 'top') return w + '_slab[type=' + (s === 'top' ? 'top' : 'bottom') + ']'; }
    if (/^cracked_deepslate_tiles$/.test(n) && s) return 'deepslate_tile_slab[type=' + (s === 'top' ? 'top' : 'bottom') + ']';
    return undefined;
  };
  const sel = (x, y, z) => z >= ZA && z < ZB, L = [], extra = [];
  for (const c of [1, 2, 3]) { L.push({ i: ix('unten' + c), sel }, { i: ix('obenr' + c), sel, um: [-32, HOCH, 0] }, { i: ix('obenl' + c), sel, um: [32, HOCH, 0] }); }
  [[-14, 3], [14, 4], [-5, -17], [6, -18], [16, -7]].forEach(([x, z], n) => L.push({ i: ix('stand' + n), um: [x, 0, z] }));
  const ECHT = { hay: 'hay_block', barrel: 'barrel[facing=up]' }; for (const [x, y, z, s, n] of kisten) if (s) extra.push([Math.floor(x), Math.floor(y), Math.floor(z), ECHT[n] || n]);
  /* Kanäle: unten nur Wasser (im Entwurf eine Fläche), oben fehlt der Grund; an den Enden zu */
  for (let z = ZA - 1; z <= ZB; z++) for (let q = 0; q < 6; q++) { const zu = z < ZA || z >= ZB; for (const y of [-1, -2]) { extra.push([-31 + q, y, z, zu ? 'stone_bricks' : 'water']); if (zu) extra.push([25 + q, HOCH + y, z, 'stone_bricks']); } extra.push([25 + q, HOCH - 3, z, 'prismarine']); if (zu) extra.push([-31 + q, -3, z, 'prismarine']); }
  /* unsichtbare Wände, wo die Straßen hochklappen und das Modell anfängt */
  for (const h of [0, HOCH]) for (let y = 0; y < 14; y++) { for (let z = ZA; z < ZB; z++) extra.push([-33, h + y, z, 'barrier'], [32, h + y, z, 'barrier']); for (let x = -32; x < 32; x++) extra.push([x, h + y, ZA - 1, 'barrier'], [x, h + y, ZB, 'barrier']); }
  M.forEach(m => { m.stufen = m.stufen || 26; }); return { key: 'kip', schleife: 66, modelle: M, teile: T, kopf: { hoch: HOCH, hgt: HGT }, himmel: { rad: 124, stufen: 40, pose: FERTIG }, abend: { name: 'a_', rad: 124, stufen: 40, pose: [2, 2, null], bis: 6.6 }, bloecke: { form, liste: L, extra } };
};
