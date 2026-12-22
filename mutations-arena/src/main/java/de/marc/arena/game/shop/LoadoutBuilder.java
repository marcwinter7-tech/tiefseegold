package de.marc.arena.game.shop;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Side;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Baut aus dem Loadout das Kampf-Inventar und sammelt nach der Runde übrige Verbrauchsgüter ein. */
public final class LoadoutBuilder {

    /** Gesamtschaden (inkl. 1 Grundschaden) wie im alten PvP. */
    private static final double[] SWORD_DAMAGE = {4, 5, 6, 7, 8};
    private static final double[] AXE_DAMAGE = {6, 7, 8, 9};
    private static final double SWORD_SPEED = 1.6, AXE_SPEED = 1.25, MACE_DAMAGE = 7, MACE_SPEED = 1.0, TRIDENT_DAMAGE = 7, TRIDENT_SPEED = 1.4;

    private final ShopCatalog catalog;
    private final double attackSpeed;

    public LoadoutBuilder(ShopCatalog catalog, double attackSpeed) {
        this.catalog = catalog;
        this.attackSpeed = attackSpeed;
    }

    public void equip(ArenaPlayer ap, Player player) {
        Loadout l = ap.loadout();
        Side.Color color = ap.side() == null ? null : ap.side().color();
        PlayerInventory inv = player.getInventory();
        inv.clear();
        player.setItemOnCursor(null);

        // Rüstung
        inv.setHelmet(armor(l, ShopCatalog.HELMET, color));
        inv.setChestplate(armor(l, ShopCatalog.CHEST, color));
        inv.setLeggings(armor(l, ShopCatalog.LEGS, color));
        inv.setBoots(armor(l, ShopCatalog.BOOTS, color));

        de.marc.arena.game.combat.ShieldService.reset(player);
        if (l.has(ShopCatalog.SHIELD)) inv.setItemInOffHand(gear(shield(l, color)));

        List<ItemStack> hotbar = new ArrayList<>();
        List<ItemStack> extra = new ArrayList<>();
        int sword = Math.max(1, l.level(ShopCatalog.SWORD));
        hotbar.add(weapon(catalog.get(ShopCatalog.SWORD).icon(sword), SWORD_DAMAGE[Math.min(sword, 5) - 1], SWORD_SPEED, l, true));
        if (l.has(ShopCatalog.AXE)) {
            int axe = Math.min(4, l.level(ShopCatalog.AXE));
            hotbar.add(weapon(catalog.get(ShopCatalog.AXE).icon(axe), AXE_DAMAGE[axe - 1], AXE_SPEED, l, true));
        }
        if (l.has(ShopCatalog.MACE)) hotbar.add(weapon(Material.MACE, MACE_DAMAGE, MACE_SPEED, l, false));
        if (l.has(ShopCatalog.TRIDENT)) hotbar.add(weapon(Material.TRIDENT, TRIDENT_DAMAGE, TRIDENT_SPEED, l, false));
        if (l.has(ShopCatalog.BOW)) hotbar.add(ranged(Material.BOW, l));
        if (l.has(ShopCatalog.CROSSBOW)) hotbar.add(ranged(Material.CROSSBOW, l));
        if (l.has(ShopCatalog.ROD)) hotbar.add(gear(Items.of(Material.FISHING_ROD).name("<white>Angel").unbreakable().hideAll().build()));

        for (ShopItem item : catalog.all()) {
            if (item.kind() != ShopItem.Kind.CONSUMABLE) continue;
            int count = l.consumable(item.id());
            if (count <= 0) continue;
            ItemStack stack = item.create(1, color);
            if (stack == null) continue;
            boolean isArrow = stack.getType() == Material.ARROW || stack.getType() == Material.TIPPED_ARROW || stack.getType() == Material.SPECTRAL_ARROW;
            int max = Math.max(1, stack.getMaxStackSize());
            while (count > 0) {
                int n = Math.min(max, count);
                ItemStack s = stack.clone();
                s.setAmount(n);
                (isArrow ? extra : hotbar).add(s);
                count -= n;
            }
        }

        int abilities = 0;
        for (Mutation m : ap.mutations()) if (m.kind() == MutationKind.ACTIVE) abilities++;
        int freeHotbar = Math.max(3, 9 - abilities);
        int slot = 0;
        List<ItemStack> overflow = new ArrayList<>();
        for (ItemStack s : hotbar) {
            if (slot < freeHotbar) inv.setItem(slot++, s);
            else overflow.add(s);
        }
        overflow.addAll(extra);
        int main = 9;
        for (ItemStack s : overflow) {
            while (main < 36 && inv.getItem(main) != null) main++;
            if (main < 36) inv.setItem(main++, s); else inv.addItem(s);
        }
        inv.setHeldItemSlot(0);
    }

