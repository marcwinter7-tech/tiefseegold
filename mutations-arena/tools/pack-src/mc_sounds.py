"""Mischt die Ablauf-Sounds (Runden-Start, Rundenende, Siegerehrung, Goldhaufen, Events) aus echten
Minecraft-Klängen (Notenblöcke, Glocke, Leuchtfeuer, Fanfare, Ziegenhorn …) – klingt nach Minecraft statt
nach Synthesizer. Vanilla-Sounds selbst werden nicht ersetzt; es entstehen nur eigene Dateien unter
assets/mutationsarena/sounds.

Aufruf: python3 -I tools/pack-src/mc_sounds.py <version.json des Clients> <cache-ordner> <resourcepack-ordner> [nur diese Namen …]
"""
import io
import json
import os
import subprocess
import sys
import urllib.request

import numpy as np

RATE = 44100


def st(semis):
    return 2 ** (semis / 12)


ARENA_ROOT = {'saeulenhalle': 0, 'schwebende_inseln': 3, 'lavagrube': -2, 'labyrinth': 1, 'eisfeld': 5,
              'unterwasser_dom': 2, 'pilzwald': -1, 'amethyst_hoehle': 4, 'netherfestung': -4,
              'kirschgarten': 6, 'tiefe_stadt': -6,
              'endinsel': -3, 'friedhof': -7, 'elderwald': 7,
              'pharaonengrab': 1, 'piratenbucht': 4, 'zwergenmine': -5, 'riesengarten': 9, 'uhrwerk': 2, 'einhornwiese': 11,
              'fallenkeller': -9}

# name -> [(vanilla-datei, verzögerung s, lautstärke, tonhöhe)], optional maximale Länge
RECIPES = {
    'start.whoosh': [('mob/breeze/wind_burst1', 0, 0.8, 0.7), ('block/beacon/power1', 0.05, 0.35, 1.4)],
    'start.vs': [('item/shield/block1', 0, 0.9, 0.8), ('random/anvil_land', 0.02, 0.3, 1.5), ('note/bd', 0, 0.8, 1.0)],
    'start.count.3': [('note/pling', 0, 1.0, st(0)), ('note/hat', 0, 0.5, 1.0)],
    'start.count.2': [('note/pling', 0, 1.0, st(0)), ('note/hat', 0, 0.5, 1.0)],
    'start.count.1': [('note/pling', 0, 1.0, st(0)), ('note/hat', 0, 0.5, 1.0)],
    'start.fight': [('note/pling', 0, 1.0, st(12)), ('note/pling', 0, 0.6, st(7)), ('note/bd', 0, 0.9, 1.0),
                    ('random/anvil_land', 0, 0.3, 1.8), ('event/raid/raidhorn_01', 0.03, 0.55, 1.25)],
    'end.freeze': [('block/beacon/deactivate', 0, 0.7, 1.2)],
    'end.win': [('ui/toast/challenge_complete', 0, 1.0, 1.0)],
    'end.lose': [('block/beacon/deactivate', 0, 0.8, 0.8), ('note/bass', 0.0, 0.8, st(-2)), ('note/bass', 0.25, 0.8, st(-4)),
                 ('note/bass', 0.5, 0.9, st(-7)), ('note/harp', 0.5, 0.4, st(-7))],
    'end.crack': [('random/break', 0, 0.9, 0.9)],
    'end.coin': [('random/orb', 0, 0.8, 1.2), ('note/pling', 0, 0.25, st(12))],
    'end.matchball': [('block/bell/bell_use01', 0, 0.9, 0.9), ('block/bell/bell_use01', 0.45, 0.8, 0.9)],
    'end.eliminated': [('block/bell/resonate', 0, 0.8, 0.6), ('mob/wither/death', 0, 0.3, 1.2)],
    'end.whoosh': [('mob/breeze/wind_burst2', 0, 0.6, 0.6)],
    'match.boom': [('random/explode4', 0, 0.7, 0.7), ('block/bell/resonate', 0, 0.6, 0.5)],
    'match.rise': [('portal/trigger', 0, 0.5, 1.6)],
    'match.anthem': [('ui/toast/challenge_complete', 0, 1.0, 1.0), ('random/levelup', 0.1, 0.5, 1.0),
                     ('fireworks/largeblast1', 0.7, 0.6, 1.0), ('fireworks/twinkle1', 1.3, 0.5, 1.0)],
    'match.place.3': [('note/bd', 0, 0.8, 1.0), ('note/bell', 0, 0.7, st(0))],
    'match.place.2': [('note/bd', 0, 0.8, 1.0), ('note/bell', 0, 0.7, st(4))],
    'match.place.1': [('note/bd', 0, 0.9, 1.0), ('note/bell', 0, 0.8, st(7)), ('note/bell', 0.12, 0.7, st(12))],
    'match.award': [('random/orb', 0, 0.6, 0.9), ('note/bell', 0.05, 0.6, st(7)), ('note/bell', 0.15, 0.5, st(12))],
    'match.row': [('random/click', 0, 0.5, 1.4)],
    'match.tick': [('note/hat', 0, 0.6, 1.0)],
    'gold.announce': [('block/bell/bell_use02', 0, 0.8, 1.5), ('note/bell', 0.1, 0.5, st(7)), ('note/bell', 0.25, 0.5, st(12))],
    'gold.count': [('note/pling', 0, 0.8, st(4))],
    'gold.count1': [('note/pling', 0, 0.9, st(9))],
    'gold.beam': [('block/beacon/activate', 0, 0.9, 1.6)],
    'gold.impact': [('random/anvil_land', 0, 0.6, 1.3), ('random/levelup', 0.05, 0.6, 1.2), ('random/explode1', 0, 0.25, 1.5)],
    'gold.shimmer': [('block/amethyst/shimmer', 0, 0.6, 1.4)],
    'gold.contested': [('note/bass', 0, 0.9, st(-5)), ('note/bass', 0, 0.9, st(-4))],
    'gold.steal': [('note/bass', 0, 0.8, st(-1)), ('note/bass', 0.15, 0.8, st(-5)), ('block/beacon/deactivate', 0, 0.4, 1.6)],
    'event.alarm': [('block/bell/bell_use01', 0, 0.8, 1.2), ('note/pling', 0.05, 0.5, st(0)), ('note/pling', 0.18, 0.5, st(5))],
    'event.laune': [('block/trial_spawner/ominous_activate', 0, 0.9, 1.0), ('block/bell/resonate', 0, 0.4, 0.8)],
    'event.tick': [('note/hat', 0, 0.7, 1.2)],
    'event.end': [('note/bell', 0, 0.5, st(0)), ('note/bell', 0.12, 0.5, st(-5))],
    'event.float': [('block/beacon/power1', 0, 0.6, 1.5), ('block/amethyst/shimmer', 0.2, 0.6, 1.2)],
    'event.drone': [('ambient/cave/cave13', 0, 0.8, 0.7)],
}
for k in range(5):
    RECIPES['gold.tick.%d' % k] = [('note/pling', 0, 0.6, st(k * 3 - 2))]
