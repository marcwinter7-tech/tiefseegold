package de.marc.arena.mutation.core;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** Bewegung: Dashes, Rückstoß, Ziehen, Hochschleudern. Werte sind gedeckelt, damit nichts "wegteleportiert". */
public final class Motion {

    private Motion() {}

    private static final double MAX = 3.5;

    public static Vector clamp(Vector v) {
        if (!Double.isFinite(v.getX()) || !Double.isFinite(v.getY()) || !Double.isFinite(v.getZ())) return new Vector();
        if (v.length() > MAX) v.normalize().multiply(MAX);
        return v;
    }

    /** Dash in Blickrichtung (waagerecht), mit etwas Auftrieb. */
    public static void dash(LivingEntity e, double power, double up) {
        Vector dir = e.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 1e-4) dir = new Vector(0, 0, 1);
        dir.normalize().multiply(power).setY(up);
        e.setVelocity(clamp(dir));
        e.setFallDistance(0);
    }

    /** Dash in exakte Blickrichtung (auch nach oben/unten). */
    public static void dashLook(LivingEntity e, double power) {
        e.setVelocity(clamp(e.getLocation().getDirection().normalize().multiply(power)));
        e.setFallDistance(0);
    }

    /** Stößt das Ziel von {@code from} weg. */
    public static void knockAway(Entity target, Location from, double horizontal, double up) {
        Vector v = target.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 1e-4) v = new Vector(Math.random() - .5, 0, Math.random() - .5);
        v.normalize().multiply(horizontal).setY(up);
        target.setVelocity(clamp(target.getVelocity().multiply(0.2).add(v)));
    }

    /** Zieht das Ziel zu {@code to} hin. */
    public static void pull(Entity target, Location to, double power, double up) {
        Vector v = to.toVector().subtract(target.getLocation().toVector());
        double dist = v.length();
        if (dist < 0.3) return;
        v.normalize().multiply(Math.min(power, 0.35 + dist * 0.18)).setY(up);
        target.setVelocity(clamp(v));
    }

    /** Sanftes Ziehen für Sog-Effekte pro Tick. */
    public static void suck(Entity target, Location to, double strength) {
        Vector v = to.toVector().subtract(target.getLocation().toVector());
        if (v.lengthSquared() < 0.25) return;
        v.normalize().multiply(strength);
        target.setVelocity(clamp(target.getVelocity().multiply(0.6).add(v)));
    }

    public static void launchUp(Entity target, double up) {
        Vector v = target.getVelocity();
        v.setY(Math.max(v.getY(), 0) + up);
        target.setVelocity(clamp(v));
    }

    /** Sprungkraft-Vektor, der grob {@code height} Blöcke hoch trägt. */
    public static double upFor(double height) {
        return Math.min(2.2, 0.42 * Math.sqrt(Math.max(0.5, height) / 1.25));
    }

    // ---------------------------------------------------------------- Waffen-Erkennung (hier, weil klein)

    public static boolean isSword(ItemStack item) { return item != null && item.getType().name().endsWith("_SWORD"); }

    public static boolean isAxe(ItemStack item) { return item != null && item.getType().name().endsWith("_AXE"); }

    public static boolean isMace(ItemStack item) { return item != null && item.getType() == Material.MACE; }

    public static boolean isTrident(ItemStack item) { return item != null && item.getType() == Material.TRIDENT; }

    public static boolean isEmptyHand(ItemStack item) { return item == null || item.getType().isAir(); }
}
