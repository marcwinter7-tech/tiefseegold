package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Blöcke einer markierten Gruppe ("<prefix>0", "<prefix>1" …) bröckeln: Warnung (Risse, Staub),
 * dann verschwinden sie und wachsen nach einiger Zeit wieder nach (nie in einem Spieler).
 * Wird für bröckelnde Brücken und sich öffnende Hecken benutzt.
 */
public final class CrumbleEvent extends ArenaEvent {
    private final int warn, gone;
    private final boolean hedge;
    private final List<Block> blocks = new ArrayList<>();
    private final List<Block> removed = new ArrayList<>();
    private final BlockData air = Bukkit.createBlockData(Material.AIR);

    public CrumbleEvent(SlotInstance arena, String prefix, int groups, boolean hedge) {
        super(arena);
        this.hedge = hedge;
        this.warn = hedge ? 30 : 50;
        this.gone = hedge ? 300 : 180;
        // Brücken: eine Gruppe; Hecken: zwei gegenüberliegende Gruppen (fair)
        int g = arena.random.nextInt(Math.max(1, groups));
        List<Integer> pick = new ArrayList<>();
        pick.add(g);
        if (hedge && groups >= 2) pick.add((g + groups / 2) % groups);
        for (int i : pick)
            for (int[] m : arena.built().marker(prefix + i)) blocks.add(arena.relBlock(m[0], m[1], m[2]));
        if (hedge) arena.announce("<#9be36b><bold>🌿 Das Labyrinth verändert sich!</bold> <gray>Geheime Durchgänge öffnen sich …",
                Sound.BLOCK_AZALEA_LEAVES_PLACE, 0.7f);
        else arena.announce("<#d9b38c><bold>⚠ Eine Brücke bröckelt!</bold> <gray>Runter von den knirschenden Planken!",
                Sound.BLOCK_GRAVEL_BREAK, 0.6f);
    }

    @Override
    protected boolean step(int t) {
        if (blocks.isEmpty()) return false;
        if (t < warn) {
            if (t % 4 == 0) for (int i = 0; i < blocks.size(); i += 2) {
                Block b = blocks.get(i);
                Location l = b.getLocation().add(0.5, hedge ? 0.5 : 1.0, 0.5);
                arena.particle(Particle.BLOCK, l, 3, 0.3, 0.2, 0.3, 0, b.getBlockData());
                if (!hedge && arena.random.nextInt(4) == 0) arena.particle(Particle.FALLING_DUST, l, 1, 0.3, 0, 0.3, 0, b.getBlockData());
            }
            if (t % 10 == 0 && !blocks.isEmpty()) for (Player p : arena.viewers())
                p.playSound(blocks.get(0).getLocation(), hedge ? Sound.BLOCK_GRASS_BREAK : Sound.BLOCK_WOOD_BREAK, 0.7f, 0.6f);
            return true;
        }
        if (t == warn) {
            for (Block b : blocks) {
                if (b.getType().isAir()) continue;
                arena.particle(Particle.BLOCK, b.getLocation().add(0.5, 0.5, 0.5), 6, 0.3, 0.3, 0.3, 0, b.getBlockData());
                arena.setTemp(b, air);
                removed.add(b);
            }
            for (Player p : arena.viewers()) p.playSound(p.getLocation(), hedge ? Sound.BLOCK_AZALEA_LEAVES_BREAK : Sound.BLOCK_WOOD_BREAK, 0.8f, 0.5f);
            return true;
        }
        if (t < warn + gone) return true;
        // Nachwachsen – Blöcke in Spielern überspringen und später erneut versuchen
        removed.removeIf(b -> {
            for (Player p : arena.fighters()) if (p.getBoundingBox().overlaps(BoundingBox.of(b))) return false;
            arena.restoreTemp(b);
            if (arena.random.nextInt(3) == 0)
                arena.particle(hedge ? Particle.HAPPY_VILLAGER : Particle.CLOUD, b.getLocation().add(0.5, 0.5, 0.5), 2, 0.3, 0.3, 0.3, 0);
            return true;
        });
        return !removed.isEmpty() && t < warn + gone + 400;
    }

    @Override
    public void restore() {
        for (Block b : removed) arena.restoreTemp(b);
        removed.clear();
    }
}