for a, semis in ARENA_ROOT.items():
    RECIPES['start.title.' + a] = [('block/beacon/activate', 0, 0.9, st(semis)), ('block/bell/resonate', 0.05, 0.45, st(semis)),
                                   ('note/bell', 0.0, 0.6, st(semis)), ('note/bell', 0.15, 0.5, st(semis + 4)),
                                   ('note/bell', 0.3, 0.5, st(semis + 7))]
# Verflucht und Secret (Draft)
RECIPES.update({
    'draft.charge.6': [('mob/vex/idle1', 0, 0.7, 0.6), ('block/respawn_anchor/charge1', 0.1, 0.8, 0.7), ('ambient/cave/cave13', 0, 0.35, 1.3)],
    'draft.curse': [('mob/wither/idle1', 0, 0.8, 0.7), ('block/sculk_shrieker/shriek1', 0.05, 0.45, 0.6),
                    ('mob/evocation_illager/prepare_summon', 0.1, 0.6, 0.8), ('note/bass', 0, 0.8, st(-10))],
    'draft.reveal.6': [('block/trial_spawner/ominous_activate', 0, 0.9, 0.8), ('mob/vex/idle1', 0.15, 0.5, 0.5),
                       ('note/bell', 0.1, 0.6, st(-6)), ('note/bell', 0.35, 0.55, st(-7))],
    'draft.pick.6': [('mob/wither/idle1', 0, 0.6, 1.1), ('note/bell', 0, 0.7, st(-6)), ('note/bell', 0.2, 0.7, st(-5)),
                     ('note/bell', 0.4, 0.8, st(-11)), ('block/trial_spawner/ominous_activate', 0.1, 0.5, 1.0)],
    'draft.charge.7': [('block/beacon/power1', 0, 0.8, 0.8), ('mob/warden/sonic_charge1', 0.1, 0.6, 1.2), ('block/amethyst/shimmer', 0.2, 0.7, 0.9)],
    'draft.secret.rise': [('mob/warden/sonic_charge1', 0, 0.9, 0.9), ('block/end_portal/eyeplace1', 0.1, 0.8, 0.8),
                          ('block/beacon/activate', 0.2, 0.7, 1.4), ('note/pling', 0.4, 0.5, st(12))],
    'draft.secret.dark': [('mob/warden/heartbeat_1', 0, 1.0, 0.9), ('mob/warden/heartbeat_1', 0.45, 1.0, 0.95),
                          ('ambient/cave/cave13', 0, 0.4, 0.8), ('mob/warden/heartbeat_1', 0.85, 1.0, 1.0)],
    'draft.secret.boom': [('mob/warden/sonic_boom1', 0, 0.9, 0.9), ('item/trident/thunder1', 0, 0.8, 1.0),
                          ('ui/toast/challenge_complete', 0.15, 1.0, 1.0), ('event/raid/raidhorn_01', 0.2, 0.55, 1.4),
                          ('block/end_portal/endportal', 0.1, 0.45, 1.2), ('block/amethyst/shimmer', 0.2, 0.8, 1.2),
                          ('note/pling', 0.3, 0.6, st(12)), ('note/pling', 0.45, 0.6, st(16)), ('note/pling', 0.6, 0.7, st(19)),
                          ('note/pling', 0.75, 0.8, st(24))],
    # große Animationen (Artefakt „Draft-Animationen ingame“)
    'draft.secret.heart': [('mob/warden/heartbeat_1', 0, 1.0, 0.85), ('note/bd', 0, 0.5, 0.5), ('note/bd', 0.2, 0.4, 0.45)],
    'draft.secret.drone': [('portal/portal', 0, 0.5, 0.5), ('block/beacon/ambient', 0, 0.6, 0.5), ('ambient/cave/cave13', 1.0, 0.4, 0.7),
                           ('portal/portal', 3.5, 0.6, 0.6), ('block/beacon/ambient', 4.0, 0.7, 0.6), ('mob/warden/sonic_charge1', 6.3, 0.6, 0.7)],
    'draft.secret.suck': [('mob/warden/sonic_charge2', 0, 0.9, 1.2), ('portal/trigger', 0, 0.5, 2.0)],
    'draft.secret.choir': [('synth:choir', 0, 1.0, 1.0), ('block/beacon/activate', 0, 0.35, 1.5), ('block/amethyst/shimmer', 0.3, 0.4, 1.4),
                           ('note/bell', 0.5, 0.25, st(12)), ('note/bell', 1.6, 0.25, st(17)), ('note/bell', 2.7, 0.25, st(19)), ('note/bell', 3.8, 0.3, st(24))],
    'draft.myth.drum': [('note/bd', 0, 1.0, 0.5), ('random/explode1', 0, 0.22, 1.7), ('block/campfire/crackle1', 0.02, 0.4, 1.0), ('note/bd', 0, 0.6, 0.7)],
    'draft.myth.rumble': [('ambient/weather/thunder1', 0, 0.5, 0.5), ('fire/fire', 0, 0.6, 0.6), ('mob/blaze/breathe1', 1.0, 0.5, 0.5),
                          ('fire/fire', 1.5, 0.8, 0.7), ('mob/blaze/breathe2', 2.5, 0.6, 0.6), ('ambient/weather/thunder2', 2.8, 0.5, 0.6)],
    'draft.myth.eclipse': [('block/bell/resonate', 0, 0.9, 0.55), ('block/beacon/deactivate', 0, 0.7, 0.5), ('mob/warden/sonic_charge1', 0.1, 0.6, 0.7)],
    'draft.myth.whistle': [('item/elytra/elytra_loop', 0, 0.9, 2.0), ('mob/ghast/fireball4', 0.55, 0.7, 0.6), ('fire/ignite', 0.2, 0.6, 0.6)],
    'lobby.jumpscare': [('mob/ghast/scream5', 0, 1.0, 0.75), ('mob/endermen/scream3', 0, 1.0, 0.8), ('mob/goat/scream4', 0.03, 0.9, 0.7),
                        ('random/explode1', 0, 0.6, 0.5), ('mob/ghast/scream2', 0.25, 0.8, 0.6)],
    'draft.myth.impact': [('random/explode2', 0, 1.0, 0.7), ('item/trident/thunder1', 0, 0.8, 0.9), ('mob/blaze/death', 0.05, 0.5, 0.6),
                          ('fire/fire', 0.1, 0.9, 0.8), ('note/bd', 0, 0.9, 0.5), ('ui/toast/challenge_complete', 0.25, 0.7, 0.8),
                          ('event/raid/raidhorn_01', 0.3, 0.45, 0.9)],
    'draft.curse.glitch': [('synth:static', 0, 0.7, 1.0), ('block/sculk/break1', 0, 0.6, 1.8), ('mob/vex/hurt1', 0.05, 0.25, 1.9)],
    'draft.curse.chain': [('block/chain/step1', 0, 0.8, 1.2), ('block/chain/step3', 0.08, 0.7, 1.0), ('block/chain/step5', 0.16, 0.6, 1.3)],
    'draft.curse.drone': [('ambient/nether/soulsand_valley/mood1', 0, 0.7, 0.8), ('ambient/nether/soulsand_valley/whisper1', 0.5, 0.8, 0.8),
                          ('mob/vex/idle1', 1.5, 0.5, 0.5), ('ambient/nether/soulsand_valley/whisper1', 2.5, 0.8, 0.7), ('mob/vex/idle2', 3.2, 0.5, 0.45)],
    'draft.curse.void': [('portal/trigger', 0, 0.7, 0.7), ('mob/warden/sonic_charge2', 0, 0.6, 0.6)],
    'draft.curse.burst': [('mob/warden/sonic_boom1', 0, 0.8, 0.7), ('block/chain/break1', 0, 0.9, 0.9), ('block/chain/break2', 0.05, 0.9, 1.1),
                          ('random/glass1', 0.02, 0.7, 0.8), ('synth:static', 0, 0.6, 1.0), ('mob/wither/idle1', 0.2, 0.5, 0.8),
                          ('note/bell', 0.3, 0.6, st(-6)), ('note/bell', 0.5, 0.6, st(-5))],
    'draft.reveal.7': [('item/totem/use_totem', 0, 0.8, 1.2), ('ui/toast/challenge_complete', 0.05, 1.0, 1.1),
                       ('block/amethyst/shimmer', 0, 0.8, 1.3), ('note/bell', 0.1, 0.6, st(12)), ('note/bell', 0.3, 0.6, st(16))],
    'draft.pick.7': [('item/totem/use_totem', 0, 0.9, 1.0), ('block/end_portal/endportal', 0, 0.5, 1.3),
                     ('note/pling', 0.1, 0.7, st(12)), ('note/pling', 0.25, 0.7, st(16)), ('note/pling', 0.4, 0.7, st(19)),
                     ('note/pling', 0.55, 0.8, st(24)), ('ui/toast/challenge_complete', 0.2, 0.9, 1.2)],
})

