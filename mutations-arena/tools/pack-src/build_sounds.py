"""WAV (aus render-sounds.js) -> normalisierte .ogg (Vorbis, mono) + assets/mutationsarena/sounds.json.

Normalisierung: ein gemeinsamer Faktor für alle Sounds (die Lautstärke-Staffelung des Prototyps bleibt
erhalten, der lauteste Sound erreicht -1 dBFS), sehr leise Klicks werden auf mindestens -10 dBFS
angehoben, damit sie im Spiel hörbar sind. Stille am Ende wird abgeschnitten (mit kurzem Ausblenden).
Aufruf: python3 -I tools/pack-src/build_sounds.py <wav-ordner> <resourcepack-ordner>
"""
import array, json, os, struct, subprocess, sys, tempfile, wave

PEAK_MAX = 0.89   # -1 dBFS
PEAK_MIN = 0.316  # -10 dBFS


def read_float_wav(path):
    with open(path, 'rb') as f:
        data = f.read()
    rate = struct.unpack_from('<I', data, 24)[0]
    n = struct.unpack_from('<I', data, 40)[0] // 4
    return rate, array.array('f', data[44:44 + n * 4])


def main(wav_dir, pack_dir):
    names = sorted(f[:-4] for f in os.listdir(wav_dir) if f.endswith('.wav'))
    sounds = {n: read_float_wav(os.path.join(wav_dir, n + '.wav')) for n in names}
    loudest = max(max(abs(v) for v in s) for _, s in sounds.values())
    g_all = PEAK_MAX / loudest
    out_dir = os.path.join(pack_dir, 'assets', 'mutationsarena', 'sounds')
    os.makedirs(out_dir, exist_ok=True)
    sj = {}
    for n in names:
        rate, s = sounds[n]
        peak = max(abs(v) for v in s)
        g = g_all
        if peak * g < PEAK_MIN:
            g = PEAK_MIN / peak
        # Ende: letzte Stelle über -66 dB
        thr = 0.0005 / g
        end = len(s)
        while end > 1 and abs(s[end - 1]) < thr:
            end -= 1
        end = min(len(s), end + int(rate * 0.03))
        fade = int(rate * 0.03)
        pcm = array.array('h')
        for i in range(end):
            v = s[i] * g
            if i >= end - fade:
                v *= (end - i) / fade
            pcm.append(max(-32767, min(32767, int(round(v * 32767)))))
        with tempfile.TemporaryDirectory() as td:
            w = os.path.join(td, 'x.wav')
            with wave.open(w, 'wb') as wf:
                wf.setnchannels(1); wf.setsampwidth(2); wf.setframerate(rate); wf.writeframes(pcm.tobytes())
            rel = n.replace('.', '/')
            dst = os.path.join(out_dir, rel + '.ogg')
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y', '-i', w, '-ac', '1', '-ar', '44100',
                            '-c:a', 'libvorbis', '-q:a', '6', '-map_metadata', '-1', '-fflags', '+bitexact',
                            '-flags:a', '+bitexact', dst], check=True)
        sj[n] = {'sounds': [{'name': 'mutationsarena:' + rel, 'stream': False}]}
        print(f'{n:18s} {end / rate:5.2f} s  gain {g:6.2f}  peak {peak * g:.2f}')
    with open(os.path.join(pack_dir, 'assets', 'mutationsarena', 'sounds.json'), 'w', encoding='utf-8') as f:
        json.dump(sj, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
