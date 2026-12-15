package de.marc.arena.game.match;

import de.marc.arena.api.ArenaInstance;

import java.util.ArrayList;
import java.util.List;

/** Ein Kampf in einer Arena-Instanz (im FFA mit 4 Lebenden laufen zwei Bouts gleichzeitig). */
public final class Bout {

    private final int slot;
    private final List<Side> sides;
    private ArenaInstance instance;
    private boolean ended;
    private Side winner;
    private double initialRadius = 1;
    private boolean goldPileSpawned;
    /** Lebende Trainingsgegner pro KI-Seite. */
    private final java.util.Map<Side, List<org.bukkit.entity.LivingEntity>> bots = new java.util.HashMap<>();

    public Bout(int slot, List<Side> sides) {
        this.slot = slot;
        this.sides = List.copyOf(sides);
    }

    public int slot() { return slot; }
    public List<Side> sides() { return sides; }
    public ArenaInstance instance() { return instance; }
    public void setInstance(ArenaInstance instance) { this.instance = instance; }
    public boolean ended() { return ended; }
    public Side winner() { return winner; }
    public void end(Side winner) { this.ended = true; this.winner = winner; }
    public double initialRadius() { return initialRadius; }
    public void setInitialRadius(double r) { this.initialRadius = Math.max(1, r); }
    public boolean goldPileSpawned() { return goldPileSpawned; }
    public void setGoldPileSpawned() { goldPileSpawned = true; }

    /** Index der Seite im Bout (Spawn-Seite) oder -1. */
    public int sideIndex(Side side) { return sides.indexOf(side); }

    public List<ArenaPlayer> participants() {
        List<ArenaPlayer> list = new ArrayList<>();
        for (Side s : sides) list.addAll(s.members());
        return list;
    }

    public List<ArenaPlayer> alive() {
        List<ArenaPlayer> list = new ArrayList<>();
        for (ArenaPlayer ap : participants()) if (ap.aliveInRound() && ap.isOnline()) list.add(ap);
        return list;
    }

    public List<org.bukkit.entity.LivingEntity> bots(Side side) {
        return bots.computeIfAbsent(side, k -> new ArrayList<>());
    }

    public List<org.bukkit.entity.LivingEntity> aliveBots(Side side) {
        List<org.bukkit.entity.LivingEntity> list = new ArrayList<>();
        for (org.bukkit.entity.LivingEntity e : bots(side)) if (e.isValid() && !e.isDead()) list.add(e);
        return list;
    }

    public List<Side> aliveSides() {
        List<Side> list = new ArrayList<>();
        for (Side s : sides) {
            if (s.isAi()) {
                if (!aliveBots(s).isEmpty()) list.add(s);
                continue;
            }
            for (ArenaPlayer ap : s.members()) {
                if (ap.aliveInRound() && ap.isOnline()) { list.add(s); break; }
            }
        }
        return list;
    }
}
