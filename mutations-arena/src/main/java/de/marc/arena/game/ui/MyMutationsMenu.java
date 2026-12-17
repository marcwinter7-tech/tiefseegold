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
    /** Teammodus: eigene Mutationen oben, die des Partners unten. */
    private static final int[] OWN = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
    private static final int[] MATE = {37, 38, 39, 40, 41, 42, 43, 46, 47, 48, 49, 50, 51, 52};
    private final ArenaPlayer ap;

    public MyMutationsMenu(Player viewer, ArenaPlayer ap) {
        super(viewer, mate(ap) != null ? 6 : 5, Text.mm(mate(ap) != null ? "<dark_purple><bold>Mutationen</bold> <dark_gray>– du & " + mate(ap).name()
                : "<dark_purple><bold>Deine Mutationen</bold> <dark_gray>(" + ap.mutations().size() + ")"));
        this.ap = ap;
    }

    /** Partner im Teammodus (2 gegen 2), sonst null. */
    private static ArenaPlayer mate(ArenaPlayer ap) {
        if (ap.side() == null || ap.side().members().size() < 2) return null;
        for (ArenaPlayer o : ap.side().members()) if (o != ap) return o;
        return null;
    }

    private void put(int slot, Mutation m) {
        inventory.setItem(slot, Items.of(m.icon()).name(CardRenderer.title(m))
                .lore(CardRenderer.lore(m, null)).glow(m.rarity().ordinal() >= 4).hideAll()
                .meta(im -> { if (Screen.pack(viewer)) im.setTooltipStyle(de.marc.arena.game.pack.PackItems.rarityStyle(m.rarity())); })
                .build());
    }

    @Override
    public void render() {
        inventory.clear();
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        ArenaPlayer mate = mate(ap);
        if (mate == null) {
            List<Mutation> list = ap.mutations();
            if (list.isEmpty()) inventory.setItem(22, Items.of(Material.BARRIER).name("<gray>Noch keine Mutationen")
                    .lore("<dark_gray>Im Draft ziehst du deine erste Karte.").build());
            for (int i = 0; i < list.size() && i < SLOTS.length; i++) put(SLOTS[i], list.get(i));
            inventory.setItem(40, Items.of(Material.OAK_DOOR).name("<gray>Schließen").build());
            return;
        }
        inventory.setItem(4, Items.of(Material.KNOWLEDGE_BOOK).name("<aqua><bold>Deine Mutationen</bold> <gray>(" + ap.mutations().size() + ")").build());
        for (int i = 0; i < ap.mutations().size() && i < OWN.length; i++) put(OWN[i], ap.mutations().get(i));
        inventory.setItem(31, Items.of(Material.WRITABLE_BOOK).name(ap.side().color().tag() + "<bold>" + mate.name() + "</bold> <gray>(" + mate.mutations().size() + ")")
                .lore("<gray>Die Mutationen deines Partners").build());
        for (int i = 0; i < mate.mutations().size() && i < MATE.length; i++) put(MATE[i], mate.mutations().get(i));
        inventory.setItem(53, Items.of(Material.OAK_DOOR).name("<gray>Schließen").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot == 40 || slot == 53) viewer.closeInventory();
    }
}
