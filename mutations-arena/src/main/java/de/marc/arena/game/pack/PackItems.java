package de.marc.arena.game.pack;

import de.marc.arena.api.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Hilfen für die Pack-Optik: unsichtbare Klick-Items, Tooltip-Stile, Farbcodes, hervorgehobene Zahlen. */
public final class PackItems {

    /** Item-Modell, das nichts zeigt (Pack: assets/mutationsarena/items/leer.json). */
    public static final NamespacedKey LEER = new NamespacedKey("mutationsarena", "leer");

    private static final Pattern NUMBER = Pattern.compile("([+\\-−]?\\d+(?:[.,]\\d+)?(?:\\s?(?:%|s|❤|Blöcke|Block|Herzen|Gold|x))?)");

    private PackItems() {}

    public static NamespacedKey rarityStyle(Rarity r) { return new NamespacedKey("mutationsarena", "rarity_" + r.ordinal()); }

    public static NamespacedKey style(String name) { return name == null ? null : new NamespacedKey("mutationsarena", name); }

    /** Unsichtbares Item mit Tooltip (Name + Lore) und optionalem Tooltip-Stil. */
    public static ItemStack leer(Component name, List<Component> lore, NamespacedKey tooltipStyle) {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(LEER);
        if (name != null) meta.customName(name.decorationIfAbsent(net.kyori.adventure.text.format.TextDecoration.ITALIC,
                net.kyori.adventure.text.format.TextDecoration.State.FALSE));
        if (lore != null && !lore.isEmpty()) meta.lore(lore);
        if (tooltipStyle != null) meta.setTooltipStyle(tooltipStyle);
        meta.addItemFlags(ItemFlag.values());
        meta.setMaxStackSize(1);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Unsichtbares Item ganz ohne Tooltip. */
    public static ItemStack blank() {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(LEER);
        meta.setHideTooltip(true);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Setzt Tooltip-Stil auf ein vorhandenes Item. */
    public static ItemStack styled(ItemStack stack, NamespacedKey tooltipStyle) {
        if (stack == null || tooltipStyle == null) return stack;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        meta.setTooltipStyle(tooltipStyle);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Legacy-Farbcode (für Menütitel per setTitle) passend zur Seltenheit. */
    public static String legacy(Rarity r) {
        return switch (r) {
            case COMMON -> "§f";
            case UNCOMMON -> "§a";
            case RARE -> "§9";
            case EPIC -> "§d";
            case LEGENDARY -> "§6";
            case MYTHIC -> "§c";
            case CURSED -> "§a";
            case SECRET -> "§b";
            case DIVINE -> "§e";
            case GLITCH -> "§d";
            case EVOLUTION -> "§a";
        };
    }

    /** Menütitel-String → Component (für das erste Öffnen). */
    public static Component title(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy);
    }

    /** Glyphen in Actionbar/Title: weiß und ohne Schatten (sonst bekommen die Bilder einen dunklen Rand). */
    public static Component glyphs(String chars) {
        return Component.text(chars, NamedTextColor.WHITE).shadowColor(ShadowColor.none());
    }

    /** Hebt Zahlen in einem MiniMessage-Text hervor (weiß, fett) – nur außerhalb von Tags. */
    public static String highlightNumbers(String miniMessage) {
        if (miniMessage == null) return "";
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < miniMessage.length()) {
            int open = miniMessage.indexOf('<', i);
            String text = open < 0 ? miniMessage.substring(i) : miniMessage.substring(i, open);
            Matcher m = NUMBER.matcher(text);
            out.append(m.replaceAll("<white><bold>$1</bold></white>"));
            if (open < 0) break;
            int close = miniMessage.indexOf('>', open);
            if (close < 0) { out.append(miniMessage.substring(open)); break; }
            out.append(miniMessage, open, close + 1);
            i = close + 1;
        }
        return out.toString();
    }
}
