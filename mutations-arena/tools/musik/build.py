"""Rendert alle Lobby-Lieder ins Resource Pack und schreibt src/main/resources/lobbymusik.json.
Aufruf: MUSIK_CACHE=<ordner> MC_VERSION_JSON=<version.json> python3 -I tools/musik/build.py [nur diese ids …]"""
import json, os, sys
from multiprocessing import Pool
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import engine

ROOT = os.path.join(engine.HERE, '..', '..')
OUT = os.path.join(ROOT, 'resourcepack', 'assets', 'mutationsarena', 'sounds', 'musik')
# Reihenfolge im Menü: erste Reihe ruhig und Jazz, zweite Reihe episch und Party
ORDER = ['regen-auf-kupfer', 'lagune', 'neonstrasse', 'mitternachtsbar', 'blue-creeper',
         'drachenthron', 'letzte-herzen', 'goldhaufen-funk', 'taverne', 'redstone-rag']


def one(id): return id, engine.make(id, os.path.join(OUT, id + '.ogg'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    jp = os.path.join(ROOT, 'src', 'main', 'resources', 'lobbymusik.json')
    old = {o['id']: o for o in json.load(open(jp, encoding='utf-8'))} if os.path.exists(jp) else {}
    with Pool(4) as pool:
        for id, (m, ms, rep) in pool.imap(one, sys.argv[1:] or ORDER):
            old[id] = dict(id=id, titel=m['titel'], stimmung=m['stimmung'], genre=m['genre'], icon=m['icon'], ms=ms)
            print('==', id, '\n' + rep)
    json.dump([old[i] for i in ORDER if i in old], open(jp, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    sp = os.path.join(ROOT, 'resourcepack', 'assets', 'mutationsarena', 'sounds.json')
    raw = open(sp, encoding='utf-8').read(); sj = json.loads(raw)
    for k in [k for k in sj if k.startswith('musik.')]: del sj[k]
    for i in ORDER:
        if i in old: sj['musik.' + i] = {'category': 'record', 'sounds': [{'name': 'mutationsarena:musik/' + i, 'stream': True}]}
    json.dump(sj, open(sp, 'w', encoding='utf-8'), ensure_ascii='\\u' in raw, indent=2 if raw.startswith('{\n  "') else 1)
