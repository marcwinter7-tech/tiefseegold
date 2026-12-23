'use strict';
/* Krakensturm: Teile, Auflösung und Bewegung fürs Spiel */
module.exports = ({ liste }) => {
  const FERTIG = [20, 99, null], M = [], T = [], add = (name, o, teile) => { M.push({ name, ...o }); for (const t of teile || [{}]) T.push({ modell: name, i: o.i, rel: 2, relNull: true, ...t }); };
  /* fester Glanz stört (Blick wandert); Schaum körnig wie im Entwurf */
  const MEER = [['c*l+uSunCol*sp*.35', 'c*l'], ['M=h2(p+floor(uTime*.01))', 'M=h2(floor(vP.xz*2.)+.5)']];
  const DECK = [[0, 2, 0], [-14, 2, 6], [-14, 2, -6], [10, 2, 6], [10, 2, -6], [-24, 6, 0], [20, 7, 5], [20, 7, -5], [30, 12, 0], [-7, 2, 24], [-3, 2, -24], [-7, 2, 14], [-3, 2, -14], [18, 2, 0], [0, 12, 34], [0, 16, 40], [36, 14, 30], [30, 20, 40], [-20, 20, 60], [40, 20, -40], [-40, 14, -30]];
  /* Schiff und Wracks: im Kampf stehen dort echte Blöcke, die Modelle gibt es nur im Intro. Alles vom Schiff trägt die normale Blocktextur (natur). */
  const INTRO = [[74, -1, 150], [62, 1, 108], [54, 12, 84], [42, 39, 71], [30, 66, 58], [37, 46, 62], [44, 26, 66], [36, 15, 58], [28, 16, 51], [21, 18, 45], [24, 15, 42], [36, 18, 56], [37, 17, 64]];
  const HOLZ = { den: 16, natur: 1.05, pose: FERTIG }, NUR = [{ nur: ['intro'] }];
  add('schiff', { i: 2, quad: 40, sicht: INTRO, weite: 220, ...HOLZ }, NUR);
  add('taue', { i: 3, buendel: 1, relativ: 3, ...HOLZ }, [{ ganz: 1 }]);
  for (const i of [4, 5, 6, 7]) add('segel' + (i - 3), { i, quad: 20, ...HOLZ });
  add('wrack1', { i: 8, sicht: INTRO, weite: 220, ...HOLZ }, NUR); add('wrack2', { i: 9, sicht: INTRO, weite: 220, ...HOLZ }, NUR);
  add('scholle', { i: 45, ...HOLZ }, [45, 46, 47, 48].map(i => ({ i, tol: .02 })));
  for (const g of [0, 1]) add('arm' + g, { i: 49 + g, inst: 6 * 21 + 8, den: 4, quad: 8, seiten: false, pose: FERTIG }, Array.from({ length: 168 }, (_, k) => ({ k, tol: .16, tolE: .3, lichtfest: true })));
  add('mast', { i: 51, ...HOLZ }); add('mastsegel', { i: 52, ...HOLZ });
  add('kopf', { i: 54, den: 4, quad: 40, sicht: [...DECK, [-20, 10, 30], [-60, 10, 20]], pose: FERTIG });
  add('augapfel', { i: 56, den: 8, pose: FERTIG }, [{ i: 56 }, { i: 60 }]); add('pupille', { i: 57, den: 4, pose: FERTIG }, [{ i: 57 }, { i: 61 }]);
  add('lid', { i: 58, den: 4, pose: FERTIG }, [58, 59, 62, 63].map(i => ({ i })));
  add('leuchtturm', { i: 64, den: 2, quad: 40, pose: FERTIG }, [{ nah: .55 }]); add('brandschiff', { i: 66, den: 4, quad: 40, pose: FERTIG }, [{ nah: .84 }]);
  add('strahl', { flaeche: 1, i: 65, is: [65], w: 192, h: 36, b: 190, hoch: 36, mitte: [-110, 41, -46], blick: [0, 0, -1], pose: [.674, 99, null], hell: .55 }, [{ i: 65, licht: false, nah: .55, spur: `(t,it)=>{const a=t*.5712+1.2;return{p:[-205+Math.sin(a)*95,41,-46+Math.cos(a)*95],r:[0,a-Math.PI/2,0]}}` }]); add('rumpf', { i: 67, inst: 0, ...HOLZ, den: 8 }, Array.from({ length: 9 }, (_, k) => ({ k, tol: .15 })));
  /* Meer in Ringen: der Strudel dreht sich als Ganzes, jeder Ring in seinem Tempo (Bewegung unten in 'spur') */
  const RING = [[0, 15], [15, 27], [27, 42], [42, 64], [64, 92], [92, 999]];
  const off = `(it)=>{const u=Math.min(1,Math.max(0,(it-3.5)/3.1));return u*u*(3-2*u)}`;
  /* Wasser beim Ruhezustand: Höhe = Grund + Trichter * o -> y-Größe folgt der Öffnung */
  RING.forEach(([a, b], n) => add('meer' + n, { wasser: 1, i: 0, tausch: MEER, den: 2, quad: 60, box: [-124, -124, 124, 124], nur: `(x,z)=>{const r=Math.hypot(x,z);return r>=${a ? a - 1.5 : 0}&&r<${b + 1.5}}`, pose: FERTIG }, [{ licht: false, tol: .3, auf: 1, nur: ['intro', 'ruhe', 'monsterwelle'], spur: `(t,it,ev,k)=>{const o=(${off})(it),w=${[.9996, .714, .5712, .4284, .1428, 0][n]};const s=${n > 3 ? 1 : 'Math.max(.02,o)'};return{p:[0,${n > 3 ? `Math.sin(t*.8+${n})*.35+(1-o)*-4` : '-7*(1-o)*(1-s)'},0],r:[0,-(t-20)*w,0],s:[1,s,1],an:it>${(3.45 + (5 - n) * .05).toFixed(2)}?1:0}}` }]));
  add('see', { wasser: 1, i: 0, tausch: MEER, den: 2, quad: 90, pose: [2, 0.5, null] }, [{ licht: false, nur: ['intro'], tol: .1, spur: `(t,it)=>({p:[Math.sin(t*.5)*.4,Math.sin(t*.8)*.18,0],an:it<3.55?1:0})` }]);
  /* Riesenwelle: eine Wand aus Wasser, die über das Schiff rollt */
  add('welle', { wasser: 1, i: 0, tausch: MEER, den: 2, quad: 60, box: [-124, -124, 60, 124], nur: `(x,z)=>x>-122&&x<-6&&Math.abs(z)<112`, pose: [24, 99, { id: 'monsterwelle', k: 4.6, dur: 12 }] }, [{ licht: false, nur: ['monsterwelle'], tol: .3, spur: `(t,it,ev,k,f)=>{const g=q=>-330*(1-Math.pow(Math.min(1,q/6.5),.8))+Math.max(0,q-6.5)*62,c=(a,b,x)=>{x=Math.min(1,Math.max(0,(x-a)/(b-a)));return x*x*(3-2*x)},h=c(.2,3,k)*(1-c(9.6,11.4,k));return{p:[g(k)-g(4.6),-6*(1-h),0],s:[1,Math.max(.001,h),1],an:k>.3&&k<9.6?1:0}}` }]);
  /* Treibgut dreht mit dem Strudel */
  for (let g = 0; g < 5; g++) add('gut' + g, { i: 68, buendel: 1, ks: Array.from({ length: 42 }, (_, k) => k * 5 + g), den: 8, max: 8, natur: 1.05, pose: FERTIG }, [{ ganz: 1, licht: false, tol: .2, auf: 1, nur: ['intro', 'ruhe', 'monsterwelle'], spur: `(t,it)=>{const u=Math.min(1,Math.max(0,(it-4)/2.4));return{p:[0,Math.sin(t*.8568+${g})*.6-(1-u)*9,0],r:[0,-(t-20)*.2856,0],an:u>.02?1:0}}` }]);
  /* Gischt an Armen, Kopf und Deck: jeder zweite Würfel, etwas größer */
  add('gischt', { i: 70, inst: 0, den: 4, seiten: false, pose: [6.6, 6.6, null] }, Array.from({ length: 84 }, (_, k) => ({ k: k * 5 + 1, licht: false, nur: ['intro', 'griff', 'monsterwelle'], tol: .3, gross: 1.5 })));
  add('splitter', { i: 10, inst: 0, den: 16, natur: 1.05, seiten: false, pose: [10.7, 10.7, null] }, Array.from({ length: 46 }, (_, k) => ({ k: k * 2, licht: false, nur: ['intro', 'griff'], tol: .25 })));
  const WARN = [22, 99, { id: 'griff', k: 2.4, dur: 10.5 }], AN = `(t,it,ev,k)=>{const a=Math.min(1,Math.max(0,(k-.35)/1.5)),z=k<2.85?1:0;return{fest:1,p:[0,.02,0],s:[1,1,1],an:a>0&&z?1:0}}`;
  add('schatten', { i: 11, buendel: 1, relativ: 2, den: 4, pose: WARN }, [{ ganz: 1, licht: false, nur: ['griff'], spur: AN }]); add('rand', { i: 12, buendel: 1, relativ: 2, den: 8, pose: WARN }, [{ ganz: 1, licht: false, nur: ['griff'], spur: AN }]);
  /* weites Meer nur im Intro, Regen: Streifen, die sich nach 84 Blöcken wiederholen */
  // vier Streifen statt einer Fläche mit Loch: ein durchsichtiges Loch würde den Himmel verdecken
  ['x<-120', 'x>120', 'Math.abs(x)<120&&z<-120', 'Math.abs(x)<120&&z>120'].forEach((w, n) => add('weit' + n, { wasser: 1, i: 1, tausch: MEER, den: .5, quad: 2, flach: -4.5, box: [-300, -300, 300, 300], nur: `(x,z)=>${w}`, nebel: [40, 30, 90], pose: FERTIG }, [{ licht: false, nur: ['intro'], spur: `(t,it)=>({p:[0,-5,0]})` }]));
  let z = 5; const rnd = () => (z = (z * 16807) % 2147483647) / 2147483647, regen = n => { const L = []; for (let i = 0; i < n; i++) { const x = (rnd() - .5) * 150, y = rnd() * 84, d = (rnd() - .5) * 150, h = 1.4 + rnd() * 1.6, c = ['#5f8fa3', '#7fb0c2', '#4d7a90'][i % 3]; for (const k of [0, 1]) L.push([x, y + k * 84, d, x + .06, y + k * 84 + h, d + .06, c, 'swne']); } return L; };
  for (let g = 0; g < 3; g++) add('regen' + g, { quader: regen(110) }, [{ i: 0, licht: false, nur: ['intro', 'ruhe'], tol: .3, spur: `(t,it)=>{const k=((t*1.0+${g}/3)%1)*84;return{fest:1,p:[-10+k*.26,-22+84-84+(84-k)-42,0],r:[0,0,-.255],an:it>3.8+${g}*.5?1:0}}` }]);
  /* Blitze */
  add('blitz', { i: 71, buendel: 1, den: 2, max: 8, pose: [8.2, 8.2, null], um: [-53, 60, -120] }, [{ ganz: 1, licht: false, nur: ['intro'], spur: `(t,it)=>({p:[-53,60,-120],an:it>8.1&&it<8.55?1:0})` }]);
  return { key: 'kra', schleife: 44, modelle: M, teile: T, himmel: { rad: 124, pose: FERTIG, zusatz: `if(d.y<.0){float q=clamp(-d.y*7.,0.,1.);vec2 w=floor(vec2(atan(d.z,d.x)*90.,d.y*180.));float n=n2(w*vec2(.35,1.));c=mix(vec3(.012,.05,.062),vec3(.006,.03,.042),q)*(.72+.55*n);c+=vec3(.05,.09,.1)*step(.9,n)*(1.-q)*uS.z;}` },
    bloecke: { eigen: { kelp: 'pale_hanging_moss', 'raw_gold_block|slab': 'bamboo_slab', 'gold_block|slab': 'bamboo_slab', 'red_concrete|slab': 'red_nether_brick_slab' }, liste: [{ i: 2 }, { i: 8, um: [-7, 0, 24] }, { i: 9, um: [-3, 0, -24] }] } };
};
