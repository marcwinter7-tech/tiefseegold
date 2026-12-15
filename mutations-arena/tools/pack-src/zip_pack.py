"""Deterministische Zip: sortierte Pfade, feste Zeitstempel (1980-01-01), feste Rechte, keine README/Quellen."""
import hashlib
import os
import sys
import zipfile

SKIP = {'README.md'}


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
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for rel in files:
            zi = zipfile.ZipInfo(rel, date_time=(1980, 1, 1, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_STORED if rel.endswith('.ogg') else zipfile.ZIP_DEFLATED
            zi.external_attr = 0o644 << 16
            zi.create_system = 3
            with open(os.path.join(src, rel), 'rb') as f:
                z.writestr(zi, f.read())
    os.replace(tmp, dst)
    h = hashlib.sha1(open(dst, 'rb').read()).hexdigest()
    print('%s: %d Dateien, %.1f KiB, SHA-1 %s' % (dst, len(files), os.path.getsize(dst) / 1024, h))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
