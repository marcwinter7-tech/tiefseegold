package de.marc.arena.mutation.core;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.function.Consumer;

/** Partikel, Sounds, Formen und Trank-Effekte. */
public final class Fx {

    private Fx() {}

    // ---------------------------------------------------------------- Sound

    public static void sound(Location at, Sound sound, float volume, float pitch) {
        at.getWorld().playSound(at, sound, volume, pitch);
    }

    public static void sound(Location at, Sound sound, float pitch) { sound(at, sound, 1f, pitch); }

    // ---------------------------------------------------------------- Partikel

    public static void particle(Location at, Particle particle, int count, double spread, double speed) {
        at.getWorld().spawnParticle(particle, at, count, spread, spread, spread, speed);
    }

    public static void particle(Location at, Particle particle, int count, double dx, double dy, double dz, double speed) {
        at.getWorld().spawnParticle(particle, at, count, dx, dy, dz, speed);
    }

    public static void dust(Location at, Color color, float size, int count, double spread) {
        at.getWorld().spawnParticle(Particle.DUST, at, count, spread, spread, spread, 0, new Particle.DustOptions(color, size));
    }

    public static void blockDust(Location at, Material block, int count, double spread) {
        at.getWorld().spawnParticle(Particle.BLOCK, at, count, spread, spread, spread, 0, block.createBlockData());
    }

    public static void item(Location at, Material item, int count, double spread, double speed) {
        at.getWorld().spawnParticle(Particle.ITEM, at, count, spread, spread, spread, speed, new org.bukkit.inventory.ItemStack(item));
    }

    // ---------------------------------------------------------------- Formen

    /** Ruft {@code at} für Punkte auf einer Linie von a nach b auf. */
    public static void line(Location a, Location b, double step, Consumer<Location> at) {
        Vector dir = b.toVector().subtract(a.toVector());
        double len = dir.length();
        if (len < 1e-6) { at.accept(a.clone()); return; }
        dir.normalize().multiply(step);
        Location p = a.clone();
        for (double d = 0; d <= len; d += step) {
            at.accept(p.clone());
            p.add(dir);
        }
    }

    /** Waagerechter Kreis. */
    public static void ring(Location center, double radius, int points, Consumer<Location> at) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            at.accept(center.clone().add(Math.cos(a) * radius, 0, Math.sin(a) * radius));
        }
    }

    /** Punkte auf einer Kugeloberfläche (Fibonacci-Verteilung). */
    public static void sphere(Location center, double radius, int points, Consumer<Location> at) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < points; i++) {
            double y = 1 - (i / (double) (points - 1)) * 2;
            double r = Math.sqrt(1 - y * y);
            double t = golden * i;
            at.accept(center.clone().add(Math.cos(t) * r * radius, y * radius, Math.sin(t) * r * radius));
        }
    }

    /** Spirale nach oben (z. B. für Buffs). */
    public static void helix(Location base, double radius, double height, int points, double turns, Consumer<Location> at) {
        for (int i = 0; i < points; i++) {
            double f = i / (double) points;
            double a = f * Math.PI * 2 * turns;
            at.accept(base.clone().add(Math.cos(a) * radius, f * height, Math.sin(a) * radius));
        }
    }

    /** Zickzack-Blitz zwischen zwei Punkten. */
    public static void bolt(Location a, Location b, Color color) {
        Vector dir = b.toVector().subtract(a.toVector());
        int segments = Math.max(3, (int) (dir.length() / 1.2));
        Location prev = a.clone();
        for (int i = 1; i <= segments; i++) {
            Location next = a.clone().add(dir.clone().multiply(i / (double) segments));
            if (i < segments) next.add((Math.random() - .5) * .6, (Math.random() - .5) * .6, (Math.random() - .5) * .6);
            line(prev, next, 0.25, p -> dust(p, color, 0.9f, 1, 0));
            prev = next;
        }
        particle(b, Particle.ELECTRIC_SPARK, 12, 0.3, 0.1);
    }

    /** Typisches Treffer-Feedback am Ziel. */
    public static void hit(LivingEntity target, Color color) {
        Location l = target.getLocation().add(0, target.getHeight() * 0.6, 0);
        dust(l, color, 1.3f, 10, 0.3);
    }

    // ---------------------------------------------------------------- Effekte

    public static void potion(LivingEntity e, PotionEffectType type, int ticks, int amplifier) {
        e.addPotionEffect(new PotionEffect(type, ticks, amplifier, false, true, true));
    }

    public static void potionQuiet(LivingEntity e, PotionEffectType type, int ticks, int amplifier) {
        e.addPotionEffect(new PotionEffect(type, ticks, amplifier, false, false, true));
    }

    public static double maxHealth(LivingEntity e) {
        AttributeInstance a = e.getAttribute(Attribute.MAX_HEALTH);
        return a == null ? 20 : a.getValue();
    }

    public static double healthPct(LivingEntity e) {
        return e.getHealth() / Math.max(1, maxHealth(e));
    }

    public static Location center(LivingEntity e) {
        return e.getLocation().add(0, e.getHeight() * 0.5, 0);
    }

    public static Color rgb(int hex) { return Color.fromRGB(hex); }
}
