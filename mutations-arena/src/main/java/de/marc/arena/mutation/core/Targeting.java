package de.marc.arena.mutation.core;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** Zielauswahl: Radius, Kegel, Blickrichtung, sichere Teleport-Punkte. */
public final class Targeting {

    private Targeting() {}

    public static <T extends LivingEntity> List<T> inRadius(List<T> candidates, Location center, double radius) {
        List<T> out = new ArrayList<>();
        double r2 = radius * radius;
        for (T p : candidates) {
            if (p.getWorld() != center.getWorld()) continue;
            if (Fx.center(p).distanceSquared(center) <= r2 || p.getLocation().distanceSquared(center) <= r2) out.add(p);
        }
        return out;
    }

    /** Gegner in einem Kegel vor dem Spieler (halber Öffnungswinkel in Grad), mit Sichtlinie. */
    public static <T extends LivingEntity> List<T> inCone(Player source, List<T> candidates, double range, double halfAngleDeg) {
        List<T> out = new ArrayList<>();
        Location eye = source.getEyeLocation();
        Vector look = eye.getDirection().normalize();
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        for (T p : candidates) {
            if (p.getWorld() != eye.getWorld()) continue;
            Vector to = Fx.center(p).toVector().subtract(eye.toVector());
            double dist = to.length();
            if (dist > range) continue;
            if (dist < 1.2 || to.normalize().dot(look) >= cos) {
                if (source.hasLineOfSight(p)) out.add(p);
            }
        }
        return out;
    }

    /** Gegner, auf den der Spieler am genauesten schaut (Toleranz in Grad), mit Sichtlinie. */
    public static <T extends LivingEntity> T looked(Player source, List<T> candidates, double range, double toleranceDeg) {
        Location eye = source.getEyeLocation();
        Vector look = eye.getDirection().normalize();
        T best = null;
        double bestAngle = Double.MAX_VALUE;
        for (T p : candidates) {
            if (p.getWorld() != eye.getWorld()) continue;
            Vector to = Fx.center(p).toVector().subtract(eye.toVector());
            double dist = to.length();
            if (dist > range) continue;
            double angle = Math.toDegrees(to.angle(look));
            double tol = toleranceDeg + (dist < 4 ? 15 : 0); // nah dran ist großzügiger
            if (angle <= tol && angle < bestAngle && source.hasLineOfSight(p)) {
                best = p;
                bestAngle = angle;
            }
        }
        return best;
    }

    /** Erster getroffener Block in Blickrichtung oder null. */
    public static Block lookedBlock(Player source, double range) {
        RayTraceResult r = source.getWorld().rayTraceBlocks(source.getEyeLocation(), source.getEyeLocation().getDirection(),
                range, FluidCollisionMode.NEVER, true);
        return r == null ? null : r.getHitBlock();
    }

    /** Zielpunkt in Blickrichtung: getroffener Block (obere Fläche) oder Punkt in max. Reichweite am Boden. */
    public static Location lookedGround(Player source, double range) {
        RayTraceResult r = source.getWorld().rayTraceBlocks(source.getEyeLocation(), source.getEyeLocation().getDirection(),
                range, FluidCollisionMode.ALWAYS, true);
        if (r != null) {
            Location hit = r.getHitPosition().toLocation(source.getWorld());
            return groundBelow(hit.add(0, 0.5, 0), 6);
        }
        return null;
    }

    /** Sucht von {@code from} abwärts festen Boden (bis {@code depth}); Ergebnis steht auf dem Boden. */
    public static Location groundBelow(Location from, int depth) {
        Location l = from.clone();
        for (int i = 0; i < depth * 2; i++) {
            Block below = l.clone().add(0, -0.1, 0).getBlock();
            if (!below.isPassable()) {
                l.setY(below.getY() + 1);
                return l;
            }
            l.add(0, -0.5, 0);
        }
        return from.clone();
    }

    /** Ist an dieser Stelle Platz für einen Spieler (Füße + Kopf frei)? */
    public static boolean free(Location feet) {
        return feet.getBlock().isPassable() && feet.clone().add(0, 1, 0).getBlock().isPassable();
    }

    /** Weitester sicherer Punkt in Blickrichtung bis {@code distance} (bleibt vor Wänden stehen). */
    public static Location blinkTarget(Player p, double distance) {
        Location start = p.getLocation();
        Vector dir = p.getEyeLocation().getDirection().normalize();
        Location best = start.clone();
        for (double d = 0.5; d <= distance; d += 0.5) {
            Location next = start.clone().add(dir.clone().multiply(d));
            if (!free(next)) break;
            best = next;
        }
        best.setYaw(start.getYaw());
        best.setPitch(start.getPitch());
        return best;
    }

    /** Punkt direkt hinter dem Ziel (aus dessen Sicht), falls frei – sonst neben dem Ziel. */
    public static Location behind(LivingEntity target, double distance) {
        Location t = target.getLocation();
        Vector back = t.getDirection().setY(0);
        if (back.lengthSquared() < 1e-4) back = new Vector(1, 0, 0);
        back.normalize().multiply(-distance);
        Location spot = t.clone().add(back);
        if (!free(spot)) spot = t.clone();
        spot.setDirection(t.toVector().subtract(spot.toVector()).setY(0).lengthSquared() < 1e-4 ? t.getDirection() : t.toVector().subtract(spot.toVector()));
        return spot;
    }

    /** Steht der Angreifer hinter dem Opfer (Rückentreffer)? */
    public static boolean isBehind(LivingEntity attacker, LivingEntity victim) {
        Vector facing = victim.getLocation().getDirection().setY(0);
        Vector toAttacker = attacker.getLocation().toVector().subtract(victim.getLocation().toVector()).setY(0);
        if (facing.lengthSquared() < 1e-4 || toAttacker.lengthSquared() < 1e-4) return false;
        return facing.normalize().dot(toAttacker.normalize()) < -0.35;
    }

    /** Steht der Angreifer vor dem Opfer (im Blickfeld ±60°)? */
    public static boolean isInFront(LivingEntity attacker, LivingEntity victim) {
        Vector facing = victim.getLocation().getDirection().setY(0);
        Vector toAttacker = attacker.getLocation().toVector().subtract(victim.getLocation().toVector()).setY(0);
        if (facing.lengthSquared() < 1e-4 || toAttacker.lengthSquared() < 1e-4) return true;
        return facing.normalize().dot(toAttacker.normalize()) > 0.5;
    }

    public static boolean onGround(LivingEntity p) {
        return !p.getLocation().clone().add(0, -0.2, 0).getBlock().isPassable();
    }

    /** Horizontaler Abstand zur Arena-Mitte. */
    public static double flatDistance(Location a, Location b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
