package de.marc.arena.mutation.core;

import de.marc.arena.api.GameContext;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * Zusätzliche Vanilla-Pfeile, die Mutationen abfeuern. Sie werden markiert, damit andere
 * "Extra-Pfeil"-Mutationen sie nicht erneut vervielfachen (keine Kettenreaktion).
 */
public final class Projectiles {

    private Projectiles() {}

    private static NamespacedKey key(GameContext ctx) { return new NamespacedKey(ctx.plugin(), "mutation_extra"); }

    public static boolean isExtra(GameContext ctx, Projectile p) {
        return p.getPersistentDataContainer().has(key(ctx), PersistentDataType.BYTE);
    }

    /** Feuert einen markierten Pfeil ab (nicht aufsammelbar). */
    public static Arrow extraArrow(GameContext ctx, Player owner, Vector velocity, double damage) {
        Arrow arrow = owner.launchProjectile(Arrow.class, velocity, a -> {
            a.getPersistentDataContainer().set(key(ctx), PersistentDataType.BYTE, (byte) 1);
            a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            a.setDamage(damage);
        });
        ctx.registerTemporary(arrow);
        return arrow;
    }
}
