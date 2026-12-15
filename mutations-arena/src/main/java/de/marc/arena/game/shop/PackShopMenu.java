package de.marc.arena.game.shop;

import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.pack.GlyphString;
import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shop in der Pack-Optik (docs/design/SHOP-DESIGN.md, Layout laut PACK-CONTRACT):
 * Reihe 0 = 7 Reiter + Gold, Reihen 1–4 Spalten 0–5 = 24 Waren, rechts Detailfeld (Spalte 7 Reihe 1 = nächstes Item),
 * Reihe 4 Spalten 6–7 = Kaufen, Spalte 8 = Verkaufen, Reihe 5 = Ausrüstung.
 * Klick = auswählen, Shift-Klick = sofort kaufen. Kauflogik bleibt im {@link ShopService}.
 */
public final class PackShopMenu extends Menu {

    private static final int DETAIL_ITEM = 16;
    private static final int[] DETAIL_SLOTS = {15, 17, 24, 25, 26, 33, 34, 35};
    private static final int BUY_A = 42, BUY_B = 43, SELL = 44;

    private final ShopService shop;
    private final ArenaPlayer ap;
    private final Glyphs g;
    private Category category;
    private ShopItem selected;
    private final List<ShopItem> wares = new ArrayList<>();
    private String flash;
    private int flashUntil;
    private double shownGold;
    private String lastTitle;
    private BukkitTask task;

    public PackShopMenu(Player viewer, ArenaPlayer ap, ShopService shop, Category start) {
        super(viewer, 6, PackItems.title("§f"));
        this.shop = shop;
        this.ap = ap;
        this.g = PackService.glyphs();
        this.category = start == null ? Category.WEAPONS : start;
        this.shownGold = ap.gold();
        selectFirst();
    }

    @Override
    public void open() {
        render();
        viewer.openInventory(inventory);
        lastTitle = null;
        pushTitle();
        task = Bukkit.getScheduler().runTaskTimer(shop.match().plugin(), this::tick, 2L, 2L);
    }

    private void selectFirst() {
        List<ShopItem> list = shop.catalog().byCategory(category);
        selected = list.isEmpty() ? null : list.get(0);
    }

    private void tick() {
        if (!isOpen()) { if (task != null) task.cancel(); task = null; return; }
        // Goldzähler läuft animiert auf den echten Wert
        int gold = ap.gold();
        if (Math.abs(shownGold - gold) >= 0.5) {
            double diff = gold - shownGold;
            shownGold += Math.abs(diff) < 4 ? diff : diff * 0.35;
        }
        if (flash != null && Bukkit.getCurrentTick() > flashUntil) flash = null;
        pushTitle();
    }

    @Override
    public void onClose() {
        if (task != null) { task.cancel(); task = null; }
        var match = shop.match();
        if (!match.finished() && viewer.isOnline() && match.phase() == Phase.PREPARATION) {
            match.plugin().getServer().getScheduler().runTask(match.plugin(), () -> {
                if (!match.finished() && viewer.isOnline() && match.phase() == Phase.PREPARATION
                        && !(viewer.getOpenInventory().getTopInventory().getHolder() instanceof Menu)) {
                    de.marc.arena.game.ui.LobbyItems.give(viewer, ap, match);
                }
            });
        }
    }

    // ------------------------------------------------------------------ Titel

