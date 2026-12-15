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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Geysire an markierten Stellen ("geyser"). Lava-Variante: Schaden + Feuer + Hochschleudern,
 * Wasser-Variante (Blasen-Fontäne): nur Hochschleudern + sanftes Fallen.
 */
public final class GeyserEvent extends ArenaEvent {
    private static final int WARN = 45, ERUPT = 30;
    private final boolean lava;
    private final List<Location> vents = new ArrayList<>();
    private final List<Block> column = new ArrayList<>();

    public GeyserEvent(SlotInstance arena, boolean lava) {
        super(arena);
        this.lava = lava;
        List<int[]> marks = new ArrayList<>(arena.built().marker("geyser"));
        Collections.shuffle(marks, arena.random);
        for (int[] m : marks) {
            Location l = arena.rel(m[0] + 0.5, m[1], m[2] + 0.5);
            if (!arena.insideRing(l)) continue;
            vents.add(l);
            if (vents.size() >= 3) break;
        }
        if (lava) arena.announce("<#ff5a1f><bold>🌋 Lava-Geysire brodeln!</bold> <gray>Weg von den rauchenden Spalten!",
                Sound.BLOCK_LAVA_POP, 0.5f);
        else arena.announce("<#7fe3ff><bold>🫧 Blasenfontänen!</bold> <gray>Die Strömung schleudert nach oben!",
                Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 0.8f);
    }

    @Override
    protected boolean step(int t) {
        if (vents.isEmpty()) return false;
        if (t < WARN) {
            for (Location v : vents) {
                if (t % 3 == 0) {
                    arena.particle(lava ? Particle.LAVA : Particle.BUBBLE_POP, v.clone().add(0, 0.3, 0), 2, 0.5, 0.1, 0.5, 0.05);
                    arena.particle(lava ? Particle.LARGE_SMOKE : Particle.SPLASH, v.clone().add(0, 0.5, 0), 3, 0.4, 0.3, 0.4, 0.02);
                    ring(v, 1.8, lava ? Particle.FLAME : Particle.BUBBLE_POP, 10);
                }
                if (t % 15 == 0) for (Player p : arena.viewers())
                    p.playSound(v, lava ? Sound.BLOCK_LAVA_AMBIENT : Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 1f, 0.6f);
            }
            return true;
        }
        if (t == WARN) {
            BlockData d = Bukkit.createBlockData(lava ? Material.LAVA : Material.WATER);
            for (Location v : vents) {
                for (int i = 0; i < 3; i++) {
                    Block b = v.clone().add(0, i, 0).getBlock();
                    if (b.getType().isAir() && !occupied(b)) { arena.setTemp(b, d); column.add(b); }
                }
                for (Player p : arena.viewers()) p.playSound(v, lava ? Sound.ENTITY_GENERIC_EXPLODE : Sound.ENTITY_PUFFER_FISH_BLOW_UP, 0.8f, 0.7f);
            }
        }
        if (t < WARN + ERUPT) {
            for (Location v : vents) {
                arena.particle(lava ? Particle.FLAME : Particle.BUBBLE_COLUMN_UP, v.clone().add(0, 2.5, 0), 6, 0.3, 2.0, 0.3, 0.08);
                if (lava && t % 2 == 0) arena.particle(Particle.LAVA, v.clone().add(0, 3, 0), 2, 0.3, 1, 0.3, 0);
                if (!lava) arena.particle(Particle.SPLASH, v.clone().add(0, 4, 0), 8, 0.6, 0.6, 0.6, 0.1);
                for (Player p : arena.fighters()) {
                    if (!near(p, v, 1.9, 1.5, 6)) continue;
                    if (lava) {
                        if (t % 10 == 0) p.damage(4.0);
                        p.setFireTicks(Math.max(p.getFireTicks(), 60));
                        if (t == WARN || t % 10 == 0) p.setVelocity(p.getVelocity().setY(1.0));
                    } else {
                        p.setVelocity(p.getVelocity().setY(1.25));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 50, 0, false, false, true));
                    }
                }
            }
            if (t == WARN + 12) restore();
            return true;
        }
        return false;
    }

    private boolean occupied(Block b) {
        for (Player p : arena.fighters()) if (p.getBoundingBox().overlaps(org.bukkit.util.BoundingBox.of(b))) return true;
        return false;
    }

    @Override
    public void restore() {
        for (Block b : column) arena.restoreTemp(b);
        column.clear();
    }
}
