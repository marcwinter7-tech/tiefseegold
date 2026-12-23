"""Deterministische Zip: sortierte Pfade, feste Zeitstempel (1980-01-01), feste Rechte, keine README/Quellen.
Ist pyoxipng da (OXIPNG=<Ordner> oder installiert), werden PNGs verlustfrei kleiner gerechnet (Zwischenspeicher: OXI_CACHE)."""
import hashlib
import os
import sys
import threading
import zipfile
from concurrent.futures import ThreadPoolExecutor

if os.environ.get('OXIPNG'):
    sys.path.append(os.environ['OXIPNG'])
try:
    import oxipng
except ImportError:
    oxipng = None

SKIP = {'README.md'}


def smaller(path):
    data = open(path, 'rb').read()
    if oxipng is None or not path.endswith('.png'):
        return data
    cache = os.environ.get('OXI_CACHE')
    hit = cache and os.path.join(cache, hashlib.sha1(data).hexdigest() + '.png')
    if hit and os.path.exists(hit):
        return open(hit, 'rb').read()
    out = min(data, oxipng.optimize_from_memory(data, level=2), key=len)
    if hit:
        os.makedirs(cache, exist_ok=True)
        neu = '%s.%d.%d' % (hit, os.getpid(), threading.get_ident())
        with open(neu, 'wb') as f:
            f.write(out)
        os.replace(neu, hit)
    return out


def main(src, dst):
    files = []
    for root, dirs, fs in os.walk(src):
        dirs.sort()
        for f in fs:
            p = os.path.join(root, f)
            rel = os.path.relpath(p, src).replace(os.sep, '/')
            if rel in SKIP or f.startswith('.'):
                continue
            files.append(rel)
    files.sort()
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    tmp = dst + '.tmp'
    with ThreadPoolExecutor(3) as ex:
        inhalt = dict(zip(files, ex.map(lambda rel: smaller(os.path.join(src, rel)), files)))
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for rel in files:
            zi = zipfile.ZipInfo(rel, date_time=(1980, 1, 1, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_STORED if rel.endswith('.ogg') else zipfile.ZIP_DEFLATED
            zi.external_attr = 0o644 << 16
            zi.create_system = 3
            z.writestr(zi, inhalt[rel])
    os.replace(tmp, dst)
    h = hashlib.sha1(open(dst, 'rb').read()).hexdigest()
    print('' if oxipng else 'Hinweis: pyoxipng fehlt, PNGs bleiben größer (pip install pyoxipng)')
    print('%s: %d Dateien, %.1f KiB, SHA-1 %s' % (dst, len(files), os.path.getsize(dst) / 1024, h))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
