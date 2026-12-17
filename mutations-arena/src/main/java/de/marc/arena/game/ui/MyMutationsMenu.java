package de.marc.arena.game.ui;

import de.marc.arena.api.Mutation;
import de.marc.arena.game.draft.CardRenderer;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;

/** Übersicht der eigenen Mutationen (Lobby/Vorbereitung): Darüberfahren zeigt die volle Beschreibung. */
public final class MyMutationsMenu extends Menu {

    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
    private final ArenaPlayer ap;

    public MyMutationsMenu(Player viewer, ArenaPlayer ap) {
        super(viewer, 5, Text.mm("<dark_purple><bold>Deine Mutationen</bold> <dark_gray>(" + ap.mutations().size() + ")"));
        this.ap = ap;
    }

    @Override
    public void render() {
        inventory.clear();
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        List<Mutation> list = ap.mutations();
        if (list.isEmpty()) {
            inventory.setItem(22, Items.of(Material.BARRIER).name("<gray>Noch keine Mutationen")
                    .lore("<dark_gray>Im Draft ziehst du deine erste Karte.").build());
        }
        for (int i = 0; i < list.size() && i < SLOTS.length; i++) {
            Mutation m = list.get(i);
            inventory.setItem(SLOTS[i], Items.of(m.icon()).name(CardRenderer.title(m))
                    .lore(CardRenderer.lore(m, null)).glow(m.rarity().ordinal() >= 4).hideAll()
                    .meta(im -> { if (Screen.pack(viewer)) im.setTooltipStyle(de.marc.arena.game.pack.PackItems.rarityStyle(m.rarity())); })
                    .build());
        }
        inventory.setItem(40, Items.of(Material.OAK_DOOR).name("<gray>Schließen").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot == 40) viewer.closeInventory();
    }
}
