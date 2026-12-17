package de.marc.arena.game.ui;

import de.marc.arena.game.cosmetic.CosmeticService;
import de.marc.arena.game.cosmetic.Cosmetics;
import de.marc.arena.game.cosmetic.Cosmetics.Category;
import de.marc.arena.game.cosmetic.Cosmetics.Cosmetic;
import de.marc.arena.game.pack.GlyphString;
import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Kosmetik-Menü in der Pack-Optik (wie Shop und Draft): Hintergrund, Reiter, Bühne, Auswahl- und
 * Sperr-Markierungen sind Glyphen im Menütitel (gen_cosmetic.py). Reihe 0 Reiter (Spalten 1/3/5/7),
 * Reihe 1 Bühne mit der aktuellen Auswahl (Spalte 4), Reihen 2..4 Einträge (Spalten 1..7), Reihe 5 Schließen.
 */
public final class PackCosmeticMenu extends Menu {

    private static final int[] TAB_SLOTS = {1, 3, 5, 7};
    private static final int STAGE = 13, CLOSE = 49;
    private static final String[] CAT_COL = {"#FF5C6B", "#FFD15C", "#7CFF8A", "#4DD4FF"};

    private final Glyphs g;
    private Category cat = Category.KILL;
    private String lastTitle;

    public PackCosmeticMenu(Player viewer) {
        super(viewer, 6, PackItems.title("§f"));
        this.g = PackService.glyphs();
    }

    /** Pack-Optik, wenn das Resource Pack aktiv ist, sonst das einfache Menü. */
    public static void open(Player p) {
        if (PackService.active(p) && PackService.glyphs().has("cos_bg")) new PackCosmeticMenu(p).open();
        else new CosmeticMenu(p).open();
    }

    @Override
    public void open() {
        render();
        viewer.openInventory(inventory);
        lastTitle = null;
        pushTitle();
    }

    private static int slotOf(int i) {
        int row = 2 + i / 7, col = 1 + i % 7;
        return row * 9 + col;
    }

    private static int cellX(int col) { return 7 + 18 * col; }

    // ------------------------------------------------------------------ Titel

    private String buildTitle() {
        CosmeticService cs = CosmeticService.get();
        GlyphString t = GlyphString.menuTitle(g);
        t.glyph("cos_bg", g.pos("cos_bg", null, -10));
        int ci = cat.ordinal();
        t.glyph("cos_tab_" + ci, g.pos("cos_tab_" + ci, null, cellX(TAB_SLOTS[ci]) - 1));
        t.glyph("cos_glow_" + ci, g.pos("cos_glow_" + ci, null, cellX(4) - 21));
        List<Cosmetic> list = Cosmetics.of(cat);
        Cosmetic sel = cs.selected(viewer, cat);
        for (int i = 0; i < list.size() && i < 21; i++) {
            Cosmetic c = list.get(i);
            int row = 2 + i / 7, col = 1 + i % 7;
            if (!cs.unlocked(viewer, c)) t.glyph("cos_lock_" + row, cellX(col) + 1);
            if (c.id().equals(sel.id())) t.glyph("cos_sel_" + ci + "_" + row, cellX(col) - 1);
        }
        if (g.line("title") != null) {
            int have = 0;
            for (Cosmetic c : list) if (cs.unlocked(viewer, c)) have++;
            t.color("§7");
            t.text("title", "Kosmetik · " + cat.label, 8);
            t.color(have == list.size() ? "§a" : "§6");
            t.textRight("title", have + "/" + list.size(), 168);
            t.white();
        }
        return t.build();
    }

