'use strict';
{
const $ = i => document.getElementById(i), stage = $('stage'), gl = $('gl'), tt = $('tt'), cx = tt.getContext('2d'), calm = matchMedia('(prefers-reduced-motion:reduce)').matches;
const byId = Object.fromEntries(SCENES.map(s => [s.id, s]));
$('tabs').innerHTML = SCENES.map(s => `<button id="tab-${s.id}" data-s="${s.id}" aria-pressed="false" style="--c:${s.look[0]};background-image:url(${s.id}.jpg)"><span>${s.name}</span></button>`).join('');
/* text: { was, kampf, intro }, events: [{ id, name, knopf, text, dur, cam?, flash? }] */
$('list').innerHTML = SCENES.map(s => `<section class="arena" style="--c:${s.look[0]};--t:${s.look[1]}"><div class="pics"><div class="pic" role="img" aria-label="Blick auf die Arena ${s.name}" style="background-image:url(${s.id}.jpg)"></div>${s.events.map(v => `<button class="shot" data-s="${s.id}" data-e="${v.id}" style="background-image:url(${s.id}-${v.id}.jpg)"><span>${v.name} abspielen</span></button>`).join('')}</div><div class="txt"><h2>${s.name}</h2><p>${s.text.was}</p><div><h3>So kämpft man dort</h3><p>${s.text.kampf}</p></div>${s.events.map(v => `<div><h3>${v.name}</h3><p>${v.text}</p></div>`).join('')}<div><h3>Das Intro</h3><p>${s.text.intro}</p></div><button data-s="${s.id}">Intro von ${s.name} ansehen</button></div></section>`).join('');


let shows = 0, R, post, cur = null, t0 = 0, it = 0, T = 0, last = 0, built = {}, vis = true, dpr = Math.min(devicePixelRatio || 1, 1.75), slow = 0, frames = 0, ev = null;   // ev: { d: Event, k: Sekunden seit Beginn }
const cam = new THREE.PerspectiveCamera(60, 1, .2, 1400), orb = { az: .5, el: .3, r: 60, va: 0 };
const v3 = a => new THREE.Vector3(...a);
function size() { const w = stage.clientWidth, h = stage.clientHeight; R.setPixelRatio(1); R.setSize(Math.round(w * dpr), Math.round(h * dpr), false); post.size(Math.round(w * dpr), Math.round(h * dpr)); cam.aspect = w / h; const d = Math.min(devicePixelRatio || 1, 2); tt.width = w * d; tt.height = h * d; }
/* Kamerafahrt: Catmull-Rom durch die Stützpunkte */
function path(s, t) {
  const k = s.cam; let i = 0; while (i < k.length - 2 && t > k[i + 1][0]) i++;
  const a = k[Math.max(0, i - 1)], b = k[i], c = k[i + 1], d = k[Math.min(k.length - 1, i + 2)], u = clamp((t - b[0]) / (c[0] - b[0])), dt = c[0] - b[0];
  const f = (g) => { const p0 = g(a), p1 = g(b), p2 = g(c), p3 = g(d), m1 = b === a ? 0 : (p2 - p0) / (c[0] - a[0]) * dt, m2 = c === d ? 0 : (p3 - p1) / (d[0] - b[0]) * dt, u2 = u * u, u3 = u2 * u; return (2 * u3 - 3 * u2 + 1) * p1 + (u3 - 2 * u2 + u) * m1 + (-2 * u3 + 3 * u2) * p2 + (u3 - u2) * m2; };
  return { roll: k[0].length > 4 ? f(q => q[4] || 0) : 0, p: [0, 1, 2].map(j => f(q => q[1][j])), l: [0, 1, 2].map(j => f(q => q[2][j])), f: f(q => q[3]) };
}
function env(s) { const e = s.env; U.uSunDir.value.set(...e.sun).normalize(); U.uSunCol.value.set(...e.sunCol); U.uSkyCol.value.set(...e.sky); U.uFogA.value.set(...e.fogA); U.uFogB.value.set(...e.fogB); U.uFog.value.set(...e.fog); U.uBlock.value = 1; }
function build(s) { if (built[s.id]) return; for (const k in built) { built[k].scene.traverse(o => { if (o.geometry) o.geometry.dispose(); if (o.material) o.material.dispose(); }); delete built[k]; } const sc = new THREE.Scene(), root = new THREE.Group(); const sky = skyMesh(s.sky); sc.add(sky, root); env(s); const a = s.build(root); a.sky = sky.u; built[s.id] = { scene: sc, a, sky }; }
function toOrbit(s) { orb.from = null; const e = path(s, s.dur), o = s.orbit, d = v3(e.p).sub(v3(o.c)); orb.r = d.length(); orb.az = Math.atan2(d.x, d.z); orb.el = Math.asin(d.y / orb.r); orb.look = v3(e.l); orb.f = e.f; orb.k = 0; orb.dir = 1; }
/* Vom Ende einer Event-Kamera weich zurück in die Drehansicht */
function backToOrbit(s) { const o = s.orbit, d = cam.position.clone().sub(v3(o.c)); orb.r = clamp(d.length(), o.r[0], o.r[1]); orb.az = Math.atan2(d.x, d.z); orb.el = Math.asin(clamp(d.y / Math.max(.1, d.length()), -1, 1)); orb.look = cam.position.clone().add(cam.getWorldDirection(new THREE.Vector3()).multiplyScalar(d.length())); orb.f = path(s, s.dur).f; orb.k = 0; orb.dir = 1; orb.from = cam.position.clone(); orb.fov = cam.fov; orb.b = 0; }
function endEvent() { if (!ev) return; ev = null; backToOrbit(cur); buttons(); }
function startEvent(eid) { const d = cur.events.find(q => q.id === eid); if (!d) return; it = Math.max(it, cur.dur + 5); if (cam.position.lengthSq() < 1) toOrbit(cur); ev = { d, k: 0, from: cam.position.clone(), dir: cam.getWorldDirection(new THREE.Vector3()), fov: cam.fov }; Snd.event(cur.id, eid); buttons(); }
function buttons() { $('evs').innerHTML = !cur ? '' : cur.events.map(v => `<button class="q" data-ev="${v.id}" aria-pressed="${!!ev && ev.d.id === v.id}">${v.knopf || v.name}</button>`).join(''); }
function show(id, intro, scroll, eid) {
  const s = byId[id]; for (const b of $('tabs').children) b.setAttribute('aria-pressed', b.dataset.s === id); document.documentElement.style.setProperty('--a', byId[id].look[0]);
  stage.style.backgroundImage = `url(${id}.jpg)`; if (scroll) stage.scrollIntoView({ block: 'start' });
  if (!R) return; $('wait').textContent = 'Arena wird gebaut …'; if (!built[id]) $('wait').classList.remove('off');
  cur = null; ev = null; Snd.stop(.3); const n = ++shows, pre = Promise.race([Snd.preload(id), new Promise(ok => setTimeout(ok, 2500))]);
  setTimeout(async () => { build(s); if (Snd.live) await pre; if (n !== shows) return; cur = s; toOrbit(s); it = intro && !calm && !eid ? 0 : s.dur + 5; last = 0; buttons(); if (it < s.dur) { draw(0); R.getContext().finish(); Snd.intro(id, 0); } else if (eid) { draw(0); startEvent(eid); } $('wait').classList.add('off'); }, 60);
}
function frame(now) {
  requestAnimationFrame(frame); if (!cur || !vis) { last = 0; return; }
  const dt = last ? Math.min(.05, (now - last) / 1000) : 0; if (last) { slow += now - last; if (++frames === 40) { if (slow / 40 > 34 && dpr > .7) { dpr *= .8; size(); } slow = frames = 0; } } last = now;
  { const a = it < cur.dur ? Snd.clock(cur.id) : null; if (a !== null && a >= 0) it = Math.max(it, a); else it += dt; if (it >= cur.dur) Snd.ambient(cur.id, 2.5); if (ev) { const q = Snd.evClock(cur.id, ev.d.id); if (q !== null && q >= 0) ev.k = Math.max(ev.k, q); else ev.k += dt; if (ev.k >= ev.d.dur) endEvent(); } } T += dt * (calm ? .25 : 1); draw(dt);
}
function draw(dt) {
  const s = cur, b = built[s.id], playing = it < s.dur, E = !playing && ev ? ev : null; env(s); lightsOff(); U.uTime.value = T;
  stage.classList.toggle('play', playing); $('play').textContent = playing ? 'Überspringen' : 'Intro abspielen';
  b.a.tick(T, it, E ? { id: E.d.id, k: E.k, dur: E.d.dur } : null);
  const wide = cam.aspect < 1.2 ? 1 + (1.2 - cam.aspect) * .55 : 1;
  const shake = (fl, t, dec) => { let sh = 0; for (const [q, d] of fl || []) sh = Math.max(sh, t > q ? d * 2 * Math.exp(-(t - q) * dec) : 0); if (s.shake) sh = Math.max(sh, s.shake(playing ? it : -1, E && E.d.id, E ? E.k : 0) || 0); if (!calm && sh > .002) { cam.position.x += Math.sin(T * 47) * sh * .5; cam.position.y += Math.sin(T * 61 + 1) * sh * .5; } };
  if (playing) { const k = path(s, it); cam.position.set(...k.p); shake(s.flash, it, 2.2); cam.up.set(Math.sin(k.roll || 0), Math.cos(k.roll || 0), 0); cam.lookAt(...k.l); cam.up.set(0, 1, 0); cam.fov = Math.min(100, k.f * wide); }
  else if (E && E.d.cam) { const k = path(E.d, E.k), u = sstep(0, 1.1, E.k), p = v3(k.p), l = v3(k.l); if (u < 1) { l.lerp(E.from.clone().add(E.dir.clone().multiplyScalar(p.distanceTo(l))), 1 - u); p.lerp(E.from, 1 - u); } cam.position.copy(p); shake(E.d.flash, E.k, 2.2); cam.up.set(Math.sin(k.roll || 0), Math.cos(k.roll || 0), 0); cam.lookAt(l); cam.up.set(0, 1, 0); cam.fov = mixn(E.fov, Math.min(100, k.f * wide), u); }
  else { const o = s.orbit; orb.k = Math.min(1, orb.k + dt * .5); if (!drag && !calm) orb.az += dt * .045 * orb.dir * orb.k; if (o.az[1] - o.az[0] < 6) { if (orb.az > o.az[1]) { orb.az = o.az[1]; orb.dir = -1; } if (orb.az < o.az[0]) { orb.az = o.az[0]; orb.dir = 1; } } orb.el = clamp(orb.el, ...o.el); const r = orb.r, look = orb.look.clone().lerp(v3(o.c), orb.k); cam.position.set(o.c[0] + Math.sin(orb.az) * Math.cos(orb.el) * r, o.c[1] + Math.sin(orb.el) * r, o.c[2] + Math.cos(orb.az) * Math.cos(orb.el) * r); if (orb.from) { orb.b = Math.min(1, orb.b + dt / 1.4); const u = sstep(0, 1, orb.b); cam.position.lerp(orb.from, 1 - u); if (u >= 1) orb.from = null; } if (E) shake(E.d.flash, E.k, 2.2); cam.lookAt(look); cam.fov = mixn(Math.min(95, orb.f * wide), orb.fov || 60, orb.from ? 1 - sstep(0, 1, orb.b) : 0); }
  cam.updateProjectionMatrix(); cam.updateMatrixWorld(); b.sky.u.uInv.value.copy(cam.matrixWorld).multiply(cam.projectionMatrixInverse);
  const f = post.fin.uniforms; f.exp0.value = s.env.exp; f.bl.value = s.env.bloom; f.dim.value = playing ? sstep(0, .9, it) : 1; f.flash.value = 0; f.ca.value = s.env.ca || 0; f.gl.value = 0; const fl = playing ? s.flash : E ? E.d.flash || [] : [], ft = playing ? it : E ? E.k : 0; if (b.a.post) b.a.post(f, T, it, E); if (!calm) for (const [t, a, c] of fl) if (ft > t - .06) { f.flash.value = Math.max(f.flash.value, a * sstep(t - .06, t, ft) * Math.exp(-Math.max(0, ft - t) * 3.4)); f.fcol.value.set(...c); }
  post.render(b.scene, cam); title(s);
}
/* Schriftzug: jedes Pixel ein Würfel mit eigener Flugbahn */
function title(s) {
  const W = tt.width, H = tt.height, t = it - s.titleAt, end = s.dur - s.titleAt; cx.clearRect(0, 0, W, H); if (t < 0 || t > end) return;
  const m = TITLES[s.id], cols = m[0].length, rows = m.length, px = Math.max(1, Math.floor(Math.min(W * .84 / cols, H * .125 / rows))), x0 = Math.round((W - cols * px) / 2), y0 = Math.round(H * (s.titleY || .31) - rows * px / 2), out = 1 - sstep(end - .9, end - .1, t);
  const c0 = new THREE.Color(s.col[0]), c1 = new THREE.Color(s.col[1]); cx.globalAlpha = out;
  const e3 = u => 1 - (1 - u) ** 3;
  for (const pass of [0, 1]) for (let y = 0; y < rows; y++) { const c = c0.clone().lerp(c1, y / (rows - 1)), face = '#' + c.getHexString(), side = '#' + c1.clone().multiplyScalar(.28).getHexString(); for (let x = 0; x < cols; x++) { if (m[y][x] !== '#') continue; const r = hash(x, y, 7), q = hash(x, y, 3); let dx, dy, a, col;
    ({ dx = 0, dy = 0, a = 1, col = face } = s.title({ x, y, t, r, q, cols, rows, px, W, H, face, e3 }));
    if (a <= 0) continue; cx.globalAlpha = out * a; const X = Math.round(x0 + x * px + dx), Y = Math.round(y0 + y * px + dy);
    if (pass) { cx.fillStyle = col; cx.fillRect(X, Y, px, px); } else { const d = Math.max(1, Math.round(px * .7)); cx.fillStyle = side; cx.fillRect(X, Y + 1, px + (d >> 1), px + d); } } }
  const L = TITLES.label, lp = Math.max(1, Math.floor(px * .5)), lx = Math.round((W - L[0].length * lp) / 2), ly = y0 - Math.round(lp * 14), la = sstep(.7, 1.3, t); cx.globalAlpha = out * la; for (let y = 0; y < L.length; y++) for (let x = 0; x < L[0].length; x++) if (L[y][x] === '#') { cx.fillStyle = '#000a'; cx.fillRect(lx + x * lp + lp, ly + y * lp + lp, lp, lp); cx.fillStyle = '#fff'; cx.fillRect(lx + x * lp, ly + y * lp, lp, lp); }
  const lw = L[0].length * lp, g = Math.round(lw * .5 * la), yy = ly + Math.round(L.length * lp / 2); cx.fillStyle = s.col[1]; cx.fillRect(lx - lp * 5 - g, yy, g, lp); cx.fillRect(lx + lw + lp * 5, yy, g, lp); cx.globalAlpha = 1;
}
let drag = null; const pts = new Map();
gl.addEventListener('pointerdown', e => { pts.set(e.pointerId, e); if (cur && it < cur.dur) return; drag = [e.clientX, e.clientY]; gl.setPointerCapture(e.pointerId); });
gl.addEventListener('pointermove', e => { if (!pts.has(e.pointerId)) return; if (pts.size === 2 && cur) { const [a, b] = [...pts.values()], d0 = Math.hypot(a.clientX - b.clientX, a.clientY - b.clientY); pts.set(e.pointerId, e); const [c, d] = [...pts.values()], d1 = Math.hypot(c.clientX - d.clientX, c.clientY - d.clientY); orb.r = clamp(orb.r * d0 / Math.max(20, d1), ...cur.orbit.r); return; } pts.set(e.pointerId, e); if (!drag) return; orb.az -= (e.clientX - drag[0]) * .006; orb.el += (e.clientY - drag[1]) * .005; orb.k = 1; drag = [e.clientX, e.clientY]; });
for (const n of ['pointerup', 'pointercancel']) gl.addEventListener(n, e => { pts.delete(e.pointerId); drag = null; });
gl.addEventListener('wheel', e => { if (!cur || !e.ctrlKey) return; e.preventDefault(); orb.r = clamp(orb.r * (1 + e.deltaY * .004), ...cur.orbit.r); }, { passive: false });
$('play').addEventListener('click', () => { if (!cur) return; if (ev) { ev = null; buttons(); } if (it < cur.dur) { it = cur.dur; toOrbit(cur); Snd.skip(cur.id); } else { it = 0; toOrbit(cur); Snd.unlock().then(() => { if (cur && it < 1) { it = 0; Snd.intro(cur.id, 0); } label(); }); } });
if (!stage.requestFullscreen) $('full').hidden = true; $('full').addEventListener('click', () => (document.fullscreenElement ? document.exitFullscreen() : stage.requestFullscreen()).catch(() => { $('full').hidden = true; }));
$('evs').addEventListener('click', async e => { const b = e.target.closest('[data-ev]'); if (!b || !cur) return; if (ev && ev.d.id === b.dataset.ev) { Snd.evStop(.4); endEvent(); return; } const s = cur; await Snd.unlock(); if (cur === s) startEvent(b.dataset.ev); label(); });
document.addEventListener('click', e => { const b = e.target.closest('[data-s]'); if (b) { show(b.dataset.s, true, !b.closest('#tabs'), b.dataset.e); if (location.hash.slice(1) !== b.dataset.s) history.replaceState(null, '', '#' + b.dataset.s); } });
/* Browser erlauben Ton erst nach einem Tippen: dann beginnt das Intro mit Ton von vorn */
function label() { const b = $('snd'); b.hidden = !Snd.ok || !R; b.textContent = Snd.live ? 'Ton aus' : 'Mit Ton ansehen'; b.classList.toggle('q', Snd.live); $('play').classList.toggle('q', !Snd.live && Snd.ok); }
$('snd').addEventListener('click', async () => { if (Snd.live) { Snd.set(false); label(); return; } Snd.set(true); await Snd.unlock(); label(); if (!cur || !Snd.live) return; if (calm) { Snd.ambient(cur.id, 1); return; } const s = cur; $('wait').textContent = 'Ton wird geladen …'; $('wait').classList.remove('off'); await Promise.race([Snd.preload(s.id), new Promise(ok => setTimeout(ok, 4000))]); $('wait').classList.add('off'); if (cur !== s) return; it = 0; toOrbit(s); Snd.intro(s.id, 0); });
document.addEventListener('click', e => { if (e.target.closest('[data-s]')) Snd.unlock().then(label); }, true);
if (Snd.ctx) Snd.ctx.onstatechange = label; label();
const hush = () => Snd.quiet(document.hidden || !vis); document.addEventListener('visibilitychange', hush);
const io = new IntersectionObserver(e => { vis = e[0].isIntersecting; hush(); }); io.observe(stage);
const first = byId[location.hash.slice(1)] ? location.hash.slice(1) : SCENES[0].id;
try {
  const c = gl.getContext('webgl2', { antialias: false, powerPreference: 'high-performance' }); if (!c) throw 0;
  R = new THREE.WebGLRenderer({ canvas: gl, context: c }); R.autoClear = true; R.outputEncoding = THREE.LinearEncoding; post = new Post(R); label(); size(); const ro = new ResizeObserver(size); ro.observe(stage);
  const img = new Image(); img.onload = async () => { await SIGNREADY; loadTex(img); show(first, true); requestAnimationFrame(frame); }; img.src = 'tex.png';
} catch (e) { R = null; label(); $('wait').textContent = 'Dein Browser zeigt kein 3D. Die Bilder stehen weiter unten.'; stage.style.backgroundImage = `url(${first}.jpg)`; $('play').hidden = true; for (const b of $('tabs').children) b.setAttribute('aria-pressed', b.dataset.s === first); }
window.dev = { redraw() { draw(0); }, freeze(id, i, t, eid, k) { vis = false; const s = byId[id]; build(s); if (cur !== s) { cur = s; } buttons(); toOrbit(s); ev = null; it = i; T = t; last = 0; $('wait').classList.add('off'); if (eid) { it = s.dur + 20; orb.k = 1; draw(0); const d = s.events.find(q => q.id === eid); ev = { d, k: 0, from: cam.position.clone(), dir: cam.getWorldDirection(new THREE.Vector3()), fov: cam.fov }; for (let q = 0; q < k; q += .25) { ev.k = q; T = t - k + q; b1(); } ev.k = k; T = t; } else if (i > s.dur) orb.k = 0; draw(0); return R.info.render.triangles; }, orb, tris() { let n = 0; built[cur.id].scene.traverse(o => { if (o.geometry && o.geometry.index) n += o.geometry.index.count / 3 * (o.count || 1); }); return n; }, get it() { return it; }, get ev() { return ev && { id: ev.d.id, k: +ev.k.toFixed(2) }; } };
function b1() { env(cur); lightsOff(); built[cur.id].a.tick(T, it, { id: ev.d.id, k: ev.k, dur: ev.d.dur }); }
}
