package de.marc.arena.game.combat;

import de.marc.arena.game.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Unsichtbar heißt unsichtbar: Rüstung und Gegenstände in den Händen sehen andere währenddessen auch nicht. */
public final class InvisibleGear {

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND};
    private final Map<EquipmentSlot, ItemStack> nothing = new EnumMap<>(EquipmentSlot.class);
    private final Set<UUID> hidden = new HashSet<>();
    private final GameManager manager;

    public InvisibleGear(GameManager manager) {
        this.manager = manager;
        for (EquipmentSlot s : SLOTS) nothing.put(s, new ItemStack(Material.AIR));
        Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 1L, 1L);
    }

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            boolean hide = p.hasPotionEffect(PotionEffectType.INVISIBILITY) && manager.inArenaWorld(p);
            if (hide) {
                if (hidden.add(p.getUniqueId())) p.setArrowsInBody(0);
                // jeden Tick: der Server schickt beim Waffenwechsel die echte Ausrüstung neu
                send(p, nothing);
            } else if (hidden.remove(p.getUniqueId())) {
                Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
                for (EquipmentSlot s : SLOTS) real.put(s, p.getInventory().getItem(s));
                send(p, real);
            }
        }
        hidden.removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    private static void send(Player p, Map<EquipmentSlot, ItemStack> gear) {
        for (Player v : p.getWorld().getPlayers()) if (v != p && v.canSee(p)) v.sendEquipmentChange(p, gear);
    }
}