    private String buildTitle() {
        GlyphString t = GlyphString.menuTitle(g);
        t.glyph("shop_bg", g.pos("shop_bg", "shop_bg_x", -10));
        int ci = category.ordinal();
        String tab = "shop_tab_" + ci;
        t.glyph(tab, g.pos(tab, null, g.layoutListInt("shop_tab_x", ci, 7 + ci * 18) + g.layoutInt("shop_tab_glyph_dx", -1)));
        // Zustands-Markierungen der Waren (zu teuer / max / gesperrt)
        for (int i = 0; i < wares.size(); i++) {
            String st = stateFor(wares.get(i));
            String mark = switch (st) {
                case "shop_buy_poor" -> "poor";
                case "shop_buy_max" -> "max";
                case "shop_buy_locked" -> "locked";
                default -> null;
            };
            if (mark == null) continue;
            int col = i % 6, row = i / 6;
            t.glyph("shop_mark_" + mark + "_" + row, g.layoutListInt("shop_grid_x", col, 7 + col * 18) + g.layoutInt("shop_mark_dx", 1));
        }
        int idx = selected == null ? -1 : wares.indexOf(selected);
        if (idx >= 0) {
            int col = idx % 6, row = idx / 6;
            String sel = g.first("shop_select_" + row, "shop_select");
            t.glyph(sel, g.layoutListInt("shop_grid_x", col, 7 + col * 18) + g.layoutInt("shop_select_dx", -1));
        }
        // Detailfeld: Leuchten in Kategoriefarbe hinter dem großen Item, Name, Zusatzzeile
        String glow = "shop_glow_" + ci;
        t.glyph(glow, g.pos(glow, null, 127));
        if (selected != null) {
            int dcx = g.layoutInt("shop_detail_center_x", 142);
            int dw = g.layoutInt("shop_detail_w", 51);
            String name = title(selected);
            t.color(legacy(selected.category()));
            if (fits("shop_title", name, dw)) t.textCentered("shop_title", name, dcx);
            else if (g.line("shop_title_small") != null) t.textCentered("shop_title_small", fit("shop_title_small", name, dw), dcx);
            t.color("§7");
            String[] sub = subLines(selected);
            if (sub[0] != null) t.textCentered("shop_sub", fit("shop_sub", sub[0], dw), dcx);
            if (sub[1] != null) t.textCentered("shop_sub_2", fit("shop_sub_2", sub[1], dw), dcx);
            t.white();
        }
        String buy = buyState();
        t.glyph(buy, g.pos(buy, "shop_buy_x", 115));
        if (selected != null && g.line("shop_price") != null) {
            Loadout l = ap.loadout();
            int price = selected.priceForNext(selected.kind() == ShopItem.Kind.TRACK ? l.level(selected.id()) : 0);
            String txt = switch (buy) {
                case "shop_buy_max" -> "MAX";
                case "shop_buy_locked" -> "—";
                default -> String.valueOf(price);
            };
            t.color(switch (buy) { case "shop_buy_poor", "shop_buy_locked" -> "§c"; case "shop_buy_max" -> "§a"; default -> "§e"; });
            t.textCentered("shop_price", txt, g.layoutInt("shop_price_center_x", 133));
            t.white();
        }
        String sell = selected != null && shop.sellValue(selected, ap) > 0 ? "shop_sell_on" : "shop_sell_off";
        t.glyph(sell, g.pos(sell, "shop_sell_x", 152));
        if (flash != null) t.glyph(flash, g.pos(flash, "shop_flash_x", 114));
        if (g.line("shop_gold") != null) {
            t.color("§e");
            t.textRight("shop_gold", String.valueOf((int) Math.round(shownGold)), g.layoutInt("shop_gold_x", 167));
            t.white();
        }
        return t.build();
    }

    private boolean fits(String line, String text, int max) {
        Glyphs.Line l = g.line(line);
        return l != null && l.width(text) <= max;
    }

