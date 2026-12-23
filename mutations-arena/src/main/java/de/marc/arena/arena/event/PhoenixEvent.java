package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import net.kyori.adventure.util.TriState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Phönixhorst: der Phönix rast durchs Nest (Feuersturz) und holt den ersten Gefallenen zurück (Wiedergeburt). */
public final class PhoenixEvent {
    private PhoenixEvent() {}

    public static ArenaEvent of(SlotInstance a, String id) { return id.equals("sturzflug") ? new Dive(a) : new Rebirth(a, null); }

    private static double ease(double a, double b, double v) { v = Math.max(0, Math.min(1, (v - a) / (b - a))); return v * v * (3 - 2 * v); }

    /** Glutstreifen in der Mitte: 9 Blöcke breit, der Vogel fliegt von -z nach +z darüber. */
    private static final class Dive extends FilmEvent {
        private static final double PASS = 5.02, CROSS = .75;
        private final Map<UUID, Integer> burnt = new HashMap<>();
        private int laid = -26, cooled = -26;

        Dive(SlotInstance a) { super(a, "sturzflug", PASS, 11.6); }

        @Override
        protected void effect(double k, int t) {
            // der Streifen glüht Reihe für Reihe auf (echte Blöcke im Boden) und kühlt am Ende wieder ab
            int to = (int) Math.floor(-26 + 52.5 * ease(1.5, 3.8, k));
            for (; k > 1.5 && laid < Math.min(25, to); ) row(++laid, true);
            int off = (int) Math.floor(-26 + 52.5 * ease(8.7, 9.9, k));
            for (; k > 8.7 && cooled < Math.min(25, off); ) row(++cooled, false);
            if (k > 1.6 && k < PASS && t % 4 == 0) for (int i = 0; i < 6; i++)
                arena.particle(Particle.SMALL_FLAME, arena.rel(.5 + (arena.random.nextDouble() - .5) * 9, 1.1, -25 + arena.random.nextDouble() * (to + 26)), 1, .1, .1, .1, .01);
            double front = -25 + (k - PASS) / CROSS * 50;
            if (k >= PASS && k < PASS + CROSS + .1) {
                arena.particle(Particle.FLAME, arena.rel(.5, 1.6, Math.min(25, front)), 50, 2.4, .7, 1.2, .09);
                arena.particle(Particle.LAVA, arena.rel(.5, 1.4, Math.min(25, front)), 12, 2.4, .3, 1, 0);
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    double x = v.getX() - .5, side = x == 0 ? 1 : Math.signum(x);
                    if (v.getZ() > front || Math.abs(v.getZ()) > 25.5 || v.getY() > 6 || Math.abs(x) > 10 || !hit.add(p.getUniqueId())) continue;
                    if (Math.abs(x) <= 4.7) {
                        p.damage(6);
                        p.setFireTicks(Math.max(p.getFireTicks(), 60));
                        p.setVelocity(new Vector(side * .85, .5, .35));
                    } else {
                        // heiße Luft neben dem Streifen trägt hoch und setzt sanft ab
                        p.setVelocity(new Vector(side * .16, 1.35, .1));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 56, 0, false, false));
                        arena.particle(Particle.CLOUD, p.getLocation(), 14, .4, .2, .4, .08);
                        sound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, .8f, .8f);
                    }
                    p.setFallDistance(0);
                }
            }
            if (k > PASS + .3 && k < 8.7) {
                if (t % 3 == 0) arena.particle(Particle.FLAME, arena.rel(.5, 1.3, 0), 14, 2.4, .25, 13, .015);
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    if (Math.abs(v.getX() - .5) > 4.5 || Math.abs(v.getZ()) > 25 || v.getY() > 2.1 || t - burnt.getOrDefault(p.getUniqueId(), -99) < 12) continue;
                    burnt.put(p.getUniqueId(), t);
                    p.damage(2);
                    p.setFireTicks(Math.max(p.getFireTicks(), 40));
                }
            }
        }

        private void row(int z, boolean on) {
            for (int x = -4; x <= 4; x++) {
                Block b = arena.relBlock(x, 0, z);
                int c = (z - Math.abs(x) + 60) % 7;
                if (Math.abs(x) < 4 && c > 2) continue;
                if (!on) { arena.restoreTemp(b); continue; }
                if (!b.getType().isSolid()) continue;
                arena.setTemp(b, (Math.abs(x) == 4 ? Material.ORANGE_CONCRETE : c < 2 ? Material.SHROOMLIGHT : Material.MAGMA_BLOCK).createBlockData());
            }
        }

        @Override
        public void restore() {
            for (int z = -25; z <= 25; z++) row(z, false);
            super.restore();
        }
    }

    /** Asche, goldene Feder, Auferstehung: wer getroffen ist, schaut kurz zu und steht dann brennend wieder auf. */
    static final class Rebirth extends FilmEvent {
        private static final double RISE = 6.15, SAFE = 9.2;
        private Player who;
        private Location seat;
        private boolean ash, risen, done;

        Rebirth(SlotInstance a, Player who) {
            super(a, "wiedergeburt", 1.15, 11.8);
            if (who != null) take(who);
        }

        private void take(Player p) {
            who = p;
            ash = true;
            arena.shield(p, true);
            arena.rest(p, true);
        }

        @Override
        protected void effect(double k, int t) {
            if (t == 0) {
                if (who == null) for (Player p : fighters()) if (who == null || p.getHealth() < who.getHealth()) who = p;
                if (who == null) return;
                take(who);
                Location l = who.getLocation();
                if (l.getY() < arena.voidY() + 1) l = arena.rel(0, 1, 9);
                arena.particle(Particle.LARGE_SMOKE, l.clone().add(0, 1, 0), 40, .3, .6, .3, .02);
                arena.particle(Particle.LAVA, l.clone().add(0, 1, 0), 14, .3, .5, .3, 0);
                sound(l, Sound.ENTITY_GENERIC_EXTINGUISH_FIRE, .9f, .6f);
                for (Player v : arena.viewers()) if (v != who) v.hideEntity(arena.plugin(), who);
                seat = arena.rel(2.6, 1, 14.6);
                seat.setYaw(158);
                seat.setPitch(-6);
                who.setFireTicks(0);
                who.setFallDistance(0);
                who.setVelocity(new Vector());
                who.teleport(seat);
            }
            if (who == null || done) return;
            if (!who.isOnline() || who.isDead()) { finish(); return; }
            Location at = arena.rel(-.2, 1, 9);
            if (ash) {
                Location l = who.getLocation();
                if (l.distanceSquared(seat) > .12) { Location s = seat.clone(); s.setYaw(l.getYaw()); s.setPitch(l.getPitch()); who.teleport(s); }
                who.setFireTicks(0);
                if (k > 1.3 && k < 5 && t % 6 == 0) arena.particle(Particle.WHITE_ASH, at.clone().add(0, .5, 0), 8, .5, .3, .5, 0);
                if (k > 4.9 && k < RISE && t % 2 == 0) arena.particle(Particle.FLAME, at.clone().add(0, .3, 0), 6, .5, .1, .5, .03);
            }
            if (ash && k >= RISE) {
                ash = false;
                risen = true;
                Player foe = null;
                for (Player p : fighters()) if (p != who && (foe == null || p.getLocation().distanceSquared(at) < foe.getLocation().distanceSquared(at))) foe = p;
                Vector d = foe == null ? new Vector(0, 0, 1) : foe.getLocation().toVector().subtract(at.toVector());
                at.setDirection(d.setY(0).lengthSquared() < .01 ? new Vector(0, 0, 1) : d);
                who.teleport(at);
                arena.rest(who, false);
                show();
                var max = who.getAttribute(Attribute.MAX_HEALTH);
                double full = max == null ? 20 : max.getValue();
                who.setHealth(Math.min(full, Math.max(4, full * .3)));
                who.setVisualFire(TriState.TRUE);
                who.setVelocity(new Vector(0, .42, 0));
                arena.particle(Particle.FLAME, at.clone().add(0, 1, 0), 90, .4, .8, .4, .16);
                arena.particle(Particle.LAVA, at.clone().add(0, 1, 0), 24, .5, .5, .5, 0);
                for (Player p : fighters()) if (p != who && near(p, at, 5, 2, 4)) knock(p, at, .9, .45);
            }
            if (risen && t % 4 == 0) arena.particle(Particle.SMALL_FLAME, who.getLocation().add(0, 1, 0), 5, .35, .6, .35, .01);
            if (risen && k >= SAFE) finish();
        }

        private void show() { for (Player v : org.bukkit.Bukkit.getOnlinePlayers()) if (v != who) v.showEntity(arena.plugin(), who); }

        private void finish() {
            if (who == null || done) return;
            done = true;
            arena.rest(who, false);
            arena.shield(who, false);
            show();
            who.setVisualFire(TriState.NOT_SET);
            who.setFireTicks(0);
        }

        @Override
        public void restore() { finish(); super.restore(); }
    }
}
