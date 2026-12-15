package de.marc.arena.api;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

/**
 * Die sechs Seltenheitsstufen der Mutationen, von schwach/häufig bis absurd/sehr selten.
 * Die Wahrscheinlichkeiten pro Draft-Runde stehen in DESIGN.md (Abschnitt Draft) und
 * werden vom Spielkern (game) berechnet, nicht hier.
 */
public enum Rarity {
    COMMON("Gewöhnlich", NamedTextColor.WHITE, Material.WHITE_STAINED_GLASS_PANE),
    UNCOMMON("Ungewöhnlich", NamedTextColor.GREEN, Material.LIME_STAINED_GLASS_PANE),
    RARE("Selten", NamedTextColor.BLUE, Material.BLUE_STAINED_GLASS_PANE),
    EPIC("Episch", NamedTextColor.DARK_PURPLE, Material.PURPLE_STAINED_GLASS_PANE),
    LEGENDARY("Legendär", NamedTextColor.GOLD, Material.ORANGE_STAINED_GLASS_PANE),
    MYTHIC("Mythisch", TextColor.color(0xFF2D55), Material.RED_STAINED_GLASS_PANE);

    private final String displayName;
    private final TextColor color;
    private final Material frame;

    Rarity(String displayName, TextColor color, Material frame) {
        this.displayName = displayName;
        this.color = color;
        this.frame = frame;
    }

    public String displayName() { return displayName; }
    public TextColor color() { return color; }
    /** Glasscheibe, mit der die Karte im Draft-Menü eingerahmt wird. */
    public Material frame() { return frame; }
    /** 1 bis 6, zum Anzeigen von Sternen. */
    public int tier() { return ordinal() + 1; }
}