def at(t, *parts):
    """Klänge zur Szenenzeit t (Sekunden wie in cine/scene.js; die Szene beginnt bei 1,1 s)."""
    return [(rel, round(t - 1.1 + (p[0] if len(p) > 2 else 0), 3), p[-2], p[-1]) for rel, *p in parts]


# Sonder-Seltenheiten: je EIN durchkomponierter Klang zur Szene, nur aus echten Minecraft-Aufnahmen
RECIPES.update({
    'draft.scene.8': (
        # Wolken ziehen auf, Wind, fernes Grollen
        at(1.1, ('item/elytra/elytra_loop', 0, 0.22, 0.55), ('ambient/weather/thunder1', 0.15, 0.55, 0.6), ('ambient/weather/thunder3', 1.0, 0.45, 0.7))
        # Himmel reißt auf: tiefer Glockenton, Ziegenhorn setzt an
        + at(1.5, ('block/bell/resonate', 0, 0.55, 0.5), ('block/conduit/activate', 0.1, 0.5, 0.7), ('mob/breeze/inhale1', 0.9, 0.8, 0.6))
        # Lichtsäule schlägt ein
        + at(3.0, ('item/trident/thunder1', 0, 1.0, 1.0), ('ambient/weather/thunder2', 0, 0.8, 0.9), ('random/explode2', 0, 0.55, 0.6),
             ('block/end_portal/endportal', 0.02, 0.75, 1.0), ('block/bell/bell_use01', 0.03, 0.7, 0.75))
        # Karte dreht sich: Luftzüge werden langsamer
        + at(3.2, ('mob/phantom/flap1', 0, 0.35, 1.5), ('mob/phantom/flap3', 0.14, 0.35, 1.35), ('mob/phantom/flap2', 0.32, 0.35, 1.2),
             ('mob/phantom/flap4', 0.56, 0.35, 1.05))
        # Flügel
        + at(3.75, ('mob/enderdragon/wings2', 0, 0.55, 0.9), ('mob/enderdragon/wings5', 0.35, 0.45, 1.0), ('item/goat_horn/call1', 0, 0.6, 1.0))
        # Heiligenschein und Schrift
        + at(4.35, ('block/amethyst/shimmer', 0, 0.55, 1.0), ('block/amethyst/resonate2', 0.1, 0.45, 1.2))
        + at(4.9, ('ui/toast/challenge_complete', 0, 0.7, 1.0), ('block/bell/bell_use02', 0, 0.5, 0.9), ('mob/allay/item_given2', 0.5, 0.3, 0.8))
        + at(6.4, ('block/amethyst/shimmer', 0, 0.4, 1.2), ('block/bell/resonate', 0.1, 0.25, 1.0))),
    'draft.scene.9': (
        at(1.1, ('mob/endermen/stare', 0, 0.35, 0.8), ('block/respawn_anchor/ambient1', 0.1, 0.6, 1.2))
        # Aussetzer: kurze, abgehackte Technik-Geräusche
        + [p for i in range(9) for p in at(1.4 + i * 0.19 - i * i * 0.004,
            (('block/copper_bulb/toggle', 0.9, 0.7 + (i * 7 % 5) * 0.28), ('random/click', 0.6, 0.6 + (i * 3 % 7) * 0.22),
             ('block/sculk_sensor/sculk_clicking%d' % (1 + i % 6), 0.7, 1.5))[i % 3])]
        + at(1.7, ('mob/endermen/idle3', 0, 0.35, 1.7), ('mob/endermen/idle1', 0.7, 0.35, 1.9))
        # Fehlerfenster gehen auf
        + [p for i in range(9) for p in at(2.0 + i * 0.13, ('note/bit', 0.55, st((0, 0, -5, 0, 0, -5, 0, -5, -8)[i])), ('block/crafter/fail', 0.45, 1.0 + 0.05 * i))]
        # falsche Seltenheiten rattern durch
        + [p for i, d in enumerate((0, .05, .11, .18, .27, .4, .6)) for p in at(3.15 + d, ('block/copper_bulb/toggle', 0.9, 1.5 - i * 0.06), ('note/snare', 0.35, 1.4 - i * 0.05))]
        + at(3.95, ('ui/toast/challenge_complete', 0, 0.75, 1.15), ('block/amethyst/shimmer', 0, 0.5, 1.4))
        # Absturz: alles bricht weg, Strom aus
        + at(4.35, ('block/beacon/deactivate', 0, 1.0, 0.6), ('random/anvil_land', 0, 0.45, 0.55), ('random/glass2', 0, 0.55, 0.6),
             ('mob/endermen/scream2', 0, 0.4, 0.5), ('note/bit', 0.02, 0.6, st(-12)), ('note/bit', 0.22, 0.6, st(-12)))
        + [p for i in range(11) for p in at(4.75 + i * 0.075, ('random/click', 0.4, 1.7 + (i % 3) * 0.12))]
        # Neuaufbau
        + [p for i in range(10) for p in at(5.7 + i * 0.09, ('block/copper_bulb/place%d' % (1 + i % 4), 0.55, 0.8 + i * 0.09), ('block/sculk/break%d' % (1 + i), 0.45, 1.6))]
        + at(5.65, ('block/respawn_anchor/charge1', 0, 0.8, 0.9), ('block/beacon/activate', 0.2, 0.7, 1.3))
        + at(6.65, ('mob/warden/sonic_boom2', 0, 0.8, 1.1), ('random/explode1', 0, 0.4, 0.7), ('block/end_portal/eyeplace2', 0, 0.8, 0.8),
             ('item/trident/riptide2', 0.05, 0.5, 1.2))
        + at(6.8, ('note/bit', 0, 0.5, st(0)), ('note/bit', 0.1, 0.5, st(3)), ('note/bit', 0.2, 0.5, st(7)), ('note/bit', 0.3, 0.55, st(12)),
             ('note/bit', 0.62, 0.3, st(12)), ('note/bit', 0.94, 0.17, st(12)))
        + at(7.6, ('mob/endermen/idle4', 0, 0.3, 1.6), ('block/copper_bulb/toggle', 0.4, 0.5, 1.8), ('block/copper_bulb/toggle', 0.48, 0.4, 1.2))),
    'draft.scene.10': (
        # Ranken wachsen
        [p for i in range(11) for p in at(1.2 + i * 0.13, ('block/azalea_leaves/break%d' % (1 + i % 7), 0.55, 0.7 + i * 0.03),
                                              ('block/cherry_wood/break%d' % (1 + i % 3), 0.28, 0.6 + i * 0.03))]
        + at(1.3, ('block/bell/resonate', 0.1, 0.3, 0.6))
        # Ei landet und bekommt Risse
        + at(2.45, ('mob/turtle/egg/drop_egg1', 0, 0.9, 0.7), ('note/bd', 0, 0.5, 0.7))
        + at(2.95, ('mob/turtle/egg/egg_crack1', 0, 1.0, 0.8), ('mob/turtle/egg/jump_egg2', 0.05, 0.5, 0.8))
        + at(3.35, ('mob/turtle/egg/egg_crack3', 0, 1.0, 0.8), ('mob/turtle/egg/egg_crack2', 0.09, 0.8, 0.9), ('mob/turtle/egg/jump_egg3', 0.06, 0.6, 0.75))
        + at(3.7, ('mob/turtle/egg/egg_crack5', 0, 1.0, 0.75), ('mob/turtle/egg/egg_crack4', 0.07, 1.0, 0.85), ('mob/turtle/egg/jump_egg4', 0.05, 0.7, 0.7),
             ('mob/breeze/inhale2', 0, 0.4, 0.9))
        # schlüpft
        + at(4.0, ('mob/turtle/egg/egg_break1', 0, 1.0, 0.75), ('mob/turtle/egg/egg_break2', 0.03, 0.9, 0.9), ('random/levelup', 0.05, 0.5, 1.2),
             ('fireworks/twinkle1', 0.1, 0.4, 1.1))
        + at(4.35, ('mob/turtle/baby/egg_hatched1', 0, 0.8, 1.0), ('mob/fox/idle1', 0.28, 0.5, 1.6))
        # Verwandlung lädt sich auf
        + at(4.95, ('block/beacon/power2', 0, 0.9, 1.0), ('mob/warden/sonic_charge2', 0, 0.45, 1.5), ('item/trident/riptide1', 0.15, 0.4, 0.9))
        # Endform
        + at(5.7, ('mob/enderdragon/growl2', 0.05, 0.75, 1.15), ('random/explode3', 0, 0.75, 0.7), ('item/totem/use_totem', 0, 0.6, 1.0),
             ('block/azalea/break2', 0, 0.8, 0.6), ('note/bd', 0, 0.7, 0.5))
        + at(6.05, ('mob/enderdragon/wings1', 0, 0.5, 1.0), ('mob/enderdragon/wings4', 0.45, 0.5, 1.0), ('mob/breeze/whirl', 0, 0.4, 0.8))
        # in die Karte
        + at(6.8, ('mob/breeze/inhale1', 0, 0.5, 1.4))
        + at(7.05, ('item/shield/block3', 0, 0.6, 0.8), ('block/end_portal/eyeplace1', 0, 0.8, 0.9))
        + at(7.3, ('item/goat_horn/call3', 0, 0.45, 1.0), ('ui/toast/challenge_complete', 0, 0.6, 0.9), ('block/cherry_leaves/break2', 0.1, 0.5, 0.8),
             ('mob/allay/idle_with_item2', 0.9, 0.3, 1.0))),
    'draft.scene.5': (
        # Glut, fernes Grollen; Trommeln werden schneller
        at(1.1, ('ambient/weather/thunder2', 0, 0.45, 0.5), ('liquid/lava', 0.3, 0.6, 0.6), ('fire/fire', 0.2, 0.7, 0.7), ('fire/fire', 1.8, 0.8, 0.6))
        + [p for i, q in enumerate((1.45, 1.9, 2.25, 2.55, 2.8, 3.0, 3.17, 3.32)) for p in at(q, ('note/bd', 0, 0.75 + i * 0.04, 0.55 + i * 0.03), ('random/anvil_land', 0, 0.07, 0.5))]
        # der Mond schiebt sich vor die Sonne: Ziegenhorn, dann der Lichtblitz am Rand
        + at(2.75, ('item/goat_horn/call2', 0, 0.55, 0.75), ('block/end_portal/endportal', 0.75, 0.35, 0.7))
        + at(3.6, ('block/bell/bell_use01', 0, 0.6, 0.5), ('block/amethyst/shimmer', 0, 0.5, 0.8))
        # Meteor stürzt herab
        + at(3.8, ('item/elytra/elytra_loop', 0, 0.45, 1.3), ('mob/ghast/fireball4', 0, 0.6, 0.5), ('mob/breeze/inhale1', 0.1, 0.7, 0.8))
        + at(4.55, ('random/explode1', 0, 1.0, 0.55), ('random/explode4', 0.04, 0.9, 0.7), ('ambient/weather/thunder1', 0, 0.8, 0.8), ('random/anvil_land', 0, 0.35, 0.5),
             ('random/glass3', 0.05, 0.4, 0.6))
        # Karte steigt glühend auf und kühlt zischend ab
        + at(4.95, ('item/trident/riptide2', 0, 0.45, 0.8), ('mob/blaze/breathe2', 0.1, 0.5, 0.8))
        + at(5.5, ('random/fizz', 0, 0.45, 0.7), ('block/smithing_table/smithing_table1', 0.1, 0.7, 0.8))
        + at(5.75, ('ui/toast/challenge_complete', 0, 0.75, 0.85), ('item/goat_horn/call0', 0, 0.4, 0.8), ('fire/fire', 0.3, 0.6, 0.8))),
    'draft.scene.6': (
        at(1.1, ('ambient/cave/cave13', 0, 0.4, 0.7), ('mob/warden/heartbeat_1', 0.35, 0.9, 1.0), ('mob/warden/heartbeat_2', 0.56, 0.8, 1.0))
        # Herzschlag wird schneller
        + [p for i, q in enumerate((2.1, 2.68, 3.15, 3.54, 3.86, 4.1)) for p in at(q, ('mob/warden/heartbeat_%d' % (1 + i % 4), 0, 1.0, 1.0 + i * 0.05), ('mob/warden/heartbeat_%d' % (1 + (i + 1) % 4), 0.17, 0.7, 1.0 + i * 0.05))]
        # Adern kriechen, Ketten schlagen ein
        + [p for i in range(8) for p in at(1.4 + i * 0.26, ('block/sculk/spread%d' % (1 + i % 5), 0.5, 0.7))]
        + [p for i, q in enumerate((2.1, 2.68, 3.15, 3.54, 3.86, 3.98)) for p in at(q, ('block/chain/break%d' % (1 + i % 4), 0, 0.95, 0.7 + i * 0.04), ('random/anvil_land', 0, 0.16, 0.9 + i * 0.05))]
        + at(3.4, ('mob/warden/sonic_charge2', 0, 0.45, 0.8), ('mob/endermen/stare', 0.1, 0.3, 0.6))
        # Ketten reißen, Stille
        + at(4.3, ('random/explode2', 0, 0.9, 0.7), ('block/chain/break2', 0, 1.0, 0.5), ('block/chain/break3', 0.05, 1.0, 0.6), ('random/glass2', 0, 0.6, 0.5), ('mob/wither/hurt2', 0, 0.35, 0.6))
        # das Auge öffnet sich, Seelen strömen
        + at(4.75, ('mob/warden/roar_2', 0, 0.6, 0.8), ('block/bell/resonate', 0, 0.6, 0.45), ('mob/slime/big3', 0, 0.7, 0.6))
        + at(5.15, ('item/trident/riptide1', 0, 0.4, 0.6), ('mob/ghast/moan4', 0.1, 0.3, 0.6), ('mob/ghast/moan2', 0.7, 0.25, 0.7))
        + at(5.85, ('mob/wither/spawn', 0, 0.45, 0.9), ('block/bell/bell_use02', 0, 0.55, 0.5))
        + at(6.4, ('mob/slime/big1', 0, 0.45, 0.8), ('mob/slime/big2', 0.5, 0.4, 0.7), ('mob/warden/heartbeat_1', 0.3, 0.7, 0.9), ('mob/warden/heartbeat_2', 0.5, 0.55, 0.9))),
    'draft.scene.7': (
        # die Karte wird zu einem Lichtpunkt
        at(1.1, ('portal/portal', 0, 0.25, 0.7), ('block/amethyst/shimmer', 0.2, 0.4, 0.6), ('mob/breeze/inhale2', 0.35, 0.5, 1.1))
        + at(1.9, ('block/amethyst/resonate1', 0, 0.6, 0.8))
        # fünf Ringe rasten ein, jeder einen Ton höher
        + [p for i, q in enumerate((2.0, 2.5, 2.93, 3.28, 3.56)) for p in at(q, ('block/end_portal/eyeplace%d' % (1 + i % 3), 0, 0.95, 0.65 + i * 0.09),
            ('block/bell/bell_use01', 0, 0.45, st((0, 4, 7, 11, 14)[i] - 7)), ('note/harp', 0, 0.7, st((0, 4, 7, 11, 14)[i] - 5)), ('random/anvil_land', 0, 0.16, 0.6 + i * 0.07),
            ('tile/piston/in', -0.12, 0.5, 0.8 + i * 0.06))]
        # die Kugel dreht sich immer schneller, dann stürzt alles ein
        + at(3.8, ('block/beacon/power1', 0, 0.8, 0.8), ('block/respawn_anchor/charge2', 0, 0.6, 0.9), ('item/trident/riptide3', 0.2, 0.6, 0.7))
        + [p for i in range(8) for p in at(3.95 + i * 0.12 - i * i * 0.003, ('mob/phantom/flap%d' % (1 + i % 4), 0.4, 0.9 + i * 0.12))]
        + at(4.7, ('mob/breeze/inhale1', 0, 0.9, 1.3), ('block/beacon/deactivate', 0.05, 0.8, 1.0))
        + at(5.2, ('mob/warden/heartbeat_1', 0, 0.8, 0.8))
        # Urknall
        + at(5.5, ('random/explode1', 0, 1.0, 0.45), ('random/explode3', 0.05, 0.9, 0.6), ('ambient/weather/thunder3', 0, 0.8, 0.7), ('item/trident/thunder1', 0, 0.7, 0.8),
             ('block/end_portal/endportal', 0.05, 0.9, 0.9), ('mob/warden/sonic_boom1', 0, 0.6, 0.7))
        # Galaxie entfaltet sich, die Karte entsteht
        + at(6.1, ('fireworks/twinkle_far1', 0, 0.5, 1.0), ('block/amethyst/shimmer', 0, 0.6, 0.9), ('item/goat_horn/call1', 0.1, 0.5, 0.9))
        + at(6.85, ('ui/toast/challenge_complete', 0, 0.9, 1.0), ('block/bell/bell_use02', 0, 0.6, 0.75), ('item/totem/use_totem', 0, 0.35, 0.9))
        + [p for i in range(6) for p in at(7.2 + i * 0.14, ('note/bell', 0.35, st((0, 4, 7, 11, 14, 19)[i] - 7)))]
        + at(8.0, ('block/amethyst/shimmer', 0, 0.45, 1.2), ('mob/allay/idle_with_item1', 0.1, 0.25, 0.8))),
    'draft.pick.8': [('item/trident/thunder2', 0, 0.6, 1.2), ('block/bell/bell_use01', 0, 0.8, 0.75), ('block/bell/resonate', 0.05, 0.6, 1.0),
                     ('item/goat_horn/call1', 0.1, 0.45, 1.1), ('ui/toast/challenge_complete', 0.1, 0.7, 1.0)],
    'draft.pick.9': [('note/bit', 0, 0.6, st(0)), ('note/bit', 0.09, 0.6, st(7)), ('note/bit', 0.18, 0.7, st(12)), ('block/copper_bulb/toggle', 0.3, 0.8, 1.6),
                     ('block/respawn_anchor/charge1', 0, 0.6, 1.3), ('mob/warden/sonic_boom3', 0.2, 0.45, 1.3)],
    'draft.pick.10': [('block/azalea_leaves/break2', 0, 0.8, 0.8), ('random/levelup', 0.05, 0.7, 0.9), ('mob/enderdragon/growl3', 0.1, 0.35, 1.5),
                      ('block/amethyst/shimmer', 0.1, 0.5, 1.2), ('ui/toast/challenge_complete', 0.15, 0.6, 1.0)],
    # Karte entwickelt sich mitten im Match / Bluescreen beim Getroffenen
    'mut.evolve': [('mob/turtle/egg/egg_crack2', 0, 0.8, 0.8), ('block/beacon/power2', 0.05, 0.7, 1.2), ('mob/turtle/egg/egg_crack5', 0.55, 0.9, 0.8),
                   ('item/totem/use_totem', 1.55, 0.6, 1.1), ('random/levelup', 1.6, 0.7, 1.0), ('block/azalea/break1', 1.55, 0.7, 0.7)],
    'mut.bluescreen': [('block/beacon/deactivate', 0, 0.9, 0.6), ('note/bit', 0, 0.7, st(-12)), ('note/bit', 0.2, 0.7, st(-12)), ('random/glass2', 0, 0.4, 0.6),
                       ('mob/endermen/idle3', 0.5, 0.4, 1.8), ('block/copper_bulb/toggle', 0.9, 0.7, 1.5), ('block/copper_bulb/toggle', 1.1, 0.7, 0.9),
                       ('block/beacon/activate', 1.7, 0.6, 1.6)],
})
# Raumklang (leichter Hall) für die Szenen: verbindet die Einzelklänge
WET = {'draft.scene.5': 0.12, 'draft.scene.6': 0.16, 'draft.scene.7': 0.18, 'draft.scene.8': 0.16, 'draft.scene.9': 0.07, 'draft.scene.10': 0.12, 'draft.pick.8': 0.14}

