package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Unterwasser-Dom – „Mahlstrom“: Strudel aus Blasen in der Mitte zieht alle langsam heran, in der Mitte Atemnot. */
public final class MaelstromEvent extends ArenaEvent {
    private static final int WARN = 36, PULL = 100;
    private final Location c;

    public MaelstromEvent(SlotInstance arena) {
        super(arena);
        c = ground(arena.center().add(0, 3, 0)).add(0, 0.3, 0);
        present("mahlstrom", WARN, PULL);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) {
            if (t % 2 == 0) arena.particle(Particle.BUBBLE_COLUMN_UP, c, 10, 0.8, 0.2, 0.8, 0.05);
            if (t % 15 == 0) for (Player p : arena.viewers()) p.playSound(c, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 1f, 0.7f);
            return true;
        }
        int s = t - WARN;
        // Spiralarme aus Blasen (3 Ringe, gegenläufig schneller innen)
        for (int ring = 0; ring < 3; ring++) {
            double r = 2 + ring * 1.8;
            int n = 8 + ring * 4;
            double off = s * (0.18 - ring * 0.04);
            for (int i = 0; i < n; i += 2) {
                double a = off + i * Math.PI * 2 / n;
                arena.particle(Particle.BUBBLE, c.clone().add(Math.cos(a) * r, 0.2, Math.sin(a) * r), 1, 0, 0.05, 0, 0);
            }
        }
        if (s % 3 == 0) arena.particle(Particle.BUBBLE_COLUMN_UP, c, 12, 0.6, 0.1, 0.6, 0.1);
        if (s % 5 == 0) arena.particle(Particle.SPLASH, c.clone().add(0, 0.4, 0), 10, 1.5, 0.1, 1.5, 0.1);
        if (s % 30 == 0) for (Player p : arena.viewers()) p.playSound(c, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1f, 0.9f);
        for (Player p : arena.fighters()) {
            Vector to = c.toVector().subtract(p.getLocation().toVector()).setY(0);
            double d = to.length();
            if (d < 0.1 || d > 22) continue;
            Vector tan = new Vector(-to.getZ(), 0, to.getX()).normalize().multiply(0.03);
            p.setVelocity(p.getVelocity().add(to.normalize().multiply(0.045)).add(tan));
            if (d < 2.2 && s % 20 == 0) {
                p.damage(1.5);
                p.setRemainingAir(Math.max(0, p.getRemainingAir() - 60));
            }
        }
        return s < PULL;
    }
}
