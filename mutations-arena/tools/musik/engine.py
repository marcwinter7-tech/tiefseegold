"""Notenblock-Studio: mischt Lobby-Lieder ausschließlich aus echten Minecraft-Klängen (Notenblöcke + Clips).

Ein Lied liegt in songs/<id>.py und hat META (dict) und build(s). Zeiten sind Schläge (Viertel) ab 0, Tonhöhen
klingende Noten ("C4", "F#5", "Bb3") oder MIDI-Zahlen. Jedes Instrument hat wie im Spiel zwei Oktaven Umfang.

Vorhören/prüfen:  python3 -I tools/musik/engine.py <id> <ausgabe-ordner>
"""
import hashlib, importlib.util, json, os, re, subprocess, sys, urllib.request
import numpy as np

RATE = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
CACHE = os.environ.get('MUSIK_CACHE') or os.path.join(HERE, '..', '..', 'build', 'musik-cache')

# Name -> (Datei, klingender Grundton, Grundlautstärke, Hallanteil)
INST = {
    'harp': ('harp2', 66, .55, .22), 'pling': ('pling', 66, .34, .20), 'bass': ('bass', 42, .50, .04),
    'bassattack': ('bassattack', 42, .50, .04), 'guitar': ('guitar', 54, .60, .18), 'banjo': ('banjo', 66, .42, .14),
    'flute': ('flute', 78, .42, .30), 'bell': ('bell', 90, .60, .36), 'chime': ('icechime', 90, .62, .42),
    'xylophone': ('xylobone', 90, .62, .22), 'vibes': ('iron_xylophone', 66, .40, .28), 'bit': ('bit', 66, .50, .14),
    'didgeridoo': ('didgeridoo', 42, .46, .14), 'cowbell': ('cow_bell', 78, .22, .10),
    'trumpet': ('trumpet', 66, .44, .24), 'horn': ('trumpet_exposed', 66, .36, .26), 'trombone': ('trumpet_weathered', 54, .44, .22),
    'kick': ('bd', None, .80, .02), 'snare': ('snare', None, .40, .12), 'hat': ('hat', None, .30, .05),
}
PAN = {'harp': -.15, 'pling': .15, 'guitar': -.35, 'banjo': .35, 'flute': .2, 'bell': .3, 'chime': -.3, 'xylophone': .35,
       'vibes': .25, 'bit': -.2, 'cowbell': .4, 'trumpet': -.2, 'horn': .3, 'trombone': .15, 'snare': .06, 'hat': .3}
NAMES = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def midi(n):
    if not isinstance(n, str): return int(n)
    m = re.fullmatch(r'([A-G])([#b]*)(-?\d)', n)
    if not m: raise ValueError('Note? ' + n)
    return NAMES[m[1]] + m[2].count('#') - m[2].count('b') + 12 * (int(m[3]) + 1)


def name(m): return ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B'][m % 12] + str(m // 12 - 1)


_index, _raw = None, {}


def raw(rel):
    """Echter Clip aus den Minecraft-Assets, mono 44,1 kHz (Pfad ohne minecraft/sounds und .ogg)."""
    global _index
    if rel in _raw: return _raw[rel]
    os.makedirs(CACHE, exist_ok=True)
    if _index is None:
        ip = os.path.join(CACHE, 'index.json')
        if not os.path.exists(ip):
            v = json.load(open(os.environ['MC_VERSION_JSON']))
            urllib.request.urlretrieve(v['assetIndex']['url'], ip)
        _index = json.load(open(ip))['objects']
    key = 'minecraft/sounds/%s.ogg' % rel
    if key not in _index: raise ValueError('Clip gibt es nicht: ' + rel)
    h = _index[key]['hash']
    p = os.path.join(CACHE, 'objects', h[:2], h)
    if not os.path.exists(p):
        os.makedirs(os.path.dirname(p), exist_ok=True)
        tmp = p + '.%d' % os.getpid()
        urllib.request.urlretrieve('https://resources.download.minecraft.net/%s/%s' % (h[:2], h), tmp)
        assert hashlib.sha1(open(tmp, 'rb').read()).hexdigest() == h
        os.replace(tmp, p)
    d = subprocess.run(['ffmpeg', '-v', 'error', '-i', p, '-ac', '1', '-ar', str(RATE), '-f', 'f32le', '-'], check=True, capture_output=True).stdout
    _raw[rel] = np.frombuffer(d, np.float32).astype(np.float64)
    return _raw[rel]


