package de.marc.arena.game.ui;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.draft.CardRenderer;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Blätterbarer Katalog aller Mutationen, filterbar nach Seltenheit. Admins: Shift-Klick = sich selbst geben. */
public final class CatalogMenu extends Menu {

    private final GameManager manager;
    private final MutationRegistry registry;
    private Rarity filter;
    private int page;
    private final List<Mutation> shown = new ArrayList<>();

    public CatalogMenu(Player viewer, GameManager manager) {
        super(viewer, 6, Text.mm("<dark_gray>Mutations-Katalog"));
        this.manager = manager;
        this.registry = manager.registry();
    }

    private List<Mutation> filtered() {
        List<Mutation> list = new ArrayList<>(filter == null ? registry.all() : registry.byRarity(filter));
        list.sort(Comparator.comparingInt((Mutation m) -> m.rarity().ordinal()).thenComparing(Mutation::name));
        return list;
    }

    @Override
    public void render() {
        inventory.clear();
        shown.clear();
        List<Mutation> list = filtered();
        int pages = Math.max(1, (list.size() + 44) / 45);
        page = Math.max(0, Math.min(page, pages - 1));
        boolean admin = viewer.hasPermission("arena.admin");
        for (int i = 0; i < 45; i++) {
            int idx = page * 45 + i;
            if (idx >= list.size()) break;
            Mutation m = list.get(idx);
            shown.add(m);
            inventory.setItem(i, CardRenderer.item(m, m.icon(), admin ? "<dark_gray>Shift-Klick: dir selbst geben (Test)" : null,
                    m.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()));
        }
        for (int s = 45; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        inventory.setItem(45, Items.of(page > 0 ? Material.ARROW : Material.GRAY_DYE)
                .name(page > 0 ? "<yellow>« Vorherige Seite" : "<dark_gray>Erste Seite").build());
        inventory.setItem(46, Items.of(Material.BOOK).name((filter == null ? "<green><bold>» " : "<white>") + "Alle <gray>(" + registry.size() + ")")
                .glow(filter == null).build());
        Rarity[] rs = Rarity.values();
        for (int i = 0; i < rs.length; i++) {
            Rarity r = rs[i];
            boolean sel = filter == r;
            inventory.setItem(47 + i, Items.of(r.frame())
                    .name(Text.color(r) + (sel ? "<bold>» " : "") + r.displayName() + " <gray>(" + registry.byRarity(r).size() + ")")
                    .lore(Text.stars(r)).glow(sel).build());
        }
        inventory.setItem(53, Items.of(page < pages - 1 ? Material.ARROW : Material.GRAY_DYE)
                .name(page < pages - 1 ? "<yellow>Nächste Seite »" : "<dark_gray>Letzte Seite")
                .lore("<gray>Seite " + (page + 1) + "/" + pages).build());
        if (registry.size() == 0) {
            inventory.setItem(22, Items.of(Material.BARRIER).name("<red>Keine Mutationen registriert").build());
        }
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot < 45) {
            if (slot < shown.size() && type.isShiftClick() && viewer.hasPermission("arena.admin")) {
                manager.giveMutation(viewer, viewer, shown.get(slot).id());
                render();
            }
            return;
        }
        if (slot == 45 && page > 0) page--;
        else if (slot == 53) page++;
        else if (slot == 46) { filter = null; page = 0; }
        else if (slot >= 47 && slot <= 52) { filter = Rarity.values()[slot - 47]; page = 0; }
        else return;
        viewer.playSound(viewer.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.6f, 1.2f);
        render();
    }
}
