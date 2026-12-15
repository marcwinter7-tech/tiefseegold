package de.marc.arena.game.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** Kleiner Builder für Menü- und Ausrüstungs-Items. */
public final class Items {

    private final ItemStack stack;
    private final ItemMeta meta;
    private final List<Component> lore = new ArrayList<>();

    private Items(Material material, int amount) {
        this.stack = new ItemStack(material, Math.max(1, amount));
        this.meta = stack.getItemMeta();
    }

    public static Items of(Material material) { return new Items(material, 1); }

    public static Items of(Material material, int amount) { return new Items(material, amount); }

    public Items name(String miniMessage) { meta.customName(Text.name(miniMessage)); return this; }

    public Items name(Component name) { meta.customName(Text.noItalic(name)); return this; }

    public Items lore(String miniMessage) { lore.add(Text.lore(miniMessage)); return this; }

    public Items lore(Component line) { lore.add(Text.noItalic(line)); return this; }

    public Items lore(Collection<Component> lines) { for (Component c : lines) lore.add(Text.noItalic(c)); return this; }

    public Items blank() { lore.add(Component.empty()); return this; }

    public Items glow(boolean glow) { if (glow) meta.setEnchantmentGlintOverride(true); return this; }

    public Items hideAll() {
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_ADDITIONAL_TOOLTIP, ItemFlag.HIDE_DYE, ItemFlag.HIDE_ARMOR_TRIM, ItemFlag.HIDE_STORED_ENCHANTS);
        return this;
    }

    public Items tag(NamespacedKey key, String value) {
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, value);
        return this;
    }

    public Items unbreakable() { meta.setUnbreakable(true); return this; }

    public Items meta(Consumer<ItemMeta> edit) { edit.accept(meta); return this; }

    public Items skull(OfflinePlayer owner) {
        if (meta instanceof SkullMeta sm && owner != null) sm.setOwningPlayer(owner);
        return this;
    }

    public ItemStack build() {
        if (!lore.isEmpty()) meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Liest einen String-Tag aus einem Item oder null. */
    public static String tag(ItemStack item, NamespacedKey key) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    public static ItemStack filler(Material pane) {
        return of(pane).name(Component.text(" ")).hideAll().meta(m -> m.setHideTooltip(true)).build();
    }
}