    private void pushTitle() {
        if (!isOpen()) return;
        String title = buildTitle();
        if (title.equals(lastTitle)) return;
        lastTitle = title;
        try { de.marc.arena.game.pack.MenuTitles.set(viewer, title); } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items

    @Override
    public void render() {
        inventory.clear();
        CosmeticService cs = CosmeticService.get();
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int have = 0, all = 0;
            for (Cosmetic x : Cosmetics.of(c)) { all++; if (cs.unlocked(viewer, x)) have++; }
            inventory.setItem(TAB_SLOTS[i], Items.of(c.icon)
                    .name("<" + CAT_COL[i] + "><bold>" + c.label + (c == cat ? " <white>◆" : ""))
                    .lore("<gray>" + c.hint).lore("<gray>Freigeschaltet: <white>" + have + "/" + all)
                    .lore(c == cat ? "<dark_gray>Geöffnet" : "<yellow>Klick: öffnen")
                    .glow(c == cat).hideAll().build());
        }
        Cosmetic sel = cs.selected(viewer, cat);
        String cc = CAT_COL[cat.ordinal()];
        inventory.setItem(STAGE, Items.of(sel.icon()).name("<" + sel.color() + "><bold>" + sel.name())
                .lore("<" + cc + ">Ausgewählt · " + cat.label).lore(sel.desc().isEmpty() ? "<dark_gray>–" : "<gray>" + sel.desc())
                .glow(true).hideAll().build());
        List<Cosmetic> list = Cosmetics.of(cat);
        Cosmetics.Stat st = cs.stat(viewer);
        for (int i = 0; i < list.size() && i < 21; i++) {
            Cosmetic c = list.get(i);
            boolean open = cs.unlocked(viewer, c);
            boolean chosen = c.id().equals(sel.id());
            Items it = Items.of(c.icon()).name((open ? "<" + c.color() + ">" : "<dark_gray>") + "<bold>" + c.name() + (chosen ? " <green>✔" : ""));
            if (!c.desc().isEmpty()) it.lore("<gray>" + c.desc());
            it.blank();
            if (open) it.lore(chosen ? "<green>Ausgewählt" : "<yellow>Klick: auswählen" + (cat == Category.KILL || cat == Category.WIN ? " und ansehen" : ""));
            else {
                long prog = c.req().progress(st);
                it.lore("<red>🔒 Gesperrt").lore("<gray>Bedingung: <white>" + c.req().text());
                if (c.req().need() > 1) it.lore("<gray>Fortschritt: <white>" + Math.min(prog, c.req().need()) + "/" + c.req().need() + " " + bar(prog, c.req().need()));
            }
            inventory.setItem(slotOf(i), it.glow(chosen).hideAll().build());
        }
        List<Component> cl = new ArrayList<>();
        cl.add(Text.lore("<gray>Menü schließen"));
        ItemStack close = PackItems.leer(Text.name("<#FF4D5E><bold>Schließen"), cl, null);
        inventory.setItem(CLOSE, close);
    }

    private static String bar(long have, long need) {
        int n = 10, f = (int) Math.min(n, Math.round(have * (double) n / Math.max(1, need)));
        return "<green>" + "|".repeat(f) + "<dark_gray>" + "|".repeat(n - f);
    }

    @Override
    public void click(int slot, ClickType type) {
        for (int i = 0; i < TAB_SLOTS.length; i++) if (slot == TAB_SLOTS[i]) {
            cat = Category.values()[i];
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            render();
            pushTitle();
            return;
        }
        if (slot == CLOSE) { viewer.closeInventory(); return; }
        List<Cosmetic> list = Cosmetics.of(cat);
        for (int i = 0; i < list.size() && i < 21; i++) if (slot == slotOf(i)) {
            Cosmetic c = list.get(i);
            CosmeticService cs = CosmeticService.get();
            if (!cs.unlocked(viewer, c)) {
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
                return;
            }
            cs.select(viewer, c);
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
            if (cat == Category.KILL) cs.killEffect(viewer, viewer.getLocation().add(viewer.getLocation().getDirection().setY(0).normalize().multiply(2.5)));
            if (cat == Category.WIN) cs.victoryEffect(viewer, false);
            render();
            pushTitle();
            return;
        }
    }
}
