package de.marc.arena.game.shop;

import de.marc.arena.api.StatType;
import de.marc.arena.game.match.Side;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.function.BiFunction;
import java.util.function.Predicate;

/** Ein Eintrag im Shop. */
public final class ShopItem {

    public enum Kind {
        /** Dauerhaft, in Stufen (jede ersetzt die vorige). */
        TRACK,
        /** Verbrauchsgut in Bündeln. */
        CONSUMABLE,
        /** Dauerhafter Stat-Talisman (max. 3). */
        TALISMAN,
        /** Reroll-Token für den Draft. */
        TOKEN
    }

    final String id;
    final Category category;
    final Kind kind;
    final String name;
    final String description;
    int[] prices;
    final String[] levelNames;
    final Material[] icons;
    final int minLevel;
    final Predicate<Loadout> requirement;
    final String requirementText;
    final int bundle;
    final int maxCount;
    final StatType stat;
    final double statValue;
    final BiFunction<Integer, Side.Color, ItemStack> factory;

    private ShopItem(String id, Category category, Kind kind, String name, String description, int[] prices,
                     String[] levelNames, Material[] icons, int minLevel, Predicate<Loadout> requirement,
                     String requirementText, int bundle, int maxCount, StatType stat, double statValue,
                     BiFunction<Integer, Side.Color, ItemStack> factory) {
        this.id = id;
        this.category = category;
        this.kind = kind;
        this.name = name;
        this.description = description;
        this.prices = prices;
        this.levelNames = levelNames;
        this.icons = icons;
        this.minLevel = minLevel;
        this.requirement = requirement;
        this.requirementText = requirementText;
        this.bundle = bundle;
        this.maxCount = maxCount;
        this.stat = stat;
        this.statValue = statValue;
        this.factory = factory;
    }

    public static ShopItem track(String id, Category cat, String name, String desc, int minLevel,
                                 String[] levelNames, Material[] icons, int[] prices,
                                 Predicate<Loadout> req, String reqText) {
        return new ShopItem(id, cat, Kind.TRACK, name, desc, prices, levelNames, icons, minLevel, req, reqText,
                0, 0, null, 0, null);
    }

    public static ShopItem consumable(String id, String name, String desc, Material icon, int price, int bundle,
                                      int max, Predicate<Loadout> req, String reqText,
                                      BiFunction<Integer, Side.Color, ItemStack> factory) {
        return new ShopItem(id, Category.CONSUMABLES, Kind.CONSUMABLE, name, desc, new int[]{price}, null,
                new Material[]{icon}, 0, req, reqText, bundle, max, null, 0, factory);
    }

    public static ShopItem talisman(String id, String name, String desc, Material icon, int price, StatType stat, double value) {
        return new ShopItem(id, Category.TALISMANS, Kind.TALISMAN, name, desc, new int[]{price}, null,
                new Material[]{icon}, 0, null, null, 0, 0, stat, value, null);
    }

    public static ShopItem token(String id, String name, String desc, Material icon, int price, int max) {
        return new ShopItem(id, Category.SPECIAL, Kind.TOKEN, name, desc, new int[]{price}, null,
                new Material[]{icon}, 0, null, null, 1, max, null, 0, null);
    }

    public ShopItem withCategory(Category category) {
        return new ShopItem(id, category, kind, name, description, prices, levelNames, icons, minLevel, requirement,
                requirementText, bundle, maxCount, stat, statValue, factory);
    }

    public String id() { return id; }
    public Category category() { return category; }
    public Kind kind() { return kind; }
    public String name() { return name; }
    public String description() { return description; }
    public int maxLevel() { return kind == Kind.TRACK ? minLevel + prices.length : 1; }
    public int minLevel() { return minLevel; }
    public int bundle() { return bundle; }
    public int maxCount() { return maxCount; }
    public StatType stat() { return stat; }
    public double statValue() { return statValue; }
    public String requirementText() { return requirementText; }
    public boolean requirementMet(Loadout l) { return requirement == null || requirement.test(l); }

    /** Preis, um von Stufe (level) auf level+1 zu kommen; -1 wenn Maximum. */
    public int priceForNext(int level) {
        if (kind != Kind.TRACK) return prices[0];
        int idx = level - minLevel;
        return idx >= 0 && idx < prices.length ? prices[idx] : -1;
    }

    /** Preis, der für die aktuelle Stufe zuletzt bezahlt wurde (für den Verkauf). */
    public int priceOfLevel(int level) {
        if (kind != Kind.TRACK) return prices[0];
        int idx = level - minLevel - 1;
        return idx >= 0 && idx < prices.length ? prices[idx] : 0;
    }

    public String levelName(int level) {
        if (levelNames == null || level <= 0) return "–";
        return levelNames[Math.min(levelNames.length, level) - 1];
    }

    public Material icon(int level) {
        if (icons.length == 1) return icons[0];
        int idx = Math.max(0, Math.min(icons.length - 1, level - 1));
        return icons[idx];
    }

    public ItemStack create(int amount, Side.Color color) { return factory == null ? null : factory.apply(amount, color); }
}
