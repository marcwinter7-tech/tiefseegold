package de.marc.arena.game.match;

import org.bukkit.entity.Mob;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Ein Trainingsgegner (KI-Mob). side/bout null = frei gespawnt (Feind aller Spieler). */
public final class TrainingBot {

    final Mob entity;
    final Side side;
    final Bout bout;
    final boolean dummy;
    final int tier;
    final String baseName;
    final Map<UUID, Integer> damagers = new HashMap<>();
    UUID lastAttacker;
    int lastAttackTick = -100000;
    int lastHitTick = -100000;
    double windowDamage;
    int windowStart;

    TrainingBot(Mob entity, Side side, Bout bout, boolean dummy, int tier, String baseName) {
        this.entity = entity;
        this.side = side;
        this.bout = bout;
        this.dummy = dummy;
        this.tier = tier;
        this.baseName = baseName;
    }

    public Mob entity() { return entity; }
    public Side side() { return side; }
    public Bout bout() { return bout; }
    public boolean dummy() { return dummy; }
    public boolean alive() { return entity.isValid() && !entity.isDead(); }
}
