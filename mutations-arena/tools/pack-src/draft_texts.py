"""Prüft die Kartentexte des Draft-Fensters: Jede Mutation muss in zwei Zeilen normaler Schrift passen, Kurzfassungen
dürfen keine Zahlen enthalten, die nicht in der vollen Beschreibung stehen.
Aufruf: python3 -I tools/pack-src/draft_texts.py <docs/MUTATIONEN.md> <draft-texts.txt> <pack-glyphs.json>"""
import json
import re
import sys


def mutations(path):
    out = {}
    for l in open(path, encoding='utf-8'):
        if l.startswith('| **'):
            c = [x.strip() for x in l.strip().strip('|').split('|')]
            out[c[0].strip('*')] = (c[2], c[-2])
    return out


def short_texts(path):
    return dict(l.rstrip('\n').split('|', 1) for l in open(path, encoding='utf-8') if l.strip() and l[0] != '#')


def wrap(text, limit, width):
    """Wie PackDraftMenu.wrap: an Leerzeichen umbrechen, Zahl und Einheit bleiben zusammen."""
    lines, cur = [], ''
    for w in re.sub(r'(?<=\d) (?=(%|s)(\W|$))', '\u00a0', text).split(' '):
        n = (cur + ' ' + w).strip()
        if cur and width(n.replace('\u00a0', ' ')) > limit:
            lines.append(cur)
            cur = w
        else:
            cur = n
    return lines + [cur]


def main(docs, short, table):
    t = json.load(open(table, encoding='utf-8'))
    wd, limit = t['lines']['draft_t0_0']['width'], t['layout']['draft_text_w']
    width = lambda s: sum(wd[c] for c in s)
    muts, kurz, bad = mutations(docs), short_texts(short), []
    for n in kurz:
        if n not in muts:
            bad.append('Kurztext ohne Mutation: ' + n)
    for n, (_, full) in muts.items():
        s = kurz.get(n, full)
        miss = {c for c in n + s if c not in wd}
        if miss:
            bad.append('%s: Zeichen fehlen %s' % (n, miss))
            continue
        k = len(wrap(s, limit, width))
        if k > 2:
            bad.append('%s: %d Zeilen' % (n, k))
        if n in kurz:
            num = lambda x: set(re.findall(r'\d+(?:,\d+)?', x))
            extra = num(s.replace('1×', '')) - num(full)
            if extra:
                bad.append('%s: Zahlen nicht in der Beschreibung %s' % (n, extra))
    print('\n'.join(bad) or 'Draft-Texte OK (%d Mutationen, %d Kurzfassungen)' % (len(muts), len(kurz)))
    return 1 if bad else 0


if __name__ == '__main__':
    sys.exit(main(*sys.argv[1:4]))