MAXLEN = {'draft.scene.5': 9.2, 'draft.scene.6': 9.0, 'draft.scene.7': 10.6, 'draft.scene.8': 9.6, 'draft.scene.9': 8.8, 'draft.scene.10': 9.8, 'draft.pick.8': 4.5, 'draft.pick.9': 2.4, 'draft.pick.10': 3.8,
          'mut.evolve': 3.4, 'mut.bluescreen': 2.6, 'lobby.jumpscare': 2.2, 'draft.charge.6': 1.6, 'draft.curse': 3.0, 'draft.reveal.6': 3.0, 'draft.pick.6': 3.0, 'draft.charge.7': 2.2,
          'draft.secret.rise': 1.8, 'draft.secret.dark': 1.6, 'draft.secret.boom': 5.0, 'draft.reveal.7': 4.0, 'draft.pick.7': 4.5,
          'draft.secret.drone': 8.6, 'draft.myth.rumble': 4.4, 'draft.curse.drone': 4.6, 'draft.secret.choir': 6.5,
          'draft.myth.impact': 4.0, 'draft.curse.burst': 4.0, 'draft.secret.heart': 1.0, 'draft.myth.drum': 0.9,
          'draft.myth.eclipse': 2.2, 'draft.myth.whistle': 1.15, 'draft.curse.void': 1.5, 'draft.curse.glitch': 0.5,
          'start.fight': 2.6, 'match.rise': 1.8, 'event.drone': 4.0, 'end.eliminated': 3.5, 'match.anthem': 6.0}


