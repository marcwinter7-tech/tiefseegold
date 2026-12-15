package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Arena-Ereignis: wird angekündigt (Warnphase mit Partikeln/Ton), wirkt dann kurz und räumt
 * am Ende selbst auf. {@link #restore()} muss alle veränderten Blöcke sofort zurücksetzen.
 */
public abstract class ArenaEvent {

    protected final SlotInstance arena;
    protected int t;

    protected ArenaEvent(SlotInstance arena) { this.arena = arena; }

    /** Ein Takt. @return false, wenn das Ereignis vorbei ist. */
    public final boolean tick() { return step(t++); }

    protected abstract boolean step(int t);

    /** Sofort aufräumen (Blöcke wiederherstellen, Entities entfernen). */
    public void restore() {}

    // ------------------------------------------------------------------ Hilfen

    /** Zufällige Zielpunkte: in der Nähe von Kämpfern (fair: jeder bekommt gleich viele) plus zufällige im Ring. */
    protected List<Location> targets(int perFighter, int extra, double jitter) {
        List<Location> out = new ArrayList<>();
        for (Player p : arena.fighters()) {
            for (int i = 0; i < perFighter; i++) {
                Location l = p.getLocation().clone();
                l.add((arena.random.nextDouble() * 2 - 1) * jitter, 0, (arena.random.nextDouble() * 2 - 1) * jitter);
                if (arena.insideRing(l)) out.add(ground(l));
            }
        }
        for (int i = 0; i < extra; i++) out.add(arena.randomPointInRing());
        return out;
    }

    /** Senkt einen Punkt auf den Boden ab (höchstens 8 Blöcke). */
    protected Location ground(Location l) {
        Location g = l.clone();
        g.setY(Math.floor(g.getY()));
        for (int i = 0; i < 8 && g.getBlock().isPassable() && g.getBlockY() > arena.voidY(); i++) g.subtract(0, 1, 0);
        if (!g.getBlock().isPassable()) g.add(0, 1, 0);
        return g;
    }

    protected static boolean near(Player p, Location c, double radius, double below, double above) {
        Location l = p.getLocation();
        double dx = l.getX() - c.getX(), dz = l.getZ() - c.getZ();
        double dy = l.getY() - c.getY();
        return dx * dx + dz * dz <= radius * radius && dy >= -below && dy <= above;
    }

    protected static void knock(Player p, Location from, double horizontal, double up) {
        Vector v = p.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 1e-4) v = new Vector(0.01, 0, 0);
        v.normalize().multiply(horizontal).setY(up);
        p.setVelocity(p.getVelocity().add(v));
    }

    /** Partikel-Kreis am Boden (Warnmarkierung). */
    protected void ring(Location c, double r, org.bukkit.Particle particle, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points + t * 0.07;
            arena.particle(particle, c.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r), 1, 0, 0, 0, 0);
        }
    }
}
