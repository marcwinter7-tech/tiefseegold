package de.marc.arena.mutation.core;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.GameContext;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Locale;

/** Kleine Abfragen rund um Treffer und Zustände. */
public final class Checks {

    private Checks() {}

    /**
     * Umgebungsfeuer: Feuer, Lava, Brennen oder Feuerring. Der Kern übergibt dafür keinen Angreifer;
     * wir prüfen den Grund-Text (falls vorhanden), Brennen/Lava am Besitzer und die Ring-Position.
     */
    public static boolean isFireLike(GameContext ctx, Player owner, DamageInfo info) {
        if (info.attacker() != null || info.isAbility()) return false;
        String r = info.reason() == null ? "" : info.reason().toLowerCase(Locale.ROOT);
        if (r.contains("fire") || r.contains("feuer") || r.contains("lava") || r.contains("ring") || r.contains("burn") || r.contains("hot")) return true;
        if (owner.getFireTicks() > 0) return true;
        Material at = owner.getLocation().getBlock().getType();
        if (at == Material.LAVA || at == Material.FIRE || at == Material.SOUL_FIRE) return true;
        return outsideRing(ctx, owner);
    }

    public static boolean outsideRing(GameContext ctx, Player owner) {
        double r = ctx.ringRadius(owner);
        return r > 0 && Targeting.flatDistance(owner.getLocation(), ctx.arenaCenter(owner)) > r + 0.3;
    }

    public static boolean isFall(DamageInfo info) {
        if (info.attacker() != null || info.isAbility()) return false;
        String r = info.reason() == null ? "" : info.reason().toLowerCase(Locale.ROOT);
        return r.contains("fall");
    }

    /** Spieler ist in der Luft (nicht auf festem Boden, nicht im Wasser). */
    public static boolean airborne(LivingEntity p) {
        return !Targeting.onGround(p) && !p.isInWater() && !p.isClimbing();
    }

    public static boolean falling(LivingEntity p) {
        return airborne(p) && p.getFallDistance() > 0.4f;
    }

    public static boolean alive(LivingEntity e) { return e != null && e.isValid() && !e.isDead(); }
}
