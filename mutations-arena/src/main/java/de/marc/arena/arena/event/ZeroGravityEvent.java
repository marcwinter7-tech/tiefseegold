package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Arena-Laune „Schwerelosigkeit“: 10 s geringe Schwerkraft (Gravity-Attribut), End-Rod-Funken schweben. */
public final class ZeroGravityEvent extends ArenaEvent {
    private static final int WARN = 24, FLOAT = 200;
    private static final NamespacedKey KEY = new NamespacedKey("mutationsarena", "schwerelos");
    private final Set<UUID> touched = new HashSet<>();

    public ZeroGravityEvent(SlotInstance arena) {
        super(arena);
        present("schwerelos", WARN, FLOAT);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) return true;
        int s = t - WARN;
        if (s == 0) arena.setFlag("schwerelos", true);
        if (s % 10 == 0) for (Player p : arena.fighters()) {
            AttributeInstance g = p.getAttribute(Attribute.GRAVITY);
            if (g == null || g.getModifier(KEY) != null) continue;
            g.addTransientModifier(new AttributeModifier(KEY, -0.7, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
            touched.add(p.getUniqueId());
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        }
        if (s % 3 == 0) for (Player p : arena.viewers())
            p.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 6, 6, 2.5, 6, 0.02);
        if (s >= FLOAT) { restore(); return false; }
        return true;
    }

    @Override
    public void restore() {
        arena.setFlag("schwerelos", false);
        for (UUID id : touched) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p == null) continue;
            AttributeInstance g = p.getAttribute(Attribute.GRAVITY);
            if (g != null) g.removeModifier(KEY);
        }
        touched.clear();
    }
}
