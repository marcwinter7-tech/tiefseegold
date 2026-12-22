package de.marc.arena.game.combat;

import de.marc.arena.api.PlayerStats;
import de.marc.arena.api.StatType;
import de.marc.arena.game.Keys;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

/**
 * Überträgt Attribut-Stats auf den Spieler. Immer relativ zum Basiswert über eigene, transiente
 * AttributeModifier (werden nicht gespeichert – nach Absturz bleiben keine Reste).
 */
public final class StatApplier {

    private StatApplier() {}

    /** Zusätzliche Grund-Leben im Match (aus der Config, z. B. +10 für 15 Herzen). */
    public static double bonusHealth = 0;

    public static void apply(Player player, PlayerStats stats) {
        set(player, Attribute.MAX_HEALTH, StatType.MAX_HEALTH, Math.max(-18, bonusHealth + stats.get(StatType.MAX_HEALTH)), AttributeModifier.Operation.ADD_NUMBER);
        set(player, Attribute.MOVEMENT_SPEED, StatType.MOVE_SPEED, clamp(stats.get(StatType.MOVE_SPEED), -0.9, 3), AttributeModifier.Operation.ADD_SCALAR);
        // größer: nur für die anderen (eigene Sicht und Reichweite bleiben normal) · kleiner: wirklich kleiner
        double size = clamp(stats.get(StatType.SIZE), -0.8, 4);
        boolean view = size > 0 && GiantView.available(player);
        set(player, Attribute.SCALE, StatType.SIZE, view ? 0 : size, AttributeModifier.Operation.ADD_SCALAR);
        GiantView.set(player, view ? size : 0);
        set(player, Attribute.JUMP_STRENGTH, StatType.JUMP_STRENGTH, clamp(stats.get(StatType.JUMP_STRENGTH), -0.95, 3), AttributeModifier.Operation.ADD_SCALAR);
        set(player, Attribute.ATTACK_KNOCKBACK, StatType.ATTACK_KNOCKBACK, clamp(stats.get(StatType.ATTACK_KNOCKBACK), -1, 5), AttributeModifier.Operation.ADD_NUMBER);
        set(player, Attribute.KNOCKBACK_RESISTANCE, StatType.KNOCKBACK_RESIST, clamp(stats.get(StatType.KNOCKBACK_RESIST), -1, 1), AttributeModifier.Operation.ADD_NUMBER);
        double max = maxHealth(player);
        if (!player.isDead() && player.getHealth() > max) player.setHealth(max);
    }

    /** Entfernt alle Stat-Modifikatoren des Plugins. */
    public static void clear(Player player) {
        remove(player, Attribute.MAX_HEALTH, Keys.stat(StatType.MAX_HEALTH));
        remove(player, Attribute.MOVEMENT_SPEED, Keys.stat(StatType.MOVE_SPEED));
        remove(player, Attribute.SCALE, Keys.stat(StatType.SIZE));
        GiantView.set(player, 0);
        remove(player, Attribute.JUMP_STRENGTH, Keys.stat(StatType.JUMP_STRENGTH));
        remove(player, Attribute.ATTACK_KNOCKBACK, Keys.stat(StatType.ATTACK_KNOCKBACK));
        remove(player, Attribute.KNOCKBACK_RESISTANCE, Keys.stat(StatType.KNOCKBACK_RESIST));
        double max = maxHealth(player);
        if (!player.isDead() && player.getHealth() > max) player.setHealth(max);
    }

    /** Entfernt ALLE Attribut-Modifikatoren des Plugin-Namespace (auch die der Mutationen) – nur bei Match-Ende/Reset. */
    public static void clearPluginModifiers(Player player) {
        GiantView.set(player, 0);
        String ns = Keys.namespace();
        for (Attribute attribute : org.bukkit.Registry.ATTRIBUTE) {
            AttributeInstance inst = player.getAttribute(attribute);
            if (inst == null) continue;
            for (AttributeModifier mod : new java.util.ArrayList<>(inst.getModifiers())) {
                if (mod.getKey().getNamespace().equals(ns)) inst.removeModifier(mod);
            }
        }
        double max = maxHealth(player);
        if (!player.isDead() && player.getHealth() > max) player.setHealth(max);
    }

    public static double maxHealth(Player player) {
        AttributeInstance inst = player.getAttribute(Attribute.MAX_HEALTH);
        return inst == null ? 20 : Math.max(1, inst.getValue());
    }

    private static void set(Player player, Attribute attribute, StatType type, double value, AttributeModifier.Operation op) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst == null) return;
        NamespacedKey key = Keys.stat(type);
        AttributeModifier existing = inst.getModifier(key);
        if (Math.abs(value) < 1e-9) {
            if (existing != null) inst.removeModifier(key);
            return;
        }
        if (existing != null) {
            if (Math.abs(existing.getAmount() - value) < 1e-9 && existing.getOperation() == op) return;
            inst.removeModifier(key);
        }
        inst.addTransientModifier(new AttributeModifier(key, value, op, EquipmentSlotGroup.ANY));
    }

    static void remove(Player player, Attribute attribute, NamespacedKey key) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst != null && inst.getModifier(key) != null) inst.removeModifier(key);
    }

    private static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
}