    private ItemStack weapon(Material material, double totalDamage, double speed, Loadout l, boolean melee) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(Keys.WEAPON_DAMAGE, totalDamage - 1,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        if (speed > 0) {
            meta.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(Keys.WEAPON_SPEED, speed - attackSpeed,
                    AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        }
        int sharp = l.level(ShopCatalog.SHARPNESS);
        if (sharp > 0 && material != Material.MACE) meta.addEnchant(Enchantment.SHARPNESS, sharp, true);
        if (melee) {
            int fire = l.level(ShopCatalog.FIRE_ASPECT);
            if (fire > 0) meta.addEnchant(Enchantment.FIRE_ASPECT, fire, true);
            if (material.name().endsWith("_SWORD")) {
                int kb = l.level(ShopCatalog.KNOCKBACK);
                if (kb > 0) meta.addEnchant(Enchantment.KNOCKBACK, kb, true);
            }
        }
        if (material == Material.MACE) {
            if (l.level(ShopCatalog.DENSITY) > 0) meta.addEnchant(Enchantment.DENSITY, l.level(ShopCatalog.DENSITY), true);
            if (l.level(ShopCatalog.BREACH) > 0) meta.addEnchant(Enchantment.BREACH, l.level(ShopCatalog.BREACH), true);
        }
        if (material == Material.MACE && l.level(ShopCatalog.WIND_BURST) > 0) meta.addEnchant(Enchantment.WIND_BURST, l.level(ShopCatalog.WIND_BURST), true);
        if (material == Material.TRIDENT && l.level(ShopCatalog.LOYALTY) > 0) {
            meta.addEnchant(Enchantment.LOYALTY, l.level(ShopCatalog.LOYALTY), true);
        }
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(Text.lore("<gray>Schaden: <white>" + Text.num(totalDamage) + (material == Material.MACE ? " <gray>+ Fallbonus" : "")));
        lore.add(Text.lore("<gray>Tempo: <white>" + (speed > 0 ? Text.num(speed) + " Schläge/s" : "klassisch (kein Cooldown)")));
        meta.lore(lore);
        item.setItemMeta(meta);
        return gear(item);
    }

    private ItemStack ranged(Material material, Loadout l) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (material == Material.BOW) {
            if (l.level(ShopCatalog.POWER) > 0) meta.addEnchant(Enchantment.POWER, l.level(ShopCatalog.POWER), true);
            if (l.level(ShopCatalog.PUNCH) > 0) meta.addEnchant(Enchantment.PUNCH, l.level(ShopCatalog.PUNCH), true);
            if (l.level(ShopCatalog.FLAME) > 0) meta.addEnchant(Enchantment.FLAME, 1, true);
        } else {
            if (l.level(ShopCatalog.QUICK_CHARGE) > 0) meta.addEnchant(Enchantment.QUICK_CHARGE, l.level(ShopCatalog.QUICK_CHARGE), true);
            if (l.level(ShopCatalog.MULTISHOT) > 0) meta.addEnchant(Enchantment.MULTISHOT, 1, true);
            if (l.level(ShopCatalog.PIERCING) > 0) meta.addEnchant(Enchantment.PIERCING, l.level(ShopCatalog.PIERCING), true);
        }
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        item.setItemMeta(meta);
        return gear(item);
    }

