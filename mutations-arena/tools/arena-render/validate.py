#!/usr/bin/env python3
"""Prüft Blockzustände gegen die Blockstate-Dateien des Clients (Name + bekannte Eigenschaften)."""
import json
import os
import sys

# Eigenschaften, die in den Blockstate-Dateien oft nicht vorkommen (beeinflussen das Modell nicht)
EXTRA = {"waterlogged": {"true", "false"}, "persistent": {"true", "false"}, "distance": set(map(str, range(1, 8))),
         "powered": {"true", "false"}, "level": set(map(str, range(16))), "age": set(map(str, range(26))),
         "drag": {"true", "false"}, "signal_fire": {"true", "false"}, "lit": {"true", "false"},
         "berries": {"true", "false"}, "snowy": {"true", "false"}, "hanging": {"true", "false"},
         "stage": {"0", "1"}, "unstable": {"true", "false"}, "natural": {"true", "false"}}


def main():
    mc = os.path.join(sys.argv[1], "assets", "minecraft")
    bad = 0
    for line in open(sys.argv[2], encoding="utf-8"):
        s = line.strip()
        if not s:
            continue
        s2 = s[10:] if s.startswith("minecraft:") else s
        name, props = (s2.split("[", 1) + [""])[:2]
        props = dict(kv.split("=", 1) for kv in props.rstrip("]").split(",") if kv)
        p = os.path.join(mc, "blockstates", name + ".json")
        if name in ("air", "water", "lava", "bubble_column", "light"):
            continue
        if not os.path.isfile(p):
            print("UNBEKANNTER BLOCK:", s)
            bad += 1
            continue
        bs = json.load(open(p, encoding="utf-8"))
        allowed = {}
        if "variants" in bs:
            for key in bs["variants"]:
                for kv in filter(None, key.split(",")):
                    k, v = kv.split("=", 1)
                    allowed.setdefault(k, set()).add(v)
        else:
            def walk(w):
                if "OR" in w:
                    for x in w["OR"]:
                        walk(x)
                    return
                if "AND" in w:
                    for x in w["AND"]:
                        walk(x)
                    return
                for k, v in w.items():
                    allowed.setdefault(k, set()).update(str(v).split("|"))
            for part in bs["multipart"]:
                if "when" in part:
                    walk(part["when"])
        for k, v in props.items():
            ok = (k in allowed and v in allowed[k]) or (k in EXTRA and v in EXTRA[k])
            if k in ("north", "south", "east", "west", "up") and v in ("true", "false", "none", "low", "tall"):
                ok = ok or k in allowed or name.endswith(("_wall", "_fence", "_pane", "iron_bars", "vine", "lichen"))
            if not ok and (name.endswith("_banner") or name.endswith("_head") or name.endswith("_skull") or name.endswith("chest") or name in ("bell", "decorated_pot", "conduit")):
                ok = k in ("facing", "rotation", "attachment", "type", "waterlogged")
            if not ok:
                print("UNGÜLTIG:", s, "->", k, "=", v, "erlaubt:", sorted(allowed.get(k, [])))
                bad += 1
    print("Zustände geprüft, Probleme:", bad)


if __name__ == "__main__":
    main()
