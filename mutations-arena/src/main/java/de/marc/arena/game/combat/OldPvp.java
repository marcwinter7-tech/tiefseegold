package de.marc.arena.game.combat;

import de.marc.arena.game.Keys;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

/** Altes PvP: kein Schlag-Cooldown (sehr hohes Angriffstempo), klassischer Treffer-Takt. */
public final class OldPvp {

    private OldPvp() {}

    public static void enable(Player player, double attackSpeed, int noDamageTicks) {
        AttributeInstance inst = player.getAttribute(Attribute.ATTACK_SPEED);
        if (inst != null) {
            if (inst.getModifier(Keys.OLD_PVP) != null) inst.removeModifier(Keys.OLD_PVP);
            double amount = attackSpeed - inst.getBaseValue();
            if (amount > 0) {
                inst.addTransientModifier(new AttributeModifier(Keys.OLD_PVP, amount,
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
            }
        }
        player.setMaximumNoDamageTicks(noDamageTicks);
    }

    public static void disable(Player player) {
        StatApplier.remove(player, Attribute.ATTACK_SPEED, Keys.OLD_PVP);
        player.setMaximumNoDamageTicks(20);
    }
}
