package de.marc.arena.api;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

/**
 * Seltenheiten der Mutationen: sechs normale Stufen und fünf Sonderziehungen (Reihenfolge = Glyphen-Nummern im Pack).
 * Die Wahrscheinlichkeiten pro Draft-Runde stehen in DESIGN.md (Abschnitt Draft) und
 * werden vom Spielkern (game) berechnet, nicht hier.
 */
public enum Rarity {
    COMMON("Gewöhnlich", NamedTextColor.WHITE, Material.WHITE_STAINED_GLASS_PANE),
    UNCOMMON("Ungewöhnlich", NamedTextColor.GREEN, Material.LIME_STAINED_GLASS_PANE),
    RARE("Selten", NamedTextColor.BLUE, Material.BLUE_STAINED_GLASS_PANE),
    EPIC("Episch", NamedTextColor.DARK_PURPLE, Material.PURPLE_STAINED_GLASS_PANE),
    LEGENDARY("Legendär", NamedTextColor.GOLD, Material.ORANGE_STAINED_GLASS_PANE),
    MYTHIC("Mythisch", TextColor.color(0xFF2D55), Material.RED_STAINED_GLASS_PANE),
    /** Verflucht: sehr stark, aber mit schwerem Nachteil. Kommt nicht über die Gewichte-Tabelle, sondern als seltene Sonderziehung. */
    CURSED("Verflucht", TextColor.color(0x8BFF3A), Material.GREEN_STAINED_GLASS_PANE),
    /** Secret: spielentscheidend, extrem selten (Sonderziehung). */
    SECRET("Secret", TextColor.color(0x4DFFF3), Material.LIGHT_BLUE_STAINED_GLASS_PANE),
    /** Göttlich: jede Karte nur einmal pro Match (Sonderziehung). */
    DIVINE("Göttlich", TextColor.color(0xFFE9A8), Material.YELLOW_STAINED_GLASS_PANE),
    /** Glitch: wirkt jede Runde oder jeden Treffer anders (Sonderziehung). */
    GLITCH("Glitch", TextColor.color(0xFF62D4), Material.MAGENTA_STAINED_GLASS_PANE),
    /** Evolution: startet schwach und wächst in drei Stufen (Sonderziehung, nur frühe Drafts). */
    EVOLUTION("Evolution", TextColor.color(0x4FE0AE), Material.CYAN_STAINED_GLASS_PANE);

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
    /** 1 bis 11 (7 = verflucht, 8 = secret, 9 = göttlich, 10 = glitch, 11 = evolution), für Pack-Glyphen (pips_N). */
    public int tier() { return ordinal() + 1; }

    /** Sonder-Seltenheiten, die nicht über die Gewichte-Tabelle gezogen werden. */
    public boolean special() { return ordinal() >= CURSED.ordinal(); }

    /** Die sechs normalen Stufen (Gewichte-Tabelle). */
    public static final Rarity[] STANDARD = {COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC};
}
