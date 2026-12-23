'use strict';
/* Weltenbaum: Teile, Auflösung und Bewegung fürs Spiel */
module.exports = () => {
  const TZ = -52, L = 57.12, FERTIG = [20, 99, null], M = [], T = [], add = (name, o, teile) => { M.push({ name, ...o }); for (const t of teile || [{}]) T.push({ modell: name, i: o.i, ...t }); };
  let zz = 11; const rnd = () => (zz = (zz * 16807) % 2147483647) / 2147483647, F = (v, n = 3) => v.toFixed(n), W = F(2 * Math.PI / L, 6);
  const JZ = k => [22, 99, { id: 'jahreszeiten', k, dur: 12 }], ZEIT = [['fr', 2.6], ['so', 5.1], ['he', 7.6], ['wi', 10.2]];
  /* Augen: Kampffläche und Intro-Fahrt */
  const KAMPF = [[0, 3, 0], [20, 3, 12], [-20, 3, 14], [0, 3, 26], [22, 9, -14], [-22, 8, -14], [28, 3, -2], [-28, 3, 2]], FAHRT = [[7, -40, -28], [5, -57, -36], [22, -47, -8], [40, -38, -14], [70, -26, -24], [74, -8, -76], [44, 8, -124], [-20, 26, -128], [-72, 46, -92], [-86, 62, -12], [-52, 72, 62], [-30, 70, 92], [-8, 60, 118], [14, 52, 134], [44, 38, 128]], ALLE = [...KAMPF, ...FAHRT];
  const NI = ['intro'], NK = ['ruhe', 'jahreszeiten', 'wurzeln'], GR = `const gr=it>=13?1e5:it<3?-20:it<6.75?6+182*Math.pow((it-3)/3.75,1.1):188+(it-6.75)*420,E=v=>{v=Math.min(1,Math.max(0,v));return v*v*(3-2*v)};`;
  /* wächst um einen festen Punkt p von g0 über w */
  const waechst = (p, g0, w, o = {}) => ({ licht: false, nur: NI, tol: .06, spur: `(t,it)=>{${GR}const s=E((gr-(${F(g0)}))/${F(w)}),f=${o.flach ? 1 : 0},h=f?Math.min(1,s*9):s;return{p:[${F(p[0])}*(1-s),${F(p[1])}*(1-h),${F(p[2])}*(1-s)],s:[s,h,s],an:s>.01?1:0}}` });

  /* ---------- Stamm: Scheiben, die von unten nach oben dick werden; im Kampf stehen y -10…44 echte Blöcke ---------- */
  const ax = y => [2.6 * Math.sin(y * .032), TZ + 2.2 * Math.cos(y * .027)];
  for (let n = 0; n < 18; n++) { const y0 = -66 + n * 8, y1 = y0 + 8, a = ax(y0 + 4), g = y0 + 62; add('stamm' + n, { i: 0, seiten: false, zelle: `(x,y,z,f)=>y>=${y0}&&y<${y1}`, sicht: ALLE, weite: 230, den: 2, quad: 30, palette: 96, pose: FERTIG }, [{ ...waechst([a[0], y0, a[1]], g, 38, { flach: 1 }) }, ...(y1 <= -8 || y0 >= 44 ? [{ licht: false, nur: NK }] : [])]); }
  const RD = [[-66, 38], [-56, 30], [-44, 25], [-24, 21], [0, 19.5], [28, 19], [46, 21], [60, 25], [70, 22], [78, 9]], R0 = y => { let i = 0; while (i < RD.length - 2 && y > RD[i + 1][0]) i++; return RD[i][1] + (RD[i + 1][1] - RD[i][1]) * (y - RD[i][0]) / (RD[i + 1][0] - RD[i][0]); };
  /* dunkle Deckel, damit man beim Wachsen nicht in den hohlen Stamm schaut */
  add('deckel', { quader: [0, 1, 2].map(k => { const a = [0, .5, .26][k], b = [.96, .82, .96][k]; return k === 0 ? [-.38, 0, -.9, .38, .002, .9, '#2a1a0e', 'o'] : k === 1 ? [-.9, 0, -.38, .9, .002, .38, '#2a1a0e', 'o'] : [-.68, 0, -.68, .68, .002, .68, '#2a1a0e', 'o']; }).concat([[-.24, -.5, -.58, .24, 0, .58, '#2a1a0e', 'uswne'], [-.58, -.5, -.24, .58, 0, .24, '#2a1a0e', 'uswne'], [-.43, -.5, -.43, .43, 0, .43, '#2a1a0e', 'uswne']]) }, Array.from({ length: 17 }, (_, n) => { const y = -58 + n * 8, a = ax(y - 4), g = y + 54, r = Math.min(R0(y), 19.5) * .84; return { i: 4, licht: false, nur: NI, tol: .06, spur: `(t,it)=>{${GR}const s=E((gr-(${g}))/38);return{p:[${F(a[0])},${y - .02},${F(a[1])}],s:[s*${F(r)},10,s*${F(r)}],an:s>.12&&E((gr-(${g + 8}))/38)<.999?1:0}}` }; }));

  /* ---------- Äste: unten zwei Seitenäste mit Dörfern (im Kampf echte Blöcke bis y 46), oben zehn Sektoren in zwei Abschnitten ---------- */
  const ast = { i: 1, sicht: ALLE, weite: 230, den: 2, quad: 30, palette: 64, pose: FERTIG };
  add('astlinks', { ...ast, zelle: '(x,y,z,f)=>y<46&&x<0' }, [waechst([-13, 6, TZ + 8], 76, 44)]);
  add('astrechts', { ...ast, zelle: '(x,y,z,f)=>y<46&&x>=0' }, [waechst([13, 8, TZ + 6], 80, 48)]);
  for (let k = 0; k < 8; k++) for (const o of [0, 1]) { const m = (k + .5) / 8 * Math.PI * 2 - Math.PI, p = o ? [Math.sin(m) * 36, 66, TZ + Math.cos(m) * 36] : [0, 56, TZ]; add(`ast${k}_${o}`, { ...ast, zelle: `(x,y,z,f)=>y>=46&&Math.floor((Math.atan2(x,z-(${TZ}))/6.2832+.5)*8-1e-6)===${k}&&(Math.hypot(x,z-(${TZ}))>=38)===${!!o}` }, [waechst(p, o ? 144 : 116, o ? 40 : 34), { licht: false, nur: NK }]); }

  /* ---------- Krone: neun Stücke; jedes gibt es als „alle vier Jahreszeiten“ und einmal je Jahreszeit ---------- */
  const KS = 1.46, KT = TZ / KS, EV = [[-1, 'x'], [.95, 'fr'], [3.5, 'so'], [6, 'he'], [8.5, 'wi'], [10.9, 'x']];
  for (let k = 0; k < 9; k++) {
    const zelle = k === 8 ? `(x,y,z,f)=>Math.hypot(x,z-(${F(KT)}))<30` : `(x,y,z,f)=>Math.hypot(x,z-(${F(KT)}))>=30&&Math.floor((Math.atan2(x,z-(${F(KT)}))/6.2832+.5)*8-1e-6)===${k}`, m = (k + .5) / 8 * Math.PI * 2 - Math.PI, c = k === 8 ? [0, 96, TZ] : [Math.sin(m) * 74, 66, TZ + Math.cos(m) * 74], wo = Math.hypot(c[0], c[1] - 50, c[2] - TZ) / 105, von = k === 8 ? 6.9 : 6.98 + (k * 5 % 8) * .035;
    for (const [n, k0] of [['x', 0], ...ZEIT]) {
      const zu = EV.map((e, j) => [e, EV[j + 1]]).filter(e => e[0][1] === n).map(([a, b]) => `k>=${F(a[0] + (a[0] < 0 ? 0 : wo))}&&k<${F(b ? b[0] + wo : 99)}`).join('||');
      const teile = [{ licht: false, nur: ['jahreszeiten'], wann: `(t,it,ev,k)=>${zu}` }];
      if (n === 'x') teile.push({ licht: false, nur: ['ruhe', 'wurzeln'] }, { licht: false, nur: NI, tol: .06, spur: `(t,it)=>{const q=Math.max(0,it-${F(von)}),s=q<=0?0:1-Math.exp(-q*9)*Math.cos(q*11);return{p:[${F(c[0])}*(1-s),${F(c[1])}*(1-s),${F(c[2])}*(1-s)],s:[s*${KS},s*${KS},s*${KS}],an:s>.02?1:0}}` });
      add(`krone${k}_${n}`, { i: 2, zelle, sicht: ALLE, weite: 230, den: n === 'x' ? 2 : 1, quad: 24, palette: n === 'x' ? 96 : 48, pose: n === 'x' ? FERTIG : JZ(k0) }, teile);
    }
  }

  /* ---------- Insel: nackter Fels im Dunkeln, Samenlicht, dann bewachsen ---------- */
  const insel = { i: 3, sicht: [...FAHRT, ...KAMPF.map(p => [p[0] * 1.7, p[1] + 3, p[2] * 1.7])], weite: 200, quad: 30, palette: 64 };
  const G4 = 'const A=this.list[3].geometry.attributes.aG.array,w=q*16,g=A[w+3],fels=g<0||Math.abs(A[w]-x)<.7&&Math.abs(A[w+2]-z)<.7&&g<75&&f<2;', TEIL = w => `(x,y,z,f,q)=>{${G4}return ${w}}`;
  add('insel', { ...insel, zelle: TEIL('fels'), den: 2, pose: FERTIG }, [{ licht: false, wann: '(t,it)=>it>=3.7' }]);
  [[-1, 28, 6, 26], [28, 52, 26, 26], [52, 999, 50, 30]].forEach(([a, b, g0, w], n) => add('ranke' + n, { ...insel, zelle: TEIL(`!fels&&g>=${a}&&g<${b}`), den: 2, pose: FERTIG }, [waechst([0, -58, TZ], g0, w), { licht: false, nur: NK }]));
  add('inselnacht', { ...insel, zelle: TEIL('fels'), sicht: FAHRT.slice(0, 4), den: 1, pose: [1.9, 1.9, null] }, [{ licht: false, nur: NI, wann: '(t,it)=>it<2.15' }]);
  add('inselkeim', { ...insel, zelle: TEIL('fels'), sicht: FAHRT.slice(0, 5), den: 2, pose: [2.9, 2.9, null] }, [{ licht: false, nur: NI, wann: '(t,it)=>it>=2.15&&it<3.7' }]);

  /* ---------- Baumscheibe: im Kampf echte Blöcke ---------- */
  add('scheibe', { i: 4, sicht: FAHRT, weite: 230, den: 2, quad: 40, palette: 1, pose: FERTIG }, [waechst([0, -14, -40], 58, 44)]);

  /* ---------- Hirsch, Herz, Wasserfall, Inselchen, Vögel ---------- */
  const NAH = [[0, 3, 0], [-12, 3, 16], [10, 3, 8], ...FAHRT.slice(9)];
  for (let i = 6; i < 16; i++) add('hirsch' + i, { i, den: i < 8 ? 4 : 3, quad: 24, palette: 128, augen: NAH, pose: FERTIG }, [{ tol: .05, licht: false }]);
  add('fall', { i: 16, palette: 48, den: 2, quad: 60, zelle: '(x,y,z,f)=>f!==3', zeiten: [20, 20.14, 20.28, 20.42, 20.56, 20.7, 20.84, 20.98], takt: 3, pose: FERTIG }, [{ licht: false }]);
  [21, 22, 23, 24, 25].forEach(i => add('eiland' + i, { i, den: 2, quad: 24, palette: 1, pose: FERTIG }, [{ licht: false, tol: .25, nah: { 22: .82, 24: .78 }[i] }]));
  add('herz', { stuecke: Array.from({ length: 27 }, (_, k) => [37, k]), anker: [37, 13], i: 37, den: 6, pose: FERTIG, ausgleich: false }, [{ k: 13, licht: false, tol: .04 }]);
  const wuerfel = { seiten: false, den: 8 };
  add('funken', { i: 37, inst: 30, ...wuerfel, farbe: [1, .85, .6], pose: FERTIG }, Array.from({ length: 13 }, (_, k) => ({ k: 27 + k, licht: false, tol: .12 })));
  add('vogel', { i: 34, inst: 0, ...wuerfel, pose: FERTIG }, Array.from({ length: 21 }, (_, k) => ({ k, licht: false, tol: .22 })));

  /* ---------- Samen ---------- */
  [[0, 6], [6, 23], [23, 40]].forEach(([a, b], n) => add('samen' + n, { i: 36, inst: [0, 7, 8][n], ...wuerfel, farbe: [1, .95, .75], pose: [1.6, 1.6, null] }, Array.from({ length: b - a }, (_, k) => ({ k: a + k, licht: false, nur: NI, tol: .05, gross: n ? 1.3 : 1 }))));

  /* ---------- Blätter ---------- */
  const FARBEN = { fr: ['#ff9cc0', '#ffc4d8'], so: ['#6fbf2e', '#a6cf3a'], he: ['#ff7a1c', '#e8420f'], wi: ['#ffffff', '#cfe6ff'] }, blatt = (n, c) => ({ quader: [[-.5, -.5, -.5, .5, .5, .5, c, 'ouswne']] });
  const orte = { so: [-1, 0], he: [0, -.7], wi: [1, 0], fr: [0, 1] }; // Lage der Jahreszeiten in der Krone
  Object.keys(FARBEN).forEach((n, q) => FARBEN[n].forEach((farbe, f) => {
    const s = []; for (let i = 0; i < 15; i++) { const nahe = i < 9, a = Math.atan2(orte[n][0], orte[n][1]) + (rnd() - .5) * 1.9, R = (nahe ? 4 : 30) + rnd() * (nahe ? 27 : 40), x = Math.sin(a) * R, z = Math.cos(a) * R - (nahe ? 0 : 30), H = nahe ? 34 : 70, c = nahe ? 4 : 3, p = rnd(), g = (nahe ? .3 : .5) * (.8 + rnd() * .5); s.push({ i: 4, licht: false, tol: .4, nur: ['ruhe', 'intro', 'wurzeln'], spur: `(t,it)=>{const k=(${F(p)}+t*${F(c / L, 6)})%1,w=t*${W},s=${F(g)}*Math.min(1,k*9,(1-k)*9)+.001;return{p:[${F(x, 1)}+Math.sin(w*6+${i})*2.4,${nahe ? 1 : -14}+${H}*(1-k),${F(z, 1)}+Math.cos(w*5+${i * 2})*2.4],r:[w*9+${i},w*7+${i * 2},${i}],s:[s,s*.28,s],an:it>9.2?1:0}}` }); }
    /* Wechsel der Jahreszeit: dichter Schwarm in einer Farbe, im Herbst quer über die Fläche geweht */
    const [von, bis] = { fr: [.95, 3.7], so: [3.4, 6.1], he: [5.9, 8.8], wi: [8.5, 11.3] }[n]; for (let i = 0; i < (n === 'he' ? 40 : 26); i++) { const x = (rnd() - .5) * 60, z = (rnd() - .5) * 56, p = rnd(), v = n === 'he' ? .5 + rnd() * .35 : .16 + rnd() * .1, y = 1.5 + rnd() * 10, g = .34 + rnd() * .2; s.push({ i: 4, licht: false, tol: .25, nur: ['jahreszeiten'], spur: `(t,it,ev,k)=>{const q=(${F(p)}+k*${F(v)})%1,a=Math.min(1,Math.max(0,(k-${von})*2.5,0),Math.max(0,(${bis}-k)*2.5)),s=${F(g)}*Math.min(1,q*8,(1-q)*8)*a+.001;return{p:${n === 'he' ? `[-42+84*q,${F(y)}+Math.sin(q*9+${i})*1.3,${F(z * .8, 1)}+Math.sin(q*7+${i})*2]` : `[${F(x, 1)}+Math.sin(k+${i})*1.6,1+22*(1-q),${F(z, 1)}+Math.cos(k*.8+${i})*1.6]`},r:[k*3+${i},k*2+${i * 2},${i}],s:[s,s*.28,s],an:a>0?1:0}}` }); }
    /* Intro: Wirbel um den wachsenden Stamm, dann platzt die Krone auf */
    for (let i = 0; i < 20; i++) s.push({ i: 33, k: 4 + (q * 2 + f) * 3 + i * 41, licht: false, nur: NI, tol: .3, gross: 1.5, wann: '(t,it)=>it>3.2&&it<9.6' });
    add(`blatt_${n}${f}`, { ...blatt(n, farbe), i: 4 }, s);
  }));
  [0, 1].forEach(n => add('gluehwurm' + n, { quader: [[-.5, -.5, -.5, .5, .5, .5, ['#ffd257', '#b8ffb0'][n], 'ouswne']], i: 35 }, Array.from({ length: 14 }, (_, k) => ({ i: 35, k: k * 6 + n, licht: false, tol: .2, gross: 1.1 }))));

  /* ---------- Wurzelgriff: Risse, wachsende Wurzelstücke (stehen dann als echte Blöcke, siehe TreeEvent), Erdbrocken ---------- */
  const WU = [22, 99, { id: 'wurzeln', k: 5, dur: 11 }], NW = ['wurzeln'];
  for (let b = 0; b < 4; b++) add('riss' + b, { i: 5, zelle: `(x,y,z,f)=>{const r=this.a.riss(x,z);return r>=${b * 3}&&r<${b < 3 ? b * 3 + 3 : 99}}`, sicht: undefined, den: 4, quad: 20, seiten: false, oben: false, pose: [22, 99, { id: 'wurzeln', k: 1.9, dur: 11 }] }, [{ licht: false, nur: NW, wann: `(t,it,ev,k)=>k>${F(.3 + b * .33)}&&k<${F(10.1 - b * .3)}` }]);
  for (let i = 0; i < 4; i++) for (let n = 0; n < 8; n++) add(`wurzel${i}_${n}`, { i: 17 + i, licht: 'kachel', anteil: .35, stufe: 1.5, palette: 128, zelle: `(x,y,z,f)=>y>.4&&Math.min(7,this.a.stueck(${i},x,y,z))===${n}`, pose: WU }, [{ licht: false, nur: NW, tol: .05, spur: `(t,it,ev,k,F)=>{const S=F.a.wurzeln[${i}],p=S[Math.min(S.length-1,${n})],r=62*(1-Math.pow(1-Math.min(1,Math.max(0,(k-2-${i}*.13)/1.15)),2)),b=Math.min(1,Math.max(0,(k-8.7-${i}*.1)/1.7)),g=r*(1-b*b*(3-2*b)),v=Math.min(1,Math.max(0,(g-${n * 7})/8)),s=v*v*(3-2*v);return{p:[p[0]*(1-s),p[1]*(1-s),p[2]*(1-s)],s:[s,s,s],an:s>.02?1:0}}` }]);
  ['#8a6a3a', '#5a4028', '#6b4a2c', '#4f7a2c'].forEach((c, n) => add('brocken' + n, { quader: [[-.5, -.5, -.5, .5, .5, .5, c, 'ouswne']], i: 72 }, Array.from({ length: 18 }, (_, k) => ({ i: 72, k: k * 11 % 200 + n, licht: false, nur: NW, tol: .15, gross: 1.2 }))));

  const himmel = [{ rad: 124, pose: FERTIG, stufen: 44, palette: 1, mit: [26, 27, 28, 29, 30, 31, 32] }, { rad: 124, name: 'na', fein: .5, stufen: 40, palette: 1, pose: [1.6, 1.6, null], mit: [27, 28, 29, 30, 31, 32] }, { rad: 124, name: 'da', fein: .5, stufen: 40, palette: 1, pose: [4, 4, null], mit: [27, 28, 29, 30, 31, 32] }, ...ZEIT.map(([name, k]) => ({ rad: 124, name, fein: .5, stufen: 40, palette: 1, pose: JZ(k), mit: [27, 28, 29, 30, 31, 32] }))];
  const H = {}; for (const h of ['oak', 'spruce', 'dark_oak', 'mangrove', 'jungle', 'acacia', 'pale_oak']) { H[h + '_log_w'] = h + '_wood'; H['stripped_' + h + '_log_w'] = 'stripped_' + h + '_wood'; }
  return { key: 'wel', schleife: L, modelle: M, teile: T, himmel, himmelhell: {}, himmelwechsel: { intro: [[0, 'na'], [3.3, 'da'], [4.4, 'so'], [5.1, 'he'], [5.95, 'wi'], [6.9, '']], jahreszeiten: [[.95, 'fr'], [3.5, 'so'], [6, 'he'], [8.5, 'wi'], [10.9, '']] },
    bloecke: { eigen: { ...H, ochre: 'honeycomb_block', ochre_froglight: 'honeycomb_block', ochre_froglight_side: 'honeycomb_block', pale_oak_leaves_w: 'azalea_leaves[persistent=true]', water: 'water', 'water|slab': 'water', 'hay_block_side|beamx': 'oak_fence', 'hay_block_side|beamz': 'oak_fence', 'red_wool|panex': 'red_wool', 'cyan_wool|panex': 'cyan_wool', 'gold_block|panex': 'gold_block', 'gold_block|wall': 'gold_block', 'moss_block|carpet': 'moss_carpet', 'crafting_table_top|slab': 'spruce_slab', candle: 'candle[candles=3,lit=true]', 'shroomlight|thin': 'shroomlight', 'crimson_planks|wall': 'crimson_fence', 'crimson_planks|post': 'crimson_fence', honeycomb_block: 'honeycomb_block' },
      liste: [{ i: 4 }, { i: 0, sel: (x, y) => y >= -10 && y < 46 }, { i: 1, sel: (x, y) => y < 46 }] },
    danach: async o => { /* Wurzeln als echte Blöcke mit Reihenfolge */ await require('../bloecke.js')(o, 'weltenbaum_wurzeln', { eigen: H, liste: [17, 18, 19, 20].map(i => ({ i, sel: (x, y) => y >= 1 })) }, o.res); } };
};
