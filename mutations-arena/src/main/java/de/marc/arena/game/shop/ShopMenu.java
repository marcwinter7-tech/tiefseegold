package de.marc.arena.game.shop;

import de.marc.arena.api.StatType;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shop-Menü mit Reitern. Linksklick kauft, Rechtsklick verkauft, Shift-Linksklick kauft 5 Bündel. */
public final class ShopMenu extends Menu {

    private static final int[] ITEM_SLOTS = {
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};

    private final ShopService shop;
    private final ArenaPlayer ap;
    private Category category;
    private final Map<Integer, ShopItem> slotItems = new HashMap<>();

    public ShopMenu(Player viewer, ArenaPlayer ap, ShopService shop, Category start) {
        super(viewer, 6, Text.mm("<dark_gray>Shop <gray>· <gold>" + ap.gold() + " Gold"));
        this.shop = shop;
        this.ap = ap;
        this.category = start == null ? Category.WEAPONS : start;
    }

    @Override
    public void render() {
        inventory.clear();
        slotItems.clear();
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            boolean sel = c == category;
            inventory.setItem(i, Items.of(c.icon())
                    .name(c.color() + (sel ? "<bold>» " : "") + c.displayName() + (sel ? " «" : ""))
                    .lore(sel ? "<green>Ausgewählt" : "<gray>Klicken zum Öffnen")
                    .glow(sel).hideAll().build());
            inventory.setItem(9 + i, Items.filler(sel ? Material.ORANGE_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE));
        }
        inventory.setItem(7, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
        inventory.setItem(16, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
        inventory.setItem(17, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
        inventory.setItem(8, Items.of(Material.GOLD_INGOT)
                .name("<gold><bold>" + ap.gold() + " Gold")
                .lore("<gray>Verdient in diesem Match: <yellow>" + ap.goldEarned())
                .lore("<gray>Verkaufen bringt <white>" + Math.round(100 * shop.sellFactor()) + " %</white> zurück.")
                .glow(true).build());
        for (int s : new int[]{18, 26, 27, 35, 36, 44}) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));

        List<ShopItem> list = shop.catalog().byCategory(category);
        for (int i = 0; i < list.size() && i < ITEM_SLOTS.length; i++) {
            ShopItem item = list.get(i);
            inventory.setItem(ITEM_SLOTS[i], display(item));
            slotItems.put(ITEM_SLOTS[i], item);
        }

        for (int s = 45; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        inventory.setItem(45, overview());
        inventory.setItem(47, Items.of(Material.HEART_OF_THE_SEA)
                .name("<#5ee0ff>Talismane <gray>(" + ap.talismans().size() + "/3)")
                .lore(ap.talismans().isEmpty() ? List.of(Text.lore("<dark_gray>Noch keine")) :
                        ap.talismans().stream().map(id -> {
                            ShopItem t = shop.catalog().get(id);
                            return Text.lore("<gray>• <white>" + (t == null ? id : t.name() + " <gray>" + statText(t.stat(), t.statValue())));
                        }).toList())
                .build());
        inventory.setItem(49, Items.of(Material.BARRIER).name("<red>Schließen").build());
        inventory.setItem(51, Items.of(Material.NETHER_STAR).name("<yellow>Reroll-Tokens: <white>" + ap.rerollTokens()).build());
        inventory.setItem(53, Items.of(Material.BOOK).name("<yellow>Bedienung")
                .lore("<white>Linksklick <gray>– kaufen / verbessern")
                .lore("<white>Shift-Linksklick <gray>– 5 Bündel kaufen")
                .lore("<white>Rechtsklick <gray>– eine Stufe verkaufen")
                .blank()
                .lore("<gray>Ausrüstung bleibt das ganze Match und")
                .lore("<gray>wird bei jedem Rundenstart angelegt.")
                .lore("<gray>Verbrauchsgüter sind nach Benutzung weg.").build());
    }

    private ItemStack display(ShopItem item) {
        Loadout l = ap.loadout();
        String c = item.category().color();
        Items b;
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                int max = item.maxLevel();
                boolean maxed = level >= max;
                int shown = maxed ? level : level + 1;
                b = Items.of(item.icon(Math.max(1, shown)));
                String suffix = max - item.minLevel() > 1 || item.minLevel() > 0 ? " <gray>(" + (level > 0 ? item.levelName(level) : "–") + ")" : "";
                b.name(c + item.name() + suffix);
                b.lore(Text.wrap(item.description(), 34, NamedTextColor.GRAY)).blank();
                if (max > 1) {
                    StringBuilder dots = new StringBuilder("<gray>Stufe: ");
                    for (int i = 1; i <= max; i++) dots.append(i <= level ? "<green>●" : "<dark_gray>○");
                    b.lore(dots.toString());
                }
                if (maxed) {
                    b.lore("<green>✔ Höchste Stufe");
                } else {
                    int price = item.priceForNext(level);
                    boolean afford = ap.gold() >= price;
                    b.lore("<gray>Nächste: <white>" + item.levelName(level + 1));
                    b.lore("<gray>Preis: " + (afford ? "<gold>" : "<red>") + price + " Gold");
                }
                if (!item.requirementMet(l) && item.requirementText() != null) b.lore("<red>✘ " + item.requirementText());
                if (level > item.minLevel()) b.lore("<gray>Rechtsklick: verkaufen für <gold>" + shop.sellValue(item, ap) + " Gold");
                b.glow(level > item.minLevel());
            }
            case CONSUMABLE -> {
                int count = l.consumable(item.id());
                ItemStack proto = item.create(Math.max(1, Math.min(64, item.bundle())), ap.side() == null ? null : ap.side().color());
                b = proto != null ? Items.of(proto.getType(), Math.max(1, Math.min(64, item.bundle()))) : Items.of(item.icon(1));
                b.name(c + item.name() + (item.bundle() > 1 ? " <gray>x" + item.bundle() : ""));
                b.lore(Text.wrap(item.description(), 34, NamedTextColor.GRAY)).blank();
                b.lore("<gray>Im Besitz: <white>" + count + "<dark_gray>/" + item.maxCount());
                int price = item.priceForNext(0);
                b.lore("<gray>Preis: " + (ap.gold() >= price ? "<gold>" : "<red>") + price + " Gold");
                if (count > 0) b.lore("<gray>Rechtsklick: verkaufen für <gold>" + shop.sellValue(item, ap) + " Gold");
                b.glow(count > 0);
                ItemStack built = b.build();
                if (proto != null && proto.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta pm
                        && built.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta bm) {
                    bm.setBasePotionType(pm.getBasePotionType());
                    built.setItemMeta(bm);
                }
                return hide(built);
            }
            case TALISMAN -> {
                boolean owned = ap.talismans().contains(item.id());
                b = Items.of(item.icon(1)).name(c + item.name());
                b.lore("<white>" + statText(item.stat(), item.statValue()));
                b.lore(Text.wrap(item.description(), 34, NamedTextColor.GRAY)).blank();
                if (owned) {
                    b.lore("<green>✔ Ausgerüstet");
                    b.lore("<gray>Rechtsklick: verkaufen für <gold>" + shop.sellValue(item, ap) + " Gold");
                } else {
                    int price = item.priceForNext(0);
                    b.lore("<gray>Preis: " + (ap.gold() >= price ? "<gold>" : "<red>") + price + " Gold");
                    if (ap.talismans().size() >= 3) b.lore("<red>✘ Alle 3 Plätze belegt");
                }
                b.glow(owned);
            }
            default -> {
                b = Items.of(item.icon(1)).name(c + item.name());
                b.lore(Text.wrap(item.description(), 34, NamedTextColor.GRAY)).blank();
                b.lore("<gray>Im Besitz: <white>" + ap.rerollTokens());
                int price = item.priceForNext(0);
                b.lore("<gray>Preis: " + (ap.gold() >= price ? "<gold>" : "<red>") + price + " Gold");
                if (ap.rerollTokens() > 0) b.lore("<gray>Rechtsklick: verkaufen für <gold>" + shop.sellValue(item, ap) + " Gold");
                b.glow(ap.rerollTokens() > 0);
            }
        }
        return hide(b.build());
    }

    private static ItemStack hide(ItemStack item) {
        var meta = item.getItemMeta();
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack overview() {
        Loadout l = ap.loadout();
        Items b = Items.of(Material.ARMOR_STAND).name("<white><bold>Deine Ausrüstung");
        for (ShopItem item : shop.catalog().all()) {
            if (item.kind() == ShopItem.Kind.TRACK && l.level(item.id()) > 0) {
                b.lore("<gray>• " + item.category().color() + item.name() + " <white>" + item.levelName(l.level(item.id())));
            }
        }
        for (Map.Entry<String, Integer> e : l.consumables().entrySet()) {
            ShopItem item = shop.catalog().get(e.getKey());
            if (item != null) b.lore("<gray>• <gold>" + item.name() + " <white>x" + e.getValue());
        }
        return b.build();
    }

    public static String statText(StatType stat, double value) {
        if (stat == null) return "";
        String sign = value >= 0 ? "+" : "";
        return stat.percent() ? sign + Text.num(value * 100) + " % " + stat.displayName()
                : sign + Text.num(stat == StatType.MAX_HEALTH ? value / 2 : value) + (stat == StatType.MAX_HEALTH ? " Herzen" : "") + " " + stat.displayName();
    }

    @Override
    public void onClose() {
        var match = shop.match();
        if (!match.finished() && viewer.isOnline() && match.phase() == de.marc.arena.game.match.Phase.PREPARATION) {
            match.plugin().getServer().getScheduler().runTask(match.plugin(), () -> {
                if (!match.finished() && viewer.isOnline() && match.phase() == de.marc.arena.game.match.Phase.PREPARATION
                        && !(viewer.getOpenInventory().getTopInventory().getHolder() instanceof Menu)) {
                    de.marc.arena.game.ui.LobbyItems.give(viewer, ap, match);
                }
            });
        }
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot >= 0 && slot < Category.values().length) {
            category = Category.values()[slot];
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
            render();
            return;
        }
        if (slot == 49) { viewer.closeInventory(); return; }
        ShopItem item = slotItems.get(slot);
        if (item == null) return;
        if (type.isRightClick()) {
            shop.sell(ap, viewer, item);
        } else if (type.isShiftClick() && item.kind() == ShopItem.Kind.CONSUMABLE) {
            for (int i = 0; i < 5; i++) if (!shop.buy(ap, viewer, item)) break;
        } else {
            shop.buy(ap, viewer, item);
        }
        render();
    }
}
