package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Krakensturm: der Arm schlägt aufs Deck (Krakengriff) und die Riesenwelle rollt darüber (Monsterwelle). */
public final class KrakenEvent {
    private KrakenEvent() {}

    public static ArenaEvent of(SlotInstance a, String id) { return id.equals("griff") ? new Grip(a) : new Wave(a); }

    /** Mittellinie des liegenden Arms: x, y, z, Halbmesser */
    private static final double[][] ARM = {{18, 3, -37, 4}, {15, 16, -29, 3.6}, {11, 15, -20, 3.1}, {8, 7, -13.5, 2.7}, {6, 2.4, -8, 2.4}, {3, 1.9, 0, 2.1}, {0, 2.1, 8, 1.8}, {-2, 2, 12.5, 1.5}};

    private static final class Grip extends FilmEvent {
        private final Map<UUID, Integer> hits = new HashMap<>();
        private final Map<UUID, Boolean> swung = new HashMap<>();

        Grip(SlotInstance a) { super(a, "griff", 2.75, 10.5); }

        /** Abstand zur Schlaglinie von (7, -9.4) nach (-2, 13). */
        private static double line(Vector v) {
            double dx = -9, dz = 22.4, u = Math.max(0, Math.min(1, ((v.getX() - 7) * dx + (v.getZ() + 9.4) * dz) / (dx * dx + dz * dz)));
            return Math.hypot(v.getX() - 7 - dx * u, v.getZ() + 9.4 - dz * u);
        }

        @Override
        protected void effect(double k, int t) {
            if (now(t, 2.75)) for (Player p : fighters()) {
                Vector v = rel(p);
                double d = line(v);
                if (v.getY() > 5 || d > 3.4) continue;
                hit.add(p.getUniqueId());
                double side = (v.getX() - 7) * 22.4 + (v.getZ() + 9.4) * 9 >= 0 ? 1 : -1;
                p.damage(6);
                p.setVelocity(new Vector(side * .75, 1.25, side * .25));
                p.setFallDistance(0);
            }
            if (now(t, 2.75)) {
                for (int i = 0; i < 12; i++) arena.particle(Particle.BLOCK, arena.rel(7 - 9 * i / 11.0, .4, -9.4 + 22.4 * i / 11), 14, 1.6, .3, 1, .2, Material.SPRUCE_PLANKS.createBlockData());
                arena.particle(Particle.SPLASH, arena.rel(2.5, 1, 1), 120, 5, 1, 9, .4);
            }
            // der Arm liegt still: begehbar
            if (now(t, 3.2)) for (int i = 0; i + 1 < ARM.length; i++) for (int j = 0; j < 14; j++) {
                double u = j / 14.0, x = mix(i, 0, u), y = mix(i, 1, u), z = mix(i, 2, u), r = mix(i, 3, u) - .35;
                for (int a = (int) -Math.ceil(r); a <= r + 1; a++) for (int c = (int) -Math.ceil(r); c <= r + 1; c++) for (int b = 0; b <= r; b++)
                    if (a * a + b * b + c * c <= r * r) solid((int) Math.floor(x + a), (int) Math.floor(y + b), (int) Math.floor(z + c));
            }
            if (now(t, 6.8)) clearSolid();
            if (k > 3 && k < 6.7) for (Player p : fighters()) {
                // auf den Arm einschlagen bringt ein wenig Gold
                boolean s = p.getAttackCooldown() < .3f, was = Boolean.TRUE.equals(swung.put(p.getUniqueId(), s));
                Vector v = rel(p);
                if (!s || was || line(v) > 5) continue;
                int n = hits.merge(p.getUniqueId(), 1, Integer::sum);
                arena.particle(Particle.SQUID_INK, p.getEyeLocation().add(p.getLocation().getDirection().multiply(1.6)), 6, .2, .2, .2, .05);
                sound(p.getLocation(), Sound.ENTITY_SQUID_HURT, .9f, .6f);
                if (n <= 5) host.giveGold(p, 5, "Krakenarm");
            }
        }

        private static double mix(int i, int c, double u) { return ARM[i][c] + (ARM[i + 1][c] - ARM[i][c]) * u; }
    }

    private static final class Wave extends FilmEvent {
        Wave(SlotInstance a) { super(a, "monsterwelle", 6.1, 12); }

        /** Am Mast oder unter einem Dach hält man sich fest. */
        private boolean safe(Player p) {
            Vector v = rel(p);
            for (double[] m : new double[][]{{-1.5, .5}, {-24.5, .5}, {20.5, .5}}) if (Math.hypot(v.getX() - m[0], v.getZ() - m[1]) < 3.6) return true;
            return roof(p, 5);
        }

        @Override
        protected void effect(double k, int t) {
            if (k > 5.4 && k < 8.8) {
                double front = -45 + (k - 5.4) * 38;
                for (int i = 0; i < 4; i++) arena.particle(Particle.SPLASH, arena.rel(front - i * 3, 2 + i % 2 * 2, 0), 60, 1.5, 1.6, 9, .5);
                arena.particle(Particle.CLOUD, arena.rel(front, 3, 0), 12, 1, 1.5, 9, .05);
            }
            if (k < 6.2 || k > 7.7) return;
            for (Player p : fighters()) {
                if (safe(p)) continue;
                // schwächer, je weiter man schon hinten steht: die Kajütenwand fängt auf, ein Sprung über Bord bleibt möglich
                p.setVelocity(new Vector(.62, k < 6.6 ? .32 : Math.min(.1, p.getVelocity().getY()), rel(p).getZ() * .008));
                p.setFallDistance(0);
                if (hit.add(p.getUniqueId())) { p.damage(5); sound(p.getLocation(), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1f, .8f); }
            }
        }
    }
}