# ---- synthetische Ebenen (wo Minecraft keinen passenden Klang hat) ----
def _reverb(x, secs=2.6, wet=0.45, seed=4):
    r = np.random.RandomState(seed)
    n = int(secs * RATE)
    ir = r.randn(n) * np.exp(-np.linspace(0, 6, n))
    ir[0] = 1.0
    L = len(x) + n
    nfft = 1 << (L - 1).bit_length()
    y = np.fft.irfft(np.fft.rfft(x, nfft) * np.fft.rfft(ir, nfft), nfft)[:L]
    y = y / (np.max(np.abs(y)) or 1) * (np.max(np.abs(x)) or 1)
    out = np.zeros(L)
    out[:len(x)] += x * (1 - wet)
    out += y * wet
    return out


def synth_choir():
    """Engelschor „Aah“: Sägezahn-Stimmen (additiv) mit Vokal-Formanten 800/1150/2900 Hz, Vibrato, Hall."""
    chords = [[261.6, 329.6, 392.0, 523.3, 659.3], [349.2, 440.0, 523.3, 698.5, 880.0],
              [392.0, 493.9, 587.3, 784.0, 987.8], [261.6, 392.0, 523.3, 659.3, 1046.5]]
    total = int(5.8 * RATE)
    out = np.zeros(total)
    r = np.random.RandomState(8)

    def formant(f):
        return (1.0 * np.exp(-((f - 800) / 110) ** 2) + 0.55 * np.exp(-((f - 1150) / 130) ** 2)
                + 0.22 * np.exp(-((f - 2900) / 200) ** 2) + 0.03)
    for ci, notes in enumerate(chords):
        t0 = ci * 1.1
        dur = 3.4 if ci == 3 else 1.7
        n = int(dur * RATE)
        t = np.arange(n) / RATE
        env = np.minimum(1, t / 0.45) * np.minimum(1, (dur - t) / 0.7)
        env = np.clip(env, 0, 1)
        sig = np.zeros(n)
        for f0 in notes:
            for det in (-0.006, 0.0, 0.005):
                f = f0 * (1 + det)
                vib = 5.2 + r.rand() * 0.6
                phase = 2 * np.pi * (f * t + (f * 0.006 / vib) * np.sin(2 * np.pi * vib * t + r.rand() * 6))
                for h in range(1, int(4200 / f) + 1):
                    sig += formant(f * h) / h * np.sin(h * phase)
        s0 = int(t0 * RATE)
        seg = sig * env
        out[s0:s0 + n] += seg[:max(0, total - s0)]
    out = _reverb(out, 2.8, 0.5)
    return out / (np.max(np.abs(out)) or 1) * 0.9