def resample(x, ratio):
    if abs(ratio - 1) < 1e-6: return x
    if ratio > 1:  # Tiefpass gegen Spiegelfrequenzen
        F = np.fft.rfft(x, len(x) * 2); f = np.fft.rfftfreq(len(x) * 2)
        F *= np.clip((.5 / ratio - f) / .02 + 1, 0, 1); x = np.fft.irfft(F)[:len(x)]
    t = np.arange(int(len(x) / ratio)) * ratio; i = np.minimum(t.astype(int), len(x) - 1); u = t - i
    g = lambda k: x[np.clip(i + k, 0, len(x) - 1)]
    a, b, c, d = g(-1), g(0), g(1), g(2)
    return b + .5 * u * (c - a + u * (2 * a - 5 * b + 4 * c - d + u * (3 * (b - c) + d - a)))


class Song:
    def __init__(self, bpm, swing=.5, seed=1, human=.006, reverb=1.0, room=1.8):
        """swing: Lage der zweiten Achtel im Schlag (.5 gerade, .62–.67 Jazz). human: Zeitstreuung in s."""
        self.bpm, self.swing, self.human, self.reverb, self.room = bpm, swing, human, reverb, room
        self.r = np.random.RandomState(seed)
        self.ev, self.sections, self.tempo, self.gains, self.pans = [], [], [(0, bpm)], {}, {}

    # ---- Zeit
    def tempo_at(self, beat, bpm): self.tempo.append((beat, bpm)); self.tempo.sort()

    def sec(self, beat, swing=True):
        if swing and self.swing != .5:
            b = np.floor(beat); f = beat - b
            beat = b + (f / .5 * self.swing if f < .5 else self.swing + (f - .5) / .5 * (1 - self.swing))
        t = 0
        for i, (b0, q) in enumerate(self.tempo):
            b1 = self.tempo[i + 1][0] if i + 1 < len(self.tempo) else 1e9
            if beat <= b0: break
            t += (min(beat, b1) - b0) * 60 / q
        return t

    # ---- Noten
    def note(self, inst, beat, pitch=None, vel=.8, dur=None, pan=None, echo=0, swing=True):
        """dur in Schlägen dämpft den Ton (sonst klingt er aus); echo 0..1 = punktiertes Echo."""
        if pitch is not None:
            m = midi(pitch); root = INST[inst][1]
            if root is None: pitch = m = None
            elif abs(m - root) > 12: raise ValueError('%s kann %s nicht (nur %s–%s), Schlag %s' % (inst, name(m), name(root - 12), name(root + 12), beat))
        else: m = None
        self.ev.append(dict(i=inst, b=float(beat), m=m, v=float(vel), d=dur, p=pan, e=echo, s=swing))

    def chord(self, inst, beat, notes, vel=.7, dur=None, strum=0, **k):
        """strum: Schläge Versatz zwischen den Tönen (Gitarrenschlag/Arpeggio)."""
        for i, n in enumerate(notes.split() if isinstance(notes, str) else notes): self.note(inst, beat + i * strum, n, vel, dur, **k)

    def line(self, inst, beat, text, vel=.8, legato=None, **k):
        """Melodie als Text: 'C5:1 E5:.5 -:.5 G5:1.5! (C4,E4):2' – Ton:Dauer in Schlägen, - Pause, ! betont, ? leise.
        Gibt den Schlag am Ende zurück."""
        for tok in text.replace('|', ' ').split():
            acc = 1.0
            while tok[-1] in '!?': acc *= 1.2 if tok[-1] == '!' else .65; tok = tok[:-1]
            n, _, d = tok.partition(':'); d = float(d or 1)
            if n != '-':
                for q in n.strip('()').split(','): self.note(inst, beat, q, vel * acc, d * legato if legato else None, **k)
            beat += d
        return beat

    def drums(self, beat, bars, vel=.8, step=.25, **pat):
        """Schlagzeug: kick='x...x...', snare='....X...', hat='x.x.' – x normal, X betont, o Geisternote. Muster wiederholt sich je Takt."""
        for inst, p in pat.items():
            p = p.replace(' ', ''); L = len(p) * step
            for b in range(bars):
                for i, c in enumerate(p):
                    if c != '.': self.note(inst, beat + b * L + i * step, None, vel * {'x': .8, 'X': 1.0, 'o': .4}[c])

    def clip(self, rel, beat, vel=.5, semis=0, pan=0, dur=None, fade=0, hall=.2):
        """Beliebiger echter Minecraft-Clip, z. B. 'ambient/weather/rain1'. dur/fade in Schlägen."""
        self.ev.append(dict(i='clip', c=rel, b=float(beat), m=semis, v=float(vel), d=dur, p=pan, e=0, s=False, f=fade, h=hall))

    def roll(self, inst, beat, dur, pitch=None, v0=.2, v1=.8, step=.125, **k):
        n = int(round(dur / step))
        for i in range(n): self.note(inst, beat + i * step, pitch, v0 + (v1 - v0) * i / max(1, n - 1), swing=False, **k)

    def section(self, name, beat): self.sections.append((name, float(beat)))
    def gain(self, inst, g): self.gains[inst] = g
    def pan(self, inst, p): self.pans[inst] = p

    # ---- Mischen
    def render(self):
        end = max(self.sec(e['b']) for e in self.ev) + 5
        n = int(end * RATE); dry = np.zeros((2, n)); wet = np.zeros((2, n)); stems = {}
        cache = {}
        for e in self.ev:
            t = self.sec(e['b'], e['s']); v = e['v']
            if e['i'] == 'clip':
                x = resample(raw(e['c']), 2 ** (e['m'] / 12)); g, h = 1.0, e['h']; p = e['p']
            else:
                f, root, g, h = INST[e['i']]; g *= self.gains.get(e['i'], 1)
                key = (e['i'], e['m'])
                if key not in cache: cache[key] = resample(raw('note/' + f), 2 ** (((e['m'] or 0) - root) / 12) if root else 1)
                x = cache[key]; p = e['p'] if e['p'] is not None else self.pans.get(e['i'], PAN.get(e['i'], 0))
                t += self.r.normal(0, self.human) * (.4 if root is None else 1); v *= 1 + self.r.normal(0, .05)
            a = max(0, int(t * RATE)); x = x[:n - a].copy()
            if e['d']:
                q = int((self.sec(e['b'] + e['d'], e['s']) - self.sec(e['b'], e['s'])) * RATE); r = int(max(.025, (e.get('f') or 0) * 60 / self.bpm) * RATE)
                if q < len(x): x = x[:q + r]; k = min(r, len(x)); x[-k:] *= np.linspace(1, 0, k)
            if e.get('f'): k = min(len(x), int(e['f'] * 60 / self.bpm * RATE)); x[:k] *= np.linspace(0, 1, k)
            x *= g * v ** 1.4
            L, R = np.cos((p + 1) * np.pi / 4) * 1.414, np.sin((p + 1) * np.pi / 4) * 1.414
            for j in range(4 if e['e'] else 1):
                aa = a + int(j * .75 * 60 / self.bpm * RATE); q = x * e['e'] ** j if j else x
                if aa >= n: break
                q = q[:n - aa]; l, r_ = (L, R) if j % 2 == 0 else (R, L)
                dry[0, aa:aa + len(q)] += q * l; dry[1, aa:aa + len(q)] += q * r_
                wet[0, aa:aa + len(q)] += q * l * h; wet[1, aa:aa + len(q)] += q * r_ * h
            s = stems.setdefault(e['i'], np.zeros(int(end * 10) + 20)); i0 = a // 4410
            for w in range(0, len(x), 4410): s[i0 + w // 4410] += (x[w:w + 4410] ** 2).sum() / 4410
        out = dry
        if self.reverb:
            m = int(self.room * RATE); N = 1 << (n + m).bit_length()
            for c in (0, 1):
                ir = np.random.RandomState(40 + c).randn(m) * np.exp(-np.linspace(0, 6.5, m)); ir[:int(.012 * RATE)] = 0
                f = np.fft.rfftfreq(N, 1 / RATE); F = np.fft.rfft(ir, N) * (1 / (1 + (f / 5200) ** 2)) * np.clip(f / 220, 0, 1)
                out[c] += np.fft.irfft(np.fft.rfft(wet[c], N) * F, N)[:n] * self.reverb / np.sqrt((ir ** 2).sum())
        env = np.abs(out).max(0); last = np.where(env > env.max() * .002)[0][-1]; out = out[:, :min(n, last + RATE // 4)]
        out[:, -RATE // 3:] *= np.linspace(1, 0, RATE // 3)
        rms = lambda: np.sqrt((out ** 2).mean())
        out *= .115 / rms(); a = np.abs(out); k = .7  # weiche Begrenzung
        out = np.where(a > k, np.sign(out) * (k + (1 - k) * np.tanh((a - k) / (1 - k))), out) * .82  # Reserve: Vorbis schwingt etwas über
        self.stems = stems
        return out

    # ---- Prüfbericht
    def report(self, out):
        bar = 4; L = []
        L.append('Dauer %.1f s | Spitze %.2f | Lautheit %.3f | %d Noten' % (out.shape[1] / RATE, np.abs(out).max(), np.sqrt((out ** 2).mean()), len(self.ev)))
        secs = self.sections or [('alles', 0)]; endb = max(e['b'] for e in self.ev)
        for i, (nm, b) in enumerate(secs):
            b1 = secs[i + 1][1] if i + 1 < len(secs) else endb + 4; t0, t1 = self.sec(b), self.sec(b1)
            seg = out[:, int(t0 * RATE):int(t1 * RATE)]; tot = {k: v[int(t0 * 10):int(t1 * 10)].mean() ** .5 for k, v in self.stems.items() if t1 > t0}
            mx = max(tot.values() or [1]) or 1
            L.append('  %-14s %5.1f–%5.1f s laut %.3f | %s' % (nm[:14], t0, t1, np.sqrt((seg ** 2).mean()) if seg.size else 0,
                     ' '.join('%s %.0f' % (k, 20 * np.log10(v / mx)) for k, v in sorted(tot.items(), key=lambda a: -a[1]) if v > mx * .01)))
        bars = {}
        for e in self.ev: bars.setdefault(int(e['b'] // bar), set()).add((e['i'], round(e['b'] % bar, 2), e['m']))
        u = len({frozenset(v) for v in bars.values()}); L.append('  verschiedene Takte: %d von %d' % (u, len(bars)))
        ton = [e for e in self.ev if e['m'] is not None and e['i'] != 'clip']; clash = {}
        by = {}
        for e in ton: by.setdefault(round(e['b'], 2), []).append(e)
        for b, es in by.items():
            for x in range(len(es)):
                for y in range(x):
                    d = abs(es[x]['m'] - es[y]['m'])
                    if d in (1, 13) and min(es[x]['v'], es[y]['v']) > .25: clash.setdefault('%s/%s' % (name(min(es[x]['m'], es[y]['m'])), name(max(es[x]['m'], es[y]['m']))), []).append((b, es[y]['i'] + '+' + es[x]['i']))
        L.append('  Halbton-Reibungen gleichzeitig (maj7/Blue Notes gewollt? sonst beheben): %s' % ({k: (len(v), v[:3]) for k, v in clash.items()} or 'keine'))
        return '\n'.join(L)


def load(id):
    sp = importlib.util.spec_from_file_location('song_' + id.replace('-', '_'), os.path.join(HERE, 'songs', id + '.py'))
    m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m); return m


def make(id, path):
    """Rendert das Lied nach path (.ogg). Rückgabe: (META, Länge in ms, Bericht)."""
    m = load(id); s = Song(**m.META['song']); m.build(s); out = s.render()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact',
                    '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', '2', path], input=out.T.astype(np.float32).tobytes(), check=True)
    return m.META, int(out.shape[1] * 1000 / RATE), s.report(out)


if __name__ == '__main__':
    d = sys.argv[2]; os.makedirs(d, exist_ok=True); print(make(sys.argv[1], os.path.join(d, sys.argv[1] + '.ogg'))[2])
    print(os.path.getsize(os.path.join(d, sys.argv[1] + '.ogg')) // 1024, 'KiB')