    private String fit(String lineName, String text, int max) {
        Glyphs.Line line = g.line(lineName);
        if (line == null || line.width(text) <= max) return text;
        String s = text;
        while (s.length() > 1 && line.width(s + ".") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + ".";
    }

    private static String legacy(Category c) {
        return switch (c) {
            case WEAPONS -> "§c";
            case RANGED -> "§a";
            case ARMOR -> "§b";
            case ENCHANTS -> "§d";
            case CONSUMABLES -> "§6";
            case TALISMANS -> "§d";
            case SPECIAL -> "§e";
        };
    }

    /** Zwei kurze Zusatzzeilen fürs Detailfeld (Stufe / Bestand / Voraussetzung). */
    private String[] subLines(ShopItem item) {
        Loadout l = ap.loadout();
        String a = null, b = null;
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                int max = item.maxLevel();
                if (max - item.minLevel() > 1 || item.minLevel() > 0) {
                    a = "Stufe " + level + "/" + max;
                    b = level < max ? "nächste: " + item.levelName(level + 1) : "höchste Stufe";
                } else {
                    a = level > 0 ? "gekauft" : "nicht gekauft";
                }
            }
            case CONSUMABLE -> { a = "Im Inventar: " + l.consumable(item.id()) + "/" + item.maxCount(); if (item.bundle() > 1) b = "Bündel x" + item.bundle(); }
            case TALISMAN -> { a = ShopMenu.statText(item.stat(), item.statValue()).trim(); b = "Plätze " + ap.talismans().size() + "/3"; }
            case TOKEN -> a = "Im Besitz: " + ap.rerollTokens() + "/" + item.maxCount();
        }
        if (!item.requirementMet(l) && item.requirementText() != null) b = item.requirementText();
        return new String[]{a, b};
    }

    /** Zustand des Kauf-Knopfs. */
    private String buyState() {
        ShopItem item = selected;
        if (item == null) return "shop_buy_locked";
        if (shop.denyReason(ap) != null) return "shop_buy_locked";
        Loadout l = ap.loadout();
        int price = item.priceForNext(item.kind() == ShopItem.Kind.TRACK ? l.level(item.id()) : 0);
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                if (level >= item.maxLevel()) return "shop_buy_max";
                if (!item.requirementMet(l)) return "shop_buy_locked";
                if (ap.gold() < price) return "shop_buy_poor";
                return level > item.minLevel() || (item.minLevel() > 0 && level > 0) ? "shop_buy_upgrade" : "shop_buy";
            }
            case CONSUMABLE -> {
                if (l.consumable(item.id()) + item.bundle() > item.maxCount()) return "shop_buy_max";
                if (!item.requirementMet(l)) return "shop_buy_locked";
            }
            case TALISMAN -> {
                if (ap.talismans().contains(item.id())) return "shop_buy_max";
                if (ap.talismans().size() >= 3) return "shop_buy_locked";
            }
            case TOKEN -> {
                if (ap.rerollTokens() >= item.maxCount()) return "shop_buy_max";
            }
        }
        return ap.gold() < price ? "shop_buy_poor" : "shop_buy";
    }

    private void pushTitle() {
        if (!isOpen()) return;
        String title = buildTitle();
        if (title.equals(lastTitle)) return;
        lastTitle = title;
        try { viewer.getOpenInventory().setTitle(title); } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items

    @Override
    public void render() {
        inventory.clear();
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length && i < 7; i++) {
            Category c = cats[i];
            boolean sel = c == category;
            inventory.setItem(i, Items.of(c.icon()).name(c.color() + "<bold>" + c.displayName())
                    .lore(sel ? "<green>Geöffnet" : "<gray>Klick: Reiter öffnen").glow(sel).hideAll().build());
        }
        inventory.setItem(7, PackItems.blank());
        inventory.setItem(8, PackItems.leer(Text.name("<gold><bold>" + ap.gold() + " Gold"), List.of(
                Text.lore("<gray>Verdient in diesem Match: <yellow>" + ap.goldEarned()),
                Text.lore("<gray>Verkaufen bringt <white>" + Math.round(100 * shop.sellFactor()) + " %</white> zurück.")), null));

        wares.clear();
        List<ShopItem> list = shop.catalog().byCategory(category);
        for (int i = 0; i < list.size() && i < 24; i++) {
            ShopItem item = list.get(i);
            wares.add(item);
            int slot = 9 + (i / 6) * 9 + (i % 6);
            inventory.setItem(slot, wareItem(item, true));
        }
        if (selected != null && !wares.contains(selected)) selectFirst();

        // Detailfeld
        if (selected != null) {
            List<Component> lore = lore(selected, false);
            Component name = Text.name(selected.category().color() + "<bold>" + title(selected));
            ItemStack detail = PackItems.leer(name, lore, null);
            for (int s : DETAIL_SLOTS) inventory.setItem(s, detail);
            inventory.setItem(DETAIL_ITEM, wareItem(selected, false));
            ItemStack buy = PackItems.leer(Text.name(buyLabel()), List.of(Text.lore("<gray>Klick: kaufen")), null);
            inventory.setItem(BUY_A, buy);
            inventory.setItem(BUY_B, buy);
            int sv = shop.sellValue(selected, ap);
            inventory.setItem(SELL, PackItems.leer(Text.name(sv > 0 ? "<yellow>Verkaufen · <gold>+" + sv : "<dark_gray>Nichts zu verkaufen"),
                    List.of(Text.lore("<gray>Bringt " + Math.round(100 * shop.sellFactor()) + " % des Preises zurück.")), null));
        }
        equipment();
    }

    private String title(ShopItem item) {
        if (item.kind() != ShopItem.Kind.TRACK) return item.name();
        int level = ap.loadout().level(item.id());
        return item.name() + (level > 0 && item.maxLevel() - item.minLevel() > 1 ? " · " + item.levelName(level) : "");
    }

    private String buyLabel() {
        ShopItem item = selected;
        if (item == null) return "<dark_gray>Nichts ausgewählt";
        Loadout l = ap.loadout();
        int level = l.level(item.id());
        int price = item.priceForNext(item.kind() == ShopItem.Kind.TRACK ? level : 0);
        return switch (buyState()) {
            case "shop_buy_max" -> item.kind() == ShopItem.Kind.TALISMAN || item.kind() == ShopItem.Kind.TRACK ? "<green><bold>MAXIMAL" : "<green><bold>PLÄTZE VOLL";
            case "shop_buy_locked" -> item.kind() == ShopItem.Kind.TALISMAN ? "<red><bold>PLÄTZE VOLL"
                    : "<red><bold>GESPERRT" + (item.requirementText() != null ? " <gray>· " + item.requirementText() : "");
            case "shop_buy_poor" -> "<red><bold>ZU WENIG GOLD <gray>· " + price;
            case "shop_buy_upgrade" -> "<gold><bold>UPGRADE → " + item.levelName(level + 1) + " · " + price;
            default -> "<gold><bold>KAUFEN · " + price;
        };
    }

    /** Ware als Original-Minecraft-Item (das, was man als Nächstes bekommt). */
    private ItemStack wareItem(ShopItem item, boolean grid) {
        Loadout l = ap.loadout();
        ItemStack stack;
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                int shown = Math.min(item.maxLevel(), level + 1);
                stack = new ItemStack(item.icon(Math.max(1, shown)));
            }
            case CONSUMABLE -> {
                ItemStack proto = item.create(Math.max(1, Math.min(64, item.bundle())), ap.side() == null ? null : ap.side().color());
                stack = proto != null ? proto.clone() : new ItemStack(item.icon(1), Math.max(1, Math.min(64, item.bundle())));
            }
            default -> stack = new ItemStack(item.icon(1));
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        meta.customName(Text.name(item.category().color() + "<bold>" + title(item)));
        meta.lore(lore(item, grid));
        meta.addItemFlags(ItemFlag.values());
        if (meta instanceof LeatherArmorMeta lm && ap.side() != null) lm.setColor(org.bukkit.Color.fromRGB(ap.side().color().text.value()));
        boolean owned = switch (item.kind()) {
            case TRACK -> l.level(item.id()) > item.minLevel();
            case CONSUMABLE -> l.consumable(item.id()) > 0;
            case TALISMAN -> ap.talismans().contains(item.id());
            case TOKEN -> ap.rerollTokens() > 0;
        };
        if (owned || item == selected) meta.setEnchantmentGlintOverride(true);
        stack.setItemMeta(meta);
        return stack;
    }

    private List<Component> lore(ShopItem item, boolean grid) {
        Loadout l = ap.loadout();
        List<Component> out = new ArrayList<>();
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                int max = item.maxLevel();
                if (max - item.minLevel() > 1 || item.minLevel() > 0) {
                    out.add(Text.lore("<gray>Stufe <white>" + level + "/" + max + (level < max ? " <dark_gray>· <gray>nächste: <white>" + item.levelName(level + 1) : " <green>· höchste Stufe")));
                    StringBuilder ladder = new StringBuilder();
                    boolean ench = item.category() == Category.ENCHANTS;
                    for (int i = 1; i <= max; i++) {
                        String n = ench ? ShopCatalog.roman(i) : item.levelName(i);
                        if (ladder.length() > 0) ladder.append(" ");
                        if (i <= level) ladder.append("<green>■ ").append(n);
                        else if (i == level + 1) ladder.append("<yellow><bold>▶ ").append(n).append("</bold>");
                        else ladder.append("<dark_gray>□ ").append(n);
                    }
                    out.addAll(Text.wrap(ladder.toString(), 40, NamedTextColor.GRAY));
                }
            }
            case CONSUMABLE -> out.add(Text.lore("<gray>Im Inventar: <white>" + l.consumable(item.id()) + "<dark_gray>/" + item.maxCount()
                    + (item.bundle() > 1 ? " <dark_gray>· <gray>Bündel <white>x" + item.bundle() : "")));
            case TALISMAN -> {
                out.add(Text.lore("<white>" + ShopMenu.statText(item.stat(), item.statValue())));
                out.add(Text.lore("<gray>Plätze: <white>" + ap.talismans().size() + "/3" + (ap.talismans().contains(item.id()) ? " <green>· ausgerüstet" : "")));
            }
            case TOKEN -> out.add(Text.lore("<gray>Im Besitz: <white>" + ap.rerollTokens() + "<dark_gray>/" + item.maxCount()));
        }
        out.add(Component.empty());
        out.addAll(Text.wrap(item.description(), 36, NamedTextColor.GRAY));
        if (!item.requirementMet(l) && item.requirementText() != null) out.add(Text.lore("<red>⚠ " + item.requirementText()));
        out.add(Component.empty());
        int level = l.level(item.id());
        int price = item.priceForNext(item.kind() == ShopItem.Kind.TRACK ? level : 0);
        if (price >= 0 && !"shop_buy_max".equals(stateFor(item))) {
            out.add(Text.lore("<gray>Preis: " + (ap.gold() >= price ? "<gold>" : "<red>") + "⛃ " + price + " Gold"));
        } else {
            out.add(Text.lore(item.kind() == ShopItem.Kind.TALISMAN ? "<green>AKTIV" : "<green>MAX"));
        }
        int sv = shop.sellValue(item, ap);
        if (sv > 0) out.add(Text.lore("<gray>Verkaufswert: <gold>+" + sv));
        if (grid) out.add(Text.lore("<dark_gray>Klick: auswählen · Shift-Klick: sofort kaufen"));
        return out;
    }

    private String stateFor(ShopItem item) {
        ShopItem prev = selected;
        selected = item;
        try { return buyState(); } finally { selected = prev; }
    }

    private void equipment() {
        Loadout l = ap.loadout();
        ShopCatalog cat = shop.catalog();
        List<Component> overview = overview();
        // 0 Waffe (beste Nahkampfwaffe), 1 Fernkampf, 2–5 Rüstung, 6–8 Talismane
        String weapon = l.has(ShopCatalog.MACE) ? ShopCatalog.MACE : l.has(ShopCatalog.AXE) && l.level(ShopCatalog.AXE) >= l.level(ShopCatalog.SWORD) ? ShopCatalog.AXE : ShopCatalog.SWORD;
        equip(45, cat.get(weapon), l, overview, "Waffe");
        String ranged = l.has(ShopCatalog.BOW) ? ShopCatalog.BOW : l.has(ShopCatalog.CROSSBOW) ? ShopCatalog.CROSSBOW : l.has(ShopCatalog.TRIDENT) ? ShopCatalog.TRIDENT : ShopCatalog.ROD;
        equip(46, cat.get(ranged), l, overview, "Fernkampf");
        String[] armor = {ShopCatalog.HELMET, ShopCatalog.CHEST, ShopCatalog.LEGS, ShopCatalog.BOOTS};
        for (int i = 0; i < 4; i++) equip(47 + i, cat.get(armor[i]), l, overview, "Rüstung");
        List<String> tal = new ArrayList<>(ap.talismans());
        for (int i = 0; i < 3; i++) {
            ShopItem t = i < tal.size() ? cat.get(tal.get(i)) : null;
            if (t == null) {
                inventory.setItem(51 + i, PackItems.leer(Text.name("<dark_gray>Talisman-Platz " + (i + 1) + " · leer"), overview, null));
            } else {
                inventory.setItem(51 + i, Items.of(t.icon(1)).name("<#FF7AD9><bold>" + t.name())
                        .lore("<white>" + ShopMenu.statText(t.stat(), t.statValue())).blank().lore(overview).hideAll().build());
            }
        }
    }

    private void equip(int slot, ShopItem item, Loadout l, List<Component> overview, String label) {
        if (item == null || l.level(item.id()) <= 0) {
            inventory.setItem(slot, PackItems.leer(Text.name("<dark_gray>" + label + " · leer"), overview, null));
            return;
        }
        ItemStack stack = new ItemStack(item.icon(l.level(item.id())));
        ItemMeta meta = stack.getItemMeta();
        meta.customName(Text.name(item.category().color() + "<bold>" + item.name() + " <gray>" + item.levelName(l.level(item.id()))));
        meta.lore(overview);
        meta.addItemFlags(ItemFlag.values());
        if (meta instanceof LeatherArmorMeta lm && ap.side() != null) lm.setColor(org.bukkit.Color.fromRGB(ap.side().color().text.value()));
        stack.setItemMeta(meta);
        inventory.setItem(slot, stack);
    }

    private List<Component> overview() {
        Loadout l = ap.loadout();
        List<Component> out = new ArrayList<>();
        out.add(Text.lore("<white><bold>Deine Ausrüstung"));
        for (ShopItem item : shop.catalog().all()) {
            if (item.kind() == ShopItem.Kind.TRACK && l.level(item.id()) > 0) {
                out.add(Text.lore("<gray>• " + item.category().color() + item.name() + " <white>" + item.levelName(l.level(item.id()))));
            }
        }
        for (Map.Entry<String, Integer> e : l.consumables().entrySet()) {
            ShopItem item = shop.catalog().get(e.getKey());
            if (item != null) out.add(Text.lore("<gray>• <gold>" + item.name() + " <white>x" + e.getValue()));
        }
        if (ap.rerollTokens() > 0) out.add(Text.lore("<gray>• <yellow>Reroll-Tokens <white>x" + ap.rerollTokens()));
        return out;
    }

    // ------------------------------------------------------------------ Klicks

    @Override
    public void click(int slot, ClickType type) {
        if (slot >= 0 && slot < 7 && slot < Category.values().length) {
            Category c = Category.values()[slot];
            if (c != category) {
                category = c;
                selectFirst();
                sfx("shop.tab");
                render();
                pushTitle();
            }
            return;
        }
        if (slot >= 9 && slot < 45 && slot % 9 < 6) {
            int idx = (slot / 9 - 1) * 6 + slot % 9;
            if (idx < 0 || idx >= wares.size()) return;
            selected = wares.get(idx);
            if (type.isShiftClick()) buy();
            else { sfx("shop.select"); render(); pushTitle(); }
            return;
        }
        if (slot == BUY_A || slot == BUY_B) { buy(); return; }
        if (slot == SELL) sell();
    }

    private void buy() {
        ShopItem item = selected;
        if (item == null) return;
        Loadout l = ap.loadout();
        int before = l.level(item.id());
        boolean ok = shop.buyQuiet(ap, viewer, item);
        if (ok) {
            String key = switch (item.kind()) {
                case TALISMAN -> "shop.talisman";
                case TRACK -> l.level(item.id()) >= item.maxLevel() && item.maxLevel() - item.minLevel() > 1 ? "shop.max"
                        : before > item.minLevel() || (item.minLevel() > 0 && before > 0) ? "shop.upgrade" : "shop.coin";
                default -> "shop.coin";
            };
            sfx(key);
            setFlash("shop_flash_buy");
        } else {
            sfx("shop.error");
            setFlash("shop_flash_error");
        }
        render();
        pushTitle();
    }

    private void sell() {
        ShopItem item = selected;
        if (item == null) return;
        if (shop.sellQuiet(ap, viewer, item)) sfx("shop.sell");
        else { sfx("shop.error"); setFlash("shop_flash_error"); }
        render();
        pushTitle();
    }

    private void setFlash(String name) {
        if (!g.has(name)) return;
        flash = name;
        flashUntil = Bukkit.getCurrentTick() + 6;
    }

    private void sfx(String key) { PackService.sound(viewer, key, 0.9f, 1f); }
}
