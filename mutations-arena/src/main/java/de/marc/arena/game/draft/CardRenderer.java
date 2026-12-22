package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Einheitliche Darstellung einer Mutations-Karte (Name + Lore), genutzt in Draft und Katalog. */
public final class CardRenderer {

    private CardRenderer() {}

    public static String title(Mutation m) {
        return Text.color(m.rarity()) + "<bold>" + m.name() + "</bold>";
    }

    public static List<Component> lore(Mutation m, String footer) {
        List<Component> lore = new ArrayList<>();
        Rarity r = m.rarity();
        lore.add(Text.lore(Text.stars(r) + "  " + Text.color(r) + r.displayName()));
        lore.add(Component.empty());
        lore.addAll(Text.wrap(m.description(), 34, NamedTextColor.GRAY));
        lore.add(Component.empty());
        if (m.kind() == MutationKind.ACTIVE) {
            lore.add(Text.lore("<yellow>⚡ Aktiv <dark_gray>· <gray>Abklingzeit <white>" + m.cooldownSeconds() + " s"));
            lore.add(Text.lore("<dark_gray>Fähigkeits-Item in der Hotbar (Rechtsklick)"));
        } else {
            lore.add(Text.lore("<aqua>◆ Passiv"));
        }
        if (!m.tags().isEmpty()) {
            lore.add(Text.lore("<dark_gray>" + String.join(" · ", m.tags())));
        }
        if (m.requiresAlly()) lore.add(Text.lore("<light_purple>Team-Mutation"));
        if (footer != null) {
            lore.add(Component.empty());
            lore.add(Text.lore(footer));
        }
        return lore;
    }

    /** Ein Karten-Item mit beliebigem Material, aber dem vollen Karten-Text. */
    public static ItemStack item(Mutation m, Material material, String footer, boolean glow) {
        return Items.of(material).name(title(m)).lore(lore(m, footer)).glow(glow).hideAll().build();
    }

    public static Material kindIcon(Mutation m) {
        return m.kind() == MutationKind.ACTIVE ? Material.BLAZE_POWDER : Material.GLOWSTONE_DUST;
    }

    public static Material rarityIcon(Rarity r) {
        return switch (r) {
            case COMMON -> Material.IRON_NUGGET;
            case UNCOMMON -> Material.EMERALD;
            case RARE -> Material.LAPIS_LAZULI;
            case EPIC -> Material.AMETHYST_SHARD;
            case LEGENDARY -> Material.GOLD_INGOT;
            case MYTHIC -> Material.NETHER_STAR;
            case CURSED -> Material.WITHER_SKELETON_SKULL;
            case SECRET -> Material.HEART_OF_THE_SEA;
            case DIVINE -> Material.SUNFLOWER;
            case GLITCH -> Material.REPEATING_COMMAND_BLOCK;
            case EVOLUTION -> Material.TORCHFLOWER_SEEDS;
        };
    }
}
