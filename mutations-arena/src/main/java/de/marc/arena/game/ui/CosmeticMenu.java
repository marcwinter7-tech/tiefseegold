package de.marc.arena.game.ui;

import de.marc.arena.game.cosmetic.CosmeticService;
import de.marc.arena.game.cosmetic.Cosmetics;
import de.marc.arena.game.cosmetic.Cosmetics.Category;
import de.marc.arena.game.cosmetic.Cosmetics.Cosmetic;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;

/** Cosmetics-Auswahl: Kategorien oben, Einträge darunter (gesperrte mit Fortschritt). */
public final class CosmeticMenu extends Menu {

    private static final int[] TAB_SLOTS = {1, 3, 5, 7};
    private static final int[] ITEM_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private Category cat = Category.KILL;

    public CosmeticMenu(Player viewer) {
        super(viewer, 6, Text.mm("<dark_gray>Kosmetik"));
    }

    @Override
    public void render() {
        inventory.clear();
        CosmeticService cs = CosmeticService.get();
        for (int s = 0; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int have = 0, all = 0;
            for (Cosmetic x : Cosmetics.of(c)) { all++; if (cs.unlocked(viewer, x)) have++; }
            inventory.setItem(TAB_SLOTS[i], Items.of(c.icon).name((c == cat ? "<gold><bold>» " : "<gray>") + c.label + (c == cat ? " «" : ""))
                    .lore("<dark_gray>" + c.hint).lore("<gray>Freigeschaltet: <white>" + have + "/" + all)
                    .glow(c == cat).hideAll().build());
        }
        Cosmetic sel = cs.selected(viewer, cat);
        inventory.setItem(13, Items.of(sel.icon()).name("<gray>Ausgewählt: <" + sel.color() + "><bold>" + sel.name()).hideAll().build());
        List<Cosmetic> list = Cosmetics.of(cat);
        Cosmetics.Stat st = cs.stat(viewer);
        for (int i = 0; i < list.size() && i < ITEM_SLOTS.length; i++) {
            Cosmetic c = list.get(i);
            boolean open = cs.unlocked(viewer, c);
            boolean chosen = c.id().equals(sel.id());
            Items it = Items.of(open ? c.icon() : Material.GRAY_DYE)
                    .name((open ? "<" + c.color() + ">" : "<dark_gray>") + "<bold>" + c.name() + (chosen ? " <green>✔" : ""));
            if (!c.desc().isEmpty()) it.lore("<gray>" + c.desc());
            it.blank();
            if (open) it.lore(chosen ? "<green>Ausgewählt" : "<yellow>Klicken zum Auswählen");
            else {
                long prog = c.req().progress(st);
                it.lore("<red>Gesperrt").lore("<gray>Bedingung: <white>" + c.req().text());
                if (c.req().need() > 1) it.lore("<gray>Fortschritt: <white>" + prog + "/" + c.req().need());
            }
            inventory.setItem(ITEM_SLOTS[i], it.glow(chosen).hideAll().build());
        }
        inventory.setItem(49, Items.of(Material.BARRIER).name("<red>Schließen").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        for (int i = 0; i < TAB_SLOTS.length; i++) if (slot == TAB_SLOTS[i]) {
            cat = Category.values()[i];
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            render();
            return;
        }
        if (slot == 49) { viewer.closeInventory(); return; }
        List<Cosmetic> list = Cosmetics.of(cat);
        for (int i = 0; i < ITEM_SLOTS.length && i < list.size(); i++) if (slot == ITEM_SLOTS[i]) {
            Cosmetic c = list.get(i);
            CosmeticService cs = CosmeticService.get();
            if (!cs.unlocked(viewer, c)) {
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
                return;
            }
            cs.select(viewer, c);
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
            // Vorschau
            if (cat == Category.KILL) cs.killEffect(viewer, viewer.getLocation().add(viewer.getLocation().getDirection().setY(0).normalize().multiply(2.5)));
            if (cat == Category.WIN) cs.victoryEffect(viewer, false);
            render();
            return;
        }
    }
}