    private ItemStack armor(Loadout l, String id, Side.Color color) {
        int level = l.level(id);
        if (level <= 0) return null;
        ItemStack item = new ItemStack(catalog.get(id).icon(level));
        ItemMeta meta = item.getItemMeta();
        int prot = l.level(ShopCatalog.PROTECTION);
        if (prot > 0) meta.addEnchant(Enchantment.PROTECTION, prot, true);
        switch (id) {
            case ShopCatalog.HELMET -> enchant(meta, Enchantment.FIRE_PROTECTION, l.level(ShopCatalog.FIRE_PROT));
            case ShopCatalog.CHEST -> {
                enchant(meta, Enchantment.PROJECTILE_PROTECTION, l.level(ShopCatalog.PROJECTILE_PROT));
                enchant(meta, Enchantment.THORNS, l.level(ShopCatalog.THORNS));
            }
            case ShopCatalog.LEGS -> enchant(meta, Enchantment.BLAST_PROTECTION, l.level(ShopCatalog.BLAST_PROT));
            default -> {}
        }
        if (id.equals(ShopCatalog.BOOTS) && l.level(ShopCatalog.FEATHER) > 0) {
            meta.addEnchant(Enchantment.FEATHER_FALLING, l.level(ShopCatalog.FEATHER), true);
        }
        if (meta instanceof LeatherArmorMeta lm && color != null) {
            lm.setColor(Color.fromRGB(color.text.value()));
            meta.addItemFlags(ItemFlag.HIDE_DYE);
        }
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        item.setItemMeta(meta);
        return gear(item);
    }

    private static void enchant(ItemMeta meta, Enchantment e, int level) {
        if (level > 0) meta.addEnchant(e, level, true);
    }

    /** Schild für die Nebenhand; der Haltbarkeitsbalken zeigt die Schild-Energie (siehe ShieldService). */
    private ItemStack shield(Loadout l, Side.Color color) {
        ItemStack item = new ItemStack(Material.SHIELD);
        ItemMeta meta = item.getItemMeta();
        int level = l.level(ShopCatalog.SHIELD);
        meta.customName(Text.name("<white><bold>Schild</bold> <gray>" + catalog.get(ShopCatalog.SHIELD).levelName(level)));
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(Text.lore("<gray>Rechtsklick halten: blocken"));
        lore.add(Text.lore("<gray>Haltbarkeit: <white>" + Text.num(de.marc.arena.game.combat.ShieldService.capacity(level)) + " Schaden"));
        lore.add(Text.lore("<gray>Zerbrochen: <white>" + de.marc.arena.game.combat.ShieldService.breakTicks(level) / 20 + " s Pause"));
        meta.lore(lore);
        if (meta instanceof org.bukkit.inventory.meta.Damageable d) d.setMaxDamage(de.marc.arena.game.combat.ShieldService.BAR);
        if (color != null && meta instanceof org.bukkit.inventory.meta.ShieldMeta sm) sm.setBaseColor(org.bukkit.DyeColor.valueOf(color.wool.name().replace("_WOOL", "")));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack gear(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(Keys.GEAR, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    /** Liest übrige Verbrauchsgüter aus dem Inventar zurück ins Loadout. */
    public void harvest(ArenaPlayer ap, Player player) {
        Map<String, Integer> counts = new HashMap<>();
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack s : player.getInventory().getContents()) if (s != null) all.add(s);
        ItemStack cursor = player.getItemOnCursor();
        if (cursor != null) all.add(cursor);
        for (ItemStack s : all) {
            String id = Items.tag(s, Keys.CONSUMABLE);
            if (id != null) counts.merge(id, s.getAmount(), Integer::sum);
        }
        for (ShopItem item : catalog.all()) {
            if (item.kind() != ShopItem.Kind.CONSUMABLE) continue;
            ap.loadout().setConsumable(item.id(), Math.min(item.maxCount(), counts.getOrDefault(item.id(), 0)));
        }
    }
}
