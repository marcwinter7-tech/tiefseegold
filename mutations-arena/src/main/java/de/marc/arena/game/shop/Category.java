package de.marc.arena.game.shop;

import org.bukkit.Material;

/** Shop-Kategorien (Reiter im Shop-Menü). */
public enum Category {
    WEAPONS("Waffen", Material.IRON_SWORD, "<red>"),
    RANGED("Fernkampf", Material.BOW, "<green>"),
    ARMOR("Rüstung", Material.IRON_CHESTPLATE, "<aqua>"),
    ENCHANTS("Verzauberungen", Material.ENCHANTED_BOOK, "<light_purple>"),
    CONSUMABLES("Verbrauchsgüter", Material.GOLDEN_APPLE, "<gold>"),
    TALISMANS("Talismane", Material.HEART_OF_THE_SEA, "<#5ee0ff>"),
    SPECIAL("Draft", Material.NETHER_STAR, "<yellow>");

    private final String displayName;
    private final Material icon;
    private final String color;

    Category(String displayName, Material icon, String color) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
    }

    public String displayName() { return displayName; }
    public Material icon() { return icon; }
    public String color() { return color; }
}