def synth_static():
    """Digitales Knistern/Stottern für den Glitch."""
    r = np.random.RandomState(12)
    n = int(0.42 * RATE)
    x = np.zeros(n)
    pos = 0
    while pos < n:
        ln = int(RATE * (0.006 + r.rand() * 0.03))
        kind = r.rand()
        seg = r.randn(min(ln, n - pos)) if kind < 0.5 else np.sign(np.sin(np.arange(min(ln, n - pos)) * (0.05 + r.rand() * 0.4)))
        x[pos:pos + len(seg)] = seg * (0.3 + r.rand() * 0.7)
        pos += ln + int(RATE * r.rand() * 0.015)
    # grob quantisiert (Bitcrush)
    x = np.round(x * 6) / 6
    return x * np.linspace(1, 0.3, n)


SYNTH = {'choir': synth_choir, 'static': synth_static}
_SYNTH_CACHE = {}


def fetch(version_json, cache):
    v = json.load(open(version_json))
    os.makedirs(cache, exist_ok=True)
    ip = os.path.join(cache, 'index.json')
    if not os.path.exists(ip):
        urllib.request.urlretrieve(v['assetIndex']['url'], ip)
    return json.load(open(ip))['objects']


def load(objects, cache, rel, pitch):
    if rel.startswith('synth:'):
        k = rel[6:]
        if k not in _SYNTH_CACHE:
            _SYNTH_CACHE[k] = SYNTH[k]()
        return _SYNTH_CACHE[k]
    key = 'minecraft/sounds/%s.ogg' % rel
    h = objects[key]['hash']
    path = os.path.join(cache, 'objects', h[:2], h)
    if not os.path.exists(path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        urllib.request.urlretrieve('https://resources.download.minecraft.net/%s/%s' % (h[:2], h), path)
    # Tonhöhe wie Minecraft: Wiedergabegeschwindigkeit ändern (Länge ändert sich mit)
    flt = 'asetrate=%d,aresample=%d' % (int(RATE * pitch), RATE)
    raw = subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-i', path, '-ac', '1', '-ar', str(RATE),
                          '-af', flt, '-f', 'f32le', '-'], check=True, capture_output=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def main(version_json, cache, pack):
    objects = fetch(version_json, cache)
    out_dir = os.path.join(pack, 'assets', 'mutationsarena', 'sounds')
    only = set(sys.argv[4:])
    for name, parts in RECIPES.items():
        if only and name not in only:
            continue
        layers = []
        for rel, delay, vol, pitch in parts:
            s = load(objects, cache, rel, pitch)
            layers.append((int(delay * RATE), s * vol))
        n = max(d + len(s) for d, s in layers)
        if name in MAXLEN:
            n = min(n, int(MAXLEN[name] * RATE))
        mix = np.zeros(n)
        for d, s in layers:
            seg = s[:max(0, n - d)]
            mix[d:d + len(seg)] += seg
        if name in WET:
            mix = _reverb(mix, 1.8, WET[name])[:n]
        if name.startswith('draft.scene'):
            # Lautstärke anheben und Spitzen weich begrenzen, damit auch leise Stellen hörbar bleiben
            mix = np.tanh(mix / (np.percentile(np.abs(mix), 99.3) or 1) * 1.1)
        # Ausblenden am Ende, Spitze auf -2 dBFS
        fade = min(len(mix), int((0.9 if name.startswith('draft.scene') else 0.08) * RATE))
        mix[-fade:] *= np.linspace(1, 0, fade)
        peak = np.max(np.abs(mix)) or 1
        mix = mix / peak * 0.79
        pcm = (mix * 32767).astype('<i2').tobytes()
        dst = os.path.join(out_dir, name.replace('.', '/') + '.ogg')
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y', '-f', 's16le', '-ar', str(RATE), '-ac', '1',
                        '-i', '-', '-c:a', 'libvorbis', '-q:a', '6', '-map_metadata', '-1', '-fflags', '+bitexact',
                        '-flags:a', '+bitexact', dst], input=pcm, check=True)
        print('%-28s %.2f s' % (name, n / RATE))
    # sounds.json: fehlende Einträge für gemischte Sounds ergänzen
    sj_path = os.path.join(pack, 'assets', 'mutationsarena', 'sounds.json')
    try:
        with open(sj_path, encoding='utf-8') as f:
            sj = json.load(f)
    except FileNotFoundError:
        sj = {}
    for name in RECIPES:
        sj.setdefault(name, {'sounds': [{'name': 'mutationsarena:' + name.replace('.', '/'), 'stream': False}]})
    with open(sj_path, 'w', encoding='utf-8') as f:
        json.dump(sj, f, indent=2, ensure_ascii=False)


if __name__ == '__main__':
    main(*sys.argv[1:4])
