package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Schwebende Inseln – "Windböe": nach Ankündigung weht der Wind 1,5 s lang in eine Richtung. */
public final class GustEvent extends ArenaEvent {
    private static final int WARN = 50, BLOW = 30;
    private final Vector dir;
    private final String name;

    public GustEvent(SlotInstance arena) {
        super(arena);
        int d = arena.random.nextInt(4);
        dir = switch (d) { case 0 -> new Vector(1, 0, 0); case 1 -> new Vector(0, 0, 1); case 2 -> new Vector(-1, 0, 0); default -> new Vector(0, 0, -1); };
        name = switch (d) { case 0 -> "Osten"; case 1 -> "Süden"; case 2 -> "Westen"; default -> "Norden"; };
        arena.announce("<#cfe9ff><bold>🌬 Windböe aus dem " + (d == 0 ? "Westen" : d == 1 ? "Norden" : d == 2 ? "Osten" : "Süden")
                + "!</bold> <gray>Haltet euch fest (Schleichen)!", Sound.ENTITY_BREEZE_IDLE_AIR, 0.7f);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN + BLOW && t % 2 == 0) {
            for (Player p : arena.viewers()) {
                Location l = p.getLocation();
                for (int i = 0; i < 4; i++) {
                    Location s = l.clone().add((arena.random.nextDouble() * 2 - 1) * 10, arena.random.nextDouble() * 4, (arena.random.nextDouble() * 2 - 1) * 10)
                            .subtract(dir.clone().multiply(6));
                    p.spawnParticle(t < WARN ? Particle.CLOUD : Particle.GUST, s, 0, dir.getX(), 0, dir.getZ(), t < WARN ? 0.4 : 0.9);
                }
            }
        }
        if (t == WARN) for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 1f, 0.6f);
        if (t >= WARN && t < WARN + BLOW && t % 3 == 0) {
            for (Player p : arena.fighters()) {
                double f = p.isSneaking() ? 0.05 : 0.16;
                Vector v = p.getVelocity().add(dir.clone().multiply(f));
                if (v.clone().setY(0).length() > 0.55) { double y = v.getY(); v.setY(0).normalize().multiply(0.55).setY(y); }
                p.setVelocity(v);
            }
        }
        return t < WARN + BLOW;
    }
}
