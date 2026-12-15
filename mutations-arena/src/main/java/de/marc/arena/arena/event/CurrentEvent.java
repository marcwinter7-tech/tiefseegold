package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Unterwasser-Dom – "Strömung": das Wasser der Kanäle zieht im Kreis; wer drin ist, wird mitgerissen. */
public final class CurrentEvent extends ArenaEvent {
    private static final int WARN = 40, FLOW = 120;
    private final double sign;

    public CurrentEvent(SlotInstance arena) {
        super(arena);
        sign = arena.random.nextBoolean() ? 1 : -1;
        arena.announce("<#5fd7ff><bold>🌊 Die Strömung setzt ein!</bold> <gray>Wer in den Kanälen schwimmt, wird mitgerissen.",
                Sound.AMBIENT_UNDERWATER_ENTER, 0.8f);
    }

    @Override
    protected boolean step(int t) {
        Location c = arena.center();
        if (t % 3 == 0) {
            for (int[] m : arena.built().marker("channel")) {
                if (arena.random.nextInt(6) != 0) continue;
                Location l = arena.rel(m[0] + 0.5, m[1] + 0.6, m[2] + 0.5);
                Vector tan = tangent(l, c);
                arena.particle(t < WARN ? Particle.BUBBLE_POP : Particle.BUBBLE, l, 0, tan.getX(), 0.05, tan.getZ(), 0.6);
            }
        }
        if (t >= WARN && t < WARN + FLOW) {
            for (Player p : arena.fighters()) {
                if (!p.isInWater()) continue;
                Vector tan = tangent(p.getLocation(), c).multiply(0.12);
                Vector v = p.getVelocity().add(tan);
                if (v.clone().setY(0).length() > 0.7) { double y = v.getY(); v.setY(0).normalize().multiply(0.7).setY(y); }
                p.setVelocity(v);
            }
        }
        return t < WARN + FLOW;
    }

    private Vector tangent(Location l, Location c) {
        double dx = l.getX() - c.getX(), dz = l.getZ() - c.getZ();
        Vector v = new Vector(-dz * sign, 0, dx * sign);
        return v.lengthSquared() < 1e-4 ? new Vector(1, 0, 0) : v.normalize();
    }
}
