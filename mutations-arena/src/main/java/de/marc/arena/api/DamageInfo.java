package de.marc.arena.api;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.jetbrains.annotations.Nullable;

/**
 * Veränderbare Beschreibung eines Treffers, die durch die Mutations-Hooks gereicht wird.
 * Siehe DESIGN.md "Schadens-Pipeline" für die Reihenfolge.
 */
public final class DamageInfo {

    private final @Nullable Player attacker;
    private final LivingEntity victim;
    private final @Nullable Projectile projectile;
    /** Schaden durch eine Fähigkeit ({@link GameContext#dealDamage}), Dornen usw. Löst keine onAttack-Hooks aus. */
    private final boolean ability;
    /** Schaden von einer beschworenen Kreatur des Angreifers. */
    private final boolean summon;
    private final String reason;

    private double damage;
    private boolean critical;
    private boolean trueDamage;
    private boolean cancelled;

    public DamageInfo(@Nullable Player attacker, LivingEntity victim, @Nullable Projectile projectile,
                      double damage, boolean ability, boolean summon, boolean trueDamage, String reason) {
        this.attacker = attacker;
        this.victim = victim;
        this.projectile = projectile;
        this.damage = damage;
        this.ability = ability;
        this.summon = summon;
        this.trueDamage = trueDamage;
        this.reason = reason;
    }

    public @Nullable Player attacker() { return attacker; }
    public LivingEntity victim() { return victim; }
    /** Das Opfer als Spieler oder null, wenn es kein Spieler ist. */
    public @Nullable Player victimPlayer() { return victim instanceof Player p ? p : null; }
    public @Nullable Projectile projectile() { return projectile; }
    public boolean isProjectile() { return projectile != null; }
    public boolean isMelee() { return projectile == null && !ability && !summon; }
    public boolean isAbility() { return ability; }
    public boolean isSummon() { return summon; }
    public String reason() { return reason; }

    public double damage() { return damage; }
    public void setDamage(double damage) { this.damage = Math.max(0, damage); }
    public void addDamage(double amount) { setDamage(damage + amount); }
    public void multiplyDamage(double factor) { setDamage(damage * factor); }

    public boolean isCritical() { return critical; }
    public void setCritical(boolean critical) { this.critical = critical; }

    /** Wahrer Schaden ignoriert DAMAGE_REDUCTION (Rüstung wirkt trotzdem). */
    public boolean isTrueDamage() { return trueDamage; }
    public void setTrueDamage(boolean trueDamage) { this.trueDamage = trueDamage; }

    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
}
