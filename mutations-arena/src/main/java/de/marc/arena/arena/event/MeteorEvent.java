package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Arena-Laune „Meteoritenschauer“: Schatten am Boden wachsen, dann stürzen brennende Magmablöcke herab. */
public final class MeteorEvent extends ArenaEvent {
    private static final int WARN = 40, FALL = 16, GAP = 8;
    private final List<Location> spots;
    private final List<BlockDisplay> rocks = new ArrayList<>();

    public MeteorEvent(SlotInstance arena) {
        super(arena);
        spots = targets(1, 2, 3.0);
        present("meteor", WARN, spots.size() * GAP + FALL + 10);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1f, 0.5f);
    }

    @Override
    protected boolean step(int t) {
        if (spots.isEmpty()) return false;
        for (int i = 0; i < spots.size(); i++) {
            Location l = spots.get(i);
            int start = WARN + i * GAP - FALL;   // Fallbeginn, Einschlag bei WARN + i*GAP
            int impact = WARN + i * GAP;
            if (t < impact && t % 2 == 0) {
                double grow = Math.min(1, Math.max(0.25, t / (double) impact));
                ring(l, 1.8 * grow, Particle.DUST, 14, new Particle.DustOptions(Color.fromRGB(255, 60, 40), 1.1f));
                arena.particle(Particle.DUST, l.clone().add(0, 0.12, 0), 8, 0.9 * grow, 0, 0.9 * grow, 0, new Particle.DustOptions(Color.fromRGB(20, 10, 10), 1.6f));
            }
            if (t == start) {
                Location from = l.clone().add(-7, 22, -4);
                BlockDisplay d = arena.world().spawn(from, BlockDisplay.class, e -> {
                    e.setBlock(Bukkit.createBlockData("minecraft:magma_block"));
                    e.setPersistent(false);
                    e.setTeleportDuration(FALL);
                    e.setBrightness(new org.bukkit.entity.Display.Brightness(15, 15));
                    e.setTransformation(new Transformation(new Vector3f(-0.6f, -0.6f, -0.6f), new Quaternionf(), new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
                });
                arena.trackEntity(d);
                rocks.add(d);
                Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
                    if (!d.isValid()) return;
                    d.teleport(l.clone().add(0, 0.4, 0));
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(FALL);
                    d.setTransformation(new Transformation(new Vector3f(-0.6f, -0.6f, -0.6f), new Quaternionf(new AxisAngle4f((float) Math.PI * 1.5f, 0.4f, 1f, 0.2f)),
                            new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
                }, 2L);
                for (Player p : arena.viewers()) p.playSound(l, Sound.ENTITY_GHAST_SHOOT, 0.9f, 0.6f);
            }
            if (t > start && t < impact) {
                double f = (t - start) / (double) FALL;
                Location at = l.clone().add(-7 * (1 - f), 22 * (1 - f) + 0.5, -4 * (1 - f));
                arena.particle(Particle.FLAME, at, 6, 0.3, 0.3, 0.3, 0.02);
                arena.particle(Particle.LARGE_SMOKE, at, 3, 0.3, 0.3, 0.3, 0.02);
            }
            if (t == impact) {
                arena.particle(Particle.EXPLOSION, l.clone().add(0, 1, 0), 5, 0.8, 0.5, 0.8, 0);
                arena.particle(Particle.FLAME, l.clone().add(0, 0.5, 0), 30, 1.2, 0.4, 1.2, 0.08);
                arena.particle(Particle.LAVA, l.clone().add(0, 0.5, 0), 8, 0.8, 0.3, 0.8, 0);
                for (Player p : arena.viewers()) p.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.9f);
                for (Player p : arena.fighters()) {
                    if (near(p, l, 2.0, 1.5, 3)) {
                        p.damage(5.0);
                        p.setFireTicks(Math.max(p.getFireTicks(), 60));
                        knock(p, l, 0.8, 0.45);
                    }
                }
                if (i < rocks.size() && rocks.get(i).isValid()) rocks.get(i).remove();
            }
        }
        return t <= WARN + spots.size() * GAP + 10;
    }

    @Override
    public void restore() {
        for (BlockDisplay d : rocks) if (d.isValid()) d.remove();
        rocks.clear();
    }
}
