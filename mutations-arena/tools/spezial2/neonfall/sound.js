'use strict';
/* Ton: je Arena ein Intro und eine Hintergrundschleife, nur aus Minecraft-Klängen gemischt */
const Snd = (() => {
  const AC = window.AudioContext || window.webkitAudioContext, buf = {}, LOOP = 24;
  let c = null, main, on = true, now = null, seq = 0;
  if (AC) try { c = new AC(); main = c.createGain(); main.connect(c.destination); if (navigator.audioSession) navigator.audioSession.type = 'playback'; } catch (e) { c = null; }
  const load = n => buf[n] || (buf[n] = fetch(n + '.mp3').then(r => { if (!r.ok) throw r.status; return r.arrayBuffer(); }).then(a => new Promise((ok, no) => c.decodeAudioData(a, ok, no))).catch(() => { delete buf[n]; return null; }));
  const fade = (p, d) => { if (!p) return; const t = c.currentTime; p.g.gain.cancelScheduledValues(t); p.g.gain.setValueAtTime(p.g.gain.value, t); p.g.gain.linearRampToValueAtTime(0, t + d); p.s.stop(t + d + .05); };
  const start = (b, vol, loop, off, fi) => { const s = c.createBufferSource(), g = c.createGain(), t = c.currentTime; s.buffer = b; if (loop) { s.loop = true; s.loopStart = .12; s.loopEnd = .12 + LOOP; off = .12; } g.gain.setValueAtTime(fi ? 0 : vol, t); if (fi) g.gain.linearRampToValueAtTime(vol, t + fi); s.connect(g); g.connect(main); s.start(t, off); return { s, g, t0: t - off }; };
  const stop = d => { if (now) { fade(now.a, d); fade(now.b, d); } now = null; seq++; };
  let fx = null, fseq = 0;
  const duck = v => { if (now && now.b) { const g = now.b.g.gain, t = c.currentTime; g.cancelScheduledValues(t); g.setValueAtTime(g.value, t); g.linearRampToValueAtTime(v, t + .5); } };
  const evStop = d => { fseq++; if (fx) { fade(fx.a, d); fx = null; duck(.8); } };
  return {
    /* Event-Ton über der leiser gestellten Schleife */
    evStop, async event(id, e) { evStop(.2); if (!this.live) return; const k = fseq, t0 = c.currentTime, b = await load(id + '-' + e); if (k !== fseq || !b) return; const off = c.currentTime - t0; if (off > b.duration) return; if (now && now.a) { fade(now.a, .3); now.a = null; } this.ambient(id, .5); fx = { id, e, a: start(b, 1, false, off, off > .1 ? .08 : 0) }; duck(.3); const f = fx; f.a.s.onended = () => { if (fx === f) { fx = null; duck(.8); } }; },
    evClock(id, e) { return fx && fx.id === id && fx.e === e && c.state === 'running' ? c.currentTime - fx.a.t0 - (c.outputLatency || c.baseLatency || 0) : null; },
    ok: !!c, get on() { return on; }, get live() { return !!c && on && c.state === 'running'; }, get state() { return now && { id: now.id, intro: !!now.a, loop: !!now.b }; }, ctx: c,
    preload(id) { return c ? Promise.all([load(id + '-intro'), load(id + '-loop')]) : Promise.resolve(); },
    unlock() { return c && on && c.state !== 'running' ? c.resume().catch(() => {}) : Promise.resolve(); },
    set(v) { on = v; if (!c) return; if (!v) stop(.25); },
    stop(d) { evStop(d); stop(d); },
    /* Intro ab Stelle it; danach blendet die Schleife ein */
    async intro(id, it) { stop(.15); if (!this.live) return; const k = seq, t0 = c.currentTime, b = await load(id + '-intro'); if (k !== seq || !b) return; const off = it + (c.currentTime - t0); if (off < b.duration) now = { id, a: start(b, 1, false, Math.max(0, off), off > .1 ? .08 : 0) }; load(id + '-loop'); },
    async ambient(id, fi) { if (!this.live || (now && now.id === id && now.b)) return; if (now && now.id !== id) stop(.3); if (now && now.wait) return; const p = now = now || { id }; p.wait = true; const k = seq, b = await load(id + '-loop'); if (k !== seq || !b) return; p.b = start(b, .8, true, 0, fi); },
    skip(id) { if (now && now.a) { fade(now.a, .5); now.a = null; } this.ambient(id, .8); },
    /* Uhr des Intros: das Bild folgt dem Ton */
    clock(id) { return now && now.id === id && now.a && c.state === 'running' ? c.currentTime - now.a.t0 - (c.outputLatency || c.baseLatency || 0) : null; },
    quiet(q) { if (c) main.gain.setTargetAtTime(q ? 0 : 1, c.currentTime, .12); }
  };
})();
